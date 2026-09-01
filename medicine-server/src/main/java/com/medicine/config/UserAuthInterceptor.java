package com.medicine.config;

import com.medicine.common.exception.UnauthorizedException;
import com.medicine.pojo.entity.UserAccount;
import com.medicine.service.UserAccountService;
import com.medicine.service.UserTokenService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@Component
@ConditionalOnBean(UserTokenService.class)
public class UserAuthInterceptor implements HandlerInterceptor {

    public static final String USER_ID_ATTRIBUTE = "currentUserId";

    private final UserTokenService userTokenService;
    private final UserAccountService userAccountService;

    public UserAuthInterceptor(UserTokenService userTokenService, UserAccountService userAccountService) {
        this.userTokenService = userTokenService;
        this.userAccountService = userAccountService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String token = extractToken(request);
        Long userId = userTokenService.resolveUserId(token);
        if (userId == null) {
            throw new UnauthorizedException("请先登录后再继续操作");
        }
        UserAccount user = userAccountService.getById(userId);
        if (user == null || user.getStatus() == null || user.getStatus() != 1) {
            userTokenService.revokeToken(token);
            throw new UnauthorizedException("当前账号已被停用或注销");
        }
        request.setAttribute(USER_ID_ATTRIBUTE, userId);
        return true;
    }

    public static String extractToken(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (!StringUtils.hasText(authorization) || !authorization.startsWith("Bearer ")) {
            return null;
        }
        return authorization.substring(7).trim();
    }
}
