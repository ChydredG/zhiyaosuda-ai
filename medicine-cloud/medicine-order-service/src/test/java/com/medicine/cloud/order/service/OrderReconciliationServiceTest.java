package com.medicine.cloud.order.service;

import com.medicine.cloud.contract.inventory.InventoryReservationResponse;
import com.medicine.cloud.order.client.InventoryClient;
import com.medicine.cloud.order.entity.OrderEntity;
import com.medicine.cloud.order.mapper.OrderMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderReconciliationServiceTest {
    private final OrderMapper orderMapper = mock(OrderMapper.class);
    private final InventoryClient inventoryClient = mock(InventoryClient.class);
    private final OrderPersistenceService persistenceService = mock(OrderPersistenceService.class);
    private final OrderReconciliationService service =
            new OrderReconciliationService(orderMapper, inventoryClient, persistenceService);

    @Test
    void confirmedReservationRepairsOrderAndWritesPaidEvent() {
        OrderEntity order = exceptionOrder(7L, "reservation-7");
        when(orderMapper.selectById(7L)).thenReturn(order);
        when(inventoryClient.reservation("reservation-7"))
                .thenReturn(new InventoryReservationResponse("reservation-7", "ORDER:k", "CONFIRMED"));

        assertThat(service.reconcile(7L)).isEqualTo("PAID");
        verify(persistenceService).markPaidAndAppendEvent(7L, "ORDER_PAID");
    }

    @Test
    void releasedReservationClosesUnpaidExceptionOrder() {
        OrderEntity order = exceptionOrder(8L, "reservation-8");
        when(orderMapper.selectById(8L)).thenReturn(order);
        when(inventoryClient.reservation("reservation-8"))
                .thenReturn(new InventoryReservationResponse("reservation-8", "ORDER:k2", "RELEASED"));

        assertThat(service.reconcile(8L)).isEqualTo("CANCELLED");
        verify(persistenceService).markCancelledAfterReservationRelease(
                8L, "库存预占已释放，异常订单自动关闭");
    }

    private OrderEntity exceptionOrder(Long id, String reservationNo) {
        OrderEntity order = new OrderEntity();
        order.setId(id);
        order.setStatus("INVENTORY_EXCEPTION");
        order.setInventoryReservationNo(reservationNo);
        return order;
    }
}
