package com.smartpos.presentation.modules;

import java.math.BigDecimal;

public record CheckoutResult(
        Long saleId,
        String invoiceNo,
        BigDecimal subtotal,
        BigDecimal discountTotal,
        BigDecimal taxTotal,
        BigDecimal grandTotal
) {
}