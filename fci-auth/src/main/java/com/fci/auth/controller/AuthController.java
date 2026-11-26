package com.fci.auth.controller;

import com.fci.auth.dto.LoginCmd;
import com.fci.auth.dto.LoginVO;
import com.fci.auth.dto.RefreshCmd;
import com.fci.auth.service.AuthService;
import com.fci.common.api.ApiResult;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ApiResult<LoginVO> login(@Valid @RequestBody LoginCmd command) {
        return ApiResult.ok(authService.login(command));
    }

    @PostMapping("/refresh")
    public ApiResult<LoginVO> refresh(@Valid @RequestBody RefreshCmd command) {
        return ApiResult.ok(authService.refresh(command));
    }

    @PostMapping("/logout")
    public ApiResult<Void> logout(@Valid @RequestBody RefreshCmd command) {
        authService.logout(command);
        return ApiResult.ok();
    }
}