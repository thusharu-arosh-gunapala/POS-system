package com.smartpos.presentation.admin;

import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import com.smartpos.presentation.components.*;

/**
 * Users & Permissions Form
 * Purpose: Manage users and assign permissions
 */
public class UserManagementForm extends BorderPane {
    private FormField userIdField;
    private PasswordField passwordField;
    private FormField nameField;
    private ToggleGroup userTypeGroup;
    private RadioButton superAdminRadio;
    private RadioButton adminRadio;
    private RadioButton powerSalesRadio;
    private RadioButton salesRadio;
    private PermissionTable permissionTable;
    private ActionButtons actionButtons;

    public UserManagementForm() {
        this.setStyle("-fx-background-color: #f5f5f5;");

        // Header
        Label titleLabel = new Label("Users & Permissions");
        titleLabel.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-padding: 15;");

        // User details section
        VBox userSection = createUserDetailsSection();

        // User type section
        VBox typeSection = createUserTypeSection();

        // Permissions table
        permissionTable = new PermissionTable();
        setupPermissions();

        // Footer buttons
        actionButtons = new ActionButtons();
        actionButtons.addSaveButton(this::saveUser);
        actionButtons.addDeleteButton(this::deleteUser);
        actionButtons.addClearButton(this::clearForm);

        // Main layout
        VBox mainContent = new VBox();
        mainContent.setSpacing(10);
        mainContent.setPadding(new Insets(15));
        mainContent.getChildren().addAll(titleLabel, userSection, typeSection, permissionTable, actionButtons);

        this.setCenter(mainContent);
    }

    private VBox createUserDetailsSection() {
        VBox section = new VBox();
        section.setSpacing(10);
        section.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 5;");
        section.setPadding(new Insets(10));

        Label detailsTitle = new Label("User Details");
        detailsTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 12;");

        GridPane grid = new GridPane();
        grid.setHgap(20);
        grid.setVgap(10);

        userIdField = new FormField("User ID", true);
        passwordField = new PasswordField();
        passwordField.setStyle("-fx-padding: 8; -fx-font-size: 12;");
        passwordField.setPromptText("Enter password");

        Label passwordLabel = new Label("Password");
        passwordLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 12;");

        nameField = new FormField("Name", true);

        grid.add(userIdField, 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(passwordLabel, 0, 1);
        grid.add(passwordField, 1, 1);

        section.getChildren().addAll(detailsTitle, grid);

        return section;
    }

    private VBox createUserTypeSection() {
        VBox section = new VBox();
        section.setSpacing(10);
        section.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 5;");
        section.setPadding(new Insets(10));

        Label typeTitle = new Label("User Type");
        typeTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 12;");

        userTypeGroup = new ToggleGroup();

        superAdminRadio = new RadioButton("Super Admin");
        superAdminRadio.setToggleGroup(userTypeGroup);
        superAdminRadio.setSelected(true);

        adminRadio = new RadioButton("Admin");
        adminRadio.setToggleGroup(userTypeGroup);

        powerSalesRadio = new RadioButton("Power Sales");
        powerSalesRadio.setToggleGroup(userTypeGroup);

        salesRadio = new RadioButton("Sales");
        salesRadio.setToggleGroup(userTypeGroup);

        HBox typeBox = new HBox();
        typeBox.setSpacing(20);
        typeBox.getChildren().addAll(superAdminRadio, adminRadio, powerSalesRadio, salesRadio);

        section.getChildren().addAll(typeTitle, typeBox);

        return section;
    }

    private void setupPermissions() {
        String[] modules = {
                "Add Report", "Backup", "Bank Cash Deposit", "Bills For Receivables",
                "Branches", "Branch Sign", "Brands", "Capital Introduction",
                "Cash Voucher", "Close Shift", "Contacts", "Expenses",
                "Purchase Return", "Fair Return Note", "Stock Adjustment",
                "Value Receipt", "Reports"
        };

        for (String module : modules) {
            permissionTable.addPermissionRow(module, true, true, true, true, true);
        }
    }

    private void saveUser() {
        if (userIdField.validate() && nameField.validate()) {
            System.out.println("User saved with permissions!");
        }
    }

    private void deleteUser() {
        System.out.println("User deleted!");
        clearForm();
    }

    private void clearForm() {
        userIdField.clear();
        passwordField.clear();
        nameField.clear();
        superAdminRadio.setSelected(true);
    }
}
