package com.smartpos.inventory.service.command;

import java.math.BigDecimal;

public record SaleStockCommand(
        Long productId,
        BigDecimal quantity,
        Long saleId,
        Long userId,
        String reason
) {
}
