package com.smartpos.presentation;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import com.smartpos.presentation.modules.ModuleId;
import com.smartpos.presentation.modules.ModuleActionService;
import com.smartpos.presentation.modules.ModulePageFactory;
import com.smartpos.presentation.modules.ModuleDataService;
import com.smartpos.presentation.ThemeManager;
import com.smartpos.security.AccessControlService;
import com.smartpos.security.Permission;
import com.smartpos.security.UserPrincipal;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javafx.stage.Stage;

public class MainShellView {
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("hh:mm:ss a");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy");

    private final BorderPane root;
    private final StackPane contentHost;
    private final ModulePageFactory pageFactory;
    private final AccessControlService accessControlService;
    private final ModuleDataService moduleDataService;
    private final ModuleActionService moduleActionService;
    private final UserPrincipal currentUser;
    private final ScrollPane sidebarScroll;
    private final VBox topContainer;
    private ModuleId activeModuleId = ModuleId.DASHBOARD;
    private boolean posFullscreen;
    private Runnable logoutActionRef;

    public MainShellView(UserPrincipal user, AccessControlService accessControlService,
            ModuleDataService moduleDataService, ModuleActionService moduleActionService, Runnable logoutAction) {
        root = new BorderPane();
        root.getStyleClass().add("app-shell");
        contentHost = new StackPane();
        contentHost.getStyleClass().add("content-host");
        this.currentUser = user;
        this.accessControlService = accessControlService;
        this.moduleDataService = moduleDataService;
        this.moduleActionService = moduleActionService;
        pageFactory = new ModulePageFactory(moduleDataService, moduleActionService, user.id(),
                user.fullName(),
                user.role() == com.smartpos.security.RoleName.CASHIER,
                user.role() == com.smartpos.security.RoleName.ADMIN,
                user.allowedPermissions(),
                user.deniedPermissions(),
                () -> navigateTo(activeModuleId),
                this::navigateTo,
                this::setPosFullscreen,
                () -> posFullscreen);
        logoutActionRef = logoutAction;

        VBox sidebar = buildSidebar(user, accessControlService, contentHost);
        sidebarScroll = new ScrollPane(sidebar);
        sidebarScroll.getStyleClass().add("sidebar-scroll");
        sidebarScroll.setFitToWidth(true);
        sidebarScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sidebarScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        sidebarScroll.setPannable(true);
        sidebarScroll.setPrefWidth(268);
        MenuBar menuBar = buildMenuBar(user);
        HBox header = buildHeader(user, logoutAction);
        topContainer = new VBox(menuBar, header);
        topContainer.getStyleClass().add("shell-top");

        root.setLeft(sidebarScroll);
        root.setTop(topContainer);
        root.setCenter(contentHost);

        navigateTo(determineLandingModule(moduleDataService.settings()));
        Platform.runLater(this::showOpeningCashDialogIfRequired);
    }

