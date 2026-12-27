package com.fci.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 顾客端会员认证出入参（A1–A5）。
 */
public final class MemberAuthDtos {

    private MemberAuthDtos() {
    }

    @Schema(description = "发送短信验证码入参")
    public record SmsCodeCmd(
            @Schema(description = "手机号", example = "13800132046") String phone,
            @Schema(description = "场景：LOGIN / REGISTER，缺省 LOGIN", example = "LOGIN") String scene) {
    }

    @Schema(description = "发送短信验证码结果")
    public record SmsCodeVO(
            @Schema(description = "验证码有效期（秒）") int expiresInSeconds,
            @Schema(description = "重发冷却（秒）") int cooldownSeconds,
            @Schema(description = "演示验证码（仅 mock 模式有值）") String demoCode) {
    }

    @Schema(description = "会员登录入参")
    public record MemberLoginCmd(
            @Schema(description = "手机号", example = "13800132046") String phone,
            @Schema(description = "短信验证码", example = "123456") String code) {
    }

    @Schema(description = "会员注册入参")
    public record MemberRegisterCmd(
            @Schema(description = "手机号", example = "13800139001") String phone,
            @Schema(description = "短信验证码", example = "123456") String code,
            @Schema(description = "昵称", example = "小满") String nickname,
            @Schema(description = "是否已阅读并同意用户协议") Boolean agreed) {
    }

    @Schema(description = "会员刷新令牌入参")
    public record MemberRefreshCmd(
            @Schema(description = "刷新令牌") String refreshToken) {
    }

    @Schema(description = "会员登录/注册结果")
    public record MemberLoginVO(
            @Schema(description = "访问令牌") String accessToken,
            @Schema(description = "刷新令牌") String refreshToken,
            @Schema(description = "访问令牌有效期（秒）") long expiresIn,
            @Schema(description = "会员ID") long memberId,
            @Schema(description = "昵称") String nickname) {
    }
}