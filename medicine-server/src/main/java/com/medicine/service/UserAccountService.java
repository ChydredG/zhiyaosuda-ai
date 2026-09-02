package com.medicine.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.medicine.pojo.entity.UserAccount;

public interface UserAccountService extends IService<UserAccount> {

    UserAccount findByPhone(String phone);
}
