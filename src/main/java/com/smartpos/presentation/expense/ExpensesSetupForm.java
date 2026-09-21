package com.smartpos.presentation.expense;

import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import com.smartpos.presentation.components.*;

/**
 * Expenses Setup Form
 * Purpose: Setup expense categories
 */
public class ExpensesSetupForm extends BorderPane {
    private FormField categoryField;
    private ToggleGroup typeGroup;
    private RadioButton adminRadio;
    private RadioButton salesRadio;
    private RadioButton financialRadio;
    private DataTable categoryTable;
    private ActionButtons actionButtons;

    public ExpensesSetupForm() {
        this.setStyle("-fx-background-color: #f5f5f5;");

        // Header
        Label titleLabel = new Label("Expenses Setup");
        titleLabel.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-padding: 15;");

        // Setup form section
        VBox setupSection = createSetupSection();

        // Category table section
        VBox tableSection = createTableSection();

        // Footer buttons
        actionButtons = new ActionButtons();
        actionButtons.addCustomButton("Add Category", "#28a745", this::addCategory);
        actionButtons.addClearButton(this::clearForm);

        // Main layout
        VBox mainContent = new VBox();
        mainContent.setSpacing(10);
        mainContent.setPadding(new Insets(15));
        mainContent.getChildren().addAll(titleLabel, setupSection, tableSection, actionButtons);

        this.setCenter(mainContent);
    }

    private VBox createSetupSection() {
        VBox section = new VBox();
        section.setSpacing(10);
        section.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 5;");
        section.setPadding(new Insets(10));

        Label setupTitle = new Label("Add New Expense Category");
        setupTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 12;");

        GridPane grid = new GridPane();
        grid.setHgap(20);
        grid.setVgap(15);

        categoryField = new FormField("Category", true);
        categoryField.setPromptText("Enter category name");

        grid.add(categoryField, 0, 0);
        GridPane.setColumnSpan(categoryField, 2);

        // Type selection with radio buttons
        Label typeLabel = new Label("Type");
        typeLabel.setStyle("-fx-font-weight: bold;");

        typeGroup = new ToggleGroup();

        adminRadio = new RadioButton("Administrative Expense");
        adminRadio.setToggleGroup(typeGroup);
        adminRadio.setSelected(true);

        salesRadio = new RadioButton("Sales & Marketing Expense");
        salesRadio.setToggleGroup(typeGroup);

        financialRadio = new RadioButton("Financial & Other Expense");
        financialRadio.setToggleGroup(typeGroup);

        VBox typeBox = new VBox();
        typeBox.setSpacing(5);
        typeBox.getChildren().addAll(typeLabel, adminRadio, salesRadio, financialRadio);

        grid.add(typeBox, 0, 1);
        GridPane.setColumnSpan(typeBox, 2);

        section.getChildren().addAll(setupTitle, grid);

        return section;
    }

    private VBox createTableSection() {
        VBox section = new VBox();
        section.setSpacing(10);
        section.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 5;");
        section.setPadding(new Insets(10));

        Label tableTitle = new Label("Expense Categories");
        tableTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 12;");

        categoryTable = new DataTable();
        categoryTable.addColumn("A/C Code", 100);
        categoryTable.addColumn("Expense Category", 200);
        categoryTable.addColumn("Admin", 80);
        categoryTable.addColumn("Sales", 80);
        categoryTable.addColumn("Financial", 100);

        // Add sample data
        categoryTable.addRow("EXP001", "Office Supplies", "✓", "☐", "☐");
        categoryTable.addRow("EXP002", "Travel", "☐", "✓", "☐");
        categoryTable.addRow("EXP003", "Utilities", "✓", "☐", "☐");
        categoryTable.addRow("EXP004", "Maintenance", "☐", "☐", "✓");

        section.getChildren().addAll(tableTitle, categoryTable);
        VBox.setVgrow(categoryTable, Priority.ALWAYS);

        return section;
    }

    private void addCategory() {
        if (categoryField.validate()) {
            String category = categoryField.getText();
            String type = adminRadio.isSelected() ? "✓" : "☐";
            String type2 = salesRadio.isSelected() ? "✓" : "☐";
            String type3 = financialRadio.isSelected() ? "✓" : "☐";

            String code = "EXP" + (categoryTable.getTableView().getItems().size() + 1);
            categoryTable.addRow(code, category, type, type2, type3);
            clearForm();
        }
    }

    private void clearForm() {
        categoryField.clear();
        adminRadio.setSelected(true);
    }
}
