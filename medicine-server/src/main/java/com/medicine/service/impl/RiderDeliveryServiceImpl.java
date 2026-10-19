package com.medicine.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.medicine.common.exception.BusinessException;
import com.medicine.mapper.OrderItemMapper;
import com.medicine.mapper.OrdersMapper;
import com.medicine.mapper.DeliveryEventMapper;
import com.medicine.pojo.entity.DeliveryEvent;
import com.medicine.pojo.entity.OrderItem;
import com.medicine.pojo.entity.Orders;
import com.medicine.pojo.entity.Rider;
import com.medicine.pojo.vo.RiderOrderItemVO;
import com.medicine.pojo.vo.RiderOrderVO;
import com.medicine.pojo.vo.DeliveryEventVO;
import com.medicine.pojo.vo.RiderVO;
import com.medicine.pojo.vo.RiderStatsVO;
import com.medicine.service.RiderDeliveryService;
import com.medicine.service.RiderService;
import com.medicine.service.support.OrderStatusMachine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/** 骑手配送任务和状态机业务实现。 */
@Service
public class RiderDeliveryServiceImpl implements RiderDeliveryService {
    private static final List<String> DELIVERY_STATUSES = Arrays.asList(
            "WAITING_ACCEPT", "WAITING_PICKUP", "DELIVERING", "COMPLETED", "EXCEPTION");
    private static final DateTimeFormatter EXPECTED_TIME_FORMAT = DateTimeFormatter.ofPattern("MM-dd HH:mm");

    private final OrdersMapper ordersMapper;
    private final OrderItemMapper orderItemMapper;
    private final RiderService riderService;
    private final DeliveryEventMapper deliveryEventMapper;
    private final String storeName;
    private final String storeAddress;

    public RiderDeliveryServiceImpl(OrdersMapper ordersMapper,
                                    OrderItemMapper orderItemMapper,
                                    RiderService riderService,
                                    DeliveryEventMapper deliveryEventMapper,
                                    @Value("${medicine.store.name:智药速达门店}") String storeName,
                                    @Value("${medicine.store.address:请联系管理员配置取货地址}") String storeAddress) {
        this.ordersMapper = ordersMapper;
        this.orderItemMapper = orderItemMapper;
        this.riderService = riderService;
        this.deliveryEventMapper = deliveryEventMapper;
        this.storeName = storeName;
        this.storeAddress = storeAddress;
    }

    /**
     * 校验订单和骑手后建立指派关系，将配送状态初始化为待接单，并把骑手标记为忙碌。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public RiderOrderVO assign(Long orderId, Long riderId) {
        Orders order = requireOrderForUpdate(orderId);
        Rider rider = riderService.getByIdForUpdate(riderId);
        if (rider == null || !Integer.valueOf(1).equals(rider.getStatus())) {
            throw new BusinessException("RIDER_UNAVAILABLE", "骑手不存在或账号已禁用");
        }
        if ("OFFLINE".equals(rider.getWorkStatus())) {
            throw new BusinessException("RIDER_OFFLINE", "骑手当前离线，不能指派任务");
        }
        OrderStatusMachine.requireCanAssign(order);
        if (riderId.equals(order.getRiderId())
                && Arrays.asList("WAITING_ACCEPT", "WAITING_PICKUP").contains(order.getDeliveryStatus())) {
            return toVo(order);
        }
        if (order.getRiderId() != null && !order.getRiderId().equals(riderId)
                && !"EXCEPTION".equals(order.getDeliveryStatus())) {
            throw new BusinessException("ORDER_ALREADY_ASSIGNED", "订单已经指派给其他骑手");
        }
        Long previousRiderId = order.getRiderId();
        boolean reassignment = previousRiderId != null;
        order.setRiderId(riderId);
        order.setDeliveryStatus("WAITING_ACCEPT");
        order.setRiderAssignedTime(LocalDateTime.now());
        order.setDeliveryExceptionReason(null);
        updateOrder(order);
        recordEvent(order.getId(), riderId, reassignment ? "REASSIGNED" : "ASSIGNED", null, "ADMIN", null);
        rider.setWorkStatus("BUSY");
        riderService.updateById(rider);
        if (reassignment && !riderId.equals(previousRiderId)) releaseRiderWhenIdle(previousRiderId);
        return toVo(order);
    }

    /**
     * 仅查询归属于当前骑手的订单，并根据可选配送状态过滤，防止跨骑手查看任务。
     */
    @Override
    public List<RiderOrderVO> list(Long riderId, String status) {
        QueryWrapper<Orders> query = new QueryWrapper<Orders>()
                .eq("rider_id", riderId)
                .orderByDesc("rider_assigned_time", "id");
        if (StringUtils.hasText(status) && !"ACTIVE".equals(status)) {
            validateDeliveryStatus(status);
            query.eq("delivery_status", status);
        } else if ("ACTIVE".equals(status)) {
            query.in("delivery_status", "WAITING_ACCEPT", "WAITING_PICKUP", "DELIVERING", "EXCEPTION");
        }
        return ordersMapper.selectList(query).stream().map(this::toVo).collect(Collectors.toList());
    }

