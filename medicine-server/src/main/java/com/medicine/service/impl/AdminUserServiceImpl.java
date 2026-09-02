package com.medicine.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.medicine.mapper.AdminUserMapper;
import com.medicine.pojo.entity.AdminUser;
import com.medicine.service.AdminUserService;
import org.springframework.stereotype.Service;

@Service
public class AdminUserServiceImpl extends ServiceImpl<AdminUserMapper, AdminUser> implements AdminUserService {

    @Override
    public AdminUser findByUsername(String username) {
        return lambdaQuery().eq(AdminUser::getUsername, username).one();
    }
}
