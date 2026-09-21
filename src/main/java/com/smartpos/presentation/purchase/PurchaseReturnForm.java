package com.smartpos.presentation.purchase;

import javafx.geometry.Insets;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import com.smartpos.presentation.components.*;

/**
 * Purchase Return Form
 * Purpose: Return goods to suppliers
 */
public class PurchaseReturnForm extends BorderPane {
    private FormField returnNoField;
    private DateField dateField;
    private FormField grnNoField;
    private SelectField supplierField;
    private DataTable returnTable;
    private Label totalReturnQtyLabel;
    private Label totalReturnValueLabel;
    private ActionButtons actionButtons;

    public PurchaseReturnForm() {
        this.setStyle("-fx-background-color: #f5f5f5;");

        // Header
        Label titleLabel = new Label("Purchase Return");
        titleLabel.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-padding: 15;");

        // Top form section
        GridPane formGrid = createFormGrid();

        // Item table section
        VBox tableSection = createTableSection();

        // Footer buttons
        actionButtons = new ActionButtons();
        actionButtons.addCustomButton("Find Item", "#17a2b8", this::findItem);
        actionButtons.addCustomButton("Review", "#ffc107", this::reviewItems);
        actionButtons.addSaveButton(this::savePurchaseReturn);
        actionButtons.addClearButton(this::clearForm);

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
        returnNoField = new FormField("Return No", true);
        returnNoField.setEditable(false);
        returnNoField.setText("RET-" + System.currentTimeMillis() % 10000);

        dateField = new DateField("Date", true);

        grid.add(returnNoField, 0, 0);
        grid.add(dateField, 1, 0);

        // Row 2
        grnNoField = new FormField("GRN No", true);
        grnNoField.setPromptText("Enter GRN number to load items");

        supplierField = new SelectField("Supplier", true);
        supplierField.setItems("Supplier A", "Supplier B", "Supplier C");

        grid.add(grnNoField, 0, 1);
        grid.add(supplierField, 1, 1);

        return grid;
    }

    private VBox createTableSection() {
        VBox section = new VBox();
        section.setSpacing(10);
        section.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 5;");
        section.setPadding(new Insets(10));

        Label tableTitle = new Label("Return Items");
        tableTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 12;");

        returnTable = new DataTable();
        returnTable.addColumn("Return", 60);
        returnTable.addColumn("Code", 100);
        returnTable.addColumn("Description", 200);
        returnTable.addColumn("GRN Qty", 80);
        returnTable.addColumn("Ret. Qty", 80);
        returnTable.addColumn("Value", 100);
        returnTable.addColumn("Return Qty", 100);
        returnTable.addColumn("Return Value", 120);

        // Add sample data
        returnTable.addRow("☐", "ITEM001", "Product A", "50", "10", "5000", "10", "5000");
        returnTable.addRow("☐", "ITEM002", "Product B", "30", "5", "3750", "5", "3750");

        // Summary section
        HBox summaryBox = new HBox();
        summaryBox.setSpacing(30);
        summaryBox.setPadding(new Insets(10));
        summaryBox.setStyle("-fx-border-color: #f0f0f0; -fx-background-color: #f9f9f9;");

        totalReturnQtyLabel = new Label("Total Return Qty: 15");
        totalReturnQtyLabel.setStyle("-fx-font-weight: bold;");

        totalReturnValueLabel = new Label("Total Return Value: Rs. 8,750");
        totalReturnValueLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #28a745; -fx-font-size: 14;");

        summaryBox.getChildren().addAll(totalReturnQtyLabel, totalReturnValueLabel);

        section.getChildren().addAll(tableTitle, returnTable, summaryBox);
        VBox.setVgrow(returnTable, Priority.ALWAYS);

        return section;
    }

    private void findItem() {
        System.out.println("Finding item...");
    }

    private void reviewItems() {
        System.out.println("Reviewing items...");
    }

    private void savePurchaseReturn() {
        if (returnNoField.validate() && dateField.validate() && grnNoField.validate() && supplierField.validate()) {
            System.out.println("Purchase Return saved!");
        }
    }

    private void clearForm() {
        returnNoField.clear();
        dateField.clear();
        grnNoField.clear();
        supplierField.clear();
        returnTable.clearData();
        totalReturnQtyLabel.setText("Total Return Qty: 0");
        totalReturnValueLabel.setText("Total Return Value: Rs. 0");
    }
}