    /**
     * 查询当前骑手自己的订单详情；订单不存在或不属于本人时统一按无权访问处理。
     */
    @Override
    public RiderOrderVO detail(Long riderId, Long orderId) {
        return toVo(requireOwnedOrder(riderId, orderId));
    }

    /** 骑手接受待确认任务，将任务推进为待取货并写入配送轨迹。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public RiderOrderVO accept(Long riderId, Long orderId) {
        Orders order = requireOwnedOrderForUpdate(riderId, orderId);
        if ("WAITING_PICKUP".equals(order.getDeliveryStatus())) return toVo(order);
        requireDeliveryStatus(order, "WAITING_ACCEPT", "只有待接单任务可以接受");
        order.setDeliveryStatus("WAITING_PICKUP");
        updateOrder(order);
        recordEvent(orderId, riderId, "ACCEPTED", null, "RIDER", riderId);
        return toVo(order);
    }

    /** 骑手拒绝待确认任务，记录原因、解除骑手关系并恢复可接单状态。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reject(Long riderId, Long orderId, String reason) {
        Orders order = requireOrderForUpdate(orderId);
        if (!riderId.equals(order.getRiderId())) {
            if (order.getRiderId() == null && hasEvent(orderId, riderId, "REJECTED")) return;
            throw new BusinessException("RIDER_ORDER_FORBIDDEN", "该配送任务不存在或不属于当前骑手");
        }
        requireDeliveryStatus(order, "WAITING_ACCEPT", "只有待接单任务可以拒绝");
        recordEvent(orderId, riderId, "REJECTED", reason.trim(), "RIDER", riderId);
        order.setRiderId(null);
        order.setDeliveryStatus(null);
        order.setRiderAssignedTime(null);
        order.setDeliveryExceptionReason(null);
        updateOrder(order);
        releaseRiderWhenIdle(riderId);
    }

    /**
     * 将待取货任务推进到配送中，同时记录取货时间和订单开始配送时间。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public RiderOrderVO pickup(Long riderId, Long orderId) {
        Orders order = requireOwnedOrderForUpdate(riderId, orderId);
        if ("DELIVERING".equals(order.getDeliveryStatus())) return toVo(order);
        requireDeliveryStatus(order, "WAITING_PICKUP", "只有待取货订单可以确认取货");
        LocalDateTime now = LocalDateTime.now();
        order.setDeliveryStatus("DELIVERING");
        order.setStatus("DELIVERING");
        order.setPickupTime(now);
        order.setDeliveryTime(now);
        order.setDeliveryExceptionReason(null);
        updateOrder(order);
        recordEvent(orderId, riderId, "PICKED_UP", null, "RIDER", riderId);
        return toVo(order);
    }

    /**
     * 将配送中任务推进到已完成，记录完成时间，并在没有其他活动任务时释放骑手。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public RiderOrderVO complete(Long riderId, Long orderId) {
        Orders order = requireOwnedOrderForUpdate(riderId, orderId);
        if ("COMPLETED".equals(order.getDeliveryStatus())) return toVo(order);
        requireDeliveryStatus(order, "DELIVERING", "只有配送中的订单可以确认送达");
        order.setDeliveryStatus("COMPLETED");
        order.setStatus("COMPLETED");
        order.setCompleteTime(LocalDateTime.now());
        order.setDeliveryExceptionReason(null);
        updateOrder(order);
        recordEvent(orderId, riderId, "COMPLETED", null, "RIDER", riderId);
        releaseRiderWhenIdle(riderId);
        return toVo(order);
    }

    /**
     * 保存骑手上报的异常原因并把配送状态标记为异常，保留订单业务状态供管理员处理。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public RiderOrderVO reportException(Long riderId, Long orderId, String reason) {
        Orders order = requireOwnedOrderForUpdate(riderId, orderId);
        if ("EXCEPTION".equals(order.getDeliveryStatus())) return toVo(order);
        if (!Arrays.asList("WAITING_PICKUP", "DELIVERING").contains(order.getDeliveryStatus())) {
            throw new BusinessException("INVALID_DELIVERY_STATUS", "当前配送状态不能上报异常");
        }
        order.setDeliveryStatus("EXCEPTION");
        order.setDeliveryExceptionReason(reason.trim());
        updateOrder(order);
        recordEvent(orderId, riderId, "EXCEPTION_REPORTED", reason.trim(), "RIDER", riderId);
        return toVo(order);
    }

    /** 校验活动任务后切换骑手在线状态，BUSY 始终由未完成配送任务自动决定。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public RiderVO updateWorkStatus(Long riderId, String workStatus) {
        Rider rider = riderService.getByIdForUpdate(riderId);
        if (rider == null || !Integer.valueOf(1).equals(rider.getStatus())) {
            throw new BusinessException("RIDER_NOT_FOUND", "骑手不存在或账号已禁用");
        }
        long activeCount = activeTaskCount(riderId);
        if ("OFFLINE".equals(workStatus) && activeCount > 0) {
            throw new BusinessException("RIDER_HAS_ACTIVE_TASKS", "仍有配送任务时不能离线");
        }
        rider.setWorkStatus(activeCount > 0 ? "BUSY" : workStatus);
        riderService.updateById(rider);
        return RiderVO.builder().id(rider.getId()).name(rider.getName()).phone(rider.getPhone())
                .avatarUrl(rider.getAvatarUrl()).workStatus(rider.getWorkStatus()).status(rider.getStatus())
                .lastLoginTime(rider.getLastLoginTime()).createTime(rider.getCreateTime())
                .updateTime(rider.getUpdateTime()).build();
    }

    /** 返回基于真实订单数据的骑手统计，不再展示静态配送费或评分。 */
    @Override
    public RiderStatsVO stats(Long riderId) {
        Long completed = ordersMapper.selectCount(new QueryWrapper<Orders>().eq("rider_id", riderId)
                .eq("delivery_status", "COMPLETED").ge("complete_time", LocalDate.now().atStartOfDay()));
        Long exceptions = ordersMapper.selectCount(new QueryWrapper<Orders>().eq("rider_id", riderId)
                .eq("delivery_status", "EXCEPTION"));
        return RiderStatsVO.builder().completedToday(completed == null ? 0L : completed)
                .activeTaskCount(activeTaskCount(riderId)).exceptionTaskCount(exceptions == null ? 0L : exceptions).build();
    }

