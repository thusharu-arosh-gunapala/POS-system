package com.smartpos.security;

public enum Permission {
    DASHBOARD_VIEW("dashboard:view"),
    USERS_VIEW("users:view"),
    PRODUCTS_VIEW("products:view"),
    CATEGORIES_VIEW("categories:view"),
    SUPPLIERS_VIEW("suppliers:view"),
    CUSTOMERS_VIEW("customers:view"),
    POS_VIEW("pos:view"),
    SALES_VIEW("sales:view"),
    PURCHASES_VIEW("purchases:view"),
    STOCK_VIEW("stock:view"),
    PRODUCTION_VIEW("production:view"),
    CONVERSION_RULES_VIEW("conversion_rules:view"),
    CONVERSIONS_VIEW("conversions:view"),
    REPORTS_VIEW("reports:view"),
    FINANCIAL_VIEW("financial:view"),
    RETURNS_VIEW("returns:view"),
    MULTI_BRANCH_VIEW("multi_branch:view"),
    HARDWARE_VIEW("hardware:view"),
    ACTIVITY_LOGS_VIEW("activity_logs:view"),
    BACKUP_RESTORE_VIEW("backup_restore:view"),
    SETTINGS_VIEW("settings:view");

    private final String code;

    Permission(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}
