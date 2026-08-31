package com.medicine.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.medicine.mapper.DrugSpuMapper;
import com.medicine.pojo.entity.DrugSpu;
import com.medicine.service.DrugSpuService;
import org.springframework.stereotype.Service;

@Service
public class DrugSpuServiceImpl extends ServiceImpl<DrugSpuMapper, DrugSpu> implements DrugSpuService {
}
