package com.smartpos.presentation.modules;

import java.math.BigDecimal;

public record SalesHistoryRow(
        Long saleId,
        String invoiceNo,
        String saleDateTime,
        String customerName,
        BigDecimal totalAmount,
        String paymentMethod,
        BigDecimal discount,
        String status,
        String cashier) {
}
