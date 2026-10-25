package com.medicine.cloud.inventory.service;

import com.medicine.cloud.common.api.PageResult;
import com.medicine.cloud.common.exception.BusinessException;
import com.medicine.cloud.contract.catalog.SkuSnapshot;
import com.medicine.cloud.contract.inventory.InventoryAvailability;
import com.medicine.cloud.contract.inventory.InventoryLine;
import com.medicine.cloud.contract.inventory.InventoryReservationRequest;
import com.medicine.cloud.contract.inventory.InventoryReservationResponse;
import com.medicine.cloud.inventory.client.CatalogClient;
import com.medicine.cloud.inventory.entity.InventoryChangeEntity;
import com.medicine.cloud.inventory.entity.InventoryEntity;
import com.medicine.cloud.inventory.entity.InventoryReservationEntity;
import com.medicine.cloud.inventory.entity.InventoryReservationLineEntity;
import com.medicine.cloud.inventory.mapper.InventoryChangeMapper;
import com.medicine.cloud.inventory.mapper.InventoryMapper;
import com.medicine.cloud.inventory.mapper.InventoryReservationLineMapper;
import com.medicine.cloud.inventory.mapper.InventoryReservationMapper;
import com.medicine.cloud.inventory.vo.InventoryChangeView;
import com.medicine.cloud.inventory.vo.InventorySkuView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class InventoryService {
    private final InventoryMapper inventoryMapper;
    private final InventoryReservationMapper reservationMapper;
    private final InventoryReservationLineMapper reservationLineMapper;
    private final InventoryChangeMapper changeMapper;
    private final CatalogClient catalogClient;
    private final long reservationTtlMinutes;

    public InventoryService(InventoryMapper inventoryMapper,
                            InventoryReservationMapper reservationMapper,
                            InventoryReservationLineMapper reservationLineMapper,
                            InventoryChangeMapper changeMapper,
                            CatalogClient catalogClient,
                            @Value("${medicine.inventory.reservation-ttl-minutes:15}") long reservationTtlMinutes) {
        this.inventoryMapper = inventoryMapper;
        this.reservationMapper = reservationMapper;
        this.reservationLineMapper = reservationLineMapper;
        this.changeMapper = changeMapper;
        this.catalogClient = catalogClient;
        this.reservationTtlMinutes = reservationTtlMinutes;
    }

    public InventoryAvailability availability(Long skuId) {
        InventoryEntity inventory = inventoryMapper.selectById(skuId);
        if (inventory == null || !Integer.valueOf(1).equals(inventory.getStatus())) {
            throw new BusinessException("INVENTORY_NOT_FOUND", "SKU 库存记录不存在");
        }
        return availabilityOf(inventory);
    }

    @Transactional
    public InventoryReservationResponse reserve(InventoryReservationRequest request) {
        InventoryReservationEntity existing = reservationMapper.selectByBusinessKey(request.getBusinessKey());
        if (existing != null) return response(existing);

        String reservationNo = UUID.randomUUID().toString().replace("-", "");
        InventoryReservationEntity reservation = new InventoryReservationEntity();
        reservation.setReservationNo(reservationNo);
        reservation.setBusinessKey(request.getBusinessKey());
        reservation.setStatus("RESERVED");
        reservation.setExpireTime(LocalDateTime.now().plusMinutes(reservationTtlMinutes));
        reservationMapper.insert(reservation);

        for (InventoryLine line : request.getLines()) {
            if (inventoryMapper.reserve(line.getSkuId(), line.getQuantity()) != 1) {
                throw new BusinessException("INVENTORY_NOT_ENOUGH", "SKU " + line.getSkuId() + " 库存不足");
            }
            InventoryReservationLineEntity reservationLine = new InventoryReservationLineEntity();
            reservationLine.setReservationNo(reservationNo);
            reservationLine.setSkuId(line.getSkuId());
            reservationLine.setQuantity(line.getQuantity());
            reservationLineMapper.insert(reservationLine);
        }
        return response(reservation);
    }

    @Transactional
    public InventoryReservationResponse confirm(String reservationNo) {
        InventoryReservationEntity reservation = lockReservation(reservationNo);
        if ("CONFIRMED".equals(reservation.getStatus())) return response(reservation);
        if (!"RESERVED".equals(reservation.getStatus())) {
            throw new BusinessException("RESERVATION_STATE_INVALID", "库存预占状态不能确认");
        }
        List<InventoryReservationLineEntity> lines = reservationLineMapper.selectByReservationNo(reservationNo);
        for (InventoryReservationLineEntity line : lines) {
            if (inventoryMapper.confirm(line.getSkuId(), line.getQuantity()) != 1) {
                throw new BusinessException("INVENTORY_CONFIRM_FAILED", "库存预占确认失败");
            }
            recordChange(line.getSkuId(), "SALE_OUT", -line.getQuantity(), reservation.getBusinessKey(),
                    "ORDER", null, "订单确认扣减");
        }
        reservationMapper.markConfirmed(reservationNo);
        reservation.setStatus("CONFIRMED");
        return response(reservation);
    }

    public InventoryReservationResponse reservation(String reservationNo) {
        InventoryReservationEntity reservation = reservationMapper.selectById(reservationNo);
        if (reservation == null) {
            throw new BusinessException("RESERVATION_NOT_FOUND", "库存预占记录不存在");
        }
        return response(reservation);
    }

    @Transactional
    public InventoryReservationResponse release(String reservationNo, String reason) {
        InventoryReservationEntity reservation = lockReservation(reservationNo);
        if ("RELEASED".equals(reservation.getStatus())) return response(reservation);
        if (!"RESERVED".equals(reservation.getStatus())) {
            throw new BusinessException("RESERVATION_STATE_INVALID", "只有已预占库存可以释放");
        }
        List<InventoryReservationLineEntity> lines = reservationLineMapper.selectByReservationNo(reservationNo);
        for (InventoryReservationLineEntity line : lines) {
            if (inventoryMapper.release(line.getSkuId(), line.getQuantity()) != 1) {
                throw new BusinessException("INVENTORY_RELEASE_FAILED", "释放预占库存失败");
            }
        }
        reservationMapper.markReleased(reservationNo, reason);
        reservation.setStatus("RELEASED");
        return response(reservation);
    }

    @Transactional
    public void restore(InventoryReservationRequest request, String changeType, String reason) {
        if (changeMapper.countByBusinessKey(request.getBusinessKey()) > 0) return;
        for (InventoryLine line : request.getLines()) {
            if (inventoryMapper.restore(line.getSkuId(), line.getQuantity()) != 1) {
                throw new BusinessException("INVENTORY_RESTORE_FAILED", "SKU 库存恢复失败");
            }
            recordChange(line.getSkuId(), changeType, line.getQuantity(), request.getBusinessKey(),
                    "ORDER", null, reason);
        }
    }

    @Transactional
    public InventoryAvailability adjust(Long adminId, Long skuId, String operation, int quantity, String reason) {
        if (quantity <= 0) throw new BusinessException("QUANTITY_INVALID", "调整数量必须大于 0");
        int affected;
        int signedQuantity;
        String changeType;
        if ("IN".equals(operation)) {
            affected = inventoryMapper.restore(skuId, quantity);
            signedQuantity = quantity;
            changeType = "MANUAL_IN";
        } else if ("OUT".equals(operation)) {
            affected = inventoryMapper.decreaseAvailable(skuId, quantity);
            signedQuantity = -quantity;
            changeType = "MANUAL_OUT";
        } else {
            throw new BusinessException("OPERATION_INVALID", "库存操作只允许 IN 或 OUT");
        }
        if (affected != 1) {
            throw new BusinessException("INVENTORY_NOT_ENOUGH", "库存记录不存在或可用库存不足");
        }
        recordChange(skuId, changeType, signedQuantity,
                changeType + ":" + adminId + ":" + UUID.randomUUID(), "ADMIN", adminId, reason);
        return availability(skuId);
    }

    public long lowStockCount() {
        return inventoryMapper.countLowStock();
    }

    public PageResult<InventorySkuView> lowStockPage(int current, int size) {
        int pageCurrent = Math.max(current, 1);
        int pageSize = Math.min(Math.max(size, 1), 100);
        List<InventoryEntity> entities = inventoryMapper.selectLowStockPage(
                (pageCurrent - 1) * pageSize, pageSize);
        List<InventorySkuView> records = new ArrayList<InventorySkuView>();
        for (InventoryEntity entity : entities) records.add(toView(entity));
        enrichInventoryViews(records);
        return new PageResult<InventorySkuView>(pageCurrent, pageSize, lowStockCount(), records);
    }

    public PageResult<InventoryChangeView> changes(Long skuId, String changeType, int current, int size) {
        int pageCurrent = Math.max(current, 1);
        int pageSize = Math.min(Math.max(size, 1), 100);
        String type = changeType == null || changeType.trim().isEmpty() ? null : changeType.trim();
        List<InventoryChangeEntity> entities = changeMapper.selectPage(
                skuId, type, (pageCurrent - 1) * pageSize, pageSize);
        List<InventoryChangeView> records = new ArrayList<InventoryChangeView>();
        for (InventoryChangeEntity entity : entities) records.add(toView(entity));
        enrichChangeViews(records);
        return new PageResult<InventoryChangeView>(pageCurrent, pageSize,
                changeMapper.countPage(skuId, type), records);
    }

    public void initialize(Long skuId, int stock, int warningThreshold) {
        inventoryMapper.initialize(skuId, stock, warningThreshold);
    }

    private InventoryReservationEntity lockReservation(String reservationNo) {
        InventoryReservationEntity reservation = reservationMapper.selectForUpdate(reservationNo);
        if (reservation == null) {
            throw new BusinessException("RESERVATION_NOT_FOUND", "库存预占记录不存在");
        }
        return reservation;
    }

    private InventoryReservationResponse response(InventoryReservationEntity reservation) {
        return new InventoryReservationResponse(reservation.getReservationNo(),
                reservation.getBusinessKey(), reservation.getStatus());
    }

    private InventoryAvailability availabilityOf(InventoryEntity inventory) {
        InventoryAvailability result = new InventoryAvailability();
        result.setSkuId(inventory.getSkuId());
        result.setStockQuantity(inventory.getStockQuantity());
        result.setLockedQuantity(inventory.getLockedQuantity());
        result.setAvailableQuantity(inventory.getStockQuantity() - inventory.getLockedQuantity());
        result.setWarningThreshold(inventory.getWarningThreshold());
        return result;
    }

    private void recordChange(Long skuId, String type, int quantity, String businessKey,
                              String operatorType, Long operatorId, String reason) {
        InventoryChangeEntity change = new InventoryChangeEntity();
        change.setSkuId(skuId);
        change.setChangeType(type);
        change.setChangeQuantity(quantity);
        change.setBusinessKey(businessKey);
        change.setOperatorType(operatorType);
        change.setOperatorId(operatorId);
        change.setReason(reason);
        changeMapper.insert(change);
    }

    private InventorySkuView toView(InventoryEntity entity) {
        InventorySkuView view = new InventorySkuView();
        view.setSkuId(entity.getSkuId());
        view.setStockQuantity(entity.getStockQuantity());
        view.setLockedQuantity(entity.getLockedQuantity());
        view.setAvailableQuantity(entity.getStockQuantity() - entity.getLockedQuantity());
        view.setWarningThreshold(entity.getWarningThreshold());
        return view;
    }

    private InventoryChangeView toView(InventoryChangeEntity entity) {
        InventoryChangeView view = new InventoryChangeView();
        view.setId(entity.getId());
        view.setSkuId(entity.getSkuId());
        view.setChangeType(entity.getChangeType());
        view.setChangeQuantity(entity.getChangeQuantity());
        view.setBusinessKey(entity.getBusinessKey());
        view.setOperatorType(entity.getOperatorType());
        view.setOperatorId(entity.getOperatorId());
        view.setReason(entity.getReason());
        view.setCreateTime(entity.getCreateTime());
        return view;
    }

    private void enrichInventoryViews(List<InventorySkuView> records) {
        Set<Long> skuIds = new LinkedHashSet<Long>();
        for (InventorySkuView record : records) skuIds.add(record.getSkuId());
        try {
            Map<Long, SkuSnapshot> snapshots = snapshots(skuIds);
            for (InventorySkuView record : records) {
                SkuSnapshot snapshot = snapshots.get(record.getSkuId());
                if (snapshot == null) continue;
                record.setSkuCode(snapshot.getSkuCode());
                record.setDrugName(snapshot.getDrugName());
                record.setSpecification(snapshot.getSpecification());
            }
        } catch (Exception exception) {
            for (InventorySkuView record : records) record.setCatalogUnavailable(true);
        }
    }

    private void enrichChangeViews(List<InventoryChangeView> records) {
        Set<Long> skuIds = new LinkedHashSet<Long>();
        for (InventoryChangeView record : records) skuIds.add(record.getSkuId());
        try {
            Map<Long, SkuSnapshot> snapshots = snapshots(skuIds);
            for (InventoryChangeView record : records) {
                SkuSnapshot snapshot = snapshots.get(record.getSkuId());
                if (snapshot == null) continue;
                record.setSkuCode(snapshot.getSkuCode());
                record.setDrugName(snapshot.getDrugName());
                record.setSpecification(snapshot.getSpecification());
            }
        } catch (Exception exception) {
            for (InventoryChangeView record : records) record.setCatalogUnavailable(true);
        }
    }

    private Map<Long, SkuSnapshot> snapshots(Set<Long> skuIds) {
        Map<Long, SkuSnapshot> result = new HashMap<Long, SkuSnapshot>();
        if (skuIds.isEmpty()) return result;
        List<SkuSnapshot> values = catalogClient.skus(new ArrayList<Long>(skuIds));
        if (values != null) {
            for (SkuSnapshot value : values) result.put(value.getSkuId(), value);
        }
        return result;
    }
}
