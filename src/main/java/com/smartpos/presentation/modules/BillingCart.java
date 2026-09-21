package com.smartpos.presentation.modules;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class BillingCart {
    private final Map<Long, BillingCartItem> items = new LinkedHashMap<>();
    private BigDecimal discountTotal = BigDecimal.ZERO;

    public void addItem(ProductLookup product, BigDecimal quantity) {
        Objects.requireNonNull(product, "Product cannot be null");
        validatePositive(quantity, "Quantity must be greater than zero");

        BillingCartItem existing = items.get(product.productId());
        if (existing == null) {
            items.put(product.productId(), new BillingCartItem(
                    product.productId(),
                    product.productCode(),
                    product.name(),
                    product.productType(),
                    product.sellingPrice(),
                    quantity
            ));
            return;
        }

        existing.increase(quantity);
    }

    public void updateQuantity(Long productId, BigDecimal quantity) {
        BillingCartItem item = items.get(productId);
        if (item == null) {
            return;
        }

        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            items.remove(productId);
            return;
        }

        item.setQuantity(quantity);
    }

    public void removeItem(Long productId) {
        items.remove(productId);
    }

    public void applyDiscount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0) {
            discountTotal = BigDecimal.ZERO;
            return;
        }

        if (amount.compareTo(subtotal()) > 0) {
            discountTotal = subtotal();
            return;
        }

        discountTotal = amount.setScale(2, RoundingMode.HALF_UP);
    }

    public List<BillingCartItem> items() {
        return List.copyOf(items.values());
    }

    public BigDecimal subtotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (BillingCartItem item : items.values()) {
            total = total.add(item.lineTotal());
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal discountTotal() {
        return discountTotal.setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal taxTotal(BigDecimal taxRatePercent) {
        if (taxRatePercent == null || taxRatePercent.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal taxable = subtotal().subtract(discountTotal());
        if (taxable.compareTo(BigDecimal.ZERO) < 0) {
            taxable = BigDecimal.ZERO;
        }
        return taxable.multiply(taxRatePercent)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    }

    public BigDecimal grandTotal(BigDecimal taxRatePercent) {
        return subtotal()
                .subtract(discountTotal())
                .add(taxTotal(taxRatePercent))
                .max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public void clear() {
        items.clear();
        discountTotal = BigDecimal.ZERO;
    }

    private void validatePositive(BigDecimal quantity, String message) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(message);
        }
    }

    public static final class BillingCartItem {
        private final Long productId;
        private final String productCode;
        private final String name;
        private final String productType;
        private final BigDecimal unitPrice;
        private BigDecimal quantity;

        BillingCartItem(Long productId, String productCode, String name, String productType, BigDecimal unitPrice, BigDecimal quantity) {
            this.productId = productId;
            this.productCode = productCode;
            this.name = name;
            this.productType = productType;
            this.unitPrice = unitPrice;
            this.quantity = quantity;
        }

        public Long productId() {
            return productId;
        }

        public String productCode() {
            return productCode;
        }

        public String name() {
            return name;
        }

        public String productType() {
            return productType;
        }

        public BigDecimal unitPrice() {
            return unitPrice;
        }

        public BigDecimal quantity() {
            return quantity;
        }

        public void increase(BigDecimal amount) {
            quantity = quantity.add(amount);
        }

        public void setQuantity(BigDecimal quantity) {
            this.quantity = quantity;
        }

        public BigDecimal lineTotal() {
            return unitPrice.multiply(quantity).setScale(2, RoundingMode.HALF_UP);
        }
    }
}