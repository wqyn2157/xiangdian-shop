package com.xiangdian.shop.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class Requests {

    private Requests() {
    }

    public static class CategoryRequest {
        @NotBlank(message = "分类名称不能为空")
        @Size(max = 30, message = "分类名称最多 30 个字符")
        private String name;
        @Size(max = 16, message = "图标最多 16 个字符")
        private String icon = "•";
        private Integer sortOrder = 0;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getIcon() { return icon; }
        public void setIcon(String icon) { this.icon = icon; }
        public Integer getSortOrder() { return sortOrder; }
        public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    }

    public static class ProductRequest {
        @NotNull(message = "所属分类不能为空")
        private Long categoryId;
        @NotBlank(message = "商品名称不能为空")
        @Size(max = 100, message = "商品名称最多 100 个字符")
        private String name;
        @Size(max = 300, message = "商品简介最多 300 个字符")
        private String description = "";
        @NotNull(message = "现价不能为空")
        @Min(value = 1, message = "现价必须大于 0 分")
        private Integer priceFen;
        @NotNull(message = "原价不能为空")
        @Min(value = 1, message = "原价必须大于 0 分")
        private Integer oldPriceFen;
        private String emoji = "🎁";
        private String artColor = "#f4efff";
        @NotNull(message = "库存不能为空")
        @Min(value = 0, message = "库存不能为负数")
        private Integer stock;
        private String status = "ON_SALE";

        public Long getCategoryId() { return categoryId; }
        public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public Integer getPriceFen() { return priceFen; }
        public void setPriceFen(Integer priceFen) { this.priceFen = priceFen; }
        public Integer getOldPriceFen() { return oldPriceFen; }
        public void setOldPriceFen(Integer oldPriceFen) { this.oldPriceFen = oldPriceFen; }
        public String getEmoji() { return emoji; }
        public void setEmoji(String emoji) { this.emoji = emoji; }
        public String getArtColor() { return artColor; }
        public void setArtColor(String artColor) { this.artColor = artColor; }
        public Integer getStock() { return stock; }
        public void setStock(Integer stock) { this.stock = stock; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }

    public static class StatusUpdateRequest {
        @NotBlank(message = "状态不能为空")
        private String status;

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }

    public static class UserRequest {
        @NotBlank(message = "用户名不能为空")
        @Size(min = 2, max = 40, message = "用户名长度为 2-40 个字符")
        private String username;
        @NotBlank(message = "昵称不能为空")
        @Size(min = 1, max = 50, message = "昵称长度为 1-50 个字符")
        private String nickname;
        @NotBlank(message = "手机号不能为空")
        @Pattern(regexp = "^1\\d{10}$", message = "手机号须为以 1 开头的 11 位数字")
        private String phone;
        private String role = "CUSTOMER";
        private String avatar = "😺";

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getNickname() { return nickname; }
        public void setNickname(String nickname) { this.nickname = nickname; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
        public String getAvatar() { return avatar; }
        public void setAvatar(String avatar) { this.avatar = avatar; }
    }

    public static class CartItemSetRequest {
        @NotNull(message = "商品数量不能为空")
        @Min(value = 1, message = "商品数量须为正整数")
        @Max(value = 99, message = "单件商品最多加购 99 件")
        private Integer quantity;
        private Integer cartVersion;

        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
        public Integer getCartVersion() { return cartVersion; }
        public void setCartVersion(Integer cartVersion) { this.cartVersion = cartVersion; }
    }

    public static class CartItemAddRequest {
        @NotNull(message = "商品 ID 不能为空")
        private Long productId;
        @Min(value = 1, message = "加购数量须为正整数")
        @Max(value = 99, message = "单次加购数量不超过 99")
        private Integer delta = 1;

        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public Integer getDelta() { return delta; }
        public void setDelta(Integer delta) { this.delta = delta; }
    }

    public static class ShippingInfo {
        @NotBlank(message = "收件人不能为空")
        @Size(min = 1, max = 30, message = "收件人长度需在 1-30 字之间")
        private String recipient;
        @NotBlank(message = "手机号不能为空")
        @Pattern(regexp = "^1\\d{10}$", message = "手机号须为以 1 开头的 11 位数字")
        private String phone;
        @NotBlank(message = "收货地址不能为空")
        @Size(min = 5, max = 120, message = "收货地址长度需在 5-120 字之间")
        private String address;

        public String getRecipient() { return recipient; }
        public void setRecipient(String recipient) { this.recipient = recipient; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getAddress() { return address; }
        public void setAddress(String address) { this.address = address; }
    }

    public static class CheckoutPreviewRequest {
        private Integer cartVersion;
        private Long couponId;
        @Valid
        private ShippingInfo shipping;

        public Integer getCartVersion() { return cartVersion; }
        public void setCartVersion(Integer cartVersion) { this.cartVersion = cartVersion; }
        public Long getCouponId() { return couponId; }
        public void setCouponId(Long couponId) { this.couponId = couponId; }
        public ShippingInfo getShipping() { return shipping; }
        public void setShipping(ShippingInfo shipping) { this.shipping = shipping; }
    }

    public static class CreateOrderRequest {
        private Integer cartVersion;
        private Integer expectedPayableFen;
        private Long couponId;
        @NotNull(message = "收货信息不能为空")
        @Valid
        private ShippingInfo shipping;

        public Integer getCartVersion() { return cartVersion; }
        public void setCartVersion(Integer cartVersion) { this.cartVersion = cartVersion; }
        public Integer getExpectedPayableFen() { return expectedPayableFen; }
        public void setExpectedPayableFen(Integer expectedPayableFen) { this.expectedPayableFen = expectedPayableFen; }
        public Long getCouponId() { return couponId; }
        public void setCouponId(Long couponId) { this.couponId = couponId; }
        public ShippingInfo getShipping() { return shipping; }
        public void setShipping(ShippingInfo shipping) { this.shipping = shipping; }
    }

    public static class CreatePaymentRequest {
        @NotBlank(message = "支付渠道不能为空")
        private String channel = "WECHAT";

        public String getChannel() { return channel; }
        public void setChannel(String channel) { this.channel = channel; }
    }

    public static class PaymentNotificationRequest {
        @NotBlank(message = "支付单号不能为空")
        private String paymentNo;
        @NotBlank(message = "第三方渠道交易号不能为空")
        private String providerTxnId;
        @NotBlank(message = "支付结果不能为空")
        private String result;
        @NotNull(message = "金额不能为空")
        private Integer amountFen;

        public String getPaymentNo() { return paymentNo; }
        public void setPaymentNo(String paymentNo) { this.paymentNo = paymentNo; }
        public String getProviderTxnId() { return providerTxnId; }
        public void setProviderTxnId(String providerTxnId) { this.providerTxnId = providerTxnId; }
        public String getResult() { return result; }
        public void setResult(String result) { this.result = result; }
        public Integer getAmountFen() { return amountFen; }
        public void setAmountFen(Integer amountFen) { this.amountFen = amountFen; }
    }

    public static class ShipmentRequest {
        @NotBlank(message = "物流承运商不能为空")
        @Size(max = 50, message = "承运商名称最多 50 字")
        private String carrier;
        @NotBlank(message = "运单号不能为空")
        @Size(max = 64, message = "运单号最多 64 字符")
        private String trackingNo;

        public String getCarrier() { return carrier; }
        public void setCarrier(String carrier) { this.carrier = carrier; }
        public String getTrackingNo() { return trackingNo; }
        public void setTrackingNo(String trackingNo) { this.trackingNo = trackingNo; }
    }

    public static class CancelOrderRequest {
        @Size(max = 200, message = "取消原因最多 200 字")
        private String reason;

        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }

    public static class CouponCreateRequest {
        @NotNull(message = "用户ID不能为空")
        private Long userId;
        @NotBlank(message = "优惠券编码不能为空")
        @Size(max = 32, message = "编码最多 32 字符")
        private String code;
        @NotBlank(message = "优惠券名称不能为空")
        @Size(max = 80, message = "名称最多 80 字")
        private String title;
        @NotNull(message = "优惠金额不能为空")
        @Min(value = 1, message = "优惠金额必须大于 0 分")
        private Integer discountFen;
        @NotNull(message = "门槛金额不能为空")
        @Min(value = 0, message = "门槛金额不能为负数")
        private Integer minSpendFen;
        private LocalDateTime expiredAt;

        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public Integer getDiscountFen() { return discountFen; }
        public void setDiscountFen(Integer discountFen) { this.discountFen = discountFen; }
        public Integer getMinSpendFen() { return minSpendFen; }
        public void setMinSpendFen(Integer minSpendFen) { this.minSpendFen = minSpendFen; }
        public LocalDateTime getExpiredAt() { return expiredAt; }
        public void setExpiredAt(LocalDateTime expiredAt) { this.expiredAt = expiredAt; }
    }

    public static class ReviewCreateRequest {
        @NotBlank(message = "订单号不能为空")
        private String orderNo;
        @NotNull(message = "商品ID不能为空")
        private Long productId;
        @NotNull(message = "评分不能为空")
        @Min(value = 1, message = "评分范围为 1-5 星")
        @Max(value = 5, message = "评分范围为 1-5 星")
        private Integer rating;
        @NotBlank(message = "评价内容不能为空")
        @Size(min = 2, max = 500, message = "评价内容需在 2-500 字之间")
        private String content;

        public String getOrderNo() { return orderNo; }
        public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public Integer getRating() { return rating; }
        public void setRating(Integer rating) { this.rating = rating; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
    }
}
