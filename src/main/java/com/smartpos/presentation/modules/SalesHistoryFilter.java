package com.smartpos.presentation.modules;

import java.time.LocalDate;

public record SalesHistoryFilter(
        String searchTerm,
        String dateRange,
        LocalDate fromDate,
        LocalDate toDate,
        String paymentMethod,
        String status,
        String cashier) {
    public static SalesHistoryFilter defaults() {
        return new SalesHistoryFilter("", "ALL", null, null, "ALL", "ALL", "");
    }
}
