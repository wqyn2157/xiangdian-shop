package com.xiangdian.shop.controller;

import com.xiangdian.shop.common.ApiResponse;
import com.xiangdian.shop.common.AuthHelper;
import com.xiangdian.shop.dto.ExtraRequests;
import com.xiangdian.shop.entity.Address;
import com.xiangdian.shop.service.AddressService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "08. 收货地址", description = "当前用户收货地址簿的增删改查与默认地址设置")
@RestController
@RequestMapping("/api/v1/addresses")
public class AddressController {

    private final AddressService addressService;

    public AddressController(AddressService addressService) {
        this.addressService = addressService;
    }

    @Operation(summary = "查询我的收货地址列表")
    @GetMapping
    public ApiResponse<List<Address>> list(HttpServletRequest request) {
        return ApiResponse.ok(addressService.listByUser(AuthHelper.requireUserId(request)));
    }

    @Operation(summary = "新增收货地址")
    @PostMapping
    public ResponseEntity<ApiResponse<Address>> create(
            HttpServletRequest request,
            @Valid @RequestBody ExtraRequests.AddressRequest body) {
        Long userId = AuthHelper.requireUserId(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(addressService.create(userId, body)));
    }

    @Operation(summary = "编辑收货地址")
    @PutMapping("/{id}")
    public ApiResponse<Address> update(
            HttpServletRequest request,
            @PathVariable Long id,
            @Valid @RequestBody ExtraRequests.AddressRequest body) {
        return ApiResponse.ok(addressService.update(AuthHelper.requireUserId(request), id, body));
    }

    @Operation(summary = "设为默认收货地址")
    @PatchMapping("/{id}/default")
    public ApiResponse<Address> setDefault(HttpServletRequest request, @PathVariable Long id) {
        return ApiResponse.ok(addressService.setDefault(AuthHelper.requireUserId(request), id));
    }

    @Operation(summary = "删除收货地址")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> remove(HttpServletRequest request, @PathVariable Long id) {
        addressService.delete(AuthHelper.requireUserId(request), id);
        return ApiResponse.okMessage("收货地址已删除");
    }
}
