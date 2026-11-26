package com.fci.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginCmd(@NotBlank(message = "用户名不能为空") String username,
                       @NotBlank(message = "口令不能为空") String password) {
}