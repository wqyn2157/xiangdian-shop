package com.xiangdian.shop.controller;

import com.xiangdian.shop.common.ApiResponse;
import com.xiangdian.shop.common.AuthHelper;
import com.xiangdian.shop.dto.ProductVO;
import com.xiangdian.shop.service.FavoriteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "09. 商品收藏", description = "商品收藏夹列表、收藏状态查询、收藏与取消收藏")
@RestController
@RequestMapping("/api/v1/favorites")
public class FavoriteController {

    private final FavoriteService favoriteService;

    public FavoriteController(FavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    @Operation(summary = "查询我的收藏夹")
    @GetMapping
    public ApiResponse<List<ProductVO>> list(HttpServletRequest request) {
        return ApiResponse.ok(favoriteService.listFavorites(AuthHelper.requireUserId(request)));
    }

    @Operation(summary = "查询某商品是否已收藏")
    @GetMapping("/{productId}/status")
    public ApiResponse<Map<String, Boolean>> status(HttpServletRequest request, @PathVariable Long productId) {
        Long userId = AuthHelper.requireUserId(request);
        return ApiResponse.ok(Map.of("favorited", favoriteService.isFavorited(userId, productId)));
    }

    @Operation(summary = "收藏商品")
    @PostMapping("/{productId}")
    public ApiResponse<Map<String, Boolean>> add(HttpServletRequest request, @PathVariable Long productId) {
        favoriteService.addFavorite(AuthHelper.requireUserId(request), productId);
        return ApiResponse.ok(Map.of("favorited", true));
    }

    @Operation(summary = "取消收藏商品")
    @DeleteMapping("/{productId}")
    public ApiResponse<Map<String, Boolean>> remove(HttpServletRequest request, @PathVariable Long productId) {
        favoriteService.removeFavorite(AuthHelper.requireUserId(request), productId);
        return ApiResponse.ok(Map.of("favorited", false));
    }
}