    /** 查询订单，不存在时抛出统一业务异常。 */
    private Orders requireOrder(Long orderId) {
        Orders order = ordersMapper.selectById(orderId);
        if (order == null) throw new BusinessException("ORDER_NOT_FOUND", "订单不存在");
        return order;
    }

    /** 加排他锁查询订单，保证并发状态动作按顺序执行。 */
    private Orders requireOrderForUpdate(Long orderId) {
        Orders order = ordersMapper.selectByIdForUpdate(orderId);
        if (order == null) throw new BusinessException("ORDER_NOT_FOUND", "订单不存在");
        return order;
    }

    /** 校验配送任务属于当前骑手。 */
    private Orders requireOwnedOrder(Long riderId, Long orderId) {
        Orders order = requireOrder(orderId);
        if (!riderId.equals(order.getRiderId())) {
            throw new BusinessException("RIDER_ORDER_FORBIDDEN", "该配送任务不存在或不属于当前骑手");
        }
        return order;
    }

    /** 加锁并校验任务属于当前骑手。 */
    private Orders requireOwnedOrderForUpdate(Long riderId, Long orderId) {
        Orders order = requireOrderForUpdate(orderId);
        if (!riderId.equals(order.getRiderId())) {
            throw new BusinessException("RIDER_ORDER_FORBIDDEN", "该配送任务不存在或不属于当前骑手");
        }
        return order;
    }

