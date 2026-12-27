package com.fci.security.web;

import jakarta.servlet.http.HttpServletRequest;

import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;

import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 当前会员读取入口：只认网关注入的 {@code X-Member-Id} 头，请求参数/请求体中的 memberId 一律忽略。
 */
public class CurrentMemberResolver {

    public static final String HEADER_MEMBER_ID = MemberHeaderAuthenticationFilter.HEADER_MEMBER_ID;
    public static final String HEADER_MEMBER_NAME = MemberHeaderAuthenticationFilter.HEADER_MEMBER_NAME;

    /**
     * 当前会员 ID；无会员身份返回 null。
     */
    public Long currentId() {
        HttpServletRequest request = currentRequest();
        if (request == null) {
            return null;
        }
        String value = request.getHeader(HEADER_MEMBER_ID);
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 当前会员 ID；无会员身份抛出 COMMON_401。
     */
    public long requireId() {
        Long id = currentId();
        if (id == null) {
            throw new BizException(ErrorCode.COMMON_401);
        }
        return id;
    }

    private static HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            return attributes.getRequest();
        }
        return null;
    }
}