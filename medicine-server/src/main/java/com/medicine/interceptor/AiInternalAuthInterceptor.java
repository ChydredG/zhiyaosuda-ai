package com.medicine.interceptor;

import com.medicine.common.exception.UnauthorizedException;
import com.medicine.common.properties.InternalTokenProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class AiInternalAuthInterceptor implements HandlerInterceptor {

    private static final String INTERNAL_TOKEN_HEADER = "X-Internal-Token";

    private final InternalTokenProperties properties;

    public AiInternalAuthInterceptor(InternalTokenProperties properties) {
        this.properties = properties;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {

        String actualToken = request.getHeader(INTERNAL_TOKEN_HEADER);
        String expectedToken = properties.getServiceToken();

        if (!StringUtils.hasText(actualToken)
                || !StringUtils.hasText(expectedToken)
                || !tokenEquals(actualToken, expectedToken)) {
            throw new UnauthorizedException(
                    "AI_INTERNAL_UNAUTHORIZED",
                    "内部服务认证失败"
            );
        }

        return true;
    }

    /**
     * 使用固定时间比较，减少普通字符串比较可能产生的时序差异。
     */
    private boolean tokenEquals(String actualToken, String expectedToken) {
        byte[] actualBytes =
                actualToken.getBytes(StandardCharsets.UTF_8);
        byte[] expectedBytes =
                expectedToken.getBytes(StandardCharsets.UTF_8);

        return MessageDigest.isEqual(actualBytes, expectedBytes);
    }
}
