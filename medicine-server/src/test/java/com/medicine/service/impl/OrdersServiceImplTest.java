package com.medicine.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.medicine.common.exception.BusinessException;
import com.medicine.mapper.DrugSkuMapper;
import com.medicine.mapper.DrugSpuMapper;
import com.medicine.mapper.OrderItemMapper;
import com.medicine.mapper.OrdersMapper;
import com.medicine.mapper.InventoryChangeMapper;
import com.medicine.mapper.DeliveryEventMapper;
import com.medicine.mapper.ShoppingCartMapper;
import com.medicine.mapper.UserAddressMapper;
import com.medicine.pojo.entity.OrderItem;
import com.medicine.pojo.entity.Orders;
import com.medicine.pojo.entity.InventoryChange;
import com.medicine.pojo.vo.UserOrderVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 验证订单模拟退款的状态与库存事务规则。 */
@ExtendWith(MockitoExtension.class)
class OrdersServiceImplTest {
    @Mock private OrdersMapper ordersMapper;
    @Mock private OrderItemMapper orderItemMapper;
    @Mock private ShoppingCartMapper cartMapper;
    @Mock private UserAddressMapper addressMapper;
    @Mock private DrugSkuMapper skuMapper;
    @Mock private DrugSpuMapper spuMapper;
    @Mock private InventoryChangeMapper inventoryChangeMapper;
    @Mock private DeliveryEventMapper deliveryEventMapper;
    private OrdersServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new OrdersServiceImpl(ordersMapper, orderItemMapper, cartMapper, addressMapper, skuMapper, spuMapper,
                inventoryChangeMapper, deliveryEventMapper);
        org.mockito.Mockito.lenient().when(deliveryEventMapper.selectList(any(Wrapper.class)))
                .thenReturn(Collections.emptyList());
    }

    @Test
    void shouldRefundUnassignedPaidOrderAndRestoreStock() {
        Orders order = Orders.builder().id(8L).status("PENDING_PROCESSING").payStatus("PAID")
                .totalAmount(new BigDecimal("25.00")).version(0).build();
        OrderItem item = OrderItem.builder().id(1L).orderId(8L).skuId(3L).quantity(2).build();
        when(ordersMapper.selectByIdForUpdate(8L)).thenReturn(order);
        when(orderItemMapper.selectList(any(Wrapper.class))).thenReturn(Collections.singletonList(item));
        when(ordersMapper.updateById(order)).thenReturn(1);
        when(skuMapper.restoreStock(3L, 2)).thenReturn(1);

        UserOrderVO result = service.refund(8L, "用户不再需要");

        assertEquals("REFUNDED", result.getStatus());
        assertEquals("REFUNDED", result.getPayStatus());
        assertEquals(new BigDecimal("25.00"), result.getRefundAmount());
        assertNotNull(result.getRefundTime());
        verify(skuMapper).restoreStock(3L, 2);
        verify(inventoryChangeMapper).insert(any(InventoryChange.class));
    }

    @Test
    void shouldRejectRefundAfterRiderWasAssigned() {
        Orders order = Orders.builder().id(8L).status("PENDING_PROCESSING").payStatus("PAID")
                .riderId(2L).deliveryStatus("WAITING_PICKUP").build();
        when(ordersMapper.selectByIdForUpdate(8L)).thenReturn(order);

        BusinessException exception = assertThrows(BusinessException.class, () -> service.refund(8L, "测试"));

        assertEquals("ORDER_ALREADY_DELIVERING", exception.getCode());
    }

    @Test
    void shouldPreparePendingOrder() {
        Orders order = Orders.builder().id(8L).status("PENDING_PROCESSING").version(0).build();
        when(ordersMapper.selectByIdForUpdate(8L)).thenReturn(order);
        when(ordersMapper.updateById(order)).thenReturn(1);
        when(orderItemMapper.selectList(any(Wrapper.class))).thenReturn(Collections.emptyList());

        UserOrderVO result = service.prepare(8L);

        assertEquals("PREPARING", result.getStatus());
        assertNotNull(result.getPrepareTime());
        verify(deliveryEventMapper).insert(any(com.medicine.pojo.entity.DeliveryEvent.class));
    }

    @Test
    void shouldCancelOwnedOrderAndRestoreStock() {
        Orders order = Orders.builder().id(8L).userId(5L).status("PREPARING").payStatus("PAID")
                .totalAmount(new BigDecimal("25.00")).version(0).build();
        OrderItem item = OrderItem.builder().id(1L).orderId(8L).skuId(3L).quantity(2).build();
        when(ordersMapper.selectByIdForUpdate(8L)).thenReturn(order);
        when(orderItemMapper.selectList(any(Wrapper.class))).thenReturn(Collections.singletonList(item));
        when(ordersMapper.updateById(order)).thenReturn(1);
        when(skuMapper.restoreStock(3L, 2)).thenReturn(1);

        UserOrderVO result = service.cancelByUser(5L, 8L, "买错规格");

        assertEquals("CANCELLED", result.getStatus());
        assertEquals("REFUNDED", result.getPayStatus());
        assertEquals("买错规格", result.getCancelReason());
        assertNotNull(result.getCancelTime());
        verify(inventoryChangeMapper).insert(any(InventoryChange.class));
    }
}
