package com.xiangdian.shop.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiangdian.shop.common.ApiResponse;
import com.xiangdian.shop.common.AuthHelper;
import com.xiangdian.shop.dto.OrderVO;
import com.xiangdian.shop.dto.PageResult;
import com.xiangdian.shop.entity.Coupon;
import com.xiangdian.shop.entity.Order;
import com.xiangdian.shop.entity.Product;
import com.xiangdian.shop.entity.RefundRequest;
import com.xiangdian.shop.mapper.OrderMapper;
import com.xiangdian.shop.mapper.ProductMapper;
import com.xiangdian.shop.mapper.RefundRequestMapper;
import com.xiangdian.shop.mapper.ReviewMapper;
import com.xiangdian.shop.mapper.UserMapper;
import com.xiangdian.shop.service.CouponService;
import com.xiangdian.shop.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Tag(name = "12. 商家工作台", description = "全店经营概览、全店订单与全店优惠券管理（需 MERCHANT/ADMIN 权限）")
@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final UserMapper userMapper;
    private final ProductMapper productMapper;
    private final OrderMapper orderMapper;
    private final ReviewMapper reviewMapper;
    private final RefundRequestMapper refundMapper;
    private final OrderService orderService;
    private final CouponService couponService;

    public AdminController(UserMapper userMapper, ProductMapper productMapper,
                           OrderMapper orderMapper, ReviewMapper reviewMapper,
                           RefundRequestMapper refundMapper, OrderService orderService,
                           CouponService couponService) {
        this.userMapper = userMapper;
        this.productMapper = productMapper;
        this.orderMapper = orderMapper;
        this.reviewMapper = reviewMapper;
        this.refundMapper = refundMapper;
        this.orderService = orderService;
        this.couponService = couponService;
    }

    @Operation(summary = "获取全店经营概览数据（商家）")
    @GetMapping("/overview")
    public ApiResponse<Map<String, Object>> overview(HttpServletRequest request) {
        AuthHelper.requireMerchant(request);
        long totalUsers = userMapper.selectCount(null);
        long totalProducts = productMapper.selectCount(null);
        long onSaleProducts = productMapper.selectCount(
                new LambdaQueryWrapper<Product>().eq(Product::getStatus, "ON_SALE")
        );
        List<Order> allOrders = orderMapper.selectList(null);
        long pendingShipOrders = allOrders.stream().filter(o -> "PAID".equals(o.getStatus())).count();
        long completedOrders = allOrders.stream().filter(o -> "COMPLETED".equals(o.getStatus())).count();
        long refundedOrders = allOrders.stream().filter(o -> "REFUNDED".equals(o.getStatus())).count();
        long gmvFen = allOrders.stream()
                .filter(o -> List.of("PAID", "SHIPPED", "COMPLETED").contains(o.getStatus()))
                .mapToLong(Order::getPayableFen)
                .sum();
        long totalReviews = reviewMapper.selectCount(null);
        long pendingRefunds = refundMapper.selectCount(
                new LambdaQueryWrapper<RefundRequest>().eq(RefundRequest::getStatus, "PENDING")
        );

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("totalUsers", totalUsers);
        data.put("totalProducts", totalProducts);
        data.put("onSaleProducts", onSaleProducts);
        data.put("totalOrders", allOrders.size());
        data.put("pendingShipOrders", pendingShipOrders);
        data.put("completedOrders", completedOrders);
        data.put("refundedOrders", refundedOrders);
        data.put("pendingRefunds", pendingRefunds);
        data.put("gmvFen", gmvFen);
        data.put("totalReviews", totalReviews);
        return ApiResponse.ok(data);
    }

    @Operation(summary = "分页查询全店订单（商家）")
    @GetMapping("/orders")
    public ApiResponse<PageResult<OrderVO>> listAllOrders(
            HttpServletRequest request,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int pageSize) {
        AuthHelper.requireMerchant(request);
        return ApiResponse.ok(orderService.listOrders(null, status, page, pageSize));
    }

    @Operation(summary = "查询全店优惠券记录（商家）")
    @GetMapping("/coupons")
    public ApiResponse<List<Coupon>> listAllCoupons(
            HttpServletRequest request,
            @RequestParam(required = false) String status) {
        AuthHelper.requireMerchant(request);
        return ApiResponse.ok(couponService.listByUser(null, status));
    }
}
