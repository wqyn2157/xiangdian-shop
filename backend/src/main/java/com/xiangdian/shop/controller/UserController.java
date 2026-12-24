package com.xiangdian.shop.controller;

import com.xiangdian.shop.common.ApiResponse;
import com.xiangdian.shop.common.AuthHelper;
import com.xiangdian.shop.dto.ExtraRequests;
import com.xiangdian.shop.dto.Requests;
import com.xiangdian.shop.entity.User;
import com.xiangdian.shop.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "11. 用户中心", description = "个人主页汇总、修改个人资料密码与商家用户管理")
@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @Operation(summary = "查询全部用户列表（商家）")
    @GetMapping
    public ApiResponse<List<User>> list(HttpServletRequest request) {
        AuthHelper.requireMerchant(request);
        return ApiResponse.ok(service.listAll());
    }

    @Operation(summary = "获取当前用户个人中心概览")
    @GetMapping("/me")
    public ApiResponse<Map<String, Object>> currentProfile(HttpServletRequest request) {
        return ApiResponse.ok(service.getProfileSummary(AuthHelper.requireUserId(request)));
    }

    @Operation(summary = "修改个人资料与密码")
    @PutMapping("/me")
    public ApiResponse<User> updateMe(
            HttpServletRequest request,
            @Valid @RequestBody ExtraRequests.ProfileUpdateRequest body) {
        return ApiResponse.ok(service.updateSelfProfile(AuthHelper.requireUserId(request), body));
    }

    @Operation(summary = "查询用户详情（商家）")
    @GetMapping("/{id}")
    public ApiResponse<User> detail(HttpServletRequest request, @PathVariable Long id) {
        AuthHelper.requireMerchant(request);
        return ApiResponse.ok(service.getById(id));
    }

    @Operation(summary = "新增用户（商家）")
    @PostMapping
    public ResponseEntity<ApiResponse<User>> create(
            HttpServletRequest request,
            @Valid @RequestBody Requests.UserRequest body) {
        AuthHelper.requireMerchant(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(service.create(body)));
    }

    @Operation(summary = "编辑用户（商家）")
    @PutMapping("/{id}")
    public ApiResponse<User> update(
            HttpServletRequest request,
            @PathVariable Long id,
            @Valid @RequestBody Requests.UserRequest body) {
        AuthHelper.requireMerchant(request);
        return ApiResponse.ok(service.update(id, body));
    }

    @Operation(summary = "启用或禁用用户（商家）")
    @PatchMapping("/{id}/status")
    public ApiResponse<User> changeStatus(
            HttpServletRequest request,
            @PathVariable Long id,
            @Valid @RequestBody Requests.StatusUpdateRequest body) {
        AuthHelper.requireMerchant(request);
        return ApiResponse.ok(service.updateStatus(id, body.getStatus()));
    }

    @Operation(summary = "删除用户（商家）")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> remove(HttpServletRequest request, @PathVariable Long id) {
        AuthHelper.requireMerchant(request);
        service.delete(id);
        return ApiResponse.okMessage("用户已删除");
    }
}
