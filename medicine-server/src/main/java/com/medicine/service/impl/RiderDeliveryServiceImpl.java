package com.medicine.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.medicine.common.exception.BusinessException;
import com.medicine.mapper.OrderItemMapper;
import com.medicine.mapper.OrdersMapper;
import com.medicine.pojo.entity.OrderItem;
import com.medicine.pojo.entity.Orders;
import com.medicine.pojo.entity.Rider;
import com.medicine.pojo.vo.RiderOrderItemVO;
import com.medicine.pojo.vo.RiderOrderVO;
import com.medicine.service.RiderDeliveryService;
import com.medicine.service.RiderService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/** 骑手配送任务和状态机业务实现。 */
@Service
public class RiderDeliveryServiceImpl implements RiderDeliveryService {
    private static final List<String> DELIVERY_STATUSES = Arrays.asList(
            "WAITING_PICKUP", "DELIVERING", "COMPLETED", "EXCEPTION");
    private static final DateTimeFormatter EXPECTED_TIME_FORMAT = DateTimeFormatter.ofPattern("MM-dd HH:mm");

    private final OrdersMapper ordersMapper;
    private final OrderItemMapper orderItemMapper;
    private final RiderService riderService;
    private final String storeName;
    private final String storeAddress;

    public RiderDeliveryServiceImpl(OrdersMapper ordersMapper,
                                    OrderItemMapper orderItemMapper,
                                    RiderService riderService,
                                    @Value("${medicine.store.name:智药速达门店}") String storeName,
                                    @Value("${medicine.store.address:请联系管理员配置取货地址}") String storeAddress) {
        this.ordersMapper = ordersMapper;
        this.orderItemMapper = orderItemMapper;
        this.riderService = riderService;
        this.storeName = storeName;
        this.storeAddress = storeAddress;
    }

    /**
     * 校验订单和骑手后建立指派关系，将配送状态初始化为待取货，并把骑手标记为忙碌。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public RiderOrderVO assign(Long orderId, Long riderId) {
        Orders order = requireOrder(orderId);
        Rider rider = riderService.getById(riderId);
        if (rider == null || !Integer.valueOf(1).equals(rider.getStatus())) {
            throw new BusinessException("RIDER_UNAVAILABLE", "骑手不存在或账号已禁用");
        }
        if (Arrays.asList("COMPLETED", "CANCELLED", "REFUNDED").contains(order.getStatus())) {
            throw new BusinessException("ORDER_CANNOT_ASSIGN", "已完成、已取消或已退款订单不能指派骑手");
        }
        if (order.getRiderId() != null && !order.getRiderId().equals(riderId)
                && !"EXCEPTION".equals(order.getDeliveryStatus())) {
            throw new BusinessException("ORDER_ALREADY_ASSIGNED", "订单已经指派给其他骑手");
        }
        order.setRiderId(riderId);
        order.setDeliveryStatus("WAITING_PICKUP");
        order.setRiderAssignedTime(LocalDateTime.now());
        order.setDeliveryExceptionReason(null);
        updateOrder(order);
        rider.setWorkStatus("BUSY");
        riderService.updateById(rider);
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
            query.in("delivery_status", "WAITING_PICKUP", "DELIVERING", "EXCEPTION");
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

    /**
     * 将待取货任务推进到配送中，同时记录取货时间和订单开始配送时间。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public RiderOrderVO pickup(Long riderId, Long orderId) {
        Orders order = requireOwnedOrder(riderId, orderId);
        requireDeliveryStatus(order, "WAITING_PICKUP", "只有待取货订单可以确认取货");
        LocalDateTime now = LocalDateTime.now();
        order.setDeliveryStatus("DELIVERING");
        order.setStatus("DELIVERING");
        order.setPickupTime(now);
        order.setDeliveryTime(now);
        order.setDeliveryExceptionReason(null);
        updateOrder(order);
        return toVo(order);
    }

    /**
     * 将配送中任务推进到已完成，记录完成时间，并在没有其他活动任务时释放骑手。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public RiderOrderVO complete(Long riderId, Long orderId) {
        Orders order = requireOwnedOrder(riderId, orderId);
        requireDeliveryStatus(order, "DELIVERING", "只有配送中的订单可以确认送达");
        order.setDeliveryStatus("COMPLETED");
        order.setStatus("COMPLETED");
        order.setCompleteTime(LocalDateTime.now());
        order.setDeliveryExceptionReason(null);
        updateOrder(order);
        releaseRiderWhenIdle(riderId);
        return toVo(order);
    }

    /**
     * 保存骑手上报的异常原因并把配送状态标记为异常，保留订单业务状态供管理员处理。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public RiderOrderVO reportException(Long riderId, Long orderId, String reason) {
        Orders order = requireOwnedOrder(riderId, orderId);
        if (!Arrays.asList("WAITING_PICKUP", "DELIVERING").contains(order.getDeliveryStatus())) {
            throw new BusinessException("INVALID_DELIVERY_STATUS", "当前配送状态不能上报异常");
        }
        order.setDeliveryStatus("EXCEPTION");
        order.setDeliveryExceptionReason(reason.trim());
        updateOrder(order);
        return toVo(order);
    }

    /** 查询订单，不存在时抛出统一业务异常。 */
    private Orders requireOrder(Long orderId) {
        Orders order = ordersMapper.selectById(orderId);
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
        Long activeCount = ordersMapper.selectCount(new QueryWrapper<Orders>()
                .eq("rider_id", riderId)
                .in("delivery_status", "WAITING_PICKUP", "DELIVERING", "EXCEPTION"));
        if (activeCount != null && activeCount == 0L) {
            Rider rider = riderService.getById(riderId);
            if (rider != null) {
                rider.setWorkStatus("AVAILABLE");
                riderService.updateById(rider);
            }
        }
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
                .items(items)
                .build();
    }
}
