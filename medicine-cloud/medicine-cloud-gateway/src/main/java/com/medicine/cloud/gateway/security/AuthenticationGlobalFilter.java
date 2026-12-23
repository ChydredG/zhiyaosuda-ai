package com.medicine.cloud.gateway.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medicine.cloud.common.api.Result;
import com.medicine.cloud.common.security.SecurityHeaders;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;
import java.util.regex.Pattern;

@Component
public class AuthenticationGlobalFilter implements GlobalFilter, Ordered {
    private static final Pattern SAFE_REQUEST_ID = Pattern.compile("[A-Za-z0-9._-]{1,64}");
    private final ReactiveStringRedisTemplate redisTemplate;
    private final GatewaySecurityProperties properties;
    private final ObjectMapper objectMapper;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    public AuthenticationGlobalFilter(ReactiveStringRedisTemplate redisTemplate,
                                      GatewaySecurityProperties properties,
                                      ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        ServerHttpRequest.Builder request = cleanIdentityHeaders(exchange.getRequest().mutate());
        String requestId = requestId(path.contains("/agent/") || path.contains("/ai/") ? null :
                exchange.getRequest().getHeaders().getFirst(SecurityHeaders.REQUEST_ID));
        request.headers(headers -> headers.set(SecurityHeaders.REQUEST_ID, requestId));
        exchange.getResponse().getHeaders().set(SecurityHeaders.REQUEST_ID, requestId);
        if (StringUtils.hasText(properties.getGatewayToken())) {
            request.header(SecurityHeaders.GATEWAY_TOKEN, properties.getGatewayToken());
        }

        if (isPublic(path)) {
            return chain.filter(exchange.mutate().request(request.build()).build());
        }
        if (path.startsWith("/api/internal/")) {
            String supplied = exchange.getRequest().getHeaders().getFirst(SecurityHeaders.INTERNAL_TOKEN);
            if (!constantTimeEquals(supplied, properties.getInternalToken())) {
                return unauthorized(exchange, "内部服务认证失败");
            }
            request.header(SecurityHeaders.INTERNAL_TOKEN, supplied);
            return chain.filter(exchange.mutate().request(request.build()).build());
        }

        String role = role(path);
        if (role == null) {
            return unauthorized(exchange, "未识别的受保护接口");
        }
        String token = bearer(exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION));
        if (!StringUtils.hasText(token)) {
            return unauthorized(exchange, "请先登录后再继续操作");
        }
        String redisKey = "auth:" + role + ":" + sha256(token);
        return redisTemplate.opsForValue().get(redisKey)
                .flatMap(subjectId -> {
                    request.header(subjectHeader(role), subjectId);
                    request.header(SecurityHeaders.SUBJECT_TYPE, role.toUpperCase());
                    return chain.filter(exchange.mutate().request(request.build()).build());
                })
                .switchIfEmpty(unauthorized(exchange, "登录状态已失效，请重新登录"));
    }

    private ServerHttpRequest.Builder cleanIdentityHeaders(ServerHttpRequest.Builder request) {
        return request.headers(headers -> {
            headers.remove(SecurityHeaders.USER_ID);
            headers.remove(SecurityHeaders.ADMIN_ID);
            headers.remove(SecurityHeaders.RIDER_ID);
            headers.remove(SecurityHeaders.SUBJECT_TYPE);
            headers.remove(SecurityHeaders.GATEWAY_TOKEN);
        });
    }

    private boolean isPublic(String path) {
        for (String pattern : properties.getPublicPaths()) {
            if (pathMatcher.match(pattern, path)) return true;
        }
        return false;
    }

    private String role(String path) {
        if (path.startsWith("/api/user/")) return "user";
        if (path.startsWith("/api/admin/")) return "admin";
        if (path.startsWith("/api/rider/")) return "rider";
        return null;
    }

    private String subjectHeader(String role) {
        if ("admin".equals(role)) return SecurityHeaders.ADMIN_ID;
        if ("rider".equals(role)) return SecurityHeaders.RIDER_ID;
        return SecurityHeaders.USER_ID;
    }

    private String bearer(String authorization) {
        return StringUtils.hasText(authorization) && authorization.startsWith("Bearer ")
                ? authorization.substring(7).trim() : null;
    }

    private String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder(digest.length * 2);
            for (byte item : digest) builder.append(String.format("%02x", item));
            return builder.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }

    private String requestId(String supplied) {
        if (StringUtils.hasText(supplied) && SAFE_REQUEST_ID.matcher(supplied).matches()) return supplied;
        return UUID.randomUUID().toString().replace("-", "");
    }

    private boolean constantTimeEquals(String actual, String expected) {
        if (!StringUtils.hasText(actual) || !StringUtils.hasText(expected)) return false;
        return MessageDigest.isEqual(actual.getBytes(StandardCharsets.UTF_8), expected.getBytes(StandardCharsets.UTF_8));
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String message) {
        try {
            byte[] bytes = objectMapper.writeValueAsBytes(Result.failure(message));
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
            DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(bytes);
            return exchange.getResponse().writeWith(Mono.just(buffer));
        } catch (Exception exception) {
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
