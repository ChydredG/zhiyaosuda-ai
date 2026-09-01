package com.medicine.service.impl;

import com.medicine.common.exception.BusinessException;
import com.medicine.pojo.vo.SmsCodeVO;
import com.medicine.service.SmsCodeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class SmsCodeServiceImpl implements SmsCodeService {

    private static final int CODE_TTL_SECONDS = 300;
    private static final int RESEND_SECONDS = 60;
    private static final int PHONE_DAILY_LIMIT = 10;
    private static final int IP_HOURLY_LIMIT = 30;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final StringRedisTemplate redisTemplate;
    private final boolean mockEnabled;

    public SmsCodeServiceImpl(StringRedisTemplate redisTemplate,
                              @Value("${medicine.sms.mock-enabled:true}") boolean mockEnabled) {
        this.redisTemplate = redisTemplate;
        this.mockEnabled = mockEnabled;
    }

    @Override
    public SmsCodeVO sendLoginCode(String phone, String clientIp) {
        checkRateLimit("sms:login:day:" + phone + ":" + LocalDate.now(), PHONE_DAILY_LIMIT, 2, TimeUnit.DAYS,
                "该手机号今天获取验证码次数过多");
        String hour = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHH"));
        checkRateLimit("sms:login:ip:" + normalizeIp(clientIp) + ":" + hour, IP_HOURLY_LIMIT, 2, TimeUnit.HOURS,
                "当前网络获取验证码次数过多");

        String cooldownKey = "sms:login:cooldown:" + phone;
        Boolean firstRequest = redisTemplate.opsForValue()
                .setIfAbsent(cooldownKey, "1", RESEND_SECONDS, TimeUnit.SECONDS);
        if (!Boolean.TRUE.equals(firstRequest)) {
            Long remaining = redisTemplate.getExpire(cooldownKey, TimeUnit.SECONDS);
            throw new BusinessException("SMS_SEND_TOO_FREQUENTLY",
                    "请在 " + Math.max(remaining == null ? RESEND_SECONDS : remaining, 1L) + " 秒后重新获取验证码");
        }

        String code = String.format("%06d", RANDOM.nextInt(1000000));
        redisTemplate.opsForValue().set(codeKey(phone), code, CODE_TTL_SECONDS, TimeUnit.SECONDS);
        redisTemplate.delete(attemptKey(phone));

        if (!mockEnabled) {
            redisTemplate.delete(cooldownKey);
            redisTemplate.delete(codeKey(phone));
            throw new BusinessException("SMS_PROVIDER_NOT_CONFIGURED", "短信服务尚未配置");
        }
        log.info("开发环境登录验证码已生成，手机号={}，验证码={}", maskPhone(phone), code);
        return SmsCodeVO.builder()
                .expiresIn(CODE_TTL_SECONDS)
                .resendAfter(RESEND_SECONDS)
                .debugCode(code)
                .build();
    }

    @Override
    public void verifyLoginCode(String phone, String code) {
        String lua = "local stored=redis.call('get',KEYS[1]); "
                + "if not stored then return -1 end; "
                + "if stored==ARGV[1] then redis.call('del',KEYS[1]); redis.call('del',KEYS[2]); return 1 end; "
                + "local count=redis.call('incr',KEYS[2]); "
                + "if count==1 then redis.call('expire',KEYS[2],300) end; "
                + "if count>=5 then redis.call('del',KEYS[1]); return -2 end; return 0";
        Long result = redisTemplate.execute(new DefaultRedisScript<Long>(lua, Long.class),
                Arrays.asList(codeKey(phone), attemptKey(phone)), code);
        if (result == null || result == -1L) {
            throw new BusinessException("SMS_CODE_EXPIRED", "验证码已过期，请重新获取");
        }
        if (result == -2L) {
            throw new BusinessException("SMS_CODE_TOO_MANY_ATTEMPTS", "验证码错误次数过多，请重新获取");
        }
        if (result != 1L) {
            throw new BusinessException("SMS_CODE_INCORRECT", "验证码不正确");
        }
    }

    private void checkRateLimit(String key, int limit, long timeout, TimeUnit unit, String message) {
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redisTemplate.expire(key, timeout, unit);
        }
        if (count != null && count > limit) {
            throw new BusinessException("SMS_RATE_LIMITED", message);
        }
    }

    private String codeKey(String phone) {
        return "sms:login:code:" + phone;
    }

    private String attemptKey(String phone) {
        return "sms:login:attempt:" + phone;
    }

    private String normalizeIp(String clientIp) {
        return clientIp == null || clientIp.trim().isEmpty() ? "unknown" : clientIp.replace(':', '_');
    }

    private String maskPhone(String phone) {
        return phone.substring(0, 3) + "****" + phone.substring(7);
    }
}
