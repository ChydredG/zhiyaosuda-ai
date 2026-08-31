package com.medicine.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.medicine.mapper.DrugCategoryMapper;
import com.medicine.pojo.entity.DrugCategory;
import com.medicine.service.DrugCategoryService;
import org.springframework.stereotype.Service;

@Service
public class DrugCategoryServiceImpl extends ServiceImpl<DrugCategoryMapper, DrugCategory> implements DrugCategoryService {
}
