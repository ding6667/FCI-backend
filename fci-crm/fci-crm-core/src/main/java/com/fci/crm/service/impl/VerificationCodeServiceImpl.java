package com.fci.crm.service.impl;

import com.fci.crm.service.VerificationCodeService;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 验证码服务：6 位验证码，5 分钟有效，最多错误 5 次。
 */
@Service
public class VerificationCodeServiceImpl implements VerificationCodeService {

    private static final long TTL_MINUTES = 5;
    private static final int MAX_ATTEMPTS = 5;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, CodeEntry> codes = new ConcurrentHashMap<>();

    @Override
    public String sendCode(String phone) {
        String code = String.format("%06d", random.nextInt(1_000_000));
        codes.put(phone, new CodeEntry(code, LocalDateTime.now().plusMinutes(TTL_MINUTES), 0));
        return code;
    }

    @Override
    public boolean verify(String phone, String code) {
        CodeEntry entry = codes.get(phone);
        if (entry == null || entry.expireAt.isBefore(LocalDateTime.now()) || entry.attempts >= MAX_ATTEMPTS) {
            return false;
        }
        entry.attempts++;
        if (!entry.code.equals(code)) {
            return false;
        }
        codes.remove(phone);
        return true;
    }

    private static final class CodeEntry {
        private final String code;
        private final LocalDateTime expireAt;
        private int attempts;

        private CodeEntry(String code, LocalDateTime expireAt, int attempts) {
            this.code = code;
            this.expireAt = expireAt;
            this.attempts = attempts;
        }
    }
}
