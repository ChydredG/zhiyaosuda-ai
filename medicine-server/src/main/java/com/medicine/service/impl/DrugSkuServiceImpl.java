package com.medicine.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.medicine.mapper.DrugSkuMapper;
import com.medicine.pojo.entity.DrugSku;
import com.medicine.service.DrugSkuService;
import org.springframework.stereotype.Service;

@Service
public class DrugSkuServiceImpl extends ServiceImpl<DrugSkuMapper, DrugSku> implements DrugSkuService {
}
