package com.medicine.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.medicine.mapper.DrugCategoryRelationMapper;
import com.medicine.pojo.entity.DrugCategoryRelation;
import com.medicine.service.DrugCategoryRelationService;
import org.springframework.stereotype.Service;

@Service
public class DrugCategoryRelationServiceImpl
        extends ServiceImpl<DrugCategoryRelationMapper, DrugCategoryRelation>
        implements DrugCategoryRelationService {
}
