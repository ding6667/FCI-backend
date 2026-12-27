package com.fci.crm.service;

/**
 * 会员注册短信验证码服务（演示环境为本地 mock，不接真实短信平台）。
 */
public interface VerificationCodeService {

    String sendCode(String phone);

    boolean verify(String phone, String code);
}
