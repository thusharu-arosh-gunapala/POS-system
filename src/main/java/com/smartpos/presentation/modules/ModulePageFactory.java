package com.smartpos.presentation.modules;

import com.smartpos.config.AppProperties;
import com.smartpos.financial.ActivityLoggingModule;
import com.smartpos.financial.FinancialDashboard;
import com.smartpos.financial.ReturnsManagementModule;
import com.smartpos.presentation.ThemeManager;
import com.smartpos.presentation.packaging.PackagingLabelModulePage;
import com.smartpos.presentation.purchase.PurchaseReturnForm;
import com.smartpos.ui.forms.PurchaseManagementForm;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.AreaChart;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TextArea;
import javafx.scene.control.Separator;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.Scene;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.event.EventHandler;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class ModulePageFactory {
    private static final long SETTINGS_CACHE_TTL_MS = 1500;
    private final ModuleDataService moduleDataService;
    private final ModuleActionService moduleActionService;
    private final Long currentUserId;
    private final String currentUserFullName;
    private final boolean currentUserCashier;
    private final boolean currentUserAdmin;
    private final Set<String> currentAllowedPermissions;
    private final Set<String> currentDeniedPermissions;
    private final Runnable onSettingsApplied;
    private final Consumer<ModuleId> onNavigateModule;
    private final Consumer<Boolean> onPosFullscreenToggle;
    private final Supplier<Boolean> isPosFullscreen;
    private Map<String, String> settingsCache = new LinkedHashMap<>();
    private long settingsCacheAtMs;

    public ModulePageFactory(ModuleDataService moduleDataService, ModuleActionService moduleActionService,
            Long currentUserId,
            String currentUserFullName,
            boolean currentUserCashier,
            boolean currentUserAdmin,
            Set<String> currentAllowedPermissions,
            Set<String> currentDeniedPermissions,
            Runnable onSettingsApplied,
            Consumer<ModuleId> onNavigateModule,
            Consumer<Boolean> onPosFullscreenToggle,
            Supplier<Boolean> isPosFullscreen) {
        this.moduleDataService = moduleDataService;
        this.moduleActionService = moduleActionService;
        this.currentUserId = currentUserId;
        this.currentUserFullName = currentUserFullName == null ? "" : currentUserFullName;
        this.currentUserCashier = currentUserCashier;
        this.currentUserAdmin = currentUserAdmin;
        this.currentAllowedPermissions = currentAllowedPermissions == null ? Set.of()
                : Set.copyOf(currentAllowedPermissions);
        this.currentDeniedPermissions = currentDeniedPermissions == null ? Set.of()
                : Set.copyOf(currentDeniedPermissions);
        this.onSettingsApplied = onSettingsApplied;
        this.onNavigateModule = onNavigateModule;
        this.onPosFullscreenToggle = onPosFullscreenToggle;
        this.isPosFullscreen = isPosFullscreen;
    }

    public Node create(ModuleId moduleId) {
        Node page = switch (moduleId) {
            case DASHBOARD -> dashboardPage();
            case POS -> posPage();
            case SALES -> salesHistoryPage();
            case PRODUCTS -> productManagementPage();
            case PACKAGING_LABELS -> packagingLabelPage();
            case CATEGORIES -> categoriesManagementPage();
            case SUPPLIERS -> suppliersManagementPage();
            case CUSTOMERS -> customersManagementPage();
            case PURCHASES -> purchasesManagementPage();
            case STOCK -> stockManagementPage();
            case PRODUCTION -> productionManagementPage();
            case CONVERSION_RULES -> conversionRulesManagementPage();
            case CONVERSIONS -> stockConversionPage();
            case USERS -> usersManagementPage();
            case REPORTS -> reportsPage();
            case PETTY_CASH -> pettyCashPage();
            case SETTINGS -> settingsPage();
            case FINANCIAL -> financialManagementPage();
            case RETURNS -> returnsManagementPage();
            case ACTIVITY_LOGS -> activityLoggingPage();
            case MULTI_BRANCH -> multibranchManagementPage();
            case HARDWARE -> hardwareManagementPage();
            case BACKUP_RESTORE -> backupRestorePage();
        };

        return attachModuleReportsLauncher(moduleId, page);
    }

    private Node reportsEntryPage() {
        VBox root = pageRoot("Reports", "Reports are now available from each module page");

        Label note = new Label(
                "Use the 'Module Reports' button in each module page to preview and print related reports.");
        note.getStyleClass().add("form-subtext");
        note.setWrapText(true);

        Button openSales = new Button("Open Sales Module");
        Button openStock = new Button("Open Stock Module");
        Button openFinancial = new Button("Open Financial Module");
        openSales.getStyleClass().add("primary-button");

        openSales.setOnAction(event -> navigateModule(ModuleId.SALES));
        openStock.setOnAction(event -> navigateModule(ModuleId.STOCK));
        openFinancial.setOnAction(event -> navigateModule(ModuleId.FINANCIAL));

        root.getChildren().add(sectionCard("Module-Based Reporting",
                "No full-page report dashboard. Open reports as popup previews directly in each module.",
                note,
                actionRow(openSales, openStock, openFinancial)));
        return scrollable(root);
    }

    private Node packagingLabelPage() {
        return new PackagingLabelModulePage(moduleDataService, currentUserId, currentUserFullName, currentUserAdmin);
    }

    private Node attachModuleReportsLauncher(ModuleId moduleId, Node page) {
        if (moduleId == ModuleId.REPORTS || moduleId == ModuleId.DASHBOARD) {
            return page;
        }

        Button moduleReports = new Button("Module Reports");
        moduleReports.getStyleClass().add("primary-button");
        moduleReports.setOnAction(event -> showModuleReportsPopup(moduleId));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox row = new HBox(10, spacer, moduleReports);
        row.getStyleClass().add("module-actions");
        row.setPadding(new Insets(0, 24, 0, 24));

        VBox wrapper = new VBox(8, row, page);
        VBox.setVgrow(page, Priority.ALWAYS);
        return wrapper;
    }

    private void showModuleReportsPopup(ModuleId moduleId) {
        List<ReportCatalogItem> related = relatedReportItems(moduleId);
        if (related.isEmpty()) {
            info("Module Reports", "No related reports are configured for " + moduleDisplayName(moduleId) + ".");
            return;
        }

        TableView<RowData> reportTable = simpleTable(
                List.of("ID", "Report", "Category", "Source"),
                related.stream()
                        .map(item -> List.of(String.valueOf(item.id()), item.name(), item.category(), item.source()))
                        .toList());
        reportTable.setPrefHeight(240);
        reportTable.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

        Label selected = new Label("Selected: None");
        selected.getStyleClass().add("form-subtext");

        TableView<RowData> previewTable = simpleTable(List.of("Column", "Value"), List.of());
        previewTable.setPrefHeight(300);

        Button loadPreview = new Button("Preview Selected");
        Button printPreview = new Button("Print Preview");
        loadPreview.getStyleClass().add("primary-button");

        Runnable load = () -> {
            RowData selectedRow = reportTable.getSelectionModel().getSelectedItem();
            if (selectedRow == null) {
                error("Report Selection", "Select a report first.");
                return;
            }

            int reportId;
            try {
                reportId = Integer.parseInt(valueAt(selectedRow.cells(), 0));
            } catch (NumberFormatException ex) {
                error("Report Selection", "Invalid selected report ID.");
                return;
            }

            ReportCatalogItem selectedReport = null;
            for (ReportCatalogItem item : related) {
                if (item.id() == reportId) {
                    selectedReport = item;
                    break;
                }
            }
            if (selectedReport == null) {
                error("Report Selection", "Selected report was not found.");
                return;
            }

            ReportPreviewData data = previewDataForSource(selectedReport.source());
            configureTableColumns(previewTable, data.columns());
            previewTable.setItems(FXCollections.observableArrayList(toRows(data.rows())));
            selected.setText("Selected: #" + selectedReport.id() + " " + selectedReport.name()
                    + " (" + data.rows().size() + " rows)");
        };

        loadPreview.setOnAction(event -> load.run());
        printPreview.setOnAction(event -> {
            RowData selectedRow = reportTable.getSelectionModel().getSelectedItem();
            String title = selectedRow == null
                    ? moduleDisplayName(moduleId) + " Report"
                    : moduleDisplayName(moduleId) + " Report #" + valueAt(selectedRow.cells(), 0)
                            + " " + valueAt(selectedRow.cells(), 1);
            showTablePrintPreview(title, previewTable);
        });

        VBox content = new VBox(12,
                sectionCard("Available Reports", "Module-related report list", reportTable),
                selected,
                actionRow(loadPreview, printPreview),
                sectionCard("Report Preview", "Live popup preview for selected report", previewTable));
        content.setPadding(new Insets(8));

        reportTable.getSelectionModel().selectFirst();
        load.run();

        showLuxuryPopupWindow(
                moduleDisplayName(moduleId) + " Reports",
                "Preview and print reports for " + moduleDisplayName(moduleId),
                content,
                1100,
                820);
    }

    private List<ReportCatalogItem> relatedReportItems(ModuleId moduleId) {
        Set<String> categories = switch (moduleId) {
            case POS, SALES -> Set.of("Sales", "Cashier", "Finance");
            case PRODUCTS, PACKAGING_LABELS, CATEGORIES -> Set.of("Products", "Inventory", "Sales");
            case SUPPLIERS -> Set.of("Suppliers", "Purchases");
            case CUSTOMERS -> Set.of("Customers", "Sales");
            case PURCHASES -> Set.of("Purchases", "Suppliers");
            case STOCK -> Set.of("Inventory", "Products");
            case PRODUCTION, CONVERSIONS, CONVERSION_RULES -> Set.of("Production", "Inventory");
            case USERS, ACTIVITY_LOGS -> Set.of("Cashier", "Finance");
            case PETTY_CASH, FINANCIAL -> Set.of("Finance", "Cashier", "Returns");
            case RETURNS -> Set.of("Returns", "Finance");
            case MULTI_BRANCH, HARDWARE, BACKUP_RESTORE, SETTINGS, DASHBOARD, REPORTS -> Set.of("Finance");
        };

        List<ReportCatalogItem> all = reportCatalogItems();
        List<ReportCatalogItem> related = new ArrayList<>();
        for (ReportCatalogItem item : all) {
            if (categories.contains(item.category())) {
                related.add(item);
            }
        }
        return related;
    }

    private String moduleDisplayName(ModuleId moduleId) {
        return switch (moduleId) {
            case DASHBOARD -> "Dashboard";
            case POS -> "POS";
            case SALES -> "Sales";
            case PRODUCTS -> "Products";
            case PACKAGING_LABELS -> "Packaging Labels";
            case CATEGORIES -> "Categories";
            case SUPPLIERS -> "Suppliers";
            case CUSTOMERS -> "Customers";
            case PURCHASES -> "Purchases";
            case STOCK -> "Stock";
            case PRODUCTION -> "Production";
            case CONVERSION_RULES -> "Conversion Rules";
            case CONVERSIONS -> "Conversions";
            case USERS -> "Users";
            case REPORTS -> "Reports";
            case PETTY_CASH -> "Petty Cash";
            case SETTINGS -> "Settings";
            case FINANCIAL -> "Financial";
            case RETURNS -> "Returns";
            case MULTI_BRANCH -> "Multi Branch";
            case HARDWARE -> "Hardware";
            case ACTIVITY_LOGS -> "Activity Logs";
            case BACKUP_RESTORE -> "Backup & Restore";
        };
    }

    private ReportPreviewData previewDataForSource(String source) {
        String key = source == null ? "SUMMARY" : source.trim().toUpperCase();
        try {
            switch (key) {
                case "SALES": {
                    SalesHistoryFilter filter = new SalesHistoryFilter("", "ALL", null, null, "ALL", "ALL", "");
                    List<SalesHistoryRow> sales = moduleDataService.salesHistory(filter, 500, 0);
                    List<List<String>> rows = new ArrayList<>();
                    for (SalesHistoryRow row : sales) {
                        rows.add(List.of(
                                row.invoiceNo(),
                                row.saleDateTime(),
                                row.customerName(),
                                row.cashier(),
                                row.paymentMethod(),
                                row.totalAmount().setScale(2, RoundingMode.HALF_UP).toPlainString(),
                                row.discount().setScale(2, RoundingMode.HALF_UP).toPlainString(),
                                row.status()));
                    }
                    return new ReportPreviewData(
                            List.of("Invoice", "Date & Time", "Customer", "Cashier", "Payment", "Total", "Discount",
                                    "Status"),
                            rows);
                }
                case "PRODUCTS":
                    return new ReportPreviewData(
                            List.of("Code", "Name", "Category", "Unit", "Sell Price", "Cost", "Stock", "Status"),
                            moduleDataService.rowsFor(ModuleId.PRODUCTS, 1000).stream().map(row -> List.of(
                                    valueAt(row, 0), valueAt(row, 1), valueAt(row, 2), valueAt(row, 4),
                                    valueAt(row, 5), valueAt(row, 7), valueAt(row, 8), valueAt(row, 10))).toList());
                case "INVENTORY":
                    return new ReportPreviewData(
                            List.of("Product", "Category", "Current Stock", "Unit", "Min Stock", "Status"),
                            moduleDataService.stockOverviewRows("", "ALL", "ALL", 2000));
                case "STOCK_MOVEMENTS": {
                    List<List<String>> rows = new ArrayList<>();
                    for (List<String> row : moduleDataService.stockHistoryRows("", "ALL", 2000)) {
                        rows.add(List.of(
                                valueAt(row, 0), valueAt(row, 1), valueAt(row, 2), valueAt(row, 3), valueAt(row, 4),
                                valueAt(row, 5), valueAt(row, 6), valueAt(row, 7) + "-" + valueAt(row, 8),
                                valueAt(row, 9)));
                    }
                    return new ReportPreviewData(
                            List.of("Date", "Code", "Product", "Type", "Qty In", "Qty Out", "Balance", "Ref", "Reason"),
                            rows);
                }
                case "PURCHASES":
                    return new ReportPreviewData(
                            List.of("Purchase ID", "Supplier", "Date", "Total", "Payment Status"),
                            moduleDataService.purchaseRows(new PurchaseFilter("", "ALL", "ALL", null, null), 2000));
                case "CUSTOMERS":
                    return new ReportPreviewData(
                            List.of("Code", "Customer", "Phone", "Email", "Total Purchases", "Total Spent",
                                    "Last Purchase", "Status"),
                            moduleDataService.rowsFor(ModuleId.CUSTOMERS, 2000));
                case "SUPPLIERS":
                    return new ReportPreviewData(
                            List.of("Code", "Supplier", "Phone", "Email", "Purchase Total", "Status"),
                            moduleDataService.rowsFor(ModuleId.SUPPLIERS, 2000));
                case "CONVERSIONS": {
                    List<List<String>> rows = new ArrayList<>();
                    for (List<String> row : moduleDataService.rowsFor(ModuleId.CONVERSIONS, 2000)) {
                        rows.add(List.of(
                                valueAt(row, 0), valueAt(row, 1), valueAt(row, 2), valueAt(row, 3), valueAt(row, 4),
                                valueAt(row, 5), valueAt(row, 6),
                                valueAt(row, 7).isBlank() ? "POSTED" : valueAt(row, 7)));
                    }
                    return new ReportPreviewData(
                            List.of("Conversion No", "Date", "Bulk Product", "Retail Product", "Bulk Used",
                                    "Qty Produced", "User", "Status"),
                            rows);
                }
                case "RETURNS_SALES": {
                    List<List<String>> rows = new ArrayList<>();
                    for (Map<String, Object> rec : moduleDataService.salesReturns(null, null, "ALL", 2000)) {
                        rows.add(List.of(
                                Objects.toString(rec.get("returnNumber"), ""),
                                Objects.toString(rec.get("invoiceNo"), ""),
                                Objects.toString(rec.get("returnDate"), ""),
                                Objects.toString(rec.get("amount"), "0"),
                                Objects.toString(rec.get("reason"), ""),
                                Objects.toString(rec.get("status"), ""),
                                Objects.toString(rec.get("resolution"), ""),
                                Objects.toString(rec.get("refundAmount"), "0"),
                                Objects.toString(rec.get("creditAmount"), "0")));
                    }
                    return new ReportPreviewData(
                            List.of("Return No", "Invoice", "Date", "Amount", "Reason", "Status", "Resolution",
                                    "Refund", "Credit"),
                            rows);
                }
                case "RETURNS_PURCHASE": {
                    List<List<String>> rows = new ArrayList<>();
                    for (Map<String, Object> rec : moduleDataService.purchaseReturns("ALL", "ALL", 2000)) {
                        rows.add(List.of(
                                Objects.toString(rec.get("returnNumber"), ""),
                                Objects.toString(rec.get("purchaseNo"), ""),
                                Objects.toString(rec.get("supplier"), ""),
                                Objects.toString(rec.get("returnDate"), ""),
                                Objects.toString(rec.get("amount"), "0"),
                                Objects.toString(rec.get("status"), ""),
                                Objects.toString(rec.get("reason"), "")));
                    }
                    return new ReportPreviewData(
                            List.of("Return No", "Purchase", "Supplier", "Date", "Amount", "Status", "Reason"),
                            rows);
                }
                case "RETURNS_ANALYTICS": {
                    Map<String, String> metrics = moduleDataService.returnsAnalytics(null, null);
                    List<List<String>> rows = List.of(
                            List.of("Sales Returns Count", metrics.getOrDefault("salesCount", "0")),
                            List.of("Sales Return Amount", metrics.getOrDefault("salesAmount", "0")),
                            List.of("Sales Refund Amount", metrics.getOrDefault("refundAmount", "0")),
                            List.of("Purchase Returns Count", metrics.getOrDefault("purchaseCount", "0")),
                            List.of("Purchase Return Amount", metrics.getOrDefault("purchaseAmount", "0")),
                            List.of("Pending Returns", metrics.getOrDefault("pendingCount", "0")));
                    return new ReportPreviewData(List.of("Metric", "Value"), rows);
                }
                case "CASH_HISTORY": {
                    List<List<String>> rows = new ArrayList<>();
                    Long historyUser = currentUserId == null ? -1L : currentUserId;
                    for (Map<String, Object> rec : moduleDataService.getPettyCashHistory(historyUser, "ALL", 2000, 0)) {
                        rows.add(List.of(
                                Objects.toString(rec.get("id"), ""),
                                Objects.toString(rec.get("date"), ""),
                                Objects.toString(rec.get("opening"), "0"),
                                Objects.toString(rec.get("closing"), "-"),
                                Objects.toString(rec.get("status"), ""),
                                Objects.toString(rec.get("approvedBy"), "-"),
                                Objects.toString(rec.get("approvedAt"), "-")));
                    }
                    return new ReportPreviewData(
                            List.of("Register ID", "Date", "Opening", "Closing", "Status", "Approved By",
                                    "Approved At"),
                            rows);
                }
                case "CASH_PENDING_OPEN": {
                    List<List<String>> rows = new ArrayList<>();
                    for (Map<String, Object> rec : moduleDataService.getPendingPettyCashRequests(2000)) {
                        rows.add(List.of(
                                Objects.toString(rec.get("id"), ""),
                                Objects.toString(rec.get("cashierName"), ""),
                                Objects.toString(rec.get("amount"), "0"),
                                Objects.toString(rec.get("createdAt"), ""),
                                Objects.toString(rec.get("notes"), "")));
                    }
                    return new ReportPreviewData(
                            List.of("Request ID", "Cashier", "Amount", "Created At", "Notes"),
                            rows);
                }
                case "CASH_PENDING_CLOSE": {
                    List<List<String>> rows = new ArrayList<>();
                    for (Map<String, Object> rec : moduleDataService.getPendingCloseRegisterRequests(2000)) {
                        rows.add(List.of(
                                Objects.toString(rec.get("id"), ""),
                                Objects.toString(rec.get("cashierName"), ""),
                                Objects.toString(rec.get("opening"), "0"),
                                Objects.toString(rec.get("closing"), "0"),
                                Objects.toString(rec.get("expected"), "0"),
                                Objects.toString(rec.get("difference"), "0"),
                                Objects.toString(rec.get("closeTime"), ""),
                                Objects.toString(rec.get("notes"), "")));
                    }
                    return new ReportPreviewData(
                            List.of("Request ID", "Cashier", "Opening", "Closing", "Expected", "Difference",
                                    "Close Time", "Notes"),
                            rows);
                }
                default: {
                    SalesHistoryFilter filter = new SalesHistoryFilter("", "ALL", null, null, "ALL", "ALL", "");
                    SalesDailySummary summary = moduleDataService.salesSummary(filter);
                    List<List<String>> rows = List.of(
                            List.of("Total Sales",
                                    summary.totalSales().setScale(2, RoundingMode.HALF_UP).toPlainString()),
                            List.of("Total Orders", String.valueOf(summary.totalTransactions())),
                            List.of("Estimated Profit",
                                    currentUserAdmin
                                            ? summary.estimatedProfit().setScale(2, RoundingMode.HALF_UP)
                                                    .toPlainString()
                                            : "Restricted"));
                    return new ReportPreviewData(List.of("Metric", "Value"), rows);
                }
            }
        } catch (Exception ex) {
            return new ReportPreviewData(
                    List.of("Message", "Detail"),
                    List.of(List.of("Unable to load report preview",
                            Objects.toString(ex.getMessage(), "Unknown error"))));
        }
    }

    private void configureTableColumns(TableView<RowData> table, List<String> columns) {
        table.getColumns().clear();
        for (int i = 0; i < columns.size(); i++) {
            int index = i;
            TableColumn<RowData, String> col = new TableColumn<>(columns.get(i));
            col.setCellValueFactory(data -> {
                List<String> cells = data.getValue().cells();
                String value = index < cells.size() ? cells.get(index) : "";
                return new SimpleStringProperty(value);
            });
            table.getColumns().add(col);
        }
    }

    private Node dashboardPage() {
        DashboardMetrics metrics = moduleDataService.dashboardMetrics();
        VBox root = pageRoot("Dashboard", "Premium smart POS analytics with live operational visibility");

        HBox summaryRow = new HBox(16);
        summaryRow.getStyleClass().add("dashboard-summary-row");

        if (hasPermissionCode("sales:view")) {
            VBox revenueToday = summaryCard("Revenue Today", formatMoney(parseAmount(metrics.salesToday())),
                    "Open sales history", "summary-revenue", "RT");
            wireDashboardCardNavigation(revenueToday, ModuleId.SALES);
            summaryRow.getChildren().add(revenueToday);
        }

        if (hasPermissionCode("reports:view")) {
            VBox revenueWeek = summaryCard("Revenue This Week", formatMoney(parseAmount(metrics.salesWeek())),
                    "Open reports", "summary-week", "WK");
            wireDashboardCardNavigation(revenueWeek, ModuleId.REPORTS);
            summaryRow.getChildren().add(revenueWeek);
        }

        if (hasPermissionCode("stock:view")) {
            VBox lowStock = summaryCard("Low Stock Alerts", metrics.lowStockItems(), "Open stock module",
                    "summary-alert",
                    "LS");
            wireDashboardCardNavigation(lowStock, ModuleId.STOCK);
            summaryRow.getChildren().add(lowStock);
        }

        if (hasPermissionCode("products:view")) {
            VBox activeProducts = summaryCard("Active Products", metrics.activeProducts(), "Open product module",
                    "summary-asset", "AP");
            wireDashboardCardNavigation(activeProducts, ModuleId.PRODUCTS);
            summaryRow.getChildren().add(activeProducts);
        }

        Button refreshDashboard = new Button("Refresh");
        refreshDashboard.getStyleClass().add("primary-button");
        refreshDashboard.setOnAction(event -> navigateModule(ModuleId.DASHBOARD));

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);
        HBox topActions = new HBox(10, topSpacer, refreshDashboard);
        topActions.getStyleClass().add("module-actions");

        HBox chartsRow = new HBox(16);
        if (hasPermissionCode("reports:view") || hasPermissionCode("sales:view")) {
            chartsRow.getChildren().add(
                    chartCard("Monthly Sales Overview", "Income vs expenses (last six months)",
                            monthlyComparisonChart()));
            chartsRow.getChildren().add(
                    chartCard("Sales Momentum", "7-day revenue momentum", lineChart()));
        }
        chartsRow.getStyleClass().add("dashboard-grid");

        HBox analyticsRow = new HBox(16);
        if (hasPermissionCode("products:view") || hasPermissionCode("sales:view")) {
            analyticsRow.getChildren().add(
                    tableCard("Top Selling Products", "Revenue leaders in your store", topSellingProductsTable()));
            analyticsRow.getChildren().add(donutPanel());
        }
        analyticsRow.getStyleClass().add("dashboard-grid");

        root.getChildren().addAll(topActions, summaryRow, chartsRow, analyticsRow);
        return scrollable(root);
    }

    private Node posPage() {
        VBox root = pageRoot("POS Billing", "Fast counter billing for a retail store");

        BillingCart cart = new BillingCart();
        String[] selectedPaymentMethod = { "CASH" };
        final List<ProductLookup>[] latestSearchResults = new List[] { List.of() };

        Button fullscreenToggle = new Button();
        fullscreenToggle.getStyleClass().add("primary-button");
        Runnable refreshFullscreenLabel = () -> {
            boolean full = isPosFullscreen != null && Boolean.TRUE.equals(isPosFullscreen.get());
            fullscreenToggle.setText(full ? "Exit Full-Screen" : "Maximize / Full-Screen");
        };
        refreshFullscreenLabel.run();
        fullscreenToggle.setOnAction(event -> {
            boolean current = isPosFullscreen != null && Boolean.TRUE.equals(isPosFullscreen.get());
            if (onPosFullscreenToggle != null) {
                onPosFullscreenToggle.accept(!current);
            }
            refreshFullscreenLabel.run();
        });

        Region posTopSpacer = new Region();
        HBox.setHgrow(posTopSpacer, Priority.ALWAYS);
        HBox posTopActions = new HBox(10, posTopSpacer, fullscreenToggle);
        posTopActions.getStyleClass().add("module-actions");

        TextField search = new TextField();
        search.setPromptText("Barcode / product search (Enter to add first)");
        search.getStyleClass().addAll("search-field", "billing-search");
        search.setStyle("-fx-font-size: 16px; -fx-padding: 12 14;");

        HBox quickFilters = new HBox(8,
                filterChip("All"),
                filterChip("Essentials"),
                filterChip("Personal Care"),
                filterChip("Home Needs"),
                filterChip("Stationery"));
        quickFilters.getStyleClass().add("billing-filters");

        VBox catalogContent = new VBox(14);

        ScrollPane catalogScroll = new ScrollPane(catalogContent);
        catalogScroll.getStyleClass().add("billing-catalog-scroll");
        catalogScroll.setFitToWidth(true);
        catalogScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        catalogScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        VBox leftPanel = new VBox(10, search, quickFilters, catalogScroll);
        leftPanel.getStyleClass().add("billing-left");
        VBox.setVgrow(catalogScroll, Priority.ALWAYS);

        Label orderTitle = new Label("Current Order");
        orderTitle.getStyleClass().add("order-title");

        Label orderNo = new Label("Order Preview");
        orderNo.getStyleClass().add("order-meta");

        VBox orderList = new VBox(8);
        orderList.getStyleClass().add("order-list");

        TextField discountField = new TextField("0.00");
        discountField.setPromptText("Discount");

        Label subtotalValue = new Label("$0.00");
        Label discountValue = new Label("$0.00");
        Label taxValue = new Label("$0.00");
        Label totalValue = new Label("$0.00");

        Runnable[] refreshTotals = new Runnable[1];
        Runnable[] refreshCart = new Runnable[1];
        Runnable[] refreshCatalog = new Runnable[1];
        Runnable[] refreshChange = new Runnable[1];

        refreshTotals[0] = () -> {
            BigDecimal discountAmount = parseAmount(discountField.getText());
            cart.applyDiscount(discountAmount);
            subtotalValue.setText(formatMoney(cart.subtotal()));
            discountValue.setText(formatMoney(cart.discountTotal()));
            taxValue.setText(formatMoney(BigDecimal.ZERO));
            totalValue.setText(formatMoney(cart.grandTotal(BigDecimal.ZERO)));
            if (refreshChange[0] != null) {
                refreshChange[0].run();
            }
        };

        refreshCart[0] = () -> {
            List<HBox> rows = new ArrayList<>();
            for (BillingCart.BillingCartItem item : cart.items()) {
                rows.add(orderRow(item, cart, refreshCart[0], refreshTotals[0]));
            }
            orderList.getChildren().setAll(rows);
            refreshTotals[0].run();
            orderNo.setText(cart.items().isEmpty() ? "Order Preview" : "Items: " + cart.items().size());
        };

        refreshCatalog[0] = () -> {
            List<ProductLookup> results = moduleDataService.searchProducts(search.getText(), 120);
            latestSearchResults[0] = results;
            Map<String, List<ProductTile>> grouped = new LinkedHashMap<>();
            for (ProductLookup product : results) {
                ProductTile tile = new ProductTile(
                        product.productId(),
                        product.productCode(),
                        product.barcode(),
                        product.name(),
                        product.categoryName(),
                        product.productType(),
                        product.unit(),
                        product.sellingPrice(),
                        product.currentStock());
                grouped.computeIfAbsent(tile.categoryName(), key -> new ArrayList<>()).add(tile);
            }

            List<VBox> sections = new ArrayList<>();
            if (grouped.isEmpty()) {
                Label empty = new Label("No products found.");
                empty.getStyleClass().add("hint");
                sections.add(new VBox(empty));
            } else {
                for (Map.Entry<String, List<ProductTile>> entry : grouped.entrySet()) {
                    sections.add(catalogSection(entry.getKey(), entry.getValue(), product -> {
                        cart.addItem(product.toLookup(), BigDecimal.ONE);
                        refreshCart[0].run();
                    }));
                }
            }
            catalogContent.getChildren().setAll(sections);
        };

        Runnable addFirstSearchResult = () -> {
            if (latestSearchResults[0].isEmpty()) {
                return;
            }
            ProductLookup p = latestSearchResults[0].get(0);
            cart.addItem(p, BigDecimal.ONE);
            refreshCart[0].run();
            search.selectAll();
        };

        search.textProperty().addListener((observable, oldValue, newValue) -> refreshCatalog[0].run());
        search.setOnAction(event -> addFirstSearchResult.run());
        discountField.textProperty().addListener((observable, oldValue, newValue) -> refreshTotals[0].run());

        for (int i = 0; i < quickFilters.getChildren().size(); i++) {
            Button button = (Button) quickFilters.getChildren().get(i);
            button.setOnAction(event -> {
                if ("All".equalsIgnoreCase(button.getText())) {
                    search.clear();
                } else {
                    search.setText(button.getText());
                }
            });
        }

        refreshCatalog[0].run();
        refreshCart[0].run();

        VBox totals = new VBox(8,
                totalRow("Subtotal", subtotalValue),
                totalRow("Discount", discountValue),
                totalRow("Tax", taxValue),
                totalRow("Total", totalValue));
        totals.getStyleClass().add("billing-totals");

        HBox discountBox = new HBox(10, new Label("Discount"), discountField);
        discountBox.getStyleClass().add("module-actions");
        HBox.setHgrow(discountField, Priority.ALWAYS);

        // ============================================================
        // CUSTOMER LOOKUP SECTION - Link sale to customer by phone
        // ============================================================
        Label customerLabel = new Label("Customer");
        customerLabel.getStyleClass().add("order-meta");

        TextField customerPhoneField = new TextField();
        customerPhoneField.setPromptText("Search customer by phone number");
        customerPhoneField.getStyleClass().add("search-field");
        customerPhoneField.setStyle("-fx-font-size: 14px; -fx-padding: 10 12;");

        Label customerDisplay = new Label("No customer selected");
        customerDisplay.getStyleClass().add("hint");
        customerDisplay.setStyle("-fx-text-fill: #999; -fx-font-size: 13px;");

        Long[] selectedCustomerId = { null };

        Button searchCustomer = new Button("Search");
        searchCustomer.getStyleClass().add("primary-button");
        searchCustomer.setPrefWidth(80);
        searchCustomer.setOnAction(event -> {
            String phone = customerPhoneField.getText().trim();
            if (phone.isEmpty()) {
                customerDisplay.setText("No customer selected");
                customerDisplay.setStyle("-fx-text-fill: #999; -fx-font-size: 13px;");
                selectedCustomerId[0] = null;
                return;
            }

            try {
                // Search for customer by phone
                var customerResult = moduleDataService.findCustomerByPhone(phone);
                if (customerResult.isPresent()) {
                    CustomerLookupResult result = customerResult.get();
                    selectedCustomerId[0] = result.customerId();
                    String displayText = "✓ " + result.customerName() + " | Phone: " + result.phone();
                    customerDisplay.setText(displayText);
                    customerDisplay.setStyle("-fx-text-fill: #4CAF50; -fx-font-size: 13px; -fx-font-weight: bold;");
                } else {
                    customerDisplay.setText("✗ No customer found with phone: " + phone);
                    customerDisplay.setStyle("-fx-text-fill: #f44336; -fx-font-size: 13px;");
                    selectedCustomerId[0] = null;
                }
            } catch (Exception ex) {
                customerDisplay.setText("✗ Error: " + ex.getMessage());
                customerDisplay.setStyle("-fx-text-fill: #f44336; -fx-font-size: 13px;");
                selectedCustomerId[0] = null;
            }
        });

        Button clearCustomer = new Button("Clear");
        clearCustomer.setPrefWidth(70);
        clearCustomer.setOnAction(event -> {
            customerPhoneField.clear();
            customerDisplay.setText("No customer selected");
            customerDisplay.setStyle("-fx-text-fill: #999; -fx-font-size: 13px;");
            selectedCustomerId[0] = null;
        });

        HBox customerSearch = new HBox(8, customerPhoneField, searchCustomer, clearCustomer);
        HBox.setHgrow(customerPhoneField, Priority.ALWAYS);
        customerSearch.getStyleClass().add("billing-filters");

        VBox customerSection = new VBox(6, customerLabel, customerSearch, customerDisplay);
        customerSection.getStyleClass().add("module-actions");
        customerSection.setStyle("-fx-padding: 12; -fx-border-color: #e0e0e0; -fx-border-radius: 4;");

        Label payLabel = new Label("Payment Method");
        payLabel.getStyleClass().add("order-meta");

        Button cashButton = paymentButton("Cash", true);
        Button cardButton = paymentButton("Card", false);
        Button walletButton = paymentButton("E-Wallet", false);
        HBox payment = new HBox(8, cashButton, cardButton, walletButton);
        payment.getStyleClass().add("payment-row");

        // Amount given / change display (visible for cash payments)

        TextField amountGivenField = new TextField("0.00");
        amountGivenField.setPromptText("Amount Given");
        amountGivenField.getStyleClass().addAll("search-field");
        amountGivenField.setPrefWidth(140);

        Label changeLabel = new Label("Change");
        changeLabel.getStyleClass().add("order-meta");
        Label changeValue = new Label(formatMoney(BigDecimal.ZERO));
        changeValue.setStyle("-fx-font-size: 16px; -fx-font-weight: 800;");

        HBox amountRow = new HBox(8, new Label("Given"), amountGivenField, new Region(), changeLabel, changeValue);
        HBox.setHgrow(amountRow.getChildren().get(2), Priority.ALWAYS);
        amountRow.getStyleClass().add("module-actions");

        // Update change when amount given or totals change
        refreshChange[0] = () -> {
            BigDecimal given = parseAmount(amountGivenField.getText());
            BigDecimal total = cart.grandTotal(BigDecimal.ZERO);
            BigDecimal change = given.subtract(total).setScale(2, RoundingMode.HALF_UP);
            changeValue.setText(formatMoney(change));
            if (change.compareTo(BigDecimal.ZERO) >= 0) {
                changeValue.setStyle("-fx-text-fill: #4CAF50; -fx-font-size: 16px; -fx-font-weight: 800;");
            } else {
                changeValue.setStyle("-fx-text-fill: #f44336; -fx-font-size: 16px; -fx-font-weight: 800;");
            }
        };

        cashButton.setOnAction(event -> {
            selectedPaymentMethod[0] = "CASH";
            amountRow.setVisible(true);
            amountRow.setManaged(true);
            refreshChange[0].run();
        });
        cardButton.setOnAction(event -> {
            selectedPaymentMethod[0] = "CARD";
            amountRow.setVisible(false);
            amountRow.setManaged(false);
            amountGivenField.setText(cart.grandTotal(BigDecimal.ZERO).toPlainString());
        });
        walletButton.setOnAction(event -> {
            selectedPaymentMethod[0] = "E-WALLET";
            amountRow.setVisible(false);
            amountRow.setManaged(false);
            amountGivenField.setText(cart.grandTotal(BigDecimal.ZERO).toPlainString());
        });

        Button placeOrder = new Button("Place Order");
        placeOrder.getStyleClass().addAll("primary-button", "place-order-btn");
        placeOrder.setMaxWidth(Double.MAX_VALUE);
        placeOrder.setStyle("-fx-font-size: 16px; -fx-font-weight: 800; -fx-padding: 12 14;");

        Button previewBill = new Button("Preview Bill");
        previewBill.setMaxWidth(Double.MAX_VALUE);
        previewBill.setStyle("-fx-font-size: 15px; -fx-padding: 11 14;");
        previewBill.setOnAction(event -> {
            if (cart.items().isEmpty()) {
                error("No Items", "Add items to cart to preview bill.");
                return;
            }
            BigDecimal amountGivenVal = parseAmount(amountGivenField.getText());
            BigDecimal changeVal = amountGivenVal.subtract(cart.grandTotal(BigDecimal.ZERO)).setScale(2,
                    RoundingMode.HALF_UP);
            showReceiptPreview(
                    "DRAFT",
                    new ArrayList<>(cart.items()),
                    cart.subtotal(),
                    cart.discountTotal(),
                    BigDecimal.ZERO,
                    cart.grandTotal(BigDecimal.ZERO),
                    selectedPaymentMethod[0],
                    amountGivenVal,
                    changeVal);
        });

        placeOrder.setOnAction(event -> {
            try {
                List<BillingCart.BillingCartItem> receiptItems = new ArrayList<>(cart.items());
                CheckoutResult result = moduleActionService.checkout(cart, selectedPaymentMethod[0],
                        selectedCustomerId[0],
                        currentUserId, cart.discountTotal());
                BigDecimal amountGivenVal = parseAmount(amountGivenField.getText());
                BigDecimal changeVal = amountGivenVal.subtract(result.grandTotal()).setScale(2, RoundingMode.HALF_UP);
                showReceiptPreview(
                        result.invoiceNo(),
                        receiptItems,
                        result.subtotal(),
                        result.discountTotal(),
                        result.taxTotal(),
                        result.grandTotal(),
                        selectedPaymentMethod[0],
                        amountGivenVal,
                        changeVal);

                // Display customer info if linked
                String successMsg = "Invoice " + result.invoiceNo() + " saved successfully.";
                if (selectedCustomerId[0] != null) {
                    successMsg += " (Customer: " + customerDisplay.getText() + ")";
                }
                info("Success", successMsg);

                cart.clear();
                discountField.setText("0.00");
                customerPhoneField.clear();
                customerDisplay.setText("No customer selected");
                customerDisplay.setStyle("-fx-text-fill: #999; -fx-font-size: 13px;");
                selectedCustomerId[0] = null;
                refreshCart[0].run();
                refreshCatalog[0].run();
            } catch (RuntimeException ex) {
                error("Checkout Failed", ex.getMessage());
            }
        });

        amountGivenField.textProperty().addListener((obs, oldV, newV) -> refreshChange[0].run());
        // initialize change display
        refreshChange[0].run();

        HBox billActions = new HBox(8, previewBill, placeOrder);
        HBox.setHgrow(previewBill, Priority.ALWAYS);
        HBox.setHgrow(placeOrder, Priority.ALWAYS);

        Runnable clearOrder = () -> {
            if (cart.items().isEmpty()) {
                return;
            }
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Cancel Order");
            confirm.setHeaderText("Clear current billing cart?");
            confirm.setContentText("This will remove all items in the current order.");
            Optional<ButtonType> ok = confirm.showAndWait();
            if (ok.isEmpty() || ok.get() != ButtonType.OK) {
                return;
            }
            cart.clear();
            discountField.setText("0.00");
            refreshCart[0].run();
        };

        EventHandler<KeyEvent> shortcuts = event -> {
            if (event.getCode() == KeyCode.F2) {
                placeOrder.fire();
                event.consume();
                return;
            }
            if (event.getCode() == KeyCode.ESCAPE) {
                clearOrder.run();
                if (isPosFullscreen != null && Boolean.TRUE.equals(isPosFullscreen.get())
                        && onPosFullscreenToggle != null) {
                    onPosFullscreenToggle.accept(false);
                    refreshFullscreenLabel.run();
                }
                event.consume();
            }
        };
        root.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (oldScene != null) {
                oldScene.removeEventFilter(KeyEvent.KEY_PRESSED, shortcuts);
            }
            if (newScene != null) {
                newScene.addEventFilter(KeyEvent.KEY_PRESSED, shortcuts);
            }
        });

        VBox rightPanel = new VBox(12, orderTitle, orderNo, orderList, discountBox, totals, customerSection, payLabel,
                payment,
                amountRow, billActions);
        rightPanel.getStyleClass().add("billing-right");
        rightPanel.setMinWidth(380);
        rightPanel.setPrefWidth(380);

        ScrollPane rightScroll = new ScrollPane(rightPanel);
        rightScroll.getStyleClass().add("billing-right-scroll");
        rightScroll.setFitToWidth(true);
        rightScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        rightScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        rightScroll.setMinWidth(380);
        rightScroll.setPrefWidth(380);

        HBox shell = new HBox(14, leftPanel, rightScroll);
        shell.getStyleClass().add("billing-shell");
        HBox.setHgrow(leftPanel, Priority.ALWAYS);

        root.getChildren().addAll(posTopActions, shell);
        VBox.setVgrow(shell, Priority.ALWAYS);
        return root;
    }

    private Node salesHistoryPage() {
        VBox root = pageRoot("Sales History", "Track completed sales, refunds, and invoice details");

        Map<String, Object> todayShift = moduleDataService.getTodaysPettyCash(currentUserId);
        String shiftStatus = todayShift == null ? "" : Objects.toString(todayShift.get("status"), "");

        if (currentUserCashier && todayShift != null) {
            if ("approved_open".equalsIgnoreCase(shiftStatus)) {
                TextField closing = new TextField();
                closing.setPromptText("Closing cash amount");

                TextArea closeNotes = new TextArea();
                closeNotes.setPromptText("Notes (optional)");
                closeNotes.setPrefRowCount(3);

                Button requestCloseApproval = new Button("Apply Shift End Approval");
                requestCloseApproval.getStyleClass().add("danger-button");
                requestCloseApproval.setOnAction(event -> {
                    try {
                        BigDecimal closeAmt = new BigDecimal(closing.getText().trim());
                        moduleActionService.requestCloseRegister(currentUserId, closeAmt, closeNotes.getText());
                        info("Submitted", "Waiting for approval to close shift.");
                        navigateModule(ModuleId.SALES);
                    } catch (Exception ex) {
                        error("Request Failed", ex.getMessage());
                    }
                });

                GridPane closeGrid = formGrid();
                addFormRow(closeGrid, 0, "Closing Amount", closing);
                addFormRow(closeGrid, 1, "Notes", closeNotes);

                root.getChildren().add(sectionCard("Shift End Approval",
                        "Submit close approval here before logout", closeGrid, requestCloseApproval));
            } else if ("pending_close".equalsIgnoreCase(shiftStatus)) {
                Label waiting = new Label("Close approval is pending. You can logout after approval.");
                VBox details = new VBox(6,
                        new Label("Close Amount: "
                                + formatMoney(
                                        parseMoneyOrZero(Objects.toString(todayShift.get("closingAmount"), "0")))),
                        new Label("Expected: "
                                + formatMoney(
                                        parseMoneyOrZero(Objects.toString(todayShift.get("expectedAmount"), "0")))),
                        new Label("Difference: "
                                + formatMoney(parseMoneyOrZero(Objects.toString(todayShift.get("difference"), "0")))));
                root.getChildren().add(sectionCard("Shift End Approval",
                        "Approval request already submitted", waiting, details));
            } else if ("approved_close".equalsIgnoreCase(shiftStatus)) {
                root.getChildren().add(sectionCard("Shift End Approval",
                        "Approved. You can now logout safely",
                        new Label("Shift close approved by authorized user.")));
            }
        }

        TextField search = new TextField();
        search.setPromptText("Search invoice/customer");
        search.getStyleClass().add("search-field");

        ComboBox<String> dateRange = new ComboBox<>(
                FXCollections.observableArrayList("ALL", "TODAY", "YESTERDAY", "THIS_MONTH", "CUSTOM"));
        dateRange.setValue("ALL");

        TextField fromDate = new TextField();
        fromDate.setPromptText("From yyyy-MM-dd");
        fromDate.setDisable(true);

        TextField toDate = new TextField();
        toDate.setPromptText("To yyyy-MM-dd");
        toDate.setDisable(true);

        ComboBox<String> paymentMethod = new ComboBox<>(
                FXCollections.observableArrayList("ALL", "CASH", "CARD", "ONLINE", "E-WALLET"));
        paymentMethod.setValue("ALL");

        ComboBox<String> status = new ComboBox<>(
                FXCollections.observableArrayList("ALL", "COMPLETED", "REFUNDED", "CANCELLED"));
        status.setValue("ALL");

        TextField cashier = new TextField();
        cashier.setPromptText("Cashier");

        Button apply = new Button("Apply Filters");
        apply.getStyleClass().add("primary-button");
        Button reset = new Button("Reset");

        HBox filterRow = new HBox(10, search, dateRange, fromDate, toDate, paymentMethod, status, cashier, apply,
                reset);
        filterRow.getStyleClass().add("module-actions");
        HBox.setHgrow(search, Priority.ALWAYS);

        TableView<SalesHistoryTableRow> table = salesHistoryTable();

        Label pageInfo = new Label("Page 1");
        Button prev = new Button("Prev");
        Button next = new Button("Next");
        prev.setDisable(true);
        next.setDisable(true);

        Button view = new Button("View");
        Button print = new Button("Print");
        Button refund = new Button("Refund");
        Button exportCsv = new Button("Export CSV");

        HBox actions = new HBox(10, view, print, refund, exportCsv, new Region(), prev, next, pageInfo);
        HBox.setHgrow(actions.getChildren().get(4), Priority.ALWAYS);
        actions.getStyleClass().add("module-actions");

        Label totalSales = new Label("Total Sales: " + formatMoney(BigDecimal.ZERO));
        Label totalTx = new Label("Transactions: 0");
        Label totalDiscount = new Label("Discounts: " + formatMoney(BigDecimal.ZERO));
        Label estProfit = new Label("Est. Profit: " + formatMoney(BigDecimal.ZERO));
        HBox summary = new HBox(16, totalSales, totalTx, totalDiscount, estProfit);
        summary.getStyleClass().add("module-actions");

        final int pageSize = 25;
        final int[] currentPage = { 0 };
        final long[] totalRecords = { 0 };
        final List<SalesHistoryRow>[] loadedRows = new List[] { List.of() };

        Runnable refresh = () -> {
            SalesHistoryFilter filter = buildSalesFilter(search, dateRange, fromDate, toDate, paymentMethod, status,
                    cashier);
            totalRecords[0] = moduleDataService.salesHistoryCount(filter);
            loadedRows[0] = moduleDataService.salesHistory(filter, pageSize, currentPage[0] * pageSize);

            List<SalesHistoryTableRow> mapped = new ArrayList<>();
            for (SalesHistoryRow row : loadedRows[0]) {
                mapped.add(new SalesHistoryTableRow(
                        row.saleId(),
                        row.invoiceNo(),
                        row.saleDateTime(),
                        row.customerName(),
                        formatMoney(row.totalAmount()),
                        row.paymentMethod(),
                        formatMoney(row.discount()),
                        row.status(),
                        row.cashier()));
            }
            table.setItems(FXCollections.observableArrayList(mapped));

            long pageCount = (long) Math.ceil((double) totalRecords[0] / pageSize);
            if (pageCount == 0) {
                pageCount = 1;
            }
            pageInfo.setText("Page " + (currentPage[0] + 1) + " / " + pageCount + " (" + totalRecords[0] + " records)");
            prev.setDisable(currentPage[0] <= 0);
            next.setDisable((currentPage[0] + 1L) * pageSize >= totalRecords[0]);

            SalesDailySummary salesSummary = moduleDataService.salesSummary(filter);
            totalSales.setText("Total Sales: " + formatMoney(salesSummary.totalSales()));
            totalTx.setText("Transactions: " + salesSummary.totalTransactions());
            totalDiscount.setText("Discounts: " + formatMoney(salesSummary.totalDiscount()));
            estProfit.setText("Est. Profit: " + formatMoney(salesSummary.estimatedProfit()));
        };

        dateRange.valueProperty().addListener((obs, oldVal, newVal) -> {
            boolean custom = "CUSTOM".equalsIgnoreCase(newVal);
            fromDate.setDisable(!custom);
            toDate.setDisable(!custom);
            if (!custom) {
                fromDate.clear();
                toDate.clear();
            }
        });

        apply.setOnAction(e -> {
            currentPage[0] = 0;
            refresh.run();
        });

        reset.setOnAction(e -> {
            search.clear();
            dateRange.setValue("ALL");
            fromDate.clear();
            toDate.clear();
            paymentMethod.setValue("ALL");
            status.setValue("ALL");
            cashier.clear();
            currentPage[0] = 0;
            refresh.run();
        });

        prev.setOnAction(e -> {
            if (currentPage[0] > 0) {
                currentPage[0]--;
                refresh.run();
            }
        });

        next.setOnAction(e -> {
            if ((currentPage[0] + 1L) * pageSize < totalRecords[0]) {
                currentPage[0]++;
                refresh.run();
            }
        });

        view.setOnAction(e -> openSaleDetails(table, false));
        print.setOnAction(e -> openSaleDetails(table, true));

        refund.setOnAction(e -> {
            SalesHistoryTableRow selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                error("Selection Required", "Select a sale record first.");
                return;
            }
            if ("REFUNDED".equalsIgnoreCase(selected.status())) {
                error("Refund Not Allowed", "Sale already refunded.");
                return;
            }

            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Confirm Refund");
            confirm.setHeaderText("Refund invoice " + selected.invoiceNo() + "?");
            Optional<ButtonType> result = confirm.showAndWait();
            if (result.isEmpty() || result.get() != ButtonType.OK) {
                return;
            }

            try {
                moduleActionService.refundSale(selected.invoiceNo(), currentUserId);
                info("Refund Completed", "Refund saved and stock restored.");
                refresh.run();
            } catch (RuntimeException ex) {
                error("Refund Failed", ex.getMessage());
            }
        });

        exportCsv.setOnAction(e -> {
            try {
                SalesHistoryFilter filter = buildSalesFilter(search, dateRange, fromDate, toDate, paymentMethod, status,
                        cashier);
                List<SalesHistoryRow> exportRows = moduleDataService.salesHistory(filter, 5000, 0);
                Path exportDir = Path.of("exports");
                Files.createDirectories(exportDir);
                String fileName = "sales-history-"
                        + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".csv";
                Path filePath = exportDir.resolve(fileName);

                StringBuilder csv = new StringBuilder();
                csv.append("Invoice,DateTime,Customer,Total,PaymentMethod,Discount,Status,Cashier\n");
                for (SalesHistoryRow row : exportRows) {
                    csv.append(csvCell(row.invoiceNo())).append(',')
                            .append(csvCell(row.saleDateTime())).append(',')
                            .append(csvCell(row.customerName())).append(',')
                            .append(csvCell(row.totalAmount().toPlainString())).append(',')
                            .append(csvCell(row.paymentMethod())).append(',')
                            .append(csvCell(row.discount().toPlainString())).append(',')
                            .append(csvCell(row.status())).append(',')
                            .append(csvCell(row.cashier())).append('\n');
                }

                Files.writeString(filePath, csv.toString());
                info("Export Complete", "CSV exported to: " + filePath.toAbsolutePath());
            } catch (Exception ex) {
                error("Export Failed", ex.getMessage());
            }
        });

        refresh.run();

        VBox card = sectionCard("Sales Ledger", "Search, review, refund, and export transactions", filterRow, summary,
                table, actions);
        root.getChildren().add(card);
        return scrollable(root);
    }

    private Button filterChip(String text) {
        Button chip = new Button(text);
        chip.getStyleClass().add("filter-chip");
        return chip;
    }

    private VBox catalogSection(String title, List<ProductTile> products, Consumer<ProductTile> onAdd) {
        Label heading = new Label(title);
        heading.getStyleClass().add("billing-category-title");

        FlowPane flow = new FlowPane();
        flow.setHgap(8);
        flow.setVgap(8);
        flow.setPrefWrapLength(620);
        for (ProductTile product : products) {
            flow.getChildren().add(productCard(product, onAdd));
        }

        return new VBox(8, heading, flow);
    }

    private VBox productCard(ProductTile product, Consumer<ProductTile> onAdd) {
        Label thumbnail = new Label(shortCode(product.name()));
        thumbnail.getStyleClass().add("product-thumb");

        Label name = new Label(product.name());
        name.getStyleClass().add("product-name");

        Label meta = new Label(product.productCode() + "  |  " + formatMoney(product.price()));
        meta.getStyleClass().add("product-meta");

        VBox card = new VBox(6, thumbnail, name, meta);
        card.getStyleClass().add("product-tile");
        card.setPrefWidth(120);
        card.setOnMouseClicked(event -> onAdd.accept(product));
        return card;
    }

    private HBox orderRow(BillingCart.BillingCartItem item, BillingCart cart, Runnable refreshCart,
            Runnable refreshTotals) {
        Label name = new Label(item.name());
        name.getStyleClass().add("order-item-name");
        name.setWrapText(true);
        name.setMaxWidth(170);

        String unitLabel = getQuantityUnit(item.productType());
        Label meta = new Label(
                formatMoney(item.unitPrice()) + "  x" + formatQuantity(item.quantity()) + " " + unitLabel);
        meta.getStyleClass().add("order-item-meta");

        Label amount = new Label(formatMoney(item.lineTotal()));
        amount.getStyleClass().add("order-item-price");
        amount.setMinWidth(110);
        amount.setMaxWidth(110);
        amount.setAlignment(Pos.CENTER_RIGHT);

        VBox left = new VBox(2, name, meta);

        Button minus = new Button("-");
        Button plus = new Button("+");
        Button remove = new Button("Remove");
        TextField qtyField = new TextField(formatQuantity(item.quantity()));
        minus.getStyleClass().add("cart-qty-btn");
        plus.getStyleClass().add("cart-qty-btn");
        remove.getStyleClass().add("cart-remove-btn");
        qtyField.getStyleClass().add("cart-qty-input");
        qtyField.setPromptText(unitLabel);

        minus.setOnAction(event -> {
            BigDecimal next = item.quantity().subtract(BigDecimal.ONE);
            if (next.compareTo(BigDecimal.ZERO) <= 0) {
                cart.removeItem(item.productId());
            } else {
                cart.updateQuantity(item.productId(), next);
            }
            refreshCart.run();
            refreshTotals.run();
        });

        plus.setOnAction(event -> {
            cart.updateQuantity(item.productId(), item.quantity().add(BigDecimal.ONE));
            refreshCart.run();
            refreshTotals.run();
        });

        remove.setOnAction(event -> {
            cart.removeItem(item.productId());
            refreshCart.run();
            refreshTotals.run();
        });

        qtyField.setOnAction(event -> {
            applyTypedQuantity(qtyField.getText(), item, cart, refreshCart, refreshTotals);
        });

        qtyField.focusedProperty().addListener((observable, oldValue, focused) -> {
            if (!focused) {
                applyTypedQuantity(qtyField.getText(), item, cart, refreshCart, refreshTotals);
            }
        });

        HBox controls = new HBox(6, minus, qtyField, plus, remove);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox right = new HBox(8, controls, amount);
        right.setAlignment(Pos.CENTER_RIGHT);

        HBox row = new HBox(8, left, spacer, right);
        row.getStyleClass().add("order-row");
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private HBox totalRow(String labelText, Label valueLabel) {
        Label label = new Label(labelText);
        label.getStyleClass().add("total-label");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        valueLabel.getStyleClass().add("total-value");

        HBox row = new HBox(8, label, spacer, valueLabel);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private Button paymentButton(String text, boolean selected) {
        Button button = new Button(text);
        button.getStyleClass().add("payment-option");
        if (selected) {
            button.getStyleClass().add("selected");
        }
        return button;
    }

    private String shortCode(String name) {
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        String first = parts[0].substring(0, 1).toUpperCase();
        String second = parts[1].substring(0, 1).toUpperCase();
        return first + second;
    }

    private BigDecimal parseAmount(String text) {
        if (text == null || text.isBlank()) {
            return BigDecimal.ZERO;
        }

        String cleaned = text.trim()
                .replace(",", "")
                .replace("$", "")
                .replace("€", "")
                .replace("£", "")
                .replace("₹", "")
                .replace("Rs", "")
                .replace("rs", "")
                .replace("LKR", "")
                .replace("USD", "")
                .replace("EUR", "")
                .replace("GBP", "")
                .replace("INR", "");
        try {
            BigDecimal parsed = new BigDecimal(cleaned);
            return parsed;
        } catch (NumberFormatException ex) {
            return BigDecimal.ZERO;
        }
    }

    private String formatMoney(BigDecimal value) {
        String code = runtimeSetting("currency.code", "LKR");
        String symbol = runtimeSetting("currency.symbol", defaultCurrencySymbol(code));
        if (symbol.isBlank()) {
            symbol = defaultCurrencySymbol(code);
        }
        if (value == null) {
            return symbol + " 0.00";
        }
        return symbol + " " + value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private String formatQuantity(BigDecimal value) {
        if (value == null) {
            return "0";
        }
        return value.stripTrailingZeros().toPlainString();
    }

    private String getQuantityUnit(String productType) {
        if (productType == null) {
            return "pcs";
        }
        return switch (productType) {
            case "BULK" -> "kg";
            case "PACKED" -> "pkt";
            default -> "pcs";
        };
    }

    private String formatQuantityWithUnit(BigDecimal value, String productType) {
        String qty = formatQuantity(value);
        String unit = getQuantityUnit(productType);
        return qty + " " + unit;
    }

    private void applyTypedQuantity(String typed,
            BillingCart.BillingCartItem item,
            BillingCart cart,
            Runnable refreshCart,
            Runnable refreshTotals) {
        BigDecimal qty = parseAmount(typed);
        if (qty.compareTo(BigDecimal.ZERO) <= 0) {
            cart.removeItem(item.productId());
        } else {
            cart.updateQuantity(item.productId(), qty);
        }
        refreshCart.run();
        refreshTotals.run();
    }

    private void showReceiptPreview(String invoiceNo,
            List<BillingCart.BillingCartItem> items,
            BigDecimal subtotal,
            BigDecimal discount,
            BigDecimal tax,
            BigDecimal total,
            String paymentMethod,
            BigDecimal amountGiven,
            BigDecimal change) {
        VBox receiptCard = new VBox(10);
        receiptCard.setPadding(new Insets(16));
        receiptCard.setStyle(
                "-fx-background-color: white; -fx-background-radius: 14; -fx-border-color: #d7e3f0; -fx-border-radius: 14;");

        Label storeTitle = new Label("SMARTPOS PRO");
        storeTitle.setStyle("-fx-font-size: 22px; -fx-font-weight: 800; -fx-text-fill: #0f2f4b;");

        Label storeTag = new Label("Premium Billing Receipt Preview");
        storeTag.setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #5a7892;");

        GridPane infoGrid = new GridPane();
        infoGrid.setHgap(24);
        infoGrid.setVgap(4);
        infoGrid.add(receiptMetaLabel("Invoice"), 0, 0);
        infoGrid.add(receiptMetaValue(invoiceNo), 1, 0);
        infoGrid.add(receiptMetaLabel("Date"), 0, 1);
        infoGrid.add(receiptMetaValue(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))), 1,
                1);
        infoGrid.add(receiptMetaLabel("Payment"), 0, 2);
        infoGrid.add(receiptMetaValue(paymentMethod == null ? "CASH" : paymentMethod), 1, 2);

        Region divider1 = new Region();
        divider1.setPrefHeight(1);
        divider1.setStyle("-fx-background-color: #d7e3f0;");

        VBox itemsBox = new VBox(8);
        for (BillingCart.BillingCartItem item : items) {
            VBox line = new VBox(3);
            Label itemName = new Label(item.name());
            itemName.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: #163552;");

            HBox itemMeta = new HBox();
            itemMeta.setAlignment(Pos.CENTER_LEFT);
            String unitLabel = getQuantityUnit(item.productType());
            Label qtyUnit = new Label(
                    formatQuantity(item.quantity()) + " " + unitLabel + " x " + formatMoney(item.unitPrice()));
            qtyUnit.setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #5a7892;");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            Label lineAmount = new Label(formatMoney(item.lineTotal()));
            lineAmount.setStyle("-fx-font-size: 12px; -fx-font-weight: 800; -fx-text-fill: #0f2f4b;");
            itemMeta.getChildren().addAll(qtyUnit, spacer, lineAmount);

            line.getChildren().addAll(itemName, itemMeta);
            line.setStyle("-fx-padding: 6 0 6 0;");
            itemsBox.getChildren().add(line);
        }

        Region divider2 = new Region();
        divider2.setPrefHeight(1);
        divider2.setStyle("-fx-background-color: #d7e3f0;");

        VBox totalsBox = new VBox(6,
                receiptTotalRow("Subtotal", formatMoney(subtotal), false),
                receiptTotalRow("Discount", formatMoney(discount), false),
                receiptTotalRow("Tax", formatMoney(tax), false),
                receiptTotalRow("Grand Total", formatMoney(total), true),
                receiptTotalRow("Amount Given", formatMoney(amountGiven), false),
                receiptTotalRow("Balance/Change", formatMoney(change), true));

        Label footer = new Label("Thank you for shopping with SmartPOS Pro.");
        footer.setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #6b879f;");
        footer.setAlignment(Pos.CENTER);
        footer.setMaxWidth(Double.MAX_VALUE);

        receiptCard.getChildren().addAll(
                storeTitle,
                storeTag,
                infoGrid,
                divider1,
                itemsBox,
                divider2,
                totalsBox,
                footer);

        ScrollPane content = new ScrollPane(receiptCard);
        content.setFitToWidth(true);
        content.setPrefViewportWidth(500);
        content.setPrefViewportHeight(620);
        content.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        content.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        content.setStyle("-fx-background-color: transparent;");

        Alert preview = new Alert(Alert.AlertType.INFORMATION);
        preview.setTitle("Print Bill Preview");
        preview.setHeaderText("Smart Quality Receipt");
        preview.getDialogPane().setContent(content);
        preview.getDialogPane().setPrefWidth(560);
        preview.showAndWait();
    }

    private Label receiptMetaLabel(String text) {
        Label label = new Label(text + ":");
        label.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #5a7892;");
        return label;
    }

    private Label receiptMetaValue(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #163552;");
        return label;
    }

    private HBox receiptTotalRow(String name, String value, boolean grand) {
        Label label = new Label(name);
        label.setStyle(grand
                ? "-fx-font-size: 13px; -fx-font-weight: 800; -fx-text-fill: #0f2f4b;"
                : "-fx-font-size: 12px; -fx-font-weight: 700; -fx-text-fill: #4d6c85;");

        Label amount = new Label(value);
        amount.setStyle(grand
                ? "-fx-font-size: 14px; -fx-font-weight: 900; -fx-text-fill: #0f2f4b;"
                : "-fx-font-size: 12px; -fx-font-weight: 800; -fx-text-fill: #204462;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox row = new HBox(8, label, spacer, amount);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private Node reportsPage() {
        VBox root = pageRoot("Reports & Analytics",
                "Analyze sales, inventory, purchases, conversions, and profitability with live filters");

        ComboBox<String> globalRange = new ComboBox<>(
                FXCollections.observableArrayList("ALL", "TODAY", "THIS_WEEK", "THIS_MONTH", "CUSTOM"));
        globalRange.setValue("THIS_MONTH");

        TextField fromDate = new TextField();
        fromDate.setPromptText("From yyyy-MM-dd");
        fromDate.setDisable(true);

        TextField toDate = new TextField();
        toDate.setPromptText("To yyyy-MM-dd");
        toDate.setDisable(true);

        TextField customerFilter = new TextField();
        customerFilter.setPromptText("Customer filter");

        TextField productFilter = new TextField();
        productFilter.setPromptText("Product filter");

        TextField cashierFilter = new TextField();
        cashierFilter.setPromptText("Cashier filter");

        ComboBox<String> paymentFilter = new ComboBox<>(
                FXCollections.observableArrayList("ALL", "CASH", "CARD", "ONLINE", "E-WALLET"));
        paymentFilter.setValue("ALL");

        Button apply = new Button("Apply");
        Button reset = new Button("Reset");
        Button exportCsv = new Button("Export CSV");
        Button exportExcel = new Button("Export Excel/CSV");
        Button exportPdf = new Button("Export PDF");
        Button print = new Button("Print");
        apply.getStyleClass().add("primary-button");

        HBox filterRow = new HBox(10, globalRange, fromDate, toDate, customerFilter, productFilter, cashierFilter,
                paymentFilter, apply, reset, exportCsv, exportExcel, exportPdf, print);
        filterRow.getStyleClass().add("module-actions");
        HBox.setHgrow(customerFilter, Priority.ALWAYS);
        HBox.setHgrow(productFilter, Priority.ALWAYS);

        Label totalSales = new Label("Total Sales: " + formatMoney(BigDecimal.ZERO));
        Label totalOrders = new Label("Total Orders: 0");
        Label totalProfit = new Label("Total Profit: " + formatMoney(BigDecimal.ZERO));
        Label totalPurchases = new Label("Total Purchases: " + formatMoney(BigDecimal.ZERO));
        Label lowStock = new Label("Low Stock Items: 0");
        HBox kpiRow = new HBox(16, totalSales, totalOrders, totalProfit, totalPurchases, lowStock);
        kpiRow.getStyleClass().add("module-actions");

        CategoryAxis salesTrendX = new CategoryAxis();
        NumberAxis salesTrendY = new NumberAxis();
        LineChart<String, Number> salesTrend = new LineChart<>(salesTrendX, salesTrendY);
        salesTrend.setLegendVisible(false);
        salesTrend.setAnimated(false);
        salesTrend.setCreateSymbols(true);
        salesTrend.setPrefHeight(260);
        salesTrend.getStyleClass().add("premium-chart");

        CategoryAxis topX = new CategoryAxis();
        NumberAxis topY = new NumberAxis();
        BarChart<String, Number> topSellingChart = new BarChart<>(topX, topY);
        topSellingChart.setLegendVisible(false);
        topSellingChart.setAnimated(false);
        topSellingChart.setPrefHeight(260);
        topSellingChart.getStyleClass().add("premium-chart");

        HBox chartsRow = new HBox(12,
                chartCard("Sales Trend", "Daily sales totals in selected range", salesTrend),
                chartCard("Top-Selling Products", "By quantity sold", topSellingChart));
        chartsRow.getStyleClass().add("dashboard-grid");

        TableView<RowData> salesTable = simpleTable(
                List.of("Invoice", "Date & Time", "Customer", "Cashier", "Payment", "Items", "Total", "Discount",
                        "Profit (Est.)"),
                List.of());

        TableView<RowData> productTable = simpleTable(
                List.of("Product", "Qty Sold", "Revenue", "Profit (Est.)", "Performance"),
                List.of());

        TableView<RowData> inventoryTable = simpleTable(
                List.of("Product", "Category", "Current Stock", "Unit", "Min Stock", "Status"),
                List.of());

        TableView<RowData> movementTable = simpleTable(
                List.of("Date", "Code", "Product", "Type", "Qty In", "Qty Out", "Balance", "Ref", "Reason"),
                List.of());

        TableView<RowData> purchaseTable = simpleTable(
                List.of("Purchase ID", "Supplier", "Date", "Total", "Payment Status"),
                List.of());

        TableView<RowData> customerTable = simpleTable(
                List.of("Code", "Customer", "Phone", "Email", "Total Purchases", "Total Spent", "Last Purchase",
                        "Status"),
                List.of());

        TableView<RowData> supplierTable = simpleTable(
                List.of("Code", "Supplier", "Phone", "Email", "Purchase Total", "Status"),
                List.of());

        TableView<RowData> conversionTable = simpleTable(
                List.of("Conversion No", "Date", "Bulk Product", "Retail Product", "Bulk Used", "Qty Produced", "User",
                        "Status"),
                List.of());

        Button printSalesReport = new Button("Print Sales Report");
        Button printProductReport = new Button("Print Product Report");
        Button printInventoryReport = new Button("Print Inventory Report");
        Button printMovementReport = new Button("Print Stock Movements");
        Button printPurchaseReport = new Button("Print Purchase Report");
        Button printCustomerReport = new Button("Print Customer Report");
        Button printSupplierReport = new Button("Print Supplier Report");
        Button printConversionReport = new Button("Print Conversion Report");

        List<ReportCatalogItem> reportCatalog = reportCatalogItems();
        Map<Integer, ReportCatalogItem> reportCatalogById = new LinkedHashMap<>();
        Set<String> reportCategoriesSet = new HashSet<>();
        for (ReportCatalogItem item : reportCatalog) {
            reportCatalogById.put(item.id(), item);
            reportCategoriesSet.add(item.category());
        }

        List<String> reportCategoryOptions = new ArrayList<>();
        reportCategoryOptions.add("ALL");
        List<String> sortedCategories = new ArrayList<>(reportCategoriesSet);
        Collections.sort(sortedCategories);
        reportCategoryOptions.addAll(sortedCategories);

        ComboBox<String> reportCategoryFilter = new ComboBox<>(
                FXCollections.observableArrayList(reportCategoryOptions));
        reportCategoryFilter.setValue("ALL");

        TextField reportSearch = new TextField();
        reportSearch.setPromptText("Search report name");

        Button reportFilterApply = new Button("Filter Reports");
        Button reportFilterReset = new Button("Clear Filter");
        reportFilterApply.getStyleClass().add("primary-button");

        HBox reportFilterRow = new HBox(10, reportCategoryFilter, reportSearch, reportFilterApply, reportFilterReset);
        reportFilterRow.getStyleClass().add("module-actions");
        HBox.setHgrow(reportSearch, Priority.ALWAYS);

        TableView<RowData> reportCatalogTable = simpleTable(
                List.of("ID", "Report", "Category", "Source"),
                List.of());
        reportCatalogTable.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

        Label selectedReportLabel = new Label("Selected Report: None");
        selectedReportLabel.setStyle("-fx-font-weight: 700; -fx-text-fill: #133c62;");

        TextArea reportPreviewArea = new TextArea("Select and run a report from the catalog to preview output.");
        reportPreviewArea.setEditable(false);
        reportPreviewArea.setWrapText(true);
        reportPreviewArea.setPrefRowCount(15);

        Button runSelectedReport = new Button("Run Selected Report");
        Button exportSelectedReport = new Button("Export Selected CSV");
        Button printSelectedReport = new Button("Print Selected");
        runSelectedReport.getStyleClass().add("primary-button");

        HBox selectedReportActions = actionRow(runSelectedReport, exportSelectedReport, printSelectedReport);

        Map<String, List<String>> reportColumnsBySource = new LinkedHashMap<>();
        reportColumnsBySource.put("SALES",
                List.of("Invoice", "Date & Time", "Customer", "Cashier", "Payment", "Items", "Total",
                        "Discount", "Profit (Est.)"));
        reportColumnsBySource.put("PRODUCTS",
                List.of("Product", "Qty Sold", "Revenue", "Profit (Est.)", "Performance"));
        reportColumnsBySource.put("INVENTORY",
                List.of("Product", "Category", "Current Stock", "Unit", "Min Stock", "Status"));
        reportColumnsBySource.put("STOCK_MOVEMENTS",
                List.of("Date", "Code", "Product", "Type", "Qty In", "Qty Out", "Balance", "Ref", "Reason"));
        reportColumnsBySource.put("PURCHASES", List.of("Purchase ID", "Supplier", "Date", "Total", "Payment Status"));
        reportColumnsBySource.put("CUSTOMERS",
                List.of("Code", "Customer", "Phone", "Email", "Total Purchases", "Total Spent",
                        "Last Purchase", "Status"));
        reportColumnsBySource.put("SUPPLIERS",
                List.of("Code", "Supplier", "Phone", "Email", "Purchase Total", "Status"));
        reportColumnsBySource.put("CONVERSIONS",
                List.of("Conversion No", "Date", "Bulk Product", "Retail Product", "Bulk Used", "Qty Produced", "User",
                        "Status"));
        reportColumnsBySource.put("RETURNS_SALES",
                List.of("Return No", "Invoice", "Date", "Amount", "Reason", "Status", "Resolution", "Refund",
                        "Credit"));
        reportColumnsBySource.put("RETURNS_PURCHASE",
                List.of("Return No", "Purchase", "Supplier", "Date", "Amount", "Status", "Reason"));
        reportColumnsBySource.put("RETURNS_ANALYTICS", List.of("Metric", "Value"));
        reportColumnsBySource.put("CASH_HISTORY",
                List.of("Register ID", "Date", "Opening", "Closing", "Status", "Approved By", "Approved At"));
        reportColumnsBySource.put("CASH_PENDING_OPEN",
                List.of("Request ID", "Cashier", "Amount", "Created At", "Notes"));
        reportColumnsBySource.put("CASH_PENDING_CLOSE",
                List.of("Request ID", "Cashier", "Opening", "Closing", "Expected", "Difference", "Close Time",
                        "Notes"));
        reportColumnsBySource.put("SUMMARY", List.of("Metric", "Value"));

        final Map<String, List<List<String>>>[] reportRowsBySource = new Map[] { new LinkedHashMap<>() };
        final Map<String, String>[] reportNotesBySource = new Map[] { new LinkedHashMap<>() };
        final ReportCatalogItem[] currentReport = new ReportCatalogItem[1];
        final List<String>[] currentReportColumns = new List[] { List.of() };
        final List<List<String>>[] currentReportRows = new List[] { List.of() };

        printSalesReport.setOnAction(event -> showTablePrintPreview("Sales Reports", salesTable));
        printProductReport.setOnAction(event -> showTablePrintPreview("Product Reports", productTable));
        printInventoryReport.setOnAction(event -> showTablePrintPreview("Inventory Overview", inventoryTable));
        printMovementReport.setOnAction(event -> showTablePrintPreview("Stock Movement History", movementTable));
        printPurchaseReport.setOnAction(event -> showTablePrintPreview("Purchase Reports", purchaseTable));
        printCustomerReport.setOnAction(event -> showTablePrintPreview("Customer Reports", customerTable));
        printSupplierReport.setOnAction(event -> showTablePrintPreview("Supplier Reports", supplierTable));
        printConversionReport.setOnAction(event -> showTablePrintPreview("Conversion Reports", conversionTable));

        Label pnlRevenue = new Label("Revenue: " + formatMoney(BigDecimal.ZERO));
        Label pnlCost = new Label("Cost: " + formatMoney(BigDecimal.ZERO));
        Label pnlGross = new Label("Gross Profit: " + formatMoney(BigDecimal.ZERO));
        HBox pnlRow = new HBox(16, pnlRevenue, pnlCost, pnlGross);
        pnlRow.getStyleClass().add("module-actions");

        final List<List<String>>[] salesDisplay = new List[] { List.of() };

        Runnable refreshCatalogTable = () -> {
            String category = reportCategoryFilter.getValue() == null ? "ALL" : reportCategoryFilter.getValue();
            String term = reportSearch.getText() == null ? "" : reportSearch.getText().trim().toLowerCase();

            List<List<String>> rows = new ArrayList<>();
            for (ReportCatalogItem item : reportCatalog) {
                boolean categoryMatch = "ALL".equalsIgnoreCase(category)
                        || item.category().equalsIgnoreCase(category);
                boolean termMatch = term.isBlank()
                        || item.name().toLowerCase().contains(term)
                        || item.category().toLowerCase().contains(term)
                        || item.source().toLowerCase().contains(term);
                if (categoryMatch && termMatch) {
                    rows.add(List.of(
                            String.valueOf(item.id()),
                            item.name(),
                            item.category(),
                            item.source()));
                }
            }
            reportCatalogTable.setItems(FXCollections.observableArrayList(toRows(rows)));
        };

        Supplier<ReportCatalogItem> selectedCatalogItem = () -> {
            RowData selected = reportCatalogTable.getSelectionModel().getSelectedItem();
            if (selected == null || selected.cells().isEmpty()) {
                return null;
            }
            try {
                int id = Integer.parseInt(valueAt(selected.cells(), 0));
                return reportCatalogById.get(id);
            } catch (NumberFormatException ex) {
                return null;
            }
        };

        Runnable runCatalogSelection = () -> {
            ReportCatalogItem selected = selectedCatalogItem.get();
            if (selected == null) {
                error("Report Selection", "Select a report from the catalog first.");
                return;
            }

            List<List<String>> rows = reportRowsBySource[0].getOrDefault(selected.source(), List.of());
            List<String> columns = reportColumnsBySource.getOrDefault(selected.source(), List.of("Column", "Value"));
            String note = reportNotesBySource[0].getOrDefault(selected.source(), "");

            currentReport[0] = selected;
            currentReportColumns[0] = columns;
            currentReportRows[0] = rows;

            selectedReportLabel.setText("Selected Report: #" + selected.id() + " " + selected.name()
                    + " (" + rows.size() + " rows)");

            StringBuilder preview = new StringBuilder();
            preview.append("Report #").append(selected.id()).append(" - ").append(selected.name()).append("\n");
            preview.append("Category: ").append(selected.category()).append("\n");
            preview.append("Data Source: ").append(selected.source()).append("\n");
            preview.append("Generated: ")
                    .append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")))
                    .append("\n");
            preview.append("Rows: ").append(rows.size()).append("\n");
            if (!note.isBlank()) {
                preview.append("Summary: ").append(note).append("\n");
            }
            preview.append("\n");
            preview.append(String.join(" | ", columns)).append("\n");

            if (rows.isEmpty()) {
                preview.append("(No records for current filter range)\n");
            } else {
                int limit = Math.min(rows.size(), 200);
                for (int i = 0; i < limit; i++) {
                    preview.append(String.join(" | ", rows.get(i))).append("\n");
                }
                if (rows.size() > limit) {
                    preview.append("... ").append(rows.size() - limit).append(" more rows not shown in preview\n");
                }
            }
            reportPreviewArea.setText(preview.toString());
        };

        Runnable refresh = () -> {
            LocalDate from = null;
            LocalDate to = null;
            String range = globalRange.getValue() == null ? "ALL" : globalRange.getValue().toUpperCase();
            LocalDate today = LocalDate.now();
            try {
                switch (range) {
                    case "TODAY" -> {
                        from = today;
                        to = today;
                    }
                    case "THIS_WEEK" -> {
                        from = today.minusDays(6);
                        to = today;
                    }
                    case "THIS_MONTH" -> {
                        from = today.withDayOfMonth(1);
                        to = today;
                    }
                    case "CUSTOM" -> {
                        if (fromDate.getText() != null && !fromDate.getText().isBlank()) {
                            from = LocalDate.parse(fromDate.getText().trim());
                        }
                        if (toDate.getText() != null && !toDate.getText().isBlank()) {
                            to = LocalDate.parse(toDate.getText().trim());
                        }
                    }
                    default -> {
                    }
                }
            } catch (DateTimeParseException ex) {
                error("Invalid Date", "Use yyyy-MM-dd format for date filters.");
                return;
            }

            String salesDateRange = switch (range) {
                case "TODAY" -> "TODAY";
                case "THIS_MONTH" -> "THIS_MONTH";
                case "THIS_WEEK", "CUSTOM" -> "CUSTOM";
                default -> "ALL";
            };

            SalesHistoryFilter salesFilter = new SalesHistoryFilter(
                    customerFilter.getText() == null ? "" : customerFilter.getText().trim(),
                    salesDateRange,
                    from,
                    to,
                    paymentFilter.getValue() == null ? "ALL" : paymentFilter.getValue(),
                    "ALL",
                    cashierFilter.getText() == null ? "" : cashierFilter.getText().trim());

            List<SalesHistoryRow> sales = moduleDataService.salesHistory(salesFilter, 2000, 0);
            List<List<String>> productRows = moduleDataService.rowsFor(ModuleId.PRODUCTS, 3000);

            Map<String, BigDecimal> costByProductName = new LinkedHashMap<>();
            for (List<String> product : productRows) {
                costByProductName.put(valueAt(product, 1), parseMoneyOrZero(valueAt(product, 7)));
            }

            Map<String, BigDecimal> dayTotals = new LinkedHashMap<>();
            Map<String, ProductAggregate> productAgg = new LinkedHashMap<>();
            List<List<String>> salesReportRows = new ArrayList<>();

            String productTerm = productFilter.getText() == null ? "" : productFilter.getText().trim().toLowerCase();
            for (SalesHistoryRow row : sales) {
                Optional<SalesHistoryDetail> detailOpt = moduleDataService.salesDetail(row.invoiceNo());
                if (detailOpt.isEmpty()) {
                    continue;
                }
                SalesHistoryDetail detail = detailOpt.get();

                BigDecimal itemCount = BigDecimal.ZERO;
                BigDecimal saleProfit = BigDecimal.ZERO;
                boolean matchesProduct = productTerm.isBlank();
                for (SalesHistoryItem item : detail.items()) {
                    itemCount = itemCount.add(item.quantity());
                    BigDecimal cost = costByProductName.getOrDefault(item.productName(), BigDecimal.ZERO)
                            .multiply(item.quantity());
                    saleProfit = saleProfit.add(item.subtotal().subtract(cost));

                    ProductAggregate agg = productAgg.computeIfAbsent(item.productName(),
                            key -> new ProductAggregate());
                    agg.qty = agg.qty.add(item.quantity());
                    agg.revenue = agg.revenue.add(item.subtotal());
                    agg.profit = agg.profit.add(item.subtotal().subtract(cost));

                    if (!productTerm.isBlank() && item.productName().toLowerCase().contains(productTerm)) {
                        matchesProduct = true;
                    }
                }

                if (!matchesProduct) {
                    continue;
                }

                String dayKey = row.saleDateTime().length() >= 10 ? row.saleDateTime().substring(0, 10)
                        : row.saleDateTime();
                dayTotals.put(dayKey, dayTotals.getOrDefault(dayKey, BigDecimal.ZERO).add(row.totalAmount()));

                salesReportRows.add(List.of(
                        row.invoiceNo(),
                        row.saleDateTime(),
                        row.customerName(),
                        row.cashier(),
                        row.paymentMethod(),
                        itemCount.stripTrailingZeros().toPlainString(),
                        row.totalAmount().setScale(2, RoundingMode.HALF_UP).toPlainString(),
                        row.discount().setScale(2, RoundingMode.HALF_UP).toPlainString(),
                        saleProfit.setScale(2, RoundingMode.HALF_UP).toPlainString()));
            }

            salesDisplay[0] = salesReportRows;
            salesTable.setItems(FXCollections.observableArrayList(toRows(salesReportRows)));

            SalesDailySummary summary = moduleDataService.salesSummary(salesFilter);
            BigDecimal purchaseTotal = BigDecimal.ZERO;
            List<List<String>> purchaseRows = moduleDataService.purchaseRows(
                    new PurchaseFilter("", "ALL", "ALL", from, to),
                    2000);
            for (List<String> purchase : purchaseRows) {
                purchaseTotal = purchaseTotal.add(parseMoneyOrZero(valueAt(purchase, 3)));
            }

            List<List<String>> stockRows = moduleDataService.stockOverviewRows("", "ALL", "ALL", 3000);
            long lowStockCount = stockRows.stream().filter(r -> "LOW".equalsIgnoreCase(valueAt(r, 5))).count();

            totalSales.setText("Total Sales: " + formatMoney(summary.totalSales()));
            totalOrders.setText("Total Orders: " + summary.totalTransactions());
            if (currentUserAdmin) {
                totalProfit.setText("Total Profit: " + formatMoney(summary.estimatedProfit()));
            } else {
                totalProfit.setText("Total Profit: Restricted");
            }
            totalPurchases.setText("Total Purchases: " + formatMoney(purchaseTotal));
            lowStock.setText("Low Stock Items: " + lowStockCount);

            BigDecimal costTotal = summary.totalSales().subtract(summary.estimatedProfit());
            pnlRevenue.setText("Revenue: " + formatMoney(summary.totalSales()));
            pnlCost.setText("Cost: " + formatMoney(costTotal));
            if (currentUserAdmin) {
                pnlGross.setText("Gross Profit: " + formatMoney(summary.estimatedProfit()));
            } else {
                pnlGross.setText("Gross Profit: Restricted");
            }

            LineChart.Series<String, Number> trendSeries = new LineChart.Series<>();
            for (Map.Entry<String, BigDecimal> entry : dayTotals.entrySet()) {
                trendSeries.getData().add(new LineChart.Data<>(entry.getKey(), entry.getValue()));
            }
            salesTrend.getData().setAll(trendSeries);

            List<Map.Entry<String, ProductAggregate>> productEntries = new ArrayList<>(productAgg.entrySet());
            productEntries.sort((a, b) -> b.getValue().qty.compareTo(a.getValue().qty));

            BarChart.Series<String, Number> topSeries = new BarChart.Series<>();
            List<List<String>> productDisplay = new ArrayList<>();
            int idx = 0;
            for (Map.Entry<String, ProductAggregate> entry : productEntries) {
                ProductAggregate agg = entry.getValue();
                if (idx < 6) {
                    topSeries.getData().add(new BarChart.Data<>(entry.getKey(), agg.qty));
                }
                String perf = idx < 5 ? "TOP" : (idx >= Math.max(5, productEntries.size() - 5) ? "SLOW" : "NORMAL");
                productDisplay.add(List.of(
                        entry.getKey(),
                        agg.qty.stripTrailingZeros().toPlainString(),
                        agg.revenue.setScale(2, RoundingMode.HALF_UP).toPlainString(),
                        agg.profit.setScale(2, RoundingMode.HALF_UP).toPlainString(),
                        perf));
                idx++;
            }
            topSellingChart.getData().setAll(topSeries);
            productTable.setItems(FXCollections.observableArrayList(toRows(productDisplay)));

            inventoryTable.setItems(FXCollections.observableArrayList(toRows(stockRows)));

            List<List<String>> movementRowsRaw = moduleDataService.stockHistoryRows("", "ALL", 5000);
            List<List<String>> movementDisplay = new ArrayList<>();
            for (List<String> movement : movementRowsRaw) {
                String dateText = valueAt(movement, 0);
                if (!isInDateRange(dateText, from, to)) {
                    continue;
                }
                movementDisplay.add(List.of(
                        valueAt(movement, 0),
                        valueAt(movement, 1),
                        valueAt(movement, 2),
                        valueAt(movement, 3),
                        valueAt(movement, 4),
                        valueAt(movement, 5),
                        valueAt(movement, 6),
                        valueAt(movement, 7) + "-" + valueAt(movement, 8),
                        valueAt(movement, 9)));
            }
            movementTable.setItems(FXCollections.observableArrayList(toRows(movementDisplay)));

            purchaseTable.setItems(FXCollections.observableArrayList(toRows(purchaseRows)));

            List<List<String>> customerRows = moduleDataService.rowsFor(ModuleId.CUSTOMERS, 2000);
            customerRows.sort((a, b) -> parseMoneyOrZero(valueAt(b, 5)).compareTo(parseMoneyOrZero(valueAt(a, 5))));
            customerTable.setItems(FXCollections.observableArrayList(toRows(customerRows)));

            List<List<String>> supplierRows = moduleDataService.rowsFor(ModuleId.SUPPLIERS, 2000);
            supplierTable.setItems(FXCollections.observableArrayList(toRows(supplierRows)));

            List<List<String>> conversionRowsRaw = moduleDataService.rowsFor(ModuleId.CONVERSIONS, 2000);
            List<List<String>> conversionDisplay = new ArrayList<>();
            for (List<String> c : conversionRowsRaw) {
                if (!isInDateRange(valueAt(c, 1), from, to)) {
                    continue;
                }
                conversionDisplay.add(List.of(
                        valueAt(c, 0),
                        valueAt(c, 1),
                        valueAt(c, 2),
                        valueAt(c, 3),
                        valueAt(c, 4),
                        valueAt(c, 5),
                        valueAt(c, 6),
                        valueAt(c, 7).isBlank() ? "POSTED" : valueAt(c, 7)));
            }
            conversionTable.setItems(FXCollections.observableArrayList(toRows(conversionDisplay)));

            List<List<String>> salesReturnDisplay = new ArrayList<>();
            List<List<String>> purchaseReturnDisplay = new ArrayList<>();
            List<List<String>> returnsAnalyticsDisplay = new ArrayList<>();
            List<List<String>> cashHistoryDisplay = new ArrayList<>();
            List<List<String>> pendingOpenDisplay = new ArrayList<>();
            List<List<String>> pendingCloseDisplay = new ArrayList<>();

            try {
                for (Map<String, Object> rec : moduleDataService.salesReturns(from, to, "ALL", 2000)) {
                    salesReturnDisplay.add(List.of(
                            Objects.toString(rec.get("returnNumber"), ""),
                            Objects.toString(rec.get("invoiceNo"), ""),
                            Objects.toString(rec.get("returnDate"), ""),
                            Objects.toString(rec.get("amount"), "0"),
                            Objects.toString(rec.get("reason"), ""),
                            Objects.toString(rec.get("status"), ""),
                            Objects.toString(rec.get("resolution"), ""),
                            Objects.toString(rec.get("refundAmount"), "0"),
                            Objects.toString(rec.get("creditAmount"), "0")));
                }

                for (Map<String, Object> rec : moduleDataService.purchaseReturns("ALL", "ALL", 2000)) {
                    purchaseReturnDisplay.add(List.of(
                            Objects.toString(rec.get("returnNumber"), ""),
                            Objects.toString(rec.get("purchaseNo"), ""),
                            Objects.toString(rec.get("supplier"), ""),
                            Objects.toString(rec.get("returnDate"), ""),
                            Objects.toString(rec.get("amount"), "0"),
                            Objects.toString(rec.get("status"), ""),
                            Objects.toString(rec.get("reason"), "")));
                }

                Map<String, String> metrics = moduleDataService.returnsAnalytics(from, to);
                returnsAnalyticsDisplay.add(List.of("Sales Returns Count", metrics.getOrDefault("salesCount", "0")));
                returnsAnalyticsDisplay.add(List.of("Sales Return Amount", metrics.getOrDefault("salesAmount", "0")));
                returnsAnalyticsDisplay.add(List.of("Sales Refund Amount", metrics.getOrDefault("refundAmount", "0")));
                returnsAnalyticsDisplay
                        .add(List.of("Purchase Returns Count", metrics.getOrDefault("purchaseCount", "0")));
                returnsAnalyticsDisplay
                        .add(List.of("Purchase Return Amount", metrics.getOrDefault("purchaseAmount", "0")));
                returnsAnalyticsDisplay.add(List.of("Pending Returns", metrics.getOrDefault("pendingCount", "0")));
            } catch (Exception ignored) {
                // Keep report screen available even if returns tables are not accessible.
            }

            try {
                Long historyUser = currentUserId == null ? -1L : currentUserId;
                for (Map<String, Object> rec : moduleDataService.getPettyCashHistory(historyUser, "ALL", 2000, 0)) {
                    cashHistoryDisplay.add(List.of(
                            Objects.toString(rec.get("id"), ""),
                            Objects.toString(rec.get("date"), ""),
                            Objects.toString(rec.get("opening"), "0"),
                            Objects.toString(rec.get("closing"), "-"),
                            Objects.toString(rec.get("status"), ""),
                            Objects.toString(rec.get("approvedBy"), "-"),
                            Objects.toString(rec.get("approvedAt"), "-")));
                }
            } catch (Exception ignored) {
                // Cash history is optional for report generation.
            }

            try {
                for (Map<String, Object> rec : moduleDataService.getPendingPettyCashRequests(2000)) {
                    pendingOpenDisplay.add(List.of(
                            Objects.toString(rec.get("id"), ""),
                            Objects.toString(rec.get("cashierName"), ""),
                            Objects.toString(rec.get("amount"), "0"),
                            Objects.toString(rec.get("createdAt"), ""),
                            Objects.toString(rec.get("notes"), "")));
                }

                for (Map<String, Object> rec : moduleDataService.getPendingCloseRegisterRequests(2000)) {
                    pendingCloseDisplay.add(List.of(
                            Objects.toString(rec.get("id"), ""),
                            Objects.toString(rec.get("cashierName"), ""),
                            Objects.toString(rec.get("opening"), "0"),
                            Objects.toString(rec.get("closing"), "0"),
                            Objects.toString(rec.get("expected"), "0"),
                            Objects.toString(rec.get("difference"), "0"),
                            Objects.toString(rec.get("closeTime"), ""),
                            Objects.toString(rec.get("notes"), "")));
                }
            } catch (Exception ignored) {
                // Pending approval data may not exist in minimal environments.
            }

            Map<String, List<List<String>>> sourceRows = new LinkedHashMap<>();
            sourceRows.put("SALES", salesReportRows);
            sourceRows.put("PRODUCTS", productDisplay);
            sourceRows.put("INVENTORY", stockRows);
            sourceRows.put("STOCK_MOVEMENTS", movementDisplay);
            sourceRows.put("PURCHASES", purchaseRows);
            sourceRows.put("CUSTOMERS", customerRows);
            sourceRows.put("SUPPLIERS", supplierRows);
            sourceRows.put("CONVERSIONS", conversionDisplay);
            sourceRows.put("RETURNS_SALES", salesReturnDisplay);
            sourceRows.put("RETURNS_PURCHASE", purchaseReturnDisplay);
            sourceRows.put("RETURNS_ANALYTICS", returnsAnalyticsDisplay);
            sourceRows.put("CASH_HISTORY", cashHistoryDisplay);
            sourceRows.put("CASH_PENDING_OPEN", pendingOpenDisplay);
            sourceRows.put("CASH_PENDING_CLOSE", pendingCloseDisplay);
            sourceRows.put("SUMMARY", List.of(
                    List.of("Total Sales", summary.totalSales().setScale(2, RoundingMode.HALF_UP).toPlainString()),
                    List.of("Total Orders", String.valueOf(summary.totalTransactions())),
                    List.of("Estimated Profit",
                            currentUserAdmin
                                    ? summary.estimatedProfit().setScale(2, RoundingMode.HALF_UP).toPlainString()
                                    : "Restricted"),
                    List.of("Total Purchases", purchaseTotal.setScale(2, RoundingMode.HALF_UP).toPlainString()),
                    List.of("Low Stock Items", String.valueOf(lowStockCount))));
            reportRowsBySource[0] = sourceRows;

            Map<String, String> sourceNotes = new LinkedHashMap<>();
            sourceNotes.put("SUMMARY", "Operational KPI summary in selected range");
            sourceNotes.put("SALES", totalSales.getText() + ", " + totalOrders.getText());
            sourceNotes.put("PRODUCTS", "Top and bottom product movement in selected range");
            sourceNotes.put("INVENTORY", lowStock.getText());
            sourceNotes.put("PURCHASES", totalPurchases.getText());
            sourceNotes.put("RETURNS_ANALYTICS", "Aggregated returns metrics");
            sourceNotes.put("CASH_HISTORY", "Cash register open/close approval history");
            reportNotesBySource[0] = sourceNotes;
        };

        globalRange.valueProperty().addListener((obs, oldVal, newVal) -> {
            boolean custom = "CUSTOM".equalsIgnoreCase(newVal);
            fromDate.setDisable(!custom);
            toDate.setDisable(!custom);
            if (!custom) {
                fromDate.clear();
                toDate.clear();
            }
        });

        apply.setOnAction(event -> refresh.run());
        reset.setOnAction(event -> {
            globalRange.setValue("THIS_MONTH");
            fromDate.clear();
            toDate.clear();
            customerFilter.clear();
            productFilter.clear();
            cashierFilter.clear();
            paymentFilter.setValue("ALL");
            refresh.run();
        });

        reportFilterApply.setOnAction(event -> refreshCatalogTable.run());
        reportFilterReset.setOnAction(event -> {
            reportCategoryFilter.setValue("ALL");
            reportSearch.clear();
            refreshCatalogTable.run();
        });

        runSelectedReport.setOnAction(event -> runCatalogSelection.run());

        exportSelectedReport.setOnAction(event -> {
            if (currentReport[0] == null) {
                error("Report Export", "Run a report first.");
                return;
            }
            try {
                Path exportDir = Path.of("exports");
                Files.createDirectories(exportDir);
                String fileName = "report-" + currentReport[0].id() + "-"
                        + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
                        + ".csv";
                Path filePath = exportDir.resolve(fileName);

                StringBuilder csv = new StringBuilder();
                csv.append(csvCell("Report #" + currentReport[0].id() + " " + currentReport[0].name())).append('\n');
                csv.append(csvCell("Category: " + currentReport[0].category())).append('\n');
                csv.append(csvCell("Source: " + currentReport[0].source())).append('\n');
                csv.append('\n');
                csv.append(String.join(",", currentReportColumns[0].stream().map(this::csvCell).toList())).append('\n');
                for (List<String> row : currentReportRows[0]) {
                    List<String> csvCells = new ArrayList<>();
                    for (String col : row) {
                        csvCells.add(csvCell(col));
                    }
                    csv.append(String.join(",", csvCells)).append('\n');
                }

                Files.writeString(filePath, csv.toString());
                info("Export Complete", "Report exported to: " + filePath.toAbsolutePath());
            } catch (Exception ex) {
                error("Export Failed", ex.getMessage());
            }
        });

        printSelectedReport.setOnAction(event -> {
            if (currentReport[0] == null) {
                error("Report Print", "Run a report first.");
                return;
            }
            Alert dialog = new Alert(Alert.AlertType.INFORMATION);
            dialog.setTitle("Print Preview");
            dialog.setHeaderText("Printable report: #" + currentReport[0].id() + " " + currentReport[0].name());

            TextArea area = new TextArea(reportPreviewArea.getText());
            area.setEditable(false);
            area.setWrapText(true);
            area.setPrefRowCount(24);

            dialog.getDialogPane().setContent(area);
            dialog.getDialogPane().setPrefWidth(920);
            dialog.showAndWait();
        });

        exportCsv.setOnAction(event -> {
            try {
                Path exportDir = Path.of("exports");
                Files.createDirectories(exportDir);
                String fileName = "reports-sales-"
                        + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
                        + ".csv";
                Path filePath = exportDir.resolve(fileName);

                StringBuilder csv = new StringBuilder();
                csv.append("Invoice,DateTime,Customer,Cashier,Payment,Items,Total,Discount,Profit\n");
                for (List<String> row : salesDisplay[0]) {
                    csv.append(csvCell(valueAt(row, 0))).append(',')
                            .append(csvCell(valueAt(row, 1))).append(',')
                            .append(csvCell(valueAt(row, 2))).append(',')
                            .append(csvCell(valueAt(row, 3))).append(',')
                            .append(csvCell(valueAt(row, 4))).append(',')
                            .append(csvCell(valueAt(row, 5))).append(',')
                            .append(csvCell(valueAt(row, 6))).append(',')
                            .append(csvCell(valueAt(row, 7))).append(',')
                            .append(csvCell(valueAt(row, 8))).append('\n');
                }

                Files.writeString(filePath, csv.toString());
                info("Export Complete", "CSV exported to: " + filePath.toAbsolutePath());
            } catch (Exception ex) {
                error("Export Failed", ex.getMessage());
            }
        });

        exportExcel.setOnAction(event -> exportCsv.fire());

        exportPdf.setOnAction(event -> {
            try {
                Path exportDir = Path.of("exports");
                Files.createDirectories(exportDir);
                String fileName = "reports-summary-"
                        + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
                        + ".txt";
                Path filePath = exportDir.resolve(fileName);
                String text = totalSales.getText() + System.lineSeparator()
                        + totalOrders.getText() + System.lineSeparator()
                        + totalPurchases.getText() + System.lineSeparator()
                        + lowStock.getText() + System.lineSeparator()
                        + pnlRevenue.getText() + System.lineSeparator()
                        + pnlCost.getText() + System.lineSeparator()
                        + pnlGross.getText() + System.lineSeparator();
                Files.writeString(filePath, text);
                info("Export Complete", "Summary exported to: " + filePath.toAbsolutePath());
            } catch (Exception ex) {
                error("Export Failed", ex.getMessage());
            }
        });

        print.setOnAction(event -> info("Print Preview",
                totalSales.getText() + "\n"
                        + totalOrders.getText() + "\n"
                        + totalPurchases.getText() + "\n"
                        + lowStock.getText() + "\n"
                        + pnlRevenue.getText() + "\n"
                        + pnlCost.getText() + "\n"
                        + pnlGross.getText()));

        refreshCatalogTable.run();
        refresh.run();
        if (!reportCatalogTable.getItems().isEmpty()) {
            reportCatalogTable.getSelectionModel().selectFirst();
            runCatalogSelection.run();
        }

        VBox summaryCard = sectionCard("Reports Dashboard",
                "Global filters and operational summary across sales, stock, purchases, and conversions",
                filterRow, kpiRow, chartsRow);

        VBox catalogCard = sectionCard("100 Reports Catalog",
                "Run and export any report from the full enterprise catalog with live data mapping",
                reportFilterRow,
                reportCatalogTable,
                selectedReportLabel,
                selectedReportActions,
                reportPreviewArea);

        VBox salesCard = sectionCard("Sales Reports",
                "Invoice-level visibility with customer, cashier, payment, discount, and estimated profit",
                actionRow(printSalesReport),
                salesTable);

        VBox productCard = sectionCard("Product Reports",
                "Top-selling and slow-moving products with quantity, revenue, and estimated profit",
                actionRow(printProductReport),
                productTable);

        VBox inventoryCard = sectionCard("Inventory & Stock Movement",
                "Current stock health and movement audit trail (purchase/sale/conversion/adjustment)",
                actionRow(printInventoryReport, printMovementReport),
                inventoryTable, movementTable);

        VBox purchaseCard = sectionCard("Purchase Reports",
                "Supplier-wise purchase tracking with payment status and totals",
                actionRow(printPurchaseReport),
                purchaseTable);

        VBox customerSupplierCard = sectionCard("Customer & Supplier Reports",
                "Customer spending and supplier purchase totals for relationship analytics",
                actionRow(printCustomerReport, printSupplierReport),
                customerTable, supplierTable);

        VBox conversionCard = sectionCard("Conversion (Packing) Reports",
                "Bulk-to-retail conversion activity by date and operator",
                actionRow(printConversionReport),
                conversionTable);

        VBox pnlCard = sectionCard("Profit & Loss",
                currentUserAdmin
                        ? "Revenue, cost, and gross profit based on recorded sales and product costs"
                        : "Revenue and cost summary. Gross profit visibility is restricted.",
                pnlRow);

        root.getChildren().addAll(summaryCard, salesCard, productCard, inventoryCard, purchaseCard,
                customerSupplierCard, conversionCard, pnlCard, catalogCard);
        return scrollable(root);
    }

    private List<ReportCatalogItem> reportCatalogItems() {
        String data = """
                1|Daily Sales Report|Sales|SALES
                2|Weekly Sales Report|Sales|SALES
                3|Monthly Sales Report|Sales|SALES
                4|Yearly Sales Report|Sales|SALES
                5|Date Range Sales Report|Sales|SALES
                6|Sales Summary Report|Sales|SUMMARY
                7|Detailed Sales Report|Sales|SALES
                8|Invoice-wise Sales Report|Sales|SALES
                9|Item-wise Sales Report|Sales|SALES
                10|Product-wise Sales Report|Sales|PRODUCTS
                11|Category-wise Sales Report|Sales|PRODUCTS
                12|Department-wise Sales Report|Sales|PRODUCTS
                13|Cashier-wise Sales Report|Sales|SALES
                14|Branch-wise Sales Report|Sales|SALES
                15|Payment Method-wise Sales Report|Sales|SALES
                16|Cash Sales Report|Sales|SALES
                17|Credit Sales Report|Sales|SALES
                18|Discount-wise Sales Report|Sales|SALES
                19|Hourly Sales Report|Sales|SALES
                20|Top Selling Products Report|Sales|PRODUCTS
                21|Product Master List Report|Products|PRODUCTS
                22|Product Price List Report|Products|PRODUCTS
                23|Product Barcode List Report|Products|PRODUCTS
                24|Active Products Report|Products|PRODUCTS
                25|Inactive Products Report|Products|PRODUCTS
                26|Product-wise Profit Report|Products|PRODUCTS
                27|Product-wise Margin Report|Products|PRODUCTS
                28|Fast Moving Products Report|Products|PRODUCTS
                29|Slow Moving Products Report|Products|PRODUCTS
                30|Non-Moving Products Report|Products|PRODUCTS
                31|Current Stock Report|Inventory|INVENTORY
                32|Stock Summary Report|Inventory|INVENTORY
                33|Detailed Stock Report|Inventory|INVENTORY
                34|Stock Valuation Report|Inventory|INVENTORY
                35|Opening Stock Report|Inventory|INVENTORY
                36|Closing Stock Report|Inventory|INVENTORY
                37|Stock Movement Report|Inventory|STOCK_MOVEMENTS
                38|Stock Ledger Report|Inventory|STOCK_MOVEMENTS
                39|Low Stock Report|Inventory|INVENTORY
                40|Out of Stock Report|Inventory|INVENTORY
                41|Overstock Report|Inventory|INVENTORY
                42|Stock Adjustment Report|Inventory|STOCK_MOVEMENTS
                43|Wastage Report|Inventory|STOCK_MOVEMENTS
                44|Batch-wise Stock Report|Inventory|INVENTORY
                45|Expired Stock Report|Inventory|INVENTORY
                46|Near Expiry Stock Report|Inventory|INVENTORY
                47|Branch-wise Stock Report|Inventory|INVENTORY
                48|Transfer Stock Report|Inventory|STOCK_MOVEMENTS
                49|Inter-Branch Stock Transfer Report|Inventory|STOCK_MOVEMENTS
                50|Dead Stock Report|Inventory|INVENTORY
                51|Daily Purchase Report|Purchases|PURCHASES
                52|Monthly Purchase Report|Purchases|PURCHASES
                53|Supplier-wise Purchase Report|Purchases|PURCHASES
                54|Product-wise Purchase Report|Purchases|PURCHASES
                55|Purchase Invoice Report|Purchases|PURCHASES
                56|Purchase Return Report|Purchases|RETURNS_PURCHASE
                57|GRN Summary Report|Purchases|PURCHASES
                58|GRN Detailed Report|Purchases|PURCHASES
                59|Pending GRN Report|Purchases|PURCHASES
                60|Last Purchase Price Report|Purchases|PURCHASES
                61|Supplier Master List Report|Suppliers|SUPPLIERS
                62|Supplier Ledger Report|Suppliers|SUPPLIERS
                63|Supplier Account Balance Report|Suppliers|SUPPLIERS
                64|Supplier Outstanding Report|Suppliers|SUPPLIERS
                65|Supplier Payment Report|Suppliers|PURCHASES
                66|Supplier Payment History Report|Suppliers|PURCHASES
                67|Supplier Return Report|Suppliers|RETURNS_PURCHASE
                68|Supplier Due Aging Report|Suppliers|SUPPLIERS
                69|Customer Master List Report|Customers|CUSTOMERS
                70|Customer Purchase History Report|Customers|CUSTOMERS
                71|Customer Credit Balance Report|Customers|CUSTOMERS
                72|Customer Payment Collection Report|Customers|CUSTOMERS
                73|Customer Statement Report|Customers|CUSTOMERS
                74|Loyalty Points Report|Customers|CUSTOMERS
                75|Loyalty Redemption Report|Customers|CUSTOMERS
                76|Customer Due Aging Report|Customers|CUSTOMERS
                77|Sales Return Summary Report|Returns|RETURNS_SALES
                78|Sales Return Detailed Report|Returns|RETURNS_SALES
                79|Purchase Return Summary Report|Returns|RETURNS_PURCHASE
                80|Purchase Return Detailed Report|Returns|RETURNS_PURCHASE
                81|Return Reason Analysis Report|Returns|RETURNS_ANALYTICS
                82|Refund Report|Returns|RETURNS_SALES
                83|Cash Book Report|Finance|CASH_HISTORY
                84|Daily Cash Summary Report|Finance|CASH_HISTORY
                85|Cash In Report|Finance|CASH_HISTORY
                86|Cash Out Report|Finance|CASH_HISTORY
                87|Expense Summary Report|Finance|SUMMARY
                88|Expense Category-wise Report|Finance|SUMMARY
                89|Profit Summary Report|Finance|SUMMARY
                90|Profit and Loss Report|Finance|SUMMARY
                91|Credit Collection Report|Finance|SUMMARY
                92|Cash Flow Report|Finance|CASH_HISTORY
                93|Cashier Shift Summary Report|Cashier|CASH_HISTORY
                94|Cashier Opening Balance Report|Cashier|CASH_PENDING_OPEN
                95|Cashier Closing Balance Report|Cashier|CASH_PENDING_CLOSE
                96|Cashier Short/Over Report|Cashier|CASH_PENDING_CLOSE
                97|Production Summary Report|Production|CONVERSIONS
                98|Raw Material Consumption Report|Production|CONVERSIONS
                99|GIN Detailed Report|Production|CONVERSIONS
                100|GPN Detailed Report|Production|CONVERSIONS
                """;

        List<ReportCatalogItem> items = new ArrayList<>();
        for (String line : data.split("\\R")) {
            String trimmed = line == null ? "" : line.trim();
            if (trimmed.isBlank()) {
                continue;
            }
            String[] parts = trimmed.split("\\|", 4);
            if (parts.length < 4) {
                continue;
            }
            try {
                items.add(new ReportCatalogItem(
                        Integer.parseInt(parts[0].trim()),
                        parts[1].trim(),
                        parts[2].trim(),
                        parts[3].trim()));
            } catch (NumberFormatException ignored) {
                // Skip invalid report catalog rows.
            }
        }
        return items;
    }

    private boolean isInDateRange(String dateTimeText, LocalDate from, LocalDate to) {
        if (from == null && to == null) {
            return true;
        }
        if (dateTimeText == null || dateTimeText.isBlank() || dateTimeText.length() < 10) {
            return false;
        }
        try {
            LocalDate date = LocalDate.parse(dateTimeText.substring(0, 10));
            if (from != null && date.isBefore(from)) {
                return false;
            }
            if (to != null && date.isAfter(to)) {
                return false;
            }
            return true;
        } catch (DateTimeParseException ex) {
            return false;
        }
    }

    private static final class ProductAggregate {
        private BigDecimal qty = BigDecimal.ZERO;
        private BigDecimal revenue = BigDecimal.ZERO;
        private BigDecimal profit = BigDecimal.ZERO;
    }

    private record ReportCatalogItem(int id, String name, String category, String source) {
    }

    private record ReportPreviewData(List<String> columns, List<List<String>> rows) {
    }

    private Node pettyCashPage() {
        VBox root = pageRoot("Cash Register Control",
                "Opening and closing approvals for cashier shift accountability");

        Map<String, Object> today = moduleDataService.getTodaysPettyCash(currentUserId);
        String status = today == null ? "" : Objects.toString(today.get("status"), "");

        if (currentUserCashier) {
            VBox statusCard = new VBox(10);
            statusCard.setPadding(new Insets(18));
            statusCard.getStyleClass().add("module-card");

            Label stateTitle = new Label("Current Shift Status");
            stateTitle.getStyleClass().add("module-title");
            Label stateValue = new Label(status.isBlank() ? "No register entry for today" : status.toUpperCase());
            stateValue.getStyleClass().add("hint");
            statusCard.getChildren().addAll(stateTitle, stateValue);

            if (today != null) {
                statusCard.getChildren().add(new Label("Opening: "
                        + formatMoney(parseMoneyOrZero(Objects.toString(today.get("openingAmount"), "0")))));
                if (today.get("expectedAmount") != null
                        && !Objects.toString(today.get("expectedAmount"), "").isBlank()) {
                    statusCard.getChildren().add(new Label("Expected: "
                            + formatMoney(parseMoneyOrZero(Objects.toString(today.get("expectedAmount"), "0")))));
                }
                if (today.get("difference") != null && !Objects.toString(today.get("difference"), "").isBlank()) {
                    statusCard.getChildren().add(new Label("Difference: "
                            + formatMoney(parseMoneyOrZero(Objects.toString(today.get("difference"), "0")))));
                }
            }
            root.getChildren().add(statusCard);
        }

        if (currentUserCashier && (today == null || "rejected".equalsIgnoreCase(status))) {
            TextField opening = new TextField();
            opening.setPromptText("Opening cash amount");
            TextArea notes = new TextArea();
            notes.setPromptText("Notes (optional)");
            notes.setPrefRowCount(3);

            Button submit = new Button("Submit Opening Cash");
            submit.getStyleClass().add("primary-button");
            submit.setOnAction(event -> {
                try {
                    BigDecimal amount = new BigDecimal(opening.getText().trim());
                    if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                        throw new IllegalArgumentException("Opening amount must be greater than zero.");
                    }
                    moduleActionService.submitPettyCash(currentUserId, amount, notes.getText());
                    info("Submitted", "Waiting for approval from authorized officer.");
                    navigateModule(ModuleId.PETTY_CASH);
                } catch (Exception ex) {
                    error("Submit Failed", ex.getMessage());
                }
            });

            GridPane form = formGrid();
            addFormRow(form, 0, "Cashier", new Label("User #" + currentUserId));
            addFormRow(form, 1, "Date & Time",
                    new Label(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))));
            addFormRow(form, 2, "Opening Amount", opening);
            addFormRow(form, 3, "Notes", notes);
            root.getChildren().add(sectionCard("Open Register", "Mandatory before POS access", form, submit));
        } else if (currentUserCashier && "pending_open".equalsIgnoreCase(status)) {
            root.getChildren().add(sectionCard("Waiting for Approval",
                    "Opening cash submitted. Access remains locked until approved.",
                    new Label("Waiting for approval from authorized officer.")));
        } else if (currentUserCashier && "approved_open".equalsIgnoreCase(status)) {
            Label help = new Label("To end shift, submit close approval from Sales History.");
            Button goSales = new Button("Open Sales History");
            goSales.getStyleClass().add("primary-button");
            goSales.setOnAction(event -> navigateModule(ModuleId.SALES));
            root.getChildren().add(sectionCard("Close Register", "Shift close request moved to Sales History",
                    help, goSales));
        } else if (currentUserCashier && "pending_close".equalsIgnoreCase(status)) {
            root.getChildren().add(sectionCard("Logout Pending Approval",
                    "Close request submitted. Waiting for authorized approval.",
                    new Label("Waiting for approval to close shift.")));
        } else if (currentUserCashier && "approved_close".equalsIgnoreCase(status)) {
            root.getChildren().add(sectionCard("Shift Closed",
                    "Close approval completed. Cashier can now logout.",
                    new Label("Register close approved.")));
        }

        if (hasPermissionCode("petty_cash:approve")) {
            TableView<RowData> pendingOpenTable = simpleTable(
                    List.of("ID", "Cashier", "Amount", "Open Time", "Notes"),
                    List.of());
            pendingOpenTable.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

            Runnable refreshOpen = () -> {
                List<List<String>> rows = new ArrayList<>();
                for (Map<String, Object> rec : moduleDataService.getPendingPettyCashRequests(100)) {
                    rows.add(List.of(
                            Objects.toString(rec.get("id"), ""),
                            Objects.toString(rec.get("cashierName"), ""),
                            formatMoney(parseMoneyOrZero(Objects.toString(rec.get("amount"), "0"))),
                            Objects.toString(rec.get("createdAt"), ""),
                            Objects.toString(rec.get("notes"), "")));
                }
                pendingOpenTable.setItems(FXCollections.observableArrayList(toRows(rows)));
            };

            Button approveOpen = new Button("Approve Open");
            Button rejectOpen = new Button("Reject Open");
            approveOpen.getStyleClass().add("primary-button");
            rejectOpen.getStyleClass().add("danger-button");

            approveOpen.setOnAction(event -> {
                RowData selected = pendingOpenTable.getSelectionModel().getSelectedItem();
                if (selected == null) {
                    error("Selection Required", "Select an opening request first.");
                    return;
                }
                try {
                    Long id = Long.parseLong(valueAt(selected.cells(), 0));
                    String cashierName = valueAt(selected.cells(), 1);
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                    confirm.setTitle("Approve Opening Request");
                    confirm.setHeaderText("Approve cashier: " + cashierName + "?");
                    confirm.setContentText("Only this selected request will be approved.");
                    Optional<ButtonType> decision = confirm.showAndWait();
                    if (decision.isEmpty() || decision.get() != ButtonType.OK) {
                        return;
                    }
                    moduleActionService.approvePettyCash(id, currentUserId);
                    refreshOpen.run();
                    pendingOpenTable.getSelectionModel().clearSelection();
                } catch (Exception ex) {
                    error("Approve Failed", ex.getMessage());
                }
            });

            rejectOpen.setOnAction(event -> {
                RowData selected = pendingOpenTable.getSelectionModel().getSelectedItem();
                if (selected == null) {
                    error("Selection Required", "Select an opening request first.");
                    return;
                }
                try {
                    Long id = Long.parseLong(valueAt(selected.cells(), 0));
                    String cashierName = valueAt(selected.cells(), 1);
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                    confirm.setTitle("Reject Opening Request");
                    confirm.setHeaderText("Reject cashier: " + cashierName + "?");
                    confirm.setContentText("Only this selected request will be rejected.");
                    Optional<ButtonType> decision = confirm.showAndWait();
                    if (decision.isEmpty() || decision.get() != ButtonType.OK) {
                        return;
                    }
                    moduleActionService.rejectPettyCash(id);
                    refreshOpen.run();
                    pendingOpenTable.getSelectionModel().clearSelection();
                } catch (Exception ex) {
                    error("Reject Failed", ex.getMessage());
                }
            });

            refreshOpen.run();
            root.getChildren().add(sectionCard("Pending Open Approvals", "Approve or reject opening cash submissions",
                    pendingOpenTable, new HBox(10, approveOpen, rejectOpen)));
        }

        if (hasPermissionCode("petty_cash:approve_close")) {
            TableView<RowData> pendingCloseTable = simpleTable(
                    List.of("ID", "Cashier", "Opening", "Closing", "Expected", "Difference", "Close Time", "Notes"),
                    List.of());
            pendingCloseTable.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

            Runnable refreshClose = () -> {
                List<List<String>> rows = new ArrayList<>();
                for (Map<String, Object> rec : moduleDataService.getPendingCloseRegisterRequests(100)) {
                    rows.add(List.of(
                            Objects.toString(rec.get("id"), ""),
                            Objects.toString(rec.get("cashierName"), ""),
                            formatMoney(parseMoneyOrZero(Objects.toString(rec.get("opening"), "0"))),
                            formatMoney(parseMoneyOrZero(Objects.toString(rec.get("closing"), "0"))),
                            formatMoney(parseMoneyOrZero(Objects.toString(rec.get("expected"), "0"))),
                            formatMoney(parseMoneyOrZero(Objects.toString(rec.get("difference"), "0"))),
                            Objects.toString(rec.get("closeTime"), ""),
                            Objects.toString(rec.get("notes"), "")));
                }
                pendingCloseTable.setItems(FXCollections.observableArrayList(toRows(rows)));
            };

            Button approveClose = new Button("Approve Close");
            Button rejectClose = new Button("Reject Close");
            approveClose.getStyleClass().add("primary-button");
            rejectClose.getStyleClass().add("danger-button");

            approveClose.setOnAction(event -> {
                RowData selected = pendingCloseTable.getSelectionModel().getSelectedItem();
                if (selected == null) {
                    error("Selection Required", "Select a close request first.");
                    return;
                }
                try {
                    Long id = Long.parseLong(valueAt(selected.cells(), 0));
                    String cashierName = valueAt(selected.cells(), 1);
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                    confirm.setTitle("Approve Close Request");
                    confirm.setHeaderText("Approve close request for cashier: " + cashierName + "?");
                    confirm.setContentText("Only this selected request will be approved.");
                    Optional<ButtonType> decision = confirm.showAndWait();
                    if (decision.isEmpty() || decision.get() != ButtonType.OK) {
                        return;
                    }
                    moduleActionService.approveCloseRegister(id, currentUserId);
                    refreshClose.run();
                    pendingCloseTable.getSelectionModel().clearSelection();
                } catch (Exception ex) {
                    error("Approve Failed", ex.getMessage());
                }
            });

            rejectClose.setOnAction(event -> {
                RowData selected = pendingCloseTable.getSelectionModel().getSelectedItem();
                if (selected == null) {
                    error("Selection Required", "Select a close request first.");
                    return;
                }
                try {
                    Long id = Long.parseLong(valueAt(selected.cells(), 0));
                    String cashierName = valueAt(selected.cells(), 1);
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                    confirm.setTitle("Reject Close Request");
                    confirm.setHeaderText("Reject close request for cashier: " + cashierName + "?");
                    confirm.setContentText("Only this selected request will be rejected.");
                    Optional<ButtonType> decision = confirm.showAndWait();
                    if (decision.isEmpty() || decision.get() != ButtonType.OK) {
                        return;
                    }
                    moduleActionService.rejectCloseRegister(id, currentUserId);
                    refreshClose.run();
                    pendingCloseTable.getSelectionModel().clearSelection();
                } catch (Exception ex) {
                    error("Reject Failed", ex.getMessage());
                }
            });

            refreshClose.run();
            root.getChildren().add(sectionCard("Pending Close Approvals", "Approve or reject logout/close requests",
                    pendingCloseTable, new HBox(10, approveClose, rejectClose)));
        }

        return scrollable(root);
    }

    private Node settingsPage() {
        VBox root = pageRoot("System Settings",
                "Configure business details, POS behavior, inventory controls, security, integrations, and system preferences");

        Map<String, String> existing = moduleDataService.settings();
        boolean canEdit = hasPermissionCode("settings:edit");
        boolean canSensitive = currentUserAdmin && canEdit;

        TextField businessName = new TextField(setting(existing, "company.name", "SmartPOS Demo Store"));
        TextField businessLogoPath = new TextField(setting(existing, "company.logo.path", ""));
        TextArea businessAddress = new TextArea(setting(existing, "company.address", ""));
        TextField businessPhone = new TextField(setting(existing, "company.phone", ""));
        TextField businessEmail = new TextField(setting(existing, "company.email", ""));
        ComboBox<String> currencyCode = new ComboBox<>(
                FXCollections.observableArrayList("LKR", "USD", "EUR", "GBP", "INR"));
        currencyCode.setValue(setting(existing, "currency.code", "USD"));
        TextField currencySymbol = new TextField(
                setting(existing, "currency.symbol", defaultCurrencySymbol(currencyCode.getValue())));
        final String[] lastCurrencyCode = { currencyCode.getValue() };
        currencyCode.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal == null || newVal.isBlank()) {
                return;
            }
            String currentSymbol = valueOrBlank(currencySymbol.getText());
            String previousDefault = defaultCurrencySymbol(lastCurrencyCode[0]);
            if (currentSymbol.isBlank() || currentSymbol.equals(previousDefault)) {
                currencySymbol.setText(defaultCurrencySymbol(newVal));
            }
            lastCurrencyCode[0] = newVal;
        });
        ComboBox<String> timezone = new ComboBox<>(FXCollections.observableArrayList("Asia/Colombo", "UTC",
                "Asia/Kolkata", "Europe/London", "America/New_York"));
        timezone.setValue(setting(existing, "timezone", "Asia/Colombo"));
        ComboBox<String> dateFormat = new ComboBox<>(
                FXCollections.observableArrayList("yyyy-MM-dd", "dd/MM/yyyy", "MM/dd/yyyy"));
        dateFormat.setValue(setting(existing, "date.format", "yyyy-MM-dd"));

        ComboBox<String> defaultPayment = new ComboBox<>(
                FXCollections.observableArrayList("CASH", "CARD", "ONLINE", "E-WALLET"));
        defaultPayment.setValue(setting(existing, "pos.default.payment", "CASH"));
        CheckBox autoPosCashier = new CheckBox("Enable Auto POS Mode for Cashiers");
        autoPosCashier.setSelected(boolSetting(existing, "pos.auto.maximize.cashier", true));
        CheckBox skipDashboardCashier = new CheckBox("Cashier: Skip Dashboard and open POS");
        skipDashboardCashier.setSelected(boolSetting(existing, "pos.skip.dashboard.cashier", true));
        CheckBox discountEnabled = new CheckBox("Enable Discounts");
        discountEnabled.setSelected(boolSetting(existing, "pos.discount.enabled", true));
        CheckBox taxEnabled = new CheckBox("Enable Tax");
        taxEnabled.setSelected(boolSetting(existing, "pos.tax.enabled", false));
        TextField taxRate = new TextField(setting(existing, "tax.rate", "0.00"));
        CheckBox roundOffEnabled = new CheckBox("Enable Round Off");
        roundOffEnabled.setSelected(boolSetting(existing, "pos.roundoff.enabled", false));
        CheckBox receiptShowLogo = new CheckBox("Show Logo on Receipt");
        receiptShowLogo.setSelected(boolSetting(existing, "receipt.show.logo", true));
        CheckBox receiptShowBusiness = new CheckBox("Show Business Details on Receipt");
        receiptShowBusiness.setSelected(boolSetting(existing, "receipt.show.business", true));
        TextArea receiptFooter = new TextArea(setting(existing, "receipt.footer", "Thank you, come again!"));

        CheckBox allowNegativeStock = new CheckBox("Allow Negative Stock");
        allowNegativeStock.setSelected(boolSetting(existing, "stock.allow.negative", false));
        CheckBox lowStockAlerts = new CheckBox("Enable Low Stock Alerts");
        lowStockAlerts.setSelected(boolSetting(existing, "stock.alert.low", true));
        TextField defaultMinStock = new TextField(setting(existing, "stock.default.min", "5"));
        CheckBox conversionEnabled = new CheckBox("Enable Bulk-to-Retail Conversion");
        conversionEnabled.setSelected(boolSetting(existing, "conversion.enabled", true));

        TextField minPasswordLength = new TextField(setting(existing, "security.password.min.length", "8"));
        CheckBox passwordComplexity = new CheckBox("Require Password Complexity");
        passwordComplexity.setSelected(boolSetting(existing, "security.password.complexity", true));
        TextField sessionTimeout = new TextField(setting(existing, "security.session.timeout.minutes", "30"));
        CheckBox activityLogsEnabled = new CheckBox("Enable User Activity Logs");
        activityLogsEnabled.setSelected(boolSetting(existing, "security.activity.logs.enabled", true));

        CheckBox notifyLowStock = new CheckBox("Low Stock Alerts");
        notifyLowStock.setSelected(boolSetting(existing, "notification.low.stock", true));
        CheckBox notifySystem = new CheckBox("System Notifications");
        notifySystem.setSelected(boolSetting(existing, "notification.system", true));
        TextField notifyEmail = new TextField(setting(existing, "notification.email", ""));
        TextField notifySms = new TextField(setting(existing, "notification.sms", ""));

        CheckBox barcodeScannerEnabled = new CheckBox("Barcode Scanner Support");
        barcodeScannerEnabled.setSelected(boolSetting(existing, "integration.barcode.enabled", true));
        TextField receiptPrinter = new TextField(setting(existing, "integration.printer.receipt", "Default Printer"));
        CheckBox paymentGatewayEnabled = new CheckBox("Payment Gateway Integration");
        paymentGatewayEnabled.setSelected(boolSetting(existing, "integration.payment.gateway.enabled", false));
        CheckBox cloudSyncEnabled = new CheckBox("Cloud Sync");
        cloudSyncEnabled.setSelected(boolSetting(existing, "integration.cloud.sync.enabled", false));

        ComboBox<String> language = new ComboBox<>(FXCollections.observableArrayList("English", "Sinhala", "Tamil"));
        language.setValue(setting(existing, "ui.language", "English"));
        ComboBox<String> theme = new ComboBox<>(FXCollections.observableArrayList("LIGHT", "DARK"));
        theme.setValue(setting(existing, "ui.theme", "LIGHT"));
        CheckBox compactUi = new CheckBox("Compact UI Mode");
        compactUi.setSelected(boolSetting(existing, "ui.compact", false));

        businessLogoPath.setPromptText("Logo file path");
        businessAddress.setPromptText("Business address");
        businessAddress.setPrefRowCount(2);
        receiptFooter.setPromptText("Thank you message");
        receiptFooter.setPrefRowCount(2);

        Button chooseLogo = new Button("Choose Logo");
        chooseLogo.setOnAction(event -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Select Business Logo");
            chooser.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg", "*.webp"));
            File file = chooser.showOpenDialog(root.getScene() == null ? null : root.getScene().getWindow());
            if (file == null) {
                return;
            }
            try {
                long fileSizeKb = Files.size(file.toPath()) / 1024;
                if (fileSizeKb > 2048) {
                    error("Invalid Logo", "Logo must be 2MB or less.");
                    return;
                }
            } catch (IOException ex) {
                error("Invalid Logo", ex.getMessage());
                return;
            }
            businessLogoPath.setText(file.getAbsolutePath());
        });

        GridPane generalGrid = formGrid();
        addFormRow(generalGrid, 0, "Business Name", businessName);
        addFormRow(generalGrid, 1, "Logo", new HBox(8, businessLogoPath, chooseLogo));
        addFormRow(generalGrid, 2, "Address", businessAddress);
        addFormRow(generalGrid, 3, "Phone", businessPhone);
        addFormRow(generalGrid, 4, "Email", businessEmail);
        addFormRow(generalGrid, 5, "Currency", currencyCode);
        addFormRow(generalGrid, 6, "Currency Symbol", currencySymbol);
        addFormRow(generalGrid, 7, "Timezone", timezone);
        addFormRow(generalGrid, 8, "Date Format", dateFormat);

        GridPane posGrid = formGrid();
        addFormRow(posGrid, 0, "Default Payment", defaultPayment);
        addFormRow(posGrid, 1, "Tax Percentage", taxRate);
        addFormRow(posGrid, 2, "Receipt Footer", receiptFooter);
        VBox posFlags = new VBox(8, autoPosCashier, skipDashboardCashier, discountEnabled, taxEnabled, roundOffEnabled,
                receiptShowLogo, receiptShowBusiness);
        addFormRow(posGrid, 3, "Options", posFlags);

        GridPane inventoryGrid = formGrid();
        addFormRow(inventoryGrid, 0, "Default Min Stock", defaultMinStock);
        addFormRow(inventoryGrid, 1, "Options", new VBox(8, allowNegativeStock, lowStockAlerts, conversionEnabled));

        GridPane securityGrid = formGrid();
        addFormRow(securityGrid, 0, "Password Min Length", minPasswordLength);
        addFormRow(securityGrid, 1, "Session Timeout (min)", sessionTimeout);
        addFormRow(securityGrid, 2, "Options", new VBox(8, passwordComplexity, activityLogsEnabled));

        GridPane notificationGrid = formGrid();
        addFormRow(notificationGrid, 0, "Notification Email", notifyEmail);
        addFormRow(notificationGrid, 1, "Notification SMS", notifySms);
        addFormRow(notificationGrid, 2, "Options", new VBox(8, notifyLowStock, notifySystem));

        GridPane integrationGrid = formGrid();
        addFormRow(integrationGrid, 0, "Receipt Printer", receiptPrinter);
        addFormRow(integrationGrid, 1, "Options",
                new VBox(8, barcodeScannerEnabled, paymentGatewayEnabled, cloudSyncEnabled));

        GridPane preferenceGrid = formGrid();
        addFormRow(preferenceGrid, 0, "Language", language);
        addFormRow(preferenceGrid, 1, "Theme", theme);
        addFormRow(preferenceGrid, 2, "Options", compactUi);

        Button save = new Button("Save All Settings");
        Button reload = new Button("Reload");
        Button backupNow = new Button("Backup Database");
        Button restoreNow = new Button("Restore Backup");
        Button resetStock = new Button("Reset Stock");
        Button resetSystem = new Button("Reset System Data");

        save.getStyleClass().add("primary-button");
        resetSystem.getStyleClass().add("danger-button");
        resetStock.getStyleClass().add("danger-button");

        save.setDisable(!canEdit);
        chooseLogo.setDisable(!canEdit);
        backupNow.setDisable(!canSensitive);
        restoreNow.setDisable(!canSensitive);
        resetStock.setDisable(!canSensitive);
        resetSystem.setDisable(!canSensitive);

        Runnable doReload = () -> {
            Map<String, String> map = moduleDataService.settings();
            businessName.setText(setting(map, "company.name", ""));
            businessLogoPath.setText(setting(map, "company.logo.path", ""));
            businessAddress.setText(setting(map, "company.address", ""));
            businessPhone.setText(setting(map, "company.phone", ""));
            businessEmail.setText(setting(map, "company.email", ""));
            currencyCode.setValue(setting(map, "currency.code", "USD"));
            currencySymbol.setText(setting(map, "currency.symbol", "$"));
            timezone.setValue(setting(map, "timezone", "Asia/Colombo"));
            dateFormat.setValue(setting(map, "date.format", "yyyy-MM-dd"));
            defaultPayment.setValue(setting(map, "pos.default.payment", "CASH"));
            autoPosCashier.setSelected(boolSetting(map, "pos.auto.maximize.cashier", true));
            skipDashboardCashier.setSelected(boolSetting(map, "pos.skip.dashboard.cashier", true));
            discountEnabled.setSelected(boolSetting(map, "pos.discount.enabled", true));
            taxEnabled.setSelected(boolSetting(map, "pos.tax.enabled", false));
            taxRate.setText(setting(map, "tax.rate", "0.00"));
            roundOffEnabled.setSelected(boolSetting(map, "pos.roundoff.enabled", false));
            receiptShowLogo.setSelected(boolSetting(map, "receipt.show.logo", true));
            receiptShowBusiness.setSelected(boolSetting(map, "receipt.show.business", true));
            receiptFooter.setText(setting(map, "receipt.footer", ""));
            allowNegativeStock.setSelected(boolSetting(map, "stock.allow.negative", false));
            lowStockAlerts.setSelected(boolSetting(map, "stock.alert.low", true));
            defaultMinStock.setText(setting(map, "stock.default.min", "5"));
            conversionEnabled.setSelected(boolSetting(map, "conversion.enabled", true));
            minPasswordLength.setText(setting(map, "security.password.min.length", "8"));
            passwordComplexity.setSelected(boolSetting(map, "security.password.complexity", true));
            sessionTimeout.setText(setting(map, "security.session.timeout.minutes", "30"));
            activityLogsEnabled.setSelected(boolSetting(map, "security.activity.logs.enabled", true));
            notifyLowStock.setSelected(boolSetting(map, "notification.low.stock", true));
            notifySystem.setSelected(boolSetting(map, "notification.system", true));
            notifyEmail.setText(setting(map, "notification.email", ""));
            notifySms.setText(setting(map, "notification.sms", ""));
            barcodeScannerEnabled.setSelected(boolSetting(map, "integration.barcode.enabled", true));
            receiptPrinter.setText(setting(map, "integration.printer.receipt", "Default Printer"));
            paymentGatewayEnabled.setSelected(boolSetting(map, "integration.payment.gateway.enabled", false));
            cloudSyncEnabled.setSelected(boolSetting(map, "integration.cloud.sync.enabled", false));
            language.setValue(setting(map, "ui.language", "English"));
            theme.setValue(setting(map, "ui.theme", "LIGHT"));
            compactUi.setSelected(boolSetting(map, "ui.compact", false));
        };

        save.setOnAction(event -> {
            if (businessName.getText() == null || businessName.getText().trim().isBlank()) {
                error("Validation Failed", "Business name is required.");
                return;
            }
            if (currencyCode.getValue() == null || currencyCode.getValue().isBlank()) {
                error("Validation Failed", "Currency is required.");
                return;
            }
            try {
                new BigDecimal(taxRate.getText().trim());
                Integer.parseInt(minPasswordLength.getText().trim());
                Integer.parseInt(sessionTimeout.getText().trim());
                new BigDecimal(defaultMinStock.getText().trim());
            } catch (Exception ex) {
                error("Validation Failed", "Tax, min password, session timeout, and min stock must be numeric.");
                return;
            }

            Map<String, String> updates = new LinkedHashMap<>();
            updates.put("company.name", valueOrBlank(businessName.getText()));
            updates.put("company.logo.path", valueOrBlank(businessLogoPath.getText()));
            updates.put("company.address", valueOrBlank(businessAddress.getText()));
            updates.put("company.phone", valueOrBlank(businessPhone.getText()));
            updates.put("company.email", valueOrBlank(businessEmail.getText()));
            updates.put("currency.code", valueOrBlank(currencyCode.getValue()));
            updates.put("currency.symbol", valueOrBlank(currencySymbol.getText()));
            updates.put("timezone", valueOrBlank(timezone.getValue()));
            updates.put("date.format", valueOrBlank(dateFormat.getValue()));
            updates.put("pos.default.payment", valueOrBlank(defaultPayment.getValue()));
            updates.put("pos.auto.maximize.cashier", String.valueOf(autoPosCashier.isSelected()));
            updates.put("pos.skip.dashboard.cashier", String.valueOf(skipDashboardCashier.isSelected()));
            updates.put("pos.discount.enabled", String.valueOf(discountEnabled.isSelected()));
            updates.put("pos.tax.enabled", String.valueOf(taxEnabled.isSelected()));
            updates.put("tax.rate", valueOrBlank(taxRate.getText()));
            updates.put("pos.roundoff.enabled", String.valueOf(roundOffEnabled.isSelected()));
            updates.put("receipt.show.logo", String.valueOf(receiptShowLogo.isSelected()));
            updates.put("receipt.show.business", String.valueOf(receiptShowBusiness.isSelected()));
            updates.put("receipt.footer", valueOrBlank(receiptFooter.getText()));
            updates.put("stock.allow.negative", String.valueOf(allowNegativeStock.isSelected()));
            updates.put("stock.alert.low", String.valueOf(lowStockAlerts.isSelected()));
            updates.put("stock.default.min", valueOrBlank(defaultMinStock.getText()));
            updates.put("conversion.enabled", String.valueOf(conversionEnabled.isSelected()));
            updates.put("security.password.min.length", valueOrBlank(minPasswordLength.getText()));
            updates.put("security.password.complexity", String.valueOf(passwordComplexity.isSelected()));
            updates.put("security.session.timeout.minutes", valueOrBlank(sessionTimeout.getText()));
            updates.put("security.activity.logs.enabled", String.valueOf(activityLogsEnabled.isSelected()));
            updates.put("notification.low.stock", String.valueOf(notifyLowStock.isSelected()));
            updates.put("notification.system", String.valueOf(notifySystem.isSelected()));
            updates.put("notification.email", valueOrBlank(notifyEmail.getText()));
            updates.put("notification.sms", valueOrBlank(notifySms.getText()));
            updates.put("integration.barcode.enabled", String.valueOf(barcodeScannerEnabled.isSelected()));
            updates.put("integration.printer.receipt", valueOrBlank(receiptPrinter.getText()));
            updates.put("integration.payment.gateway.enabled", String.valueOf(paymentGatewayEnabled.isSelected()));
            updates.put("integration.cloud.sync.enabled", String.valueOf(cloudSyncEnabled.isSelected()));
            updates.put("ui.language", valueOrBlank(language.getValue()));
            updates.put("ui.theme", valueOrBlank(theme.getValue()));
            updates.put("ui.compact", String.valueOf(compactUi.isSelected()));

            try {
                moduleActionService.saveSettings(updates, currentUserId);
                settingsCache.putAll(updates);
                settingsCacheAtMs = System.currentTimeMillis();
                ThemeManager.applyTheme(setting(updates, "ui.theme", runtimeSetting("ui.theme", "LIGHT")));
                if (onSettingsApplied != null) {
                    onSettingsApplied.run();
                }
                info("Settings Saved", "System settings have been saved successfully.");
            } catch (RuntimeException ex) {
                error("Save Failed", ex.getMessage());
            }
        });

        reload.setOnAction(event -> doReload.run());

        backupNow.setOnAction(event -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Save Database Backup");
            chooser.setInitialFileName("smartpos-backup-"
                    + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".sql");
            File target = chooser.showSaveDialog(root.getScene() == null ? null : root.getScene().getWindow());
            if (target == null) {
                return;
            }
            try {
                runDatabaseBackup(target.toPath());
                info("Backup Complete", "Backup saved to: " + target.getAbsolutePath());
            } catch (Exception ex) {
                error("Backup Failed", ex.getMessage());
            }
        });

        restoreNow.setOnAction(event -> {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Confirm Restore");
            confirm.setHeaderText("Restore database from backup?");
            confirm.setContentText("This may overwrite current data. Continue only if you are sure.");
            Optional<ButtonType> ok = confirm.showAndWait();
            if (ok.isEmpty() || ok.get() != ButtonType.OK) {
                return;
            }

            FileChooser chooser = new FileChooser();
            chooser.setTitle("Open Database Backup");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("SQL Files", "*.sql"));
            File source = chooser.showOpenDialog(root.getScene() == null ? null : root.getScene().getWindow());
            if (source == null) {
                return;
            }
            try {
                runDatabaseRestore(source.toPath());
                info("Restore Complete", "Database restore finished. Restart the app to reload data.");
            } catch (Exception ex) {
                error("Restore Failed", ex.getMessage());
            }
        });

        resetStock.setOnAction(event -> {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Reset Stock");
            confirm.setHeaderText("Reset all stock quantities?");
            confirm.setContentText("This will set all product stock levels to zero and clear stock movement logs.");
            Optional<ButtonType> ok = confirm.showAndWait();
            if (ok.isEmpty() || ok.get() != ButtonType.OK) {
                return;
            }

            try {
                runDatabaseSql(
                        "SET FOREIGN_KEY_CHECKS=0; UPDATE products SET current_stock=0; TRUNCATE TABLE stock_movements; TRUNCATE TABLE stock_adjustments; SET FOREIGN_KEY_CHECKS=1;");
                info("Reset Complete", "Stock quantities and movement logs were reset.");
            } catch (Exception ex) {
                error("Reset Failed", ex.getMessage());
            }
        });

        resetSystem.setOnAction(event -> {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Reset System Data");
            confirm.setHeaderText("Delete operational data?");
            confirm.setContentText(
                    "This will clear sales, purchases, stock logs, products, categories, customers, suppliers, and conversions. Users/roles/settings are kept.");
            Optional<ButtonType> ok = confirm.showAndWait();
            if (ok.isEmpty() || ok.get() != ButtonType.OK) {
                return;
            }

            try {
                runDatabaseSql("""
                        SET FOREIGN_KEY_CHECKS=0;
                        TRUNCATE TABLE sale_payments;
                        TRUNCATE TABLE sale_items;
                        TRUNCATE TABLE sales;
                        TRUNCATE TABLE purchase_items;
                        TRUNCATE TABLE purchases;
                        TRUNCATE TABLE stock_movements;
                        TRUNCATE TABLE stock_adjustments;
                        TRUNCATE TABLE stock_conversions;
                        TRUNCATE TABLE conversion_rules;
                        TRUNCATE TABLE products;
                        TRUNCATE TABLE categories;
                        TRUNCATE TABLE suppliers;
                        TRUNCATE TABLE customers;
                        SET FOREIGN_KEY_CHECKS=1;
                        """);
                info("Reset Complete", "System operational data was cleared.");
            } catch (Exception ex) {
                error("Reset Failed", ex.getMessage());
            }
        });

        HBox topActions = new HBox(10, save, reload, backupNow, restoreNow, resetStock, resetSystem);
        topActions.getStyleClass().add("module-actions");

        if (!canEdit) {
            Label lockMsg = new Label("You have view-only access for settings.");
            lockMsg.getStyleClass().add("form-subtext");
            root.getChildren().add(lockMsg);
        }

        root.getChildren().addAll(
                sectionCard("General Settings", "Business information, currency, timezone, and date format",
                        generalGrid),
                sectionCard("POS Settings", "Sales behavior, tax/discount options, and receipt preferences", posGrid),
                sectionCard("Inventory Settings", "Stock behavior and conversion controls", inventoryGrid),
                sectionCard("User & Security Settings", "Password policy, session timeout, and activity logs",
                        securityGrid),
                sectionCard("Notification Settings", "Low stock/system alerts and channels", notificationGrid),
                sectionCard("Integration Settings", "Barcode, printer, gateway, and cloud sync options",
                        integrationGrid),
                sectionCard("System Preferences", "Language, theme, and UI mode", preferenceGrid),
                sectionCard("Backup, Restore & Reset", "Sensitive operations restricted to administrators",
                        topActions));
        return scrollable(root);
    }

    private Node productManagementPage() {
        VBox root = pageRoot("Product Management", "Manage products, pricing, stock, and bulk-to-retail setup");

        TextField search = new TextField();
        search.setPromptText("Search by name or barcode");
        search.getStyleClass().add("search-field");

        ComboBox<String> categoryFilter = new ComboBox<>(FXCollections.observableArrayList("ALL"));
        categoryFilter.setValue("ALL");

        ComboBox<String> typeFilter = new ComboBox<>(
                FXCollections.observableArrayList("ALL", "NORMAL", "BULK", "PACKED"));
        typeFilter.setValue("ALL");

        ComboBox<String> stockFilter = new ComboBox<>(
                FXCollections.observableArrayList("ALL", "IN_STOCK", "LOW", "OUT_OF_STOCK"));
        stockFilter.setValue("ALL");

        ComboBox<String> statusFilter = new ComboBox<>(FXCollections.observableArrayList("ALL", "ACTIVE", "INACTIVE"));
        statusFilter.setValue("ACTIVE");

        Button add = new Button("Add New Item");
        Button edit = new Button("Edit");
        Button view = new Button("View");
        Button delete = new Button("Delete");
        add.getStyleClass().add("primary-button");
        delete.getStyleClass().add("danger-button");
        applyPermissionVisibility(add, "products:add");
        applyPermissionVisibility(edit, "products:edit");
        applyPermissionVisibility(delete, "products:delete");

        HBox filters = new HBox(10, search, categoryFilter, typeFilter, stockFilter, statusFilter, add, edit, view,
                delete);
        filters.getStyleClass().add("module-actions");
        HBox.setHgrow(search, Priority.ALWAYS);

        List<String> columns = List.of(
                "Code",
                "Product Name",
                "Barcode",
                "Category",
                "Type",
                "Unit",
                "Selling Price",
                "Cost Price",
                "Current Stock",
                "Min Stock",
                "Status");

        TableView<RowData> table = simpleTable(columns, List.of());

        final List<List<String>>[] allRows = new List[] { List.of() };

        Runnable applyFilters = () -> {
            String searchTerm = search.getText() == null ? "" : search.getText().trim().toLowerCase();
            String category = categoryFilter.getValue() == null ? "ALL" : categoryFilter.getValue();
            String type = typeFilter.getValue() == null ? "ALL" : typeFilter.getValue();
            String stock = stockFilter.getValue() == null ? "ALL" : stockFilter.getValue();
            String status = statusFilter.getValue() == null ? "ALL" : statusFilter.getValue();

            List<List<String>> filtered = new ArrayList<>();
            for (List<String> row : allRows[0]) {
                String code = row.size() > 0 ? row.get(0) : "";
                String name = row.size() > 1 ? row.get(1) : "";
                String barcode = row.size() > 2 ? row.get(2) : "";
                String categoryName = row.size() > 3 ? row.get(3) : "";
                String productType = row.size() > 4 ? row.get(4) : "";
                BigDecimal currentStock = parseMoneyOrZero(row.size() > 8 ? row.get(8) : "0");
                BigDecimal minStock = parseMoneyOrZero(row.size() > 9 ? row.get(9) : "0");
                String rowStatus = row.size() > 10 ? row.get(10) : "";

                boolean matchesSearch = searchTerm.isBlank()
                        || code.toLowerCase().contains(searchTerm)
                        || name.toLowerCase().contains(searchTerm)
                        || barcode.toLowerCase().contains(searchTerm);
                if (!matchesSearch) {
                    continue;
                }

                if (!"ALL".equalsIgnoreCase(category) && !category.equalsIgnoreCase(categoryName)) {
                    continue;
                }

                if (!"ALL".equalsIgnoreCase(type) && !type.equalsIgnoreCase(productType)) {
                    continue;
                }

                if (!"ALL".equalsIgnoreCase(status) && !status.equalsIgnoreCase(rowStatus)) {
                    continue;
                }

                if (!"ALL".equalsIgnoreCase(stock)) {
                    boolean outOfStock = currentStock.compareTo(BigDecimal.ZERO) <= 0;
                    boolean lowStock = !outOfStock && currentStock.compareTo(minStock) <= 0;
                    boolean inStock = currentStock.compareTo(minStock) > 0;

                    if ("OUT_OF_STOCK".equalsIgnoreCase(stock) && !outOfStock) {
                        continue;
                    }
                    if ("LOW".equalsIgnoreCase(stock) && !lowStock) {
                        continue;
                    }
                    if ("IN_STOCK".equalsIgnoreCase(stock) && !inStock) {
                        continue;
                    }
                }

                filtered.add(row);
            }
            table.setItems(FXCollections.observableArrayList(toRows(filtered)));
        };

        Runnable refreshData = () -> {
            List<List<String>> rows = moduleDataService.rowsFor(ModuleId.PRODUCTS, 5000);
            allRows[0] = rows;

            List<String> categories = new ArrayList<>();
            categories.add("ALL");
            for (List<String> row : rows) {
                if (row.size() > 3) {
                    String category = row.get(3);
                    if (!category.isBlank() && !categories.contains(category)) {
                        categories.add(category);
                    }
                }
            }
            categoryFilter.setItems(FXCollections.observableArrayList(categories));
            if (categoryFilter.getValue() == null || !categories.contains(categoryFilter.getValue())) {
                categoryFilter.setValue("ALL");
            }

            applyFilters.run();
        };

        search.textProperty().addListener((obs, oldVal, newVal) -> applyFilters.run());
        categoryFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters.run());
        typeFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters.run());
        stockFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters.run());
        statusFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters.run());

        add.setOnAction(event -> {
            try {
                List<String> values = promptFieldsForModule(ModuleId.PRODUCTS, null);
                if (values == null) {
                    return;
                }
                moduleActionService.addRecord(ModuleId.PRODUCTS, values, currentUserId);
                refreshData.run();
                info("Success", "Product saved successfully.");
            } catch (RuntimeException ex) {
                error("Add Failed", ex.getMessage());
            }
        });

        edit.setOnAction(event -> {
            RowData selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                error("Selection Required", "Select a product first.");
                return;
            }

            try {
                List<String> defaults = productDefaultsFromRow(selected.cells());
                List<String> values = promptFieldsForModule(ModuleId.PRODUCTS, defaults);
                if (values == null) {
                    return;
                }
                moduleActionService.updateRecord(ModuleId.PRODUCTS, selected.cells().get(0), values, currentUserId);
                refreshData.run();
                info("Success", "Product updated successfully.");
            } catch (RuntimeException ex) {
                error("Update Failed", ex.getMessage());
            }
        });

        view.setOnAction(event -> {
            RowData selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                error("Selection Required", "Select a product first.");
                return;
            }

            StringBuilder text = new StringBuilder();
            text.append("Code: ").append(valueAt(selected.cells(), 0)).append("\n");
            text.append("Name: ").append(valueAt(selected.cells(), 1)).append("\n");
            text.append("Barcode: ").append(valueAt(selected.cells(), 2)).append("\n");
            text.append("Category: ").append(valueAt(selected.cells(), 3)).append("\n");
            text.append("Type: ").append(valueAt(selected.cells(), 4)).append("\n");
            text.append("Unit: ").append(valueAt(selected.cells(), 5)).append("\n");
            text.append("Selling Price: ").append(valueAt(selected.cells(), 6)).append("\n");
            text.append("Cost Price: ").append(valueAt(selected.cells(), 7)).append("\n");
            text.append("Current Stock: ").append(valueAt(selected.cells(), 8)).append("\n");
            text.append("Min Stock: ").append(valueAt(selected.cells(), 9)).append("\n");
            text.append("Status: ").append(valueAt(selected.cells(), 10));
            info("Product Details", text.toString());
        });

        delete.setOnAction(event -> {
            RowData selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                error("Selection Required", "Select a product first.");
                return;
            }

            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Confirm Deactivate");
            confirm.setHeaderText("Deactivate selected product?");
            Optional<ButtonType> result = confirm.showAndWait();
            if (result.isEmpty() || result.get() != ButtonType.OK) {
                return;
            }

            try {
                String productCode = valueAt(selected.cells(), 0);
                if (productCode.isBlank()) {
                    error("Delete Failed", "Selected row does not have a valid product code.");
                    return;
                }
                moduleActionService.deleteRecord(ModuleId.PRODUCTS, productCode, currentUserId);
                refreshData.run();
                info("Success", "Product deactivated successfully.");
            } catch (RuntimeException ex) {
                error("Delete Failed", ex.getMessage());
            }
        });

        refreshData.run();

        VBox card = sectionCard("Product Catalog", "Create, update, filter, and manage all products", filters, table);
        root.getChildren().add(card);
        return scrollable(root);
    }

    private Node productionManagementPage() {
        VBox root = pageRoot("Production Management",
                "Raw material usage, finished goods creation, costing, wastage, batch control, and approvals");

        Label todayCount = new Label("Today: 0");
        Label weekCount = new Label("Week: 0");
        Label monthCount = new Label("Month: 0");
        Label totalRawUsed = new Label("Raw Used: 0");
        Label totalFinished = new Label("Finished Qty: 0");
        Label totalWastage = new Label("Wastage: 0");
        Label totalCost = new Label("Cost: 0.00");
        Label profitEst = new Label("Est. Profit: 0.00");

        List<Label> dashboardChips = List.of(todayCount, weekCount, monthCount, totalRawUsed, totalFinished,
                totalWastage, totalCost, profitEst);
        for (Label chip : dashboardChips) {
            chip.getStyleClass().add("item-stock-box");
        }
        FlowPane dashboardStats = new FlowPane(10, 10);
        dashboardStats.getChildren().addAll(dashboardChips);

        TextField productionId = new TextField();
        productionId.setEditable(false);
        productionId.getStyleClass().addAll("readonly-field", "item-input");

        TextField batchNo = new TextField();
        batchNo.setEditable(false);
        batchNo.getStyleClass().addAll("readonly-field", "item-input");

        TextField productionDate = new TextField();
        productionDate.setPromptText("yyyy-MM-dd");
        productionDate.getStyleClass().add("item-input");

        TextField productionTime = new TextField();
        productionTime.setPromptText("HH:mm");
        productionTime.getStyleClass().add("item-input");

        ComboBox<String> productionType = new ComboBox<>(
                FXCollections.observableArrayList("Manufacturing", "Repacking", "Conversion"));
        productionType.setValue("Manufacturing");
        productionType.getStyleClass().add("item-input");

        ComboBox<String> status = new ComboBox<>(FXCollections.observableArrayList("Draft", "Completed", "Cancelled"));
        status.setValue("Draft");
        status.getStyleClass().add("item-input");

        TextField finishedCode = new TextField();
        finishedCode.getStyleClass().add("item-input");
        finishedCode.setPromptText("Existing product code or leave blank to create");
        TextField finishedName = new TextField();
        finishedName.getStyleClass().add("item-input");
        TextField finishedBarcode = new TextField();
        finishedBarcode.getStyleClass().add("item-input");
        TextField finishedCategory = new TextField();
        finishedCategory.getStyleClass().add("item-input");
        TextField finishedUnit = new TextField("unit");
        finishedUnit.getStyleClass().add("item-input");
        TextField sellingUnit = new TextField("unit");
        sellingUnit.getStyleClass().add("item-input");
        TextField qtyToProduce = new TextField("0");
        qtyToProduce.getStyleClass().add("item-input");
        TextField packedDate = new TextField();
        packedDate.setPromptText("yyyy-MM-dd");
        packedDate.getStyleClass().add("item-input");
        TextField expiryDate = new TextField();
        expiryDate.setPromptText("yyyy-MM-dd");
        expiryDate.getStyleClass().add("item-input");
        TextField imagePath = new TextField();
        imagePath.setEditable(false);
        imagePath.getStyleClass().add("item-input");
        Button browseImage = new Button("Upload Image");
        browseImage.getStyleClass().add("primary-button");
        TextArea notes = new TextArea();
        notes.setPrefRowCount(2);
        notes.getStyleClass().add("item-input");

        TextField rawSearch = new TextField();
        rawSearch.setPromptText("Search raw material by code/name/barcode");
        rawSearch.getStyleClass().add("search-field");
        ComboBox<String> rawLookup = new ComboBox<>();
        rawLookup.setPromptText("Select raw material");
        rawLookup.getStyleClass().add("item-input");
        HBox.setHgrow(rawLookup, Priority.ALWAYS);
        TextField rawCode = new TextField();
        rawCode.getStyleClass().add("item-input");
        rawCode.setEditable(false);
        TextField rawName = new TextField();
        rawName.getStyleClass().add("item-input");
        rawName.setEditable(false);
        TextField rawAvailable = new TextField();
        rawAvailable.getStyleClass().add("item-input");
        rawAvailable.setEditable(false);
        TextField rawUnit = new TextField();
        rawUnit.getStyleClass().add("item-input");
        rawUnit.setEditable(false);
        TextField rawQtyRequired = new TextField("0");
        rawQtyRequired.getStyleClass().add("item-input");
        TextField rawUnitCost = new TextField("0");
        rawUnitCost.getStyleClass().add("item-input");
        Button addRaw = new Button("Add Raw Material");
        addRaw.getStyleClass().add("primary-button");

        TableView<RowData> rawTable = simpleTable(
                List.of("Code", "Name", "Avail.", "Unit", "Qty Required", "Cost/Unit", "Total Cost"),
                List.of());
        rawTable.setPrefHeight(180);

        TextField packagingCost = new TextField("0");
        packagingCost.getStyleClass().add("item-input");
        TextField laborCost = new TextField("0");
        laborCost.getStyleClass().add("item-input");
        TextField transportCost = new TextField("0");
        transportCost.getStyleClass().add("item-input");
        TextField utilityCost = new TextField("0");
        utilityCost.getStyleClass().add("item-input");
        TextField otherCost = new TextField("0");
        otherCost.getStyleClass().add("item-input");
        TextField rawMaterialCost = new TextField("0");
        rawMaterialCost.setEditable(false);
        rawMaterialCost.getStyleClass().addAll("readonly-field", "item-input");
        TextField totalProductionCost = new TextField("0");
        totalProductionCost.setEditable(false);
        totalProductionCost.getStyleClass().addAll("readonly-field", "item-input");
        TextField costPerUnit = new TextField("0");
        costPerUnit.setEditable(false);
        costPerUnit.getStyleClass().addAll("readonly-field", "item-input");
        TextField suggestedSellingPrice = new TextField("0");
        suggestedSellingPrice.getStyleClass().add("item-input");
        TextField profitMargin = new TextField("0");
        profitMargin.getStyleClass().add("item-input");

        TextField wastageQty = new TextField("0");
        wastageQty.getStyleClass().add("item-input");
        ComboBox<String> wastageType = new ComboBox<>(
                FXCollections.observableArrayList("Damaged During Production", "Loss During Packing",
                        "Expired Material Used", "Shrinkage", "Spillage", "Other"));
        wastageType.setValue("Damaged During Production");
        wastageType.getStyleClass().add("item-input");
        TextField wastageReason = new TextField();
        wastageReason.getStyleClass().add("item-input");

        TextField staffName = new TextField();
        staffName.getStyleClass().add("item-input");
        TextField branchName = new TextField("Main Branch");
        branchName.getStyleClass().add("item-input");
        TextField approvedBy = new TextField();
        approvedBy.getStyleClass().add("item-input");

        Button saveDraft = new Button("Save Draft");
        Button completeProduction = new Button("Complete Production");
        Button markCancelled = new Button("Cancel Production");
        Button editRecord = new Button("Edit");
        Button deleteRecord = new Button("Delete");
        Button clearForm = new Button("Clear / Reset");
        Button printPreview = new Button("Print");
        Button addNew = new Button("Add New Item");
        saveDraft.getStyleClass().add("primary-button");
        completeProduction.getStyleClass().add("primary-button");
        deleteRecord.getStyleClass().add("danger-button");
        addNew.getStyleClass().add("primary-button");

        applyPermissionVisibility(saveDraft, "production:add");
        applyPermissionVisibility(completeProduction, "production:complete");
        applyPermissionVisibility(markCancelled, "production:cancel");
        applyPermissionVisibility(editRecord, "production:edit");
        applyPermissionVisibility(deleteRecord, "production:delete");
        applyPermissionVisibility(printPreview, "production:print");

        GridPane infoGrid = new GridPane();
        infoGrid.setHgap(8);
        infoGrid.setVgap(6);
        int r = 0;
        r = addCompactFormRow(infoGrid, r, "Production ID", productionId);
        r = addCompactFormRow(infoGrid, r, "Batch Number", batchNo);
        r = addCompactFormRow(infoGrid, r, "Production Date", productionDate);
        r = addCompactFormRow(infoGrid, r, "Production Time", productionTime);
        r = addCompactFormRow(infoGrid, r, "Production Type", productionType);
        addCompactFormRow(infoGrid, r, "Status", status);

        GridPane finishedGrid = new GridPane();
        finishedGrid.setHgap(8);
        finishedGrid.setVgap(6);
        int f = 0;
        f = addCompactFormRow(finishedGrid, f, "Finished Product Code", finishedCode);
        f = addCompactFormRow(finishedGrid, f, "Finished Product Name", finishedName);
        f = addCompactFormRow(finishedGrid, f, "Barcode", finishedBarcode);
        f = addCompactFormRow(finishedGrid, f, "Category", finishedCategory);
        f = addCompactFormRow(finishedGrid, f, "Product Unit", finishedUnit);
        f = addCompactFormRow(finishedGrid, f, "Selling Unit", sellingUnit);
        f = addCompactFormRow(finishedGrid, f, "Quantity to Produce", qtyToProduce);
        f = addCompactFormRow(finishedGrid, f, "Packed Date", packedDate);
        f = addCompactFormRow(finishedGrid, f, "Expiry Date", expiryDate);
        f = addCompactFormRow(finishedGrid, f, "Image", new HBox(8, imagePath, browseImage));
        addCompactFormRow(finishedGrid, f, "Notes", notes);

        HBox rawSearchRow = new HBox(8, rawSearch, rawLookup, addRaw);
        HBox.setHgrow(rawSearch, Priority.ALWAYS);
        GridPane rawGrid = new GridPane();
        rawGrid.setHgap(8);
        rawGrid.setVgap(6);
        int rr = 0;
        rr = addCompactFormRow(rawGrid, rr, "Lookup", rawSearchRow);
        rr = addCompactFormRow(rawGrid, rr, "Raw Code", rawCode);
        rr = addCompactFormRow(rawGrid, rr, "Raw Name", rawName);
        rr = addCompactFormRow(rawGrid, rr, "Available Stock", rawAvailable);
        rr = addCompactFormRow(rawGrid, rr, "Unit", rawUnit);
        rr = addCompactFormRow(rawGrid, rr, "Qty Required", rawQtyRequired);
        addCompactFormRow(rawGrid, rr, "Cost / Unit", rawUnitCost);

        GridPane costingGrid = new GridPane();
        costingGrid.setHgap(8);
        costingGrid.setVgap(6);
        int c = 0;
        c = addCompactFormRow(costingGrid, c, "Raw Material Cost", rawMaterialCost);
        c = addCompactFormRow(costingGrid, c, "Packaging Cost", packagingCost);
        c = addCompactFormRow(costingGrid, c, "Labor Cost", laborCost);
        c = addCompactFormRow(costingGrid, c, "Transport Cost", transportCost);
        c = addCompactFormRow(costingGrid, c, "Utility Cost", utilityCost);
        c = addCompactFormRow(costingGrid, c, "Other Extra Cost", otherCost);
        c = addCompactFormRow(costingGrid, c, "Total Production Cost", totalProductionCost);
        c = addCompactFormRow(costingGrid, c, "Cost Per Unit", costPerUnit);
        c = addCompactFormRow(costingGrid, c, "Suggested Selling Price", suggestedSellingPrice);
        addCompactFormRow(costingGrid, c, "Profit Margin %", profitMargin);

        GridPane extraGrid = new GridPane();
        extraGrid.setHgap(8);
        extraGrid.setVgap(6);
        int x = 0;
        x = addCompactFormRow(extraGrid, x, "Wastage Qty", wastageQty);
        x = addCompactFormRow(extraGrid, x, "Wastage Type", wastageType);
        x = addCompactFormRow(extraGrid, x, "Wastage Reason", wastageReason);
        x = addCompactFormRow(extraGrid, x, "Staff/User", staffName);
        x = addCompactFormRow(extraGrid, x, "Branch", branchName);
        addCompactFormRow(extraGrid, x, "Approved By", approvedBy);

        HBox actionRow = new HBox(8, saveDraft, completeProduction, markCancelled, editRecord, deleteRecord,
                printPreview, clearForm, addNew);
        actionRow.getStyleClass().add("module-actions");

        TableView<RowData> historyTable = simpleTable(
                List.of("Production ID", "Batch", "Date", "Type", "Status", "Finished Product", "Qty",
                        "Raw Items", "Total Cost", "Wastage", "Staff", "Approved By"),
                List.of());

        TextField historySearch = new TextField();
        historySearch.setPromptText("Filter by production id, batch, product, staff");
        historySearch.getStyleClass().add("search-field");
        ComboBox<String> typeFilter = new ComboBox<>(
                FXCollections.observableArrayList("ALL", "Manufacturing", "Repacking", "Conversion"));
        typeFilter.setValue("ALL");
        ComboBox<String> statusFilter = new ComboBox<>(
                FXCollections.observableArrayList("ALL", "Draft", "Completed", "Cancelled"));
        statusFilter.setValue("ALL");
        HBox historyFilterRow = new HBox(8, historySearch, typeFilter, statusFilter);
        HBox.setHgrow(historySearch, Priority.ALWAYS);

        VBox detailsTab = new VBox(10,
                sectionCard("Production Information", "Batch header and workflow state", infoGrid),
                sectionCard("Finished Product Details", "Target output item for billing and stock", finishedGrid),
                sectionCard("Raw Material Details", "Search and add all ingredients/components", rawGrid, rawTable),
                sectionCard("Costing Details", "Cost breakdown and profit estimation", costingGrid),
                sectionCard("Wastage and Additional Information", "Wastage classification and approvals", extraGrid),
                actionRow);

        VBox historyTab = new VBox(10,
                sectionCard("Production History", "Track all production batches and statuses", historyFilterRow,
                        historyTable));

        VBox insightsTab = new VBox(10,
                sectionCard("Insights", "Production performance, wastage and low-stock watch",
                        dashboardStats,
                        new Label("Low raw material alerts are triggered while adding rows and on completion."),
                        new Label("Completed productions update stock automatically with movement logging."),
                        new Label("Cancelled completed productions reverse stock movements safely.")));

        VBox searchTab = new VBox(10,
                sectionCard("Search & Batch", "Find by batch number, expiry or finished product",
                        historyFilterRow, historyTable));

        TabPane tabs = new TabPane();
        tabs.getStyleClass().add("item-tab-pane");
        Tab details = new Tab("Details", detailsTab);
        Tab history = new Tab("History", historyTab);
        Tab insights = new Tab("Insights", insightsTab);
        Tab searchTabNode = new Tab("Search", searchTab);
        details.setClosable(false);
        history.setClosable(false);
        insights.setClosable(false);
        searchTabNode.setClosable(false);
        tabs.getTabs().addAll(details, history, insights, searchTabNode);

        final Map<String, ProductLookup> rawLookupMap = new LinkedHashMap<>();
        final List<List<String>>[] allRows = new List[] { List.of() };
        final String[] editingKey = new String[] { "" };

        Runnable recalcCosts = () -> {
            BigDecimal rawCost = BigDecimal.ZERO;
            for (RowData row : rawTable.getItems()) {
                rawCost = rawCost.add(parseMoneyOrZero(valueAt(row.cells(), 6)));
            }
            rawMaterialCost.setText(rawCost.setScale(2, RoundingMode.HALF_UP).toPlainString());
            BigDecimal total = rawCost
                    .add(parseMoneyOrZero(packagingCost.getText()))
                    .add(parseMoneyOrZero(laborCost.getText()))
                    .add(parseMoneyOrZero(transportCost.getText()))
                    .add(parseMoneyOrZero(utilityCost.getText()))
                    .add(parseMoneyOrZero(otherCost.getText()));
            totalProductionCost.setText(total.setScale(2, RoundingMode.HALF_UP).toPlainString());
            BigDecimal qty = parseMoneyOrZero(qtyToProduce.getText());
            if (qty.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal cpu = total.divide(qty, 4, RoundingMode.HALF_UP);
                costPerUnit.setText(cpu.setScale(2, RoundingMode.HALF_UP).toPlainString());
                if (parseMoneyOrZero(suggestedSellingPrice.getText()).compareTo(BigDecimal.ZERO) > 0) {
                    BigDecimal margin = parseMoneyOrZero(suggestedSellingPrice.getText())
                            .subtract(cpu)
                            .divide(cpu.max(BigDecimal.ONE), 4, RoundingMode.HALF_UP)
                            .multiply(BigDecimal.valueOf(100));
                    profitMargin.setText(margin.setScale(2, RoundingMode.HALF_UP).toPlainString());
                }
            } else {
                costPerUnit.setText("0.00");
            }
        };

        Consumer<List<String>> loadRecord = row -> {
            if (row == null || row.isEmpty()) {
                return;
            }
            editingKey[0] = valueAt(row, 0);
            productionId.setText(valueAt(row, 0));
            batchNo.setText(valueAt(row, 1));
            String dateTime = valueAt(row, 2);
            String[] dt = dateTime.split(" ");
            productionDate.setText(dt.length > 0 ? dt[0] : "");
            productionTime.setText(dt.length > 1 ? dt[1] : "");
            productionType.setValue(valueAt(row, 3).isBlank() ? "Manufacturing" : valueAt(row, 3));
            status.setValue(valueAt(row, 4).isBlank() ? "Draft" : valueAt(row, 4));
            finishedCode.setText(valueAt(row, 5));
            finishedName.setText(valueAt(row, 6));
            qtyToProduce.setText(valueAt(row, 7));
            totalProductionCost.setText(valueAt(row, 9));
            wastageQty.setText(valueAt(row, 10));
            staffName.setText(valueAt(row, 11));
            approvedBy.setText(valueAt(row, 12));
            branchName.setText(valueAt(row, 13));
            expiryDate.setText(valueAt(row, 14));
            notes.setText(valueAt(row, 15));

            rawTable.getItems().clear();
            String rawBlob = valueAt(row, 16);
            if (!rawBlob.isBlank()) {
                String[] lines = rawBlob.split("\\n");
                for (String line : lines) {
                    String[] p = line.split("\\|");
                    if (p.length >= 6) {
                        BigDecimal total = parseMoneyOrZero(p[4]).multiply(parseMoneyOrZero(p[5]));
                        rawTable.getItems().add(new RowData(List.of(
                                p[0], p[1], p[2], p[3], p[4], p[5],
                                total.setScale(2, RoundingMode.HALF_UP).toPlainString())));
                    }
                }
            }
            finishedBarcode.setText(valueAt(row, 17));
            finishedCategory.setText(valueAt(row, 18));
            finishedUnit.setText(valueAt(row, 19));
            packedDate.setText(valueAt(row, 20));
            imagePath.setText(valueAt(row, 21));
            packagingCost.setText(valueAt(row, 22));
            laborCost.setText(valueAt(row, 23));
            transportCost.setText(valueAt(row, 24));
            utilityCost.setText(valueAt(row, 25));
            otherCost.setText(valueAt(row, 26));
            wastageType.setValue(valueAt(row, 27).isBlank() ? wastageType.getValue() : valueAt(row, 27));
            wastageReason.setText(valueAt(row, 28));
            suggestedSellingPrice.setText(valueAt(row, 29));
            profitMargin.setText(valueAt(row, 30));
            sellingUnit.setText(valueAt(row, 31));
            recalcCosts.run();
            tabs.getSelectionModel().select(details);
        };

        Runnable resetForm = () -> {
            editingKey[0] = "";
            productionId.setText("AUTO");
            batchNo.setText("AUTO");
            LocalDateTime now = LocalDateTime.now();
            productionDate.setText(now.toLocalDate().toString());
            productionTime.setText(now.toLocalTime().withSecond(0).withNano(0).toString());
            productionType.setValue("Manufacturing");
            status.setValue("Draft");
            finishedCode.clear();
            finishedName.clear();
            finishedBarcode.clear();
            finishedCategory.clear();
            finishedUnit.setText("unit");
            sellingUnit.setText("unit");
            qtyToProduce.setText("0");
            packedDate.clear();
            expiryDate.clear();
            imagePath.clear();
            notes.clear();
            rawSearch.clear();
            rawLookup.getItems().clear();
            rawCode.clear();
            rawName.clear();
            rawAvailable.clear();
            rawUnit.clear();
            rawQtyRequired.setText("0");
            rawUnitCost.setText("0");
            rawTable.getItems().clear();
            packagingCost.setText("0");
            laborCost.setText("0");
            transportCost.setText("0");
            utilityCost.setText("0");
            otherCost.setText("0");
            rawMaterialCost.setText("0");
            totalProductionCost.setText("0");
            costPerUnit.setText("0");
            suggestedSellingPrice.setText("0");
            profitMargin.setText("0");
            wastageQty.setText("0");
            wastageType.setValue("Damaged During Production");
            wastageReason.clear();
            staffName.clear();
            branchName.setText("Main Branch");
            approvedBy.clear();
        };

        Runnable refreshData = () -> {
            List<List<String>> rows = moduleDataService.rowsFor(ModuleId.PRODUCTION, 5000);
            allRows[0] = rows;
            historyTable.setItems(FXCollections.observableArrayList(toRows(rows)));

            LocalDate now = LocalDate.now();
            BigDecimal rawUsed = BigDecimal.ZERO;
            BigDecimal finishedQty = BigDecimal.ZERO;
            BigDecimal wastage = BigDecimal.ZERO;
            BigDecimal cost = BigDecimal.ZERO;
            BigDecimal profit = BigDecimal.ZERO;
            int today = 0;
            int week = 0;
            int month = 0;
            for (List<String> row : rows) {
                String dateText = valueAt(row, 2);
                LocalDate date = now;
                if (!dateText.isBlank()) {
                    try {
                        date = LocalDate.parse(dateText.substring(0, 10));
                    } catch (RuntimeException ignored) {
                        date = now;
                    }
                }
                if (date.equals(now)) {
                    today++;
                }
                if (!date.isBefore(now.minusDays(6))) {
                    week++;
                }
                if (date.getYear() == now.getYear() && date.getMonth() == now.getMonth()) {
                    month++;
                }
                rawUsed = rawUsed.add(parseMoneyOrZero(valueAt(row, 8)));
                finishedQty = finishedQty.add(parseMoneyOrZero(valueAt(row, 7)));
                wastage = wastage.add(parseMoneyOrZero(valueAt(row, 10)));
                cost = cost.add(parseMoneyOrZero(valueAt(row, 9)));
                BigDecimal qty = parseMoneyOrZero(valueAt(row, 7));
                BigDecimal suggested = parseMoneyOrZero(valueAt(row, 29));
                BigDecimal unitCost = qty.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO
                        : parseMoneyOrZero(valueAt(row, 9)).divide(qty, 4, RoundingMode.HALF_UP);
                profit = profit.add(suggested.subtract(unitCost).multiply(qty));
            }

            todayCount.setText("Today: " + today);
            weekCount.setText("Week: " + week);
            monthCount.setText("Month: " + month);
            totalRawUsed.setText("Raw Used: " + rawUsed.stripTrailingZeros().toPlainString());
            totalFinished.setText("Finished Qty: " + finishedQty.stripTrailingZeros().toPlainString());
            totalWastage.setText("Wastage: " + wastage.stripTrailingZeros().toPlainString());
            totalCost.setText("Cost: " + cost.setScale(2, RoundingMode.HALF_UP).toPlainString());
            profitEst.setText("Est. Profit: " + profit.setScale(2, RoundingMode.HALF_UP).toPlainString());
        };

        Runnable applyFilters = () -> {
            String q = historySearch.getText() == null ? "" : historySearch.getText().trim().toLowerCase();
            String tf = typeFilter.getValue() == null ? "ALL" : typeFilter.getValue();
            String sf = statusFilter.getValue() == null ? "ALL" : statusFilter.getValue();

            List<List<String>> filtered = new ArrayList<>();
            for (List<String> row : allRows[0]) {
                String haystack = (valueAt(row, 0) + " " + valueAt(row, 1) + " " + valueAt(row, 6) + " "
                        + valueAt(row, 11)).toLowerCase();
                if (!q.isBlank() && !haystack.contains(q)) {
                    continue;
                }
                if (!"ALL".equalsIgnoreCase(tf) && !tf.equalsIgnoreCase(valueAt(row, 3))) {
                    continue;
                }
                if (!"ALL".equalsIgnoreCase(sf) && !sf.equalsIgnoreCase(valueAt(row, 4))) {
                    continue;
                }
                filtered.add(row);
            }
            historyTable.setItems(FXCollections.observableArrayList(toRows(filtered)));
        };

        rawSearch.textProperty().addListener((obs, oldVal, newVal) -> {
            rawLookupMap.clear();
            rawLookup.getItems().clear();
            List<ProductLookup> matches = moduleDataService.searchProducts(newVal, 15);
            for (ProductLookup p : matches) {
                String label = p.productCode() + " | " + p.name() + " | Stock "
                        + p.currentStock().stripTrailingZeros().toPlainString();
                rawLookupMap.put(label, p);
                rawLookup.getItems().add(label);
            }
        });

        rawLookup.valueProperty().addListener((obs, oldVal, newVal) -> {
            ProductLookup p = rawLookupMap.get(newVal);
            if (p == null) {
                return;
            }
            rawCode.setText(p.productCode());
            rawName.setText(p.name());
            rawAvailable.setText(p.currentStock().stripTrailingZeros().toPlainString());
            rawUnit.setText(p.unit());
            rawUnitCost.setText(p.sellingPrice().setScale(2, RoundingMode.HALF_UP).toPlainString());
        });

        addRaw.setOnAction(event -> {
            if (rawCode.getText() == null || rawCode.getText().isBlank()) {
                error("Raw Material Required", "Search and select a raw material first.");
                return;
            }
            BigDecimal available = parseMoneyOrZero(rawAvailable.getText());
            BigDecimal required = parseMoneyOrZero(rawQtyRequired.getText());
            BigDecimal costUnit = parseMoneyOrZero(rawUnitCost.getText());
            if (required.compareTo(BigDecimal.ZERO) <= 0) {
                error("Invalid Quantity", "Raw material quantity must be greater than zero.");
                return;
            }
            if (required.compareTo(available) > 0) {
                error("Low Raw Material Stock", "Requested quantity exceeds available stock.");
                return;
            }
            BigDecimal total = required.multiply(costUnit).setScale(2, RoundingMode.HALF_UP);
            rawTable.getItems().add(new RowData(List.of(
                    rawCode.getText().trim(),
                    valueOrBlank(rawName.getText()),
                    available.stripTrailingZeros().toPlainString(),
                    valueOrBlank(rawUnit.getText()),
                    required.stripTrailingZeros().toPlainString(),
                    costUnit.setScale(2, RoundingMode.HALF_UP).toPlainString(),
                    total.toPlainString())));
            recalcCosts.run();
            rawQtyRequired.setText("0");
        });

        browseImage.setOnAction(event -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Select Finished Product Image");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                    "Image Files", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp", "*.webp"));
            File selected = chooser.showOpenDialog(root.getScene() == null ? null : root.getScene().getWindow());
            if (selected != null) {
                imagePath.setText(selected.getAbsolutePath());
            }
        });

        for (TextField tf : List.of(packagingCost, laborCost, transportCost, utilityCost, otherCost, qtyToProduce,
                suggestedSellingPrice)) {
            tf.textProperty().addListener((obs, oldVal, newVal) -> recalcCosts.run());
        }

        historySearch.textProperty().addListener((obs, oldVal, newVal) -> applyFilters.run());
        typeFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters.run());
        statusFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters.run());

        Runnable saveWithStatus = () -> {
            String statusValue = status.getValue() == null ? "Draft" : status.getValue();
            if (productionDate.getText() == null || productionDate.getText().isBlank()) {
                error("Validation Failed", "Production date is required.");
                return;
            }
            if (finishedName.getText() == null || finishedName.getText().isBlank()) {
                error("Validation Failed", "Finished product name is required.");
                return;
            }
            BigDecimal qty = parseMoneyOrZero(qtyToProduce.getText());
            if (qty.compareTo(BigDecimal.ZERO) <= 0) {
                error("Validation Failed", "Quantity to produce must be greater than zero.");
                return;
            }
            if (rawTable.getItems().isEmpty()) {
                error("Validation Failed", "Add at least one raw material row.");
                return;
            }

            if (!expiryDate.getText().isBlank() && !productionDate.getText().isBlank()) {
                try {
                    LocalDate prod = LocalDate.parse(productionDate.getText().trim());
                    LocalDate exp = LocalDate.parse(expiryDate.getText().trim());
                    if (exp.isBefore(prod)) {
                        error("Validation Failed", "Expiry date cannot be earlier than production date.");
                        return;
                    }
                } catch (RuntimeException ex) {
                    error("Validation Failed", "Dates must use yyyy-MM-dd format.");
                    return;
                }
            }

            StringBuilder rawBlob = new StringBuilder();
            for (RowData row : rawTable.getItems()) {
                if (rawBlob.length() > 0) {
                    rawBlob.append("\n");
                }
                rawBlob.append(valueAt(row.cells(), 0)).append("|")
                        .append(valueAt(row.cells(), 1)).append("|")
                        .append(valueAt(row.cells(), 2)).append("|")
                        .append(valueAt(row.cells(), 3)).append("|")
                        .append(valueAt(row.cells(), 4)).append("|")
                        .append(valueAt(row.cells(), 5));
            }

            String dateTime = productionDate.getText().trim() + " "
                    + (productionTime.getText() == null || productionTime.getText().isBlank()
                            ? "00:00"
                            : productionTime.getText().trim());

            List<String> values = new ArrayList<>();
            values.add(valueOrBlank(productionId.getText()));
            values.add(valueOrBlank(batchNo.getText()));
            values.add(dateTime);
            values.add(valueOrBlank(productionType.getValue()));
            values.add(statusValue);
            values.add(valueOrBlank(finishedCode.getText()));
            values.add(valueOrBlank(finishedName.getText()));
            values.add(valueOrBlank(finishedBarcode.getText()));
            values.add(valueOrBlank(finishedCategory.getText()));
            values.add(valueOrBlank(finishedUnit.getText()));
            values.add(qty.stripTrailingZeros().toPlainString());
            values.add(valueOrBlank(sellingUnit.getText()));
            values.add(valueOrBlank(packedDate.getText()));
            values.add(valueOrBlank(expiryDate.getText()));
            values.add(valueOrBlank(imagePath.getText()));
            values.add(valueOrBlank(notes.getText()));
            values.add(rawBlob.toString());
            values.add(valueOrBlank(packagingCost.getText()));
            values.add(valueOrBlank(laborCost.getText()));
            values.add(valueOrBlank(transportCost.getText()));
            values.add(valueOrBlank(utilityCost.getText()));
            values.add(valueOrBlank(otherCost.getText()));
            values.add(valueOrBlank(wastageQty.getText()));
            values.add(valueOrBlank(wastageType.getValue()));
            values.add(valueOrBlank(wastageReason.getText()));
            values.add(valueOrBlank(branchName.getText()));
            values.add(valueOrBlank(approvedBy.getText()));
            values.add(valueOrBlank(suggestedSellingPrice.getText()));
            values.add(valueOrBlank(profitMargin.getText()));
            values.add(valueOrBlank(rawMaterialCost.getText()));
            values.add(valueOrBlank(totalProductionCost.getText()));
            values.add(valueOrBlank(staffName.getText()));

            try {
                if (editingKey[0] == null || editingKey[0].isBlank()) {
                    moduleActionService.addRecord(ModuleId.PRODUCTION, values, currentUserId);
                    info("Saved", "Production record saved.");
                } else {
                    moduleActionService.updateRecord(ModuleId.PRODUCTION, editingKey[0], values, currentUserId);
                    info("Updated", "Production record updated.");
                }
                refreshData.run();
                applyFilters.run();
                resetForm.run();
            } catch (RuntimeException ex) {
                error("Save Failed", ex.getMessage());
            }
        };

        saveDraft.setOnAction(event -> {
            status.setValue("Draft");
            saveWithStatus.run();
        });

        completeProduction.setOnAction(event -> {
            status.setValue("Completed");
            saveWithStatus.run();
        });

        markCancelled.setOnAction(event -> {
            if (editingKey[0] == null || editingKey[0].isBlank()) {
                error("Selection Required", "Load a production record from history first.");
                return;
            }
            status.setValue("Cancelled");
            saveWithStatus.run();
        });

        editRecord.setOnAction(event -> {
            RowData selected = historyTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                error("Selection Required", "Select a production record from history.");
                return;
            }
            loadRecord.accept(selected.cells());
        });

        deleteRecord.setOnAction(event -> {
            RowData selected = historyTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                error("Selection Required", "Select a production record from history.");
                return;
            }
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Delete Production");
            confirm.setHeaderText("Delete production record " + valueAt(selected.cells(), 0) + "?");
            Optional<ButtonType> ok = confirm.showAndWait();
            if (ok.isEmpty() || ok.get() != ButtonType.OK) {
                return;
            }
            try {
                moduleActionService.deleteRecord(ModuleId.PRODUCTION, valueAt(selected.cells(), 0), currentUserId);
                refreshData.run();
                applyFilters.run();
                resetForm.run();
                info("Deleted", "Production record deleted.");
            } catch (RuntimeException ex) {
                error("Delete Failed", ex.getMessage());
            }
        });

        printPreview.setOnAction(event -> {
            StringBuilder body = new StringBuilder();
            body.append("Company: ").append(runtimeSettings().getOrDefault("company.name", "SmartPOS")).append("\n");
            body.append("Branch: ").append(valueOrBlank(branchName.getText())).append("\n");
            body.append("Production ID: ").append(valueOrBlank(productionId.getText())).append("\n");
            body.append("Batch: ").append(valueOrBlank(batchNo.getText())).append("\n");
            body.append("Date: ").append(valueOrBlank(productionDate.getText())).append(" ")
                    .append(valueOrBlank(productionTime.getText())).append("\n");
            body.append("Finished Product: ").append(valueOrBlank(finishedName.getText())).append("\n");
            body.append("Qty Produced: ").append(valueOrBlank(qtyToProduce.getText())).append("\n");
            body.append("Total Cost: ").append(valueOrBlank(totalProductionCost.getText())).append("\n");
            body.append("Wastage: ").append(valueOrBlank(wastageQty.getText())).append("\n");
            body.append("Prepared By: ").append(valueOrBlank(staffName.getText())).append("\n");
            body.append("Approved By: ").append(valueOrBlank(approvedBy.getText())).append("\n\n");
            body.append("Raw Materials\n");
            for (RowData row : rawTable.getItems()) {
                body.append("- ").append(valueAt(row.cells(), 0)).append(" | ")
                        .append(valueAt(row.cells(), 1)).append(" | Qty ")
                        .append(valueAt(row.cells(), 4)).append(" | Cost ")
                        .append(valueAt(row.cells(), 6)).append("\n");
            }
            body.append("\nSignature: ______________________________");

            Alert preview = new Alert(Alert.AlertType.INFORMATION);
            preview.setTitle("Production Print Preview");
            preview.setHeaderText("Print-ready production receipt / usage sheet");
            TextArea area = new TextArea(body.toString());
            area.setWrapText(true);
            area.setEditable(false);
            area.setPrefRowCount(24);
            preview.getDialogPane().setContent(area);
            preview.getDialogPane().setPrefWidth(760);
            preview.showAndWait();
        });

        clearForm.setOnAction(event -> resetForm.run());
        addNew.setOnAction(event -> resetForm.run());

        historyTable.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                RowData selected = historyTable.getSelectionModel().getSelectedItem();
                if (selected != null) {
                    loadRecord.accept(selected.cells());
                }
            }
        });

        resetForm.run();
        refreshData.run();
        applyFilters.run();

        root.getChildren().addAll(
                sectionCard("Production Dashboard", "Daily / weekly / monthly production and cost summary",
                        dashboardStats),
                tabs);
        return scrollable(root);
    }

    private Button navButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("item-nav-button");
        return button;
    }

    private TextField itemField() {
        TextField field = new TextField();
        field.getStyleClass().add("item-input");
        return field;
    }

    private TextField itemField(String value) {
        TextField field = itemField();
        field.setText(value);
        return field;
    }

    private int addCompactFormRow(GridPane grid, int row, String labelText, Node field) {
        Label label = new Label(labelText);
        label.getStyleClass().add("item-label-highlight");
        grid.add(label, 0, row);
        grid.add(field, 1, row);
        GridPane.setHgrow(field, Priority.ALWAYS);
        return row + 1;
    }

    private List<String> productDefaultsFromRow(List<String> row) {
        return List.of(
                valueAt(row, 0), // Product ID
                valueAt(row, 1), // Product Name
                valueAt(row, 2), // Barcode
                valueAt(row, 3), // Category
                "", // Sub Category
                "", // Brand
                "", // Supplier
                valueAt(row, 5), // Unit Type
                valueAt(row, 5), // Purchase Unit
                valueAt(row, 5), // Sales Unit
                valueAt(row, 7), // Cost Price
                valueAt(row, 6), // Selling Price
                valueAt(row, 6), // Wholesale Price
                valueAt(row, 8), // Opening Stock
                valueAt(row, 8), // Current Stock
                valueAt(row, 9), // Minimum Stock Level
                valueAt(row, 9), // Reorder Level
                "", // Expiry Date
                "", // Manufacturing Date
                "", // Batch Number
                "0", // Tax / VAT
                "0", // Discount
                "", // Product Image
                valueAt(row, 10), // Active / Inactive Status
                "", // Description
                valueAt(row, 4), // Product Type
                "", // Linked Bulk Product Code
                "1" // Conversion Ratio
        );
    }

    private String valueAt(List<String> row, int index) {
        if (row == null || index < 0 || index >= row.size()) {
            return "";
        }
        return row.get(index);
    }

    private BigDecimal parseMoneyOrZero(String value) {
        if (value == null || value.isBlank()) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(value.trim());
        } catch (NumberFormatException ex) {
            return BigDecimal.ZERO;
        }
    }

    private boolean isValidBarcodeValue(String value) {
        if (value == null || value.isBlank()) {
            return true;
        }
        return value.matches("^[A-Za-z0-9._-]{3,64}$");
    }

    private boolean barcodeExistsInRows(List<List<String>> rows, String barcode, String ignoreCode) {
        if (barcode == null || barcode.isBlank() || rows == null || rows.isEmpty()) {
            return false;
        }
        String normalized = barcode.trim();
        for (List<String> row : rows) {
            String rowCode = valueAt(row, 0);
            if (ignoreCode != null && !ignoreCode.isBlank() && ignoreCode.equalsIgnoreCase(rowCode)) {
                continue;
            }
            if (normalized.equalsIgnoreCase(valueAt(row, 2))) {
                return true;
            }
        }
        return false;
    }

    private Node categoriesManagementPage() {
        VBox root = pageRoot("Categories Management", "Create, update, and manage product categories");

        TextField search = new TextField();
        search.setPromptText("Search by category name");
        search.getStyleClass().add("search-field");

        ComboBox<String> statusFilter = new ComboBox<>(FXCollections.observableArrayList("ALL", "ACTIVE", "INACTIVE"));
        statusFilter.setValue("ACTIVE");

        Button add = new Button("Add");
        Button edit = new Button("Edit");
        Button view = new Button("View");
        Button delete = new Button("Deactivate");
        add.getStyleClass().add("primary-button");
        delete.getStyleClass().add("danger-button");
        applyPermissionVisibility(add, "categories:add");
        applyPermissionVisibility(edit, "categories:edit");
        applyPermissionVisibility(delete, "categories:delete");

        HBox filters = new HBox(10, search, statusFilter, add, edit, view, delete);
        filters.getStyleClass().add("module-actions");
        HBox.setHgrow(search, Priority.ALWAYS);

        List<String> columns = List.of("Category Name", "Description", "Products", "Status");
        TableView<RowData> table = simpleTable(columns, List.of());

        final List<List<String>>[] allRows = new List[] { List.of() };

        Runnable applyFilters = () -> {
            String searchTerm = search.getText() == null ? "" : search.getText().trim().toLowerCase();
            String status = statusFilter.getValue() == null ? "ALL" : statusFilter.getValue();

            List<List<String>> filtered = new ArrayList<>();
            for (List<String> row : allRows[0]) {
                String name = row.size() > 0 ? row.get(0) : "";
                String rowStatus = row.size() > 3 ? row.get(3) : "";

                boolean matchesSearch = searchTerm.isBlank() || name.toLowerCase().contains(searchTerm);
                if (!matchesSearch) {
                    continue;
                }

                if (!"ALL".equalsIgnoreCase(status) && !status.equalsIgnoreCase(rowStatus)) {
                    continue;
                }

                filtered.add(row);
            }
            table.setItems(FXCollections.observableArrayList(toRows(filtered)));
        };

        Runnable refreshData = () -> {
            List<List<String>> rows = moduleDataService.rowsFor(ModuleId.CATEGORIES, 500);
            allRows[0] = rows;
            applyFilters.run();
        };

        search.textProperty().addListener((obs, oldVal, newVal) -> applyFilters.run());
        statusFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters.run());

        add.setOnAction(event -> {
            try {
                List<String> values = promptFieldsForModule(ModuleId.CATEGORIES, null);
                if (values == null) {
                    return;
                }
                validateCategoryPayload(values);
                moduleActionService.addRecord(ModuleId.CATEGORIES, values, currentUserId);
                refreshData.run();
                info("Success", "Category saved successfully.");
            } catch (RuntimeException ex) {
                error("Add Failed", ex.getMessage());
            }
        });

        edit.setOnAction(event -> {
            RowData selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                error("Selection Required", "Select a category first.");
                return;
            }

            try {
                List<String> defaults = categoryDefaultsFromRow(selected.cells());
                List<String> values = promptFieldsForModule(ModuleId.CATEGORIES, defaults);
                if (values == null) {
                    return;
                }
                validateCategoryPayload(values);
                moduleActionService.updateRecord(ModuleId.CATEGORIES, selected.cells().get(0), values, currentUserId);
                refreshData.run();
                info("Success", "Category updated successfully.");
            } catch (RuntimeException ex) {
                error("Update Failed", ex.getMessage());
            }
        });

        view.setOnAction(event -> {
            RowData selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                error("Selection Required", "Select a category first.");
                return;
            }

            StringBuilder text = new StringBuilder();
            text.append("Name: ").append(valueAt(selected.cells(), 0)).append("\n");
            text.append("Description: ").append(valueAt(selected.cells(), 1)).append("\n");
            text.append("Products: ").append(valueAt(selected.cells(), 2)).append("\n");
            text.append("Status: ").append(valueAt(selected.cells(), 3));
            info("Category Details", text.toString());
        });

        delete.setOnAction(event -> {
            RowData selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                error("Selection Required", "Select a category first.");
                return;
            }

            String categoryName = valueAt(selected.cells(), 0);
            String productCount = valueAt(selected.cells(), 2);

            if (!productCount.equals("0")) {
                error("Cannot Deactivate", "This category has " + productCount
                        + " active product(s). Reassign or deactivate products first.");
                return;
            }

            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Confirm Deactivate");
            confirm.setHeaderText("Deactivate selected category?");
            Optional<ButtonType> result = confirm.showAndWait();
            if (result.isEmpty() || result.get() != ButtonType.OK) {
                return;
            }

            try {
                moduleActionService.deleteRecord(ModuleId.CATEGORIES, categoryName, currentUserId);
                refreshData.run();
                info("Success", "Category deactivated successfully.");
            } catch (RuntimeException ex) {
                error("Delete Failed", ex.getMessage());
            }
        });

        refreshData.run();

        VBox card = sectionCard("Category Catalog", "Create, update, and manage all product categories", filters,
                table);
        root.getChildren().add(card);
        return scrollable(root);
    }

    private List<String> categoryDefaultsFromRow(List<String> row) {
        return List.of(
                valueAt(row, 0),
                valueAt(row, 1),
                valueAt(row, 3));
    }

    private void validateCategoryPayload(List<String> values) {
        if (values.isEmpty()) {
            throw new IllegalArgumentException("Category name is required.");
        }
        String name = values.get(0).trim();
        if (name.isBlank()) {
            throw new IllegalArgumentException("Category name cannot be empty.");
        }
        if (name.length() > 100) {
            throw new IllegalArgumentException("Category name cannot exceed 100 characters.");
        }
    }

    private Node suppliersManagementPage() {
        VBox root = pageRoot("Suppliers Management", "Manage vendor information and track purchase history");

        TextField search = new TextField();
        search.setPromptText("Search by name or phone");
        search.getStyleClass().add("search-field");

        ComboBox<String> statusFilter = new ComboBox<>(FXCollections.observableArrayList("ALL", "ACTIVE", "INACTIVE"));
        statusFilter.setValue("ACTIVE");

        Button add = new Button("Add");
        Button edit = new Button("Edit");
        Button view = new Button("View");
        Button delete = new Button("Deactivate");
        add.getStyleClass().add("primary-button");
        delete.getStyleClass().add("danger-button");
        applyPermissionVisibility(add, "suppliers:add");
        applyPermissionVisibility(edit, "suppliers:edit");
        applyPermissionVisibility(delete, "suppliers:delete");

        HBox filters = new HBox(10, search, statusFilter, add, edit, view, delete);
        filters.getStyleClass().add("module-actions");
        HBox.setHgrow(search, Priority.ALWAYS);

        List<String> columns = List.of("Code", "Supplier", "Phone", "Email", "Purchase Total", "Status");
        TableView<RowData> table = simpleTable(columns, List.of());

        final List<List<String>>[] allRows = new List[] { List.of() };

        Runnable applyFilters = () -> {
            String searchTerm = search.getText() == null ? "" : search.getText().trim().toLowerCase();
            String status = statusFilter.getValue() == null ? "ALL" : statusFilter.getValue();

            List<List<String>> filtered = new ArrayList<>();
            for (List<String> row : allRows[0]) {
                String code = row.size() > 0 ? row.get(0) : "";
                String name = row.size() > 1 ? row.get(1) : "";
                String phone = row.size() > 2 ? row.get(2) : "";
                String rowStatus = row.size() > 5 ? row.get(5) : "";

                boolean matchesSearch = searchTerm.isBlank()
                        || code.toLowerCase().contains(searchTerm)
                        || name.toLowerCase().contains(searchTerm)
                        || phone.toLowerCase().contains(searchTerm);
                if (!matchesSearch) {
                    continue;
                }

                if (!"ALL".equalsIgnoreCase(status) && !status.equalsIgnoreCase(rowStatus)) {
                    continue;
                }

                filtered.add(row);
            }
            table.setItems(FXCollections.observableArrayList(toRows(filtered)));
        };

        Runnable refreshData = () -> {
            List<List<String>> rows = moduleDataService.rowsFor(ModuleId.SUPPLIERS, 500);
            allRows[0] = rows;
            applyFilters.run();
        };

        search.textProperty().addListener((obs, oldVal, newVal) -> applyFilters.run());
        statusFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters.run());

        add.setOnAction(event -> {
            try {
                List<String> values = promptFieldsForModule(ModuleId.SUPPLIERS, null);
                if (values == null) {
                    return;
                }
                moduleActionService.addRecord(ModuleId.SUPPLIERS, values, currentUserId);
                refreshData.run();
                info("Success", "Supplier saved successfully.");
            } catch (RuntimeException ex) {
                error("Add Failed", ex.getMessage());
            }
        });

        edit.setOnAction(event -> {
            RowData selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                error("Selection Required", "Select a supplier first.");
                return;
            }

            try {
                List<String> defaults = supplierDefaultsFromRow(selected.cells());
                List<String> values = promptFieldsForModule(ModuleId.SUPPLIERS, defaults);
                if (values == null) {
                    return;
                }
                moduleActionService.updateRecord(ModuleId.SUPPLIERS, selected.cells().get(0), values, currentUserId);
                refreshData.run();
                info("Success", "Supplier updated successfully.");
            } catch (RuntimeException ex) {
                error("Update Failed", ex.getMessage());
            }
        });

        view.setOnAction(event -> {
            RowData selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                error("Selection Required", "Select a supplier first.");
                return;
            }

            StringBuilder text = new StringBuilder();
            text.append("Code: ").append(valueAt(selected.cells(), 0)).append("\n");
            text.append("Name: ").append(valueAt(selected.cells(), 1)).append("\n");
            text.append("Phone: ").append(valueAt(selected.cells(), 2)).append("\n");
            text.append("Email: ").append(valueAt(selected.cells(), 3)).append("\n");
            text.append("Purchase Total: $").append(valueAt(selected.cells(), 4)).append("\n");
            text.append("Status: ").append(valueAt(selected.cells(), 5));
            info("Supplier Details", text.toString());
        });

        delete.setOnAction(event -> {
            RowData selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                error("Selection Required", "Select a supplier first.");
                return;
            }

            String supplierCode = valueAt(selected.cells(), 0);
            if (supplierCode.isBlank()) {
                error("Delete Failed", "Selected row does not have a valid supplier code.");
                return;
            }

            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Confirm Deactivate");
            confirm.setHeaderText("Deactivate selected supplier?");
            confirm.setContentText("Suppliers with purchase history cannot be deactivated.");
            Optional<ButtonType> result = confirm.showAndWait();
            if (result.isEmpty() || result.get() != ButtonType.OK) {
                return;
            }

            try {
                moduleActionService.deleteRecord(ModuleId.SUPPLIERS, supplierCode, currentUserId);
                refreshData.run();
                info("Success", "Supplier deactivated successfully.");
            } catch (RuntimeException ex) {
                error("Delete Failed", ex.getMessage());
            }
        });

        refreshData.run();

        VBox card = sectionCard("Supplier Catalog", "Manage vendor information and track purchases", filters, table);
        root.getChildren().add(card);
        return scrollable(root);
    }

    private List<String> supplierDefaultsFromRow(List<String> row) {
        return List.of(
                valueAt(row, 0),
                valueAt(row, 1),
                "",
                valueAt(row, 2),
                valueAt(row, 3),
                "",
                "",
                valueAt(row, 5));
    }

    private Node customersManagementPage() {
        VBox root = pageRoot("Customers Management", "Manage customer information and track purchase history");

        TextField search = new TextField();
        search.setPromptText("Search by name or phone");
        search.getStyleClass().add("search-field");

        ComboBox<String> statusFilter = new ComboBox<>(FXCollections.observableArrayList("ALL", "ACTIVE", "INACTIVE"));
        statusFilter.setValue("ACTIVE");

        Button add = new Button("Add");
        Button edit = new Button("Edit");
        Button view = new Button("View");
        Button delete = new Button("Deactivate");
        add.getStyleClass().add("primary-button");
        delete.getStyleClass().add("danger-button");
        applyPermissionVisibility(add, "customers:add");
        applyPermissionVisibility(edit, "customers:edit");
        applyPermissionVisibility(delete, "customers:delete");

        HBox filters = new HBox(10, search, statusFilter, add, edit, view, delete);
        filters.getStyleClass().add("module-actions");
        HBox.setHgrow(search, Priority.ALWAYS);

        List<String> columns = List.of("Code", "Customer", "Phone", "Email", "Total Purchases", "Total Spent",
                "Last Purchase", "Status");
        TableView<RowData> table = simpleTable(columns, List.of());

        final List<List<String>>[] allRows = new List[] { List.of() };

        Runnable applyFilters = () -> {
            String searchTerm = search.getText() == null ? "" : search.getText().trim().toLowerCase();
            String status = statusFilter.getValue() == null ? "ALL" : statusFilter.getValue();

            List<List<String>> filtered = new ArrayList<>();
            for (List<String> row : allRows[0]) {
                String code = row.size() > 0 ? row.get(0) : "";
                String name = row.size() > 1 ? row.get(1) : "";
                String phone = row.size() > 2 ? row.get(2) : "";
                String rowStatus = row.size() > 7 ? row.get(7) : "";

                boolean matchesSearch = searchTerm.isBlank()
                        || code.toLowerCase().contains(searchTerm)
                        || name.toLowerCase().contains(searchTerm)
                        || phone.toLowerCase().contains(searchTerm);
                if (!matchesSearch) {
                    continue;
                }

                if (!"ALL".equalsIgnoreCase(status) && !status.equalsIgnoreCase(rowStatus)) {
                    continue;
                }

                filtered.add(row);
            }
            table.setItems(FXCollections.observableArrayList(toRows(filtered)));
        };

        Runnable refreshData = () -> {
            List<List<String>> rows = moduleDataService.rowsFor(ModuleId.CUSTOMERS, 500);
            allRows[0] = rows;
            applyFilters.run();
        };

        search.textProperty().addListener((obs, oldVal, newVal) -> applyFilters.run());
        statusFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters.run());

        add.setOnAction(event -> {
            try {
                List<String> values = promptFieldsForModule(ModuleId.CUSTOMERS, null);
                if (values == null) {
                    return;
                }
                moduleActionService.addRecord(ModuleId.CUSTOMERS, values, currentUserId);
                refreshData.run();
                info("Success", "Customer saved successfully.");
            } catch (RuntimeException ex) {
                error("Add Failed", ex.getMessage());
            }
        });

        edit.setOnAction(event -> {
            RowData selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                error("Selection Required", "Select a customer first.");
                return;
            }

            try {
                List<String> defaults = customerDefaultsFromRow(selected.cells());
                List<String> values = promptFieldsForModule(ModuleId.CUSTOMERS, defaults);
                if (values == null) {
                    return;
                }
                moduleActionService.updateRecord(ModuleId.CUSTOMERS, valueAt(selected.cells(), 0), values,
                        currentUserId);
                refreshData.run();
                info("Success", "Customer updated successfully.");
            } catch (RuntimeException ex) {
                error("Update Failed", ex.getMessage());
            }
        });

        view.setOnAction(event -> {
            RowData selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                error("Selection Required", "Select a customer first.");
                return;
            }

            StringBuilder text = new StringBuilder();
            text.append("Code: ").append(valueAt(selected.cells(), 0)).append("\n");
            text.append("Name: ").append(valueAt(selected.cells(), 1)).append("\n");
            text.append("Phone: ").append(valueAt(selected.cells(), 2)).append("\n");
            text.append("Email: ").append(valueAt(selected.cells(), 3)).append("\n");
            text.append("Total Purchases: ").append(valueAt(selected.cells(), 4)).append("\n");
            text.append("Total Spent: $").append(valueAt(selected.cells(), 5)).append("\n");
            text.append("Last Purchase: ").append(valueAt(selected.cells(), 6)).append("\n");
            text.append("Status: ").append(valueAt(selected.cells(), 7));
            info("Customer Details", text.toString());
        });

        delete.setOnAction(event -> {
            RowData selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                error("Selection Required", "Select a customer first.");
                return;
            }

            String customerCode = valueAt(selected.cells(), 0);
            if (customerCode.isBlank()) {
                error("Delete Failed", "Selected row does not have a valid customer code.");
                return;
            }

            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Confirm Deactivate");
            confirm.setHeaderText("Deactivate selected customer?");
            confirm.setContentText("Customers with sales history cannot be deactivated.");
            Optional<ButtonType> result = confirm.showAndWait();
            if (result.isEmpty() || result.get() != ButtonType.OK) {
                return;
            }

            try {
                moduleActionService.deleteRecord(ModuleId.CUSTOMERS, customerCode, currentUserId);
                refreshData.run();
                info("Success", "Customer deactivated successfully.");
            } catch (RuntimeException ex) {
                error("Delete Failed", ex.getMessage());
            }
        });

        refreshData.run();

        VBox card = sectionCard("Customer Registry", "Track customer purchases and balances", filters, table);
        root.getChildren().add(card);
        return scrollable(root);
    }

    private List<String> customerDefaultsFromRow(List<String> row) {
        return List.of(
                valueAt(row, 0),
                valueAt(row, 1),
                valueAt(row, 2),
                valueAt(row, 3),
                "",
                valueAt(row, 7));
    }

    private Node usersManagementPage() {
        VBox root = pageRoot("Users Management", "Manage users, roles, and module/action permissions");

        TextField search = new TextField();
        search.setPromptText("Search by name, username, or email");
        search.getStyleClass().add("search-field");

        ComboBox<String> roleFilter = new ComboBox<>();
        roleFilter.setItems(FXCollections.observableArrayList("ALL"));
        roleFilter.setValue("ALL");

        ComboBox<String> statusFilter = new ComboBox<>(FXCollections.observableArrayList("ALL", "ACTIVE", "INACTIVE"));
        statusFilter.setValue("ALL");

        Button add = new Button("Add User");
        Button edit = new Button("Edit User");
        Button view = new Button("View User");
        Button toggleStatus = new Button("Deactivate");
        Button delete = new Button("Delete");
        add.getStyleClass().add("primary-button");
        toggleStatus.getStyleClass().add("danger-button");
        delete.getStyleClass().add("danger-button");
        applyPermissionVisibility(add, "users:add");
        applyPermissionVisibility(edit, "users:edit");
        applyPermissionVisibility(toggleStatus, "users:edit");
        applyPermissionVisibility(delete, "users:delete");

        HBox actions = new HBox(10, search, roleFilter, statusFilter, add, edit, view, toggleStatus, delete);
        actions.getStyleClass().add("module-actions");
        HBox.setHgrow(search, Priority.ALWAYS);

        List<String> columns = List.of("User Name", "Email / Username", "Role", "Status", "Last Login", "Actions");
        TableView<RowData> table = simpleTable(columns, List.of());

        final List<List<String>>[] allRows = new List[] { List.of() };
        final List<List<String>>[] filteredRows = new List[] { List.of() };

        Runnable applyFilters = () -> {
            String term = search.getText() == null ? "" : search.getText().trim().toLowerCase();
            String role = roleFilter.getValue() == null ? "ALL" : roleFilter.getValue();
            String status = statusFilter.getValue() == null ? "ALL" : statusFilter.getValue();

            List<List<String>> matched = new ArrayList<>();
            List<List<String>> display = new ArrayList<>();
            for (List<String> row : allRows[0]) {
                String username = valueAt(row, 1);
                String fullName = valueAt(row, 2);
                String email = valueAt(row, 3);
                String userRole = valueAt(row, 4);
                String userStatus = valueAt(row, 5);
                String lastLogin = valueAt(row, 6);

                boolean matchesSearch = term.isBlank()
                        || username.toLowerCase().contains(term)
                        || fullName.toLowerCase().contains(term)
                        || email.toLowerCase().contains(term);
                if (!matchesSearch) {
                    continue;
                }
                if (!"ALL".equalsIgnoreCase(role) && !role.equalsIgnoreCase(userRole)) {
                    continue;
                }
                if (!"ALL".equalsIgnoreCase(status) && !status.equalsIgnoreCase(userStatus)) {
                    continue;
                }

                matched.add(row);
                String mailOrUsername = email.isBlank() ? username : email + " / " + username;
                display.add(
                        List.of(fullName, mailOrUsername, userRole, userStatus, lastLogin,
                                "Edit / View / Deactivate / Delete"));
            }

            filteredRows[0] = matched;
            table.setItems(FXCollections.observableArrayList(toRows(display)));
        };

        Runnable refreshData = () -> {
            allRows[0] = moduleDataService.rowsFor(ModuleId.USERS, 2000);

            List<String> roles = new ArrayList<>();
            roles.add("ALL");
            for (List<String> row : allRows[0]) {
                String role = valueAt(row, 4);
                if (!role.isBlank() && !roles.contains(role)) {
                    roles.add(role);
                }
            }
            roleFilter.setItems(FXCollections.observableArrayList(roles));
            if (roleFilter.getValue() == null || !roles.contains(roleFilter.getValue())) {
                roleFilter.setValue("ALL");
            }

            applyFilters.run();
        };

        search.textProperty().addListener((obs, oldVal, newVal) -> applyFilters.run());
        roleFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters.run());
        statusFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters.run());

        Runnable updateToggleButtonState = () -> {
            int idx = table.getSelectionModel().getSelectedIndex();
            if (idx < 0 || idx >= filteredRows[0].size()) {
                toggleStatus.setText("Deactivate");
                return;
            }

            String rowStatus = valueAt(filteredRows[0].get(idx), 5);
            boolean inactive = "INACTIVE".equalsIgnoreCase(rowStatus);
            toggleStatus.setText(inactive ? "Activate" : "Deactivate");

            toggleStatus.getStyleClass().remove("primary-button");
            toggleStatus.getStyleClass().remove("danger-button");
            toggleStatus.getStyleClass().add(inactive ? "primary-button" : "danger-button");
        };

        table.getSelectionModel().selectedIndexProperty()
                .addListener((obs, oldVal, newVal) -> updateToggleButtonState.run());

        add.setOnAction(event -> {
            try {
                UserDialogInput input = promptUserDialog(null, allRows[0]);
                if (input == null) {
                    return;
                }

                List<String> values = List.of(
                        input.fullName(),
                        input.username(),
                        input.email(),
                        input.password(),
                        input.phone(),
                        input.role(),
                        input.status(),
                        String.join(",", input.allowedPermissionCodes()),
                        String.join(",", input.deniedPermissionCodes()));
                moduleActionService.addRecord(ModuleId.USERS, values, currentUserId);
                refreshData.run();
                info("Success", "User created successfully.");
            } catch (RuntimeException ex) {
                error("Create Failed", ex.getMessage());
            }
        });

        edit.setOnAction(event -> {
            int idx = table.getSelectionModel().getSelectedIndex();
            if (idx < 0 || idx >= filteredRows[0].size()) {
                error("Selection Required", "Select a user first.");
                return;
            }

            try {
                List<String> selected = filteredRows[0].get(idx);
                UserDialogInput defaults = new UserDialogInput(
                        valueAt(selected, 2),
                        valueAt(selected, 1),
                        valueAt(selected, 3),
                        "",
                        "",
                        valueAt(selected, 4),
                        valueAt(selected, 5),
                        parseCsvSet(valueAt(selected, 7)),
                        parseCsvSet(valueAt(selected, 8)));

                UserDialogInput input = promptUserDialog(defaults, allRows[0]);
                if (input == null) {
                    return;
                }

                List<String> values = List.of(
                        input.fullName(),
                        input.username(),
                        input.email(),
                        input.password(),
                        input.phone(),
                        input.role(),
                        input.status(),
                        String.join(",", input.allowedPermissionCodes()),
                        String.join(",", input.deniedPermissionCodes()));
                moduleActionService.updateRecord(ModuleId.USERS, valueAt(selected, 0), values, currentUserId);
                refreshData.run();
                info("Success", "User updated successfully.");
            } catch (RuntimeException ex) {
                error("Update Failed", ex.getMessage());
            }
        });

        view.setOnAction(event -> {
            int idx = table.getSelectionModel().getSelectedIndex();
            if (idx < 0 || idx >= filteredRows[0].size()) {
                error("Selection Required", "Select a user first.");
                return;
            }

            List<String> selected = filteredRows[0].get(idx);
            StringBuilder text = new StringBuilder();
            text.append("Full Name: ").append(valueAt(selected, 2)).append("\n");
            text.append("Username: ").append(valueAt(selected, 1)).append("\n");
            text.append("Email: ").append(valueAt(selected, 3)).append("\n");
            text.append("Role: ").append(valueAt(selected, 4)).append("\n");
            text.append("Status: ").append(valueAt(selected, 5)).append("\n");
            text.append("Last Login: ").append(valueAt(selected, 6)).append("\n");
            text.append("Allowed Overrides: ").append(valueAt(selected, 7)).append("\n");
            text.append("Denied Overrides: ").append(valueAt(selected, 8));
            info("User Details", text.toString());
        });

        toggleStatus.setOnAction(event -> {
            int idx = table.getSelectionModel().getSelectedIndex();
            if (idx < 0 || idx >= filteredRows[0].size()) {
                error("Selection Required", "Select a user first.");
                return;
            }

            try {
                List<String> selected = filteredRows[0].get(idx);
                boolean currentlyInactive = "INACTIVE".equalsIgnoreCase(valueAt(selected, 5));
                String nextStatus = currentlyInactive ? "ACTIVE" : "INACTIVE";

                List<String> values = List.of(
                        valueAt(selected, 2),
                        valueAt(selected, 1),
                        valueAt(selected, 3),
                        "",
                        "",
                        valueAt(selected, 4),
                        nextStatus,
                        valueAt(selected, 7),
                        valueAt(selected, 8));

                moduleActionService.updateRecord(ModuleId.USERS, valueAt(selected, 0), values, currentUserId);
                refreshData.run();
                updateToggleButtonState.run();
                info("Success", currentlyInactive ? "User activated successfully." : "User deactivated successfully.");
            } catch (RuntimeException ex) {
                error("Status Update Failed", ex.getMessage());
            }
        });

        delete.setOnAction(event -> {
            int idx = table.getSelectionModel().getSelectedIndex();
            if (idx < 0 || idx >= filteredRows[0].size()) {
                error("Selection Required", "Select a user first.");
                return;
            }

            List<String> selected = filteredRows[0].get(idx);
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Confirm Delete");
            confirm.setHeaderText("Delete selected user?");
            Optional<ButtonType> result = confirm.showAndWait();
            if (result.isEmpty() || result.get() != ButtonType.OK) {
                return;
            }

            try {
                moduleActionService.deleteRecord(ModuleId.USERS, valueAt(selected, 0), currentUserId);
                refreshData.run();
                info("Success", "User deleted successfully.");
            } catch (RuntimeException ex) {
                error("Delete Failed", ex.getMessage());
            }
        });

        refreshData.run();
        updateToggleButtonState.run();

        VBox card = sectionCard("Users & Access", "Create users, assign roles, and control permissions", actions,
                table);
        root.getChildren().add(card);
        return scrollable(root);
    }

    private UserDialogInput promptUserDialog(UserDialogInput defaults, List<List<String>> currentUsers) {
        Dialog<UserDialogInput> dialog = new Dialog<>();
        dialog.setTitle(defaults == null ? "Create User" : "Edit User");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.getDialogPane().setPrefWidth(980);
        dialog.getDialogPane().setPrefHeight(620);

        TextField fullName = new TextField(defaults == null ? "" : defaults.fullName());
        TextField username = new TextField(defaults == null ? "" : defaults.username());
        TextField email = new TextField(defaults == null ? "" : defaults.email());
        PasswordField password = new PasswordField();
        password.setPromptText(defaults == null ? "Required" : "Leave blank to keep current");
        TextField phone = new TextField(defaults == null ? "" : defaults.phone());

        ComboBox<String> role = new ComboBox<>();
        List<String> roleOptions = new ArrayList<>(
                List.of("ADMIN", "MANAGER", "CASHIER", "STOCK_KEEPER", "PACKAGING_OFFICER", "CUSTOM"));
        for (List<String> user : currentUsers) {
            String roleName = valueAt(user, 4).toUpperCase();
            if (!roleName.isBlank() && !roleOptions.contains(roleName)) {
                roleOptions.add(roleName);
            }
        }
        role.setItems(FXCollections.observableArrayList(roleOptions));
        role.setValue(defaults == null ? "CASHIER" : defaults.role().toUpperCase());

        ComboBox<String> status = new ComboBox<>(FXCollections.observableArrayList("ACTIVE", "INACTIVE"));
        status.setValue(defaults == null ? "ACTIVE" : defaults.status().toUpperCase());

        GridPane form = new GridPane();
        form.setHgap(14);
        form.setVgap(12);
        form.add(new Label("Full Name"), 0, 0);
        form.add(fullName, 1, 0);
        form.add(new Label("Username"), 2, 0);
        form.add(username, 3, 0);
        form.add(new Label("Email"), 0, 1);
        form.add(email, 1, 1);
        form.add(new Label("Phone"), 2, 1);
        form.add(phone, 3, 1);
        form.add(new Label("Password"), 0, 2);
        form.add(password, 1, 2);
        form.add(new Label("Role"), 2, 2);
        form.add(role, 3, 2);
        form.add(new Label("Status"), 0, 3);
        form.add(status, 1, 3);

        HBox.setHgrow(fullName, Priority.ALWAYS);
        HBox.setHgrow(username, Priority.ALWAYS);
        HBox.setHgrow(email, Priority.ALWAYS);
        HBox.setHgrow(phone, Priority.ALWAYS);
        HBox.setHgrow(password, Priority.ALWAYS);
        HBox.setHgrow(role, Priority.ALWAYS);
        HBox.setHgrow(status, Priority.ALWAYS);

        VBox permissionBox = new VBox(6);
        permissionBox.setPadding(new Insets(8, 0, 0, 0));
        Label permissionTitle = new Label("Permissions");
        permissionTitle.getStyleClass().add("chart-subtitle");
        Label permissionHint = new Label("Configure module and billing access (including POS hold/resume).");
        permissionHint.getStyleClass().add("subtitle");
        permissionBox.getChildren().addAll(permissionTitle, permissionHint);

        boolean isAdminRole = "ADMIN".equalsIgnoreCase(role.getValue())
                || "SYSTEM_ADMINISTRATOR".equalsIgnoreCase(role.getValue());
        permissionBox.setVisible(!isAdminRole);
        permissionBox.setManaged(!isAdminRole);

        Set<String> allowedDefaults = defaults == null
                ? roleTemplateAllowedPermissions(role.getValue())
                : new HashSet<>(defaults.allowedPermissionCodes());
        Set<String> deniedDefaults = defaults == null
                ? Set.of()
                : new HashSet<>(defaults.deniedPermissionCodes());

        List<PermissionOption> options = permissionOptions();
        List<PermissionOption> pageOptions = new ArrayList<>();
        List<PermissionOption> actionOptions = new ArrayList<>();
        for (PermissionOption option : options) {
            if (isPageAccessPermission(option)) {
                pageOptions.add(option);
            } else {
                actionOptions.add(option);
            }
        }

        List<CheckBox> pageCheckBoxes = new ArrayList<>();
        List<PermissionOption> pageMeta = new ArrayList<>();
        FlowPane pageGrid = new FlowPane();
        pageGrid.setHgap(14);
        pageGrid.setVgap(8);
        pageGrid.setPrefWrapLength(860);
        for (PermissionOption option : pageOptions) {
            CheckBox box = new CheckBox(option.label());
            box.setMinWidth(260);
            box.setSelected(allowedDefaults.contains(option.code()));
            if (deniedDefaults.contains(option.code())) {
                box.setSelected(false);
            }
            pageCheckBoxes.add(box);
            pageMeta.add(option);
            pageGrid.getChildren().add(box);
        }

        ScrollPane pageScroll = new ScrollPane(pageGrid);
        pageScroll.setFitToWidth(true);
        pageScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        pageScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        pageScroll.setPrefViewportHeight(140);

        Label pageTitle = new Label("Page Access");
        pageTitle.getStyleClass().add("chart-subtitle");
        Label pageHint = new Label("Select which pages/modules this user can open.");
        pageHint.getStyleClass().add("subtitle");

        List<CheckBox> actionCheckBoxes = new ArrayList<>();
        List<PermissionOption> actionMeta = new ArrayList<>();
        FlowPane actionGrid = new FlowPane();
        actionGrid.setHgap(14);
        actionGrid.setVgap(8);
        actionGrid.setPrefWrapLength(860);
        for (PermissionOption option : actionOptions) {
            CheckBox box = new CheckBox(option.label());
            box.setMinWidth(260);
            box.setSelected(allowedDefaults.contains(option.code()));
            if (deniedDefaults.contains(option.code())) {
                box.setSelected(false);
            }
            actionCheckBoxes.add(box);
            actionMeta.add(option);
            actionGrid.getChildren().add(box);
        }

        ScrollPane actionScroll = new ScrollPane(actionGrid);
        actionScroll.setFitToWidth(true);
        actionScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        actionScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        actionScroll.setPrefViewportHeight(140);

        Label actionTitle = new Label("Action Permissions");
        actionTitle.getStyleClass().add("chart-subtitle");
        Label actionHint = new Label("Select allowed actions like Add, Edit, Delete, Sell, Export, Print.");
        actionHint.getStyleClass().add("subtitle");

        permissionBox.getChildren().addAll(pageTitle, pageHint, pageScroll, actionTitle, actionHint, actionScroll);

        role.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (defaults != null) {
                return;
            }
            boolean isAdmin = "ADMIN".equalsIgnoreCase(newVal) || "SYSTEM_ADMINISTRATOR".equalsIgnoreCase(newVal);
            permissionBox.setVisible(!isAdmin);
            permissionBox.setManaged(!isAdmin);
            Set<String> template = roleTemplateAllowedPermissions(newVal);
            for (int i = 0; i < pageCheckBoxes.size(); i++) {
                pageCheckBoxes.get(i).setSelected(template.contains(pageMeta.get(i).code()));
            }
            for (int i = 0; i < actionCheckBoxes.size(); i++) {
                actionCheckBoxes.get(i).setSelected(template.contains(actionMeta.get(i).code()));
            }
        });

        VBox content = new VBox(12, form, permissionBox);
        dialog.getDialogPane().setContent(content);

        dialog.setResultConverter(button -> {
            if (button != ButtonType.OK) {
                return null;
            }
            if (fullName.getText() == null || fullName.getText().isBlank()) {
                throw new IllegalArgumentException("Full name is required.");
            }
            if (username.getText() == null || username.getText().isBlank()) {
                throw new IllegalArgumentException("Username is required.");
            }
            if (defaults == null && (password.getText() == null || password.getText().isBlank())) {
                throw new IllegalArgumentException("Password is required.");
            }

            Set<String> allowed = new HashSet<>();
            Set<String> denied = new HashSet<>();

            // For admin roles, grant all permissions automatically; skip permission
            // assignment
            if (!("ADMIN".equalsIgnoreCase(role.getValue())
                    || "SYSTEM_ADMINISTRATOR".equalsIgnoreCase(role.getValue()))) {
                for (int i = 0; i < pageCheckBoxes.size(); i++) {
                    String code = pageMeta.get(i).code();
                    if (pageCheckBoxes.get(i).isSelected()) {
                        allowed.add(code);
                    } else {
                        denied.add(code);
                    }
                }
                for (int i = 0; i < actionCheckBoxes.size(); i++) {
                    String code = actionMeta.get(i).code();
                    if (actionCheckBoxes.get(i).isSelected()) {
                        allowed.add(code);
                    } else {
                        denied.add(code);
                    }
                }
            }

            return new UserDialogInput(
                    fullName.getText().trim(),
                    username.getText().trim(),
                    email.getText() == null ? "" : email.getText().trim(),
                    password.getText() == null ? "" : password.getText().trim(),
                    phone.getText() == null ? "" : phone.getText().trim(),
                    role.getValue() == null ? "CUSTOM" : role.getValue().trim().toUpperCase(),
                    status.getValue() == null ? "ACTIVE" : status.getValue().trim().toUpperCase(),
                    allowed,
                    denied);
        });

        try {
            Optional<UserDialogInput> result = dialog.showAndWait();
            return result.orElse(null);
        } catch (RuntimeException ex) {
            error("Invalid Input", ex.getMessage());
            return null;
        }
    }

    private List<PermissionOption> permissionOptions() {
        List<String> dynamicCodes;
        try {
            dynamicCodes = moduleDataService.permissionCodes();
        } catch (RuntimeException ex) {
            dynamicCodes = List.of();
        }

        List<PermissionOption> dynamicOptions = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String rawCode : dynamicCodes) {
            String code = rawCode == null ? "" : rawCode.trim().toLowerCase();
            if (code.isBlank() || !seen.add(code)) {
                continue;
            }
            dynamicOptions.add(new PermissionOption(code, permissionLabel(code)));
        }

        if (!dynamicOptions.isEmpty()) {
            return dynamicOptions;
        }

        return List.of(
                new PermissionOption("dashboard:view", "Dashboard - View"),
                new PermissionOption("products:view", "Products - View"),
                new PermissionOption("products:add", "Products - Add"),
                new PermissionOption("products:edit", "Products - Edit"),
                new PermissionOption("products:delete", "Products - Delete"),
                new PermissionOption("categories:view", "Categories - View"),
                new PermissionOption("categories:add", "Categories - Add"),
                new PermissionOption("categories:edit", "Categories - Edit"),
                new PermissionOption("categories:delete", "Categories - Delete"),
                new PermissionOption("suppliers:view", "Suppliers - View"),
                new PermissionOption("suppliers:add", "Suppliers - Add"),
                new PermissionOption("suppliers:edit", "Suppliers - Edit"),
                new PermissionOption("suppliers:delete", "Suppliers - Delete"),
                new PermissionOption("customers:view", "Customers - View"),
                new PermissionOption("customers:add", "Customers - Add"),
                new PermissionOption("customers:edit", "Customers - Edit"),
                new PermissionOption("customers:delete", "Customers - Delete"),
                new PermissionOption("purchases:view", "Purchases - View"),
                new PermissionOption("purchases:add", "Purchases - Add"),
                new PermissionOption("stock:view", "Stock - View"),
                new PermissionOption("stock:manage", "Stock - Manage"),
                new PermissionOption("stock:adjust", "Stock - Adjust"),
                new PermissionOption("conversion_rules:view", "Conversion Rules - View"),
                new PermissionOption("conversion_rules:add", "Conversion Rules - Add"),
                new PermissionOption("conversion_rules:edit", "Conversion Rules - Edit"),
                new PermissionOption("conversion_rules:delete", "Conversion Rules - Delete"),
                new PermissionOption("conversions:view", "Stock Conversion - View"),
                new PermissionOption("conversions:add", "Stock Conversion - Add"),
                new PermissionOption("conversions:edit", "Stock Conversion - Edit"),
                new PermissionOption("conversions:delete", "Stock Conversion - Delete"),
                new PermissionOption("sales:view", "Sales - View"),
                new PermissionOption("sales:reprint", "Sales - Reprint"),
                new PermissionOption("pos:view", "POS - View"),
                new PermissionOption("pos:sell", "POS - Sell"),
                new PermissionOption("pos:hold_resume", "POS - Hold / Resume"),
                new PermissionOption("reports:view", "Reports - View"),
                new PermissionOption("reports:export", "Reports - Export"),
                new PermissionOption("reports:print", "Reports - Print"),
                new PermissionOption("users:view", "Users - View"),
                new PermissionOption("users:add", "Users - Add"),
                new PermissionOption("users:edit", "Users - Edit"),
                new PermissionOption("users:delete", "Users - Delete"),
                new PermissionOption("settings:view", "Settings - View"),
                new PermissionOption("settings:edit", "Settings - Edit"));
    }

    private String permissionLabel(String code) {
        int split = code.indexOf(':');
        if (split <= 0 || split >= code.length() - 1) {
            return toTitleWords(code.replace(':', ' '));
        }
        String module = code.substring(0, split);
        String action = code.substring(split + 1);
        return toTitleWords(module) + " - " + toTitleWords(action);
    }

    private String toTitleWords(String raw) {
        String normalized = raw == null ? "" : raw.trim().replace('_', ' ').replace('-', ' ');
        if (normalized.isBlank()) {
            return "";
        }
        String[] words = normalized.split("\\s+");
        StringBuilder out = new StringBuilder();
        for (String word : words) {
            if (word.isBlank()) {
                continue;
            }
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(word.charAt(0)));
            if (word.length() > 1) {
                out.append(word.substring(1).toLowerCase());
            }
        }
        return out.toString();
    }

    private boolean isPageAccessPermission(PermissionOption option) {
        if (option == null || option.code() == null) {
            return false;
        }
        return option.code().endsWith(":view");
    }

    private Set<String> roleTemplateAllowedPermissions(String role) {
        String roleName = role == null ? "CUSTOM" : role.toUpperCase();
        Set<String> allowed = new HashSet<>();
        for (PermissionOption option : permissionOptions()) {
            String code = option.code();
            if ("ADMIN".equals(roleName) || "SYSTEM_ADMINISTRATOR".equals(roleName)) {
                allowed.add(code);
            } else if ("MANAGER".equals(roleName)) {
                if (code.startsWith("dashboard:") || code.startsWith("reports:") || code.startsWith("sales:")
                        || code.equals("stock:view") || code.equals("purchases:view") || code.equals("products:view")
                        || code.equals("customers:view")) {
                    allowed.add(code);
                }
            } else if ("CASHIER".equals(roleName)) {
                if (code.startsWith("dashboard:") || code.startsWith("pos:") || code.startsWith("sales:")
                        || code.equals("customers:view") || code.equals("customers:add")
                        || code.equals("customers:edit")) {
                    allowed.add(code);
                }
            } else if ("STOCK_KEEPER".equals(roleName)) {
                if (code.startsWith("dashboard:") || code.startsWith("products:") || code.startsWith("purchases:")
                        || code.startsWith("stock:") || code.startsWith("suppliers:")) {
                    allowed.add(code);
                }
            } else if ("PACKAGING_OFFICER".equals(roleName)) {
                if (code.startsWith("dashboard:") || code.equals("products:view") || code.equals("stock:view")
                        || code.startsWith("conversion_rules:") || code.startsWith("conversions:")) {
                    allowed.add(code);
                }
            }
        }
        return allowed;
    }

    private Set<String> parseCsvSet(String csv) {
        Set<String> values = new HashSet<>();
        if (csv == null || csv.isBlank()) {
            return values;
        }
        for (String token : csv.split(",")) {
            String item = token == null ? "" : token.trim();
            if (!item.isBlank()) {
                values.add(item);
            }
        }
        return values;
    }

    private boolean hasPermissionCode(String permissionCode) {
        if (permissionCode == null || permissionCode.isBlank()) {
            return false;
        }
        if (currentUserAdmin) {
            return !currentDeniedPermissions.contains(permissionCode);
        }
        if (currentDeniedPermissions.contains(permissionCode)) {
            return false;
        }
        return currentAllowedPermissions.contains(permissionCode);
    }

    private void applyPermissionVisibility(Node control, String permissionCode) {
        boolean allowed = hasPermissionCode(permissionCode);
        control.setVisible(allowed);
        control.setManaged(allowed);
    }

    private Node purchasesManagementPage() {
        VBox root = pageRoot("Purchases Management", "Track procurement, stock intake, and supplier payments");

        TextField search = new TextField();
        search.setPromptText("Search purchase ID or supplier");
        search.getStyleClass().add("search-field");

        ComboBox<String> supplierFilter = new ComboBox<>();
        supplierFilter.setItems(FXCollections.observableArrayList("ALL"));
        supplierFilter.setValue("ALL");

        ComboBox<String> paymentStatusFilter = new ComboBox<>(
                FXCollections.observableArrayList("ALL", "UNPAID", "PARTIAL", "PAID", "CANCELLED"));
        paymentStatusFilter.setValue("ALL");

        TextField fromDate = new TextField();
        fromDate.setPromptText("From yyyy-MM-dd");
        TextField toDate = new TextField();
        toDate.setPromptText("To yyyy-MM-dd");

        Button apply = new Button("Apply");
        Button reset = new Button("Reset");
        Button purchaseOrder = new Button("Purchase Order");
        Button grnManagement = new Button("GRN Management");
        Button purchaseReturns = new Button("Purchase Return");
        Button view = new Button("View");
        Button edit = new Button("Edit");
        Button print = new Button("Print");
        Button cancel = new Button("Cancel Purchase");

        purchaseOrder.getStyleClass().add("primary-button");
        grnManagement.getStyleClass().add("primary-button");
        purchaseReturns.getStyleClass().add("primary-button");
        cancel.getStyleClass().add("danger-button");
        applyPermissionVisibility(purchaseOrder, "purchases:add");
        applyPermissionVisibility(grnManagement, "purchases:view");
        applyPermissionVisibility(purchaseReturns, "purchases:edit");
        applyPermissionVisibility(edit, "purchases:add");
        applyPermissionVisibility(cancel, "purchases:add");

        HBox quickActions = new HBox(10, purchaseOrder, grnManagement, purchaseReturns);
        quickActions.getStyleClass().add("module-actions");

        HBox filters = new HBox(10, search, supplierFilter, paymentStatusFilter, fromDate, toDate, apply, reset,
                view, edit, print, cancel);
        filters.getStyleClass().add("module-actions");
        HBox.setHgrow(search, Priority.ALWAYS);

        List<String> columns = List.of("Purchase ID", "Supplier", "Date", "Total Amount", "Payment Status");
        TableView<RowData> table = simpleTable(columns, List.of());

        Runnable loadSuppliers = () -> {
            List<List<String>> suppliers = moduleDataService.rowsFor(ModuleId.SUPPLIERS, 500);
            List<String> options = new ArrayList<>();
            options.add("ALL");
            for (List<String> supplier : suppliers) {
                String code = valueAt(supplier, 0);
                String name = valueAt(supplier, 1);
                if (!code.isBlank()) {
                    options.add(code + " - " + name);
                }
            }
            supplierFilter.setItems(FXCollections.observableArrayList(options));
            supplierFilter.setValue("ALL");
        };

        Runnable refreshData = () -> {
            String supplierCode = "ALL";
            String selectedSupplier = supplierFilter.getValue();
            if (selectedSupplier != null && !"ALL".equalsIgnoreCase(selectedSupplier)) {
                int idx = selectedSupplier.indexOf(" - ");
                supplierCode = idx > 0 ? selectedSupplier.substring(0, idx) : selectedSupplier;
            }

            LocalDate from = null;
            LocalDate to = null;
            try {
                if (fromDate.getText() != null && !fromDate.getText().isBlank()) {
                    from = LocalDate.parse(fromDate.getText().trim());
                }
                if (toDate.getText() != null && !toDate.getText().isBlank()) {
                    to = LocalDate.parse(toDate.getText().trim());
                }
            } catch (DateTimeParseException ex) {
                error("Invalid Date", "Use yyyy-MM-dd format for date filters.");
                return;
            }

            PurchaseFilter filter = new PurchaseFilter(
                    search.getText() == null ? "" : search.getText().trim(),
                    supplierCode,
                    paymentStatusFilter.getValue(),
                    from,
                    to);

            List<List<String>> rows = moduleDataService.purchaseRows(filter, 500);
            table.setItems(FXCollections.observableArrayList(toRows(rows)));
        };

        apply.setOnAction(event -> refreshData.run());
        reset.setOnAction(event -> {
            search.clear();
            supplierFilter.setValue("ALL");
            paymentStatusFilter.setValue("ALL");
            fromDate.clear();
            toDate.clear();
            refreshData.run();
        });

        purchaseOrder.setOnAction(event -> openPurchaseOrderForm());

        grnManagement.setOnAction(event -> showGrnManagementPopup());

        purchaseReturns.setOnAction(event -> openPurchaseReturnForm());

        view.setOnAction(event -> {
            RowData selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                error("Selection Required", "Select a purchase record first.");
                return;
            }
            String purchaseNo = valueAt(selected.cells(), 0);
            showPurchaseDetail(purchaseNo, false);
        });

        print.setOnAction(event -> {
            RowData selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                error("Selection Required", "Select a purchase record first.");
                return;
            }
            String purchaseNo = valueAt(selected.cells(), 0);
            showPurchaseDetail(purchaseNo, true);
        });

        edit.setOnAction(event -> {
            RowData selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                error("Selection Required", "Select a purchase record first.");
                return;
            }
            String purchaseNo = valueAt(selected.cells(), 0);
            Optional<PurchaseRecordDetail> detailOpt = moduleDataService.purchaseDetail(purchaseNo);
            if (detailOpt.isEmpty()) {
                error("Not Found", "Purchase details not found for " + purchaseNo);
                return;
            }
            try {
                PurchaseDialogInput input = promptPurchaseDialog(detailOpt.get());
                if (input == null) {
                    return;
                }
                moduleActionService.updatePurchase(purchaseNo, input.supplierCode(), input.items(),
                        input.paymentMethod(), input.paidAmount(), input.purchaseDate(), currentUserId);
                refreshData.run();
                info("Success", "Purchase updated and stock adjusted successfully.");
            } catch (RuntimeException ex) {
                error("Update Failed", ex.getMessage());
            }
        });

        cancel.setOnAction(event -> {
            RowData selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                error("Selection Required", "Select a purchase record first.");
                return;
            }
            String purchaseNo = valueAt(selected.cells(), 0);
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Confirm Cancellation");
            confirm.setHeaderText("Cancel purchase " + purchaseNo + "?");
            confirm.setContentText("Stock added by this purchase will be reversed.");
            Optional<ButtonType> result = confirm.showAndWait();
            if (result.isEmpty() || result.get() != ButtonType.OK) {
                return;
            }

            try {
                moduleActionService.cancelPurchase(purchaseNo, currentUserId);
                refreshData.run();
                info("Cancelled", "Purchase cancelled and stock reversed.");
            } catch (RuntimeException ex) {
                error("Cancel Failed", ex.getMessage());
            }
        });

        loadSuppliers.run();
        refreshData.run();

        VBox card = sectionCard("Purchase Ledger",
                "Create, review, edit, print, and cancel procurement records",
                quickActions,
                filters,
                table);
        root.getChildren().add(card);
        return scrollable(root);
    }

    private void openPurchaseOrderForm() {
        try {
            PurchaseManagementForm form = new PurchaseManagementForm();
            Stage stage = new Stage();
            form.show(stage);
        } catch (RuntimeException ex) {
            error("Purchase Order", ex.getMessage());
        }
    }

    private void openPurchaseReturnForm() {
        try {
            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle("Purchase Return");
            stage.setScene(new Scene(new PurchaseReturnForm(), 1260, 680));
            stage.show();
        } catch (RuntimeException ex) {
            error("Purchase Return", ex.getMessage());
        }
    }

    private void showGrnManagementPopup() {
        VBox root = pageRoot("GRN Management", "Manage goods received notes and receipt confirmation");

        TextField search = new TextField();
        search.setPromptText("Search GRN / supplier");
        search.getStyleClass().add("search-field");

        ComboBox<String> supplierFilter = new ComboBox<>();
        supplierFilter.setItems(FXCollections.observableArrayList("ALL"));
        supplierFilter.setValue("ALL");

        ComboBox<String> paymentStatusFilter = new ComboBox<>(
                FXCollections.observableArrayList("ALL", "UNPAID", "PARTIAL", "PAID", "CANCELLED"));
        paymentStatusFilter.setValue("ALL");

        Button load = new Button("Load");
        Button view = new Button("View GRN");
        Button print = new Button("Print GRN");
        Button create = new Button("Purchase Order");
        load.getStyleClass().add("primary-button");
        view.getStyleClass().add("primary-button");
        print.getStyleClass().add("primary-button");
        create.getStyleClass().add("primary-button");

        HBox filters = new HBox(10, search, supplierFilter, paymentStatusFilter, load, view, print, create);
        filters.getStyleClass().add("module-actions");
        HBox.setHgrow(search, Priority.ALWAYS);

        TableView<RowData> table = simpleTable(
                List.of("GRN / Purchase No", "Supplier", "Date", "Total Amount", "Payment Status"),
                List.of());
        table.setPrefHeight(360);

        Runnable loadSuppliers = () -> {
            List<List<String>> suppliers = moduleDataService.rowsFor(ModuleId.SUPPLIERS, 500);
            List<String> options = new ArrayList<>();
            options.add("ALL");
            for (List<String> supplier : suppliers) {
                String code = valueAt(supplier, 0);
                String name = valueAt(supplier, 1);
                if (!code.isBlank()) {
                    options.add(code + " - " + name);
                }
            }
            supplierFilter.setItems(FXCollections.observableArrayList(options));
            supplierFilter.setValue("ALL");
        };

        Runnable refresh = () -> {
            String supplierCode = "ALL";
            String selectedSupplier = supplierFilter.getValue();
            if (selectedSupplier != null && !"ALL".equalsIgnoreCase(selectedSupplier)) {
                int idx = selectedSupplier.indexOf(" - ");
                supplierCode = idx > 0 ? selectedSupplier.substring(0, idx) : selectedSupplier;
            }

            PurchaseFilter filter = new PurchaseFilter(
                    search.getText() == null ? "" : search.getText().trim(),
                    supplierCode,
                    paymentStatusFilter.getValue(),
                    null,
                    null);

            List<List<String>> rows = moduleDataService.purchaseRows(filter, 500);
            table.setItems(FXCollections.observableArrayList(toRows(rows)));
        };

        load.setOnAction(event -> refresh.run());
        search.textProperty().addListener((obs, oldVal, newVal) -> refresh.run());
        supplierFilter.valueProperty().addListener((obs, oldVal, newVal) -> refresh.run());
        paymentStatusFilter.valueProperty().addListener((obs, oldVal, newVal) -> refresh.run());

        view.setOnAction(event -> {
            RowData selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                error("Selection Required", "Select a GRN record first.");
                return;
            }
            showPurchaseDetail(valueAt(selected.cells(), 0), false);
        });

        print.setOnAction(event -> {
            RowData selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                error("Selection Required", "Select a GRN record first.");
                return;
            }
            showPurchaseDetail(valueAt(selected.cells(), 0), true);
        });

        create.setOnAction(event -> openPurchaseOrderForm());

        loadSuppliers.run();
        refresh.run();

        VBox card = sectionCard("GRN Management", "Review received stock documents and print receipts", filters,
                table);
        root.getChildren().add(card);

        showLuxuryPopupWindow("GRN Management", "Purchase receipts and received-goods control", root, 1080, 680);
    }

    private PurchaseDialogInput promptPurchaseDialog(PurchaseRecordDetail defaults) {
        String supplier = defaults == null ? "" : defaults.supplierCode();
        String method = defaults == null ? "CASH" : defaults.paymentMethod();
        String paid = defaults == null ? "0.00"
                : defaults.paidAmount().setScale(2, RoundingMode.HALF_UP).toPlainString();
        String dateTime = defaults == null ? LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                : defaults.purchaseDate();

        StringBuilder itemLines = new StringBuilder();
        if (defaults != null) {
            for (PurchaseItemDetail item : defaults.items()) {
                itemLines.append(item.productCode()).append(",")
                        .append(item.quantity().stripTrailingZeros().toPlainString()).append(",")
                        .append(item.unitCost().setScale(2, RoundingMode.HALF_UP).toPlainString()).append("\n");
            }
        }

        Dialog<PurchaseDialogInput> dialog = new Dialog<>();
        dialog.setTitle(defaults == null ? "Create Purchase" : "Edit Purchase");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);

        TextField supplierField = new TextField(supplier);
        supplierField.setPromptText("Supplier Code");
        TextField methodField = new TextField(method);
        methodField.setPromptText("Payment Method (CASH/CARD/BANK/CREDIT)");
        TextField paidField = new TextField(paid);
        paidField.setPromptText("Paid Amount");
        TextField dateField = new TextField(dateTime);
        dateField.setPromptText("yyyy-MM-dd HH:mm");
        TextArea itemsArea = new TextArea(itemLines.toString());
        itemsArea.setPromptText("Items: ProductCode,Quantity,CostPrice (one per line)");
        itemsArea.setPrefRowCount(5);

        grid.add(new Label("Supplier Code"), 0, 0);
        grid.add(supplierField, 1, 0);
        grid.add(new Label("Payment Method"), 0, 1);
        grid.add(methodField, 1, 1);
        grid.add(new Label("Paid Amount"), 0, 2);
        grid.add(paidField, 1, 2);
        grid.add(new Label("Date & Time"), 0, 3);
        grid.add(dateField, 1, 3);
        grid.add(new Label("Items"), 0, 4);
        grid.add(itemsArea, 1, 4);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().setPrefWidth(680);

        dialog.setResultConverter(button -> {
            if (button != ButtonType.OK) {
                return null;
            }
            try {
                String supplierCode = supplierField.getText() == null ? "" : supplierField.getText().trim();
                if (supplierCode.isBlank()) {
                    throw new IllegalArgumentException("Supplier is required.");
                }

                String paymentMethod = methodField.getText() == null ? "CASH" : methodField.getText().trim();
                BigDecimal paidAmount = parseAmount(paidField.getText());
                LocalDateTime purchaseDate = LocalDateTime.parse(dateField.getText().trim(),
                        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
                List<PurchaseItemInput> items = parsePurchaseItems(itemsArea.getText());
                if (items.isEmpty()) {
                    throw new IllegalArgumentException("At least one purchase item is required.");
                }

                return new PurchaseDialogInput(supplierCode, paymentMethod, paidAmount, purchaseDate, items);
            } catch (RuntimeException ex) {
                error("Invalid Purchase", ex.getMessage());
                return null;
            }
        });

        Optional<PurchaseDialogInput> result = dialog.showAndWait();
        return result.orElse(null);
    }

    private List<PurchaseItemInput> parsePurchaseItems(String rawText) {
        List<PurchaseItemInput> items = new ArrayList<>();
        if (rawText == null || rawText.isBlank()) {
            return items;
        }

        String[] lines = rawText.split("\\r?\\n");
        for (String line : lines) {
            if (line == null || line.isBlank()) {
                continue;
            }
            String[] parts = line.split(",");
            if (parts.length < 3) {
                throw new IllegalArgumentException("Each item line must be ProductCode,Quantity,CostPrice");
            }

            String productCode = parts[0].trim();
            BigDecimal qty = new BigDecimal(parts[1].trim());
            BigDecimal cost = new BigDecimal(parts[2].trim());
            if (productCode.isBlank()) {
                throw new IllegalArgumentException("Product code cannot be blank.");
            }
            if (qty.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Quantity must be greater than zero.");
            }
            if (cost.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Cost price must be greater than zero.");
            }

            items.add(new PurchaseItemInput(productCode, qty, cost));
        }
        return items;
    }

    private void showPurchaseDetail(String purchaseNo, boolean printMode) {
        Optional<PurchaseRecordDetail> detailOpt = moduleDataService.purchaseDetail(purchaseNo);
        if (detailOpt.isEmpty()) {
            error("Not Found", "Purchase details not found for " + purchaseNo);
            return;
        }

        PurchaseRecordDetail detail = detailOpt.get();
        StringBuilder body = new StringBuilder();
        body.append("Purchase ID: ").append(detail.purchaseNo()).append("\n");
        body.append("Supplier: ").append(detail.supplierName()).append(" (" + detail.supplierCode() + ")\n");
        body.append("Date: ").append(detail.purchaseDate()).append("\n");
        body.append("Payment Status: ").append(detail.paymentStatus()).append("\n");
        body.append("Payment Method: ").append(detail.paymentMethod()).append("\n");
        body.append("Paid Amount: ").append(formatMoney(detail.paidAmount())).append("\n");
        body.append("Due Amount: ").append(formatMoney(detail.dueAmount())).append("\n");
        body.append("Total Amount: ").append(formatMoney(detail.totalAmount())).append("\n\n");
        body.append("Items\n");
        for (PurchaseItemDetail item : detail.items()) {
            body.append("- ").append(item.productCode()).append(" | ").append(item.productName())
                    .append(" | Qty ").append(item.quantity().stripTrailingZeros().toPlainString())
                    .append(" | Cost ").append(formatMoney(item.unitCost()))
                    .append(" | Subtotal ").append(formatMoney(item.subtotal()))
                    .append("\n");
        }

        Alert dialog = new Alert(Alert.AlertType.INFORMATION);
        dialog.setTitle(printMode ? "Purchase Print Preview" : "Purchase Details");
        dialog.setHeaderText(printMode ? "Printable purchase record" : "Purchase breakdown");

        TextArea area = new TextArea(body.toString());
        area.setEditable(false);
        area.setWrapText(true);
        area.setPrefRowCount(22);

        dialog.getDialogPane().setContent(area);
        dialog.getDialogPane().setPrefWidth(760);
        dialog.showAndWait();
    }

    private record PurchaseDialogInput(
            String supplierCode,
            String paymentMethod,
            BigDecimal paidAmount,
            LocalDateTime purchaseDate,
            List<PurchaseItemInput> items) {
    }

    private Node stockManagementPage() {
        VBox root = pageRoot("Stock Management", "Monitor live inventory, adjustments, movements, and packing");

        TextField search = new TextField();
        search.setPromptText("Search by product name or code");
        search.getStyleClass().add("search-field");

        ComboBox<String> statusFilter = new ComboBox<>(
                FXCollections.observableArrayList("ALL", "NORMAL", "LOW", "OUT"));
        statusFilter.setValue("ALL");

        ComboBox<String> categoryFilter = new ComboBox<>();
        categoryFilter.setItems(FXCollections.observableArrayList("ALL"));
        categoryFilter.setValue("ALL");

        Button adjustIncrease = new Button("Adjust +");
        Button adjustDecrease = new Button("Adjust -");
        Button convert = new Button("Bulk -> Retail");
        Button refresh = new Button("Refresh");

        adjustIncrease.getStyleClass().add("primary-button");
        convert.getStyleClass().add("primary-button");
        adjustDecrease.getStyleClass().add("danger-button");
        applyPermissionVisibility(adjustIncrease, "stock:adjust");
        applyPermissionVisibility(adjustDecrease, "stock:adjust");
        applyPermissionVisibility(convert, "conversions:add");

        HBox filters = new HBox(10, search, statusFilter, categoryFilter, adjustIncrease, adjustDecrease, convert,
                refresh);
        filters.getStyleClass().add("module-actions");
        HBox.setHgrow(search, Priority.ALWAYS);

        Label lowAlert = new Label("Low stock: 0");
        Label outAlert = new Label("Out of stock: 0");
        HBox alerts = new HBox(14, lowAlert, outAlert);
        alerts.getStyleClass().add("module-actions");

        List<String> overviewColumns = List.of("Product Name", "Category", "Current Stock", "Unit", "Minimum Stock",
                "Stock Status");
        TableView<RowData> overviewTable = simpleTable(overviewColumns, List.of());

        ComboBox<String> historyTypeFilter = new ComboBox<>(FXCollections.observableArrayList("ALL",
                "PURCHASE_IN", "SALE_OUT", "CONVERSION_IN", "CONVERSION_OUT", "ADJUSTMENT_IN", "ADJUSTMENT_OUT"));
        historyTypeFilter.setValue("ALL");
        Button historyRefresh = new Button("Refresh History");
        HBox historyFilters = new HBox(10, new Label("Movement Type"), historyTypeFilter, historyRefresh);
        historyFilters.getStyleClass().add("module-actions");

        List<String> historyColumns = List.of("Date", "Code", "Product", "Type", "Qty In", "Qty Out", "Balance", "Ref",
                "Ref ID", "Reason");
        TableView<RowData> historyTable = simpleTable(historyColumns, List.of());

        Runnable loadCategories = () -> {
            List<List<String>> categories = moduleDataService.rowsFor(ModuleId.CATEGORIES, 500);
            List<String> options = new ArrayList<>();
            options.add("ALL");
            for (List<String> category : categories) {
                String name = valueAt(category, 0);
                if (!name.isBlank()) {
                    options.add(name);
                }
            }
            categoryFilter.setItems(FXCollections.observableArrayList(options));
            if (categoryFilter.getValue() == null) {
                categoryFilter.setValue("ALL");
            }
        };

        Runnable refreshOverview = () -> {
            List<List<String>> rows = moduleDataService.stockOverviewRows(
                    search.getText(),
                    statusFilter.getValue(),
                    categoryFilter.getValue(),
                    800);
            overviewTable.setItems(FXCollections.observableArrayList(toRows(rows)));

            long lowCount = rows.stream().filter(r -> "LOW".equalsIgnoreCase(valueAt(r, 5))).count();
            long outCount = rows.stream().filter(r -> "OUT".equalsIgnoreCase(valueAt(r, 5))).count();
            lowAlert.setText("Low stock: " + lowCount);
            outAlert.setText("Out of stock: " + outCount);
        };

        Runnable refreshHistory = () -> {
            RowData selected = overviewTable.getSelectionModel().getSelectedItem();
            String productCode = selected == null ? "" : valueAt(selected.cells(), 6);
            List<List<String>> rows = moduleDataService.stockHistoryRows(productCode, historyTypeFilter.getValue(),
                    800);
            historyTable.setItems(FXCollections.observableArrayList(toRows(rows)));
        };

        search.textProperty().addListener((obs, oldVal, newVal) -> refreshOverview.run());
        statusFilter.valueProperty().addListener((obs, oldVal, newVal) -> refreshOverview.run());
        categoryFilter.valueProperty().addListener((obs, oldVal, newVal) -> refreshOverview.run());
        refresh.setOnAction(event -> {
            refreshOverview.run();
            refreshHistory.run();
        });
        historyRefresh.setOnAction(event -> refreshHistory.run());
        historyTypeFilter.valueProperty().addListener((obs, oldVal, newVal) -> refreshHistory.run());
        overviewTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldVal, newVal) -> refreshHistory.run());

        adjustIncrease
                .setOnAction(event -> openStockAdjustmentDialog(overviewTable, true, refreshOverview, refreshHistory));
        adjustDecrease
                .setOnAction(event -> openStockAdjustmentDialog(overviewTable, false, refreshOverview, refreshHistory));

        convert.setOnAction(event -> {
            try {
                List<String> values = promptFields("Bulk to Retail Conversion",
                        List.of("Retail Product Code", "Packet Quantity"),
                        List.of("", "1"));
                if (values == null) {
                    return;
                }
                String productCode = values.get(0).trim();
                BigDecimal qty = new BigDecimal(values.get(1).trim());
                if (productCode.isBlank()) {
                    throw new IllegalArgumentException("Retail product code is required.");
                }
                if (qty.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new IllegalArgumentException("Packet quantity must be greater than zero.");
                }

                moduleActionService.createConversion(productCode, qty, currentUserId);
                refreshOverview.run();
                refreshHistory.run();
                info("Success", "Bulk to retail conversion recorded successfully.");
            } catch (RuntimeException ex) {
                error("Conversion Failed", ex.getMessage());
            }
        });

        loadCategories.run();
        refreshOverview.run();
        refreshHistory.run();

        VBox overviewCard = sectionCard("Stock Overview", "Live inventory levels with low and out-of-stock alerts",
                filters, alerts, overviewTable);
        VBox historyCard = sectionCard("Stock Movement History",
                "Audit trail for purchases, sales, conversions, and adjustments", historyFilters, historyTable);

        root.getChildren().addAll(overviewCard, historyCard);
        return scrollable(root);
    }

    private void openStockAdjustmentDialog(TableView<RowData> overviewTable, boolean increase,
            Runnable refreshOverview, Runnable refreshHistory) {
        RowData selected = overviewTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            error("Selection Required", "Select a product from stock overview first.");
            return;
        }

        Dialog<List<String>> dialog = new Dialog<>();
        dialog.setTitle(increase ? "Increase Stock" : "Decrease Stock");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);

        TextField productCode = new TextField(valueAt(selected.cells(), 6));
        productCode.setEditable(false);
        TextField productName = new TextField(valueAt(selected.cells(), 0));
        productName.setEditable(false);
        TextField qty = new TextField("1");
        qty.setPromptText("Quantity");

        ComboBox<String> reason = new ComboBox<>(FXCollections.observableArrayList("Damage", "Loss", "Correction"));
        reason.setValue("Correction");

        grid.add(new Label("Product Code"), 0, 0);
        grid.add(productCode, 1, 0);
        grid.add(new Label("Product"), 0, 1);
        grid.add(productName, 1, 1);
        grid.add(new Label("Quantity"), 0, 2);
        grid.add(qty, 1, 2);
        grid.add(new Label("Reason"), 0, 3);
        grid.add(reason, 1, 3);

        dialog.getDialogPane().setContent(grid);
        dialog.setResultConverter(button -> {
            if (button != ButtonType.OK) {
                return null;
            }
            return List.of(productCode.getText().trim(), qty.getText().trim(), reason.getValue());
        });

        Optional<List<String>> result = dialog.showAndWait();
        if (result.isEmpty()) {
            return;
        }

        try {
            String code = result.get().get(0);
            BigDecimal quantity = new BigDecimal(result.get().get(1));
            String reasonText = result.get().get(2);

            if (quantity.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Quantity must be greater than zero.");
            }

            moduleActionService.adjustStock(code, quantity, increase, reasonText, currentUserId);
            refreshOverview.run();
            refreshHistory.run();
            info("Success", (increase ? "Stock increased" : "Stock decreased") + " with audit log recorded.");
        } catch (RuntimeException ex) {
            error("Adjustment Failed", ex.getMessage());
        }
    }

    private Node stockConversionPage() {
        VBox root = pageRoot("Stock Conversion", "Convert bulk stock into retail packets with live validation");
        Button convert = new Button("Make Conversion");
        Button reverse = new Button("Reverse Selected");
        Button refresh = new Button("Refresh");
        convert.getStyleClass().add("primary-button");
        reverse.getStyleClass().add("danger-button");
        applyPermissionVisibility(convert, "conversions:add");
        applyPermissionVisibility(reverse, "conversions:delete");

        TextField historySearch = new TextField();
        historySearch.setPromptText("Search conversion no, retail, bulk, or user");
        historySearch.getStyleClass().add("search-field");

        ComboBox<String> statusFilter = new ComboBox<>(FXCollections.observableArrayList("ALL", "POSTED", "VOIDED"));
        statusFilter.setValue("ALL");

        ComboBox<String> periodFilter = new ComboBox<>(
                FXCollections.observableArrayList("ALL", "TODAY", "THIS_WEEK", "THIS_MONTH"));
        periodFilter.setValue("ALL");

        HBox controls = new HBox(10, historySearch, statusFilter, periodFilter, convert, reverse, refresh);
        controls.getStyleClass().add("module-actions");
        HBox.setHgrow(historySearch, Priority.ALWAYS);

        Label postedCount = new Label("Posted: 0");
        Label voidedCount = new Label("Voided: 0");
        Label activeRulesCount = new Label("Active rules: 0");
        HBox stats = new HBox(14, postedCount, voidedCount, activeRulesCount);
        stats.getStyleClass().add("module-actions");

        List<String> columns = List.of("Date Time", "Retail Product", "Bulk Product", "Quantity Produced",
                "Bulk Used", "User/Employee", "Status", "Conversion No");
        TableView<RowData> historyTable = simpleTable(columns, List.of());

        final Map<String, PackingConversionRule> rulesByRetailCode = new LinkedHashMap<>();
        final Map<String, ProductStockSnapshot> stockByCode = new LinkedHashMap<>();
        final List<List<String>>[] allHistoryRows = new List[] { List.of() };
        final List<List<String>>[] filteredHistoryRows = new List[] { List.of() };

        Runnable applyHistoryFilter = () -> {
            String term = historySearch.getText() == null ? "" : historySearch.getText().trim().toLowerCase();
            String status = statusFilter.getValue() == null ? "ALL" : statusFilter.getValue();
            String period = periodFilter.getValue() == null ? "ALL" : periodFilter.getValue();
            List<List<String>> matchedRaw = new ArrayList<>();
            List<List<String>> display = new ArrayList<>();

            for (List<String> row : allHistoryRows[0]) {
                String conversionNo = valueAt(row, 0);
                String dateTime = valueAt(row, 1);
                String bulkName = valueAt(row, 2);
                String retailName = valueAt(row, 3);
                String bulkUsed = valueAt(row, 4);
                String packetQty = valueAt(row, 5);
                String username = valueAt(row, 6);
                String rowStatus = valueAt(row, 7).isBlank() ? "POSTED" : valueAt(row, 7);

                if (!"ALL".equalsIgnoreCase(status) && !status.equalsIgnoreCase(rowStatus)) {
                    continue;
                }

                if (!"ALL".equalsIgnoreCase(period)) {
                    LocalDate rowDate;
                    try {
                        rowDate = LocalDate.parse(dateTime.substring(0, 10));
                    } catch (RuntimeException ex) {
                        continue;
                    }

                    LocalDate today = LocalDate.now();
                    if ("TODAY".equalsIgnoreCase(period) && !rowDate.equals(today)) {
                        continue;
                    }
                    if ("THIS_WEEK".equalsIgnoreCase(period)
                            && rowDate.isBefore(today.minusDays(6))) {
                        continue;
                    }
                    if ("THIS_MONTH".equalsIgnoreCase(period)
                            && (rowDate.getYear() != today.getYear()
                                    || rowDate.getMonthValue() != today.getMonthValue())) {
                        continue;
                    }
                }

                boolean matches = term.isBlank()
                        || conversionNo.toLowerCase().contains(term)
                        || dateTime.toLowerCase().contains(term)
                        || bulkName.toLowerCase().contains(term)
                        || retailName.toLowerCase().contains(term)
                        || username.toLowerCase().contains(term);
                if (!matches) {
                    continue;
                }

                matchedRaw.add(row);
                display.add(List.of(dateTime, retailName, bulkName, packetQty, bulkUsed, username, rowStatus,
                        conversionNo));
            }

            filteredHistoryRows[0] = matchedRaw;
            historyTable.setItems(FXCollections.observableArrayList(toRows(display)));

            long posted = matchedRaw.stream()
                    .filter(r -> !"VOIDED".equalsIgnoreCase(valueAt(r, 7).isBlank() ? "POSTED" : valueAt(r, 7)))
                    .count();
            long voided = matchedRaw.stream()
                    .filter(r -> "VOIDED".equalsIgnoreCase(valueAt(r, 7).isBlank() ? "POSTED" : valueAt(r, 7)))
                    .count();
            postedCount.setText("Posted: " + posted);
            voidedCount.setText("Voided: " + voided);
            activeRulesCount.setText("Active rules: " + rulesByRetailCode.size());
        };

        Runnable refreshHistory = () -> {
            allHistoryRows[0] = moduleDataService.rowsFor(ModuleId.CONVERSIONS, 1000);
            applyHistoryFilter.run();
        };

        Runnable refreshRulesAndStock = () -> {
            Map<String, ProductStockSnapshot> stockMap = new LinkedHashMap<>();
            List<List<String>> productRows = moduleDataService.rowsFor(ModuleId.PRODUCTS, 1000);
            for (List<String> product : productRows) {
                String code = valueAt(product, 0);
                if (code.isBlank()) {
                    continue;
                }
                String name = valueAt(product, 1);
                String unit = product.size() > 5 ? valueAt(product, 5) : "unit";
                BigDecimal currentStock = product.size() > 8
                        ? parseMoneyOrZero(valueAt(product, 8))
                        : parseMoneyOrZero(valueAt(product, 3));
                stockMap.put(code, new ProductStockSnapshot(code, name, unit, currentStock));
            }

            rulesByRetailCode.clear();
            stockByCode.clear();
            stockByCode.putAll(stockMap);

            List<List<String>> ruleRows = moduleDataService.rowsFor(ModuleId.CONVERSION_RULES, 1000);
            for (List<String> row : ruleRows) {
                String status = valueAt(row, 5);
                if (!"ACTIVE".equalsIgnoreCase(status)) {
                    continue;
                }

                String retailCode = valueAt(row, 6);
                String bulkCode = valueAt(row, 7);
                BigDecimal ratioValue = parseMoneyOrZero(valueAt(row, 3));
                if (retailCode.isBlank() || bulkCode.isBlank() || ratioValue.compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }

                ProductStockSnapshot retail = stockMap.get(retailCode);
                ProductStockSnapshot bulk = stockMap.get(bulkCode);
                String retailLabel = retailCode + " - " + (retail == null ? valueAt(row, 1) : retail.name());
                String bulkLabel = bulkCode + " - " + (bulk == null ? valueAt(row, 2) : bulk.name());
                String unitValue = valueAt(row, 4).isBlank()
                        ? (bulk == null ? "unit" : bulk.unit())
                        : valueAt(row, 4);

                rulesByRetailCode.put(retailCode,
                        new PackingConversionRule(retailCode, retailLabel, bulkCode, bulkLabel, ratioValue,
                                unitValue));
            }

            activeRulesCount.setText("Active rules: " + rulesByRetailCode.size());

        };

        convert.setOnAction(event -> {
            if (rulesByRetailCode.isEmpty()) {
                error("Validation Failed", "Retail product must have a conversion rule.");
                return;
            }

            try {
                StockConversionDialogInput input = promptStockConversionDialog(
                        new ArrayList<>(rulesByRetailCode.values()),
                        stockByCode);
                if (input == null) {
                    return;
                }

                moduleActionService.createConversion(input.retailCode(), input.packetQuantity(), currentUserId);
                refreshRulesAndStock.run();
                refreshHistory.run();
                info("Success", "Stock conversion completed and inventory updated.");
            } catch (RuntimeException ex) {
                String message = ex.getMessage() == null ? "Unable to convert stock." : ex.getMessage();
                if (message.toLowerCase().contains("insufficient stock")) {
                    message = "Insufficient bulk stock";
                }
                error("Conversion Failed", message);
            }
        });

        reverse.setOnAction(event -> {
            int index = historyTable.getSelectionModel().getSelectedIndex();
            if (index < 0 || index >= filteredHistoryRows[0].size()) {
                error("Selection Required", "Select a conversion record first.");
                return;
            }

            List<String> selected = filteredHistoryRows[0].get(index);
            String conversionNo = valueAt(selected, 0);
            String status = valueAt(selected, 7).isBlank() ? "POSTED" : valueAt(selected, 7);
            if ("VOIDED".equalsIgnoreCase(status)) {
                error("Reverse Not Allowed", "Selected conversion is already reversed.");
                return;
            }

            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Confirm Reverse");
            confirm.setHeaderText("Reverse selected stock conversion?");
            confirm.setContentText("Reverse is allowed only when packet stock is still available.");
            Optional<ButtonType> answer = confirm.showAndWait();
            if (answer.isEmpty() || answer.get() != ButtonType.OK) {
                return;
            }

            try {
                moduleActionService.reverseConversion(conversionNo,
                        "Manual reverse from stock conversion module",
                        currentUserId);
                refreshRulesAndStock.run();
                refreshHistory.run();
                info("Success", "Conversion reversed and stock restored.");
            } catch (RuntimeException ex) {
                error("Reverse Failed", ex.getMessage());
            }
        });

        refresh.setOnAction(event -> {
            refreshRulesAndStock.run();
            refreshHistory.run();
        });

        historySearch.textProperty().addListener((obs, oldVal, newVal) -> applyHistoryFilter.run());
        statusFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyHistoryFilter.run());
        periodFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyHistoryFilter.run());

        refreshRulesAndStock.run();
        refreshHistory.run();

        VBox conversionCard = sectionCard("Bulk to Packet Conversion",
                "Track conversions and perform packing using the same workflow style as stock management",
                controls, stats, historyTable);

        root.getChildren().add(conversionCard);
        return scrollable(root);
    }

    private StockConversionDialogInput promptStockConversionDialog(List<PackingConversionRule> rules,
            Map<String, ProductStockSnapshot> stockByCode) {
        Dialog<StockConversionDialogInput> dialog = new Dialog<>();
        dialog.setTitle("Make Stock Conversion");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        Map<String, PackingConversionRule> rulesByCode = new LinkedHashMap<>();
        List<String> retailOptions = new ArrayList<>();
        for (PackingConversionRule rule : rules) {
            rulesByCode.put(rule.retailCode(), rule);
            retailOptions.add(rule.retailLabel());
        }
        retailOptions.sort(String::compareToIgnoreCase);

        ComboBox<String> retailProduct = new ComboBox<>(FXCollections.observableArrayList(retailOptions));
        retailProduct.setPromptText("Select retail product");

        TextField packetQuantity = new TextField("1");
        packetQuantity.setPromptText("Packets to produce");

        TextField linkedBulk = new TextField();
        linkedBulk.setEditable(false);

        TextField ratio = new TextField();
        ratio.setEditable(false);

        TextField requiredBulk = new TextField();
        requiredBulk.setEditable(false);

        TextField availableBulk = new TextField();
        availableBulk.setEditable(false);

        Label validation = new Label("Select a retail product and quantity to convert.");

        Runnable recalculate = () -> {
            String selected = retailProduct.getValue();
            if (selected == null || !selected.contains(" - ")) {
                linkedBulk.clear();
                ratio.clear();
                requiredBulk.clear();
                availableBulk.clear();
                validation.setText("Retail product must have a conversion rule.");
                validation.setTextFill(Color.web("#b42318"));
                return;
            }

            String retailCode = selected.substring(0, selected.indexOf(" - "));
            PackingConversionRule rule = rulesByCode.get(retailCode);
            if (rule == null) {
                linkedBulk.clear();
                ratio.clear();
                requiredBulk.clear();
                availableBulk.clear();
                validation.setText("Retail product must have a conversion rule.");
                validation.setTextFill(Color.web("#b42318"));
                return;
            }

            linkedBulk.setText(rule.bulkLabel());
            ratio.setText(rule.ratio().stripTrailingZeros().toPlainString() + " " + rule.unit());

            BigDecimal packets;
            try {
                packets = new BigDecimal(packetQuantity.getText().trim());
            } catch (RuntimeException ex) {
                requiredBulk.clear();
                validation.setText("Conversion quantity must be greater than zero.");
                validation.setTextFill(Color.web("#b42318"));
                return;
            }

            if (packets.compareTo(BigDecimal.ZERO) <= 0) {
                requiredBulk.clear();
                validation.setText("Conversion quantity must be greater than zero.");
                validation.setTextFill(Color.web("#b42318"));
                return;
            }

            BigDecimal required = packets.multiply(rule.ratio()).setScale(3, RoundingMode.HALF_UP);
            requiredBulk.setText(required.stripTrailingZeros().toPlainString() + " " + rule.unit());

            ProductStockSnapshot bulk = stockByCode.get(rule.bulkCode());
            BigDecimal available = bulk == null ? BigDecimal.ZERO : bulk.currentStock();
            availableBulk.setText(available.stripTrailingZeros().toPlainString() + " " + rule.unit());

            if (available.compareTo(required) < 0) {
                validation.setText("Insufficient bulk stock");
                validation.setTextFill(Color.web("#b42318"));
            } else {
                validation.setText("Ready for conversion.");
                validation.setTextFill(Color.web("#087443"));
            }
        };

        retailProduct.valueProperty().addListener((obs, oldVal, newVal) -> recalculate.run());
        packetQuantity.textProperty().addListener((obs, oldVal, newVal) -> recalculate.run());

        if (!retailOptions.isEmpty()) {
            retailProduct.setValue(retailOptions.get(0));
        }
        recalculate.run();

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.add(new Label("Retail Product"), 0, 0);
        form.add(retailProduct, 1, 0);
        form.add(new Label("Quantity to Produce"), 0, 1);
        form.add(packetQuantity, 1, 1);
        form.add(new Label("Linked Bulk Product"), 0, 2);
        form.add(linkedBulk, 1, 2);
        form.add(new Label("Conversion Ratio"), 0, 3);
        form.add(ratio, 1, 3);
        form.add(new Label("Required Bulk Quantity"), 0, 4);
        form.add(requiredBulk, 1, 4);
        form.add(new Label("Available Bulk Stock"), 0, 5);
        form.add(availableBulk, 1, 5);
        form.add(new Label("Validation"), 0, 6);
        form.add(validation, 1, 6);

        dialog.getDialogPane().setContent(form);
        dialog.setResultConverter(button -> {
            if (button != ButtonType.OK) {
                return null;
            }

            String selected = retailProduct.getValue();
            if (selected == null || !selected.contains(" - ")) {
                throw new IllegalArgumentException("Retail product must have a conversion rule.");
            }

            String retailCode = selected.substring(0, selected.indexOf(" - "));
            PackingConversionRule rule = rulesByCode.get(retailCode);
            if (rule == null) {
                throw new IllegalArgumentException("Retail product must have a conversion rule.");
            }

            BigDecimal packets = new BigDecimal(packetQuantity.getText().trim());
            if (packets.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Conversion quantity must be greater than zero.");
            }

            BigDecimal required = packets.multiply(rule.ratio()).setScale(3, RoundingMode.HALF_UP);
            ProductStockSnapshot bulk = stockByCode.get(rule.bulkCode());
            BigDecimal available = bulk == null ? BigDecimal.ZERO : bulk.currentStock();
            if (available.compareTo(required) < 0) {
                throw new IllegalArgumentException("Insufficient bulk stock");
            }

            return new StockConversionDialogInput(retailCode, packets);
        });

        try {
            Optional<StockConversionDialogInput> result = dialog.showAndWait();
            return result.orElse(null);
        } catch (RuntimeException ex) {
            error("Invalid Input", ex.getMessage());
            return null;
        }
    }

    private Node conversionRulesManagementPage() {
        VBox root = pageRoot("Conversion Rules", "Define and control bulk-to-retail conversion relationships");

        TextField search = new TextField();
        search.setPromptText("Search by retail or bulk product");
        search.getStyleClass().add("search-field");

        ComboBox<String> statusFilter = new ComboBox<>(FXCollections.observableArrayList("ALL", "ACTIVE", "INACTIVE"));
        statusFilter.setValue("ALL");

        Button add = new Button("Add Rule");
        Button edit = new Button("Edit Rule");
        Button toggleStatus = new Button("Deactivate");
        Button delete = new Button("Delete");
        add.getStyleClass().add("primary-button");
        toggleStatus.getStyleClass().add("danger-button");
        delete.getStyleClass().add("danger-button");
        applyPermissionVisibility(add, "conversion_rules:add");
        applyPermissionVisibility(edit, "conversion_rules:edit");
        applyPermissionVisibility(toggleStatus, "conversion_rules:edit");
        applyPermissionVisibility(delete, "conversion_rules:delete");

        HBox actions = new HBox(10, search, statusFilter, add, edit, toggleStatus, delete);
        actions.getStyleClass().add("module-actions");
        HBox.setHgrow(search, Priority.ALWAYS);

        List<String> columns = List.of("Retail Product Name", "Bulk Product Name", "Conversion Quantity", "Unit",
                "Status", "Description");
        TableView<RowData> table = simpleTable(columns, List.of());

        final List<List<String>>[] allRows = new List[] { List.of() };
        final List<List<String>>[] filteredRows = new List[] { List.of() };

        Runnable applyFilters = () -> {
            String term = search.getText() == null ? "" : search.getText().trim().toLowerCase();
            String status = statusFilter.getValue() == null ? "ALL" : statusFilter.getValue();

            List<List<String>> matched = new ArrayList<>();
            List<List<String>> display = new ArrayList<>();
            for (List<String> row : allRows[0]) {
                String retail = valueAt(row, 1);
                String bulk = valueAt(row, 2);
                String rowStatus = valueAt(row, 5);

                boolean matchesSearch = term.isBlank()
                        || retail.toLowerCase().contains(term)
                        || bulk.toLowerCase().contains(term);
                if (!matchesSearch) {
                    continue;
                }
                if (!"ALL".equalsIgnoreCase(status) && !status.equalsIgnoreCase(rowStatus)) {
                    continue;
                }

                matched.add(row);
                display.add(List.of(
                        valueAt(row, 1),
                        valueAt(row, 2),
                        valueAt(row, 3),
                        valueAt(row, 4),
                        valueAt(row, 5),
                        valueAt(row, 8)));
            }

            filteredRows[0] = matched;
            table.setItems(FXCollections.observableArrayList(toRows(display)));
        };

        Runnable refreshData = () -> {
            allRows[0] = moduleDataService.rowsFor(ModuleId.CONVERSION_RULES, 500);
            applyFilters.run();
        };

        Runnable updateToggleButtonState = () -> {
            int idx = table.getSelectionModel().getSelectedIndex();
            if (idx < 0 || idx >= filteredRows[0].size()) {
                toggleStatus.setText("Deactivate");
                toggleStatus.getStyleClass().remove("primary-button");
                toggleStatus.getStyleClass().remove("danger-button");
                toggleStatus.getStyleClass().add("danger-button");
                return;
            }

            String rowStatus = valueAt(filteredRows[0].get(idx), 5);
            boolean inactive = "INACTIVE".equalsIgnoreCase(rowStatus);
            toggleStatus.setText(inactive ? "Activate" : "Deactivate");
            toggleStatus.getStyleClass().remove("primary-button");
            toggleStatus.getStyleClass().remove("danger-button");
            toggleStatus.getStyleClass().add(inactive ? "primary-button" : "danger-button");
        };

        search.textProperty().addListener((obs, oldVal, newVal) -> applyFilters.run());
        statusFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters.run());
        table.getSelectionModel().selectedIndexProperty()
                .addListener((obs, oldVal, newVal) -> updateToggleButtonState.run());

        add.setOnAction(event -> {
            try {
                List<ConversionProductOption> options = conversionRuleProductOptions();
                ConversionRuleDialogInput input = promptConversionRuleDialog(options, null);
                if (input == null) {
                    return;
                }
                List<String> values = List.of(
                        input.bulkCode(),
                        input.retailCode(),
                        input.conversionQuantity().toPlainString(),
                        input.status(),
                        input.description());
                moduleActionService.addRecord(ModuleId.CONVERSION_RULES, values, currentUserId);
                refreshData.run();
                info("Success", "Conversion rule created.");
            } catch (RuntimeException ex) {
                error("Create Failed", ex.getMessage());
            }
        });

        edit.setOnAction(event -> {
            int selectedIndex = table.getSelectionModel().getSelectedIndex();
            if (selectedIndex < 0 || selectedIndex >= filteredRows[0].size()) {
                error("Selection Required", "Select a conversion rule first.");
                return;
            }

            try {
                List<String> selected = filteredRows[0].get(selectedIndex);
                List<ConversionProductOption> options = conversionRuleProductOptions();
                ConversionRuleDialogInput defaults = new ConversionRuleDialogInput(
                        valueAt(selected, 6),
                        valueAt(selected, 7),
                        new BigDecimal(valueAt(selected, 3)),
                        valueAt(selected, 5),
                        valueAt(selected, 8));

                ConversionRuleDialogInput input = promptConversionRuleDialog(options, defaults);
                if (input == null) {
                    return;
                }

                List<String> values = List.of(
                        input.bulkCode(),
                        input.retailCode(),
                        input.conversionQuantity().toPlainString(),
                        input.status(),
                        input.description());
                moduleActionService.updateRecord(ModuleId.CONVERSION_RULES, valueAt(selected, 0), values,
                        currentUserId);
                refreshData.run();
                info("Success", "Conversion rule updated.");
            } catch (RuntimeException ex) {
                error("Update Failed", ex.getMessage());
            }
        });

        toggleStatus.setOnAction(event -> {
            int selectedIndex = table.getSelectionModel().getSelectedIndex();
            if (selectedIndex < 0 || selectedIndex >= filteredRows[0].size()) {
                error("Selection Required", "Select a conversion rule first.");
                return;
            }

            try {
                List<String> selected = filteredRows[0].get(selectedIndex);
                boolean currentlyInactive = "INACTIVE".equalsIgnoreCase(valueAt(selected, 5));
                String nextStatus = currentlyInactive ? "ACTIVE" : "INACTIVE";

                List<String> values = List.of(
                        valueAt(selected, 7),
                        valueAt(selected, 6),
                        valueAt(selected, 3),
                        nextStatus,
                        valueAt(selected, 8));

                moduleActionService.updateRecord(ModuleId.CONVERSION_RULES, valueAt(selected, 0), values,
                        currentUserId);
                refreshData.run();
                updateToggleButtonState.run();
                info("Success",
                        currentlyInactive ? "Conversion rule activated successfully."
                                : "Conversion rule deactivated successfully.");
            } catch (RuntimeException ex) {
                error("Status Update Failed", ex.getMessage());
            }
        });

        delete.setOnAction(event -> {
            int selectedIndex = table.getSelectionModel().getSelectedIndex();
            if (selectedIndex < 0 || selectedIndex >= filteredRows[0].size()) {
                error("Selection Required", "Select a conversion rule first.");
                return;
            }

            List<String> selected = filteredRows[0].get(selectedIndex);
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Confirm Delete");
            confirm.setHeaderText("Delete this conversion rule?");
            confirm.setContentText("If this rule has transaction history, deletion will be blocked.");
            Optional<ButtonType> result = confirm.showAndWait();
            if (result.isEmpty() || result.get() != ButtonType.OK) {
                return;
            }

            try {
                moduleActionService.deleteRecord(ModuleId.CONVERSION_RULES, valueAt(selected, 0), currentUserId);
                refreshData.run();
                updateToggleButtonState.run();
                info("Success", "Conversion rule deleted successfully.");
            } catch (RuntimeException ex) {
                error("Delete Failed", ex.getMessage());
            }
        });

        refreshData.run();
        updateToggleButtonState.run();

        VBox card = sectionCard("Bulk-to-Retail Rules", "Standardize packing deductions and packet stock additions",
                actions, table);
        root.getChildren().add(card);
        return scrollable(root);
    }

    private List<ConversionProductOption> conversionRuleProductOptions() {
        List<List<String>> rows = moduleDataService.rowsFor(ModuleId.PRODUCTS, 1000);
        List<ConversionProductOption> result = new ArrayList<>();
        for (List<String> row : rows) {
            String code = valueAt(row, 0);
            String name = valueAt(row, 1);
            String type = valueAt(row, 4);
            String unit = valueAt(row, 5);
            String status = valueAt(row, 10);
            if (!"ACTIVE".equalsIgnoreCase(status)) {
                continue;
            }
            result.add(new ConversionProductOption(code, name, type, unit));
        }
        return result;
    }

    private ConversionRuleDialogInput promptConversionRuleDialog(List<ConversionProductOption> productOptions,
            ConversionRuleDialogInput defaults) {
        Dialog<ConversionRuleDialogInput> dialog = new Dialog<>();
        dialog.setTitle(defaults == null ? "Create Conversion Rule" : "Edit Conversion Rule");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        List<ConversionProductOption> retail = new ArrayList<>();
        List<ConversionProductOption> bulk = new ArrayList<>();
        for (ConversionProductOption option : productOptions) {
            if ("PACKED".equalsIgnoreCase(option.type())) {
                retail.add(option);
            }
            if ("BULK".equalsIgnoreCase(option.type())) {
                bulk.add(option);
            }
        }

        ComboBox<String> retailCombo = new ComboBox<>();
        ComboBox<String> bulkCombo = new ComboBox<>();
        for (ConversionProductOption option : retail) {
            retailCombo.getItems().add(option.code() + " - " + option.name());
        }
        for (ConversionProductOption option : bulk) {
            bulkCombo.getItems().add(option.code() + " - " + option.name());
        }

        TextField qtyField = new TextField(defaults == null ? "1" : defaults.conversionQuantity().toPlainString());
        TextField unitField = new TextField();
        unitField.setEditable(false);
        ComboBox<String> status = new ComboBox<>(FXCollections.observableArrayList("ACTIVE", "INACTIVE"));
        status.setValue(defaults == null ? "ACTIVE" : defaults.status());
        TextField description = new TextField(defaults == null ? "" : defaults.description());

        if (defaults != null) {
            for (String item : retailCombo.getItems()) {
                if (item.startsWith(defaults.retailCode() + " - ")) {
                    retailCombo.setValue(item);
                    break;
                }
            }
            for (String item : bulkCombo.getItems()) {
                if (item.startsWith(defaults.bulkCode() + " - ")) {
                    bulkCombo.setValue(item);
                    break;
                }
            }
        }

        Runnable syncUnit = () -> {
            String selected = bulkCombo.getValue();
            if (selected == null || !selected.contains(" - ")) {
                unitField.clear();
                return;
            }
            String code = selected.substring(0, selected.indexOf(" - "));
            for (ConversionProductOption option : bulk) {
                if (option.code().equalsIgnoreCase(code)) {
                    unitField.setText(option.unit());
                    return;
                }
            }
            unitField.clear();
        };
        bulkCombo.valueProperty().addListener((obs, oldVal, newVal) -> syncUnit.run());
        syncUnit.run();

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.add(new Label("Retail Product"), 0, 0);
        grid.add(retailCombo, 1, 0);
        grid.add(new Label("Bulk Product"), 0, 1);
        grid.add(bulkCombo, 1, 1);
        grid.add(new Label("Conversion Quantity"), 0, 2);
        grid.add(qtyField, 1, 2);
        grid.add(new Label("Unit"), 0, 3);
        grid.add(unitField, 1, 3);
        grid.add(new Label("Status"), 0, 4);
        grid.add(status, 1, 4);
        grid.add(new Label("Description"), 0, 5);
        grid.add(description, 1, 5);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(button -> {
            if (button != ButtonType.OK) {
                return null;
            }

            if (retailCombo.getValue() == null || bulkCombo.getValue() == null) {
                throw new IllegalArgumentException("Retail and bulk product must be selected.");
            }
            String retailCode = retailCombo.getValue().substring(0, retailCombo.getValue().indexOf(" - "));
            String bulkCode = bulkCombo.getValue().substring(0, bulkCombo.getValue().indexOf(" - "));
            BigDecimal qty = new BigDecimal(qtyField.getText().trim());
            if (qty.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Conversion quantity must be greater than zero.");
            }
            return new ConversionRuleDialogInput(
                    retailCode,
                    bulkCode,
                    qty,
                    status.getValue(),
                    description.getText() == null ? "" : description.getText().trim());
        });

        try {
            Optional<ConversionRuleDialogInput> result = dialog.showAndWait();
            return result.orElse(null);
        } catch (RuntimeException ex) {
            error("Invalid Input", ex.getMessage());
            return null;
        }
    }

    private record ConversionProductOption(String code, String name, String type, String unit) {
    }

    private record PackingConversionRule(String retailCode, String retailLabel, String bulkCode, String bulkLabel,
            BigDecimal ratio, String unit) {
    }

    private record StockConversionDialogInput(String retailCode, BigDecimal packetQuantity) {
    }

    private record PermissionOption(String code, String label) {
    }

    private record UserDialogInput(
            String fullName,
            String username,
            String email,
            String password,
            String phone,
            String role,
            String status,
            Set<String> allowedPermissionCodes,
            Set<String> deniedPermissionCodes) {
    }

    private record ProductStockSnapshot(String code, String name, String unit, BigDecimal currentStock) {
    }

    private record ConversionRuleDialogInput(String retailCode, String bulkCode, BigDecimal conversionQuantity,
            String status, String description) {
    }

    private Node listingPage(ModuleId moduleId, String title, List<String> columns) {
        VBox root = pageRoot(title, "Maintain master data with structured, premium workflow cards");

        TextField search = new TextField();
        search.setPromptText("Search and filter");
        search.getStyleClass().add("search-field");

        Button add = new Button("Add");
        Button edit = new Button("Edit");
        Button delete = new Button("Delete");
        add.getStyleClass().add("primary-button");
        delete.getStyleClass().add("danger-button");

        HBox actions = new HBox(10, search, add, edit, delete);
        actions.getStyleClass().add("module-actions");
        HBox.setHgrow(search, Priority.ALWAYS);

        TableView<RowData> table = simpleTable(columns, moduleDataService.rowsFor(moduleId, 200));

        add.setOnAction(event -> onAdd(moduleId, table));
        edit.setOnAction(event -> onEdit(moduleId, table));
        delete.setOnAction(event -> onDelete(moduleId, table));

        if (moduleId == ModuleId.SALES || moduleId == ModuleId.USERS || moduleId == ModuleId.CONVERSIONS) {
            add.setDisable(true);
            edit.setDisable(true);
            delete.setDisable(true);
        }

        VBox card = sectionCard("Record Management", "Use the action bar to create or update records", actions, table);
        root.getChildren().add(card);
        return scrollable(root);
    }

    private TableView<RowData> simpleTable(List<String> columns, List<List<String>> rows) {
        TableView<RowData> table = new TableView<>();
        table.getStyleClass().add("premium-table");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        for (int i = 0; i < columns.size(); i++) {
            int index = i;
            TableColumn<RowData, String> col = new TableColumn<>(columns.get(i));
            col.setCellValueFactory(data -> {
                List<String> cells = data.getValue().cells();
                String value = index < cells.size() ? cells.get(index) : "";
                return new SimpleStringProperty(value);
            });
            table.getColumns().add(col);
        }

        table.setItems(FXCollections.observableArrayList(toRows(rows)));
        table.setPrefHeight(420);
        return table;
    }

    private VBox pageRoot(String title, String subtitle) {
        Label heading = new Label(title);
        heading.getStyleClass().add("title");

        Label subheading = new Label(subtitle);
        subheading.getStyleClass().add("subtitle");

        VBox header = new VBox(4, heading, subheading);
        header.getStyleClass().add("page-heading");

        VBox box = new VBox(18, header);
        box.setPadding(new Insets(24));
        box.getStyleClass().add("content");
        box.setFillWidth(true);
        return box;
    }

    private VBox summaryCard(String title, String value, String note, String styleClass, String badgeText) {
        Label badge = new Label(badgeText);
        badge.getStyleClass().add("summary-badge");

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("card-title");

        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("card-value");

        Label noteLabel = new Label(note);
        noteLabel.getStyleClass().add("card-note");

        VBox text = new VBox(6, titleLabel, valueLabel, noteLabel);
        HBox header = new HBox(10, badge, text);
        header.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(header);
        card.getStyleClass().addAll("summary-card", styleClass);
        card.setPadding(new Insets(18));
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private VBox chartCard(String title, String subtitle, Node chart) {
        Label heading = new Label(title);
        heading.getStyleClass().add("chart-title");

        Label detail = new Label(subtitle);
        detail.getStyleClass().add("chart-subtitle");

        VBox card = new VBox(12, heading, detail, chart);
        card.getStyleClass().add("chart-card");
        card.setPadding(new Insets(18));
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private VBox tableCard(String title, String subtitle, TableView<?> table) {
        Label heading = new Label(title);
        heading.getStyleClass().add("chart-title");

        Label detail = new Label(subtitle);
        detail.getStyleClass().add("chart-subtitle");

        VBox card = new VBox(12, heading, detail, table);
        card.getStyleClass().add("table-card");
        card.setPadding(new Insets(18));
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private VBox sectionCard(String title, String subtitle, Node... children) {
        Label heading = new Label(title);
        heading.getStyleClass().add("chart-title");

        Label detail = new Label(subtitle);
        detail.getStyleClass().add("chart-subtitle");

        VBox card = new VBox(14);
        card.getStyleClass().add("section-card");
        card.setPadding(new Insets(18));
        card.getChildren().addAll(heading, detail);
        card.getChildren().addAll(children);
        return card;
    }

    private HBox actionRow(Node... controls) {
        HBox row = new HBox(10, controls);
        row.getStyleClass().add("module-actions");
        return row;
    }

    private GridPane formGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        return grid;
    }

    private void addFormRow(GridPane grid, int rowIndex, String labelText, Node field) {
        Label label = new Label(labelText);
        label.getStyleClass().add("form-subtext");
        GridPane.setHgrow(field, Priority.ALWAYS);
        if (field instanceof Region region) {
            region.setMaxWidth(Double.MAX_VALUE);
        }
        grid.add(label, 0, rowIndex);
        grid.add(field, 1, rowIndex);
    }

    private String setting(Map<String, String> settings, String key, String defaultValue) {
        String value = settings.get(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return value.trim();
    }

    private boolean boolSetting(Map<String, String> settings, String key, boolean defaultValue) {
        String value = settings.get(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return "1".equals(value) || "true".equalsIgnoreCase(value);
    }

    private String valueOrBlank(String value) {
        return value == null ? "" : value.trim();
    }

    private String defaultCurrencySymbol(String currencyCode) {
        if (currencyCode == null || currencyCode.isBlank()) {
            return "LKR";
        }
        return switch (currencyCode.trim().toUpperCase()) {
            case "USD" -> "$";
            case "EUR" -> "€";
            case "GBP" -> "£";
            case "INR" -> "₹";
            case "LKR" -> "Rs";
            default -> currencyCode.trim().toUpperCase();
        };
    }

    private String runtimeSetting(String key, String defaultValue) {
        Map<String, String> current = runtimeSettings();
        String value = current.get(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return value.trim();
    }

    private Map<String, String> runtimeSettings() {
        long now = System.currentTimeMillis();
        if (!settingsCache.isEmpty() && (now - settingsCacheAtMs) <= SETTINGS_CACHE_TTL_MS) {
            return settingsCache;
        }
        try {
            Map<String, String> latest = moduleDataService.settings();
            settingsCache = latest == null ? new LinkedHashMap<>() : new LinkedHashMap<>(latest);
            settingsCacheAtMs = now;
        } catch (RuntimeException ex) {
            if (settingsCache.isEmpty()) {
                settingsCache = new LinkedHashMap<>();
            }
        }
        return settingsCache;
    }

    private void wireDashboardCardNavigation(VBox card, ModuleId moduleId) {
        card.setOnMouseClicked(event -> navigateModule(moduleId));
    }

    private void navigateModule(ModuleId moduleId) {
        if (onNavigateModule != null && moduleId != null) {
            onNavigateModule.accept(moduleId);
            return;
        }
        if (onSettingsApplied != null) {
            onSettingsApplied.run();
        }
    }

    private void runDatabaseBackup(Path outputFile) throws IOException, InterruptedException {
        DbConnectionInfo db = dbConnectionInfo();
        ProcessBuilder pb = new ProcessBuilder(
                "mysqldump",
                "-h", db.host(),
                "-P", String.valueOf(db.port()),
                "-u", db.username(),
                "--routines",
                "--triggers",
                db.database());
        pb.environment().put("MYSQL_PWD", db.password());
        pb.redirectErrorStream(true);
        pb.redirectOutput(outputFile.toFile());
        Process process = pb.start();
        int exit = process.waitFor();
        if (exit != 0) {
            throw new IllegalStateException(
                    "Backup command failed. Ensure mysqldump is installed and available in PATH.");
        }
    }

    private void runDatabaseRestore(Path inputFile) throws IOException, InterruptedException {
        DbConnectionInfo db = dbConnectionInfo();
        ProcessBuilder pb = new ProcessBuilder(
                "mysql",
                "-h", db.host(),
                "-P", String.valueOf(db.port()),
                "-u", db.username(),
                db.database());
        pb.environment().put("MYSQL_PWD", db.password());
        pb.redirectErrorStream(true);
        pb.redirectInput(inputFile.toFile());
        pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);
        Process process = pb.start();
        int exit = process.waitFor();
        if (exit != 0) {
            throw new IllegalStateException(
                    "Restore command failed. Ensure mysql client is installed and backup file is valid.");
        }
    }

    private void runDatabaseSql(String sql) throws IOException, InterruptedException {
        DbConnectionInfo db = dbConnectionInfo();
        ProcessBuilder pb = new ProcessBuilder(
                "mysql",
                "-h", db.host(),
                "-P", String.valueOf(db.port()),
                "-u", db.username(),
                "-e", sql,
                db.database());
        pb.environment().put("MYSQL_PWD", db.password());
        pb.redirectErrorStream(true);
        pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);
        Process process = pb.start();
        int exit = process.waitFor();
        if (exit != 0) {
            throw new IllegalStateException(
                    "Database command failed. Ensure mysql client is installed and credentials are valid.");
        }
    }

    private DbConnectionInfo dbConnectionInfo() {
        String dbUrl = AppProperties.get("db.url");
        String username = AppProperties.get("db.username");
        String password = AppProperties.get("db.password");

        String normalized = dbUrl.replace("jdbc:mysql://", "");
        int queryIdx = normalized.indexOf('?');
        if (queryIdx >= 0) {
            normalized = normalized.substring(0, queryIdx);
        }

        int slashIdx = normalized.indexOf('/');
        if (slashIdx < 0 || slashIdx == normalized.length() - 1) {
            throw new IllegalStateException("Invalid db.url format: " + dbUrl);
        }

        String hostPort = normalized.substring(0, slashIdx);
        String database = normalized.substring(slashIdx + 1);

        String host = hostPort;
        int port = 3306;
        int colonIdx = hostPort.indexOf(':');
        if (colonIdx > 0 && colonIdx < hostPort.length() - 1) {
            host = hostPort.substring(0, colonIdx);
            port = Integer.parseInt(hostPort.substring(colonIdx + 1));
        }
        return new DbConnectionInfo(host, port, database, username, password);
    }

    private Node scrollable(VBox content) {
        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.getStyleClass().add("dashboard-scroll");
        scrollPane.setFitToWidth(true);
        scrollPane.setPannable(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        return scrollPane;
    }

    private LineChart<String, Number> lineChart() {
        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        LineChart<String, Number> chart = new LineChart<>(xAxis, yAxis);
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setCreateSymbols(true);
        chart.getStyleClass().add("premium-chart");

        var series = new LineChart.Series<String, Number>();
        series.setName("Sales");
        List<List<String>> rows = moduleDataService.dashboardDailySales(7);
        for (List<String> row : rows) {
            if (row.size() < 2) {
                continue;
            }
            series.getData().add(new LineChart.Data<>(row.get(0), parseAmount(row.get(1))));
        }
        chart.getData().add(series);
        return chart;
    }

    private BarChart<String, Number> barChart() {
        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        BarChart<String, Number> chart = new BarChart<>(xAxis, yAxis);
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.getStyleClass().add("premium-chart");

        var series = new BarChart.Series<String, Number>();
        series.getData().add(new BarChart.Data<>("Beverages", 42));
        series.getData().add(new BarChart.Data<>("Snacks", 58));
        series.getData().add(new BarChart.Data<>("Household", 36));
        series.getData().add(new BarChart.Data<>("Electronics", 28));
        chart.getData().add(series);
        return chart;
    }

    private BarChart<String, Number> monthlyComparisonChart() {
        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setLabel("Month");
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Amount");
        BarChart<String, Number> chart = new BarChart<>(xAxis, yAxis);
        chart.setLegendVisible(true);
        chart.setAnimated(false);
        chart.getStyleClass().add("premium-chart");

        BarChart.Series<String, Number> incomeSeries = new BarChart.Series<>();
        incomeSeries.setName("Income");

        BarChart.Series<String, Number> expenseSeries = new BarChart.Series<>();
        expenseSeries.setName("Expenses");

        List<List<String>> rows = moduleDataService.dashboardMonthlyIncomeVsExpense(6);
        for (List<String> row : rows) {
            if (row.size() < 3) {
                continue;
            }
            String month = row.get(0);
            incomeSeries.getData().add(new BarChart.Data<>(month, parseAmount(row.get(1))));
            expenseSeries.getData().add(new BarChart.Data<>(month, parseAmount(row.get(2))));
        }

        chart.getData().addAll(incomeSeries, expenseSeries);
        chart.setCategoryGap(24);
        chart.setBarGap(6);
        return chart;
    }

    private TableView<TopProductRow> topSellingProductsTable() {
        TableView<TopProductRow> table = new TableView<>();
        table.getStyleClass().addAll("premium-table", "products-table");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<TopProductRow, String> imageColumn = new TableColumn<>("Image");
        imageColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().imageTag()));
        imageColumn.setPrefWidth(90);
        imageColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(item);
                badge.getStyleClass().add("product-image-badge");
                setGraphic(badge);
            }
        });

        TableColumn<TopProductRow, String> nameColumn = new TableColumn<>("Product");
        nameColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().name()));

        TableColumn<TopProductRow, String> revenueColumn = new TableColumn<>("Revenue");
        revenueColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().revenue()));

        TableColumn<TopProductRow, String> storeColumn = new TableColumn<>("Section");
        storeColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().store()));

        table.getColumns().addAll(imageColumn, nameColumn, revenueColumn, storeColumn);
        List<List<String>> rows = moduleDataService.dashboardTopProducts(5);
        List<TopProductRow> items = new ArrayList<>();
        for (List<String> row : rows) {
            if (row.size() < 4) {
                continue;
            }
            String name = row.get(1);
            String category = row.get(2);
            items.add(new TopProductRow(shortCode(name), name, formatMoney(parseAmount(row.get(3))), category));
        }
        table.setItems(FXCollections.observableArrayList(items));
        table.setPrefHeight(292);
        return table;
    }

    private VBox donutPanel() {
        List<PieChart.Data> salesByCategory = pieDataFromRows(moduleDataService.dashboardSalesByCategory(4));
        List<PieChart.Data> purchasesBySupplier = pieDataFromRows(moduleDataService.dashboardPurchasesBySupplier(4));

        VBox panel = new VBox(16,
                donutChartCard("Sales by Category", salesByCategory),
                donutChartCard("Purchases by Supplier", purchasesBySupplier));
        panel.getStyleClass().add("donut-panel");
        return panel;
    }

    private List<PieChart.Data> pieDataFromRows(List<List<String>> rows) {
        List<PieChart.Data> data = new ArrayList<>();
        for (List<String> row : rows) {
            if (row.size() < 2) {
                continue;
            }
            data.add(new PieChart.Data(row.get(0), parseAmount(row.get(1)).doubleValue()));
        }
        if (data.isEmpty()) {
            data.add(new PieChart.Data("No Data", 1));
        }
        return data;
    }

    private VBox donutChartCard(String title, List<PieChart.Data> data) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("chart-title");

        PieChart pieChart = new PieChart(FXCollections.observableArrayList(data));
        pieChart.setLabelsVisible(false);
        pieChart.setLegendVisible(true);
        pieChart.setPrefSize(260, 200);
        pieChart.getStyleClass().add("premium-donut");

        Circle hole = new Circle(52);
        hole.getStyleClass().add("donut-hole");

        StackPane donut = new StackPane(pieChart, hole);
        donut.getStyleClass().add("donut-wrap");

        VBox card = new VBox(10, titleLabel, donut);
        card.getStyleClass().add("chart-card");
        card.setPadding(new Insets(16));
        return card;
    }

    private TableView<RowData> dashboardTable(List<String> columns, List<List<String>> rows) {
        return simpleTable(columns, rows);
    }

    private List<RowData> toRows(List<List<String>> rows) {
        List<RowData> result = new java.util.ArrayList<>();
        for (List<String> row : rows) {
            result.add(new RowData(row));
        }
        return result;
    }

    private void refreshTable(TableView<RowData> table, ModuleId moduleId, int limit) {
        table.setItems(FXCollections.observableArrayList(toRows(moduleDataService.rowsFor(moduleId, limit))));
    }

    private void onAdd(ModuleId moduleId, TableView<RowData> table) {
        try {
            if (moduleId == ModuleId.PURCHASES) {
                List<String> values = promptFields("Add Purchase",
                        List.of("Supplier Code", "Product Code", "Quantity", "Unit Cost"), List.of("", "", "1", "0"));
                if (values == null) {
                    return;
                }
                moduleActionService.recordPurchase(values.get(0), values.get(1), new BigDecimal(values.get(2)),
                        new BigDecimal(values.get(3)), currentUserId);
            } else if (moduleId == ModuleId.CONVERSIONS) {
                List<String> values = promptFields("Stock Packing", List.of("Retail Product Code", "Packet Quantity"),
                        List.of("", "1"));
                if (values == null) {
                    return;
                }
                moduleActionService.createConversion(values.get(0), new BigDecimal(values.get(1)), currentUserId);
            } else {
                List<String> values = promptFieldsForModule(moduleId, null);
                if (values == null) {
                    return;
                }
                moduleActionService.addRecord(moduleId, values, currentUserId);
            }
            refreshTable(table, moduleId, 200);
            info("Success", "Record added successfully.");
        } catch (RuntimeException ex) {
            error("Add Failed", ex.getMessage());
        }
    }

    private void onEdit(ModuleId moduleId, TableView<RowData> table) {
        RowData selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            error("Selection Required", "Select a record first.");
            return;
        }

        try {
            List<String> editDefaults = selected.cells();
            if (moduleId == ModuleId.CONVERSION_RULES && selected.cells().size() >= 5) {
                editDefaults = selected.cells().subList(1, 5);
            }
            List<String> values = promptFieldsForModule(moduleId, editDefaults);
            if (values == null) {
                return;
            }
            String key = selected.cells().get(0);
            moduleActionService.updateRecord(moduleId, key, values, currentUserId);
            refreshTable(table, moduleId, 200);
            info("Success", "Record updated successfully.");
        } catch (RuntimeException ex) {
            error("Update Failed", ex.getMessage());
        }
    }

    private void onDelete(ModuleId moduleId, TableView<RowData> table) {
        RowData selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            error("Selection Required", "Select a record first.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Delete");
        confirm.setHeaderText("Delete selected record?");
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }

        try {
            moduleActionService.deleteRecord(moduleId, selected.cells().get(0), currentUserId);
            refreshTable(table, moduleId, 200);
            info("Success", "Record deleted successfully.");
        } catch (RuntimeException ex) {
            error("Delete Failed", ex.getMessage());
        }
    }

    private List<String> promptFieldsForModule(ModuleId moduleId, List<String> defaults) {
        return switch (moduleId) {
            case PRODUCTS -> promptProductFields(defaults);
            case STOCK ->
                promptFields("Stock Item",
                        List.of("Code", "Name", "Type (NORMAL/BULK/PACKED)", "Target Stock", "Price"),
                        defaultsOr(defaults, List.of("", "", "NORMAL", "0", "0")));
            case CATEGORIES -> promptFields("Category", List.of("Name", "Description", "Status"),
                    defaultsOr(defaults, List.of("", "", "ACTIVE")));
            case SUPPLIERS -> promptFields("Supplier",
                    List.of("Code (blank = auto)", "Name", "Company", "Phone", "Email", "Address", "Notes",
                            "Status"),
                    defaultsOr(defaults, List.of("", "", "", "", "", "", "", "ACTIVE")));
            case CUSTOMERS -> promptFields("Customer",
                    List.of("Code (blank = auto)", "Name", "Phone", "Email", "Address", "Status"),
                    defaultsOr(defaults, List.of("", "", "", "", "", "ACTIVE")));
            case CONVERSION_RULES -> promptFields("Conversion Rule",
                    List.of("Source Product Code", "Target Product Code", "Ratio", "Status"),
                    defaultsOr(defaults, List.of("", "", "1", "ACTIVE")));
            default -> null;
        };
    }

    private List<String> promptFields(String title, List<String> labels, List<String> defaults) {
        Dialog<List<String>> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);

        java.util.ArrayList<TextField> fields = new java.util.ArrayList<>();
        for (int i = 0; i < labels.size(); i++) {
            Label label = new Label(labels.get(i));
            TextField field = new TextField(defaults.get(i));
            fields.add(field);
            grid.add(label, 0, i);
            grid.add(field, 1, i);
        }

        dialog.getDialogPane().setContent(grid);
        dialog.setResultConverter(button -> {
            if (button != ButtonType.OK) {
                return null;
            }
            java.util.ArrayList<String> values = new java.util.ArrayList<>();
            for (TextField field : fields) {
                values.add(field.getText().trim());
            }
            return values;
        });

        Optional<List<String>> result = dialog.showAndWait();
        return result.orElse(null);
    }

    private List<String> promptProductFields(List<String> defaults) {
        boolean editing = defaults != null && !defaults.isEmpty();
        List<String> resolved = defaultsOr(defaults,
                List.of(
                        moduleDataService.previewNextProductCode(),
                        "", "", "", "", "", "", "pcs", "pcs", "pcs",
                        "0.00", "0.00", "0.00", "0", "0", "0", "0", "", "", "", "0", "0", "",
                        "ACTIVE", "", "NORMAL", "", "1"));

        Dialog<List<String>> dialog = new Dialog<>();
        dialog.setTitle(editing ? "Edit Product" : "Add Product");
        dialog.getDialogPane().getStyleClass().add("product-form-dialog");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        VBox shell = new VBox(16);
        shell.getStyleClass().add("product-form-shell");

        Label title = new Label(editing ? "Edit Product" : "Add New Product");
        title.getStyleClass().add("product-form-title");
        Label subtitle = new Label(
                "Premium grocery product setup for billing, inventory, suppliers, and expiry tracking");
        subtitle.getStyleClass().add("product-form-subtitle");

        HBox headerStats = new HBox(10);
        headerStats.getStyleClass().add("product-form-stats");
        Label idChip = chipLabel("ID: " + valueAt(resolved, 0));
        Label modeChip = chipLabel(editing ? "Editing" : "New Item");
        Label stockChip = chipLabel("Stock: " + (valueAt(resolved, 14).isBlank() ? "0" : valueAt(resolved, 14)));
        headerStats.getChildren().addAll(idChip, modeChip, stockChip);

        TextField productId = new TextField(valueAt(resolved, 0));
        productId.setEditable(false);
        productId.setFocusTraversable(false);
        productId.getStyleClass().addAll("readonly-field", "product-form-control", "product-form-readonly");
        Label skuHelp = new Label("Auto-generated unique code");
        skuHelp.getStyleClass().addAll("hint", "product-form-hint");
        VBox idBox = buildProductField("Product ID / SKU Code", productId, skuHelp);

        TextField productName = new TextField(valueAt(resolved, 1));
        productName.getStyleClass().add("product-form-control");

        TextField searchName = new TextField(valueAt(resolved, 29));
        searchName.getStyleClass().add("product-form-control");

        TextField printName = new TextField(valueAt(resolved, 30));
        printName.getStyleClass().add("product-form-control");

        TextField labelName = new TextField(valueAt(resolved, 31));
        labelName.getStyleClass().add("product-form-control");

        TextField unicodeName = new TextField(valueAt(resolved, 32));
        unicodeName.getStyleClass().add("product-form-control");

        TextArea altBarcodes = new TextArea(valueAt(resolved, 33));
        altBarcodes.getStyleClass().addAll("product-form-control", "product-form-textarea");
        altBarcodes.setPrefRowCount(2);

        TextField barcode = new TextField(valueAt(resolved, 2));
        barcode.getStyleClass().add("product-form-control");
        barcode.setEditable(false);
        barcode.setPromptText("Scan using barcode machine");

        Label barcodePreview = new Label(barcode.getText().isBlank() ? "Waiting for barcode scan" : barcode.getText());
        barcodePreview.getStyleClass().add("product-form-barcode-preview");

        Button scanBarcode = new Button("Scan Barcode");
        scanBarcode.getStyleClass().add("primary-button");
        Button clearBarcode = new Button("Clear");
        Button barcodeValidate = new Button("Validate");
        HBox barcodeActions = new HBox(8, scanBarcode, barcodeValidate, clearBarcode);
        barcodeActions.getStyleClass().add("product-form-inline-actions");

        Runnable updateBarcodePreview = () -> {
            String value = barcode.getText() == null ? "" : barcode.getText().trim();
            barcodePreview.setText(value.isBlank() ? "Waiting for barcode scan" : value);
        };

        scanBarcode.setOnAction(event -> {
            String scanned = promptBarcodeScan();
            if (scanned != null && !scanned.isBlank()) {
                barcode.setText(scanned.trim());
                updateBarcodePreview.run();
            }
        });
        barcodeValidate.setOnAction(event -> {
            String value = barcode.getText() == null ? "" : barcode.getText().trim();
            if (!value.isBlank() && !isValidBarcodeValue(value)) {
                error("Invalid Barcode", "Use only letters, numbers, '-', '_', or '.'.");
            }
        });
        clearBarcode.setOnAction(event -> {
            barcode.clear();
            updateBarcodePreview.run();
        });
        barcode.textProperty().addListener((obs, oldVal, newVal) -> updateBarcodePreview.run());

        TextField category = new TextField(valueAt(resolved, 3));
        category.getStyleClass().add("product-form-control");
        Button addCategory = new Button("Add New");

        TextField subCategory = new TextField(valueAt(resolved, 4));
        subCategory.getStyleClass().add("product-form-control");
        Button addSubCategory = new Button("Add New");

        TextField brand = new TextField(valueAt(resolved, 5));
        brand.getStyleClass().add("product-form-control");
        Button addBrand = new Button("Add New");

        TextField supplier = new TextField(valueAt(resolved, 6));
        supplier.getStyleClass().add("product-form-control");
        Button addSupplier = new Button("Add Supplier");

        TextField unitType = new TextField(valueAt(resolved, 7));
        unitType.getStyleClass().add("product-form-control");
        Button addUnit = new Button("Add New");

        TextField purchaseUnit = new TextField(valueAt(resolved, 8));
        purchaseUnit.getStyleClass().add("product-form-control");

        TextField salesUnit = new TextField(valueAt(resolved, 9));
        salesUnit.getStyleClass().add("product-form-control");

        TextField costPrice = new TextField(valueAt(resolved, 10));
        costPrice.getStyleClass().add("product-form-control");

        TextField sellingPrice = new TextField(valueAt(resolved, 11));
        sellingPrice.getStyleClass().add("product-form-control");

        TextField wholesalePrice = new TextField(valueAt(resolved, 12));
        wholesalePrice.getStyleClass().add("product-form-control");

        TextField openingStock = new TextField(valueAt(resolved, 13));
        openingStock.getStyleClass().add("product-form-control");

        TextField currentStock = new TextField(valueAt(resolved, 14));
        currentStock.getStyleClass().add("product-form-control");

        TextField minimumStockLevel = new TextField(valueAt(resolved, 15));
        minimumStockLevel.getStyleClass().add("product-form-control");

        TextField reorderLevel = new TextField(valueAt(resolved, 16));
        reorderLevel.getStyleClass().add("product-form-control");

        TextField expiryDate = new TextField(valueAt(resolved, 17));
        expiryDate.getStyleClass().add("product-form-control");
        expiryDate.setPromptText("yyyy-MM-dd");

        TextField manufacturingDate = new TextField(valueAt(resolved, 18));
        manufacturingDate.getStyleClass().add("product-form-control");
        manufacturingDate.setPromptText("yyyy-MM-dd");

        TextField batchNumber = new TextField(valueAt(resolved, 19));
        batchNumber.getStyleClass().add("product-form-control");

        TextField taxVat = new TextField(valueAt(resolved, 20));
        taxVat.getStyleClass().add("product-form-control");

        TextField discount = new TextField(valueAt(resolved, 21));
        discount.getStyleClass().add("product-form-control");

        TextField productImage = new TextField(valueAt(resolved, 22));
        productImage.getStyleClass().add("product-form-control");
        productImage.setEditable(false);
        productImage.setPromptText("Choose an image file or drop one here");

        Button browseImage = new Button("Browse Image");
        browseImage.getStyleClass().add("primary-button");
        Button clearImage = new Button("Clear");
        HBox imageActions = new HBox(8, browseImage, clearImage);
        imageActions.getStyleClass().add("product-form-inline-actions");

        ImageView imagePreview = new ImageView();
        imagePreview.setFitWidth(180);
        imagePreview.setFitHeight(180);
        imagePreview.setPreserveRatio(true);
        imagePreview.getStyleClass().add("product-image-preview");

        StackPane imageDropZone = new StackPane(imagePreview);
        imageDropZone.getStyleClass().add("product-image-dropzone");
        imageDropZone.setMinHeight(200);
        Label imageDropHint = new Label("Drop product image here or browse");
        imageDropHint.getStyleClass().addAll("hint", "product-form-hint");
        VBox imagePanel = new VBox(10, imageDropZone, imageDropHint, imageActions, productImage);

        Label imageHint = new Label("No image selected");
        imageHint.getStyleClass().addAll("hint", "product-form-hint");

        Runnable refreshImagePreview = () -> {
            String value = productImage.getText() == null ? "" : productImage.getText().trim();
            if (value.isBlank()) {
                imagePreview.setImage(null);
                imageHint.setText("No image selected");
                return;
            }
            try {
                Image image = new Image(Path.of(value).toUri().toString(), 120, 120, true, true);
                imagePreview.setImage(image);
                imageHint.setText(Path.of(value).getFileName().toString());
            } catch (Exception ex) {
                imagePreview.setImage(null);
                imageHint.setText("Cannot preview selected image");
            }
        };

        browseImage.setOnAction(event -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Select Product Image");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                    "Image Files", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp", "*.webp"));
            File selected = chooser.showOpenDialog(dialog.getDialogPane().getScene() == null
                    ? null
                    : dialog.getDialogPane().getScene().getWindow());
            if (selected != null) {
                productImage.setText(selected.getAbsolutePath());
                refreshImagePreview.run();
            }
        });
        clearImage.setOnAction(event -> {
            productImage.clear();
            refreshImagePreview.run();
        });
        refreshImagePreview.run();

        imageDropZone.setOnDragOver(event -> {
            if (event.getDragboard().hasFiles()) {
                event.acceptTransferModes(javafx.scene.input.TransferMode.COPY);
            }
            event.consume();
        });
        imageDropZone.setOnDragDropped(event -> {
            var files = event.getDragboard().getFiles();
            if (files != null && !files.isEmpty()) {
                File selected = files.get(0);
                productImage.setText(selected.getAbsolutePath());
                refreshImagePreview.run();
                event.setDropCompleted(true);
            }
            event.consume();
        });

        ComboBox<String> status = new ComboBox<>(FXCollections.observableArrayList("ACTIVE", "INACTIVE"));
        status.getStyleClass().add("product-form-control");
        String statusDefault = valueAt(resolved, 23).isBlank() ? "ACTIVE" : valueAt(resolved, 23).toUpperCase();
        status.setValue(statusDefault);

        RadioButton activeRadio = new RadioButton("Active");
        RadioButton inactiveRadio = new RadioButton("Inactive");
        ToggleGroup statusGroup = new ToggleGroup();
        activeRadio.setToggleGroup(statusGroup);
        inactiveRadio.setToggleGroup(statusGroup);
        activeRadio.setSelected("ACTIVE".equalsIgnoreCase(statusDefault));
        inactiveRadio.setSelected(!activeRadio.isSelected());
        HBox statusToggles = new HBox(14, activeRadio, inactiveRadio);
        statusToggles.getStyleClass().add("product-form-toggle-row");

        TextArea description = new TextArea(valueAt(resolved, 24));
        description.getStyleClass().addAll("product-form-control", "product-form-textarea");
        description.setPrefRowCount(3);

        ComboBox<String> productType = new ComboBox<>(FXCollections.observableArrayList("NORMAL", "BULK", "PACKED"));
        productType.getStyleClass().add("product-form-control");
        productType.setValue(valueAt(resolved, 25).isBlank() ? "NORMAL" : valueAt(resolved, 25).toUpperCase());

        TextField linkedBulkProductCode = new TextField(valueAt(resolved, 26));
        linkedBulkProductCode.getStyleClass().add("product-form-control");
        linkedBulkProductCode.setPromptText("Required for PACKED type");

        TextField conversionRatio = new TextField(valueAt(resolved, 27).isBlank() ? "1" : valueAt(resolved, 27));
        conversionRatio.getStyleClass().add("product-form-control");
        conversionRatio.setPromptText("Required for PACKED type");

        TextField marginPercent = new TextField(valueAt(resolved, 34).isBlank() ? "0" : valueAt(resolved, 34));
        marginPercent.getStyleClass().add("product-form-control");

        Label marginPreview = new Label("Margin auto-calculates from cost and selling price");
        marginPreview.getStyleClass().add("product-form-hint");
        Runnable updatePricing = () -> {
            BigDecimal cost = parseMoneyOrZero(costPrice.getText());
            BigDecimal sale = parseMoneyOrZero(sellingPrice.getText());
            if (cost.compareTo(BigDecimal.ZERO) > 0 && sale.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal margin = sale.subtract(cost).divide(cost, 4, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100));
                marginPercent.setText(margin.setScale(2, RoundingMode.HALF_UP).toPlainString());
                marginPreview.setText("Margin: " + margin.setScale(2, RoundingMode.HALF_UP).toPlainString() + "%");
            }
        };
        costPrice.textProperty().addListener((obs, oldVal, newVal) -> updatePricing.run());
        sellingPrice.textProperty().addListener((obs, oldVal, newVal) -> updatePricing.run());
        marginPercent.textProperty().addListener((obs, oldVal, newVal) -> {
            BigDecimal cost = parseMoneyOrZero(costPrice.getText());
            BigDecimal margin = parseMoneyOrZero(newVal);
            if (cost.compareTo(BigDecimal.ZERO) > 0 && margin.compareTo(BigDecimal.ZERO) >= 0) {
                BigDecimal sale = cost
                        .add(cost.multiply(margin).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
                if (parseMoneyOrZero(sellingPrice.getText()).compareTo(sale) != 0) {
                    sellingPrice.setText(sale.setScale(2, RoundingMode.HALF_UP).toPlainString());
                }
            }
        });

        CheckBox autoFilling = new CheckBox("Auto Filling");
        autoFilling.getStyleClass().add("product-toggle");
        CheckBox specialDiscount = new CheckBox("Special Discount");
        specialDiscount.getStyleClass().add("product-toggle");
        CheckBox saleable = new CheckBox("Saleable");
        saleable.setSelected(true);
        saleable.getStyleClass().add("product-toggle");
        CheckBox taxDeclare = new CheckBox("Tax Declare");
        taxDeclare.getStyleClass().add("product-toggle");
        CheckBox exclusiveItem = new CheckBox("Exclusive Item");
        exclusiveItem.getStyleClass().add("product-toggle");
        CheckBox serviceItem = new CheckBox("Service Item");
        serviceItem.getStyleClass().add("product-toggle");
        CheckBox rawMaterial = new CheckBox("Raw Material");
        rawMaterial.getStyleClass().add("product-toggle");
        CheckBox expiryDateToggle = new CheckBox("Expiry Alert");
        expiryDateToggle.getStyleClass().add("product-toggle");
        CheckBox trackInventory = new CheckBox("Track Inventory");
        trackInventory.setSelected(true);
        trackInventory.getStyleClass().add("product-toggle");

        final List<List<String>>[] supplierTableRows = new List[] { new ArrayList<>() };
        final List<List<String>>[] lotRows = new List[] { new ArrayList<>() };

        VBox leftColumn = new VBox(10,
                buildProductSection("Identity",
                        idBox,
                        buildProductField("Product Name", productName),
                        buildProductField("Barcode", barcode, barcodeActions),
                        buildProductField("Barcode Preview", barcodePreview),
                        buildProductField("Category", category),
                        buildProductField("Sub Category", subCategory),
                        buildProductField("Brand", brand, addBrand),
                        buildProductField("Supplier", supplier, addSupplier)),
                buildProductSection("Units & Type",
                        buildProductField("Unit Type", unitType, addUnit),
                        buildProductField("Purchase Unit", purchaseUnit),
                        buildProductField("Sales Unit", salesUnit),
                        buildProductField("Type", productType),
                        buildProductField("Linked Bulk Product Code", linkedBulkProductCode),
                        buildProductField("Conversion Ratio", conversionRatio)));
        leftColumn.getStyleClass().add("product-form-column");

        VBox rightColumn = new VBox(10,
                buildProductSection("Pricing & Stock",
                        buildProductField("Cost Price", costPrice),
                        buildProductField("Selling Price", sellingPrice),
                        buildProductField("Wholesale Price", wholesalePrice),
                        buildProductField("Margin %", marginPercent, marginPreview),
                        buildProductField("Opening Stock", openingStock),
                        buildProductField("Current Stock", currentStock),
                        buildProductField("Minimum Stock Level", minimumStockLevel),
                        buildProductField("Reorder Level", reorderLevel)),
                buildProductSection("Batch & Compliance",
                        buildProductField("Expiry Date", expiryDate),
                        buildProductField("Manufacturing Date", manufacturingDate),
                        buildProductField("Batch Number", batchNumber),
                        buildProductField("Tax / VAT", taxVat),
                        buildProductField("Discount", discount),
                        buildProductField("Status", statusToggles, status),
                        buildProductField("Description", description)));
        rightColumn.getStyleClass().add("product-form-column");

        FlowPane actionStrip = new FlowPane(10, 10);
        actionStrip.getStyleClass().add("product-form-action-strip");
        Button saveBtn = new Button(editing ? "Update" : "Save");
        Button clearBtn = new Button("Clear");
        Button deleteBtn = new Button("Delete");
        Button editBtn = new Button("Edit");
        Button addNewBtn = new Button("Add New Item");
        Button cancelBtn = new Button("Cancel");
        saveBtn.getStyleClass().add("primary-button");
        addNewBtn.getStyleClass().add("primary-button");
        deleteBtn.getStyleClass().add("danger-button");
        actionStrip.getChildren().addAll(saveBtn, clearBtn, deleteBtn, editBtn, addNewBtn, cancelBtn);

        TabPane tabs = new TabPane();
        tabs.getStyleClass().add("product-form-tab-pane");

        TableView<RowData> supplierTable = simpleTable(List.of("Supplier Code", "Supplier Name", "Purchase Price"),
                List.of());
        supplierTable.getStyleClass().add("premium-table");
        supplierTable.setPrefHeight(120);
        TableView<RowData> lotTable = simpleTable(
                List.of("Hide", "Barcode", "Cost", "Last Price", "W. Qty", "W. Price", "Dis. Qty", "Dis. Price",
                        "Nor. Price", "Max. Price", "Exp. Date"),
                List.of());
        lotTable.getStyleClass().add("premium-table");
        lotTable.setPrefHeight(240);

        TextField lotHide = new TextField("N");
        TextField lotBarcode = new TextField();
        TextField lotCost = new TextField("0.00");
        TextField lotLastPrice = new TextField("0.00");
        TextField lotWQty = new TextField("0");
        TextField lotWPrice = new TextField("0.00");
        TextField lotDisQty = new TextField("0");
        TextField lotDisPrice = new TextField("0.00");
        TextField lotNorPrice = new TextField("0.00");
        TextField lotMaxPrice = new TextField("0.00");
        TextField lotExpDate = new TextField();
        lotExpDate.setPromptText("yyyy-MM-dd");
        Button addLotRow = new Button("Add Lot Row");
        addLotRow.getStyleClass().add("primary-button");
        FlowPane lotInput = new FlowPane(8, 8,
                lotHide, lotBarcode, lotCost, lotLastPrice, lotWQty, lotWPrice,
                lotDisQty, lotDisPrice, lotNorPrice, lotMaxPrice, lotExpDate, addLotRow);
        lotInput.getStyleClass().add("product-form-grid-chips");

        VBox detailsTab = new VBox(12,
                new HBox(14, leftColumn, rightColumn),
                sectionCard("Image Upload", "Browse or drag an image into the drop zone", imagePanel),
                sectionCard("Supplier List", "Attach multiple suppliers and purchase costs", supplierTable),
                sectionCard("Lot Information", "Lot-based pricing and expiry control", lotInput, lotTable),
                actionStrip);
        HBox.setHgrow(leftColumn, Priority.ALWAYS);
        HBox.setHgrow(rightColumn, Priority.ALWAYS);

        VBox historyTab = new VBox(10,
                sectionCard("Product History", "Recent activity for this product",
                        new Label("No product selected yet")));
        VBox insightsTab = new VBox(10,
                sectionCard("Insights", "Usage, pricing, and stock signals",
                        new Label("Fast-moving groceries should keep tighter reorder levels."),
                        new Label("Expiry-sensitive items should use lot tracking and alert days."),
                        new Label("Supplier pricing changes should be reviewed before bulk buying.")));
        VBox searchTab = new VBox(10,
                sectionCard("Search", "Quick lookup for product, barcode, or supplier", new TextField(),
                        new TextField()));

        Tab details = new Tab("Details", detailsTab);
        Tab history = new Tab("History", historyTab);
        Tab insights = new Tab("Insights", insightsTab);
        Tab searchTabItem = new Tab("Search", searchTab);
        details.setClosable(false);
        history.setClosable(false);
        insights.setClosable(false);
        searchTabItem.setClosable(false);
        tabs.getTabs().addAll(details, history, insights, searchTabItem);

        shell.getChildren().addAll(title, subtitle, headerStats, tabs);

        ScrollPane content = new ScrollPane(shell);
        content.setFitToWidth(true);
        content.setPrefViewportHeight(640);
        content.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().setPrefWidth(980);

        applyPermissionVisibility(saveBtn, "products:add");
        applyPermissionVisibility(editBtn, "products:edit");
        applyPermissionVisibility(deleteBtn, "products:delete");
        applyPermissionVisibility(addNewBtn, "products:add");

        clearBtn.setOnAction(event -> {
            if (editing) {
                productId.setText(valueAt(resolved, 0));
            } else {
                productId.setText(moduleDataService.previewNextProductCode());
            }
            barcode.clear();
            productName.clear();
            searchName.clear();
            printName.clear();
            labelName.clear();
            unicodeName.clear();
            altBarcodes.clear();
            description.clear();
            productImage.clear();
            category.clear();
            subCategory.clear();
            brand.clear();
            supplier.clear();
            unitType.setText("pcs");
            purchaseUnit.setText("pcs");
            salesUnit.setText("pcs");
            costPrice.setText("0.00");
            sellingPrice.setText("0.00");
            wholesalePrice.setText("0.00");
            openingStock.setText("0");
            currentStock.setText("0");
            minimumStockLevel.setText("0");
            reorderLevel.setText("0");
            expiryDate.clear();
            manufacturingDate.clear();
            batchNumber.clear();
            taxVat.setText("0");
            discount.setText("0");
            status.setValue("ACTIVE");
            activeRadio.setSelected(true);
            inactiveRadio.setSelected(false);
            refreshImagePreview.run();
            updateBarcodePreview.run();
        });

        cancelBtn.setOnAction(event -> dialog.close());
        editBtn.setOnAction(event -> tabs.getSelectionModel().select(details));
        addNewBtn.setOnAction(event -> {
            if (!editing) {
                clearBtn.fire();
            } else {
                productId.setText(moduleDataService.previewNextProductCode());
            }
            tabs.getSelectionModel().select(details);
        });

        saveBtn.setOnAction(event -> {
            Button okButton = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
            if (okButton != null) {
                okButton.fire();
            }
        });

        lotTable.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                tabs.getSelectionModel().select(details);
            }
        });

        dialog.setResultConverter(button -> {
            if (button != ButtonType.OK) {
                return null;
            }
            String codeValue = productId.getText() == null ? "" : productId.getText().trim();
            if (codeValue.isBlank()) {
                error("Validation Failed", "Product ID could not be generated.");
                return null;
            }
            String nameValue = productName.getText() == null ? "" : productName.getText().trim();
            if (nameValue.isBlank()) {
                error("Validation Failed", "Product Name is required.");
                return null;
            }
            String categoryValue = category.getText() == null ? "" : category.getText().trim();
            if (categoryValue.isBlank()) {
                error("Validation Failed", "Category is required.");
                return null;
            }

            String typeValue = productType.getValue() == null ? "NORMAL" : productType.getValue().trim().toUpperCase();
            String unitValue = unitType.getText() == null ? "" : unitType.getText().trim();
            if (unitValue.isBlank()) {
                unitValue = "pcs";
            }

            String stockValue;
            if (!editing && !openingStock.getText().isBlank()) {
                stockValue = openingStock.getText().trim();
            } else {
                stockValue = currentStock.getText() == null ? "0" : currentStock.getText().trim();
            }

            List<String> values = new ArrayList<>();
            values.add(codeValue);
            values.add(nameValue);
            values.add(barcode.getText() == null ? "" : barcode.getText().trim());
            values.add(categoryValue);
            values.add(typeValue);
            values.add(unitValue);
            values.add(costPrice.getText() == null ? "0" : costPrice.getText().trim());
            values.add(sellingPrice.getText() == null ? "0" : sellingPrice.getText().trim());
            values.add(minimumStockLevel.getText() == null ? "0" : minimumStockLevel.getText().trim());
            values.add(stockValue.isBlank() ? "0" : stockValue);
            values.add(linkedBulkProductCode.getText() == null ? "" : linkedBulkProductCode.getText().trim());
            values.add(conversionRatio.getText() == null || conversionRatio.getText().isBlank()
                    ? "1"
                    : conversionRatio.getText().trim());

            StringBuilder desc = new StringBuilder();
            appendProductMeta(desc, "Sub Category", subCategory.getText());
            appendProductMeta(desc, "Brand", brand.getText());
            appendProductMeta(desc, "Supplier", supplier.getText());
            appendProductMeta(desc, "Purchase Unit", purchaseUnit.getText());
            appendProductMeta(desc, "Sales Unit", salesUnit.getText());
            appendProductMeta(desc, "Wholesale Price", wholesalePrice.getText());
            appendProductMeta(desc, "Reorder Level", reorderLevel.getText());
            appendProductMeta(desc, "Expiry Date", expiryDate.getText());
            appendProductMeta(desc, "Manufacturing Date", manufacturingDate.getText());
            appendProductMeta(desc, "Batch Number", batchNumber.getText());
            appendProductMeta(desc, "Tax / VAT", taxVat.getText());
            appendProductMeta(desc, "Discount", discount.getText());
            appendProductMeta(desc, "Product Image", productImage.getText());
            appendProductMeta(desc, "Status", status.getValue());

            String userDescription = description.getText() == null ? "" : description.getText().trim();
            if (!userDescription.isBlank()) {
                if (desc.length() > 0) {
                    desc.append(" | ");
                }
                desc.append("Description: ").append(userDescription);
            }

            values.add(desc.toString());
            return values;
        });

        try {
            Optional<List<String>> result = dialog.showAndWait();
            return result.orElse(null);
        } catch (RuntimeException ex) {
            error("Validation Failed", ex.getMessage());
            return null;
        }
    }

    private VBox buildProductSection(String title, Node... items) {
        Label sectionTitle = new Label(title);
        sectionTitle.getStyleClass().add("product-form-section-title");
        VBox box = new VBox(8);
        box.getStyleClass().add("product-form-section");
        box.getChildren().add(sectionTitle);
        box.getChildren().addAll(items);
        return box;
    }

    private Label chipLabel(String text) {
        Label chip = new Label(text);
        chip.getStyleClass().add("product-form-chip");
        return chip;
    }

    private VBox buildProductField(String labelText, Node control, Node... extras) {
        Label label = new Label(labelText);
        label.getStyleClass().add("product-form-field-label");
        VBox box = new VBox(4);
        box.getChildren().add(label);
        box.getChildren().add(control);
        if (extras != null && extras.length > 0) {
            box.getChildren().addAll(extras);
        }
        return box;
    }

    private String promptBarcodeScan() {
        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle("Scan Barcode");
        dialog.setHeaderText("Use barcode scanner and press Enter");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField scannerInput = new TextField();
        scannerInput.setPromptText("Scanner input will appear here");
        scannerInput.getStyleClass().add("item-input");
        scannerInput.setOnAction(event -> {
            String value = scannerInput.getText() == null ? "" : scannerInput.getText().trim();
            if (!value.isBlank()) {
                dialog.setResult(value);
                dialog.close();
            }
        });
        dialog.getDialogPane().setContent(scannerInput);

        dialog.setResultConverter(button -> {
            if (button != ButtonType.OK) {
                return null;
            }
            return scannerInput.getText() == null ? "" : scannerInput.getText().trim();
        });

        Optional<String> result = dialog.showAndWait();
        if (result.isEmpty() || result.get().isBlank()) {
            return null;
        }
        return result.get();
    }

    private void appendProductMeta(StringBuilder target, String key, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        if (target.length() > 0) {
            target.append(" | ");
        }
        target.append(key).append(": ").append(value.trim());
    }

    private List<String> defaultsOr(List<String> selected, List<String> fallback) {
        if (selected == null || selected.isEmpty()) {
            return fallback;
        }
        return selected;
    }

    private TableView<SalesHistoryTableRow> salesHistoryTable() {
        TableView<SalesHistoryTableRow> table = new TableView<>();
        table.getStyleClass().add("premium-table");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<SalesHistoryTableRow, String> invoice = new TableColumn<>("Invoice");
        invoice.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().invoiceNo()));

        TableColumn<SalesHistoryTableRow, String> dateTime = new TableColumn<>("Date & Time");
        dateTime.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().saleDateTime()));

        TableColumn<SalesHistoryTableRow, String> customer = new TableColumn<>("Customer");
        customer.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().customerName()));

        TableColumn<SalesHistoryTableRow, String> total = new TableColumn<>("Total");
        total.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().totalAmount()));

        TableColumn<SalesHistoryTableRow, String> payment = new TableColumn<>("Payment");
        payment.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().paymentMethod()));

        TableColumn<SalesHistoryTableRow, String> discount = new TableColumn<>("Discount");
        discount.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().discount()));

        TableColumn<SalesHistoryTableRow, String> status = new TableColumn<>("Status");
        status.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().status()));

        TableColumn<SalesHistoryTableRow, String> cashier = new TableColumn<>("Cashier");
        cashier.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().cashier()));

        table.getColumns().addAll(invoice, dateTime, customer, total, payment, discount, status, cashier);
        table.setPrefHeight(460);
        return table;
    }

    private SalesHistoryFilter buildSalesFilter(
            TextField search,
            ComboBox<String> dateRange,
            TextField fromDate,
            TextField toDate,
            ComboBox<String> paymentMethod,
            ComboBox<String> status,
            TextField cashier) {
        LocalDate from = null;
        LocalDate to = null;

        if ("CUSTOM".equalsIgnoreCase(dateRange.getValue())) {
            if (fromDate.getText() != null && !fromDate.getText().isBlank()) {
                try {
                    from = LocalDate.parse(fromDate.getText().trim());
                } catch (DateTimeParseException ex) {
                    throw new IllegalArgumentException("From date must be yyyy-MM-dd");
                }
            }
            if (toDate.getText() != null && !toDate.getText().isBlank()) {
                try {
                    to = LocalDate.parse(toDate.getText().trim());
                } catch (DateTimeParseException ex) {
                    throw new IllegalArgumentException("To date must be yyyy-MM-dd");
                }
            }
        }

        return new SalesHistoryFilter(
                search.getText() == null ? "" : search.getText().trim(),
                dateRange.getValue(),
                from,
                to,
                paymentMethod.getValue(),
                status.getValue(),
                cashier.getText() == null ? "" : cashier.getText().trim());
    }

    private void openSaleDetails(TableView<SalesHistoryTableRow> table, boolean printMode) {
        SalesHistoryTableRow selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            error("Selection Required", "Select a sale first.");
            return;
        }

        Optional<SalesHistoryDetail> detailOpt = moduleDataService.salesDetail(selected.invoiceNo());
        if (detailOpt.isEmpty()) {
            error("Not Found", "Sale details not found for invoice " + selected.invoiceNo());
            return;
        }

        SalesHistoryDetail detail = detailOpt.get();

        StringBuilder body = new StringBuilder();
        body.append("Invoice: ").append(detail.invoiceNo()).append("\n");
        body.append("Date: ").append(detail.saleDateTime()).append("\n");
        body.append("Customer: ").append(detail.customerName()).append("\n");
        body.append("Cashier: ").append(detail.cashier()).append("\n");
        body.append("Payment: ").append(detail.paymentMethod()).append("\n");
        body.append("Status: ").append(detail.status()).append("\n\n");
        body.append("Items\n");
        for (SalesHistoryItem item : detail.items()) {
            body.append("- ").append(item.productName())
                    .append(" | Qty ").append(item.quantity().stripTrailingZeros().toPlainString())
                    .append(" | Unit ").append(formatMoney(item.unitPrice()))
                    .append(" | Subtotal ").append(formatMoney(item.subtotal()))
                    .append("\n");
        }
        body.append("\nSubtotal: ").append(formatMoney(detail.subtotal())).append("\n");
        body.append("Discount: ").append(formatMoney(detail.discount())).append("\n");
        body.append("Tax: ").append(formatMoney(detail.tax())).append("\n");
        body.append("Total: ").append(formatMoney(detail.total())).append("\n");
        body.append("Paid: ").append(formatMoney(detail.paidAmount())).append("\n");
        body.append("Cash Given: ").append(formatMoney(detail.cashGiven())).append("\n");
        body.append("Balance: ").append(formatMoney(detail.balance())).append("\n");

        TextArea area = new TextArea(body.toString());
        area.setEditable(false);
        area.setWrapText(true);
        area.setPrefRowCount(22);

        showLuxuryPopupWindow(
                printMode ? "Invoice Print Preview" : "Sale Details",
                printMode ? "Printable invoice" : "Transaction details",
                area,
                760,
                640);
    }

    private String csvCell(String text) {
        String value = text == null ? "" : text;
        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }

    private void showTablePrintPreview(String title, TableView<RowData> table) {
        StringBuilder body = new StringBuilder();
        body.append(title).append("\n");
        body.append("Generated: ")
                .append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")))
                .append("\n\n");

        List<String> headers = new ArrayList<>();
        for (TableColumn<RowData, ?> column : table.getColumns()) {
            headers.add(column.getText() == null ? "" : column.getText());
        }
        body.append(String.join(" | ", headers)).append("\n");

        if (table.getItems().isEmpty()) {
            body.append("(No records in current filter)\n");
        } else {
            for (RowData row : table.getItems()) {
                body.append(String.join(" | ", row.cells())).append("\n");
            }
        }

        TextArea area = new TextArea(body.toString());
        area.setEditable(false);
        area.setWrapText(true);
        area.setPrefRowCount(24);

        showLuxuryPopupWindow(
                title + " Print Preview",
                "Printable " + title,
                area,
                980,
                700);
    }

    private void info(String title, String message) {
        TextArea area = new TextArea(message == null ? "" : message);
        area.setEditable(false);
        area.setWrapText(true);
        area.setPrefRowCount(8);
        showLuxuryPopupWindow(title, "Information", area, 620, 360);
    }

    private void error(String title, String message) {
        TextArea area = new TextArea(message == null ? "" : message);
        area.setEditable(false);
        area.setWrapText(true);
        area.setPrefRowCount(8);
        showLuxuryPopupWindow(title, "Error", area, 650, 380);
    }

    private void showLuxuryPopupWindow(String title, String subtitle, Node content, double width, double height) {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle(title);
        stage.setMinWidth(540);
        stage.setMinHeight(320);

        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-size: 17px; -fx-font-weight: 800; -fx-text-fill: #0f2f4b;");

        Label subtitleLabel = new Label(subtitle == null ? "" : subtitle);
        subtitleLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #5a6f84;");

        VBox titleBox = new VBox(2, titleLabel, subtitleLabel);

        Button minimize = new Button("-");
        Button close = new Button("x");
        minimize.setStyle(
                "-fx-background-color: #dbeaf7; -fx-text-fill: #10324f; -fx-font-weight: 800; -fx-background-radius: 14;");
        close.setStyle(
                "-fx-background-color: #f3d6d6; -fx-text-fill: #6f1e1e; -fx-font-weight: 800; -fx-background-radius: 14;");
        minimize.setMinSize(30, 28);
        close.setMinSize(30, 28);
        minimize.setOnAction(event -> stage.setIconified(true));
        close.setOnAction(event -> stage.close());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox topBar = new HBox(10, titleBox, spacer, minimize, close);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(14, 16, 8, 16));
        topBar.setStyle(
                "-fx-background-color: linear-gradient(to right, #f3f8fd, #e8f1fb); -fx-border-color: #cdddee; -fx-border-width: 0 0 1 0;");

        if (content instanceof Region region) {
            region.setMaxWidth(Double.MAX_VALUE);
            region.setMaxHeight(Double.MAX_VALUE);
        }

        VBox body = new VBox(content);
        body.setPadding(new Insets(12, 16, 16, 16));
        VBox.setVgrow(content, Priority.ALWAYS);

        BorderPane root = new BorderPane();
        root.setTop(topBar);
        root.setCenter(body);
        root.setStyle(
                "-fx-background-color: #ffffff; -fx-border-color: #ccdced; -fx-border-radius: 12; -fx-background-radius: 12;");

        Scene scene = new Scene(root, width, height);
        stage.setScene(scene);
        stage.showAndWait();
    }

    private record DbConnectionInfo(String host, int port, String database, String username, String password) {
    }

    private record RowData(List<String> cells) {
    }

    private record SalesHistoryTableRow(
            Long saleId,
            String invoiceNo,
            String saleDateTime,
            String customerName,
            String totalAmount,
            String paymentMethod,
            String discount,
            String status,
            String cashier) {
    }

    private record TopProductRow(String imageTag, String name, String revenue, String store) {
    }

    private record ProductTile(
            Long productId,
            String productCode,
            String barcode,
            String name,
            String categoryName,
            String productType,
            String unit,
            BigDecimal price,
            BigDecimal stock) {
        ProductLookup toLookup() {
            return new ProductLookup(productId, productCode, barcode, name, categoryName, productType, unit, price,
                    stock);
        }
    }

    private Node financialManagementPage() {
        return new FinancialDashboard(moduleDataService, moduleActionService, currentUserId).getRoot();
    }

    private Node returnsManagementPage() {
        return new ReturnsManagementModule(moduleDataService, moduleActionService, currentUserId).getRoot();
    }

    private Node activityLoggingPage() {
        return new ActivityLoggingModule().getRoot();
    }

    private Node multibranchManagementPage() {
        VBox root = pageRoot("Multi-Branch Management",
                "Configure branches, monitor branch health, and control inter-branch operations");

        TableView<RowData> branchesTable = simpleTable(
                List.of("Code", "Branch", "City", "Phone", "Manager", "Status", "Last Sync"),
                List.of(List.of("BR-001", "Head Office", "Colombo", "+94 11 222 3344", "Admin", "ACTIVE",
                        "Live")));

        TableView<RowData> transferQueue = simpleTable(
                List.of("Transfer No", "From", "To", "Date", "Items", "Status"),
                List.of(List.of("TR-2026-0001", "Head Office", "Kandy Branch", LocalDate.now().toString(), "18",
                        "IN_TRANSIT")));

        root.getChildren().addAll(
                sectionCard("Branch Registry", "Manage branch identities, contacts, and status", branchesTable),
                sectionCard("Inter-Branch Transfer Queue", "Track stock transfer lifecycle across branches",
                        transferQueue));
        return scrollable(root);
    }

    private Node hardwareManagementPage() {
        VBox root = pageRoot("Hardware Integration",
                "Configure scanner, printer, customer display, cash drawer, and weighing scale profiles");

        TableView<RowData> devicesTable = simpleTable(
                List.of("Device", "Profile", "Port", "Protocol", "Status", "Last Test"),
                List.of(
                        List.of("Barcode Scanner", "Keyboard Wedge", "USB", "HID", "ONLINE", "2026-04-19 09:15"),
                        List.of("Thermal Printer", "ESC/POS-80mm", "USB001", "ESC/POS", "ONLINE",
                                "2026-04-19 09:10"),
                        List.of("Cash Drawer", "Drawer-01", "Via Printer", "Pulse", "ONLINE",
                                "2026-04-19 09:10"),
                        List.of("Weighing Scale", "Avery FX-50", "COM3", "Serial", "OFFLINE", "-")));

        root.getChildren().add(
                sectionCard("Device Profiles", "Run test actions and configure communication settings", devicesTable));
        return scrollable(root);
    }

    private Node backupRestorePage() {
        VBox root = pageRoot("Backup & Restore",
                "Schedule secure backups, review backup history, and execute controlled restore operations");

        TableView<RowData> backupJobs = simpleTable(
                List.of("Job", "Type", "Schedule", "Retention", "Status", "Last Run"),
                List.of(List.of("Daily Full Backup", "FULL", "Daily 23:30", "30 days", "ENABLED",
                        "2026-04-18 23:30")));

        TableView<RowData> backupHistory = simpleTable(
                List.of("Date", "Job", "File", "Size", "Duration", "Status"),
                List.of(List.of("2026-04-18 23:30", "Daily Full Backup", "backup-20260418.sql.gz", "128 MB",
                        "00:02:12", "SUCCESS")));

        root.getChildren().addAll(
                sectionCard("Backup Jobs", "Manage schedules and retention settings", backupJobs),
                sectionCard("Execution History", "Validate backup integrity and review failures", backupHistory));
        return scrollable(root);
    }
}
