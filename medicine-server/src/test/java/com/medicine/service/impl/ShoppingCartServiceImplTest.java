package com.medicine.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.medicine.common.exception.BusinessException;
import com.medicine.mapper.DrugImageMapper;
import com.medicine.mapper.DrugSkuMapper;
import com.medicine.mapper.DrugSpuMapper;
import com.medicine.mapper.ShoppingCartMapper;
import com.medicine.pojo.entity.DrugImage;
import com.medicine.pojo.entity.DrugSku;
import com.medicine.pojo.entity.DrugSpu;
import com.medicine.pojo.entity.ShoppingCart;
import com.medicine.pojo.vo.CartVO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShoppingCartServiceImplTest {

    @Mock
    private ShoppingCartMapper cartMapper;
    @Mock
    private DrugSkuMapper skuMapper;
    @Mock
    private DrugSpuMapper spuMapper;
    @Mock
    private DrugImageMapper imageMapper;

    private ShoppingCartServiceImpl service;

    @BeforeEach
    void setUp() {
        initTableInfo(ShoppingCart.class);
        initTableInfo(DrugSku.class);
        initTableInfo(DrugImage.class);
        service = new ShoppingCartServiceImpl(cartMapper, skuMapper, spuMapper, imageMapper);
    }

    @Test
    void shouldMergeRepeatedSkuAndReturnCurrentCart() {
        when(cartMapper.selectByUserAndSkuForUpdate(7L, 20L)).thenReturn(
                ShoppingCart.builder().id(5L).userId(7L).skuId(20L).quantity(2).selected(0).build());
        when(skuMapper.selectById(20L)).thenReturn(saleableSku(20L, 30));
        when(spuMapper.selectById(10L)).thenReturn(saleableSpu());
        when(cartMapper.selectList(any(Wrapper.class))).thenReturn(Collections.emptyList());

        CartVO result = service.add(7L, 20L, 1);

        assertEquals(0, result.getItemCount());
        verify(cartMapper).update(isNull(), any(Wrapper.class));
    }

    @Test
    void shouldRejectQuantityGreaterThanAvailableStock() {
        when(cartMapper.selectByUserAndSkuForUpdate(7L, 20L)).thenReturn(null);
        when(skuMapper.selectById(20L)).thenReturn(saleableSku(20L, 2));
        when(spuMapper.selectById(10L)).thenReturn(saleableSpu());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.add(7L, 20L, 3));

        assertEquals("CART_STOCK_NOT_ENOUGH", exception.getCode());
    }

    @Test
    void shouldKeepInvalidItemVisibleAndRejectCrossUserMutation() {
        ShoppingCart cart = ShoppingCart.builder()
                .id(5L).userId(7L).skuId(999L).quantity(2).selected(1).source("MANUAL").build();
        when(cartMapper.selectList(any(Wrapper.class))).thenReturn(Collections.singletonList(cart));
        when(skuMapper.selectByIds(anyList())).thenReturn(Collections.emptyList());

        CartVO result = service.getCart(7L);

        assertFalse(result.getItems().get(0).getValid());
        assertEquals("药品规格已删除", result.getItems().get(0).getInvalidReason());

        when(cartMapper.selectOwnedByIdForUpdate(8L, 5L)).thenReturn(null);
        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.updateQuantity(8L, 5L, 1));
        assertEquals("CART_ITEM_NOT_FOUND", exception.getCode());
    }

    private DrugSku saleableSku(Long id, int stock) {
        return DrugSku.builder()
                .id(id).spuId(10L).salePrice(new BigDecimal("12.80"))
                .stockQuantity(stock).lockedQuantity(0).minPurchaseQuantity(1)
                .maxPurchaseQuantity(5).status(1).sort(0).build();
    }

    private DrugSpu saleableSpu() {
        return DrugSpu.builder().id(10L).genericName("测试药品").status("ON_SALE").build();
    }

    private void initTableInfo(Class<?> entityClass) {
        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, entityClass.getName());
        assistant.setCurrentNamespace(entityClass.getName());
        TableInfoHelper.initTableInfo(assistant, entityClass);
    }
}
