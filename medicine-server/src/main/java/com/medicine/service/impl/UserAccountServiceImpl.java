package com.medicine.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.medicine.mapper.UserAccountMapper;
import com.medicine.pojo.entity.UserAccount;
import com.medicine.service.UserAccountService;
import org.springframework.stereotype.Service;

@Service
public class UserAccountServiceImpl extends ServiceImpl<UserAccountMapper, UserAccount> implements UserAccountService {

    @Override
    public UserAccount findByPhone(String phone) {
        return lambdaQuery().eq(UserAccount::getPhone, phone).one();
    }
}
