package com.xiangdian.shop.controller;

import com.xiangdian.shop.common.ApiResponse;
import com.xiangdian.shop.common.AuthHelper;
import com.xiangdian.shop.dto.Requests;
import com.xiangdian.shop.dto.ReviewVO;
import com.xiangdian.shop.service.ReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "10. 商品评价", description = "评价列表查询、订单签收后发表评价与删除本人评价")
@RestController
@RequestMapping("/api/v1/reviews")
public class ReviewController {

    private final ReviewService service;

    public ReviewController(ReviewService service) {
        this.service = service;
    }

    @Operation(summary = "查询商品或用户评价列表")
    @GetMapping
    public ApiResponse<List<ReviewVO>> list(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) Long orderId,
            @RequestParam(required = false) Long userId) {
        return ApiResponse.ok(service.listReviews(productId, orderId, userId));
    }

    @Operation(summary = "发表商品评价")
    @PostMapping
    public ResponseEntity<ApiResponse<ReviewVO>> create(
            HttpServletRequest request,
            @Valid @RequestBody Requests.ReviewCreateRequest body) {
        Long userId = AuthHelper.requireUserId(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(service.create(userId, body)));
    }

    @Operation(summary = "删除我的评价")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> remove(HttpServletRequest request, @PathVariable Long id) {
        service.delete(AuthHelper.requireUserId(request), id);
        return ApiResponse.okMessage("评价已删除");
    }
}
