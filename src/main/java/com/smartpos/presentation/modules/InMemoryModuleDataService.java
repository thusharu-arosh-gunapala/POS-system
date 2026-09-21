package com.smartpos.presentation.modules;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.time.LocalDate;

public class InMemoryModuleDataService implements ModuleDataService {
        private final InMemoryModuleStore store;

        public InMemoryModuleDataService(InMemoryModuleStore store) {
                this.store = store;
        }

        @Override
        public DashboardMetrics dashboardMetrics() {
                return new DashboardMetrics("$0.00", "$0.00", "0", "0");
        }

        @Override
        public List<List<String>> dashboardDailySales(int days) {
                return List.of();
        }

        @Override
        public List<List<String>> dashboardMonthlyIncomeVsExpense(int months) {
                return List.of();
        }

        @Override
        public List<List<String>> dashboardTopProducts(int limit) {
                return List.of();
        }

        @Override
        public List<List<String>> dashboardSalesByCategory(int limit) {
                return List.of();
        }

        @Override
        public List<List<String>> dashboardPurchasesBySupplier(int limit) {
                return List.of();
        }

        @Override
        public List<List<String>> rowsFor(ModuleId moduleId, int limit) {
                if (moduleId == ModuleId.CONVERSION_RULES) {
                        List<List<String>> raw = store.rows(ModuleId.CONVERSION_RULES);
                        List<List<String>> products = store.rows(ModuleId.PRODUCTS);
                        java.util.Map<String, List<String>> byCode = new java.util.HashMap<>();
                        for (List<String> product : products) {
                                byCode.put(product.get(0), product);
                        }

                        List<List<String>> mapped = new java.util.ArrayList<>();
                        for (List<String> row : raw) {
                                String id = row.size() > 0 ? row.get(0) : "";
                                String bulkCode = row.size() > 1 ? row.get(1) : "";
                                String retailCode = row.size() > 2 ? row.get(2) : "";
                                String qty = row.size() > 3 ? row.get(3) : "0";
                                String status = row.size() > 4 ? row.get(4) : "INACTIVE";
                                String description = row.size() > 5 ? row.get(5) : "";

                                List<String> retail = byCode.get(retailCode);
                                List<String> bulk = byCode.get(bulkCode);
                                String retailName = retail == null ? retailCode : retail.get(1);
                                String bulkName = bulk == null ? bulkCode : bulk.get(1);
                                String unit = "unit";

                                mapped.add(List.of(id, retailName, bulkName, qty, unit, status, retailCode, bulkCode,
                                                description));
                        }

                        if (mapped.size() <= limit) {
                                return mapped;
                        }
                        return mapped.subList(0, limit);
                }

                List<List<String>> rows = store.rows(moduleId);
                if (rows.size() <= limit) {
                        return rows;
                }
                return rows.subList(0, limit);
        }

        @Override
        public List<ProductLookup> searchProducts(String query, int limit) {
                return store.searchProducts(query, limit);
        }

        @Override
        public String previewNextProductCode() {
                return store.peekNextProductCode();
        }

        @Override
        public Optional<CustomerLookupResult> findCustomerByPhone(String phone) {
                String normalizedSearch = normalizePhone(phone);
                if (normalizedSearch.isBlank()) {
                        return Optional.empty();
                }

                List<List<String>> customers = store.rows(ModuleId.CUSTOMERS);
                for (int i = 0; i < customers.size(); i++) {
                        List<String> row = customers.get(i);
                        String rowPhone = row.size() > 2 ? row.get(2) : "";
                        if (!normalizePhone(rowPhone).equals(normalizedSearch)) {
                                continue;
                        }

                        String code = row.size() > 0 ? row.get(0) : "";
                        String name = row.size() > 1 ? row.get(1) : "";
                        return Optional.of(new CustomerLookupResult((long) i + 1, code, name, rowPhone));
                }

                return Optional.empty();
        }

        @Override
        public List<SalesHistoryRow> salesHistory(SalesHistoryFilter filter, int pageSize, int offset) {
                return List.of();
        }

        @Override
        public long salesHistoryCount(SalesHistoryFilter filter) {
                return 0;
        }

        @Override
        public Optional<SalesHistoryDetail> salesDetail(String invoiceNo) {
                return Optional.empty();
        }

        @Override
        public SalesDailySummary salesSummary(SalesHistoryFilter filter) {
                return new SalesDailySummary(java.math.BigDecimal.ZERO, 0, java.math.BigDecimal.ZERO,
                                java.math.BigDecimal.ZERO);
        }

