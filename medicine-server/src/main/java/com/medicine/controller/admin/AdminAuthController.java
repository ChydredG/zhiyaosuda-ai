package com.medicine.controller.admin;

import com.medicine.common.result.Result;
import com.medicine.interceptor.AdminAuthInterceptor;
import com.medicine.pojo.dto.AdminLoginDTO;
import com.medicine.pojo.vo.AdminLoginVO;
import com.medicine.pojo.vo.AdminUserVO;
import com.medicine.service.AdminAuthService;
import com.medicine.service.AdminTokenService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;

@RestController
@RequestMapping("/api/admin/auth")
public class AdminAuthController {

    private final AdminAuthService adminAuthService;
    private final AdminTokenService adminTokenService;

    public AdminAuthController(AdminAuthService adminAuthService, AdminTokenService adminTokenService) {
        this.adminAuthService = adminAuthService;
        this.adminTokenService = adminTokenService;
    }

    @PostMapping("/login")
    public Result<AdminLoginVO> login(@Valid @RequestBody AdminLoginDTO dto) {
        return Result.success(adminAuthService.login(dto.getUsername(), dto.getPassword()));
    }

    @GetMapping("/me")
    public Result<AdminUserVO> me(HttpServletRequest request) {
        Long adminId = (Long) request.getAttribute(AdminAuthInterceptor.ADMIN_ID_ATTRIBUTE);
        return Result.success(adminAuthService.getCurrentAdmin(adminId));
    }

    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        adminTokenService.revokeToken(AdminAuthInterceptor.extractToken(request));
        return Result.success();
    }
}
