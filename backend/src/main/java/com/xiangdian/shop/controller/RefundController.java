package com.xiangdian.shop.controller;

import com.xiangdian.shop.common.ApiResponse;
import com.xiangdian.shop.common.AuthHelper;
import com.xiangdian.shop.dto.ExtraRequests;
import com.xiangdian.shop.dto.RefundVO;
import com.xiangdian.shop.service.RefundService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "06. 售后退款", description = "买家提交退款申请与商家售后审批（同意后自动回补库存）")
@RestController
@RequestMapping("/api/v1")
public class RefundController {

    private final RefundService refundService;

    public RefundController(RefundService refundService) {
        this.refundService = refundService;
    }

    @Operation(summary = "买家申请订单退款")
    @PostMapping("/orders/{orderNo}/refund")
    public ResponseEntity<ApiResponse<RefundVO>> apply(
            HttpServletRequest request,
            @PathVariable String orderNo,
            @Valid @RequestBody ExtraRequests.RefundApplyRequest body) {
        Long userId = AuthHelper.requireUserId(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(refundService.apply(userId, orderNo, body)));
    }

    @Operation(summary = "查询我的售后申请记录")
    @GetMapping("/refunds")
    public ApiResponse<List<RefundVO>> myRefunds(HttpServletRequest request) {
        return ApiResponse.ok(refundService.listForUser(AuthHelper.requireUserId(request)));
    }

    @Operation(summary = "查询全店售后申请列表（商家）")
    @GetMapping("/admin/refunds")
    public ApiResponse<List<RefundVO>> adminList(
            HttpServletRequest request,
            @RequestParam(required = false) String status) {
        AuthHelper.requireMerchant(request);
        return ApiResponse.ok(refundService.listAll(status));
    }

    @Operation(summary = "审批售后退款（商家）", description = "支持 APPROVE / REJECT，同意后订单置为 REFUNDED 并回补商品库存")
    @PostMapping("/admin/refunds/{refundNo}/decision")
    public ApiResponse<RefundVO> decide(
            HttpServletRequest request,
            @PathVariable String refundNo,
            @Valid @RequestBody ExtraRequests.RefundDecisionRequest body) {
        AuthHelper.requireMerchant(request);
        return ApiResponse.ok(refundService.decide(refundNo, body));
    }
}
