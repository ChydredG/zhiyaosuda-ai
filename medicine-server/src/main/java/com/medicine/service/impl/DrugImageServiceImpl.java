package com.medicine.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.medicine.mapper.DrugImageMapper;
import com.medicine.pojo.entity.DrugImage;
import com.medicine.service.DrugImageService;
import org.springframework.stereotype.Service;

@Service
public class DrugImageServiceImpl extends ServiceImpl<DrugImageMapper, DrugImage> implements DrugImageService {
}
