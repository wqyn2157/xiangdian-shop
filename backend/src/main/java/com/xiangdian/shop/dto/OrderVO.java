package com.xiangdian.shop.dto;

import com.xiangdian.shop.entity.OrderItem;
import com.xiangdian.shop.entity.Payment;
import com.xiangdian.shop.entity.Shipment;

import java.time.LocalDateTime;
import java.util.List;

public class OrderVO {

    private Long id;
    private String orderNo;
    private Long userId;
    private Long couponId;
    private String status;
    private Integer subtotalFen;
    private Integer discountFen;
    private Integer shippingFen;
    private Integer payableFen;
    private String recipient;
    private String phone;
    private String address;
    private String cancelReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<OrderItem> items;
    private List<Payment> payments;
    private Shipment shipment;
    private List<ReviewVO> reviews;
    private List<RefundVO> refunds;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getCouponId() { return couponId; }
    public void setCouponId(Long couponId) { this.couponId = couponId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getSubtotalFen() { return subtotalFen; }
    public void setSubtotalFen(Integer subtotalFen) { this.subtotalFen = subtotalFen; }
    public Integer getDiscountFen() { return discountFen; }
    public void setDiscountFen(Integer discountFen) { this.discountFen = discountFen; }
    public Integer getShippingFen() { return shippingFen; }
    public void setShippingFen(Integer shippingFen) { this.shippingFen = shippingFen; }
    public Integer getPayableFen() { return payableFen; }
    public void setPayableFen(Integer payableFen) { this.payableFen = payableFen; }
    public String getRecipient() { return recipient; }
    public void setRecipient(String recipient) { this.recipient = recipient; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getCancelReason() { return cancelReason; }
    public void setCancelReason(String cancelReason) { this.cancelReason = cancelReason; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public List<OrderItem> getItems() { return items; }
    public void setItems(List<OrderItem> items) { this.items = items; }
    public List<Payment> getPayments() { return payments; }
    public void setPayments(List<Payment> payments) { this.payments = payments; }
    public Shipment getShipment() { return shipment; }
    public void setShipment(Shipment shipment) { this.shipment = shipment; }
    public List<ReviewVO> getReviews() { return reviews; }
    public void setReviews(List<ReviewVO> reviews) { this.reviews = reviews; }
    public List<RefundVO> getRefunds() { return refunds; }
    public void setRefunds(List<RefundVO> refunds) { this.refunds = refunds; }
}
