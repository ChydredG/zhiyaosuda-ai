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
     * @param category 新增的分类，只有dto属性，id自增
     * @return 新增的分类
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public DrugCategory createWithHierarchyRules(DrugCategory category) {
        category.setId(null);
        normalizeParentAndStatus(category, null);

        // 开始新增
        if (!save(category)) {
            throw new BusinessException("DRUG_CATEGORY_CREATE_FAILED", "药品分类新增失败");
        }

        return getById(category.getId());
    }


    /**
     * 更新分类
     * @param id 当前分类的id（由于dto中没有id，所以需要额外传一个id过来）
     * @param category 当前分类的dto属性
     * @return 更新后的分类
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public DrugCategory updateWithHierarchyRules(Long id, DrugCategory category) {
        // existing 是原始分类数据
        DrugCategory existing = getById(id);
        if (existing == null) {
            throw new BusinessException("DRUG_CATEGORY_NOT_FOUND", "药品分类不存在");
        }

        category.setId(id);
        normalizeParentAndStatus(category, existing);
        // 传该更新的分类id和它可能已经修改过的父id
        validateNoHierarchyCycle(id, category.getParentId());

        // 开始更新
        if (!updateById(category)) {
            throw new BusinessException("DRUG_CATEGORY_UPDATE_FAILED", "药品分类修改失败");
        }
        if (Integer.valueOf(0).equals(category.getStatus())) {
            disableDescendants(id);
        }
        return getById(id);
    }

    /**
     * 分类层级 新增/更新 数据格式检查（category为前端传来的，要更新或新增的数据。existing为要更新的数据。existing为null时证明此时是新增逻辑）
     * 主要功能是提高鲁棒性，并阻止在已停用父分类的情况下启用子分类
     * @param category 更新的分类
     * @param existing 原来的分类
     */
    private void normalizeParentAndStatus(DrugCategory category, DrugCategory existing) {
        Long parentId = category.getParentId();

        // 前两个 if 是对意外的缺省值处理，增强后端容错
        if (parentId == null) {
            parentId = existing == null ? 0L : existing.getParentId();
            category.setParentId(parentId);
        }
        if (category.getStatus() == null) {
            category.setStatus(existing == null ? 1 : existing.getStatus());
        }

        /*
         * 正常逻辑，parentId通常不为null
         * parentId = 0L时，说明要更新的分类在根分类下
         * 反之，则它有父分类
         */

        if (parentId != 0L) {
            DrugCategory parent = getById(parentId);

            // 也是增强容错的手段，以免在不存在的父分类下添加子分类
            if (parent == null) {
                throw new BusinessException("DRUG_CATEGORY_PARENT_NOT_FOUND", "父分类不存在或已被删除");
            }

            // 功能：不允许在已停用的父分类下启用子分类
            if (Integer.valueOf(0).equals(parent.getStatus())
                    && Integer.valueOf(1).equals(category.getStatus())) {
                throw new BusinessException(
                        "DRUG_CATEGORY_PARENT_DISABLED",
                        "父分类已停用，无法启用当前分类，请先启用父分类");
            }
        }
    }

    /**
     *
     * @param categoryId 当前需要修改的分类id
     * @param parentId 其父分类id
     */
    private void validateNoHierarchyCycle(Long categoryId, Long parentId) {
        // 如果更新的分类父id改为或原本就为0
        if (parentId == null || parentId == 0L) {
            return;
        }
        // 获取所有该分类下的所有子分类id
        Set<Long> descendantIds = collectDescendantIds(categoryId, list());
        if (descendantIds.contains(parentId)) {
            throw new BusinessException("DRUG_CATEGORY_HIERARCHY_CYCLE", "不能将当前分类或其子分类设置为父分类");
        }
    }

    /**
     * 级联停用父分类以及其下所有子分类
     * @param categoryId
     */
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

    /**
     * 获取当前分类id下，所有后代分类id
     * @param categoryId 当前分类id
     * @param allCategories 从数据库获得的所有分类数据
     * @return 后代分类id集合
     */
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
