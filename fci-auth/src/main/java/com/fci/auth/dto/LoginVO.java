package com.fci.auth.dto;

import java.util.List;

public record LoginVO(String accessToken, String refreshToken, long expiresIn, UserInfo user,
                      List<String> permissions) {
}