package com.smartpos.presentation.modules;

import java.math.BigDecimal;

public record SalesDailySummary(
        BigDecimal totalSales,
        long totalTransactions,
        BigDecimal totalDiscount,
        BigDecimal estimatedProfit) {
}
