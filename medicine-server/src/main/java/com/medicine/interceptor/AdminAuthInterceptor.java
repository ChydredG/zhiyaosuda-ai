package com.medicine.interceptor;

import com.medicine.common.exception.UnauthorizedException;
import com.medicine.pojo.entity.AdminUser;
import com.medicine.service.AdminTokenService;
import com.medicine.service.AdminUserService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@Component
@ConditionalOnBean(AdminTokenService.class)
public class AdminAuthInterceptor implements HandlerInterceptor {

    public static final String ADMIN_ID_ATTRIBUTE = "currentAdminId";

    private final AdminTokenService adminTokenService;
    private final AdminUserService adminUserService;

    public AdminAuthInterceptor(AdminTokenService adminTokenService, AdminUserService adminUserService) {
        this.adminTokenService = adminTokenService;
        this.adminUserService = adminUserService;
    }

    /**
     * preHandle 是 HandlerInterceptor 接口中的核心方法，在请求到达 Controller 方法‌之前‌执行，返回值决定请求是否继续。‌
     * @param request 前端发来的请求
     * @param response 响应，用于当返回值为false的情况时，回给客户端的响应体
     * @param handler
     * @return 是否放行到controller
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String token = extractToken(request);
        // 从redis中对比token并获取管理员id，如果token过期，则adminId = null
        Long adminId = adminTokenService.resolveAdminId(token);
        if (adminId == null) {
            throw new UnauthorizedException("请先登录管理端");
        }
        AdminUser admin = adminUserService.getById(adminId);
        if (admin == null || admin.getStatus() == null || admin.getStatus() != 1) {
            adminTokenService.revokeToken(token);
            throw new UnauthorizedException("管理员账号已被停用或锁定");
        }
        // 在后续请求中添加了管理员ID参数
        request.setAttribute(ADMIN_ID_ATTRIBUTE, adminId);
        return true;
    }

    /**
     * 从请求体中解析token
     * @param request 前端传来的请求体
     * @return 鉴权token
     */
    public static String extractToken(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (!StringUtils.hasText(authorization) || !authorization.startsWith("Bearer ")) {
            return null;
        }
        return authorization.substring(7).trim();
    }
}
