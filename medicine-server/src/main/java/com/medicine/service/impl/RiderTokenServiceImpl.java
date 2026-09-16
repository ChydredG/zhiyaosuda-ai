package com.medicine.service.impl;

import com.medicine.service.RiderTokenService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

/** 使用 Redis 保存骑手登录令牌。 */
@Service
public class RiderTokenServiceImpl implements RiderTokenService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final StringRedisTemplate redisTemplate;
    private final long expiresInSeconds;

    public RiderTokenServiceImpl(StringRedisTemplate redisTemplate,
                                 @Value("${medicine.auth.rider-token-ttl-seconds:604800}") long expiresInSeconds) {
        this.redisTemplate = redisTemplate;
        this.expiresInSeconds = expiresInSeconds;
    }

    /**
     * 生成高强度随机令牌，将摘要作为 Redis key 保存，避免 Redis 泄露时暴露原始令牌。
     */
    @Override
    public String createToken(Long riderId) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        redisTemplate.opsForValue().set(tokenKey(token), String.valueOf(riderId), expiresInSeconds, TimeUnit.SECONDS);
        return token;
    }

    /**
     * 从 Redis 读取令牌对应的骑手 ID，令牌不存在或内容异常时返回 null。
     */
    @Override
    public Long resolveRiderId(String token) {
        if (token == null || token.trim().isEmpty()) return null;
        String value = redisTemplate.opsForValue().get(tokenKey(token));
        if (value == null) return null;
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    /**
     * 删除骑手令牌对应的 Redis 记录，使退出登录立即生效。
     */
    @Override
    public void revokeToken(String token) {
        if (token != null && !token.trim().isEmpty()) redisTemplate.delete(tokenKey(token));
    }

    /**
     * 返回配置的骑手登录有效期，供登录响应告知前端。
     */
    @Override
    public long getExpiresInSeconds() {
        return expiresInSeconds;
    }

    /** 用令牌摘要构造骑手登录态 Redis key。 */
    private String tokenKey(String token) {
        return "auth:rider:" + sha256(token);
    }

    /** 计算稳定的 SHA-256 十六进制摘要。 */
    private String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(digest.length * 2);
            for (byte item : digest) result.append(String.format("%02x", item));
            return result.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("当前 Java 环境不支持 SHA-256", exception);
        }
    }
}
