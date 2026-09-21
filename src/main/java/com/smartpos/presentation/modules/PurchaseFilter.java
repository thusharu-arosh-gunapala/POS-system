package com.smartpos.presentation.modules;

import java.time.LocalDate;

public record PurchaseFilter(String searchTerm, String supplierCode, String paymentStatus, LocalDate fromDate,
        LocalDate toDate) {
}