    private MenuBar buildMenuBar(UserPrincipal user) {
        Menu fileMenu = new Menu("File");
        MenuItem refresh = new MenuItem("Refresh Current Page");
        refresh.setOnAction(event -> navigateTo(activeModuleId));

        MenuItem dashboard = new MenuItem("Go to Dashboard");
        dashboard.setOnAction(event -> navigateTo(ModuleId.DASHBOARD));

        MenuItem logout = new MenuItem("Logout");
        logout.setOnAction(event -> handleLogoutRequest());

        MenuItem exit = new MenuItem("Exit");
        exit.setOnAction(event -> Platform.exit());

        fileMenu.getItems().addAll(refresh, dashboard, new SeparatorMenuItem(), logout, exit);

        Menu editMenu = new Menu("Edit");
        MenuItem add = new MenuItem("Add Record");
        add.setOnAction(event -> info("Edit", "Use the Add button in the current module to create a record."));
        MenuItem edit = new MenuItem("Edit Record");
        edit.setOnAction(event -> info("Edit", "Use the Edit button in the current module after selecting a row."));
        MenuItem delete = new MenuItem("Delete Record");
        delete.setOnAction(event -> info("Edit", "Use the Delete button in the current module after selecting a row."));
        editMenu.getItems().addAll(add, edit, delete);

        Menu viewMenu = new Menu("View");
        MenuItem viewDashboard = new MenuItem("Dashboard");
        viewDashboard.setOnAction(event -> navigateTo(ModuleId.DASHBOARD));
        MenuItem viewSales = new MenuItem("Sales History");
        viewSales.setOnAction(event -> navigateTo(ModuleId.SALES));
        MenuItem viewProducts = new MenuItem("Products");
        viewProducts.setOnAction(event -> navigateTo(ModuleId.PRODUCTS));
        MenuItem viewPurchases = new MenuItem("Purchases");
        viewPurchases.setOnAction(event -> navigateTo(ModuleId.PURCHASES));
        MenuItem viewStock = new MenuItem("Stock");
        viewStock.setOnAction(event -> navigateTo(ModuleId.STOCK));
        MenuItem viewProduction = new MenuItem("Production");
        viewProduction.setOnAction(event -> navigateTo(ModuleId.PRODUCTION));
        MenuItem viewUsers = new MenuItem("Users");
        viewUsers.setOnAction(event -> navigateTo(ModuleId.USERS));
        MenuItem viewReports = new MenuItem("Reports");
        viewReports.setOnAction(event -> navigateTo(ModuleId.REPORTS));

        if (accessControlService.canView(currentUser, Permission.DASHBOARD_VIEW)) {
            viewMenu.getItems().add(viewDashboard);
        }
        if (accessControlService.canView(currentUser, Permission.SALES_VIEW)) {
            viewMenu.getItems().add(viewSales);
        }
        if (accessControlService.canView(currentUser, Permission.PRODUCTS_VIEW)) {
            viewMenu.getItems().add(viewProducts);
        }
        if (accessControlService.canView(currentUser, Permission.PURCHASES_VIEW)) {
            viewMenu.getItems().add(viewPurchases);
        }
        if (accessControlService.canView(currentUser, Permission.STOCK_VIEW)) {
            viewMenu.getItems().add(viewStock);
        }
        if (accessControlService.canView(currentUser, Permission.PRODUCTION_VIEW)) {
            viewMenu.getItems().add(viewProduction);
        }
        if (accessControlService.canView(currentUser, Permission.USERS_VIEW)) {
            viewMenu.getItems().add(viewUsers);
        }
        if (accessControlService.canView(currentUser, Permission.REPORTS_VIEW)) {
            viewMenu.getItems().add(viewReports);
        }

        Menu toolsMenu = new Menu("Tools");
        MenuItem theme = new MenuItem(themeMenuLabel());
        theme.setOnAction(event -> {
            ThemeManager.toggle();
            theme.setText(themeMenuLabel());
        });
        MenuItem refreshData = new MenuItem("Refresh Data");
        refreshData.setOnAction(event -> navigateTo(activeModuleId));
        toolsMenu.getItems().addAll(theme, refreshData);

        Menu helpMenu = new Menu("Help");
        MenuItem about = new MenuItem("About SmartPOS Pro");
        about.setOnAction(
                event -> info("About", "SmartPOS Pro\nSigned in as " + user.fullName() + " (" + user.role() + ")"));
        helpMenu.getItems().add(about);

        MenuBar menuBar = new MenuBar(fileMenu, editMenu, viewMenu, toolsMenu, helpMenu);
        menuBar.getStyleClass().add("app-menubar");
        return menuBar;
    }

