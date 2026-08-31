package com.medicine.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.medicine.mapper.SysEmployeeMapper;
import com.medicine.pojo.entity.SysEmployee;
import com.medicine.service.SysEmployeeService;
import org.springframework.stereotype.Service;

@Service
public class SysEmployeeServiceImpl extends ServiceImpl<SysEmployeeMapper, SysEmployee> implements SysEmployeeService {
}
