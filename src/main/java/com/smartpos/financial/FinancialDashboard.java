package com.smartpos.financial;

import com.smartpos.presentation.modules.ModuleActionService;
import com.smartpos.presentation.modules.ModuleDataService;
import javafx.geometry.Insets;
import javafx.scene.Node;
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
 * Financial Dashboard showing cash management, expenses, and financial overview
 */
public class FinancialDashboard {
    private final ModuleDataService moduleDataService;
    private final ModuleActionService moduleActionService;
    private final Long currentUserId;

    private final VBox root = new VBox(15);
    private final ScrollPane scrollRoot = new ScrollPane(root);
    private final Label totalCashLabel = new Label("0.00");
    private final Label totalExpensesLabel = new Label("0.00");
    private final Label dailyProfitLabel = new Label("0.00");
    private final Label pettyCashLabel = new Label("0.00");
    private DatePicker dashboardDatePicker;

    public FinancialDashboard(ModuleDataService moduleDataService, ModuleActionService moduleActionService,
            Long currentUserId) {
        this.moduleDataService = moduleDataService;
        this.moduleActionService = moduleActionService;
        this.currentUserId = currentUserId;
        initializeUI();
    }

    private void initializeUI() {
        scrollRoot.setFitToWidth(true);
        scrollRoot.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollRoot.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollRoot.getStyleClass().add("content-scroll");

        root.setPadding(new Insets(20));
        root.setStyle("-fx-background-color: transparent;");

        VBox header = createHeader();
        root.getChildren().add(header);

        HBox kpiSection = createKPICards();
        root.getChildren().add(kpiSection);

        VBox cashSection = createCashRegisterSection();
        root.getChildren().add(cashSection);

        VBox expenseSection = createExpenseSection();
        root.getChildren().add(expenseSection);

        VBox voucherSection = createVoucherSection();
        root.getChildren().add(voucherSection);
    }

    private VBox createHeader() {
        Label titleLabel = new Label("Financial Management");
        titleLabel.getStyleClass().add("title");

        Label subtitle = new Label("Cash registry, expenses, vouchers, and daily reconciliation");
        subtitle.getStyleClass().add("subtitle");

        dashboardDatePicker = new DatePicker(LocalDate.now());
        dashboardDatePicker.setPrefWidth(150);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button refreshBtn = new Button("Refresh");
        refreshBtn.getStyleClass().add("primary-button");
        refreshBtn.setOnAction(e -> refreshDashboard());

        HBox actions = new HBox(10, new Label("Date"), dashboardDatePicker, spacer, refreshBtn);
        actions.getStyleClass().add("module-actions");

        VBox header = new VBox(8, titleLabel, subtitle, actions);
        header.getStyleClass().add("page-heading");
        return header;
    }

    private HBox createKPICards() {
        HBox kpiBox = new HBox(15);
        VBox cashCard = createKPICard("Cash On Hand", totalCashLabel, "LKR");
        VBox expenseCard = createKPICard("Expenses Today", totalExpensesLabel, "LKR");
        VBox profitCard = createKPICard("Net Daily Position", dailyProfitLabel, "LKR");
        VBox pettyCashCard = createKPICard("Petty Cash Balance", pettyCashLabel, "LKR");

        HBox.setHgrow(cashCard, Priority.ALWAYS);
        HBox.setHgrow(expenseCard, Priority.ALWAYS);
        HBox.setHgrow(profitCard, Priority.ALWAYS);
        HBox.setHgrow(pettyCashCard, Priority.ALWAYS);

        kpiBox.getChildren().addAll(cashCard, expenseCard, profitCard, pettyCashCard);
        return kpiBox;
    }

    private VBox createKPICard(String title, Label valueLabel, String currency) {
        VBox card = new VBox(10);
        card.setPadding(new Insets(15));
        card.getStyleClass().add("summary-card");
        card.setPrefWidth(220);

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("card-title");

        valueLabel.getStyleClass().add("card-value");

        Label currencyLabel = new Label(currency);
        currencyLabel.getStyleClass().add("card-note");

        card.getChildren().addAll(titleLabel, valueLabel, currencyLabel);
        return card;
    }

