package com.xiangdian.shop.controller;

import com.xiangdian.shop.common.ApiResponse;
import com.xiangdian.shop.common.AuthHelper;
import com.xiangdian.shop.dto.CheckoutPreviewVO;
import com.xiangdian.shop.dto.OrderVO;
import com.xiangdian.shop.dto.PageResult;
import com.xiangdian.shop.dto.Requests;
import com.xiangdian.shop.entity.Payment;
import com.xiangdian.shop.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "05. 订单与支付", description = "结算试算、幂等下单、模拟支付、商家发货、确认收货与取消订单")
@RestController
@RequestMapping("/api/v1")
public class OrderController {

    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @Operation(summary = "结算金额试算", description = "计算商品小计、优惠券抵扣、运费与应付金额")
    @PostMapping("/checkout/preview")
    public ApiResponse<CheckoutPreviewVO> preview(
            HttpServletRequest request,
            @Valid @RequestBody(required = false) Requests.CheckoutPreviewRequest body) {
        return ApiResponse.ok(service.previewCheckout(AuthHelper.requireUserId(request), body));
    }

    @Operation(summary = "提交创建订单", description = "支持 Idempotency-Key 幂等防重、扣库存与核销优惠券")
    @PostMapping("/orders")
    public ResponseEntity<ApiResponse<OrderVO>> createOrder(
            HttpServletRequest request,
            @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody Requests.CreateOrderRequest body) {
        Long userId = AuthHelper.requireUserId(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(service.createOrder(userId, idempotencyKey, body)));
    }

    @Operation(summary = "分页查询我的订单")
    @GetMapping("/orders")
    public ApiResponse<PageResult<OrderVO>> listOrders(
            HttpServletRequest request,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResponse.ok(service.listOrders(AuthHelper.requireUserId(request), status, page, pageSize));
    }

    @Operation(summary = "查询订单详情")
    @GetMapping("/orders/{orderNo}")
    public ApiResponse<OrderVO> orderDetail(
            HttpServletRequest request,
            @PathVariable String orderNo) {
        return ApiResponse.ok(service.getOrderDetail(AuthHelper.requireUserId(request), orderNo));
    }

    @Operation(summary = "发起模拟支付")
    @PostMapping("/orders/{orderNo}/payments")
    public ResponseEntity<ApiResponse<Payment>> initiatePayment(
            HttpServletRequest request,
            @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey,
            @PathVariable String orderNo,
            @Valid @RequestBody(required = false) Requests.CreatePaymentRequest body) {
        Long userId = AuthHelper.requireUserId(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(service.initiatePayment(userId, orderNo, idempotencyKey, body)));
    }

    @Operation(summary = "支付结果回调通知", description = "幂等处理支付成功/失败状态流转")
    @PostMapping("/payment-notifications")
    public ApiResponse<Map<String, Object>> paymentNotify(
            @Valid @RequestBody Requests.PaymentNotificationRequest body) {
        return ApiResponse.ok(service.handlePaymentNotification(body));
    }

    @Operation(summary = "商家登记发货（商家）")
    @PostMapping("/orders/{orderNo}/shipment")
    public ApiResponse<OrderVO> shipOrder(
            HttpServletRequest request,
            @PathVariable String orderNo,
            @Valid @RequestBody Requests.ShipmentRequest body) {
        AuthHelper.requireMerchant(request);
        return ApiResponse.ok(service.registerShipment(orderNo, body));
    }

    @Operation(summary = "买家确认收货")
    @PostMapping("/orders/{orderNo}/receipt")
    public ApiResponse<OrderVO> confirmReceipt(
            HttpServletRequest request,
            @PathVariable String orderNo) {
        return ApiResponse.ok(service.confirmReceipt(AuthHelper.requireUserId(request), orderNo));
    }

    @Operation(summary = "取消待支付订单", description = "取消后自动回补库存并退还优惠券")
    @PostMapping("/orders/{orderNo}/cancellation")
    public ApiResponse<OrderVO> cancelOrder(
            HttpServletRequest request,
            @PathVariable String orderNo,
            @Valid @RequestBody(required = false) Requests.CancelOrderRequest body) {
        String reason = body == null ? null : body.getReason();
        return ApiResponse.ok(service.cancelOrder(AuthHelper.requireUserId(request), orderNo, reason));
    }
}
