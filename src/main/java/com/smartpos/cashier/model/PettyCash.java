package com.smartpos.cashier.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PettyCash(
        Long id,
        Long userId,
        String cashierName,
        BigDecimal openingAmount,
        BigDecimal closingAmount,
        String status, // PENDING, APPROVED, REJECTED
        Long approvedBy,
        LocalDateTime approvedAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
