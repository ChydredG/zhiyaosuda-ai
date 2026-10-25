package com.medicine.cloud.order.service;

import com.medicine.cloud.common.exception.BusinessException;
import com.medicine.cloud.contract.account.AddressSnapshot;
import com.medicine.cloud.contract.catalog.SkuSnapshot;
import com.medicine.cloud.order.entity.OrderEntity;
import com.medicine.cloud.order.entity.OrderItemEntity;
import com.medicine.cloud.order.mapper.OrderItemMapper;
import com.medicine.cloud.order.mapper.OrderMapper;
import com.medicine.cloud.order.mapper.ShoppingCartMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class OrderPersistenceService {
    private final OrderMapper orderMapper;
    private final OrderItemMapper itemMapper;
    private final ShoppingCartMapper cartMapper;
    private final OutboxService outboxService;

    public OrderPersistenceService(OrderMapper orderMapper, OrderItemMapper itemMapper,
                                   ShoppingCartMapper cartMapper, OutboxService outboxService) {
        this.orderMapper = orderMapper;
        this.itemMapper = itemMapper;
        this.cartMapper = cartMapper;
        this.outboxService = outboxService;
    }

    @Transactional
    public Long create(Long userId, String orderNo, String idempotencyKey, AddressSnapshot address,
                       List<OrderApplicationService.CheckoutLine> lines, BigDecimal goodsAmount,
                       BigDecimal deliveryFee, String reservationNo) {
        OrderEntity existing = orderMapper.selectByIdempotency(userId, idempotencyKey);
        if (existing != null) return existing.getId();

        OrderEntity order = new OrderEntity();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setStatus("INVENTORY_RESERVING");
        order.setPayStatus("UNPAID");
        order.setPaymentMethod("MOCK");
        order.setGoodsAmount(goodsAmount);
        order.setDeliveryFee(deliveryFee);
        order.setTotalAmount(goodsAmount.add(deliveryFee));
        order.setReceiverName(address.getReceiverName());
        order.setReceiverPhone(address.getReceiverPhone());
        order.setDeliveryAddress(address.getFullAddress());
        order.setIdempotencyKey(idempotencyKey);
        order.setInventoryReservationNo(reservationNo);
        order.setOrderTime(LocalDateTime.now());
        orderMapper.insert(order);

        for (OrderApplicationService.CheckoutLine line : lines) {
            SkuSnapshot sku = line.getSku();
            OrderItemEntity item = new OrderItemEntity();
            item.setOrderId(order.getId());
            item.setSpuId(sku.getSpuId());
            item.setSkuId(sku.getSkuId());
            item.setDrugNameSnapshot(sku.getDrugName());
            item.setSkuSnapshot(sku.getSpecification());
            item.setUnitPrice(sku.getSalePrice());
            item.setQuantity(line.getQuantity());
            item.setSubtotal(sku.getSalePrice().multiply(BigDecimal.valueOf(line.getQuantity())));
            itemMapper.insert(item);
        }
        cartMapper.deleteSelected(userId);
        return order.getId();
    }

    @Transactional
    public void markPaidAndAppendEvent(Long orderId, String eventType) {
        if (orderMapper.markPaid(orderId, "MOCK-" + orderId + "-" + System.currentTimeMillis()) != 1) {
            throw new BusinessException("ORDER_STATE_INVALID", "订单库存状态不能确认付款");
        }
        outboxService.append(eventType, orderId);
    }

    public void markInventoryException(Long orderId, String reason) {
        orderMapper.markInventoryException(orderId, reason);
    }

    @Transactional
    public void markCancelledAfterReservationRelease(Long orderId, String reason) {
        if (orderMapper.markCancelledAfterReservationRelease(orderId, reason) == 1) {
            outboxService.append("ORDER_CANCELLED", orderId);
        }
    }

    @Transactional
    public OrderEntity lockOwned(Long userId, Long orderId) {
        OrderEntity order = orderMapper.selectOwnedForUpdate(userId, orderId);
        if (order == null) throw new BusinessException("ORDER_NOT_FOUND", "订单不存在");
        return order;
    }
}
