package com.fci.auth.dto;

/**
 * {@code /inner/employee/load-user} 的响应包壳；用 record 保证 Feign/Jackson 反序列化稳定。
 */
public record LoadUserResponse(String code, String message, RemoteUser data) {
}