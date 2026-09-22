package com.medicine.controller.rider;

import com.medicine.common.result.Result;
import com.medicine.interceptor.RiderAuthInterceptor;
import com.medicine.pojo.dto.RiderLoginDTO;
import com.medicine.pojo.dto.SmsCodeRequestDTO;
import com.medicine.pojo.vo.RiderLoginVO;
import com.medicine.pojo.vo.RiderVO;
import com.medicine.pojo.vo.SmsCodeVO;
import com.medicine.service.RiderAuthService;
import com.medicine.service.RiderTokenService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;

/** 骑手短信登录、本人信息和退出登录接口。 */
@RestController
@RequestMapping("/api/rider/auth")
public class RiderAuthController {
    private final RiderAuthService riderAuthService;
    private final RiderTokenService riderTokenService;

    public RiderAuthController(RiderAuthService riderAuthService,
                               RiderTokenService riderTokenService) {
        this.riderAuthService = riderAuthService;
        this.riderTokenService = riderTokenService;
    }

    /** 发送骑手登录短信验证码。 */
    @PostMapping("/sms-code")
    public Result<SmsCodeVO> sendSmsCode(@Valid @RequestBody SmsCodeRequestDTO dto, HttpServletRequest request) {
        return Result.success(riderAuthService.sendLoginCode(dto.getPhone(), request.getRemoteAddr()));
    }

    /** 验证短信验证码并创建骑手会话。 */
    @PostMapping("/login")
    public Result<RiderLoginVO> login(@Valid @RequestBody RiderLoginDTO dto) {
        return Result.success(riderAuthService.loginBySms(dto.getPhone(), dto.getCode()));
    }

    /** 返回当前登录骑手资料。 */
    @GetMapping("/me")
    public Result<RiderVO> me(@RequestAttribute(RiderAuthInterceptor.RIDER_ID_ATTRIBUTE) Long riderId) {
        return Result.success(riderAuthService.getCurrentRider(riderId));
    }

    /** 注销当前骑手令牌。 */
    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        riderTokenService.revokeToken(RiderAuthInterceptor.extractToken(request));
        return Result.success();
    }
}
