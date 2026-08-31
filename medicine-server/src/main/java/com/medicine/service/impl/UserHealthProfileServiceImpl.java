package com.medicine.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.medicine.mapper.UserHealthProfileMapper;
import com.medicine.pojo.entity.UserHealthProfile;
import com.medicine.service.UserHealthProfileService;
import org.springframework.stereotype.Service;

@Service
public class UserHealthProfileServiceImpl extends ServiceImpl<UserHealthProfileMapper, UserHealthProfile> implements UserHealthProfileService {
}
