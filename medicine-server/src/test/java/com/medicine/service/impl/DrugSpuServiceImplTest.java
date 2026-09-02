package com.medicine.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.medicine.common.exception.BusinessException;
import com.medicine.mapper.DrugCategoryMapper;
import com.medicine.mapper.DrugCategoryRelationMapper;
import com.medicine.mapper.DrugSpuMapper;
import com.medicine.pojo.entity.DrugCategoryRelation;
import com.medicine.pojo.entity.DrugSpu;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DrugSpuServiceImplTest {

    @Mock
    private DrugSpuMapper spuMapper;
    @Mock
    private DrugCategoryMapper categoryMapper;
    @Mock
    private DrugCategoryRelationMapper relationMapper;

    private DrugSpuServiceImpl service;

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "test"),
                com.medicine.pojo.entity.DrugCategory.class);
        service = new DrugSpuServiceImpl(categoryMapper, relationMapper);
        ReflectionTestUtils.setField(service, "baseMapper", spuMapper);
    }

    @Test
    void shouldSaveSpuAndAllCategoryRelations() {
        DrugSpu entity = DrugSpu.builder().spuCode("SPU-001").genericName("测试药品").build();
        DrugSpu saved = DrugSpu.builder().id(100L).spuCode("SPU-001").genericName("测试药品").build();
        when(categoryMapper.selectCount(any())).thenReturn(2L);
        when(spuMapper.insert(any(DrugSpu.class))).thenAnswer(invocation -> {
            DrugSpu argument = invocation.getArgument(0);
            argument.setId(100L);
            return 1;
        });
        when(relationMapper.insert(any(DrugCategoryRelation.class))).thenReturn(1);
        when(spuMapper.selectById(100L)).thenReturn(saved);

        DrugSpu result = service.createWithCategories(entity, Arrays.asList(1L, 2L, 2L));

        assertEquals(100L, result.getId());
        verify(relationMapper, org.mockito.Mockito.times(2)).insert(any(DrugCategoryRelation.class));
    }

    @Test
    void shouldRequireAtLeastOneCategory() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.createWithCategories(new DrugSpu(), Collections.emptyList()));

        assertEquals("DRUG_CATEGORY_REQUIRED", exception.getCode());
    }
}
