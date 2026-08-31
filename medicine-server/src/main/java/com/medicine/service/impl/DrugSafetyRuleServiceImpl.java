package com.medicine.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.medicine.mapper.DrugSafetyRuleMapper;
import com.medicine.pojo.entity.DrugSafetyRule;
import com.medicine.service.DrugSafetyRuleService;
import org.springframework.stereotype.Service;

@Service
public class DrugSafetyRuleServiceImpl extends ServiceImpl<DrugSafetyRuleMapper, DrugSafetyRule> implements DrugSafetyRuleService {
}
