package com.smartpos;

import com.smartpos.infrastructure.Bootstrap;
import com.smartpos.infrastructure.db.DatabaseInitializer;
import com.smartpos.inventory.service.InventoryService;
import com.smartpos.presentation.LoginView;
import com.smartpos.presentation.MainShellView;
import com.smartpos.presentation.modules.InMemoryModuleDataService;
import com.smartpos.presentation.modules.InMemoryModuleActionService;
import com.smartpos.presentation.modules.InMemoryModuleStore;
import com.smartpos.presentation.modules.ModuleActionService;
import com.smartpos.presentation.modules.ModuleDataService;
import com.smartpos.security.AccessControlService;
import com.smartpos.security.AuthService;
import com.smartpos.security.InMemoryAuthService;
import com.smartpos.security.HibernateAuthService;
import com.smartpos.security.SessionManager;
import com.smartpos.security.UserPrincipal;
import com.smartpos.presentation.ThemeManager;
import javafx.application.Application;
import javafx.scene.control.Alert;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {
    private final SessionManager sessionManager = new SessionManager();
    private AuthService authService = new HibernateAuthService();
    private final AccessControlService accessControlService = new AccessControlService();
    private InventoryService inventoryService;
    private ModuleDataService moduleDataService;
    private ModuleActionService moduleActionService;

    @Override
    public void start(Stage stage) {
        stage.setTitle("SmartPOS Pro");
        try {
            DatabaseInitializer.migrate();
            inventoryService = Bootstrap.inventoryService();
            moduleDataService = Bootstrap.moduleDataService();
            moduleActionService = Bootstrap.moduleActionService(inventoryService);
        } catch (RuntimeException ex) {
            authService = new InMemoryAuthService();
            InMemoryModuleStore store = new InMemoryModuleStore();
            moduleDataService = new InMemoryModuleDataService(store);
            moduleActionService = new InMemoryModuleActionService(store);

            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Offline Startup");
            alert.setHeaderText("Database unavailable. Starting in demo mode.");
            alert.setContentText(ex.getMessage());
            alert.showAndWait();
        }
        showLogin(stage);
        stage.show();
    }

    private void showLogin(Stage stage) {
        LoginView loginView = new LoginView((username, password) -> {
            UserPrincipal user = authService.login(username, password);
            if (user != null) {
                sessionManager.start(user);
                showMainShell(stage, user);
                return true;
            }
            return false;
        });

        Scene loginScene = new Scene(loginView.getRoot(), 960, 600);
        ThemeManager.install(loginScene);
        stage.setScene(loginScene);
    }

    private void showMainShell(Stage stage, UserPrincipal user) {
        MainShellView shell = new MainShellView(user, accessControlService, moduleDataService, moduleActionService, () -> {
            sessionManager.end();
            showLogin(stage);
        });

        Scene shellScene = new Scene(shell.getRoot(), 1280, 760);
        ThemeManager.install(shellScene);
        stage.setScene(shellScene);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
