package com.medicine.service.impl;

import com.medicine.service.AdminTokenService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

/**
 * 该实现类主要生成管理员token，用于jwt鉴权
 */
@Service
public class AdminTokenServiceImpl implements AdminTokenService {

    // SecureRandom 是 Java 中用于生成‌加密强随机数‌的类
    private static final SecureRandom RANDOM = new SecureRandom();

    private final StringRedisTemplate redisTemplate;
    private final long expiresInSeconds;

    public AdminTokenServiceImpl(StringRedisTemplate redisTemplate,
                                 @Value("${medicine.auth.admin-token-ttl-seconds:28800}") long expiresInSeconds) {
        this.redisTemplate = redisTemplate;
        this.expiresInSeconds = expiresInSeconds;
    }

    /**
     * 创建jwt鉴权token，前端发请求时需要携带这个token（前端使用axios拦截请求并附上这个token）
     * redis保存格式(key: auth:admin:{token}, value: 管理员id)
     * @param adminId 管理员id
     * @return 生成的token
     */
    @Override
    public String createToken(Long adminId) {
        byte[] bytes = new byte[32];
        // 随机生成32字节的字符串
        RANDOM.nextBytes(bytes);
        // 加密这个随机字符串，即token
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        // 在redis中存储这个token，并指定时长
        redisTemplate.opsForValue().set(tokenKey(token), String.valueOf(adminId), expiresInSeconds, TimeUnit.SECONDS);
        return token;
    }

    /**
     * 接收来自前端请求的token
     * @param token 前端请求中携带的token
     * @return token有效则返回管理员id
     */
    @Override
    public Long resolveAdminId(String token) {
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

    /**
     *
     * @param token
     */
    @Override
    public void revokeToken(String token) {
        if (token != null && !token.trim().isEmpty()) {
            redisTemplate.delete(tokenKey(token));
        }
    }

    /**
     *
     * @return
     */
    @Override
    public long getExpiresInSeconds() {
        return expiresInSeconds;
    }

    /**
     *
     * @param token
     * @return
     */
    private String tokenKey(String token) {
        return "auth:admin:" + sha256(token);
    }

    /**
     *
     * @param value
     * @return
     */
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
