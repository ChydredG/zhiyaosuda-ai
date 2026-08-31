package com.medicine.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.medicine.mapper.DrugInstructionMapper;
import com.medicine.pojo.entity.DrugInstruction;
import com.medicine.service.DrugInstructionService;
import org.springframework.stereotype.Service;

@Service
public class DrugInstructionServiceImpl extends ServiceImpl<DrugInstructionMapper, DrugInstruction> implements DrugInstructionService {
}
