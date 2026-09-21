package com.smartpos.inventory.service.command;

import java.math.BigDecimal;

public record UpdateConversionCommand(
        Long conversionId,
        BigDecimal newSourceQtyDeducted,
        BigDecimal newTargetQtyAdded,
        BigDecimal newRatioUsed,
        Long userId,
        String notes
) {
}
