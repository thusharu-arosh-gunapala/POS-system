package com.smartpos.presentation.modules;

import java.math.BigDecimal;
import java.util.List;

public record PurchaseRecordDetail(
        Long purchaseId,
        String purchaseNo,
        String supplierCode,
        String supplierName,
        String purchaseDate,
        BigDecimal totalAmount,
        String paymentStatus,
        String paymentMethod,
        BigDecimal paidAmount,
        BigDecimal dueAmount,
        List<PurchaseItemDetail> items) {
}
