package com.medicine.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.medicine.mapper.DrugBrandMapper;
import com.medicine.pojo.entity.DrugBrand;
import com.medicine.service.DrugBrandService;
import org.springframework.stereotype.Service;

@Service
public class DrugBrandServiceImpl extends ServiceImpl<DrugBrandMapper, DrugBrand> implements DrugBrandService {
}
