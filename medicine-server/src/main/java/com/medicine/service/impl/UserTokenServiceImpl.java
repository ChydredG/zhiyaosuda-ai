package com.medicine.service.impl;

import com.medicine.service.UserTokenService;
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
public class UserTokenServiceImpl implements UserTokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final StringRedisTemplate redisTemplate;
    private final long expiresInSeconds;

    public UserTokenServiceImpl(StringRedisTemplate redisTemplate,
                                @Value("${medicine.auth.user-token-ttl-seconds:604800}") long expiresInSeconds) {
        this.redisTemplate = redisTemplate;
        this.expiresInSeconds = expiresInSeconds;
    }

    @Override
    public String createToken(Long userId) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        redisTemplate.opsForValue().set(tokenKey(token), String.valueOf(userId), expiresInSeconds, TimeUnit.SECONDS);
        return token;
    }

    @Override
    public Long resolveUserId(String token) {
        if (token == null || token.trim().isEmpty()) {
            return null;
        }
        String value = redisTemplate.opsForValue().get(tokenKey(token));
        if (value == null) {
            return null;
        }
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    @Override
    public void revokeToken(String token) {
        if (token != null && !token.trim().isEmpty()) {
            redisTemplate.delete(tokenKey(token));
        }
    }

    @Override
    public long getExpiresInSeconds() {
        return expiresInSeconds;
    }

    private String tokenKey(String token) {
        return "auth:user:" + sha256(token);
    }

    private String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(digest.length * 2);
            for (byte item : digest) {
                result.append(String.format("%02x", item));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("当前 Java 环境不支持 SHA-256", exception);
        }
    }
}
