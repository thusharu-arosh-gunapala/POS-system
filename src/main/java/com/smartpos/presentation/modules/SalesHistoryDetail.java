package com.smartpos.presentation.modules;

import java.math.BigDecimal;
import java.util.List;

public record SalesHistoryDetail(
        Long saleId,
        String invoiceNo,
        String saleDateTime,
        String customerName,
        String cashier,
        String paymentMethod,
        BigDecimal subtotal,
        BigDecimal discount,
        BigDecimal tax,
        BigDecimal total,
        BigDecimal paidAmount,
        BigDecimal cashGiven,
        BigDecimal balance,
        String status,
        List<SalesHistoryItem> items) {
}
