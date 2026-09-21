package com.smartpos.inventory.service.command;

import java.math.BigDecimal;

public record PurchaseStockCommand(
        Long productId,
        BigDecimal quantity,
        Long purchaseId,
        Long userId,
        String reason
) {
}