    /** 校验订单当前配送状态符合动作前置条件。 */
    private void requireDeliveryStatus(Orders order, String expected, String message) {
        if (!expected.equals(order.getDeliveryStatus())) {
            throw new BusinessException("INVALID_DELIVERY_STATUS", message);
        }
    }

    /** 校验客户端配送状态筛选值。 */
    private void validateDeliveryStatus(String status) {
        if (!DELIVERY_STATUSES.contains(status)) {
            throw new BusinessException("INVALID_DELIVERY_STATUS", "配送状态不正确");
        }
    }

    /** 使用订单乐观锁更新状态并将冲突转换为业务错误。 */
    private void updateOrder(Orders order) {
        if (ordersMapper.updateById(order) != 1) {
            throw new BusinessException("ORDER_UPDATE_CONFLICT", "订单状态已变化，请刷新后重试");
        }
    }

    /** 骑手没有活动任务时把工作状态恢复为可接单。 */
    private void releaseRiderWhenIdle(Long riderId) {
        long activeCount = activeTaskCount(riderId);
        if (activeCount == 0L) {
            Rider rider = riderService.getByIdForUpdate(riderId);
            if (rider != null) {
                rider.setWorkStatus("AVAILABLE");
                riderService.updateById(rider);
            }
        }
    }

    /** 统计骑手待接受、待取货、配送中和异常任务数量。 */
    private long activeTaskCount(Long riderId) {
        Long activeCount = ordersMapper.selectCount(new QueryWrapper<Orders>()
                .eq("rider_id", riderId)
                .in("delivery_status", "WAITING_ACCEPT", "WAITING_PICKUP", "DELIVERING", "EXCEPTION"));
        return activeCount == null ? 0L : activeCount;
    }

    /** 写入一条不可变配送事件。 */
    private void recordEvent(Long orderId, Long riderId, String eventType, String reason,
                             String operatorType, Long operatorId) {
        deliveryEventMapper.insert(DeliveryEvent.builder().orderId(orderId).riderId(riderId)
                .eventType(eventType).reason(reason).operatorType(operatorType).operatorId(operatorId)
                .createTime(LocalDateTime.now()).build());
    }

    /** 判断指定骑手是否已经对订单执行过某动作，用于拒单等请求的幂等重试。 */
    private boolean hasEvent(Long orderId, Long riderId, String eventType) {
        Long count = deliveryEventMapper.selectCount(new QueryWrapper<DeliveryEvent>()
                .eq("order_id", orderId).eq("rider_id", riderId).eq("event_type", eventType));
        return count != null && count > 0;
    }

    /** 聚合订单和商品快照，转换为骑手端任务视图。 */
    private RiderOrderVO toVo(Orders order) {
        List<OrderItem> orderItems = orderItemMapper.selectList(
                new QueryWrapper<OrderItem>().eq("order_id", order.getId()).orderByAsc("id"));
        List<RiderOrderItemVO> items = orderItems == null ? Collections.emptyList() : orderItems.stream()
                .map(item -> RiderOrderItemVO.builder()
                        .name(item.getDrugName())
                        .specification(item.getSkuSpecification())
                        .quantity(item.getQuantity())
                        .build())
                .collect(Collectors.toList());
        LocalDateTime expected = order.getOrderTime() == null ? null : order.getOrderTime().plusMinutes(60);
        List<DeliveryEventVO> events = deliveryEventMapper.selectList(new QueryWrapper<DeliveryEvent>()
                        .eq("order_id", order.getId()).orderByAsc("create_time", "id")).stream()
                .map(event -> DeliveryEventVO.builder().eventType(event.getEventType()).reason(event.getReason())
                        .createTime(event.getCreateTime()).build()).collect(Collectors.toList());
        return RiderOrderVO.builder()
                .id(order.getId())
                .orderNo(order.getOrderNo())
                .status(order.getDeliveryStatus())
                .storeName(storeName)
                .storeAddress(storeAddress)
                .consignee(order.getConsignee())
                .phone(order.getPhone())
                .address(order.getAddressSnapshot())
                .distance(null)
                .deliveryFee(order.getDeliveryFee())
                .expectedTime(expected == null ? null : expected.format(EXPECTED_TIME_FORMAT))
                .remark(order.getUserRemark())
                .exceptionReason(order.getDeliveryExceptionReason())
                .assignedTime(order.getRiderAssignedTime())
                .events(events)
                .items(items)
                .build();
    }
}
