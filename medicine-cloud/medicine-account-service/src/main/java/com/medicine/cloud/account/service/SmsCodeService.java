package com.medicine.cloud.account.service;

import com.medicine.cloud.common.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class SmsCodeService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final StringRedisTemplate redisTemplate;
    private final boolean mockEnabled;

    public SmsCodeService(StringRedisTemplate redisTemplate,
                          @Value("${medicine.sms.mock-enabled:true}") boolean mockEnabled) {
        this.redisTemplate = redisTemplate;
        this.mockEnabled = mockEnabled;
    }

    public Map<String, Object> send(String phone, String clientIp) {
        rateLimit("sms:login:day:" + phone + ":" + LocalDate.now(), 10, 2, TimeUnit.DAYS);
        String hour = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHH"));
        rateLimit("sms:login:ip:" + normalizeIp(clientIp) + ":" + hour, 30, 2, TimeUnit.HOURS);
        Boolean first = redisTemplate.opsForValue().setIfAbsent("sms:login:cooldown:" + phone, "1", 60, TimeUnit.SECONDS);
        if (!Boolean.TRUE.equals(first)) throw new BusinessException("SMS_TOO_FREQUENT", "请稍后重新获取验证码");
        if (!mockEnabled) throw new BusinessException("SMS_PROVIDER_NOT_CONFIGURED", "短信供应商尚未配置");
        String code = String.format("%06d", RANDOM.nextInt(1000000));
        redisTemplate.opsForValue().set(codeKey(phone), code, 300, TimeUnit.SECONDS);
        redisTemplate.delete(attemptKey(phone));
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("expiresIn", 300);
        result.put("resendAfter", 60);
        result.put("debugCode", code);
        return result;
    }

    public void verify(String phone, String code) {
        String lua = "local stored=redis.call('get',KEYS[1]); "
                + "if not stored then return -1 end; "
                + "if stored==ARGV[1] then redis.call('del',KEYS[1]); redis.call('del',KEYS[2]); return 1 end; "
                + "local count=redis.call('incr',KEYS[2]); if count==1 then redis.call('expire',KEYS[2],300) end; "
                + "if count>=5 then redis.call('del',KEYS[1]); return -2 end; return 0";
        Long result = redisTemplate.execute(new DefaultRedisScript<Long>(lua, Long.class),
                Arrays.asList(codeKey(phone), attemptKey(phone)), code);
        if (result == null || result == -1L) throw new BusinessException("SMS_EXPIRED", "验证码已过期");
        if (result == -2L) throw new BusinessException("SMS_TOO_MANY_ATTEMPTS", "验证码错误次数过多");
        if (result != 1L) throw new BusinessException("SMS_INCORRECT", "验证码不正确");
    }

    private void rateLimit(String key, int limit, long timeout, TimeUnit unit) {
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1) redisTemplate.expire(key, timeout, unit);
        if (count != null && count > limit) throw new BusinessException("SMS_RATE_LIMITED", "验证码请求过于频繁");
    }

    private String codeKey(String phone) { return "sms:login:code:" + phone; }
    private String attemptKey(String phone) { return "sms:login:attempt:" + phone; }
    private String normalizeIp(String ip) { return ip == null ? "unknown" : ip.replace(':', '_'); }
}
