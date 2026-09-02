package com.medicine.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.medicine.pojo.entity.AdminUser;

public interface AdminUserService extends IService<AdminUser> {

    AdminUser findByUsername(String username);
}
