package com.medicine.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.medicine.common.exception.BusinessException;
import com.medicine.mapper.DrugCategoryMapper;
import com.medicine.mapper.DrugCategoryRelationMapper;
import com.medicine.mapper.DrugImageMapper;
import com.medicine.mapper.DrugSkuMapper;
import com.medicine.mapper.DrugSpuMapper;
import com.medicine.pojo.entity.DrugCategory;
import com.medicine.pojo.entity.DrugCategoryRelation;
import com.medicine.pojo.entity.DrugImage;
import com.medicine.pojo.entity.DrugSku;
import com.medicine.pojo.entity.DrugSpu;
import com.medicine.pojo.vo.PageVO;
import com.medicine.pojo.vo.UserDrugDetailVO;
import com.medicine.pojo.vo.UserDrugListItemVO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserDrugCatalogServiceImplTest {

    @Mock
    private DrugSpuMapper spuMapper;
    @Mock
    private DrugSkuMapper skuMapper;
    @Mock
    private DrugCategoryMapper categoryMapper;
    @Mock
    private DrugCategoryRelationMapper relationMapper;
    @Mock
    private DrugImageMapper imageMapper;

    private UserDrugCatalogServiceImpl service;

    @BeforeEach
    void setUp() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        initTableInfo(configuration, DrugCategory.class);
        initTableInfo(configuration, DrugCategoryRelation.class);
        initTableInfo(configuration, DrugSku.class);
        initTableInfo(configuration, DrugImage.class);
        service = new UserDrugCatalogServiceImpl(
                spuMapper, skuMapper, categoryMapper, relationMapper, imageMapper);
    }

    @Test
    void shouldPageByParentCategoryAndPreferInStockSku() {
        DrugCategory parent = DrugCategory.builder().id(1L).parentId(0L).name("感冒用药").sort(1).status(1).build();
        DrugCategory child = DrugCategory.builder().id(2L).parentId(1L).name("儿童感冒药").sort(2).status(1).build();
        when(categoryMapper.selectList(any(Wrapper.class))).thenReturn(Arrays.asList(parent, child));
        Page<Long> idPage = new Page<Long>(1, 12, 1);
        idPage.setRecords(Collections.singletonList(100L));
        when(spuMapper.selectUserCatalogSpuIdPage(any(Page.class), anyList(), anyList(), eq("priceAsc")))
                .thenReturn(idPage);
        when(spuMapper.selectByIds(anyList())).thenReturn(Collections.singletonList(
                DrugSpu.builder().id(100L).spuCode("SPU-100").genericName("测试感冒药")
                        .status("ON_SALE").salesCount(5L).build()));
        when(skuMapper.selectList(any(Wrapper.class))).thenReturn(Arrays.asList(
                sku(1L, 100L, "小盒", "5.00", 0, 0),
                sku(2L, 100L, "大盒", "10.00", 10, 2)));
        when(relationMapper.selectList(any(Wrapper.class))).thenReturn(Collections.singletonList(
                DrugCategoryRelation.builder().id(1L).spuId(100L).categoryId(2L).build()));
        when(imageMapper.selectList(any(Wrapper.class))).thenReturn(Collections.singletonList(
                DrugImage.builder().id(8L).spuId(100L).imageType("MAIN").sort(0).build()));

        PageVO<UserDrugListItemVO> result = service.page(1L, "感冒 儿童", "priceAsc", 1, 12);

        assertEquals(1L, result.getTotal());
        assertEquals(2L, result.getRecords().get(0).getPreferredSku().getId());
        assertTrue(result.getRecords().get(0).getInStock());
        assertEquals("/api/user/catalog/images/8/content", result.getRecords().get(0).getCoverImageUrl());

        ArgumentCaptor<List<Long>> categoryCaptor = ArgumentCaptor.forClass(List.class);
        ArgumentCaptor<List<String>> keywordCaptor = ArgumentCaptor.forClass(List.class);
        verify(spuMapper).selectUserCatalogSpuIdPage(any(Page.class), categoryCaptor.capture(),
                keywordCaptor.capture(), eq("priceAsc"));
        assertEquals(Arrays.asList(1L, 2L), categoryCaptor.getValue());
        assertEquals(Arrays.asList("感冒", "儿童"), keywordCaptor.getValue());
    }

    @Test
    void shouldExposeOutOfStockState() {
        when(categoryMapper.selectList(any(Wrapper.class))).thenReturn(Collections.singletonList(
                DrugCategory.builder().id(1L).parentId(0L).status(1).build()));
        Page<Long> idPage = new Page<Long>(1, 12, 1);
        idPage.setRecords(Collections.singletonList(100L));
        when(spuMapper.selectUserCatalogSpuIdPage(any(Page.class), anyList(), anyList(), eq("default")))
                .thenReturn(idPage);
        when(spuMapper.selectByIds(anyList())).thenReturn(Collections.singletonList(
                DrugSpu.builder().id(100L).genericName("缺货药品").status("ON_SALE").build()));
        when(skuMapper.selectList(any(Wrapper.class))).thenReturn(Collections.singletonList(
                sku(1L, 100L, "一盒", "8.00", 5, 5)));
        when(relationMapper.selectList(any(Wrapper.class))).thenReturn(Collections.singletonList(
                DrugCategoryRelation.builder().spuId(100L).categoryId(1L).build()));
        when(imageMapper.selectList(any(Wrapper.class))).thenReturn(Collections.emptyList());

        UserDrugListItemVO result = service.page(null, null, null, 1, 12).getRecords().get(0);

        assertFalse(result.getInStock());
        assertFalse(result.getPreferredSku().getInStock());
        assertEquals(0, result.getPreferredSku().getAvailableStock());
    }

    @Test
    void shouldReturnAggregatedDetailAndRejectOffSaleDrug() {
        DrugSpu spu = DrugSpu.builder().id(100L).genericName("测试药品").status("ON_SALE").build();
        when(spuMapper.selectById(100L)).thenReturn(spu);
        when(categoryMapper.selectList(any(Wrapper.class))).thenReturn(Collections.singletonList(
                DrugCategory.builder().id(1L).parentId(0L).name("常用药").sort(1).status(1).build()));
        when(relationMapper.selectList(any(Wrapper.class))).thenReturn(Collections.singletonList(
                DrugCategoryRelation.builder().spuId(100L).categoryId(1L).build()));
        when(skuMapper.selectList(any(Wrapper.class))).thenReturn(Collections.singletonList(
                sku(1L, 100L, "一盒", "8.00", 5, 0)));
        when(imageMapper.selectList(any(Wrapper.class))).thenReturn(Collections.emptyList());

        UserDrugDetailVO detail = service.detail(100L);

        assertEquals("测试药品", detail.getSpu().getGenericName());
        assertEquals("常用药", detail.getCategories().get(0).getName());
        assertEquals(5, detail.getSkus().get(0).getAvailableStock());

        when(spuMapper.selectById(200L)).thenReturn(DrugSpu.builder().id(200L).status("OFF_SALE").build());
        BusinessException exception = assertThrows(BusinessException.class, () -> service.detail(200L));
        assertEquals("DRUG_NOT_AVAILABLE", exception.getCode());
    }

    private DrugSku sku(Long id, Long spuId, String specification, String price, int stock, int locked) {
        return DrugSku.builder().id(id).spuId(spuId).specification(specification).packageUnit("盒")
                .salePrice(new BigDecimal(price)).stockQuantity(stock).lockedQuantity(locked)
                .status(1).sort(0).build();
    }

    private void initTableInfo(MybatisConfiguration configuration, Class<?> entityClass) {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, entityClass.getName()), entityClass);
    }
}
