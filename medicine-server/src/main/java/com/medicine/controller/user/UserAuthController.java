package com.medicine.controller.user;

import com.medicine.common.result.Result;
import com.medicine.interceptor.UserAuthInterceptor;
import com.medicine.pojo.dto.SmsCodeRequestDTO;
import com.medicine.pojo.dto.SmsLoginDTO;
import com.medicine.pojo.vo.SmsCodeVO;
import com.medicine.pojo.vo.UserAccountVO;
import com.medicine.pojo.vo.UserLoginVO;
import com.medicine.service.SmsCodeService;
import com.medicine.service.UserAuthService;
import com.medicine.service.UserTokenService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;

@RestController
@RequestMapping("/api/user/auth")
public class UserAuthController {

    private final SmsCodeService smsCodeService;
    private final UserAuthService userAuthService;
    private final UserTokenService userTokenService;

    public UserAuthController(SmsCodeService smsCodeService,
                              UserAuthService userAuthService,
                              UserTokenService userTokenService) {
        this.smsCodeService = smsCodeService;
        this.userAuthService = userAuthService;
        this.userTokenService = userTokenService;
    }

    @PostMapping("/sms-code")
    public Result<SmsCodeVO> sendSmsCode(@Valid @RequestBody SmsCodeRequestDTO dto,
                                         HttpServletRequest request) {
        return Result.success(smsCodeService.sendLoginCode(dto.getPhone(), request.getRemoteAddr()));
    }

    @PostMapping("/sms-login")
    public Result<UserLoginVO> login(@Valid @RequestBody SmsLoginDTO dto) {
        return Result.success(userAuthService.loginBySms(dto.getPhone(), dto.getCode()));
    }

    @GetMapping("/me")
    public Result<UserAccountVO> me(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute(UserAuthInterceptor.USER_ID_ATTRIBUTE);
        return Result.success(userAuthService.getCurrentUser(userId));
    }

    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        userTokenService.revokeToken(UserAuthInterceptor.extractToken(request));
        return Result.success();
    }
}
