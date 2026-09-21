package com.smartpos.presentation.stock;

import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import com.smartpos.presentation.components.*;

/**
 * Stock Adjustment Form
 * Purpose: Adjust stock quantities
 */
public class StockAdjustmentForm extends BorderPane {
    private SelectField branchField;
    private FormField docNoField;
    private DateField dateField;
    private FormField remarkField;
    private FormField codeField;
    private FormField nameField;
    private FormField currentStockField;
    private FormField addQtyField;
    private FormField removeQtyField;
    private DataTable adjustmentTable;
    private Label branchOnlineLabel;
    private ActionButtons actionButtons;

    public StockAdjustmentForm() {
        this.setStyle("-fx-background-color: #f5f5f5;");

        // Header
        Label titleLabel = new Label("Stock Adjustment");
        titleLabel.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-padding: 15;");

        // Top form section
        GridPane formGrid = createFormGrid();

        // Item adjustment section
        VBox itemSection = createItemSection();

        // Adjustment table section
        VBox tableSection = createTableSection();

        // Footer buttons
        actionButtons = new ActionButtons();
        actionButtons.addCustomButton("Add/Remove", "#17a2b8", this::addRemoveItem);
        actionButtons.addSaveButton(this::saveAdjustment);
        actionButtons.addClearButton(this::clearForm);

        // Main layout
        VBox mainContent = new VBox();
        mainContent.setSpacing(10);
        mainContent.setPadding(new Insets(15));
        mainContent.getChildren().addAll(titleLabel, formGrid, itemSection, tableSection, actionButtons);

        this.setCenter(mainContent);
    }

    private GridPane createFormGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(20);
        grid.setVgap(15);
        grid.setPadding(new Insets(10));
        grid.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 5;");

        // Row 1
        branchField = new SelectField("Branch [F2]", true);
        branchField.setItems("Main Branch", "Branch A", "Branch B");

        docNoField = new FormField("Doc No", true);
        docNoField.setEditable(false);
        docNoField.setText("ADJ-" + System.currentTimeMillis() % 10000);

        grid.add(branchField, 0, 0);
        grid.add(docNoField, 1, 0);

        // Row 2
        dateField = new DateField("Date", true);

        branchOnlineLabel = new Label("Branch Online: ✓");
        branchOnlineLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #28a745;");

        grid.add(dateField, 0, 1);
        grid.add(branchOnlineLabel, 1, 1);

        // Row 3
        remarkField = new FormField("Remark");
        remarkField.setPrefHeight(60);
        grid.add(remarkField, 0, 2);
        GridPane.setColumnSpan(remarkField, 2);

        return grid;
    }

    private VBox createItemSection() {
        VBox section = new VBox();
        section.setSpacing(10);
        section.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 5;");
        section.setPadding(new Insets(10));

        Label itemTitle = new Label("Item Details");
        itemTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 12;");

        GridPane grid = new GridPane();
        grid.setHgap(20);
        grid.setVgap(10);

        // Row 1
        codeField = new FormField("Code");
        codeField.setPromptText("Search by code");

        nameField = new FormField("Name");
        nameField.setEditable(false);

        currentStockField = new FormField("Current");
        currentStockField.setEditable(false);

        grid.add(codeField, 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(currentStockField, 2, 0);

        // Row 2
        addQtyField = new FormField("Add");

        removeQtyField = new FormField("Remove");

        grid.add(addQtyField, 0, 1);
        grid.add(removeQtyField, 1, 1);

        section.getChildren().addAll(itemTitle, grid);

        return section;
    }

    private VBox createTableSection() {
        VBox section = new VBox();
        section.setSpacing(10);
        section.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 5;");
        section.setPadding(new Insets(10));

        Label tableTitle = new Label("Adjustment Items");
        tableTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 12;");

        adjustmentTable = new DataTable();
        adjustmentTable.addColumn("Code", 120);
        adjustmentTable.addColumn("Name", 250);
        adjustmentTable.addColumn("Add", 80);
        adjustmentTable.addColumn("Remove", 80);

        // Add sample data
        adjustmentTable.addRow("ITEM001", "Product A", "10", "0");
        adjustmentTable.addRow("ITEM002", "Product B", "0", "5");

        section.getChildren().addAll(tableTitle, adjustmentTable);
        VBox.setVgrow(adjustmentTable, Priority.ALWAYS);

        return section;
    }

    private void addRemoveItem() {
        if (codeField.validate()) {
            String code = codeField.getText();
            String add = addQtyField.getText();
            String remove = removeQtyField.getText();

            adjustmentTable.addRow(code, nameField.getText(), add, remove);
            codeField.clear();
            nameField.clear();
            currentStockField.clear();
            addQtyField.clear();
            removeQtyField.clear();
        }
    }

    private void saveAdjustment() {
        if (branchField.validate() && docNoField.validate() && dateField.validate()) {
            System.out.println("Stock Adjustment saved!");
        }
    }

    private void clearForm() {
        branchField.clear();
        docNoField.setText("ADJ-" + System.currentTimeMillis() % 10000);
        dateField.clear();
        remarkField.clear();
        codeField.clear();
        nameField.clear();
        currentStockField.clear();
        addQtyField.clear();
        removeQtyField.clear();
        adjustmentTable.clearData();
    }
}