        @Override
        public List<List<String>> purchaseRows(PurchaseFilter filter, int limit) {
                return rowsFor(ModuleId.PURCHASES, limit);
        }

        @Override
        public Optional<PurchaseRecordDetail> purchaseDetail(String purchaseNo) {
                return Optional.empty();
        }

        @Override
        public List<List<String>> stockOverviewRows(String searchTerm, String stockStatus, String categoryName,
                        int limit) {
                List<List<String>> stockRows = rowsFor(ModuleId.STOCK, limit);
                List<List<String>> result = new java.util.ArrayList<>();
                String search = searchTerm == null ? "" : searchTerm.trim().toLowerCase();
                String statusFilter = stockStatus == null ? "ALL" : stockStatus.trim().toUpperCase();

                for (List<String> row : stockRows) {
                        String code = row.size() > 0 ? row.get(0) : "";
                        String name = row.size() > 1 ? row.get(1) : "";
                        String type = row.size() > 2 ? row.get(2) : "";
                        String stockText = row.size() > 3 ? row.get(3) : "0";
                        String unit = "unit";
                        String minStock = "0";
                        java.math.BigDecimal current = new java.math.BigDecimal(stockText);
                        String computedStatus = current.compareTo(java.math.BigDecimal.ZERO) <= 0 ? "OUT"
                                        : current.compareTo(new java.math.BigDecimal("5")) <= 0 ? "LOW" : "NORMAL";

                        boolean matchesSearch = search.isBlank() || code.toLowerCase().contains(search)
                                        || name.toLowerCase().contains(search);
                        if (!matchesSearch) {
                                continue;
                        }
                        if (!"ALL".equals(statusFilter) && !statusFilter.equalsIgnoreCase(computedStatus)) {
                                continue;
                        }

                        result.add(List.of(name, type, current.toPlainString(), unit, minStock, computedStatus, code));
                }
                return result;
        }

        @Override
        public List<List<String>> stockHistoryRows(String productCode, String movementType, int limit) {
                return List.of();
        }

        @Override
        public Map<String, String> settings() {
                return store.settings();
        }

        @Override
        public Map<String, Object> getTodaysPettyCash(Long userId) {
                return null;
        }

        @Override
        public List<Map<String, Object>> getPendingPettyCashRequests(int limit) {
                return List.of();
        }

        @Override
        public List<Map<String, Object>> getPendingCloseRegisterRequests(int limit) {
                return List.of();
        }

        @Override
        public List<Map<String, Object>> getPettyCashHistory(Long userId, String status, int limit, int offset) {
                return List.of();
        }

        @Override
        public List<Map<String, Object>> salesReturns(LocalDate fromDate, LocalDate toDate, String status, int limit) {
                return List.of();
        }

        @Override
        public List<Map<String, Object>> purchaseReturns(String supplierCode, String status, int limit) {
                return List.of();
        }

        @Override
        public Map<String, String> returnsAnalytics(LocalDate fromDate, LocalDate toDate) {
                return Map.of(
                                "salesReturns", "0",
                                "purchaseReturns", "0",
                                "refundAmount", "0.00",
                                "purchaseReturnAmount", "0.00",
                                "pendingApprovals", "0");
        }

        @Override
        public List<String> permissionCodes() {
                return List.of(
                                "dashboard:view",
                                "products:view", "products:add", "products:edit", "products:delete",
                                "categories:view", "categories:add", "categories:edit", "categories:delete",
                                "suppliers:view", "suppliers:add", "suppliers:edit", "suppliers:delete",
                                "customers:view", "customers:add", "customers:edit", "customers:delete",
                                "purchases:view", "purchases:add",
                                "stock:view", "stock:manage", "stock:adjust",
                                "conversion_rules:view", "conversion_rules:add", "conversion_rules:edit",
                                "conversion_rules:delete",
                                "conversions:view", "conversions:add", "conversions:edit", "conversions:delete",
                                "sales:view", "sales:reprint",
                                "pos:view", "pos:sell", "pos:hold_resume",
                                "reports:view", "reports:export", "reports:print",
                                "users:view", "users:add", "users:edit", "users:delete",
                                "settings:view", "settings:edit");
        }

        private String normalizePhone(String raw) {
                if (raw == null) {
                        return "";
                }
                return raw.replaceAll("[^0-9]", "");
        }
}
