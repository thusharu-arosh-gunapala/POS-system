package com.smartpos.model;

import java.time.LocalDateTime;
import java.math.BigDecimal;

/**
 * PurchaseItem Model Class
 * Represents a single line item in a purchase order
 */
public class PurchaseItem {
    private int purchaseItemId;
    private int purchaseId;
    private int productId;
    private int categoryId;
    private BigDecimal quantity;
    private String unitType;
    private BigDecimal buyingPrice;
    private BigDecimal sellingPrice;
    private BigDecimal totalAmount;
    private LocalDateTime createdAt;

    // Additional fields for display
    private String productName;
    private String categoryName;

    // Constructors
    public PurchaseItem() {
    }

    public PurchaseItem(int purchaseId, int productId, int categoryId, BigDecimal quantity,
            String unitType, BigDecimal buyingPrice, BigDecimal sellingPrice, BigDecimal totalAmount) {
        this.purchaseId = purchaseId;
        this.productId = productId;
        this.categoryId = categoryId;
        this.quantity = quantity;
        this.unitType = unitType;
        this.buyingPrice = buyingPrice;
        this.sellingPrice = sellingPrice;
        this.totalAmount = totalAmount;
    }

    public PurchaseItem(int purchaseItemId, int purchaseId, int productId, int categoryId,
            BigDecimal quantity, String unitType, BigDecimal buyingPrice,
            BigDecimal sellingPrice, BigDecimal totalAmount) {
        this.purchaseItemId = purchaseItemId;
        this.purchaseId = purchaseId;
        this.productId = productId;
        this.categoryId = categoryId;
        this.quantity = quantity;
        this.unitType = unitType;
        this.buyingPrice = buyingPrice;
        this.sellingPrice = sellingPrice;
        this.totalAmount = totalAmount;
    }

    // Getters and Setters
    public int getPurchaseItemId() {
        return purchaseItemId;
    }

    public void setPurchaseItemId(int purchaseItemId) {
        this.purchaseItemId = purchaseItemId;
    }

    public int getPurchaseId() {
        return purchaseId;
    }

    public void setPurchaseId(int purchaseId) {
        this.purchaseId = purchaseId;
    }

    public int getProductId() {
        return productId;
    }

    public void setProductId(int productId) {
        this.productId = productId;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public String getUnitType() {
        return unitType;
    }

    public void setUnitType(String unitType) {
        this.unitType = unitType;
    }

    public BigDecimal getBuyingPrice() {
        return buyingPrice;
    }

    public void setBuyingPrice(BigDecimal buyingPrice) {
        this.buyingPrice = buyingPrice;
    }

    public BigDecimal getSellingPrice() {
        return sellingPrice;
    }

    public void setSellingPrice(BigDecimal sellingPrice) {
        this.sellingPrice = sellingPrice;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    @Override
    public String toString() {
        return "PurchaseItem{" +
                "purchaseItemId=" + purchaseItemId +
                ", productName='" + productName + '\'' +
                ", quantity=" + quantity +
                ", totalAmount=" + totalAmount +
                '}';
    }
}
