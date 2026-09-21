package com.smartpos.presentation.accounting;

import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import com.smartpos.presentation.components.*;

/**
 * Value Receipt Form
 * Purpose: Receive payments from customers
 */
public class ValueReceiptForm extends BorderPane {
    private FormField receiptNoField;
    private DateField dateField;
    private FormField invoiceNoField;
    private SelectField customerField;
    private FormField currentBalanceField;
    private FormField paymentField;
    private FormField newBalanceField;
    private FormField remarkField;
    private ActionButtons actionButtons;

    public ValueReceiptForm() {
        this.setStyle("-fx-background-color: #f5f5f5;");

        // Header
        Label titleLabel = new Label("Value Receipt");
        titleLabel.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-padding: 15;");

        // Form section
        GridPane formGrid = createFormGrid();

        // Footer buttons
        actionButtons = new ActionButtons();
        actionButtons.addSaveButton(this::saveReceipt);
        actionButtons.addClearButton(this::clearForm);

        // Main layout
        VBox mainContent = new VBox();
        mainContent.setSpacing(10);
        mainContent.setPadding(new Insets(15));
        mainContent.getChildren().addAll(titleLabel, formGrid, actionButtons);

        this.setCenter(mainContent);
    }

    private GridPane createFormGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(20);
        grid.setVgap(15);
        grid.setPadding(new Insets(10));
        grid.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 5;");

        // Row 1
        receiptNoField = new FormField("Receipt No", true);
        receiptNoField.setEditable(false);
        receiptNoField.setText("RCP-" + System.currentTimeMillis() % 10000);

        dateField = new DateField("Date", true);

        grid.add(receiptNoField, 0, 0);
        grid.add(dateField, 1, 0);

        // Row 2
        invoiceNoField = new FormField("Invoice No(s)");
        invoiceNoField.setPromptText("Enter invoice numbers");

        customerField = new SelectField("Customer", true);
        customerField.setItems("Customer A", "Customer B", "Customer C");

        grid.add(invoiceNoField, 0, 1);
        grid.add(customerField, 1, 1);

        // Row 3
        currentBalanceField = new FormField("Current Balance");
        currentBalanceField.setEditable(false);

        grid.add(currentBalanceField, 0, 2);

        // Row 4
        paymentField = new FormField("Payment", true);
        paymentField.setPromptText("Enter payment amount");

        newBalanceField = new FormField("New Balance");
        newBalanceField.setEditable(false);

        grid.add(paymentField, 0, 3);
        grid.add(newBalanceField, 1, 3);

        // Row 5
        remarkField = new FormField("Remark");
        remarkField.setPrefHeight(80);
        grid.add(remarkField, 0, 4);
        GridPane.setColumnSpan(remarkField, 2);

        return grid;
    }

    private void saveReceipt() {
        if (receiptNoField.validate() && dateField.validate() &&
                customerField.validate() && paymentField.validate()) {
            System.out.println("Value Receipt saved!");
        }
    }

    private void clearForm() {
        receiptNoField.setText("RCP-" + System.currentTimeMillis() % 10000);
        dateField.clear();
        invoiceNoField.clear();
        customerField.clear();
        currentBalanceField.clear();
        paymentField.clear();
        newBalanceField.clear();
        remarkField.clear();
    }
}