    private VBox buildSidebar(UserPrincipal user, AccessControlService accessControlService, StackPane contentHost) {
        VBox sidebar = new VBox(14);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPadding(new Insets(20));
        sidebar.setPrefWidth(268);

        Label logo = new Label("SmartPOS Pro");
        logo.getStyleClass().add("sidebar-title");

        Label tagline = new Label("Premium retail analytics and operations");
        tagline.getStyleClass().add("sidebar-tagline");

        VBox brand = new VBox(4, logo, tagline);
        brand.getStyleClass().add("sidebar-brand");

        List<SidebarItem> items = new ArrayList<>(List.of(
                new SidebarItem("Dashboard", Permission.DASHBOARD_VIEW, ModuleId.DASHBOARD),
                new SidebarItem("POS Billing", Permission.POS_VIEW, ModuleId.POS),
                new SidebarItem("Sales History", Permission.SALES_VIEW, ModuleId.SALES),
                new SidebarItem("Products", Permission.PRODUCTS_VIEW, ModuleId.PRODUCTS),
                new SidebarItem("Packaging Labels", Permission.PRODUCTS_VIEW, ModuleId.PACKAGING_LABELS),
                new SidebarItem("Categories", Permission.CATEGORIES_VIEW, ModuleId.CATEGORIES),
                new SidebarItem("Suppliers", Permission.SUPPLIERS_VIEW, ModuleId.SUPPLIERS),
                new SidebarItem("Customers", Permission.CUSTOMERS_VIEW, ModuleId.CUSTOMERS),
                new SidebarItem("Purchases", Permission.PURCHASES_VIEW, ModuleId.PURCHASES),
                new SidebarItem("Stock", Permission.STOCK_VIEW, ModuleId.STOCK),
                new SidebarItem("Production", Permission.PRODUCTION_VIEW, ModuleId.PRODUCTION),
                new SidebarItem("Conversion Rules", Permission.CONVERSION_RULES_VIEW, ModuleId.CONVERSION_RULES),
                new SidebarItem("Stock Conversion", Permission.CONVERSIONS_VIEW, ModuleId.CONVERSIONS),
                new SidebarItem("Users", Permission.USERS_VIEW, ModuleId.USERS),
                new SidebarItem("Reports", Permission.REPORTS_VIEW, ModuleId.REPORTS),
                new SidebarItem("Financial", Permission.FINANCIAL_VIEW, ModuleId.FINANCIAL),
                new SidebarItem("Returns", Permission.RETURNS_VIEW, ModuleId.RETURNS),
                new SidebarItem("Multi Branch", Permission.MULTI_BRANCH_VIEW, ModuleId.MULTI_BRANCH),
                new SidebarItem("Hardware", Permission.HARDWARE_VIEW, ModuleId.HARDWARE),
                new SidebarItem("Activity Logs", Permission.ACTIVITY_LOGS_VIEW, ModuleId.ACTIVITY_LOGS),
                new SidebarItem("Backup & Restore", Permission.BACKUP_RESTORE_VIEW, ModuleId.BACKUP_RESTORE),
                new SidebarItem("Settings", Permission.SETTINGS_VIEW, ModuleId.SETTINGS)));

        sidebar.getChildren().add(brand);
        for (SidebarItem item : items) {
            if (accessControlService.canView(user, item.permission())) {
                Button button = new Button(item.name());
                button.setMaxWidth(Double.MAX_VALUE);
                button.getStyleClass().add("sidebar-item");
                button.setOnAction(event -> navigateTo(item.moduleId()));
                sidebar.getChildren().add(button);
            }
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Label accountLabel = new Label(user.fullName());
        accountLabel.getStyleClass().add("sidebar-user");

        Label roleLabel = new Label(user.role().name());
        roleLabel.getStyleClass().add("sidebar-role");

        VBox accountCard = new VBox(4, accountLabel, roleLabel);
        accountCard.getStyleClass().add("sidebar-account");

        sidebar.getChildren().addAll(spacer, accountCard);

        return sidebar;
    }

    private HBox buildHeader(UserPrincipal user, Runnable logoutAction) {
        Label appLabel = new Label("Enterprise Control Center");
        appLabel.getStyleClass().add("header-kicker");

        Label userLabel = new Label("Welcome back, " + user.fullName());
        userLabel.getStyleClass().add("header-title");

        Label roleLabel = new Label("Role: " + user.role());
        roleLabel.getStyleClass().add("header-subtitle");

        VBox heading = new VBox(2, appLabel, userLabel, roleLabel);
        heading.getStyleClass().add("header-copy");

        Label timeLabel = new Label();
        timeLabel.getStyleClass().add("clock-time");

        Label dateLabel = new Label();
        dateLabel.getStyleClass().add("clock-date");

        VBox clockBox = new VBox(2, timeLabel, dateLabel);
        clockBox.getStyleClass().add("topbar-clock");
        clockBox.setAlignment(Pos.CENTER_RIGHT);
        refreshClock(timeLabel, dateLabel);
        Timeline clockTicker = new Timeline(
                new KeyFrame(Duration.seconds(1), event -> refreshClock(timeLabel, dateLabel)));
        clockTicker.setCycleCount(Timeline.INDEFINITE);
        clockTicker.play();

        Button themeToggle = new Button(ThemeManager.toggleLabel());
        themeToggle.getStyleClass().add("theme-toggle");
        themeToggle.setOnAction(event -> {
            ThemeManager.toggle();
            themeToggle.setText(ThemeManager.toggleLabel());
        });

        Button logout = new Button("Logout");
        logout.getStyleClass().add("danger-button");
        logout.setOnAction(event -> handleLogoutRequest());

        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox actions = new HBox(10, clockBox, themeToggle, logout);
        actions.setAlignment(Pos.CENTER_RIGHT);

        HBox header = new HBox(18, heading, spacer, actions);
        header.getStyleClass().add("topbar");
        header.setPadding(new Insets(18, 22, 18, 22));
        header.setAlignment(Pos.CENTER_LEFT);

        return header;
    }

    private void navigateTo(ModuleId moduleId) {
        if (!canAccessModule(moduleId)) {
            Alert denied = new Alert(Alert.AlertType.WARNING);
            denied.setTitle("Access Denied");
            denied.setHeaderText(null);
            denied.setContentText("You do not have access to " + moduleId.name() + ".");
            denied.showAndWait();
            return;
        }
        if (moduleId != ModuleId.POS && posFullscreen) {
            setPosFullscreen(false);
        }
        activeModuleId = moduleId;
        contentHost.getChildren().setAll(pageFactory.create(moduleId));
    }

    private ModuleId determineLandingModule(Map<String, String> settings) {
        String autoPosRaw = settings.getOrDefault("pos.auto.maximize.cashier", "true");
        boolean autoPos = "1".equals(autoPosRaw) || "true".equalsIgnoreCase(autoPosRaw);

        String skipDashRaw = settings.getOrDefault("pos.skip.dashboard.cashier", "true");
        boolean skipDashboard = "1".equals(skipDashRaw) || "true".equalsIgnoreCase(skipDashRaw);

        // Cashier must complete opening approval before system access.
        if (currentUser.role() == com.smartpos.security.RoleName.CASHIER) {
            String status = getTodayRegisterStatus();
            if ("pending_close".equalsIgnoreCase(status) && canAccessModule(ModuleId.SALES)) {
                return ModuleId.SALES;
            }
            if (!"approved_open".equalsIgnoreCase(status)) {
                return ModuleId.PETTY_CASH;
            }
            if (autoPos && skipDashboard && canAccessModule(ModuleId.POS)) {
                setPosFullscreen(true);
                return ModuleId.POS;
            }
        }

        if ((currentUser.role() == com.smartpos.security.RoleName.ADMIN
                || currentUser.role() == com.smartpos.security.RoleName.MANAGER)
                && canAccessModule(ModuleId.DASHBOARD)) {
            return ModuleId.DASHBOARD;
        }

        if (canAccessModule(ModuleId.DASHBOARD)) {
            return ModuleId.DASHBOARD;
        }
        return firstAllowedModule();
    }

    private ModuleId firstAllowedModule() {
        List<ModuleId> ordered = List.of(
                ModuleId.POS,
                ModuleId.SALES,
                ModuleId.PRODUCTS,
                ModuleId.CATEGORIES,
                ModuleId.SUPPLIERS,
                ModuleId.CUSTOMERS,
                ModuleId.PURCHASES,
                ModuleId.STOCK,
                ModuleId.PRODUCTION,
                ModuleId.CONVERSION_RULES,
                ModuleId.CONVERSIONS,
                ModuleId.USERS,
                ModuleId.REPORTS,
                ModuleId.PETTY_CASH,
                ModuleId.SETTINGS,
                ModuleId.FINANCIAL,
                ModuleId.RETURNS,
                ModuleId.MULTI_BRANCH,
                ModuleId.HARDWARE,
                ModuleId.ACTIVITY_LOGS,
                ModuleId.BACKUP_RESTORE,
                ModuleId.DASHBOARD);
        for (ModuleId moduleId : ordered) {
            if (canAccessModule(moduleId)) {
                return moduleId;
            }
        }
        return ModuleId.DASHBOARD;
    }

    private boolean canAccessModule(ModuleId moduleId) {
        if (currentUser.role() == com.smartpos.security.RoleName.CASHIER && moduleId != ModuleId.PETTY_CASH) {
            String status = getTodayRegisterStatus();
            boolean approvedOpen = "approved_open".equalsIgnoreCase(status);
            boolean pendingClose = "pending_close".equalsIgnoreCase(status);
            if (!approvedOpen && !(pendingClose && moduleId == ModuleId.SALES)) {
                return false;
            }
        }
        return switch (moduleId) {
            case DASHBOARD -> accessControlService.canView(currentUser, Permission.DASHBOARD_VIEW);
            case POS -> accessControlService.canView(currentUser, Permission.POS_VIEW);
            case SALES -> accessControlService.canView(currentUser, Permission.SALES_VIEW);
            case PRODUCTS -> accessControlService.canView(currentUser, Permission.PRODUCTS_VIEW);
            case CATEGORIES -> accessControlService.canView(currentUser, Permission.CATEGORIES_VIEW);
            case SUPPLIERS -> accessControlService.canView(currentUser, Permission.SUPPLIERS_VIEW);
            case CUSTOMERS -> accessControlService.canView(currentUser, Permission.CUSTOMERS_VIEW);
            case PURCHASES -> accessControlService.canView(currentUser, Permission.PURCHASES_VIEW);
            case STOCK -> accessControlService.canView(currentUser, Permission.STOCK_VIEW);
            case PRODUCTION -> accessControlService.canView(currentUser, Permission.PRODUCTION_VIEW);
            case CONVERSION_RULES -> accessControlService.canView(currentUser, Permission.CONVERSION_RULES_VIEW);
            case CONVERSIONS -> accessControlService.canView(currentUser, Permission.CONVERSIONS_VIEW);
            case USERS -> accessControlService.canView(currentUser, Permission.USERS_VIEW);
            case REPORTS -> accessControlService.canView(currentUser, Permission.REPORTS_VIEW);
            case PETTY_CASH -> true;
            case PACKAGING_LABELS -> accessControlService.canView(currentUser, Permission.PRODUCTS_VIEW);
            case SETTINGS -> accessControlService.canView(currentUser, Permission.SETTINGS_VIEW);
            case FINANCIAL -> accessControlService.canView(currentUser, Permission.FINANCIAL_VIEW);
            case RETURNS -> accessControlService.canView(currentUser, Permission.RETURNS_VIEW);
            case MULTI_BRANCH -> accessControlService.canView(currentUser, Permission.MULTI_BRANCH_VIEW);
            case HARDWARE -> accessControlService.canView(currentUser, Permission.HARDWARE_VIEW);
            case ACTIVITY_LOGS -> accessControlService.canView(currentUser, Permission.ACTIVITY_LOGS_VIEW);
            case BACKUP_RESTORE -> accessControlService.canView(currentUser, Permission.BACKUP_RESTORE_VIEW);
        };
    }

    private void setPosFullscreen(boolean enabled) {
        posFullscreen = enabled;
        sidebarScroll.setVisible(!enabled);
        sidebarScroll.setManaged(!enabled);
        topContainer.setVisible(!enabled);
        topContainer.setManaged(!enabled);

        if (root.getScene() != null && root.getScene().getWindow() instanceof Stage stage) {
            stage.setFullScreenExitHint("Press ESC to exit full screen");
            stage.setMaximized(enabled);
            stage.setFullScreen(enabled);
        }
    }

    private String themeMenuLabel() {
        return ThemeManager.isDarkMode() ? "Switch to Light Mode" : "Switch to Dark Mode";
    }

    private String getTodayRegisterStatus() {
        Map<String, Object> today = moduleDataService.getTodaysPettyCash(currentUser.id());
        return today == null ? "" : String.valueOf(today.getOrDefault("status", ""));
    }

    private void showOpeningCashDialogIfRequired() {
        if (currentUser.role() != com.smartpos.security.RoleName.CASHIER) {
            return;
        }

        String status = getTodayRegisterStatus();
        if ("approved_open".equalsIgnoreCase(status) || "pending_open".equalsIgnoreCase(status)
                || "pending_close".equalsIgnoreCase(status) || "approved_close".equalsIgnoreCase(status)) {
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Enter Opening Cash (Petty Cash)");
        dialog.setHeaderText("Mandatory shift opening cash entry");

        VBox box = new VBox(10);
        box.setPadding(new Insets(10));
        Label cashier = new Label("Cashier: " + currentUser.fullName());
        Label dt = new Label(
                "Date & Time: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        TextField opening = new TextField();
        opening.setPromptText("Opening Cash Amount");
        TextArea notes = new TextArea();
        notes.setPromptText("Notes (optional)");
        notes.setPrefRowCount(3);
        box.getChildren().addAll(cashier, dt, new Label("Opening Amount"), opening, new Label("Notes"), notes);

        dialog.getDialogPane().setContent(box);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK);
        dialog.setResultConverter(button -> button);

        dialog.showAndWait().ifPresent(result -> {
            if (result != ButtonType.OK) {
                return;
            }
            try {
                BigDecimal amount = new BigDecimal(opening.getText().trim());
                if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new IllegalArgumentException("Opening amount must be greater than zero.");
                }
                moduleActionService.submitPettyCash(currentUser.id(), amount, notes.getText());
                navigateTo(ModuleId.PETTY_CASH);
                info("Waiting for approval from authorized officer",
                        "Opening cash submitted. System is locked until approval.");
            } catch (Exception ex) {
                info("Submission Failed", ex.getMessage());
                Platform.runLater(this::showOpeningCashDialogIfRequired);
            }
        });
    }

    private void handleLogoutRequest() {
        if (currentUser.role() != com.smartpos.security.RoleName.CASHIER) {
            logoutActionRef.run();
            return;
        }

        Map<String, Object> today = moduleDataService.getTodaysPettyCash(currentUser.id());
        if (today == null) {
            info("Logout Restricted", "Cashier logout requires approved opening and close workflow.");
            return;
        }

        String status = String.valueOf(today.getOrDefault("status", ""));
        if ("approved_close".equalsIgnoreCase(status)) {
            logoutActionRef.run();
            return;
        }

        if ("pending_close".equalsIgnoreCase(status)) {
            info("Approval Pending", "Close approval is still pending. You can logout after approval.");
            navigateTo(ModuleId.SALES);
            return;
        }

        if ("approved_open".equalsIgnoreCase(status)) {
            info("Close Approval Required",
                    "To end your shift, go to Sales History and submit close approval for your cashier account.");
            navigateTo(ModuleId.SALES);
            return;
        }

        info("Logout Restricted", "Cashier logout requires approved opening and close workflow.");
    }

    private void info(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void refreshClock(Label timeLabel, Label dateLabel) {
        LocalDateTime now = LocalDateTime.now();
        timeLabel.setText(now.format(TIME_FORMATTER));
        dateLabel.setText(now.format(DATE_FORMATTER));
    }

    public Parent getRoot() {
        return root;
    }

    private record SidebarItem(String name, Permission permission, ModuleId moduleId) {
    }
}
