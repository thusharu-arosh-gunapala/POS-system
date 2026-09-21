package com.smartpos.inventory.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ConversionRecord(
        Long id,
        Long sourceProductId,
        Long targetProductId,
        BigDecimal sourceQtyDeducted,
        BigDecimal targetQtyAdded,
        BigDecimal ratioUsed,
        boolean voided,
        LocalDateTime createdAt,
        Long createdBy
) {
}
