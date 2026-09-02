package com.medicine.service.impl;

import com.medicine.common.exception.UnauthorizedException;
import com.medicine.pojo.entity.AdminUser;
import com.medicine.pojo.vo.AdminLoginVO;
import com.medicine.service.AdminTokenService;
import com.medicine.service.AdminUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminAuthServiceImplTest {

    @Mock
    private AdminUserService adminUserService;
    @Mock
    private AdminTokenService adminTokenService;
    @Mock
    private PasswordEncoder passwordEncoder;

    private AdminAuthServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AdminAuthServiceImpl(adminUserService, adminTokenService, passwordEncoder);
    }

    @Test
    void shouldLoginActiveAdminAndIssueToken() {
        AdminUser admin = AdminUser.builder()
                .id(1L).name("系统管理员").username("admin")
                .passwordHash("bcrypt-hash").status(1).build();
        when(adminUserService.findByUsername("admin")).thenReturn(admin);
        when(passwordEncoder.matches("secret", "bcrypt-hash")).thenReturn(true);
        when(adminUserService.updateById(any(AdminUser.class))).thenReturn(true);
        when(adminTokenService.createToken(1L)).thenReturn("admin-token");
        when(adminTokenService.getExpiresInSeconds()).thenReturn(28800L);

        AdminLoginVO result = service.login(" admin ", "secret");

        assertEquals("admin-token", result.getToken());
        assertEquals(28800L, result.getExpiresInSeconds());
        assertEquals("admin", result.getAdmin().getUsername());
        verify(adminUserService).updateById(admin);
    }

    @Test
    void shouldRejectWrongPassword() {
        AdminUser admin = AdminUser.builder()
                .id(1L).username("admin").passwordHash("bcrypt-hash").status(1).build();
        when(adminUserService.findByUsername("admin")).thenReturn(admin);
        when(passwordEncoder.matches("wrong", "bcrypt-hash")).thenReturn(false);

        UnauthorizedException exception = assertThrows(UnauthorizedException.class,
                () -> service.login("admin", "wrong"));

        assertEquals("管理员账号或密码错误", exception.getMessage());
    }

    @Test
    void shouldRejectDisabledAdmin() {
        AdminUser admin = AdminUser.builder()
                .id(1L).username("admin").passwordHash("bcrypt-hash").status(0).build();
        when(adminUserService.findByUsername("admin")).thenReturn(admin);
        when(passwordEncoder.matches("secret", "bcrypt-hash")).thenReturn(true);

        UnauthorizedException exception = assertThrows(UnauthorizedException.class,
                () -> service.login("admin", "secret"));

        assertEquals("管理员账号已被停用或锁定", exception.getMessage());
    }
}
