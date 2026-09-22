package com.medicine.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.medicine.common.constant.OrderConstant;
import com.medicine.common.constant.RiderConstant;
import com.medicine.mapper.DrugSkuMapper;
import com.medicine.mapper.DrugSpuMapper;
import com.medicine.mapper.OrderItemMapper;
import com.medicine.mapper.OrdersMapper;
import com.medicine.mapper.RiderMapper;
import com.medicine.mapper.ShoppingCartMapper;
import com.medicine.mapper.UserAddressMapper;
import com.medicine.pojo.entity.OrderItem;
import com.medicine.pojo.entity.Orders;
import com.medicine.pojo.entity.Rider;
import com.medicine.pojo.vo.OrdersVO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrdersServiceImplTest {

    @Mock private OrdersMapper ordersMapper;
    @Mock private OrderItemMapper orderItemMapper;
    @Mock private ShoppingCartMapper cartMapper;
    @Mock private DrugSkuMapper skuMapper;
    @Mock private DrugSpuMapper spuMapper;
    @Mock private UserAddressMapper addressMapper;
    @Mock private RiderMapper riderMapper;

    private OrdersServiceImpl service;

    @BeforeEach
    void setUp() {
        initTableInfo(Orders.class);
        initTableInfo(Rider.class);
        service = new OrdersServiceImpl(ordersMapper, orderItemMapper, cartMapper,
                skuMapper, spuMapper, addressMapper, riderMapper);
    }

    @Test
    void shouldRefundPaidOrderAndReleaseLockedStock() {
        Orders paid = Orders.builder().id(1L).userId(7L).status(OrderConstant.PENDING_PROCESSING)
                .payStatus(OrderConstant.PAY_STATUS_PAID).paidAmount(new BigDecimal("28.80")).build();
        Orders refunded = Orders.builder().id(1L).userId(7L).status(OrderConstant.REFUNDED)
                .payStatus(OrderConstant.PAY_STATUS_REFUNDED).refundAmount(new BigDecimal("28.80")).build();
        OrderItem item = OrderItem.builder().orderId(1L).skuId(9L).quantity(2).build();
        when(ordersMapper.selectByIdForUpdate(1L)).thenReturn(paid);
        when(orderItemMapper.selectList(any(Wrapper.class))).thenReturn(Collections.singletonList(item));
        when(skuMapper.releaseLockedStock(9L, 2)).thenReturn(1);
        when(ordersMapper.update(isNull(), any(Wrapper.class))).thenReturn(1);
        when(ordersMapper.selectById(1L)).thenReturn(refunded);

        OrdersVO result = service.refundUserOrder(7L, 1L, "不再需要");

        assertEquals(OrderConstant.REFUNDED, result.getStatus());
        assertEquals(OrderConstant.PAY_STATUS_REFUNDED, result.getPayStatus());
        verify(skuMapper).releaseLockedStock(9L, 2);
    }

    @Test
    void shouldAssignOnlyAvailableRiderAndEnterDelivery() {
        Orders preparing = Orders.builder().id(1L).status(OrderConstant.PREPARING).build();
        Rider rider = Rider.builder().id(3L).name("测试骑手").phone("13800000000")
                .status(RiderConstant.AVAILABLE).build();
        Orders delivering = Orders.builder().id(1L).status(OrderConstant.DELIVERING)
                .riderId(3L).riderName("测试骑手").build();
        when(ordersMapper.selectByIdForUpdate(1L)).thenReturn(preparing);
        when(riderMapper.selectByIdForUpdate(3L)).thenReturn(rider);
        when(riderMapper.update(isNull(), any(Wrapper.class))).thenReturn(1);
        when(ordersMapper.update(isNull(), any(Wrapper.class))).thenReturn(1);
        when(ordersMapper.selectById(1L)).thenReturn(delivering);
        when(orderItemMapper.selectList(any(Wrapper.class))).thenReturn(Collections.emptyList());

        OrdersVO result = service.assignRider(1L, 3L);

        assertEquals(OrderConstant.DELIVERING, result.getStatus());
        assertEquals(3L, result.getRiderId());
    }

    private void initTableInfo(Class<?> entityClass) {
        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, entityClass.getName());
        assistant.setCurrentNamespace(entityClass.getName());
        TableInfoHelper.initTableInfo(assistant, entityClass);
    }
}
