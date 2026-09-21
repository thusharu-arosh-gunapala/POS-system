package com.smartpos.financial;

import com.smartpos.presentation.modules.ModuleActionService;
import com.smartpos.presentation.modules.ModuleDataService;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.beans.property.ReadOnlyStringWrapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Returns Management Module for handling sales returns and purchase returns
 */
public class ReturnsManagementModule {

    private final ModuleDataService moduleDataService;
    private final ModuleActionService moduleActionService;
    private final Long currentUserId;

    private final VBox root = new VBox(15);
    private final TabPane tabPane = new TabPane();

    private DatePicker salesFromDate;
    private DatePicker salesToDate;
    private ComboBox<String> salesStatusCombo;
    private TableView<SalesReturnRecord> salesReturnsTable;

    private ComboBox<String> purchaseStatusCombo;
    private TextField purchaseSupplierField;
    private TableView<PurchaseReturnRecord> purchaseReturnsTable;

    private Label analyticsSalesCount;
    private Label analyticsPurchaseCount;
    private Label analyticsRefundAmount;
    private Label analyticsPurchaseAmount;
    private Label analyticsPendingCount;

    public ReturnsManagementModule(ModuleDataService moduleDataService, ModuleActionService moduleActionService,
            Long currentUserId) {
        this.moduleDataService = moduleDataService;
        this.moduleActionService = moduleActionService;
        this.currentUserId = currentUserId;
        initializeUI();
    }

    private void initializeUI() {
        root.setPadding(new Insets(20));
        root.setStyle("-fx-background-color: transparent;");

        VBox header = createHeader();
        root.getChildren().add(header);

        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabPane.getStyleClass().add("item-tab-pane");
        tabPane.getTabs().addAll(
                createSalesReturnsTab(),
                createPurchaseReturnsTab(),
                createReturnAnalyticsTab());

        root.getChildren().add(tabPane);
        VBox.setVgrow(tabPane, Priority.ALWAYS);
    }

    private VBox createHeader() {
        Label titleLabel = new Label("Returns Management");
        titleLabel.getStyleClass().add("title");

        Label subtitle = new Label("Handle sales returns, purchase returns, credit notes, and approval workflow");
        subtitle.getStyleClass().add("subtitle");

        Button refresh = new Button("Refresh Returns");
        refresh.getStyleClass().add("primary-button");
        refresh.setOnAction(event -> refreshAll());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox actions = new HBox(10, spacer, refresh);
        actions.getStyleClass().add("module-actions");

        VBox header = new VBox(8, titleLabel, subtitle, actions);
        header.getStyleClass().add("page-heading");
        return header;
    }

    private Tab createSalesReturnsTab() {
        Tab tab = new Tab("Sales Returns", createSalesReturnsContent());
        tab.setClosable(false);
        return tab;
    }

    private VBox createSalesReturnsContent() {
        VBox content = new VBox(10);
        content.setPadding(new Insets(15));
        content.getStyleClass().add("section-card");

        HBox toolbar = createSalesReturnsToolbar();
        content.getChildren().add(toolbar);

        salesReturnsTable = createSalesReturnsTable();
        content.getChildren().add(salesReturnsTable);
        VBox.setVgrow(salesReturnsTable, Priority.ALWAYS);

        return content;
    }

    private HBox createSalesReturnsToolbar() {
        HBox toolbar = new HBox(10);
        toolbar.setPadding(new Insets(10));
        toolbar.getStyleClass().add("module-actions");

        salesFromDate = new DatePicker(LocalDate.now().minusDays(30));
        salesToDate = new DatePicker(LocalDate.now());
        salesStatusCombo = new ComboBox<>();
        salesStatusCombo.getItems().addAll("ALL", "PENDING", "APPROVED", "REJECTED");
        salesStatusCombo.setValue("ALL");
        salesStatusCombo.setPrefWidth(120);

        Button createReturnBtn = new Button("Create Return");
        Button viewDetailsBtn = new Button("View Details");
        Button approveBtn = new Button("Approve");
        Button rejectBtn = new Button("Reject");
        Button applyFilterBtn = new Button("Apply Filter");

        createReturnBtn.getStyleClass().add("primary-button");
        rejectBtn.getStyleClass().add("danger-button");

        createReturnBtn.setOnAction(event -> createSalesReturn());
        viewDetailsBtn.setOnAction(event -> viewSelectedSalesReturn());
        approveBtn.setOnAction(event -> approveSelectedSalesReturn());
        rejectBtn.setOnAction(event -> rejectSelectedSalesReturn());
        applyFilterBtn.setOnAction(event -> refreshSalesReturns());

        toolbar.getChildren().addAll(
                new Label("From:"), salesFromDate,
                new Label("To:"), salesToDate,
                new Label("Status:"), salesStatusCombo,
                applyFilterBtn,
                new Separator(),
                createReturnBtn, viewDetailsBtn, approveBtn, rejectBtn);

        return toolbar;
    }

