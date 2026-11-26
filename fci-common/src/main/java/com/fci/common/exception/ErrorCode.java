package com.fci.common.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {

    OK("0", "ok", HttpStatus.OK),

    COMMON_400("COMMON_400", "参数校验失败", HttpStatus.BAD_REQUEST),
    COMMON_401("COMMON_401", "未认证", HttpStatus.UNAUTHORIZED),
    COMMON_403("COMMON_403", "无权限", HttpStatus.FORBIDDEN),
    COMMON_404("COMMON_404", "资源不存在", HttpStatus.NOT_FOUND),
    COMMON_409("COMMON_409", "数据冲突", HttpStatus.CONFLICT),
    COMMON_500("COMMON_500", "系统繁忙", HttpStatus.INTERNAL_SERVER_ERROR),
    COMMON_503("COMMON_503", "内部调用被拒绝", HttpStatus.FORBIDDEN),

    AUTH_001("AUTH_001", "账号或口令错误", HttpStatus.UNAUTHORIZED),
    AUTH_003("AUTH_003", "账号已冻结、离职或锁定", HttpStatus.UNAUTHORIZED),
    AUTH_004("AUTH_004", "令牌无效或已过期", HttpStatus.UNAUTHORIZED),

    EMP_001("EMP_001", "工号、手机号或登录名已存在", HttpStatus.OK),
    EMP_002("EMP_002", "额度设置超过操作人自身额度", HttpStatus.OK),
    EMP_003("EMP_003", "存在未完结审批单，不得离职", HttpStatus.OK),
    EMP_004("EMP_004", "角色或权限无效、内置角色禁止删除", HttpStatus.OK),
    EMP_403("EMP_403", "无权限执行该操作", HttpStatus.FORBIDDEN),

    APR_001("APR_001", "审批链缺失", HttpStatus.OK),
    APR_002("APR_002", "越权裁决或额度不足", HttpStatus.OK),
    APR_003("APR_003", "审批单不存在或已完结", HttpStatus.OK);

    private final String code;
    private final String message;
    private final HttpStatus httpStatus;

    ErrorCode(String code, String message, HttpStatus httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }

    public static ErrorCode fromCode(String code) {
        for (ErrorCode value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    /**
     * null 表示 HTTP 200。
     */
    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}