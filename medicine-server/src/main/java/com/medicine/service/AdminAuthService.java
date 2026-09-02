package com.medicine.service;

import com.medicine.pojo.vo.AdminLoginVO;
import com.medicine.pojo.vo.AdminUserVO;

public interface AdminAuthService {
    AdminLoginVO login(String username, String password);

    AdminUserVO getCurrentAdmin(Long adminId);
}
