package com.fci.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record RefreshCmd(@NotBlank(message = "refreshToken 不能为空") String refreshToken) {
}