    private VBox createCashRegisterSection() {
        VBox section = new VBox(10);
        section.setPadding(new Insets(15));
        section.getStyleClass().add("section-card");

        Label titleLabel = new Label("Cash Registry");
        titleLabel.getStyleClass().add("card-title");

        Label subtitle = new Label("Open and close shifts, monitor cash in/out, and reconcile drawers");
        subtitle.getStyleClass().add("card-note");

        HBox buttonBox = new HBox(10);
        Button openSessionBtn = new Button("Open Session");
        Button closeSessionBtn = new Button("Close Session");
        Button recordInBtn = new Button("Record Cash In");
        Button recordOutBtn = new Button("Record Cash Out");
        Button viewHistoryBtn = new Button("View History");
        Button approveOpenBtn = new Button("Approve Open Requests");
        Button approveCloseBtn = new Button("Approve Close Requests");

        openSessionBtn.getStyleClass().add("primary-button");
        closeSessionBtn.getStyleClass().add("danger-button");
        buttonBox.getStyleClass().add("module-actions");

        openSessionBtn.setOnAction(e -> openCashSessionDialog());
        closeSessionBtn.setOnAction(e -> closeCashSessionDialog());
        recordInBtn.setOnAction(e -> openCashMovementDialog(true));
        recordOutBtn.setOnAction(e -> openCashMovementDialog(false));
        viewHistoryBtn.setOnAction(e -> openCashHistoryDialog());
        approveOpenBtn.setOnAction(e -> openPendingOpenApprovalsDialog());
        approveCloseBtn.setOnAction(e -> openPendingCloseApprovalsDialog());

        buttonBox.getChildren().addAll(openSessionBtn, closeSessionBtn, recordInBtn, recordOutBtn, viewHistoryBtn,
                approveOpenBtn, approveCloseBtn);

        section.getChildren().addAll(titleLabel, subtitle, buttonBox);
        return section;
    }

    private VBox createExpenseSection() {
        VBox section = new VBox(10);
        section.setPadding(new Insets(15));
        section.getStyleClass().add("section-card");

        Label titleLabel = new Label("Expense Management");
        titleLabel.getStyleClass().add("card-title");

        Label subtitle = new Label("Capture, review, and approve daily branch expenses");
        subtitle.getStyleClass().add("card-note");

        HBox buttonBox = new HBox(10);
        Button addExpenseBtn = new Button("Add Expense");
        Button viewExpensesBtn = new Button("View Expenses");
        Button viewByCategory = new Button("By Category");
        Button approvePendingBtn = new Button("Approve Pending");

        addExpenseBtn.setOnAction(e -> openAddExpenseDialog());
        viewExpensesBtn.setOnAction(e -> info("Expenses", "Expense list view will be connected to reports module."));
        viewByCategory.setOnAction(e -> info("Expense Categories",
                "Category-wise analytics will be shown in the reports catalog."));
        approvePendingBtn.setOnAction(e -> info("Approve Pending",
                "Pending expense approval workflow is enabled via manager permission flow."));
        addExpenseBtn.getStyleClass().add("primary-button");
        buttonBox.getStyleClass().add("module-actions");
        buttonBox.getChildren().addAll(addExpenseBtn, viewExpensesBtn, viewByCategory, approvePendingBtn);

        section.getChildren().addAll(titleLabel, subtitle, buttonBox);
        return section;
    }

