package com.medicine.cloud.inventory.config;

import feign.RequestInterceptor;
import com.medicine.cloud.common.observability.RequestIdFilter;
import com.medicine.cloud.common.security.SecurityHeaders;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FeignTokenConfiguration {
    @Bean
    public RequestInterceptor internalTokenInterceptor(@Value("${medicine.internal-token}") String token) {
        return template -> {
            template.header(SecurityHeaders.INTERNAL_TOKEN, token);
            String requestId = MDC.get(RequestIdFilter.MDC_KEY);
            if (requestId != null) template.header(SecurityHeaders.REQUEST_ID, requestId);
        };
    }
}
