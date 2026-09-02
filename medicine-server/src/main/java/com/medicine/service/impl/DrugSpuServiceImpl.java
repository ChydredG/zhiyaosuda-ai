package com.medicine.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.medicine.common.exception.BusinessException;
import com.medicine.mapper.DrugCategoryMapper;
import com.medicine.mapper.DrugCategoryRelationMapper;
import com.medicine.mapper.DrugSpuMapper;
import com.medicine.pojo.entity.DrugCategory;
import com.medicine.pojo.entity.DrugCategoryRelation;
import com.medicine.pojo.entity.DrugSpu;
import com.medicine.service.DrugSpuService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class DrugSpuServiceImpl extends ServiceImpl<DrugSpuMapper, DrugSpu> implements DrugSpuService {

    private final DrugCategoryMapper categoryMapper;
    private final DrugCategoryRelationMapper relationMapper;

    public DrugSpuServiceImpl(DrugCategoryMapper categoryMapper,
                              DrugCategoryRelationMapper relationMapper) {
        this.categoryMapper = categoryMapper;
        this.relationMapper = relationMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DrugSpu createWithCategories(DrugSpu drugSpu, List<Long> categoryIds) {
        List<Long> normalizedCategoryIds = validateCategoryIds(categoryIds);
        drugSpu.setId(null);
        if (!save(drugSpu)) {
            throw new BusinessException("DRUG_SPU_CREATE_FAILED", "药品新增失败");
        }
        insertRelations(drugSpu.getId(), normalizedCategoryIds);
        return getById(drugSpu.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DrugSpu updateWithCategories(Long id, DrugSpu drugSpu, List<Long> categoryIds) {
        if (getById(id) == null) {
            throw new BusinessException("DRUG_SPU_NOT_FOUND", "药品不存在");
        }
        List<Long> normalizedCategoryIds = validateCategoryIds(categoryIds);
        drugSpu.setId(id);
        if (!updateById(drugSpu)) {
            throw new BusinessException("DRUG_SPU_UPDATE_FAILED", "药品修改失败，数据可能已被其他请求更新");
        }
        replaceRelations(id, normalizedCategoryIds);
        return getById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void replaceCategories(Long id, List<Long> categoryIds) {
        if (getById(id) == null) {
            throw new BusinessException("DRUG_SPU_NOT_FOUND", "药品不存在");
        }
        replaceRelations(id, validateCategoryIds(categoryIds));
    }

    @Override
    public List<DrugSpu> listByCategoryId(Long categoryId) {
        List<DrugCategory> allCategories = categoryMapper.selectList(null);
        boolean categoryExists = allCategories.stream().anyMatch(category -> category.getId().equals(categoryId));
        if (!categoryExists) {
            throw new BusinessException("DRUG_CATEGORY_NOT_FOUND", "药品分类不存在或已被删除");
        }

        Set<Long> categoryIds = new LinkedHashSet<Long>();
        categoryIds.add(categoryId);
        boolean foundNewCategory;
        do {
            foundNewCategory = false;
            for (DrugCategory category : allCategories) {
                if (categoryIds.contains(category.getParentId()) && categoryIds.add(category.getId())) {
                    foundNewCategory = true;
                }
            }
        } while (foundNewCategory);
        return baseMapper.selectByCategoryIds(new ArrayList<Long>(categoryIds));
    }

    private List<Long> validateCategoryIds(List<Long> categoryIds) {
        if (categoryIds == null || categoryIds.isEmpty() || categoryIds.stream().anyMatch(id -> id == null)) {
            throw new BusinessException("DRUG_CATEGORY_REQUIRED", "请至少选择一个药品分类");
        }
        List<Long> normalizedIds = new LinkedHashSet<Long>(categoryIds).stream()
                .collect(Collectors.toList());
        Long existingCount = categoryMapper.selectCount(new LambdaQueryWrapper<DrugCategory>()
                .in(DrugCategory::getId, normalizedIds));
        if (existingCount == null || existingCount.longValue() != normalizedIds.size()) {
            throw new BusinessException("DRUG_CATEGORY_NOT_FOUND", "选择的药品分类不存在或已被删除");
        }
        return normalizedIds;
    }

    private void replaceRelations(Long spuId, List<Long> categoryIds) {
        List<DrugCategoryRelation> existing = relationMapper.selectList(
                new LambdaQueryWrapper<DrugCategoryRelation>()
                        .eq(DrugCategoryRelation::getSpuId, spuId));
        Set<Long> targetIds = new LinkedHashSet<Long>(categoryIds);
        Set<Long> existingIds = existing.stream()
                .map(DrugCategoryRelation::getCategoryId)
                .collect(Collectors.toSet());
        List<Long> relationIdsToDelete = existing.stream()
                .filter(relation -> !targetIds.contains(relation.getCategoryId()))
                .map(DrugCategoryRelation::getId)
                .collect(Collectors.toList());
        if (!relationIdsToDelete.isEmpty()) {
            relationMapper.deleteByIds(relationIdsToDelete);
        }
        List<Long> categoryIdsToInsert = categoryIds.stream()
                .filter(categoryId -> !existingIds.contains(categoryId))
                .collect(Collectors.toList());
        insertRelations(spuId, categoryIdsToInsert);
    }

    private void insertRelations(Long spuId, List<Long> categoryIds) {
        for (Long categoryId : categoryIds) {
            DrugCategoryRelation relation = DrugCategoryRelation.builder()
                    .spuId(spuId)
                    .categoryId(categoryId)
                    .build();
            if (relationMapper.insert(relation) != 1) {
                throw new BusinessException("DRUG_CATEGORY_RELATION_FAILED", "药品分类关联保存失败");
            }
        }
    }
}
