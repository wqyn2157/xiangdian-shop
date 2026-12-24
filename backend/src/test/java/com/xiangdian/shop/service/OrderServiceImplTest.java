package com.xiangdian.shop.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.xiangdian.shop.common.BizException;
import com.xiangdian.shop.dto.CartVO;
import com.xiangdian.shop.dto.CheckoutPreviewVO;
import com.xiangdian.shop.dto.OrderVO;
import com.xiangdian.shop.dto.Requests;
import com.xiangdian.shop.entity.Cart;
import com.xiangdian.shop.entity.Coupon;
import com.xiangdian.shop.entity.Order;
import com.xiangdian.shop.entity.OrderItem;
import com.xiangdian.shop.mapper.CartItemMapper;
import com.xiangdian.shop.mapper.CartMapper;
import com.xiangdian.shop.mapper.CouponMapper;
import com.xiangdian.shop.mapper.OrderItemMapper;
import com.xiangdian.shop.mapper.OrderMapper;
import com.xiangdian.shop.mapper.PaymentMapper;
import com.xiangdian.shop.mapper.ProductMapper;
import com.xiangdian.shop.mapper.RefundRequestMapper;
import com.xiangdian.shop.mapper.ReviewMapper;
import com.xiangdian.shop.mapper.ShipmentMapper;
import com.xiangdian.shop.service.impl.OrderServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("订单与结算核心业务单元测试 (OrderServiceImpl)")
class OrderServiceImplTest {

    @Mock private CartService cartService;
    @Mock private CartMapper cartMapper;
    @Mock private CartItemMapper cartItemMapper;
    @Mock private ProductMapper productMapper;
    @Mock private CouponMapper couponMapper;
    @Mock private OrderMapper orderMapper;
    @Mock private OrderItemMapper orderItemMapper;
    @Mock private PaymentMapper paymentMapper;
    @Mock private ShipmentMapper shipmentMapper;
    @Mock private ReviewMapper reviewMapper;
    @Mock private RefundRequestMapper refundRequestMapper;

    @InjectMocks
    private OrderServiceImpl orderService;

    private Cart sampleCart(int version) {
        Cart c = new Cart();
        c.setId(10L);
        c.setUserId(1L);
        c.setVersion(version);
        return c;
    }

    private CartVO.CartItemVO sampleItem(Long productId, String name, int priceFen, int qty, int stock) {
        CartVO.CartItemVO item = new CartVO.CartItemVO();
        item.setProductId(productId);
        item.setProductName(name);
        item.setUnitPriceFen(priceFen);
        item.setQuantity(qty);
        item.setLineTotalFen(priceFen * qty);
        item.setStock(stock);
        item.setProductStatus("ON_SALE");
        return item;
    }

    private Coupon sampleCoupon(Long id, Long userId, int discountFen, int minSpendFen) {
        Coupon c = new Coupon();
        c.setId(id);
        c.setUserId(userId);
        c.setTitle("满99减10元券");
        c.setDiscountFen(discountFen);
        c.setMinSpendFen(minSpendFen);
        c.setStatus("AVAILABLE");
        c.setExpiredAt(LocalDateTime.now().plusDays(30));
        return c;
    }

    private Requests.CreateOrderRequest sampleCreateReq(int cartVersion, Integer expectedPayable, Long couponId) {
        Requests.ShippingInfo shipping = new Requests.ShippingInfo();
        shipping.setRecipient("林翔宇");
        shipping.setPhone("13800000001");
        shipping.setAddress("河南省濮阳市华龙区拾光路88号");

        Requests.CreateOrderRequest req = new Requests.CreateOrderRequest();
        req.setCartVersion(cartVersion);
        req.setExpectedPayableFen(expectedPayable);
        req.setCouponId(couponId);
        req.setShipping(shipping);
        return req;
    }

    @Test
    @DisplayName("结算预览：正确计算商品小计、满足门槛的优惠券抵扣与应付金额")
    void previewCheckout_withValidCoupon_shouldComputePayableCorrectly() {
        when(cartService.ensureCart(1L)).thenReturn(sampleCart(2));
        when(cartItemMapper.selectItemsWithProduct(10L))
                .thenReturn(List.of(sampleItem(3L, "晨雾香薰蜡烛", 5600, 2, 20)));
        when(couponMapper.selectById(1L)).thenReturn(sampleCoupon(1L, 1L, 1000, 9900));

        Requests.CheckoutPreviewRequest req = new Requests.CheckoutPreviewRequest();
        req.setCartVersion(2);
        req.setCouponId(1L);

        CheckoutPreviewVO preview = orderService.previewCheckout(1L, req);
        assertEquals(11200, preview.getSubtotalFen());
        assertEquals(1000, preview.getDiscountFen());
        assertEquals(10200, preview.getPayableFen());
        assertEquals("满99减10元券", preview.getCouponTitle());
    }

    @Test
    @DisplayName("结算预览：未达优惠券满减门槛时抛出 COUPON_MIN_SPEND_NOT_MET")
    void previewCheckout_belowCouponMinSpend_shouldThrowConflict() {
        when(cartService.ensureCart(1L)).thenReturn(sampleCart(2));
        when(cartItemMapper.selectItemsWithProduct(10L))
                .thenReturn(List.of(sampleItem(5L, "无糖燕麦脆片", 2990, 1, 30)));
        when(couponMapper.selectById(1L)).thenReturn(sampleCoupon(1L, 1L, 1000, 9900));

        Requests.CheckoutPreviewRequest req = new Requests.CheckoutPreviewRequest();
        req.setCartVersion(2);
        req.setCouponId(1L);

        BizException ex = assertThrows(BizException.class, () -> orderService.previewCheckout(1L, req));
        assertEquals("COUPON_MIN_SPEND_NOT_MET", ex.getErrorCode());
    }

