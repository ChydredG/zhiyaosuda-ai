package com.medicine.service.impl;

import com.medicine.common.exception.UnauthorizedException;
import com.medicine.pojo.entity.AdminUser;
import com.medicine.pojo.vo.AdminLoginVO;
import com.medicine.pojo.vo.AdminUserVO;
import com.medicine.service.AdminAuthService;
import com.medicine.service.AdminTokenService;
import com.medicine.service.AdminUserService;
import org.springframework.beans.BeanUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class AdminAuthServiceImpl implements AdminAuthService {

    private final AdminUserService adminUserService;
    private final AdminTokenService adminTokenService;
    private final PasswordEncoder passwordEncoder;

    public AdminAuthServiceImpl(AdminUserService adminUserService,
                                AdminTokenService adminTokenService,
                                PasswordEncoder passwordEncoder) {
        this.adminUserService = adminUserService;
        this.adminTokenService = adminTokenService;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * 管理员登录方法
     * @param username 管理员用户名
     * @param password 管理员密码
     * @return 管理员VO
     */
    @Override
    public AdminLoginVO login(String username, String password) {

        // mybatis-plus: 根据username查询单个管理员
        AdminUser admin = adminUserService.lambdaQuery()
                .eq(AdminUser::getUsername, username.trim())
                .one();

        if (admin == null || !passwordEncoder.matches(password, admin.getPasswordHash())) {
            throw new UnauthorizedException("管理员账号或密码错误");
        }
        if (admin.getStatus() == null || admin.getStatus() != 1) {
            throw new UnauthorizedException("管理员账号已被停用或锁定");
        }

        // 更新最后登录时间
        admin.setLastLoginTime(LocalDateTime.now());
        adminUserService.updateById(admin);

        // 创建token
        String token = adminTokenService.createToken(admin.getId());

        //将token放到VO中，传给前端
        return AdminLoginVO.builder()
                .token(token)
                .expiresInSeconds(adminTokenService.getExpiresInSeconds())
                .admin(toVo(admin))
                .build();
    }

    @Override
    public AdminUserVO getCurrentAdmin(Long adminId) {
        AdminUser admin = adminUserService.getById(adminId);
        if (admin == null || admin.getStatus() == null || admin.getStatus() != 1) {
            throw new UnauthorizedException("管理员登录状态已失效，请重新登录");
        }
        return toVo(admin);
    }

    private AdminUserVO toVo(AdminUser admin) {
        AdminUserVO vo = new AdminUserVO();
        BeanUtils.copyProperties(admin, vo);
        return vo;
    }
}
