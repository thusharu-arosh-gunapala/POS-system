package com.smartpos.inventory.model;

import java.math.BigDecimal;
import java.util.Objects;

public class ProductStock {
    private final Long productId;
    private final String productName;
    private final ProductType productType;
    private BigDecimal currentStock;

    public ProductStock(Long productId, String productName, ProductType productType, BigDecimal currentStock) {
        this.productId = productId;
        this.productName = productName;
        this.productType = productType;
        this.currentStock = currentStock;
    }

    public Long productId() {
        return productId;
    }

    public String productName() {
        return productName;
    }

    public ProductType productType() {
        return productType;
    }

    public BigDecimal currentStock() {
        return currentStock;
    }

    public void add(BigDecimal qty) {
        validatePositive(qty);
        currentStock = currentStock.add(qty);
    }

    public void deduct(BigDecimal qty) {
        validatePositive(qty);
        if (currentStock.compareTo(qty) < 0) {
            throw new IllegalStateException("Insufficient stock for product: " + productName);
        }
        currentStock = currentStock.subtract(qty);
    }

    private void validatePositive(BigDecimal qty) {
        Objects.requireNonNull(qty, "Quantity cannot be null");
        if (qty.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero");
        }
    }
}
