package com.smartpos.presentation.purchase;

import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import com.smartpos.presentation.components.*;

/**
 * Fair Return Note Form
 * Purpose: Return purchased items to supplier
 */
public class FairReturnNoteForm extends BorderPane {
    private FormField frnNoField;
    private DateField dateField;
    private SelectField supplierField;
    private FormField reasonField;
    private DataTable itemTable;
    private Label supplierBalanceLabel;
    private ActionButtons actionButtons;

    public FairReturnNoteForm() {
        this.setStyle("-fx-background-color: #f5f5f5;");

        // Header
        Label titleLabel = new Label("Fair Return Note (FRN)");
        titleLabel.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-padding: 15;");

        // Top form section
        GridPane formGrid = createFormGrid();

        // Item table section
        VBox tableSection = createTableSection();

        // Footer buttons
        actionButtons = new ActionButtons();
        actionButtons.addSaveButton(this::saveFRN);
        actionButtons.addClearButton(this::clearForm);
        actionButtons.addCustomButton("Find Item", "#17a2b8", this::findItem);
        actionButtons.addCustomButton("Check Stock", "#ffc107", this::checkStock);

        // Main layout
        VBox mainContent = new VBox();
        mainContent.setSpacing(10);
        mainContent.setPadding(new Insets(15));
        mainContent.getChildren().addAll(titleLabel, formGrid, tableSection, actionButtons);

        this.setCenter(mainContent);
    }

    private GridPane createFormGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(20);
        grid.setVgap(15);
        grid.setPadding(new Insets(10));
        grid.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 5;");

        // Row 1
        frnNoField = new FormField("FRN No", true);
        frnNoField.setEditable(false);
        frnNoField.setText("FRN-" + System.currentTimeMillis() % 10000);

        dateField = new DateField("Date", true);

        grid.add(frnNoField, 0, 0);
        grid.add(dateField, 1, 0);

        // Row 2
        supplierField = new SelectField("Supplier", true);
        supplierField.setItems("Supplier A", "Supplier B", "Supplier C", "Supplier D");

        supplierBalanceLabel = new Label("Supplier Balance: Rs. 0");
        supplierBalanceLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #dc3545;");

        grid.add(supplierField, 0, 1);
        grid.add(supplierBalanceLabel, 1, 1);

        // Row 3
        reasonField = new FormField("Reason/s");
        reasonField.setPrefHeight(80);
        grid.add(reasonField, 0, 2);
        GridPane.setColumnSpan(reasonField, 2);

        return grid;
    }

    private VBox createTableSection() {
        VBox section = new VBox();
        section.setSpacing(10);
        section.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 5;");
        section.setPadding(new Insets(10));

        Label tableTitle = new Label("Return Items");
        tableTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 12;");

        itemTable = new DataTable();
        itemTable.addColumn("Code", 100);
        itemTable.addColumn("Name", 200);
        itemTable.addColumn("Rate", 100);
        itemTable.addColumn("Qty", 80);
        itemTable.addColumn("Amount", 100);

        // Add sample data
        itemTable.addRow("ITEM001", "Product A", "500", "10", "5000");
        itemTable.addRow("ITEM002", "Product B", "750", "5", "3750");

        // Summary section
        HBox summaryBox = new HBox();
        summaryBox.setSpacing(20);
        summaryBox.setPadding(new Insets(10));
        summaryBox.setStyle("-fx-border-color: #f0f0f0; -fx-background-color: #f9f9f9;");

        Label totalItemsLabel = new Label("Total Items OUT: 15");
        totalItemsLabel.setStyle("-fx-font-weight: bold;");

        Label totalLabel = new Label("Total: Rs. 8,750");
        totalLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #28a745; -fx-font-size: 14;");

        CheckBox checkStockCheckbox = new CheckBox("Check Stock");

        summaryBox.getChildren().addAll(totalItemsLabel, totalLabel, checkStockCheckbox);

        section.getChildren().addAll(tableTitle, itemTable, summaryBox);
        VBox.setVgrow(itemTable, Priority.ALWAYS);

        return section;
    }

    private void saveFRN() {
        if (frnNoField.validate() && dateField.validate() && supplierField.validate()) {
            System.out.println("Fair Return Note saved!");
        }
    }

    private void clearForm() {
        frnNoField.clear();
        dateField.clear();
        supplierField.clear();
        reasonField.clear();
        itemTable.clearData();
    }

    private void findItem() {
        System.out.println("Finding item...");
    }

    private void checkStock() {
        System.out.println("Checking stock...");
    }
}
