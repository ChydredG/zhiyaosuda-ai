package com.medicine.cloud.common.security;

import com.medicine.cloud.common.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Configuration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class TrustedBoundaryConfiguration implements WebMvcConfigurer {
    private final String gatewayToken;
    private final String internalToken;

    public TrustedBoundaryConfiguration(
            @Value("${medicine.gateway-token:replace-gateway-token}") String gatewayToken,
            @Value("${medicine.internal-token:replace-internal-token}") String internalToken) {
        this.gatewayToken = gatewayToken;
        this.internalToken = internalToken;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                String path = request.getRequestURI();
                if (path.startsWith("/internal/") || path.startsWith("/api/internal/")) {
                    require(request.getHeader(SecurityHeaders.INTERNAL_TOKEN), internalToken, "内部服务认证失败");
                } else if (path.startsWith("/api/")) {
                    require(request.getHeader(SecurityHeaders.GATEWAY_TOKEN), gatewayToken, "请求必须通过 API 网关");
                }
                return true;
            }
        }).addPathPatterns("/**").excludePathPatterns("/actuator/**", "/error");
    }

    private void require(String actual, String expected, String message) {
        if (!StringUtils.hasText(actual) || !StringUtils.hasText(expected)
                || !MessageDigest.isEqual(actual.getBytes(StandardCharsets.UTF_8), expected.getBytes(StandardCharsets.UTF_8))) {
            throw new BusinessException("UNTRUSTED_REQUEST", message);
        }
    }
}
