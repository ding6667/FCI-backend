package com.fci.auth.service;

import com.fci.auth.dto.MemberAuthDtos.SmsCodeVO;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;

/**
 * 顾客端短信验证码：Redis 存储、60 秒冷却、5 次错误作废、mock 模式固定码 123456。
 */
@Service
public class MemberSmsCodeService {

    private static final Logger log = LoggerFactory.getLogger(MemberSmsCodeService.class);

    public static final String SCENE_LOGIN = "LOGIN";
    public static final String SCENE_REGISTER = "REGISTER";
    private static final String MOCK_CODE = "123456";
    private static final int EXPIRE_SECONDS = 300;
    private static final int COOLDOWN_SECONDS = 60;
    private static final int MAX_TRIES = 5;
    private static final String KEY_PREFIX = "fci:auth:mall:sms:";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final StringRedisTemplate redisTemplate;
    private final boolean mock;

    public MemberSmsCodeService(StringRedisTemplate redisTemplate,
                                @Value("${fci.auth.mall.sms.mock:true}") boolean mock) {
        this.redisTemplate = redisTemplate;
        this.mock = mock;
    }

    public boolean isMock() {
        return mock;
    }

    public static String normalizeScene(String scene) {
        if (scene == null || scene.isBlank()) {
            return SCENE_LOGIN;
        }
        String upper = scene.trim().toUpperCase();
        if (!SCENE_LOGIN.equals(upper) && !SCENE_REGISTER.equals(upper)) {
            throw new BizException(ErrorCode.COMMON_400, "验证码场景仅支持 LOGIN / REGISTER");
        }
        return upper;
    }

    public static void validatePhone(String phone) {
        if (phone == null || !phone.trim().matches("^1[3-9]\\d{9}$")) {
            throw new BizException(ErrorCode.COMMON_400, "请输入正确的 11 位手机号");
        }
    }

    /**
     * 生成并下发验证码（调用方已完成注册场景的手机号预检）。
     */
    public SmsCodeVO send(String scene, String phone) {
        String cdKey = KEY_PREFIX + "cd:" + scene + ":" + phone;
        Boolean acquired = redisTemplate.opsForValue().setIfAbsent(cdKey, "1", Duration.ofSeconds(COOLDOWN_SECONDS));
        if (!Boolean.TRUE.equals(acquired)) {
            throw new BizException("AUTH_M_006", "获取验证码过于频繁，请 60 秒后再试");
        }
        String code = mock ? MOCK_CODE : String.format("%06d", RANDOM.nextInt(1_000_000));
        String smsKey = KEY_PREFIX + scene + ":" + phone;
        String tryKey = KEY_PREFIX + "try:" + scene + ":" + phone;
        try {
            redisTemplate.opsForValue().set(smsKey, code, Duration.ofSeconds(EXPIRE_SECONDS));
            redisTemplate.delete(tryKey);
            if (mock) {
                log.info("[mock] 短信验证码 scene={} phone={} code={}", scene, phone, code);
            } else {
                log.info("短信验证码已生成 scene={} phone={}", scene, phone);
            }
        } catch (RuntimeException e) {
            redisTemplate.delete(cdKey);
            log.error("短信验证码发送失败 scene={} phone={}", scene, phone, e);
            throw new BizException("AUTH_M_003", "短信验证码发送失败，请稍后再试");
        }
        return new SmsCodeVO(EXPIRE_SECONDS, COOLDOWN_SECONDS, mock ? code : null);
    }

    /**
     * 校验验证码：失败累计错误次数，达到 5 次作废当前码。
     */
    public void verify(String scene, String phone, String code) {
        if (code == null || !code.trim().matches("^\\d{6}$")) {
            throw new BizException("AUTH_M_002", "验证码错误或已过期");
        }
        String smsKey = KEY_PREFIX + scene + ":" + phone;
        String tryKey = KEY_PREFIX + "try:" + scene + ":" + phone;
        String expected = redisTemplate.opsForValue().get(smsKey);
        if (expected == null) {
            throw new BizException("AUTH_M_002", "验证码错误或已过期");
        }
        if (!expected.equals(code.trim())) {
            Long tries = redisTemplate.opsForValue().increment(tryKey);
            if (tries != null && tries == 1L) {
                redisTemplate.expire(tryKey, Duration.ofSeconds(EXPIRE_SECONDS));
            }
            if (tries != null && tries >= MAX_TRIES) {
                redisTemplate.delete(smsKey);
                redisTemplate.delete(tryKey);
            }
            throw new BizException("AUTH_M_002", "验证码错误或已过期");
        }
        redisTemplate.delete(smsKey);
        redisTemplate.delete(tryKey);
    }
}