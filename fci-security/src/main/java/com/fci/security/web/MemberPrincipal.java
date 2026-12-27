package com.fci.security.web;

/**
 * 顾客端会员身份（由网关注入的 X-Member-Id 头解析）。
 */
public record MemberPrincipal(long memberId, String name) {
}