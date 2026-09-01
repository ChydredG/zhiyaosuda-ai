package com.medicine.service;

import com.medicine.pojo.vo.UserAccountVO;
import com.medicine.pojo.vo.UserLoginVO;

public interface UserAuthService {
    UserLoginVO loginBySms(String phone, String code);

    UserAccountVO getCurrentUser(Long userId);
}
