package com.medicine.interceptor;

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

    /**
     * preHandle 是 HandlerInterceptor 接口中的核心方法，在请求到达 Controller 方法‌之前‌执行，返回值决定请求是否继续。‌
     * @param request
     * @param response
     * @param handler
     * @return
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String token = extractToken(request);
        // 和管理员同理，看看用户是否登录了
        Long userId = userTokenService.resolveUserId(token);
        if (userId == null) {
            throw new UnauthorizedException("请先登录后再继续操作");
        }
        UserAccount user = userAccountService.getById(userId);
        if (user == null || user.getStatus() == null || user.getStatus() != 1) {
            userTokenService.revokeToken(token);
            throw new UnauthorizedException("当前账号已被停用或注销");
        }
        // 在后续请求中添加了用户ID参数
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
