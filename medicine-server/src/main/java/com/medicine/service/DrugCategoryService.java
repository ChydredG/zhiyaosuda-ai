package com.medicine.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.medicine.pojo.entity.DrugCategory;

public interface DrugCategoryService extends IService<DrugCategory> {

    DrugCategory createWithHierarchyRules(DrugCategory category);

    DrugCategory updateWithHierarchyRules(Long id, DrugCategory category);
}