    @Test
    @DisplayName("创建订单：正常下单完成库存扣减、优惠券核销、订单写入与购物车清空")
    void createOrder_happyPath_shouldDeductStockUseCouponAndClearCart() {
        when(orderMapper.selectOne(any(Wrapper.class))).thenReturn(null);
        Cart cart = sampleCart(3);
        when(cartService.ensureCart(1L)).thenReturn(cart);
        when(cartItemMapper.selectItemsWithProduct(10L))
                .thenReturn(List.of(sampleItem(3L, "晨雾香薰蜡烛", 5600, 2, 20)));
        Coupon coupon = sampleCoupon(1L, 1L, 1000, 9900);
        when(couponMapper.selectById(1L)).thenReturn(coupon);
        when(productMapper.deductStock(3L, 2)).thenReturn(1);
        doAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(500L);
            return 1;
        }).when(orderMapper).insert(any(Order.class));
        when(orderItemMapper.selectList(any(Wrapper.class))).thenReturn(List.of());
        when(paymentMapper.selectList(any(Wrapper.class))).thenReturn(List.of());
        when(reviewMapper.selectReviewDetails(any(), any(), any())).thenReturn(List.of());
        when(refundRequestMapper.selectRefundDetails(any(), any(), any())).thenReturn(List.of());

        OrderVO vo = orderService.createOrder(1L, "idem-ut-001", sampleCreateReq(3, 10200, 1L));

        assertEquals("PENDING_PAYMENT", vo.getStatus());
        assertEquals(10200, vo.getPayableFen());
        assertEquals("USED", coupon.getStatus());
        assertEquals(4, cart.getVersion());
        verify(productMapper).deductStock(3L, 2);
        verify(couponMapper).updateById(coupon);
        verify(orderItemMapper).insert(any(OrderItem.class));
        verify(cartItemMapper).delete(any(Wrapper.class));
    }

    @Test
    @DisplayName("创建订单：相同幂等键与一致参数直接返回已创建订单避免重复下单")
    void createOrder_idempotentReplay_shouldReturnExistingOrder() {
        Order existing = new Order();
        existing.setId(501L);
        existing.setOrderNo("SG202612240001");
        existing.setUserId(1L);
        existing.setPayableFen(10200);
        existing.setRecipient("林翔宇");
        existing.setPhone("13800000001");
        existing.setStatus("PENDING_PAYMENT");
        when(orderMapper.selectOne(any(Wrapper.class))).thenReturn(existing);
        when(orderItemMapper.selectList(any(Wrapper.class))).thenReturn(List.of());
        when(paymentMapper.selectList(any(Wrapper.class))).thenReturn(List.of());
        when(reviewMapper.selectReviewDetails(any(), any(), any())).thenReturn(List.of());
        when(refundRequestMapper.selectRefundDetails(any(), any(), any())).thenReturn(List.of());

        OrderVO vo = orderService.createOrder(1L, "idem-ut-002", sampleCreateReq(3, 10200, 1L));

        assertEquals("SG202612240001", vo.getOrderNo());
        verify(productMapper, never()).deductStock(any(), anyInt());
        verify(orderMapper, never()).insert(any(Order.class));
    }

    @Test
    @DisplayName("创建订单：并发扣减库存失败时抛出 INSUFFICIENT_STOCK 触发回滚")
    void createOrder_deductStockReturnsZero_shouldThrowInsufficientStock() {
        when(orderMapper.selectOne(any(Wrapper.class))).thenReturn(null);
        when(cartService.ensureCart(1L)).thenReturn(sampleCart(3));
        when(cartItemMapper.selectItemsWithProduct(10L))
                .thenReturn(List.of(sampleItem(3L, "晨雾香薰蜡烛", 5600, 2, 20)));
        when(productMapper.deductStock(3L, 2)).thenReturn(0);

        BizException ex = assertThrows(BizException.class,
                () -> orderService.createOrder(1L, "idem-ut-003", sampleCreateReq(3, 11200, null)));
        assertEquals("INSUFFICIENT_STOCK", ex.getErrorCode());
        verify(orderMapper, never()).insert(any(Order.class));
    }

    @Test
    @DisplayName("取消待付款订单：自动回补商品库存并将已核销优惠券恢复可用")
    void cancelOrder_pendingPayment_shouldRestoreStockAndCoupon() {
        Order order = new Order();
        order.setId(600L);
        order.setOrderNo("SG202612240009");
        order.setUserId(1L);
        order.setCouponId(1L);
        order.setStatus("PENDING_PAYMENT");
        when(orderMapper.selectOne(any(Wrapper.class))).thenReturn(order);

        OrderItem item = new OrderItem();
        item.setProductId(3L);
        item.setQuantity(2);
        when(orderItemMapper.selectList(any(Wrapper.class))).thenReturn(List.of(item));

        Coupon usedCoupon = sampleCoupon(1L, 1L, 1000, 9900);
        usedCoupon.setStatus("USED");
        when(couponMapper.selectById(1L)).thenReturn(usedCoupon);
        when(paymentMapper.selectList(any(Wrapper.class))).thenReturn(List.of());
        when(reviewMapper.selectReviewDetails(any(), any(), any())).thenReturn(List.of());
        when(refundRequestMapper.selectRefundDetails(any(), any(), any())).thenReturn(List.of());

        OrderVO vo = orderService.cancelOrder(1L, "SG202612240009", "临时不需要了");

        assertEquals("CANCELLED", vo.getStatus());
        assertEquals("AVAILABLE", usedCoupon.getStatus());
        verify(productMapper).restoreStock(3L, 2);
        verify(couponMapper).updateById(usedCoupon);
        verify(orderMapper).updateById(order);
    }
}
