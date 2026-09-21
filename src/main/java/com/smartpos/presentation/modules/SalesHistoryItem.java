package com.smartpos.presentation.modules;

import java.math.BigDecimal;

public record SalesHistoryItem(
        String productName,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal subtotal) {
}
