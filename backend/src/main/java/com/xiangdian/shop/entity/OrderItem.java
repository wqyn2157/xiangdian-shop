package com.xiangdian.shop.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

@TableName("order_items")
public class OrderItem {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private Long productId;
    private String productName;
    private String emoji;
    private String artColor;
    private Integer unitPriceFen;
    private Integer quantity;
    private Integer lineTotalFen;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public String getEmoji() { return emoji; }
    public void setEmoji(String emoji) { this.emoji = emoji; }
    public String getArtColor() { return artColor; }
    public void setArtColor(String artColor) { this.artColor = artColor; }
    public Integer getUnitPriceFen() { return unitPriceFen; }
    public void setUnitPriceFen(Integer unitPriceFen) { this.unitPriceFen = unitPriceFen; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public Integer getLineTotalFen() { return lineTotalFen; }
    public void setLineTotalFen(Integer lineTotalFen) { this.lineTotalFen = lineTotalFen; }
}
