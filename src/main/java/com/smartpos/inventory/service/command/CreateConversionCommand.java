package com.smartpos.inventory.service.command;

import java.math.BigDecimal;

public record CreateConversionCommand(
        Long sourceProductId,
        Long targetProductId,
        BigDecimal sourceQtyDeducted,
        BigDecimal targetQtyAdded,
        BigDecimal ratioUsed,
        Long userId,
        String notes
) {
}
