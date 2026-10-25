package com.medicine.cloud.account.controller;

import com.medicine.cloud.account.service.AccountService;
import com.medicine.cloud.account.service.SmsCodeService;
import com.medicine.cloud.account.service.TokenService;
import com.medicine.cloud.account.vo.AdminAccountView;
import com.medicine.cloud.account.vo.RiderAccountView;
import com.medicine.cloud.account.vo.UserAccountView;
import com.medicine.cloud.common.api.Result;
import com.medicine.cloud.common.security.SecurityHeaders;
import com.medicine.cloud.common.security.TrustedRequest;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import java.util.Map;

@RestController
public class AuthController {
    private final SmsCodeService smsCodeService;
    private final AccountService accountService;
    private final TokenService tokenService;

    public AuthController(SmsCodeService smsCodeService, AccountService accountService, TokenService tokenService) {
        this.smsCodeService = smsCodeService;
        this.accountService = accountService;
        this.tokenService = tokenService;
    }

    @PostMapping({"/api/user/auth/sms-code", "/api/rider/auth/sms-code"})
    public Result<Map<String, Object>> sms(@Valid @RequestBody SmsRequest body, HttpServletRequest request) {
        return Result.success(smsCodeService.send(body.getPhone(), request.getRemoteAddr()));
    }

    @PostMapping("/api/user/auth/sms-login")
    public Result<Map<String, Object>> userLogin(@Valid @RequestBody SmsLogin body) {
        return Result.success(accountService.userLogin(body.getPhone(), body.getCode()));
    }

    @PostMapping("/api/rider/auth/login")
    public Result<Map<String, Object>> riderLogin(@Valid @RequestBody SmsLogin body) {
        return Result.success(accountService.riderLogin(body.getPhone(), body.getCode()));
    }

    @PostMapping("/api/admin/auth/login")
    public Result<Map<String, Object>> adminLogin(@Valid @RequestBody AdminLogin body) {
        return Result.success(accountService.adminLogin(body.getUsername(), body.getPassword()));
    }

    @GetMapping("/api/user/auth/me")
    public Result<UserAccountView> userMe(@RequestHeader(SecurityHeaders.USER_ID) String id) {
        return Result.success(accountService.currentUser(TrustedRequest.requiredId(id, "用户")));
    }

    @GetMapping("/api/admin/auth/me")
    public Result<AdminAccountView> adminMe(@RequestHeader(SecurityHeaders.ADMIN_ID) String id) {
        return Result.success(accountService.currentAdmin(TrustedRequest.requiredId(id, "管理员")));
    }

    @GetMapping("/api/rider/auth/me")
    public Result<RiderAccountView> riderMe(@RequestHeader(SecurityHeaders.RIDER_ID) String id) {
        return Result.success(accountService.currentRider(TrustedRequest.requiredId(id, "骑手")));
    }

    @PostMapping("/api/{role:user|admin|rider}/auth/logout")
    public Result<Void> logout(@PathVariable String role,
                               @RequestHeader(value = "Authorization", required = false) String authorization) {
        String token = StringUtils.hasText(authorization) && authorization.startsWith("Bearer ")
                ? authorization.substring(7).trim() : null;
        tokenService.revoke(role, token);
        return Result.success();
    }

    public static class SmsRequest {
        @NotBlank @Pattern(regexp = "^1\\d{10}$", message = "手机号格式不正确")
        private String phone;
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
    }

    public static class SmsLogin extends SmsRequest {
        @NotBlank
        private String code;
        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
    }

    public static class AdminLogin {
        @NotBlank private String username;
        @NotBlank private String password;
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }
}
