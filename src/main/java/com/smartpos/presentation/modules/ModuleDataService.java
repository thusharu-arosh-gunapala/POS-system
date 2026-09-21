package com.smartpos.presentation.modules;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.time.LocalDate;

public interface ModuleDataService {
    DashboardMetrics dashboardMetrics();

    List<List<String>> dashboardDailySales(int days);

    List<List<String>> dashboardMonthlyIncomeVsExpense(int months);

    List<List<String>> dashboardTopProducts(int limit);

    List<List<String>> dashboardSalesByCategory(int limit);

    List<List<String>> dashboardPurchasesBySupplier(int limit);

    List<List<String>> rowsFor(ModuleId moduleId, int limit);

    List<ProductLookup> searchProducts(String query, int limit);

    Optional<CustomerLookupResult> findCustomerByPhone(String phone);

    String previewNextProductCode();

    List<SalesHistoryRow> salesHistory(SalesHistoryFilter filter, int pageSize, int offset);

    long salesHistoryCount(SalesHistoryFilter filter);

    Optional<SalesHistoryDetail> salesDetail(String invoiceNo);

    SalesDailySummary salesSummary(SalesHistoryFilter filter);

    List<List<String>> purchaseRows(PurchaseFilter filter, int limit);

    Optional<PurchaseRecordDetail> purchaseDetail(String purchaseNo);

    List<List<String>> stockOverviewRows(String searchTerm, String stockStatus, String categoryName, int limit);

    List<List<String>> stockHistoryRows(String productCode, String movementType, int limit);

    Map<String, String> settings();

    Map<String, Object> getTodaysPettyCash(Long userId);

    List<Map<String, Object>> getPendingPettyCashRequests(int limit);

    List<Map<String, Object>> getPendingCloseRegisterRequests(int limit);

    List<Map<String, Object>> getPettyCashHistory(Long userId, String status, int limit, int offset);

    List<Map<String, Object>> salesReturns(LocalDate fromDate, LocalDate toDate, String status, int limit);

    List<Map<String, Object>> purchaseReturns(String supplierCode, String status, int limit);

    Map<String, String> returnsAnalytics(LocalDate fromDate, LocalDate toDate);

    List<String> permissionCodes();
}
