package com.medicine.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.medicine.common.exception.BusinessException;
import com.medicine.mapper.DrugCategoryMapper;
import com.medicine.pojo.entity.DrugCategory;
import com.medicine.service.DrugCategoryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class DrugCategoryServiceImpl extends ServiceImpl<DrugCategoryMapper, DrugCategory> implements DrugCategoryService {

    /**
     * 创建分类（带层级）
     * @param category
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public DrugCategory createWithHierarchyRules(DrugCategory category) {
        category.setId(null);
        normalizeParentAndStatus(category, null);
        if (!save(category)) {
            throw new BusinessException("DRUG_CATEGORY_CREATE_FAILED", "药品分类新增失败");
        }
        return getById(category.getId());
    }

    /**
     * 更新分类层级
     * @param id
     * @param category
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public DrugCategory updateWithHierarchyRules(Long id, DrugCategory category) {
        DrugCategory existing = getById(id);
        if (existing == null) {
            throw new BusinessException("DRUG_CATEGORY_NOT_FOUND", "药品分类不存在");
        }
        category.setId(id);
        normalizeParentAndStatus(category, existing);
        validateNoHierarchyCycle(id, category.getParentId());
        if (!updateById(category)) {
            throw new BusinessException("DRUG_CATEGORY_UPDATE_FAILED", "药品分类修改失败");
        }
        if (Integer.valueOf(0).equals(category.getStatus())) {
            disableDescendants(id);
        }
        return getById(id);
    }

    /**
     * 分类层级新增规则（）
     * @param category
     * @param existing
     */
    private void normalizeParentAndStatus(DrugCategory category, DrugCategory existing) {
        Long parentId = category.getParentId();
        if (parentId == null) {
            parentId = existing == null ? 0L : existing.getParentId();
            category.setParentId(parentId);
        }
        if (category.getStatus() == null) {
            category.setStatus(existing == null ? 1 : existing.getStatus());
        }
        if (parentId != 0L) {
            DrugCategory parent = getById(parentId);
            if (parent == null) {
                throw new BusinessException("DRUG_CATEGORY_PARENT_NOT_FOUND", "父分类不存在或已被删除");
            }
            if (Integer.valueOf(0).equals(parent.getStatus())
                    && Integer.valueOf(1).equals(category.getStatus())) {
                throw new BusinessException(
                        "DRUG_CATEGORY_PARENT_DISABLED",
                        "父分类已停用，无法启用当前分类，请先启用父分类");
            }
        }
    }

    private void validateNoHierarchyCycle(Long categoryId, Long parentId) {
        if (parentId == null || parentId == 0L) {
            return;
        }
        Set<Long> descendantIds = collectDescendantIds(categoryId, list());
        if (descendantIds.contains(parentId)) {
            throw new BusinessException("DRUG_CATEGORY_HIERARCHY_CYCLE", "不能将当前分类或其子分类设置为父分类");
        }
    }

    private void disableDescendants(Long categoryId) {
        Set<Long> descendantIds = collectDescendantIds(categoryId, list());
        descendantIds.remove(categoryId);
        if (descendantIds.isEmpty()) {
            return;
        }
        update(new LambdaUpdateWrapper<DrugCategory>()
                .in(DrugCategory::getId, descendantIds)
                .set(DrugCategory::getStatus, 0));
    }

    private Set<Long> collectDescendantIds(Long categoryId, List<DrugCategory> allCategories) {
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
        return categoryIds;
    }
}
