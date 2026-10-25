package com.medicine.cloud.gateway.config;

import com.medicine.cloud.common.security.SecurityHeaders;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;

@Configuration
public class RateLimitConfiguration {
    @Bean
    public KeyResolver clientKeyResolver() {
        return exchange -> {
            String subjectType = exchange.getRequest().getHeaders().getFirst(SecurityHeaders.SUBJECT_TYPE);
            String subjectId = subjectId(exchange, subjectType);
            if (StringUtils.hasText(subjectId)) {
                return Mono.just("subject:" + subjectType + ":" + subjectId);
            }
            InetSocketAddress remoteAddress = exchange.getRequest().getRemoteAddress();
            String address = remoteAddress == null || remoteAddress.getAddress() == null
                    ? "unknown" : remoteAddress.getAddress().getHostAddress();
            return Mono.just("ip:" + address);
        };
    }

    private String subjectId(org.springframework.web.server.ServerWebExchange exchange, String subjectType) {
        if ("ADMIN".equals(subjectType)) {
            return exchange.getRequest().getHeaders().getFirst(SecurityHeaders.ADMIN_ID);
        }
        if ("RIDER".equals(subjectType)) {
            return exchange.getRequest().getHeaders().getFirst(SecurityHeaders.RIDER_ID);
        }
        return exchange.getRequest().getHeaders().getFirst(SecurityHeaders.USER_ID);
    }
}
