package com.medicine.cloud.common.observability;

import com.medicine.cloud.common.security.SecurityHeaders;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RequestIdFilter extends OncePerRequestFilter {
    private static final Logger LOGGER = LoggerFactory.getLogger(RequestIdFilter.class);
    private static final Pattern SAFE_REQUEST_ID = Pattern.compile("[A-Za-z0-9._-]{1,64}");
    public static final String MDC_KEY = "requestId";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String incoming = request.getHeader(SecurityHeaders.REQUEST_ID);
        boolean ai = sensitive(request.getRequestURI());
        String requestId = normalize(ai && (incoming == null || !incoming.matches("[0-9a-f]{32}")) ? null : incoming);
        response.setHeader(SecurityHeaders.REQUEST_ID, requestId);
        long startedAt = System.nanoTime();
        MDC.put(MDC_KEY, requestId);
        try {
            filterChain.doFilter(request, response);
        } finally {
            long durationMs = (System.nanoTime() - startedAt) / 1_000_000L;
            LOGGER.info("request method={} path={} status={} durationMs={}",
                    request.getMethod(), ai ? "AI" : request.getRequestURI(), response.getStatus(), durationMs);
            MDC.remove(MDC_KEY);
        }
    }

    public static boolean sensitive(String uri) {
        return uri != null && (uri.contains("/agent/") || uri.contains("/ai/"));
    }

    private String normalize(String value) {
        if (value != null && SAFE_REQUEST_ID.matcher(value).matches()) return value;
        return UUID.randomUUID().toString().replace("-", "");
    }
}