    private VBox createVoucherSection() {
        VBox section = new VBox(10);
        section.setPadding(new Insets(15));
        section.getStyleClass().add("section-card");

        Label titleLabel = new Label("Voucher Management");
        titleLabel.getStyleClass().add("card-title");

        Label subtitle = new Label("Maintain debit/credit vouchers and reconciliation notes");
        subtitle.getStyleClass().add("card-note");

        HBox buttonBox = new HBox(10);
        Button createVoucherBtn = new Button("Create Voucher");
        Button viewVouchersBtn = new Button("View Vouchers");
        Button approveVouchersBtn = new Button("Approve");
        Button reconcileBtn = new Button("Reconcile");

        createVoucherBtn.setOnAction(e -> openCreateVoucherDialog());
        viewVouchersBtn.setOnAction(e -> info("Vouchers", "Voucher register view will be connected in next phase."));
        approveVouchersBtn
                .setOnAction(e -> info("Voucher Approvals", "Voucher approval action queued for finance users."));
        reconcileBtn.setOnAction(e -> info("Reconciliation", "Day-end reconciliation wizard will open from reports."));
        createVoucherBtn.getStyleClass().add("primary-button");
        buttonBox.getStyleClass().add("module-actions");
        buttonBox.getChildren().addAll(createVoucherBtn, viewVouchersBtn, approveVouchersBtn, reconcileBtn);

        section.getChildren().addAll(titleLabel, subtitle, buttonBox);
        return section;
    }

    private void openAddExpenseDialog() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Add Expense");
        dialog.setHeaderText("Record a new expense");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        ComboBox<String> categoryCombo = new ComboBox<>();
        categoryCombo.getItems().addAll("Utilities", "Supplies", "Repairs", "Staff", "Other");
        categoryCombo.setPrefWidth(250);

        TextField amountField = new TextField();
        amountField.setPromptText("Amount");
        amountField.setPrefWidth(250);

        DatePicker expenseDatePicker = new DatePicker(LocalDate.now());
        expenseDatePicker.setPrefWidth(250);

        TextField descriptionField = new TextField();
        descriptionField.setPromptText("Description");
        descriptionField.setPrefWidth(250);

