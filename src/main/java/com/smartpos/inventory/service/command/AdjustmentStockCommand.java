package com.smartpos.inventory.service.command;

import java.math.BigDecimal;

public record AdjustmentStockCommand(
        Long productId,
        BigDecimal quantity,
        boolean increase,
        String reason,
        Long userId) {
}
