package com.medicine.config;

import com.medicine.interceptor.AdminAuthInterceptor;
import com.medicine.interceptor.AiInternalAuthInterceptor;
import com.medicine.interceptor.UserAuthInterceptor;
import com.medicine.interceptor.RiderAuthInterceptor;
import com.medicine.service.UserTokenService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@ConditionalOnBean(UserTokenService.class)
public class WebMvcConfiguration implements WebMvcConfigurer {

    private final UserAuthInterceptor userAuthInterceptor;
    private final AdminAuthInterceptor adminAuthInterceptor;
    private final AiInternalAuthInterceptor aiInternalAuthInterceptor;
    private final RiderAuthInterceptor riderAuthInterceptor;

    public WebMvcConfiguration(UserAuthInterceptor userAuthInterceptor,
                               AdminAuthInterceptor adminAuthInterceptor,
                               AiInternalAuthInterceptor aiInternalAuthInterceptor,
                               RiderAuthInterceptor riderAuthInterceptor) {
        this.userAuthInterceptor = userAuthInterceptor;
        this.adminAuthInterceptor = adminAuthInterceptor;
        this.aiInternalAuthInterceptor = aiInternalAuthInterceptor;
        this.riderAuthInterceptor = riderAuthInterceptor;
    }

    /**
     * 注册拦截器，用户拦截路径与管理员拦截路径
     * @param registry 拦截器注册
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(userAuthInterceptor)
                .addPathPatterns("/api/user/**")
                .excludePathPatterns(
                        "/api/user/auth/sms-code",
                        "/api/user/auth/sms-login",
                        "/api/user/catalog/**",
                        "/api/user/drugs/**");
        registry.addInterceptor(adminAuthInterceptor)
                .addPathPatterns("/api/admin/**")
                .excludePathPatterns("/api/admin/auth/login");
        registry.addInterceptor(aiInternalAuthInterceptor)
                .addPathPatterns("/api/internal/ai/**");
        registry.addInterceptor(riderAuthInterceptor)
                .addPathPatterns("/api/rider/**")
                .excludePathPatterns(
                        "/api/rider/auth/sms-code",
                        "/api/rider/auth/login");
    }
}
