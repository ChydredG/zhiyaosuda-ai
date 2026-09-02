package com.medicine.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.medicine.common.exception.BusinessException;
import com.medicine.mapper.DrugCategoryMapper;
import com.medicine.pojo.entity.DrugCategory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DrugCategoryServiceImplTest {

    @Mock
    private DrugCategoryMapper mapper;

    private DrugCategoryServiceImpl service;

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "test"),
                DrugCategory.class);
        service = new DrugCategoryServiceImpl();
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
    }

    @Test
    void shouldCascadeDisableAllDescendants() {
        DrugCategory parent = DrugCategory.builder().id(1L).parentId(0L).status(1).build();
        DrugCategory child = DrugCategory.builder().id(2L).parentId(1L).status(1).build();
        DrugCategory grandchild = DrugCategory.builder().id(3L).parentId(2L).status(1).build();
        DrugCategory update = DrugCategory.builder().parentId(0L).name("感冒用药")
                .code("COLD").sort(0).status(0).build();
        when(mapper.selectById(1L)).thenReturn(parent, update);
        when(mapper.updateById(any(DrugCategory.class))).thenReturn(1);
        when(mapper.selectList(any())).thenReturn(Arrays.asList(parent, child, grandchild));
        when(mapper.update(isNull(), any(Wrapper.class))).thenReturn(2);

        DrugCategory result = service.updateWithHierarchyRules(1L, update);

        assertEquals(0, result.getStatus());
        verify(mapper).update(isNull(), any(Wrapper.class));
    }

    @Test
    void shouldRejectEnablingChildUnderDisabledParent() {
        DrugCategory child = DrugCategory.builder().id(2L).parentId(1L).status(0).build();
        DrugCategory parent = DrugCategory.builder().id(1L).parentId(0L).status(0).build();
        DrugCategory update = DrugCategory.builder().parentId(1L).name("儿童感冒药")
                .code("CHILD_COLD").sort(0).status(1).build();
        when(mapper.selectById(2L)).thenReturn(child);
        when(mapper.selectById(1L)).thenReturn(parent);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.updateWithHierarchyRules(2L, update));

        assertEquals("DRUG_CATEGORY_PARENT_DISABLED", exception.getCode());
        verify(mapper, never()).updateById(any(DrugCategory.class));
    }
}
