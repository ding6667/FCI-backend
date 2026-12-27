package com.fci.security.web;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.fci.security.jwt.JwtTokenService;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 将网关注入的 {@code X-Member-Id / X-Member-Name} 转换为 Spring Security 认证，
 * 授予 {@code MALL_MEMBER} 权限供顾客端 Controller 的 {@code @PreAuthorize} 判定。
 *
 * <p>以普通 Filter Bean 形式注册（位于 Spring Security 过滤链之后、DispatcherServlet 之前），
 * 请求线程处理完毕后清理上下文；员工请求不含 X-Member-Id 时直接放行。</p>
 */
public class MemberHeaderAuthenticationFilter extends OncePerRequestFilter {

    public static final String HEADER_MEMBER_ID = "X-Member-Id";
    public static final String HEADER_MEMBER_NAME = "X-Member-Name";
    public static final String AUTHORITY = JwtTokenService.PERM_MALL_MEMBER;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        boolean applied = false;
        // 注意：Spring Security 匿名过滤器会把未认证请求标成 AnonymousAuthenticationToken，这里只覆盖匿名/空认证
        if (isAnonymousOrEmpty(SecurityContextHolder.getContext().getAuthentication())) {
            Long memberId = parseLong(request.getHeader(HEADER_MEMBER_ID));
            if (memberId != null) {
                MemberPrincipal principal = new MemberPrincipal(memberId, decodeName(request.getHeader(HEADER_MEMBER_NAME)));
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                        principal, null, List.of(new SimpleGrantedAuthority(AUTHORITY)));
                SecurityContextHolder.getContext().setAuthentication(authentication);
                applied = true;
            }
        }
        try {
            chain.doFilter(request, response);
        } finally {
            if (applied) {
                SecurityContextHolder.clearContext();
            }
        }
    }

    private static boolean isAnonymousOrEmpty(Authentication existing) {
        return existing == null || existing instanceof AnonymousAuthenticationToken || !existing.isAuthenticated();
    }

    private static Long parseLong(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String decodeName(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return URLDecoder.decode(value, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return value;
        }
    }
}