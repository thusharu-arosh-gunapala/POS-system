package com.smartpos.presentation.modules;

import java.math.BigDecimal;

public record ProductLookup(
        Long productId,
        String productCode,
        String barcode,
        String name,
        String categoryName,
        String productType,
        String unit,
        BigDecimal sellingPrice,
        BigDecimal currentStock
) {
}