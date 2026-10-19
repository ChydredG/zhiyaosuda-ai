package com.medicine.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.medicine.common.exception.BusinessException;
import com.medicine.mapper.OrderItemMapper;
import com.medicine.mapper.OrdersMapper;
import com.medicine.mapper.DeliveryEventMapper;
import com.medicine.pojo.entity.Orders;
import com.medicine.pojo.entity.DeliveryEvent;
import com.medicine.pojo.entity.Rider;
import com.medicine.pojo.vo.RiderOrderVO;
import com.medicine.service.RiderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;

/** 验证骑手指派、归属校验和配送状态机。 */
@ExtendWith(MockitoExtension.class)
class RiderDeliveryServiceImplTest {
    @Mock
    private OrdersMapper ordersMapper;
    @Mock
    private OrderItemMapper orderItemMapper;
    @Mock
    private RiderService riderService;
    @Mock
    private DeliveryEventMapper deliveryEventMapper;
    private RiderDeliveryServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new RiderDeliveryServiceImpl(
                ordersMapper, orderItemMapper, riderService, deliveryEventMapper, "测试门店", "测试取货地址");
        lenient().when(orderItemMapper.selectList(any(Wrapper.class))).thenReturn(Collections.emptyList());
        lenient().when(deliveryEventMapper.selectList(any(Wrapper.class))).thenReturn(Collections.emptyList());
    }

    @Test
    void shouldAssignAvailableRiderToOrder() {
        Orders order = Orders.builder().id(10L).orderNo("ORDER-10").status("PREPARING").build();
        Rider rider = Rider.builder().id(3L).status(1).workStatus("AVAILABLE").build();
        when(ordersMapper.selectByIdForUpdate(10L)).thenReturn(order);
        when(riderService.getByIdForUpdate(3L)).thenReturn(rider);
        when(ordersMapper.updateById(order)).thenReturn(1);

        RiderOrderVO result = service.assign(10L, 3L);

        assertEquals(3L, order.getRiderId());
        assertEquals("WAITING_ACCEPT", order.getDeliveryStatus());
        assertNotNull(order.getRiderAssignedTime());
        assertEquals("BUSY", rider.getWorkStatus());
        assertEquals("WAITING_ACCEPT", result.getStatus());
        verify(riderService).updateById(rider);
    }

    @Test
    void shouldRejectAssignmentBeforePreparation() {
        Orders order = Orders.builder().id(10L).status("PENDING_PROCESSING").build();
        Rider rider = Rider.builder().id(3L).status(1).workStatus("AVAILABLE").build();
        when(ordersMapper.selectByIdForUpdate(10L)).thenReturn(order);
        when(riderService.getByIdForUpdate(3L)).thenReturn(rider);

        BusinessException exception = assertThrows(BusinessException.class, () -> service.assign(10L, 3L));

        assertEquals("ORDER_CANNOT_ASSIGN", exception.getCode());
        verify(ordersMapper, never()).updateById(any(Orders.class));
    }

    @Test
    void shouldMoveWaitingOrderToDeliveringAfterPickup() {
        Orders order = Orders.builder().id(10L).riderId(3L).status("PENDING_PROCESSING")
                .deliveryStatus("WAITING_PICKUP").build();
        when(ordersMapper.selectByIdForUpdate(10L)).thenReturn(order);
        when(ordersMapper.updateById(order)).thenReturn(1);

        service.pickup(3L, 10L);

        assertEquals("DELIVERING", order.getDeliveryStatus());
        assertEquals("DELIVERING", order.getStatus());
        assertNotNull(order.getPickupTime());
    }

    @Test
    void shouldAcceptNewAssignmentBeforePickup() {
        Orders order = Orders.builder().id(10L).riderId(3L).status("PENDING_PROCESSING")
                .deliveryStatus("WAITING_ACCEPT").build();
        when(ordersMapper.selectByIdForUpdate(10L)).thenReturn(order);
        when(ordersMapper.updateById(order)).thenReturn(1);

        RiderOrderVO result = service.accept(3L, 10L);

        assertEquals("WAITING_PICKUP", result.getStatus());
        verify(deliveryEventMapper).insert(any(DeliveryEvent.class));
    }

    @Test
    void shouldReleaseAssignmentWhenRiderRejects() {
        Orders order = Orders.builder().id(10L).riderId(3L).status("PENDING_PROCESSING")
                .deliveryStatus("WAITING_ACCEPT").build();
        Rider rider = Rider.builder().id(3L).status(1).workStatus("BUSY").build();
        when(ordersMapper.selectByIdForUpdate(10L)).thenReturn(order);
        when(ordersMapper.updateById(order)).thenReturn(1);
        when(ordersMapper.selectCount(any(Wrapper.class))).thenReturn(0L);
        when(riderService.getByIdForUpdate(3L)).thenReturn(rider);

        service.reject(3L, 10L, "距离太远");

        assertNull(order.getRiderId());
        assertNull(order.getDeliveryStatus());
        assertEquals("AVAILABLE", rider.getWorkStatus());
        verify(deliveryEventMapper).insert(any(DeliveryEvent.class));
    }

    @Test
    void shouldTreatRepeatedRejectAsSuccessful() {
        Orders order = Orders.builder().id(10L).status("PENDING_PROCESSING").build();
        when(ordersMapper.selectByIdForUpdate(10L)).thenReturn(order);
        when(deliveryEventMapper.selectCount(any(Wrapper.class))).thenReturn(1L);

        assertDoesNotThrow(() -> service.reject(3L, 10L, "距离太远"));

        verify(ordersMapper, never()).updateById(any(Orders.class));
    }

    @Test
    void shouldRejectOrderOwnedByAnotherRider() {
        Orders order = Orders.builder().id(10L).riderId(9L).deliveryStatus("WAITING_PICKUP").build();
        when(ordersMapper.selectByIdForUpdate(10L)).thenReturn(order);

        BusinessException exception = assertThrows(BusinessException.class, () -> service.pickup(3L, 10L));

        assertEquals("RIDER_ORDER_FORBIDDEN", exception.getCode());
    }

    @Test
    void shouldCompleteDeliveringOrderAndReleaseIdleRider() {
        Orders order = Orders.builder().id(10L).riderId(3L).status("DELIVERING")
                .deliveryStatus("DELIVERING").build();
        Rider rider = Rider.builder().id(3L).status(1).workStatus("BUSY").build();
        when(ordersMapper.selectByIdForUpdate(10L)).thenReturn(order);
        when(ordersMapper.updateById(order)).thenReturn(1);
        when(ordersMapper.selectCount(any(Wrapper.class))).thenReturn(0L);
        when(riderService.getByIdForUpdate(3L)).thenReturn(rider);

        service.complete(3L, 10L);

        assertEquals("COMPLETED", order.getDeliveryStatus());
        assertEquals("COMPLETED", order.getStatus());
        assertEquals("AVAILABLE", rider.getWorkStatus());
        verify(riderService).updateById(rider);
    }
}
