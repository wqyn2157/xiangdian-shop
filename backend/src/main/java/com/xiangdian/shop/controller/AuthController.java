package com.xiangdian.shop.controller;

import com.xiangdian.shop.common.ApiResponse;
import com.xiangdian.shop.common.AuthHelper;
import com.xiangdian.shop.dto.ExtraRequests;
import com.xiangdian.shop.entity.User;
import com.xiangdian.shop.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "01. 认证与登录", description = "用户注册、密码登录与当前登录态查询")
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "账号密码登录", description = "支持用户名或手机号登录，返回 Bearer Token 与用户信息")
    @PostMapping("/login")
    public ApiResponse<Map<String, Object>> login(@Valid @RequestBody ExtraRequests.LoginRequest body) {
        return ApiResponse.ok(authService.login(body));
    }

    @Operation(summary = "新用户注册", description = "注册普通买家账号并自动返回登录 Token")
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<Map<String, Object>>> register(@Valid @RequestBody ExtraRequests.RegisterRequest body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(authService.register(body)));
    }

    @Operation(summary = "获取当前登录用户信息")
    @GetMapping("/me")
    public ApiResponse<User> me(HttpServletRequest request) {
        return ApiResponse.ok(AuthHelper.requireLogin(request));
    }
}
