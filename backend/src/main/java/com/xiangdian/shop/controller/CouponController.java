package com.xiangdian.shop.controller;

import com.xiangdian.shop.common.ApiResponse;
import com.xiangdian.shop.common.AuthHelper;
import com.xiangdian.shop.common.BizException;
import com.xiangdian.shop.dto.Requests;
import com.xiangdian.shop.entity.Coupon;
import com.xiangdian.shop.entity.User;
import com.xiangdian.shop.service.CouponService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;

@Tag(name = "07. 优惠券", description = "用户领券、查询、删除与商家发券状态管理")
@RestController
@RequestMapping("/api/v1/coupons")
public class CouponController {

    private final CouponService service;

    public CouponController(CouponService service) {
        this.service = service;
    }

    @Operation(summary = "查询我的优惠券列表")
    @GetMapping
    public ApiResponse<List<Coupon>> list(
            HttpServletRequest request,
            @RequestParam(required = false) String status) {
        return ApiResponse.ok(service.listByUser(AuthHelper.requireUserId(request), status));
    }

    @Operation(summary = "查询优惠券详情")
    @GetMapping("/{id}")
    public ApiResponse<Coupon> detail(HttpServletRequest request, @PathVariable Long id) {
        User current = AuthHelper.requireLogin(request);
        Coupon coupon = service.getById(id);
        if (!Objects.equals(coupon.getUserId(), current.getId()) && !"MERCHANT".equals(current.getRole()) && !"ADMIN".equals(current.getRole())) {
            throw BizException.forbidden("FORBIDDEN", "无权查看他人优惠券");
        }
        return ApiResponse.ok(coupon);
    }

    @Operation(summary = "领取或发放优惠券")
    @PostMapping
    public ResponseEntity<ApiResponse<Coupon>> create(
            HttpServletRequest request,
            @Valid @RequestBody Requests.CouponCreateRequest body) {
        User current = AuthHelper.requireLogin(request);
        boolean isMerchant = "MERCHANT".equals(current.getRole()) || "ADMIN".equals(current.getRole());
        if (!isMerchant && !Objects.equals(body.getUserId(), current.getId())) {
            throw BizException.forbidden("FORBIDDEN", "普通用户仅可为本人领取优惠券");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(service.create(body)));
    }

    @Operation(summary = "修改优惠券状态（商家）")
    @PatchMapping("/{id}/status")
    public ApiResponse<Coupon> changeStatus(
            HttpServletRequest request,
            @PathVariable Long id,
            @Valid @RequestBody Requests.StatusUpdateRequest body) {
        AuthHelper.requireMerchant(request);
        return ApiResponse.ok(service.updateStatus(id, body.getStatus()));
    }

    @Operation(summary = "删除优惠券")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> remove(HttpServletRequest request, @PathVariable Long id) {
        User current = AuthHelper.requireLogin(request);
        Coupon coupon = service.getById(id);
        boolean isMerchant = "MERCHANT".equals(current.getRole()) || "ADMIN".equals(current.getRole());
        if (!isMerchant && !Objects.equals(coupon.getUserId(), current.getId())) {
            throw BizException.forbidden("FORBIDDEN", "无权删除他人优惠券");
        }
        service.delete(id);
        return ApiResponse.okMessage("优惠券已删除");
    }
}
