package com.medicine.cloud.account.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

@Service
public class TokenService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final StringRedisTemplate redisTemplate;
    private final long userTtl;
    private final long adminTtl;
    private final long riderTtl;

    public TokenService(StringRedisTemplate redisTemplate,
                        @Value("${medicine.auth.user-token-ttl-seconds:604800}") long userTtl,
                        @Value("${medicine.auth.admin-token-ttl-seconds:28800}") long adminTtl,
                        @Value("${medicine.auth.rider-token-ttl-seconds:604800}") long riderTtl) {
        this.redisTemplate = redisTemplate;
        this.userTtl = userTtl;
        this.adminTtl = adminTtl;
        this.riderTtl = riderTtl;
    }

    public String create(String role, Long subjectId) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        redisTemplate.opsForValue().set(key(role, token), String.valueOf(subjectId), ttl(role), TimeUnit.SECONDS);
        return token;
    }

    public void revoke(String role, String token) {
        if (token != null && !token.trim().isEmpty()) redisTemplate.delete(key(role, token));
    }

    public long ttl(String role) {
        if ("admin".equals(role)) return adminTtl;
        if ("rider".equals(role)) return riderTtl;
        return userTtl;
    }

    private String key(String role, String token) {
        return "auth:" + role + ":" + sha256(token);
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
}
