package com.xiangdian.shop.dto;

import java.util.List;

public class CheckoutPreviewVO {

    private Integer cartVersion;
    private Integer subtotalFen;
    private Integer discountFen;
    private Integer shippingFen;
    private Integer payableFen;
    private Long couponId;
    private String couponTitle;
    private List<CartVO.CartItemVO> items;

    public Integer getCartVersion() { return cartVersion; }
    public void setCartVersion(Integer cartVersion) { this.cartVersion = cartVersion; }
    public Integer getSubtotalFen() { return subtotalFen; }
    public void setSubtotalFen(Integer subtotalFen) { this.subtotalFen = subtotalFen; }
    public Integer getDiscountFen() { return discountFen; }
    public void setDiscountFen(Integer discountFen) { this.discountFen = discountFen; }
    public Integer getShippingFen() { return shippingFen; }
    public void setShippingFen(Integer shippingFen) { this.shippingFen = shippingFen; }
    public Integer getPayableFen() { return payableFen; }
    public void setPayableFen(Integer payableFen) { this.payableFen = payableFen; }
    public Long getCouponId() { return couponId; }
    public void setCouponId(Long couponId) { this.couponId = couponId; }
    public String getCouponTitle() { return couponTitle; }
    public void setCouponTitle(String couponTitle) { this.couponTitle = couponTitle; }
    public List<CartVO.CartItemVO> getItems() { return items; }
    public void setItems(List<CartVO.CartItemVO> items) { this.items = items; }
}
