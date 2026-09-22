package com.medicine.interceptor;

import com.medicine.common.exception.UnauthorizedException;
import com.medicine.pojo.entity.Rider;
import com.medicine.service.RiderService;
import com.medicine.service.RiderTokenService;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** 验证骑手令牌，并把当前骑手 ID 写入请求属性。 */
@Component
@ConditionalOnBean(RiderTokenService.class)
public class RiderAuthInterceptor implements HandlerInterceptor {
    public static final String RIDER_ID_ATTRIBUTE = "currentRiderId";
    private final RiderTokenService riderTokenService;
    private final RiderService riderService;

    public RiderAuthInterceptor(RiderTokenService riderTokenService, RiderService riderService) {
        this.riderTokenService = riderTokenService;
        this.riderService = riderService;
    }

    /**
     * 在请求进入骑手 Controller 前验证令牌和账号状态，防止用户端或失效令牌访问骑手接口。
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String token = extractToken(request);
        Long riderId = riderTokenService.resolveRiderId(token);
        if (riderId == null) throw new UnauthorizedException("请先登录骑手端");
        Rider rider = riderService.getById(riderId);
        if (rider == null || !Integer.valueOf(1).equals(rider.getStatus())) {
            riderTokenService.revokeToken(token);
            throw new UnauthorizedException("骑手账号已被禁用或删除");
        }
        request.setAttribute(RIDER_ID_ATTRIBUTE, riderId);
        return true;
    }

    /** 从标准 Authorization 请求头提取 Bearer Token。 */
    public static String extractToken(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (!StringUtils.hasText(authorization) || !authorization.startsWith("Bearer ")) return null;
        return authorization.substring(7).trim();
    }
}
