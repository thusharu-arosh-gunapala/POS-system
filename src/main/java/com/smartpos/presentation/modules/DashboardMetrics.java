package com.smartpos.presentation.modules;

public record DashboardMetrics(
        String salesToday,
        String salesWeek,
        String lowStockItems,
        String activeProducts
) {
}
