package com.xiangdian.shop.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

@TableName("coupons")
public class Coupon {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String code;
    private String title;
    private Integer discountFen;
    private Integer minSpendFen;
    private String status;
    private LocalDateTime expiredAt;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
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
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getExpiredAt() { return expiredAt; }
    public void setExpiredAt(LocalDateTime expiredAt) { this.expiredAt = expiredAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