    private TableView<SalesReturnRecord> createSalesReturnsTable() {
        TableView<SalesReturnRecord> table = new TableView<>();
        table.setPrefHeight(400);
        table.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

        TableColumn<SalesReturnRecord, String> returnNoCol = new TableColumn<>("Return No.");
        TableColumn<SalesReturnRecord, String> invoiceCol = new TableColumn<>("Original Invoice");
        TableColumn<SalesReturnRecord, String> dateCol = new TableColumn<>("Return Date");
        TableColumn<SalesReturnRecord, String> amountCol = new TableColumn<>("Amount");
        TableColumn<SalesReturnRecord, String> reasonCol = new TableColumn<>("Reason");
        TableColumn<SalesReturnRecord, String> statusCol = new TableColumn<>("Status");

        returnNoCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().returnNo()));
        invoiceCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().invoiceNo()));
        dateCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().returnDate()));
        amountCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().amount()));
        reasonCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().reason()));
        statusCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().status()));

        table.getColumns().addAll(returnNoCol, invoiceCol, dateCol, amountCol, reasonCol, statusCol);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        return table;
    }

    private Tab createPurchaseReturnsTab() {
        Tab tab = new Tab("Purchase Returns", createPurchaseReturnsContent());
        tab.setClosable(false);
        return tab;
    }

    private VBox createPurchaseReturnsContent() {
        VBox content = new VBox(10);
        content.setPadding(new Insets(15));
        content.getStyleClass().add("section-card");

        HBox toolbar = createPurchaseReturnsToolbar();
        content.getChildren().add(toolbar);

        purchaseReturnsTable = createPurchaseReturnsTable();
        content.getChildren().add(purchaseReturnsTable);
        VBox.setVgrow(purchaseReturnsTable, Priority.ALWAYS);

        return content;
    }

    private HBox createPurchaseReturnsToolbar() {
        HBox toolbar = new HBox(10);
        toolbar.setPadding(new Insets(10));
        toolbar.getStyleClass().add("module-actions");

        purchaseSupplierField = new TextField();
        purchaseSupplierField.setPromptText("Supplier code (optional)");
        purchaseSupplierField.setPrefWidth(200);

        purchaseStatusCombo = new ComboBox<>();
        purchaseStatusCombo.getItems().addAll("ALL", "PENDING", "APPROVED", "REJECTED");
        purchaseStatusCombo.setValue("ALL");
        purchaseStatusCombo.setPrefWidth(120);

        Button createReturnBtn = new Button("Create Return");
        Button approveBtn = new Button("Approve");
        Button rejectBtn = new Button("Reject");
        Button viewDetailsBtn = new Button("View Details");
        Button applyFilterBtn = new Button("Apply Filter");

        createReturnBtn.getStyleClass().add("primary-button");
        rejectBtn.getStyleClass().add("danger-button");

        createReturnBtn.setOnAction(event -> createPurchaseReturn());
        approveBtn.setOnAction(event -> approveSelectedPurchaseReturn());
        rejectBtn.setOnAction(event -> rejectSelectedPurchaseReturn());
        viewDetailsBtn.setOnAction(event -> viewSelectedPurchaseReturn());
        applyFilterBtn.setOnAction(event -> refreshPurchaseReturns());

        toolbar.getChildren().addAll(
                new Label("Supplier:"), purchaseSupplierField,
                new Label("Status:"), purchaseStatusCombo,
                applyFilterBtn,
                new Separator(),
                createReturnBtn, approveBtn, rejectBtn, viewDetailsBtn);

        return toolbar;
    }

    private TableView<PurchaseReturnRecord> createPurchaseReturnsTable() {
        TableView<PurchaseReturnRecord> table = new TableView<>();
        table.setPrefHeight(400);
        table.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

        TableColumn<PurchaseReturnRecord, String> returnNoCol = new TableColumn<>("Return No.");
        TableColumn<PurchaseReturnRecord, String> purchaseCol = new TableColumn<>("Original PO");
        TableColumn<PurchaseReturnRecord, String> supplierCol = new TableColumn<>("Supplier");
        TableColumn<PurchaseReturnRecord, String> dateCol = new TableColumn<>("Return Date");
        TableColumn<PurchaseReturnRecord, String> amountCol = new TableColumn<>("Amount");
        TableColumn<PurchaseReturnRecord, String> reasonCol = new TableColumn<>("Reason");
        TableColumn<PurchaseReturnRecord, String> statusCol = new TableColumn<>("Status");

        returnNoCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().returnNo()));
        purchaseCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().purchaseNo()));
        supplierCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().supplier()));
        dateCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().returnDate()));
        amountCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().amount()));
        reasonCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().reason()));
        statusCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().status()));

        table.getColumns().addAll(returnNoCol, purchaseCol, supplierCol, dateCol, amountCol, reasonCol, statusCol);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        return table;
    }

    private Tab createReturnAnalyticsTab() {
        Tab tab = new Tab("Return Analytics", createReturnAnalyticsContent());
        tab.setClosable(false);
        return tab;
    }

    private VBox createReturnAnalyticsContent() {
        VBox content = new VBox(10);
        content.setPadding(new Insets(15));
        content.getStyleClass().add("section-card");

        Label titleLabel = new Label("Return Analytics & Trends");
        titleLabel.getStyleClass().add("card-title");

        analyticsSalesCount = metricLabel("Sales Returns", "0");
        analyticsPurchaseCount = metricLabel("Purchase Returns", "0");
        analyticsRefundAmount = metricLabel("Refund Value", "0.00");
        analyticsPurchaseAmount = metricLabel("Purchase Return Value", "0.00");
        analyticsPendingCount = metricLabel("Pending Approvals", "0");

        Button refreshAnalytics = new Button("Refresh Analytics");
        refreshAnalytics.getStyleClass().add("primary-button");
        refreshAnalytics.setOnAction(event -> refreshAnalytics());

        VBox metrics = new VBox(10,
                analyticsSalesCount,
                analyticsPurchaseCount,
                analyticsRefundAmount,
                analyticsPurchaseAmount,
                analyticsPendingCount,
                refreshAnalytics);

        content.getChildren().addAll(titleLabel, metrics);
        return content;
    }

    private Label metricLabel(String title, String value) {
        Label label = new Label(title + ": " + value);
        label.getStyleClass().add("card-note");
        return label;
    }

    private void refreshAll() {
        refreshSalesReturns();
        refreshPurchaseReturns();
        refreshAnalytics();
    }

    private void refreshSalesReturns() {
        List<Map<String, Object>> rows = moduleDataService.salesReturns(
                salesFromDate == null ? LocalDate.now().minusDays(30) : salesFromDate.getValue(),
                salesToDate == null ? LocalDate.now() : salesToDate.getValue(),
                salesStatusCombo == null ? "ALL" : salesStatusCombo.getValue(),
                250);
        List<SalesReturnRecord> mapped = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            mapped.add(new SalesReturnRecord(
                    Objects.toString(row.getOrDefault("returnNumber", "")),
                    Objects.toString(row.getOrDefault("invoiceNo", "")),
                    Objects.toString(row.getOrDefault("returnDate", "")),
                    formatAmount(row.get("amount")),
                    Objects.toString(row.getOrDefault("reason", "")),
                    Objects.toString(row.getOrDefault("status", "PENDING"))));
        }
        salesReturnsTable.getItems().setAll(mapped);
    }

    private void refreshPurchaseReturns() {
        List<Map<String, Object>> rows = moduleDataService.purchaseReturns(
                purchaseSupplierField == null ? "" : purchaseSupplierField.getText(),
                purchaseStatusCombo == null ? "ALL" : purchaseStatusCombo.getValue(),
                250);
        List<PurchaseReturnRecord> mapped = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            mapped.add(new PurchaseReturnRecord(
                    Objects.toString(row.getOrDefault("returnNumber", "")),
                    Objects.toString(row.getOrDefault("purchaseNo", "")),
                    Objects.toString(row.getOrDefault("supplier", "")),
                    Objects.toString(row.getOrDefault("returnDate", "")),
                    formatAmount(row.get("amount")),
                    Objects.toString(row.getOrDefault("reason", "")),
                    Objects.toString(row.getOrDefault("status", "PENDING"))));
        }
        purchaseReturnsTable.getItems().setAll(mapped);
    }

    private void refreshAnalytics() {
        Map<String, String> metrics = moduleDataService.returnsAnalytics(
                salesFromDate == null ? LocalDate.now().minusDays(30) : salesFromDate.getValue(),
                salesToDate == null ? LocalDate.now() : salesToDate.getValue());

        analyticsSalesCount.setText("Sales Returns: " + metrics.getOrDefault("salesReturns", "0"));
        analyticsPurchaseCount.setText("Purchase Returns: " + metrics.getOrDefault("purchaseReturns", "0"));
        analyticsRefundAmount.setText("Refund Value: Rs " + metrics.getOrDefault("refundAmount", "0.00"));
        analyticsPurchaseAmount
                .setText("Purchase Return Value: Rs " + metrics.getOrDefault("purchaseReturnAmount", "0.00"));
        analyticsPendingCount.setText("Pending Approvals: " + metrics.getOrDefault("pendingApprovals", "0"));
    }

    private void createSalesReturn() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Create Sales Return");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField invoiceNo = new TextField();
        invoiceNo.setPromptText("INV-xxxxxx");

        ComboBox<String> reason = new ComboBox<>();
        reason.getItems().addAll("DEFECT", "EXPIRED", "DAMAGE", "WRONG_ITEM", "CHANGE_MIND");
        reason.setValue("DEFECT");

        ComboBox<String> resolution = new ComboBox<>();
        resolution.getItems().addAll("REFUND", "CREDIT_NOTE");
        resolution.setValue("REFUND");

        TextField amount = new TextField();
        amount.setPromptText("Optional amount");

        TextArea notes = new TextArea();
        notes.setPromptText("Reason details");
        notes.setPrefRowCount(3);

        GridPane form = new GridPane();
        form.setVgap(8);
        form.setHgap(8);
        form.addRow(0, new Label("Invoice No"), invoiceNo);
        form.addRow(1, new Label("Reason"), reason);
        form.addRow(2, new Label("Resolution"), resolution);
        form.addRow(3, new Label("Amount"), amount);
        form.addRow(4, new Label("Details"), notes);

        dialog.getDialogPane().setContent(form);
        dialog.showAndWait().ifPresent(buttonType -> {
            if (buttonType != ButtonType.OK) {
                return;
            }
            try {
                BigDecimal requested = amount.getText() == null || amount.getText().isBlank()
                        ? null
                        : new BigDecimal(amount.getText().trim());
                moduleActionService.createSalesReturn(
                        invoiceNo.getText(),
                        reason.getValue(),
                        notes.getText(),
                        resolution.getValue(),
                        requested,
                        currentUserId);
                refreshAll();
                info("Success", "Sales return created and pending approval.");
            } catch (Exception ex) {
                error("Failed to create sales return", ex.getMessage());
            }
        });
    }

    private void createPurchaseReturn() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Create Purchase Return");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField purchaseNo = new TextField();
        purchaseNo.setPromptText("PO-xxxxxx");

        ComboBox<String> reason = new ComboBox<>();
        reason.getItems().addAll("WRONG_QTY", "IN_TRANSIT_DAMAGE", "QUALITY_ISSUE");
        reason.setValue("QUALITY_ISSUE");

        TextField amount = new TextField();
        amount.setPromptText("Optional amount");

        TextArea notes = new TextArea();
        notes.setPromptText("Reason details");
        notes.setPrefRowCount(3);

        GridPane form = new GridPane();
        form.setVgap(8);
        form.setHgap(8);
        form.addRow(0, new Label("Purchase No"), purchaseNo);
        form.addRow(1, new Label("Reason"), reason);
        form.addRow(2, new Label("Amount"), amount);
        form.addRow(3, new Label("Details"), notes);

        dialog.getDialogPane().setContent(form);
        dialog.showAndWait().ifPresent(buttonType -> {
            if (buttonType != ButtonType.OK) {
                return;
            }
            try {
                BigDecimal requested = amount.getText() == null || amount.getText().isBlank()
                        ? null
                        : new BigDecimal(amount.getText().trim());
                moduleActionService.createPurchaseReturn(
                        purchaseNo.getText(),
                        reason.getValue(),
                        notes.getText(),
                        requested,
                        currentUserId);
                refreshAll();
                info("Success", "Purchase return created and pending approval.");
            } catch (Exception ex) {
                error("Failed to create purchase return", ex.getMessage());
            }
        });
    }

    private void approveSelectedSalesReturn() {
        SalesReturnRecord selected = salesReturnsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            info("Selection required", "Please select a sales return first.");
            return;
        }
        if (!"PENDING".equalsIgnoreCase(selected.status())) {
            info("Invalid status", "Only pending returns can be approved.");
            return;
        }
        try {
            moduleActionService.approveSalesReturn(selected.returnNo(), currentUserId);
            refreshAll();
            info("Success", "Sales return approved.");
        } catch (Exception ex) {
            error("Failed to approve sales return", ex.getMessage());
        }
    }

    private void rejectSelectedSalesReturn() {
        SalesReturnRecord selected = salesReturnsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            info("Selection required", "Please select a sales return first.");
            return;
        }
        if (!"PENDING".equalsIgnoreCase(selected.status())) {
            info("Invalid status", "Only pending returns can be rejected.");
            return;
        }
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Reject Sales Return");
        dialog.setHeaderText("Enter rejection reason");
        dialog.showAndWait().ifPresent(reason -> {
            try {
                moduleActionService.rejectSalesReturn(selected.returnNo(), reason, currentUserId);
                refreshAll();
                info("Updated", "Sales return rejected.");
            } catch (Exception ex) {
                error("Failed to reject sales return", ex.getMessage());
            }
        });
    }

    private void approveSelectedPurchaseReturn() {
        PurchaseReturnRecord selected = purchaseReturnsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            info("Selection required", "Please select a purchase return first.");
            return;
        }
        if (!"PENDING".equalsIgnoreCase(selected.status())) {
            info("Invalid status", "Only pending returns can be approved.");
            return;
        }
        try {
            moduleActionService.approvePurchaseReturn(selected.returnNo(), currentUserId);
            refreshAll();
            info("Success", "Purchase return approved.");
        } catch (Exception ex) {
            error("Failed to approve purchase return", ex.getMessage());
        }
    }

    private void rejectSelectedPurchaseReturn() {
        PurchaseReturnRecord selected = purchaseReturnsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            info("Selection required", "Please select a purchase return first.");
            return;
        }
        if (!"PENDING".equalsIgnoreCase(selected.status())) {
            info("Invalid status", "Only pending returns can be rejected.");
            return;
        }
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Reject Purchase Return");
        dialog.setHeaderText("Enter rejection reason");
        dialog.showAndWait().ifPresent(reason -> {
            try {
                moduleActionService.rejectPurchaseReturn(selected.returnNo(), reason, currentUserId);
                refreshAll();
                info("Updated", "Purchase return rejected.");
            } catch (Exception ex) {
                error("Failed to reject purchase return", ex.getMessage());
            }
        });
    }

    private void viewSelectedSalesReturn() {
        SalesReturnRecord selected = salesReturnsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            info("Selection required", "Please select a sales return first.");
            return;
        }
        info("Sales Return",
                "Return No: " + selected.returnNo() + "\n"
                        + "Invoice: " + selected.invoiceNo() + "\n"
                        + "Date: " + selected.returnDate() + "\n"
                        + "Amount: " + selected.amount() + "\n"
                        + "Reason: " + selected.reason() + "\n"
                        + "Status: " + selected.status());
    }

    private void viewSelectedPurchaseReturn() {
        PurchaseReturnRecord selected = purchaseReturnsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            info("Selection required", "Please select a purchase return first.");
            return;
        }
        info("Purchase Return",
                "Return No: " + selected.returnNo() + "\n"
                        + "Purchase No: " + selected.purchaseNo() + "\n"
                        + "Supplier: " + selected.supplier() + "\n"
                        + "Date: " + selected.returnDate() + "\n"
                        + "Amount: " + selected.amount() + "\n"
                        + "Reason: " + selected.reason() + "\n"
                        + "Status: " + selected.status());
    }

    private String formatAmount(Object value) {
        if (value == null) {
            return "Rs 0.00";
        }
        BigDecimal decimal;
        if (value instanceof BigDecimal bd) {
            decimal = bd;
        } else {
            decimal = new BigDecimal(value.toString());
        }
        return "Rs " + decimal.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private void info(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void error(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message == null ? "Operation failed." : message);
        alert.showAndWait();
    }

    // Record classes for table models
    public record SalesReturnRecord(String returnNo, String invoiceNo, String returnDate, String amount,
            String reason, String status) {
    }

    public record PurchaseReturnRecord(String returnNo, String purchaseNo, String supplier, String returnDate,
            String amount, String reason, String status) {
    }

    public VBox getRoot() {
        refreshAll();
        return root;
    }
}
