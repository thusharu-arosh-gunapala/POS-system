package com.smartpos.financial;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.LocalDate;

/**
 * Activity Logging Module for comprehensive audit trail and user activity
 * tracking
 */
public class ActivityLoggingModule {

    private final VBox root = new VBox(15);
    private final TabPane tabPane = new TabPane();

    public ActivityLoggingModule() {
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
                createActivityLogsTab(),
                createLoginAuditTab(),
                createDataExportTab(),
                createEntityChangesTab());

        root.getChildren().add(tabPane);
        VBox.setVgrow(tabPane, Priority.ALWAYS);
    }

    private VBox createHeader() {
        Label titleLabel = new Label("Activity Audit Log");
        titleLabel.getStyleClass().add("title");

        Label subtitle = new Label("Track user actions, logins, exports, and entity changes across modules");
        subtitle.getStyleClass().add("subtitle");

        Button refresh = new Button("Refresh Logs");
        refresh.getStyleClass().add("primary-button");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox actions = new HBox(10, spacer, refresh);
        actions.getStyleClass().add("module-actions");

        VBox header = new VBox(8, titleLabel, subtitle, actions);
        header.getStyleClass().add("page-heading");
        return header;
    }

    private Tab createActivityLogsTab() {
        Tab tab = new Tab("User Activities", createActivityLogsContent());
        tab.setClosable(false);
        return tab;
    }

    private VBox createActivityLogsContent() {
        VBox content = new VBox(10);
        content.setPadding(new Insets(15));
        content.getStyleClass().add("section-card");

        HBox filterBar = createActivityFilterBar();
        content.getChildren().add(filterBar);

        TableView<ActivityLog> table = createActivityLogsTable();
        content.getChildren().add(table);

        return content;
    }

    private HBox createActivityFilterBar() {
        HBox filter = new HBox(10);
        filter.setPadding(new Insets(10));
        filter.getStyleClass().add("module-actions");

        DatePicker fromDate = new DatePicker(LocalDate.now().minusDays(7));
        DatePicker toDate = new DatePicker(LocalDate.now());

        ComboBox<String> userCombo = new ComboBox<>();
        userCombo.setPromptText("Select User");
        userCombo.setPrefWidth(150);

        ComboBox<String> actionCombo = new ComboBox<>();
        actionCombo.getItems().addAll("All", "CREATE", "UPDATE", "DELETE", "VIEW", "EXPORT");
        actionCombo.setValue("All");
        actionCombo.setPrefWidth(120);

        TextField searchField = new TextField();
        searchField.setPromptText("Search...");
        searchField.setPrefWidth(200);
        searchField.getStyleClass().add("search-field");

        Button filterBtn = new Button("Filter");
        filterBtn.getStyleClass().add("primary-button");

        filter.getChildren().addAll(
                new Label("From:"), fromDate,
                new Label("To:"), toDate,
                new Label("User:"), userCombo,
                new Label("Action:"), actionCombo,
                searchField,
                filterBtn);

        return filter;
    }

    private TableView<ActivityLog> createActivityLogsTable() {
        TableView<ActivityLog> table = new TableView<>();
        table.setPrefHeight(400);

        TableColumn<ActivityLog, String> timeCol = new TableColumn<>("Time");
        TableColumn<ActivityLog, String> userCol = new TableColumn<>("User");
        TableColumn<ActivityLog, String> actionCol = new TableColumn<>("Action");
        TableColumn<ActivityLog, String> moduleCol = new TableColumn<>("Module");
        TableColumn<ActivityLog, String> detailsCol = new TableColumn<>("Details");
        TableColumn<ActivityLog, String> statusCol = new TableColumn<>("Status");

        table.getColumns().addAll(timeCol, userCol, actionCol, moduleCol, detailsCol, statusCol);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        return table;
    }

    private Tab createLoginAuditTab() {
        Tab tab = new Tab("Login Audit", createLoginAuditContent());
        tab.setClosable(false);
        return tab;
    }

    private VBox createLoginAuditContent() {
        VBox content = new VBox(10);
        content.setPadding(new Insets(15));
        content.getStyleClass().add("section-card");

        HBox filterBar = new HBox(10);
        filterBar.setPadding(new Insets(10));
        filterBar.getStyleClass().add("module-actions");

        DatePicker dateFrom = new DatePicker(LocalDate.now().minusDays(30));
        DatePicker dateTo = new DatePicker(LocalDate.now());

        ComboBox<String> statusCombo = new ComboBox<>();
        statusCombo.getItems().addAll("All", "SUCCESS", "FAILED");
        statusCombo.setValue("All");
        statusCombo.setPrefWidth(120);

        TextField userField = new TextField();
        userField.setPromptText("Username");
        userField.setPrefWidth(150);
        userField.getStyleClass().add("search-field");

        Button filterBtn = new Button("Filter");
        filterBtn.getStyleClass().add("primary-button");

        filterBar.getChildren().addAll(
                new Label("Date From:"), dateFrom,
                new Label("To:"), dateTo,
                new Label("Status:"), statusCombo,
                new Label("User:"), userField,
                filterBtn);

        content.getChildren().add(filterBar);

        TableView<LoginAudit> table = new TableView<>();
        table.setPrefHeight(400);

        TableColumn<LoginAudit, String> timeCol = new TableColumn<>("Time");
        TableColumn<LoginAudit, String> userCol = new TableColumn<>("Username");
        TableColumn<LoginAudit, String> statusCol = new TableColumn<>("Status");
        TableColumn<LoginAudit, String> ipCol = new TableColumn<>("IP Address");
        TableColumn<LoginAudit, String> durationCol = new TableColumn<>("Duration (mins)");

        table.getColumns().addAll(timeCol, userCol, statusCol, ipCol, durationCol);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        content.getChildren().add(table);
        return content;
    }

    private Tab createDataExportTab() {
        Tab tab = new Tab("Data Exports", createDataExportContent());
        tab.setClosable(false);
        return tab;
    }

    private VBox createDataExportContent() {
        VBox content = new VBox(10);
        content.setPadding(new Insets(15));
        content.getStyleClass().add("section-card");

        Label infoLabel = new Label("Track all data export operations for compliance and audit purposes");
        infoLabel.getStyleClass().add("card-note");

        TableView<DataExportLog> table = new TableView<>();
        table.setPrefHeight(400);

        TableColumn<DataExportLog, String> timeCol = new TableColumn<>("Export Time");
        TableColumn<DataExportLog, String> userCol = new TableColumn<>("Exported By");
        TableColumn<DataExportLog, String> typeCol = new TableColumn<>("Export Type");
        TableColumn<DataExportLog, String> formatCol = new TableColumn<>("Format");
        TableColumn<DataExportLog, String> rowsCol = new TableColumn<>("Rows");
        TableColumn<DataExportLog, String> sizeCol = new TableColumn<>("File Size");

        table.getColumns().addAll(timeCol, userCol, typeCol, formatCol, rowsCol, sizeCol);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        content.getChildren().addAll(infoLabel, table);
        return content;
    }

    private Tab createEntityChangesTab() {
        Tab tab = new Tab("Entity Changes", createEntityChangesContent());
        tab.setClosable(false);
        return tab;
    }

    private VBox createEntityChangesContent() {
        VBox content = new VBox(10);
        content.setPadding(new Insets(15));
        content.getStyleClass().add("section-card");

        Label infoLabel = new Label("Track all changes made to entities (products, customers, invoices, etc.)");
        infoLabel.getStyleClass().add("card-note");

        ComboBox<String> entityTypeCombo = new ComboBox<>();
        entityTypeCombo.getItems().addAll("All", "Product", "Customer", "Invoice", "PO", "Production");
        entityTypeCombo.setValue("All");
        entityTypeCombo.setPrefWidth(150);

        ComboBox<String> operationCombo = new ComboBox<>();
        operationCombo.getItems().addAll("All", "CREATE", "UPDATE", "DELETE");
        operationCombo.setValue("All");
        operationCombo.setPrefWidth(120);

        HBox filterBar = new HBox(10);
        filterBar.setPadding(new Insets(10));
        filterBar.getStyleClass().add("module-actions");
        Button filterButton = new Button("Filter");
        filterButton.getStyleClass().add("primary-button");
        filterBar.getChildren().addAll(
                new Label("Entity Type:"), entityTypeCombo,
                new Label("Operation:"), operationCombo,
                filterButton);

        TableView<EntityChange> table = new TableView<>();
        table.setPrefHeight(300);

        TableColumn<EntityChange, String> timeCol = new TableColumn<>("Time");
        TableColumn<EntityChange, String> entityCol = new TableColumn<>("Entity");
        TableColumn<EntityChange, String> idCol = new TableColumn<>("ID");
        TableColumn<EntityChange, String> operationCol = new TableColumn<>("Operation");
        TableColumn<EntityChange, String> userCol = new TableColumn<>("Changed By");
        TableColumn<EntityChange, String> fieldsCol = new TableColumn<>("Fields Changed");

        table.getColumns().addAll(timeCol, entityCol, idCol, operationCol, userCol, fieldsCol);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        content.getChildren().addAll(infoLabel, filterBar, table);
        return content;
    }

    // Record classes
    public static class ActivityLog {
        public String timestamp;
        public String user;
        public String action;
        public String module;
        public String details;
        public String status;

        public ActivityLog(String timestamp, String user, String action, String module, String details, String status) {
            this.timestamp = timestamp;
            this.user = user;
            this.action = action;
            this.module = module;
            this.details = details;
            this.status = status;
        }
    }

    public static class LoginAudit {
        public String timestamp;
        public String username;
        public String status;
        public String ipAddress;
        public String duration;

        public LoginAudit(String timestamp, String username, String status, String ipAddress, String duration) {
            this.timestamp = timestamp;
            this.username = username;
            this.status = status;
            this.ipAddress = ipAddress;
            this.duration = duration;
        }
    }

    public static class DataExportLog {
        public String timestamp;
        public String user;
        public String type;
        public String format;
        public String rows;
        public String fileSize;

        public DataExportLog(String timestamp, String user, String type, String format, String rows, String fileSize) {
            this.timestamp = timestamp;
            this.user = user;
            this.type = type;
            this.format = format;
            this.rows = rows;
            this.fileSize = fileSize;
        }
    }

    public static class EntityChange {
        public String timestamp;
        public String entity;
        public String id;
        public String operation;
        public String user;
        public String fieldsChanged;

        public EntityChange(String timestamp, String entity, String id, String operation, String user,
                String fieldsChanged) {
            this.timestamp = timestamp;
            this.entity = entity;
            this.id = id;
            this.operation = operation;
            this.user = user;
            this.fieldsChanged = fieldsChanged;
        }
    }

    public VBox getRoot() {
        return root;
    }
}