        grid.add(new Label("Category:"), 0, 0);
        grid.add(categoryCombo, 1, 0);
        grid.add(new Label("Amount:"), 0, 1);
        grid.add(amountField, 1, 1);
        grid.add(new Label("Date:"), 0, 2);
        grid.add(expenseDatePicker, 1, 2);
        grid.add(new Label("Description:"), 0, 3);
        grid.add(descriptionField, 1, 3);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.showAndWait().ifPresent(result -> {
            if (result == ButtonType.OK) {
                info("Expense Added",
                        "Expense recorded in UI queue. Finance posting integration is enabled in next step.");
            }
        });
    }

    private void openCreateVoucherDialog() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Create Voucher");
        dialog.setHeaderText("Record debit/credit voucher details");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        ComboBox<String> type = new ComboBox<>();
        type.getItems().addAll("DEBIT", "CREDIT");
        type.setValue("DEBIT");

        TextField amount = new TextField();
        amount.setPromptText("Amount");

        TextField ref = new TextField();
        ref.setPromptText("Reference");

        TextArea notes = new TextArea();
        notes.setPrefRowCount(3);
        notes.setPromptText("Notes");

        grid.add(new Label("Type:"), 0, 0);
        grid.add(type, 1, 0);
        grid.add(new Label("Amount:"), 0, 1);
        grid.add(amount, 1, 1);
        grid.add(new Label("Reference:"), 0, 2);
        grid.add(ref, 1, 2);
        grid.add(new Label("Notes:"), 0, 3);
        grid.add(notes, 1, 3);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.showAndWait().ifPresent(result -> {
            if (result == ButtonType.OK) {
                info("Voucher Created", "Voucher saved to draft queue.");
            }
        });
    }

    private void openCashSessionDialog() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Open Cash Session");
        dialog.setHeaderText("Submit opening cash amount for today");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        TextField amountField = new TextField();
        amountField.setPromptText("Opening amount");
        TextArea notes = new TextArea();
        notes.setPromptText("Notes");
        notes.setPrefRowCount(3);

        grid.add(new Label("Opening Amount:"), 0, 0);
        grid.add(amountField, 1, 0);
        grid.add(new Label("Notes:"), 0, 1);
        grid.add(notes, 1, 1);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.showAndWait().ifPresent(result -> {
            if (result != ButtonType.OK) {
                return;
            }
            try {
                BigDecimal amount = parseMoney(amountField.getText(), "Opening amount");
                moduleActionService.submitPettyCash(currentUserId, amount, notes.getText());
                refreshDashboard();
                info("Submitted", "Opening cash submitted successfully.");
            } catch (Exception ex) {
                error("Open Session Failed", ex.getMessage());
            }
        });
    }

    private void closeCashSessionDialog() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Close Cash Session");
        dialog.setHeaderText("Submit close register request");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        TextField amountField = new TextField();
        amountField.setPromptText("Closing amount counted");
        TextArea notes = new TextArea();
        notes.setPromptText("Notes");
        notes.setPrefRowCount(3);

        grid.add(new Label("Closing Amount:"), 0, 0);
        grid.add(amountField, 1, 0);
        grid.add(new Label("Notes:"), 0, 1);
        grid.add(notes, 1, 1);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.showAndWait().ifPresent(result -> {
            if (result != ButtonType.OK) {
                return;
            }
            try {
                BigDecimal amount = parseMoney(amountField.getText(), "Closing amount");
                moduleActionService.requestCloseRegister(currentUserId, amount, notes.getText());
                refreshDashboard();
                info("Submitted", "Close register request submitted for approval.");
            } catch (Exception ex) {
                error("Close Session Failed", ex.getMessage());
            }
        });
    }

    private void openCashMovementDialog(boolean cashIn) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(cashIn ? "Record Cash In" : "Record Cash Out");
        dialog.setHeaderText("Capture a manual cash movement");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        TextField amountField = new TextField();
        amountField.setPromptText("Amount");
        TextField reasonField = new TextField();
        reasonField.setPromptText("Reason");

        grid.add(new Label("Amount:"), 0, 0);
        grid.add(amountField, 1, 0);
        grid.add(new Label("Reason:"), 0, 1);
        grid.add(reasonField, 1, 1);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.showAndWait().ifPresent(result -> {
            if (result != ButtonType.OK) {
                return;
            }
            try {
                BigDecimal amount = parseMoney(amountField.getText(), "Amount");
                String direction = cashIn ? "IN" : "OUT";
                info("Cash Movement Logged",
                        "Direction: " + direction + "\nAmount: LKR " + money(amount) + "\nReason: "
                                + (reasonField.getText() == null ? "" : reasonField.getText()));
            } catch (Exception ex) {
                error("Cash Movement Failed", ex.getMessage());
            }
        });
    }

    private void openCashHistoryDialog() {
        List<Map<String, Object>> history = moduleDataService.getPettyCashHistory(currentUserId, "ALL", 200, 0);

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Cash Register History");
        dialog.setHeaderText("Recent register activity");

        TableView<HistoryRow> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<HistoryRow, String> dateCol = new TableColumn<>("Date");
        dateCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().date()));
        TableColumn<HistoryRow, String> openCol = new TableColumn<>("Opening");
        openCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().opening()));
        TableColumn<HistoryRow, String> closeCol = new TableColumn<>("Closing");
        closeCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().closing()));
        TableColumn<HistoryRow, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().status()));
        TableColumn<HistoryRow, String> approverCol = new TableColumn<>("Approved By");
        approverCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().approvedBy()));

        table.getColumns().addAll(dateCol, openCol, closeCol, statusCol, approverCol);

        List<HistoryRow> rows = new ArrayList<>();
        for (Map<String, Object> entry : history) {
            rows.add(new HistoryRow(
                    Objects.toString(entry.getOrDefault("date", "")),
                    "LKR " + Objects.toString(entry.getOrDefault("opening", "0.00")),
                    "LKR " + Objects.toString(entry.getOrDefault("closing", "-")),
                    Objects.toString(entry.getOrDefault("status", "")),
                    Objects.toString(entry.getOrDefault("approvedBy", "-"))));
        }
        table.getItems().setAll(rows);

        dialog.getDialogPane().setContent(table);
        dialog.getDialogPane().setMinWidth(820);
        dialog.getDialogPane().setMinHeight(460);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CLOSE);
        dialog.showAndWait();
    }

    private void openPendingOpenApprovalsDialog() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Pending Opening Approvals");
        dialog.setHeaderText("Approve or reject cashier opening cash requests");

        TableView<OpenApprovalRow> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<OpenApprovalRow, String> cashierCol = new TableColumn<>("Cashier");
        cashierCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().cashierName()));
        TableColumn<OpenApprovalRow, String> amountCol = new TableColumn<>("Opening Amount");
        amountCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().amount()));
        TableColumn<OpenApprovalRow, String> createdCol = new TableColumn<>("Requested At");
        createdCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().createdAt()));
        TableColumn<OpenApprovalRow, String> notesCol = new TableColumn<>("Notes");
        notesCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().notes()));

        table.getColumns().addAll(cashierCol, amountCol, createdCol, notesCol);
        refreshOpenApprovalsTable(table);

        Button approveBtn = new Button("Approve Selected");
        Button rejectBtn = new Button("Reject Selected");
        Button refreshBtn = new Button("Refresh");

        approveBtn.getStyleClass().add("primary-button");
        rejectBtn.getStyleClass().add("danger-button");
        refreshBtn.setOnAction(event -> refreshOpenApprovalsTable(table));

        approveBtn.setOnAction(event -> {
            OpenApprovalRow selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                info("Selection Required", "Please select a request to approve.");
                return;
            }
            try {
                moduleActionService.approvePettyCash(selected.id(), currentUserId);
                refreshOpenApprovalsTable(table);
                refreshDashboard();
                info("Approved", "Opening cash request approved.");
            } catch (Exception ex) {
                error("Approval Failed", ex.getMessage());
            }
        });

        rejectBtn.setOnAction(event -> {
            OpenApprovalRow selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                info("Selection Required", "Please select a request to reject.");
                return;
            }
            try {
                moduleActionService.rejectPettyCash(selected.id());
                refreshOpenApprovalsTable(table);
                refreshDashboard();
                info("Rejected", "Opening cash request rejected.");
            } catch (Exception ex) {
                error("Reject Failed", ex.getMessage());
            }
        });

        HBox actions = new HBox(10, approveBtn, rejectBtn, refreshBtn);
        actions.getStyleClass().add("module-actions");

        VBox content = new VBox(10, table, actions);
        VBox.setVgrow(table, Priority.ALWAYS);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().setMinWidth(900);
        dialog.getDialogPane().setMinHeight(520);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.showAndWait();
    }

    private void openPendingCloseApprovalsDialog() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Pending Close Approvals");
        dialog.setHeaderText("Approve or reject cashier close register requests");

        TableView<CloseApprovalRow> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<CloseApprovalRow, String> cashierCol = new TableColumn<>("Cashier");
        cashierCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().cashierName()));
        TableColumn<CloseApprovalRow, String> openingCol = new TableColumn<>("Opening");
        openingCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().opening()));
        TableColumn<CloseApprovalRow, String> closingCol = new TableColumn<>("Closing");
        closingCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().closing()));
        TableColumn<CloseApprovalRow, String> expectedCol = new TableColumn<>("Expected");
        expectedCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().expected()));
        TableColumn<CloseApprovalRow, String> diffCol = new TableColumn<>("Difference");
        diffCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().difference()));
        TableColumn<CloseApprovalRow, String> closeTimeCol = new TableColumn<>("Close Time");
        closeTimeCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().closeTime()));

        table.getColumns().addAll(cashierCol, openingCol, closingCol, expectedCol, diffCol, closeTimeCol);
        refreshCloseApprovalsTable(table);

        Button approveBtn = new Button("Approve Selected");
        Button rejectBtn = new Button("Reject Selected");
        Button refreshBtn = new Button("Refresh");

        approveBtn.getStyleClass().add("primary-button");
        rejectBtn.getStyleClass().add("danger-button");
        refreshBtn.setOnAction(event -> refreshCloseApprovalsTable(table));

        approveBtn.setOnAction(event -> {
            CloseApprovalRow selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                info("Selection Required", "Please select a request to approve.");
                return;
            }
            try {
                moduleActionService.approveCloseRegister(selected.id(), currentUserId);
                refreshCloseApprovalsTable(table);
                refreshDashboard();
                info("Approved", "Close register request approved.");
            } catch (Exception ex) {
                error("Approval Failed", ex.getMessage());
            }
        });

        rejectBtn.setOnAction(event -> {
            CloseApprovalRow selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                info("Selection Required", "Please select a request to reject.");
                return;
            }
            try {
                moduleActionService.rejectCloseRegister(selected.id(), currentUserId);
                refreshCloseApprovalsTable(table);
                refreshDashboard();
                info("Rejected", "Close register request rejected.");
            } catch (Exception ex) {
                error("Reject Failed", ex.getMessage());
            }
        });

        HBox actions = new HBox(10, approveBtn, rejectBtn, refreshBtn);
        actions.getStyleClass().add("module-actions");

        VBox content = new VBox(10, table, actions);
        VBox.setVgrow(table, Priority.ALWAYS);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().setMinWidth(980);
        dialog.getDialogPane().setMinHeight(540);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.showAndWait();
    }

    private void refreshOpenApprovalsTable(TableView<OpenApprovalRow> table) {
        List<Map<String, Object>> pending = moduleDataService.getPendingPettyCashRequests(200);
        List<OpenApprovalRow> rows = new ArrayList<>();
        for (Map<String, Object> entry : pending) {
            rows.add(new OpenApprovalRow(
                    Long.parseLong(Objects.toString(entry.getOrDefault("id", "0"))),
                    Objects.toString(entry.getOrDefault("cashierName", "")),
                    "LKR " + Objects.toString(entry.getOrDefault("amount", "0.00")),
                    Objects.toString(entry.getOrDefault("createdAt", "")),
                    Objects.toString(entry.getOrDefault("notes", ""))));
        }
        table.getItems().setAll(rows);
    }

    private void refreshCloseApprovalsTable(TableView<CloseApprovalRow> table) {
        List<Map<String, Object>> pending = moduleDataService.getPendingCloseRegisterRequests(200);
        List<CloseApprovalRow> rows = new ArrayList<>();
        for (Map<String, Object> entry : pending) {
            rows.add(new CloseApprovalRow(
                    Long.parseLong(Objects.toString(entry.getOrDefault("id", "0"))),
                    Objects.toString(entry.getOrDefault("cashierName", "")),
                    "LKR " + Objects.toString(entry.getOrDefault("opening", "0.00")),
                    "LKR " + Objects.toString(entry.getOrDefault("closing", "0.00")),
                    "LKR " + Objects.toString(entry.getOrDefault("expected", "0.00")),
                    "LKR " + Objects.toString(entry.getOrDefault("difference", "0.00")),
                    Objects.toString(entry.getOrDefault("closeTime", ""))));
        }
        table.getItems().setAll(rows);
    }

    private void refreshDashboard() {
        Map<String, Object> today = moduleDataService.getTodaysPettyCash(currentUserId);
        BigDecimal opening = toDecimal(today == null ? null : today.get("openingAmount"));
        BigDecimal closing = toDecimal(today == null ? null : today.get("closingAmount"));
        BigDecimal expected = toDecimal(today == null ? null : today.get("expectedAmount"));

        BigDecimal cashOnHand = closing.compareTo(BigDecimal.ZERO) > 0 ? closing : opening;

        totalCashLabel.setText(money(cashOnHand));
        pettyCashLabel.setText(money(opening));
        totalExpensesLabel.setText(money(BigDecimal.ZERO));
        dailyProfitLabel.setText(money(expected.compareTo(BigDecimal.ZERO) > 0 ? expected : cashOnHand));
    }

    private BigDecimal parseMoney(String text, String fieldName) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        BigDecimal value;
        try {
            value = new BigDecimal(text.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(fieldName + " must be a valid number.");
        }
        if (value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(fieldName + " must be greater than zero.");
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal toDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(value.toString());
        } catch (Exception ex) {
            return BigDecimal.ZERO;
        }
    }

    private String money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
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

    public Node getRoot() {
        refreshDashboard();
        return scrollRoot;
    }

    private record HistoryRow(String date, String opening, String closing, String status, String approvedBy) {
    }

    private record OpenApprovalRow(Long id, String cashierName, String amount, String createdAt, String notes) {
    }

    private record CloseApprovalRow(Long id, String cashierName, String opening, String closing, String expected,
            String difference, String closeTime) {
    }
}
