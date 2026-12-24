package com.xiangdian.shop.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiangdian.shop.common.BizException;
import com.xiangdian.shop.dto.CartVO;
import com.xiangdian.shop.dto.CheckoutPreviewVO;
import com.xiangdian.shop.dto.OrderVO;
import com.xiangdian.shop.dto.PageResult;
import com.xiangdian.shop.dto.Requests;
import com.xiangdian.shop.entity.Cart;
import com.xiangdian.shop.entity.CartItem;
import com.xiangdian.shop.entity.Coupon;
import com.xiangdian.shop.entity.Order;
import com.xiangdian.shop.entity.OrderItem;
import com.xiangdian.shop.entity.Payment;
import com.xiangdian.shop.entity.Shipment;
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
import com.xiangdian.shop.service.CartService;
import com.xiangdian.shop.service.OrderService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class OrderServiceImpl implements OrderService {

    private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final Set<String> VALID_CHANNELS = Set.of("WECHAT", "ALIPAY", "MOCK");

    private final CartService cartService;
    private final CartMapper cartMapper;
    private final CartItemMapper cartItemMapper;
    private final ProductMapper productMapper;
    private final CouponMapper couponMapper;
    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final PaymentMapper paymentMapper;
    private final ShipmentMapper shipmentMapper;
    private final ReviewMapper reviewMapper;
    private final RefundRequestMapper refundRequestMapper;

    public OrderServiceImpl(CartService cartService, CartMapper cartMapper, CartItemMapper cartItemMapper,
                            ProductMapper productMapper, CouponMapper couponMapper, OrderMapper orderMapper,
                            OrderItemMapper orderItemMapper, PaymentMapper paymentMapper,
                            ShipmentMapper shipmentMapper, ReviewMapper reviewMapper,
                            RefundRequestMapper refundRequestMapper) {
        this.cartService = cartService;
        this.cartMapper = cartMapper;
        this.cartItemMapper = cartItemMapper;
        this.productMapper = productMapper;
        this.couponMapper = couponMapper;
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.paymentMapper = paymentMapper;
        this.shipmentMapper = shipmentMapper;
        this.reviewMapper = reviewMapper;
        this.refundRequestMapper = refundRequestMapper;
    }

    @Override
    public CheckoutPreviewVO previewCheckout(Long userId, Requests.CheckoutPreviewRequest request) {
        Cart cart = cartService.ensureCart(userId);
        if (request != null && request.getCartVersion() != null && !request.getCartVersion().equals(cart.getVersion())) {
            throw BizException.conflict("CART_VERSION_CONFLICT", "购物车内容已变更，请重新核对");
        }
        List<CartVO.CartItemVO> items = loadAndValidateCartItems(cart.getId());
        int subtotalFen = items.stream().mapToInt(CartVO.CartItemVO::getLineTotalFen).sum();
        Coupon coupon = resolveApplicableCoupon(userId, request == null ? null : request.getCouponId(), subtotalFen);
        int discountFen = coupon == null ? 0 : Math.min(subtotalFen, coupon.getDiscountFen());
        int shippingFen = 0;
        int payableFen = Math.max(0, subtotalFen - discountFen + shippingFen);

        CheckoutPreviewVO preview = new CheckoutPreviewVO();
        preview.setCartVersion(cart.getVersion());
        preview.setSubtotalFen(subtotalFen);
        preview.setDiscountFen(discountFen);
        preview.setShippingFen(shippingFen);
        preview.setPayableFen(payableFen);
        if (coupon != null) {
            preview.setCouponId(coupon.getId());
            preview.setCouponTitle(coupon.getTitle());
        }
        preview.setItems(items);
        return preview;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO createOrder(Long userId, String idempotencyKey, Requests.CreateOrderRequest request) {
        String idemKey = (idempotencyKey == null || idempotencyKey.isBlank()) ? null : idempotencyKey.trim();
        if (idemKey != null) {
            Order existing = orderMapper.selectOne(new LambdaQueryWrapper<Order>().eq(Order::getIdempotencyKey, idemKey));
            if (existing != null) {
                boolean sameOwner = Objects.equals(existing.getUserId(), userId);
                boolean sameAmount = request.getExpectedPayableFen() == null
                        || Objects.equals(existing.getPayableFen(), request.getExpectedPayableFen());
                boolean sameRecipient = Objects.equals(existing.getRecipient(), request.getShipping().getRecipient().trim())
                        && Objects.equals(existing.getPhone(), request.getShipping().getPhone().trim());
                if (sameOwner && sameAmount && sameRecipient) {
                    return assembleOrderVO(existing, true);
                }
                throw BizException.conflict("IDEMPOTENCY_CONFLICT", "重复使用幂等键但请求参数不一致");
            }
        }

        Cart cart = cartService.ensureCart(userId);
        if (request.getCartVersion() != null && !request.getCartVersion().equals(cart.getVersion())) {
            throw BizException.conflict("CART_VERSION_CONFLICT", "购物车版本已变化，请刷新页面后重新下单");
        }
        List<CartVO.CartItemVO> items = loadAndValidateCartItems(cart.getId());
        int subtotalFen = items.stream().mapToInt(CartVO.CartItemVO::getLineTotalFen).sum();
        Coupon coupon = resolveApplicableCoupon(userId, request.getCouponId(), subtotalFen);
        int discountFen = coupon == null ? 0 : Math.min(subtotalFen, coupon.getDiscountFen());
        int shippingFen = 0;
        int payableFen = Math.max(0, subtotalFen - discountFen + shippingFen);

        if (request.getExpectedPayableFen() != null && request.getExpectedPayableFen() != payableFen) {
            throw BizException.conflict("PRICE_CHANGED", "商品价格或优惠已更新，请重新确认应付金额");
        }

        for (CartVO.CartItemVO item : items) {
            int updated = productMapper.deductStock(item.getProductId(), item.getQuantity());
            if (updated == 0) {
                throw BizException.conflict("INSUFFICIENT_STOCK", "商品库存不足或已下架：" + item.getProductName());
            }
        }

        if (coupon != null) {
            coupon.setStatus("USED");
            couponMapper.updateById(coupon);
        }

        LocalDateTime now = LocalDateTime.now();
        Order order = new Order();
        order.setOrderNo(generateCode("SG"));
        order.setUserId(userId);
        order.setCouponId(coupon == null ? null : coupon.getId());
        order.setStatus("PENDING_PAYMENT");
        order.setSubtotalFen(subtotalFen);
        order.setDiscountFen(discountFen);
        order.setShippingFen(shippingFen);
        order.setPayableFen(payableFen);
        order.setRecipient(request.getShipping().getRecipient().trim());
        order.setPhone(request.getShipping().getPhone().trim());
        order.setAddress(request.getShipping().getAddress().trim());
        order.setIdempotencyKey(idemKey);
        order.setCreatedAt(now);
        order.setUpdatedAt(now);
        orderMapper.insert(order);

        for (CartVO.CartItemVO item : items) {
            OrderItem oi = new OrderItem();
            oi.setOrderId(order.getId());
            oi.setProductId(item.getProductId());
            oi.setProductName(item.getProductName());
            oi.setEmoji(item.getEmoji());
            oi.setArtColor(item.getArtColor());
            oi.setUnitPriceFen(item.getUnitPriceFen());
            oi.setQuantity(item.getQuantity());
            oi.setLineTotalFen(item.getLineTotalFen());
            orderItemMapper.insert(oi);
        }

        cartItemMapper.delete(new LambdaQueryWrapper<CartItem>().eq(CartItem::getCartId, cart.getId()));
        cart.setVersion(cart.getVersion() + 1);
        cart.setUpdatedAt(now);
        cartMapper.updateById(cart);

        return assembleOrderVO(order, true);
    }

    @Override
    public PageResult<OrderVO> listOrders(Long userId, String status, int page, int pageSize) {
        int safePage = Math.max(1, page);
        int safeSize = Math.min(100, Math.max(1, pageSize));
        LambdaQueryWrapper<Order> query = new LambdaQueryWrapper<>();
        if (userId != null) {
            query.eq(Order::getUserId, userId);
        }
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            query.eq(Order::getStatus, status.trim().toUpperCase());
        }
        query.orderByDesc(Order::getCreatedAt, Order::getId);

        Page<Order> paged = orderMapper.selectPage(new Page<>(safePage, safeSize), query);
        List<OrderVO> vos = paged.getRecords().stream()
                .map(o -> assembleOrderVO(o, false))
                .toList();
        return new PageResult<>(vos, paged.getTotal(), paged.getCurrent(), paged.getSize());
    }

    @Override
    public OrderVO getOrderDetail(Long userId, String orderNo) {
        Order order = findOrderByNo(orderNo);
        if (userId != null && !Objects.equals(order.getUserId(), userId)) {
            throw BizException.notFound("ORDER_NOT_FOUND", "订单不存在");
        }
        return assembleOrderVO(order, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Payment initiatePayment(Long userId, String orderNo, String idempotencyKey, Requests.CreatePaymentRequest request) {
        Order order = findOrderByNo(orderNo);
        if (!Objects.equals(order.getUserId(), userId)) {
            throw BizException.notFound("ORDER_NOT_FOUND", "订单不存在");
        }
        String channel = request == null || request.getChannel() == null ? "WECHAT" : request.getChannel().trim().toUpperCase();
        if (!VALID_CHANNELS.contains(channel)) {
            throw BizException.badRequest("INVALID_CHANNEL", "支付渠道仅支持 WECHAT/ALIPAY/MOCK");
        }
        String idemKey = (idempotencyKey == null || idempotencyKey.isBlank()) ? null : idempotencyKey.trim();
        if (idemKey != null) {
            Payment existed = paymentMapper.selectOne(new LambdaQueryWrapper<Payment>().eq(Payment::getIdempotencyKey, idemKey));
            if (existed != null) {
                if (Objects.equals(existed.getOrderId(), order.getId()) && Objects.equals(existed.getChannel(), channel)) {
                    return existed;
                }
                throw BizException.conflict("IDEMPOTENCY_CONFLICT", "支付幂等键冲突");
            }
        }
        if (!"PENDING_PAYMENT".equals(order.getStatus())) {
            throw BizException.conflict("ORDER_STATUS_CONFLICT", "当前订单状态不可发起支付：" + order.getStatus());
        }
        Payment payment = new Payment();
        payment.setPaymentNo(generateCode("P"));
        payment.setOrderId(order.getId());
        payment.setChannel(channel);
        payment.setAmountFen(order.getPayableFen());
        payment.setStatus("PENDING");
        payment.setIdempotencyKey(idemKey);
        payment.setCreatedAt(LocalDateTime.now());
        paymentMapper.insert(payment);
        return payment;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> handlePaymentNotification(Requests.PaymentNotificationRequest request) {
        Payment payment = paymentMapper.selectOne(
                new LambdaQueryWrapper<Payment>().eq(Payment::getPaymentNo, request.getPaymentNo().trim())
        );
        if (payment == null) {
            throw BizException.notFound("PAYMENT_NOT_FOUND", "支付记录不存在");
        }
        String txnId = request.getProviderTxnId().trim();
        if (Objects.equals(payment.getProviderTxnId(), txnId) && !"PENDING".equals(payment.getStatus())) {
            return buildNotifyResult(payment, orderMapper.selectById(payment.getOrderId()), true);
        }
        if (!Objects.equals(payment.getAmountFen(), request.getAmountFen())) {
            throw BizException.conflict("PAYMENT_AMOUNT_MISMATCH", "回调金额与支付单不一致");
        }
        Order order = orderMapper.selectById(payment.getOrderId());
        if (order == null) {
            throw BizException.notFound("ORDER_NOT_FOUND", "关联订单不存在");
        }

        String result = request.getResult().trim().toUpperCase();
        if ("SUCCESS".equals(result)) {
            if (!"PENDING_PAYMENT".equals(order.getStatus())) {
                throw BizException.conflict("ORDER_STATUS_CONFLICT", "订单不处于待支付状态，已转入异常对账");
            }
            LocalDateTime now = LocalDateTime.now();
            payment.setStatus("SUCCESS");
            payment.setProviderTxnId(txnId);
            payment.setPaidAt(now);
            paymentMapper.updateById(payment);

            order.setStatus("PAID");
            order.setUpdatedAt(now);
            orderMapper.updateById(order);
        } else if ("FAILED".equals(result)) {
            payment.setStatus("FAILED");
            payment.setProviderTxnId(txnId);
            paymentMapper.updateById(payment);
        } else {
            throw BizException.badRequest("INVALID_PAYMENT_RESULT", "回调结果仅支持 SUCCESS 或 FAILED");
        }
        return buildNotifyResult(payment, order, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO registerShipment(String orderNo, Requests.ShipmentRequest request) {
        Order order = findOrderByNo(orderNo);
        if (!"PAID".equals(order.getStatus())) {
            throw BizException.conflict("ORDER_STATUS_CONFLICT", "仅已付款订单允许登记发货");
        }
        Long dupTrack = shipmentMapper.selectCount(
                new LambdaQueryWrapper<Shipment>().eq(Shipment::getTrackingNo, request.getTrackingNo().trim())
        );
        if (dupTrack > 0) {
            throw BizException.conflict("TRACKING_NO_EXISTS", "物流运单号已存在");
        }
        LocalDateTime now = LocalDateTime.now();
        Shipment shipment = new Shipment();
        shipment.setOrderId(order.getId());
        shipment.setCarrier(request.getCarrier().trim());
        shipment.setTrackingNo(request.getTrackingNo().trim());
        shipment.setStatus("IN_TRANSIT");
        shipment.setShippedAt(now);
        shipmentMapper.insert(shipment);

        order.setStatus("SHIPPED");
        order.setUpdatedAt(now);
        orderMapper.updateById(order);
        return assembleOrderVO(order, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO confirmReceipt(Long userId, String orderNo) {
        Order order = findOrderByNo(orderNo);
        if (!Objects.equals(order.getUserId(), userId)) {
            throw BizException.notFound("ORDER_NOT_FOUND", "订单不存在");
        }
        if (!"SHIPPED".equals(order.getStatus())) {
            throw BizException.conflict("ORDER_STATUS_CONFLICT", "仅已发货订单可确认收货");
        }
        LocalDateTime now = LocalDateTime.now();
        Shipment shipment = shipmentMapper.selectOne(new LambdaQueryWrapper<Shipment>().eq(Shipment::getOrderId, order.getId()));
        if (shipment != null) {
            shipment.setStatus("DELIVERED");
            shipment.setDeliveredAt(now);
            shipmentMapper.updateById(shipment);
        }
        order.setStatus("COMPLETED");
        order.setUpdatedAt(now);
        orderMapper.updateById(order);
        return assembleOrderVO(order, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO cancelOrder(Long userId, String orderNo, String reason) {
        Order order = findOrderByNo(orderNo);
        if (!Objects.equals(order.getUserId(), userId)) {
            throw BizException.notFound("ORDER_NOT_FOUND", "订单不存在");
        }
        if (!"PENDING_PAYMENT".equals(order.getStatus())) {
            throw BizException.conflict("ORDER_STATUS_CONFLICT", "仅待付款订单可直接取消");
        }
        List<OrderItem> items = orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, order.getId())
        );
        for (OrderItem item : items) {
            productMapper.restoreStock(item.getProductId(), item.getQuantity());
        }
        if (order.getCouponId() != null) {
            Coupon coupon = couponMapper.selectById(order.getCouponId());
            if (coupon != null && "USED".equals(coupon.getStatus())) {
                coupon.setStatus("AVAILABLE");
                couponMapper.updateById(coupon);
            }
        }
        order.setStatus("CANCELLED");
        order.setCancelReason(reason == null || reason.isBlank() ? "用户主动取消" : reason.trim());
        order.setUpdatedAt(LocalDateTime.now());
        orderMapper.updateById(order);
        return assembleOrderVO(order, true);
    }

    private List<CartVO.CartItemVO> loadAndValidateCartItems(Long cartId) {
        List<CartVO.CartItemVO> items = cartItemMapper.selectItemsWithProduct(cartId);
        if (items.isEmpty()) {
            throw BizException.badRequest("CART_EMPTY", "购物车为空，请先挑选商品");
        }
        for (CartVO.CartItemVO item : items) {
            if (!"ON_SALE".equals(item.getProductStatus())) {
                throw BizException.conflict("PRODUCT_OFF_SHELF", "商品已下架：" + item.getProductName());
            }
            if (item.getStock() == null || item.getStock() < item.getQuantity()) {
                throw BizException.conflict("INSUFFICIENT_STOCK", "商品库存不足：" + item.getProductName());
            }
        }
        return items;
    }

    private Coupon resolveApplicableCoupon(Long userId, Long couponId, int subtotalFen) {
        if (couponId == null) {
            return null;
        }
        Coupon coupon = couponMapper.selectById(couponId);
        if (coupon == null || !Objects.equals(coupon.getUserId(), userId)) {
            throw BizException.notFound("COUPON_NOT_FOUND", "所选优惠券不存在");
        }
        if (!"AVAILABLE".equals(coupon.getStatus()) || coupon.getExpiredAt().isBefore(LocalDateTime.now())) {
            throw BizException.conflict("COUPON_UNAVAILABLE", "优惠券已使用或已过期");
        }
        if (subtotalFen < coupon.getMinSpendFen()) {
            throw BizException.conflict("COUPON_MIN_SPEND_NOT_MET", "未达到优惠券使用门槛");
        }
        return coupon;
    }

    private Order findOrderByNo(String orderNo) {
        Order order = orderMapper.selectOne(new LambdaQueryWrapper<Order>().eq(Order::getOrderNo, orderNo));
        if (order == null) {
            throw BizException.notFound("ORDER_NOT_FOUND", "订单不存在：" + orderNo);
        }
        return order;
    }

    private OrderVO assembleOrderVO(Order order, boolean includeExtras) {
        OrderVO vo = new OrderVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setUserId(order.getUserId());
        vo.setCouponId(order.getCouponId());
        vo.setStatus(order.getStatus());
        vo.setSubtotalFen(order.getSubtotalFen());
        vo.setDiscountFen(order.getDiscountFen());
        vo.setShippingFen(order.getShippingFen());
        vo.setPayableFen(order.getPayableFen());
        vo.setRecipient(order.getRecipient());
        vo.setPhone(order.getPhone());
        vo.setAddress(order.getAddress());
        vo.setCancelReason(order.getCancelReason());
        vo.setCreatedAt(order.getCreatedAt());
        vo.setUpdatedAt(order.getUpdatedAt());
        vo.setItems(orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, order.getId()).orderByAsc(OrderItem::getId)
        ));
        if (includeExtras) {
            vo.setPayments(paymentMapper.selectList(
                    new LambdaQueryWrapper<Payment>().eq(Payment::getOrderId, order.getId()).orderByDesc(Payment::getId)
            ));
            vo.setShipment(shipmentMapper.selectOne(
                    new LambdaQueryWrapper<Shipment>().eq(Shipment::getOrderId, order.getId())
            ));
            vo.setReviews(reviewMapper.selectReviewDetails(null, order.getId(), null));
            vo.setRefunds(refundRequestMapper.selectRefundDetails(null, null, order.getId()));
        }
        return vo;
    }

    private Map<String, Object> buildNotifyResult(Payment payment, Order order, boolean duplicated) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("accepted", true);
        map.put("duplicated", duplicated);
        map.put("paymentNo", payment.getPaymentNo());
        map.put("paymentStatus", payment.getStatus());
        map.put("orderNo", order == null ? null : order.getOrderNo());
        map.put("orderStatus", order == null ? null : order.getStatus());
        return map;
    }

    private String generateCode(String prefix) {
        int rand = ThreadLocalRandom.current().nextInt(100, 999);
        return prefix + LocalDateTime.now().format(NO_FMT) + rand;
    }
}
