package com.medicine.cloud.order.service;

import com.medicine.cloud.contract.inventory.InventoryReservationResponse;
import com.medicine.cloud.order.client.InventoryClient;
import com.medicine.cloud.order.entity.OrderEntity;
import com.medicine.cloud.order.mapper.OrderMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class OrderReconciliationService {
    private static final Logger LOGGER = LoggerFactory.getLogger(OrderReconciliationService.class);
    private final OrderMapper orderMapper;
    private final InventoryClient inventoryClient;
    private final OrderPersistenceService persistenceService;

    public OrderReconciliationService(OrderMapper orderMapper,
                                      InventoryClient inventoryClient,
                                      OrderPersistenceService persistenceService) {
        this.orderMapper = orderMapper;
        this.inventoryClient = inventoryClient;
        this.persistenceService = persistenceService;
    }

    public String reconcile(Long orderId) {
        OrderEntity order = orderMapper.selectById(orderId);
        if (order == null || !"INVENTORY_EXCEPTION".equals(order.getStatus())) return "SKIPPED";
        if (order.getInventoryReservationNo() == null) {
            LOGGER.error("Inventory exception order {} has no reservation number", orderId);
            return "MISSING_RESERVATION";
        }

        InventoryReservationResponse reservation =
                inventoryClient.reservation(order.getInventoryReservationNo());
        if ("RESERVED".equals(reservation.getStatus())) {
            reservation = inventoryClient.confirm(order.getInventoryReservationNo());
        }
        if ("CONFIRMED".equals(reservation.getStatus())) {
            persistenceService.markPaidAndAppendEvent(orderId, "ORDER_PAID");
            return "PAID";
        }
        if ("RELEASED".equals(reservation.getStatus())) {
            persistenceService.markCancelledAfterReservationRelease(orderId, "库存预占已释放，异常订单自动关闭");
            return "CANCELLED";
        }
        return "PENDING";
    }
}
