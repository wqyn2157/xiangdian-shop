package com.xiangdian.shop.controller;

import com.xiangdian.shop.common.ApiResponse;
import com.xiangdian.shop.common.AuthHelper;
import com.xiangdian.shop.dto.CartVO;
import com.xiangdian.shop.dto.Requests;
import com.xiangdian.shop.service.CartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@Tag(name = "04. 购物车", description = "当前用户购物车查看、加购、改数量与清空（含版本号乐观锁）")
@RestController
@RequestMapping("/api/v1/cart")
public class CartController {

    private final CartService service;

    public CartController(CartService service) {
        this.service = service;
    }

    @Operation(summary = "获取当前用户购物车")
    @GetMapping
    public ApiResponse<CartVO> currentCart(HttpServletRequest request) {
        return ApiResponse.ok(service.getCart(AuthHelper.requireUserId(request)));
    }

    @Operation(summary = "加入购物车")
    @PostMapping("/items")
    public ApiResponse<CartVO> addItem(
            HttpServletRequest request,
            @Valid @RequestBody Requests.CartItemAddRequest body) {
        int delta = body.getDelta() == null ? 1 : body.getDelta();
        return ApiResponse.ok(service.addItem(AuthHelper.requireUserId(request), body.getProductId(), delta));
    }

    @Operation(summary = "修改购物车商品数量")
    @PutMapping("/items/{productId}")
    public ApiResponse<CartVO> setItemQuantity(
            HttpServletRequest request,
            @PathVariable Long productId,
            @Valid @RequestBody Requests.CartItemSetRequest body) {
        return ApiResponse.ok(service.setItemQuantity(
                AuthHelper.requireUserId(request), productId, body.getQuantity(), body.getCartVersion()
        ));
    }

    @Operation(summary = "移除购物车商品")
    @DeleteMapping("/items/{productId}")
    public ApiResponse<CartVO> removeItem(
            HttpServletRequest request,
            @PathVariable Long productId,
            @RequestParam(required = false) Integer cartVersion) {
        return ApiResponse.ok(service.removeItem(AuthHelper.requireUserId(request), productId, cartVersion));
    }

    @Operation(summary = "清空购物车")
    @DeleteMapping
    public ApiResponse<CartVO> clear(HttpServletRequest request) {
        return ApiResponse.ok(service.clearCart(AuthHelper.requireUserId(request)));
    }
}
