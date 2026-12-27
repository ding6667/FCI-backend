package com.fci.auth.controller;

import com.fci.auth.dto.MemberAuthDtos.MemberLoginCmd;
import com.fci.auth.dto.MemberAuthDtos.MemberLoginVO;
import com.fci.auth.dto.MemberAuthDtos.MemberRefreshCmd;
import com.fci.auth.dto.MemberAuthDtos.MemberRegisterCmd;
import com.fci.auth.dto.MemberAuthDtos.SmsCodeCmd;
import com.fci.auth.dto.MemberAuthDtos.SmsCodeVO;
import com.fci.auth.service.MemberAuthService;
import com.fci.auth.service.MemberSmsCodeService;
import com.fci.common.api.ApiResult;
import com.fci.crm.api.RemoteCrmService;
import com.fci.crm.dto.MallDtos.MemberBriefVO;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 顾客端会员认证（A1–A5），匿名可达（网关白名单 /auth/**）。
 */
@Tag(name = "认证中心-顾客端")
@RestController
@RequestMapping("/auth/member")
public class MemberAuthController {

    private final MemberAuthService memberAuthService;
    private final MemberSmsCodeService smsCodeService;
    private final RemoteCrmService remoteCrmService;

    public MemberAuthController(MemberAuthService memberAuthService, MemberSmsCodeService smsCodeService,
                                RemoteCrmService remoteCrmService) {
        this.memberAuthService = memberAuthService;
        this.smsCodeService = smsCodeService;
        this.remoteCrmService = remoteCrmService;
    }

    @Operation(summary = "A1 发送短信验证码")
    @PostMapping("/sms-code")
    public ApiResult<SmsCodeVO> smsCode(@RequestBody SmsCodeCmd cmd) {
        String phone = cmd.phone() == null ? "" : cmd.phone().trim();
        MemberSmsCodeService.validatePhone(phone);
        String scene = MemberSmsCodeService.normalizeScene(cmd.scene());
        if (MemberSmsCodeService.SCENE_REGISTER.equals(scene)) {
            MemberBriefVO brief = MemberAuthService.unwrap(remoteCrmService.memberByPhone(phone), "查询会员");
            if (brief != null && brief.getMemberId() != null) {
                throw new com.fci.common.exception.BizException("MBR_002", "该手机号已注册，请直接登录");
            }
        }
        return ApiResult.ok(smsCodeService.send(scene, phone));
    }

    @Operation(summary = "A2 会员验证码登录")
    @PostMapping("/login")
    public ApiResult<MemberLoginVO> login(@RequestBody MemberLoginCmd cmd) {
        return ApiResult.ok(memberAuthService.login(cmd));
    }

    @Operation(summary = "A3 会员注册")
    @PostMapping("/register")
    public ApiResult<MemberLoginVO> register(@RequestBody MemberRegisterCmd cmd) {
        return ApiResult.ok(memberAuthService.register(cmd));
    }

    @Operation(summary = "A4 刷新会员令牌")
    @PostMapping("/refresh")
    public ApiResult<MemberLoginVO> refresh(@RequestBody MemberRefreshCmd cmd) {
        return ApiResult.ok(memberAuthService.refresh(cmd));
    }

    @Operation(summary = "A5 会员登出")
    @PostMapping("/logout")
    public ApiResult<Void> logout(@RequestBody MemberRefreshCmd cmd) {
        memberAuthService.logout(cmd);
        return ApiResult.ok();
    }
}