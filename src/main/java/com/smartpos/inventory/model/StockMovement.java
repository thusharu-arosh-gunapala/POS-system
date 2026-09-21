package com.smartpos.inventory.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record StockMovement(
        Long productId,
        StockMovementType movementType,
        BigDecimal qtyIn,
        BigDecimal qtyOut,
        BigDecimal balanceAfter,
        String refType,
        Long refId,
        String reason,
        Long createdBy,
        LocalDateTime createdAt
) {
}
