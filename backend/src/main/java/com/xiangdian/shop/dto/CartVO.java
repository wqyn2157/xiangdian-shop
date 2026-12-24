package com.xiangdian.shop.dto;

import java.util.List;

public class CartVO {

    private Long cartId;
    private Long userId;
    private Integer version;
    private Integer totalCount;
    private Integer totalFen;
    private List<CartItemVO> items;

    public Long getCartId() { return cartId; }
    public void setCartId(Long cartId) { this.cartId = cartId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }
    public Integer getTotalCount() { return totalCount; }
    public void setTotalCount(Integer totalCount) { this.totalCount = totalCount; }
    public Integer getTotalFen() { return totalFen; }
    public void setTotalFen(Integer totalFen) { this.totalFen = totalFen; }
    public List<CartItemVO> getItems() { return items; }
    public void setItems(List<CartItemVO> items) { this.items = items; }

    public static class CartItemVO {
        private Long productId;
        private String productName;
        private String emoji;
        private String artColor;
        private Integer unitPriceFen;
        private Integer quantity;
        private Integer lineTotalFen;
        private Integer stock;
        private String productStatus;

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
        public Integer getStock() { return stock; }
        public void setStock(Integer stock) { this.stock = stock; }
        public String getProductStatus() { return productStatus; }
        public void setProductStatus(String productStatus) { this.productStatus = productStatus; }
    }
}
