package com.medicine.cloud.delivery.service;

import com.medicine.cloud.common.api.PageResult;
import com.medicine.cloud.common.exception.BusinessException;
import com.medicine.cloud.contract.order.OrderStatusCommand;
import com.medicine.cloud.delivery.client.AccountClient;
import com.medicine.cloud.delivery.client.OrderClient;
import com.medicine.cloud.delivery.entity.DeliveryEventEntity;
import com.medicine.cloud.delivery.entity.DeliveryTaskEntity;
import com.medicine.cloud.delivery.entity.RiderStateEntity;
import com.medicine.cloud.delivery.mapper.DeliveryEventMapper;
import com.medicine.cloud.delivery.mapper.DeliveryTaskMapper;
import com.medicine.cloud.delivery.mapper.RiderStateMapper;
import com.medicine.cloud.delivery.vo.DeliveryEventView;
import com.medicine.cloud.delivery.vo.DeliveryStatsView;
import com.medicine.cloud.delivery.vo.DeliveryTaskView;
import com.medicine.cloud.delivery.vo.RiderStateView;
import com.medicine.cloud.delivery.vo.RiderStatsView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class DeliveryService {
    private final RiderStateMapper riderMapper;
    private final DeliveryTaskMapper taskMapper;
    private final DeliveryEventMapper eventMapper;
    private final OrderClient orderClient;
    private final AccountClient accountClient;

    public DeliveryService(RiderStateMapper riderMapper, DeliveryTaskMapper taskMapper,
                           DeliveryEventMapper eventMapper, OrderClient orderClient,
                           AccountClient accountClient) {
        this.riderMapper = riderMapper;
        this.taskMapper = taskMapper;
        this.eventMapper = eventMapper;
        this.orderClient = orderClient;
        this.accountClient = accountClient;
    }

    @Transactional
    public RiderStateView createRider(Map<String, Object> command) {
        Map<String, Object> account = accountClient.createRider(command);
        RiderStateEntity rider = new RiderStateEntity();
        rider.setRiderId(number(account.get("id")));
        rider.setName(string(account.get("name")));
        rider.setPhone(string(account.get("phone")));
        rider.setStatus(number(account.get("status")).intValue());
        rider.setWorkStatus("OFFLINE");
        riderMapper.insert(rider);
        return rider(rider.getRiderId());
    }

    @Transactional
    public RiderStateView updateRider(Long riderId, Map<String, Object> command) {
        Map<String, Object> account = accountClient.updateRider(riderId, command);
        riderMapper.updateAccount(riderId, string(account.get("name")), string(account.get("phone")),
                number(account.get("status")).intValue());
        return rider(riderId);
    }

    public void deleteRider(Long riderId) {
        if (activeTaskCount(riderId) > 0) {
            throw new BusinessException("RIDER_HAS_ACTIVE_TASK", "骑手存在配送任务，不能删除");
        }
        accountClient.deleteRider(riderId);
        riderMapper.disable(riderId);
    }

    public PageResult<RiderStateView> ridersPage(int current, int size) {
        int pageCurrent = Math.max(current, 1);
        int pageSize = Math.min(Math.max(size, 1), 100);
        List<RiderStateView> records = new ArrayList<RiderStateView>();
        for (RiderStateEntity entity : riderMapper.selectPage(
                (pageCurrent - 1) * pageSize, pageSize)) records.add(toView(entity));
        return new PageResult<RiderStateView>(pageCurrent, pageSize, riderMapper.countAll(), records);
    }

    public RiderStateView rider(Long riderId) {
        RiderStateEntity rider = riderMapper.selectById(riderId);
        if (rider == null) throw new BusinessException("RIDER_NOT_FOUND", "骑手不存在");
        return toView(rider);
    }

    @Transactional
    public DeliveryTaskView assign(Long orderId, Long riderId) {
        RiderStateEntity rider = lockRider(riderId);
        if (!Integer.valueOf(1).equals(rider.getStatus()) || !"AVAILABLE".equals(rider.getWorkStatus())) {
            throw new BusinessException("RIDER_UNAVAILABLE", "骑手已禁用、离线或正在配送");
        }
        Map<String, Object> order = orderClient.order(orderId);
        if (!"PREPARING".equals(string(order.get("status")))) {
            throw new BusinessException("ORDER_STATE_INVALID", "只有备货中的订单可以分配骑手");
        }
        DeliveryTaskEntity existing = taskMapper.selectByOrderIdForUpdate(orderId);
        if (existing == null) {
            DeliveryTaskEntity task = new DeliveryTaskEntity();
            task.setOrderId(orderId);
            task.setOrderNo(string(value(order, "orderNo", "order_no")));
            task.setRiderId(riderId);
            task.setDeliveryStatus("WAITING_ACCEPT");
            task.setReceiverName(string(value(order, "receiverName", "receiver_name")));
            task.setReceiverPhone(string(value(order, "receiverPhone", "receiver_phone")));
            task.setDeliveryAddress(string(value(order, "deliveryAddress", "delivery_address")));
            task.setTotalAmount(decimal(value(order, "totalAmount", "total_amount")));
            task.setAssignedTime(LocalDateTime.now());
            taskMapper.insert(task);
        } else {
            if (!"EXCEPTION".equals(existing.getDeliveryStatus())) {
                throw new BusinessException("DELIVERY_ALREADY_ASSIGNED", "订单已经分配骑手");
            }
            Long previousRiderId = existing.getRiderId();
            taskMapper.reassign(orderId, riderId);
            if (previousRiderId != null && !previousRiderId.equals(riderId)) releaseRider(previousRiderId);
        }
        riderMapper.updateWorkStatus(riderId, "BUSY");
        record(orderId, riderId, existing == null ? "ASSIGNED" : "REASSIGNED", null);
        status(orderId, "PREPARING", "WAITING_ACCEPT", riderId, null);
        return taskView(task(orderId), false);
    }

    public List<DeliveryTaskView> tasks(Long riderId, String status) {
        boolean active = status == null || status.trim().isEmpty() || "ACTIVE".equals(status);
        List<DeliveryTaskView> result = new ArrayList<DeliveryTaskView>();
        for (DeliveryTaskEntity task : taskMapper.selectRiderTasks(riderId, status, active)) {
            result.add(taskView(task, false));
        }
        return result;
    }

    public DeliveryTaskView ownedTask(Long riderId, Long orderId) {
        DeliveryTaskEntity task = task(orderId);
        if (!riderId.equals(task.getRiderId())) {
            throw new BusinessException("DELIVERY_FORBIDDEN", "该任务不属于当前骑手");
        }
        DeliveryTaskView view = taskView(task, true);
        view.setEvents(events(orderId));
        return view;
    }

    @Transactional
    public DeliveryTaskView accept(Long riderId, Long orderId) {
        transition(riderId, orderId, "WAITING_ACCEPT", "WAITING_PICKUP", "ACCEPTED", null);
        status(orderId, "PREPARING", "WAITING_PICKUP", riderId, null);
        return ownedTask(riderId, orderId);
    }

    @Transactional
    public void reject(Long riderId, Long orderId, String reason) {
        DeliveryTaskEntity task = lockOwned(riderId, orderId);
        requireStatus(task, "WAITING_ACCEPT");
        taskMapper.reject(orderId, reason);
        record(orderId, riderId, "REJECTED", reason);
        releaseRider(riderId);
        status(orderId, "PREPARING", null, null, reason, true);
    }

    @Transactional
    public DeliveryTaskView pickup(Long riderId, Long orderId) {
        transition(riderId, orderId, "WAITING_PICKUP", "DELIVERING", "PICKED_UP", null);
        taskMapper.markPickedUp(orderId);
        status(orderId, "DELIVERING", "DELIVERING", riderId, null);
        return ownedTask(riderId, orderId);
    }

    @Transactional
    public DeliveryTaskView complete(Long riderId, Long orderId) {
        transition(riderId, orderId, "DELIVERING", "COMPLETED", "COMPLETED", null);
        taskMapper.markCompleted(orderId);
        status(orderId, "COMPLETED", "COMPLETED", riderId, null);
        releaseRider(riderId);
        return ownedTask(riderId, orderId);
    }

    @Transactional
    public DeliveryTaskView exception(Long riderId, Long orderId, String reason) {
        DeliveryTaskEntity task = lockOwned(riderId, orderId);
        if (!("WAITING_PICKUP".equals(task.getDeliveryStatus())
                || "DELIVERING".equals(task.getDeliveryStatus()))) {
            throw new BusinessException("DELIVERY_STATE_INVALID", "当前配送状态不能上报异常");
        }
        taskMapper.markException(orderId, reason);
        record(orderId, riderId, "EXCEPTION", reason);
        status(orderId, string(orderClient.order(orderId).get("status")), "EXCEPTION", riderId, reason);
        return ownedTask(riderId, orderId);
    }

    public RiderStateView updateWorkStatus(Long riderId, String workStatus) {
        if (!("AVAILABLE".equals(workStatus) || "OFFLINE".equals(workStatus))) {
            throw new BusinessException("WORK_STATUS_INVALID", "工作状态只允许 AVAILABLE 或 OFFLINE");
        }
        if ("OFFLINE".equals(workStatus) && activeTaskCount(riderId) > 0) {
            throw new BusinessException("RIDER_HAS_ACTIVE_TASK", "有进行中任务时不能离线");
        }
        if (riderMapper.updateWorkStatus(riderId, workStatus) != 1) {
            throw new BusinessException("RIDER_NOT_FOUND", "骑手不存在或已禁用");
        }
        return rider(riderId);
    }

    public RiderStatsView stats(Long riderId) {
        RiderStatsView result = new RiderStatsView();
        result.setActiveCount(activeTaskCount(riderId));
        result.setCompletedToday(taskMapper.countCompletedToday(riderId));
        result.setExceptionCount(taskMapper.countRiderExceptions(riderId));
        return result;
    }

    public DeliveryStatsView platformStats() {
        DeliveryStatsView result = new DeliveryStatsView();
        result.setAvailableRiderCount(riderMapper.countByWorkStatus("AVAILABLE"));
        result.setBusyRiderCount(riderMapper.countByWorkStatus("BUSY"));
        result.setExceptionOrderCount(taskMapper.countAllExceptions());
        return result;
    }

    private void transition(Long riderId, Long orderId, String expected, String target,
                            String event, String reason) {
        DeliveryTaskEntity task = lockOwned(riderId, orderId);
        requireStatus(task, expected);
        taskMapper.transition(orderId, target);
        record(orderId, riderId, event, reason);
    }

    private DeliveryTaskEntity task(Long orderId) {
        DeliveryTaskEntity task = taskMapper.selectByOrderId(orderId);
        if (task == null) throw new BusinessException("DELIVERY_NOT_FOUND", "配送任务不存在");
        return task;
    }

    @SuppressWarnings("unchecked")
    private DeliveryTaskView taskView(DeliveryTaskEntity entity, boolean includeOrder) {
        DeliveryTaskView view = toView(entity);
        view.setStatus(entity.getDeliveryStatus());
        view.setConsignee(entity.getReceiverName());
        view.setPhone(entity.getReceiverPhone());
        view.setAddress(entity.getDeliveryAddress());
        view.setDeliveryFee(new BigDecimal("5.00"));
        view.setStoreName("智药速达药房");
        view.setStoreAddress("平台药房取货点");
        view.setExpectedTime("请尽快配送");
        if (includeOrder) {
            Map<String, Object> order = orderClient.order(entity.getOrderId());
            Object items = order.get("items");
            if (items instanceof List) {
                for (Object raw : (List<Object>) items) {
                    if (raw instanceof Map) {
                        Map<String, Object> item = (Map<String, Object>) raw;
                        item.put("name", value(item, "drugName", "drug_name"));
                    }
                }
            }
            view.setItems(items);
            view.setRemark(string(order.get("remark")));
        }
        return view;
    }

    private DeliveryTaskEntity lockOwned(Long riderId, Long orderId) {
        DeliveryTaskEntity task = taskMapper.selectOwnedForUpdate(riderId, orderId);
        if (task == null) {
            throw new BusinessException("DELIVERY_FORBIDDEN", "配送任务不存在或不属于当前骑手");
        }
        return task;
    }

    private RiderStateEntity lockRider(Long riderId) {
        RiderStateEntity rider = riderMapper.selectForUpdate(riderId);
        if (rider == null) throw new BusinessException("RIDER_NOT_FOUND", "骑手不存在");
        return rider;
    }

    private void requireStatus(DeliveryTaskEntity task, String expected) {
        if (!expected.equals(task.getDeliveryStatus())) {
            throw new BusinessException("DELIVERY_STATE_INVALID", "配送状态不允许执行该操作");
        }
    }

    private void status(Long orderId, String orderStatus, String deliveryStatus,
                        Long riderId, String reason) {
        status(orderId, orderStatus, deliveryStatus, riderId, reason, false);
    }

    private void status(Long orderId, String orderStatus, String deliveryStatus,
                        Long riderId, String reason, boolean clearRider) {
        OrderStatusCommand command = new OrderStatusCommand();
        command.setStatus(orderStatus);
        command.setDeliveryStatus(deliveryStatus);
        command.setRiderId(riderId);
        command.setClearRider(clearRider);
        command.setReason(reason);
        orderClient.status(orderId, command);
    }

    private void record(Long orderId, Long riderId, String type, String reason) {
        DeliveryEventEntity event = new DeliveryEventEntity();
        event.setOrderId(orderId);
        event.setRiderId(riderId);
        event.setEventType(type);
        event.setReason(reason);
        event.setOperatorType("RIDER");
        event.setOperatorId(riderId);
        eventMapper.insert(event);
    }

    private long activeTaskCount(Long riderId) {
        return taskMapper.countActive(riderId);
    }

    private void releaseRider(Long riderId) {
        if (activeTaskCount(riderId) == 0) riderMapper.updateWorkStatus(riderId, "AVAILABLE");
    }

    private RiderStateView toView(RiderStateEntity entity) {
        RiderStateView view = new RiderStateView();
        view.setRiderId(entity.getRiderId());
        view.setName(entity.getName());
        view.setPhone(entity.getPhone());
        view.setStatus(entity.getStatus());
        view.setWorkStatus(entity.getWorkStatus());
        view.setCreateTime(entity.getCreateTime());
        view.setUpdateTime(entity.getUpdateTime());
        return view;
    }

    private DeliveryTaskView toView(DeliveryTaskEntity entity) {
        DeliveryTaskView view = new DeliveryTaskView();
        view.setId(entity.getId());
        view.setOrderId(entity.getOrderId());
        view.setOrderNo(entity.getOrderNo());
        view.setRiderId(entity.getRiderId());
        view.setDeliveryStatus(entity.getDeliveryStatus());
        view.setReceiverName(entity.getReceiverName());
        view.setReceiverPhone(entity.getReceiverPhone());
        view.setDeliveryAddress(entity.getDeliveryAddress());
        view.setTotalAmount(entity.getTotalAmount());
        view.setAssignedTime(entity.getAssignedTime());
        view.setPickupTime(entity.getPickupTime());
        view.setCompletedTime(entity.getCompletedTime());
        view.setExceptionReason(entity.getExceptionReason());
        view.setVersion(entity.getVersion());
        view.setCreateTime(entity.getCreateTime());
        view.setUpdateTime(entity.getUpdateTime());
        return view;
    }

    private List<DeliveryEventView> events(Long orderId) {
        List<DeliveryEventView> result = new ArrayList<DeliveryEventView>();
        for (DeliveryEventEntity entity : eventMapper.selectByOrderId(orderId)) {
            DeliveryEventView view = new DeliveryEventView();
            view.setId(entity.getId());
            view.setOrderId(entity.getOrderId());
            view.setRiderId(entity.getRiderId());
            view.setEventType(entity.getEventType());
            view.setReason(entity.getReason());
            view.setOperatorType(entity.getOperatorType());
            view.setOperatorId(entity.getOperatorId());
            view.setCreateTime(entity.getCreateTime());
            result.add(view);
        }
        return result;
    }

    private Object value(Map<String, Object> source, String camelCase, String snakeCase) {
        Object value = source.get(camelCase);
        return value == null ? source.get(snakeCase) : value;
    }

    private String string(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private BigDecimal decimal(Object value) {
        return value instanceof BigDecimal ? (BigDecimal) value : new BigDecimal(String.valueOf(value));
    }

    private Long number(Object value) {
        return value instanceof Number ? ((Number) value).longValue() : Long.valueOf(String.valueOf(value));
    }
}
