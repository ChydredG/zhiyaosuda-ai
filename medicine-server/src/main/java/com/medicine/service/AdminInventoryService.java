package com.medicine.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.medicine.common.exception.BusinessException;
import com.medicine.mapper.DrugSkuMapper;
import com.medicine.mapper.DrugSpuMapper;
import com.medicine.mapper.InventoryChangeMapper;
import com.medicine.pojo.dto.InventoryAdjustDTO;
import com.medicine.pojo.entity.DrugSku;
import com.medicine.pojo.entity.DrugSpu;
import com.medicine.pojo.entity.InventoryChange;
import com.medicine.pojo.vo.InventoryChangeVO;
import com.medicine.pojo.vo.InventorySkuVO;
import com.medicine.pojo.vo.PageVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.stream.Collectors;

/** 库存预警、流水查询和人工调整业务。 */
@Service
public class AdminInventoryService {
    private static final long MAX_PAGE_SIZE = 100L;
    private final DrugSkuMapper skuMapper;
    private final DrugSpuMapper spuMapper;
    private final InventoryChangeMapper changeMapper;

    public AdminInventoryService(DrugSkuMapper skuMapper, DrugSpuMapper spuMapper, InventoryChangeMapper changeMapper) {
        this.skuMapper = skuMapper;
        this.spuMapper = spuMapper;
        this.changeMapper = changeMapper;
    }

    public PageVO<InventorySkuVO> lowStock(long current, long size) {
        Page<DrugSku> request = new Page<DrugSku>(safeCurrent(current), safeSize(size));
        IPage<DrugSku> page = skuMapper.selectPage(request, new QueryWrapper<DrugSku>()
                .eq("status", 1).apply("stock_quantity - locked_quantity <= warning_threshold")
                .orderByAsc("stock_quantity - locked_quantity").orderByAsc("id"));
        return PageVO.<InventorySkuVO>builder().current(page.getCurrent()).size(page.getSize()).total(page.getTotal())
                .pages(page.getPages()).records(page.getRecords().stream().map(this::toSkuVo).collect(Collectors.toList())).build();
    }

    public PageVO<InventoryChangeVO> changes(long current, long size, Long skuId, String changeType) {
        QueryWrapper<InventoryChange> query = new QueryWrapper<InventoryChange>().orderByDesc("create_time", "id");
        if (skuId != null) query.eq("sku_id", skuId);
        if (StringUtils.hasText(changeType)) query.eq("change_type", changeType.trim());
        IPage<InventoryChange> page = changeMapper.selectPage(new Page<InventoryChange>(safeCurrent(current), safeSize(size)), query);
        return PageVO.<InventoryChangeVO>builder().current(page.getCurrent()).size(page.getSize()).total(page.getTotal())
                .pages(page.getPages()).records(page.getRecords().stream().map(this::toChangeVo).collect(Collectors.toList())).build();
    }

    @Transactional(rollbackFor = Exception.class)
    public InventorySkuVO adjust(Long adminId, InventoryAdjustDTO dto) {
        DrugSku sku = skuMapper.selectByIdForUpdate(dto.getSkuId());
        if (sku == null) throw new BusinessException("SKU_NOT_FOUND", "SKU不存在");
        int affected;
        int signedQuantity;
        String changeType;
        if ("IN".equals(dto.getOperation())) {
            affected = skuMapper.manualIncreaseStock(sku.getId(), dto.getQuantity());
            signedQuantity = dto.getQuantity();
            changeType = "MANUAL_IN";
        } else {
            affected = skuMapper.manualDecreaseStock(sku.getId(), dto.getQuantity());
            signedQuantity = -dto.getQuantity();
            changeType = "MANUAL_OUT";
        }
        if (affected != 1) throw new BusinessException("INVENTORY_NOT_ENOUGH", "可用库存不足，无法完成出库调整");
        changeMapper.insert(InventoryChange.builder().skuId(sku.getId()).changeType(changeType)
                .changeQuantity(signedQuantity).businessKey(changeType + ":ADMIN:" + adminId + ":" + UUID.randomUUID())
                .operatorType("ADMIN").operatorId(adminId).reason(dto.getReason().trim())
                .createTime(LocalDateTime.now()).build());
        return toSkuVo(skuMapper.selectById(sku.getId()));
    }

    private InventorySkuVO toSkuVo(DrugSku sku) {
        DrugSpu spu = spuMapper.selectById(sku.getSpuId());
        String name = spu == null ? "未知药品" : (StringUtils.hasText(spu.getTradeName()) ? spu.getTradeName() : spu.getGenericName());
        int stock = sku.getStockQuantity() == null ? 0 : sku.getStockQuantity();
        int locked = sku.getLockedQuantity() == null ? 0 : sku.getLockedQuantity();
        return InventorySkuVO.builder().skuId(sku.getId()).skuCode(sku.getSkuCode()).spuId(sku.getSpuId())
                .drugName(name).specification(sku.getSpecification()).stockQuantity(stock).lockedQuantity(locked)
                .availableQuantity(stock - locked).warningThreshold(sku.getWarningThreshold()).status(sku.getStatus()).build();
    }

    private InventoryChangeVO toChangeVo(InventoryChange change) {
        DrugSku sku = skuMapper.selectById(change.getSkuId());
        DrugSpu spu = sku == null ? null : spuMapper.selectById(sku.getSpuId());
        String name = spu == null ? "未知药品" : (StringUtils.hasText(spu.getTradeName()) ? spu.getTradeName() : spu.getGenericName());
        return InventoryChangeVO.builder().id(change.getId()).skuId(change.getSkuId())
                .skuCode(sku == null ? null : sku.getSkuCode()).drugName(name).orderId(change.getOrderId())
                .changeType(change.getChangeType()).changeQuantity(change.getChangeQuantity())
                .operatorType(change.getOperatorType()).operatorId(change.getOperatorId()).reason(change.getReason())
                .createTime(change.getCreateTime()).build();
    }

    private long safeCurrent(long value) { return Math.max(value, 1L); }
    private long safeSize(long value) { return Math.min(Math.max(value, 1L), MAX_PAGE_SIZE); }
}
