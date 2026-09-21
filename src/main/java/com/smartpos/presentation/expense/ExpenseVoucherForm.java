package com.smartpos.presentation.expense;

import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import com.smartpos.presentation.components.*;

/**
 * Expense Voucher Form
 * Purpose: Perform payments for office expenses
 */
public class ExpenseVoucherForm extends BorderPane {
    private FormField voucherNoField;
    private DateField dateField;
    private FormField descriptionField;
    private SelectField expenseCategoryField;
    private FormField cashAmountField;
    private FormField chequeAmountField;
    private DataTable chequeTable;
    private Label totalAmountLabel;
    private ActionButtons actionButtons;

    public ExpenseVoucherForm() {
        this.setStyle("-fx-background-color: #f5f5f5;");

        // Header
        Label titleLabel = new Label("Expense Voucher");
        titleLabel.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-padding: 15;");

        // Top form section
        GridPane formGrid = createFormGrid();

        // Payment details section
        VBox paymentSection = createPaymentSection();

        // Cheque details table
        VBox chequeSection = createChequeSection();

        // Footer buttons
        actionButtons = new ActionButtons();
        actionButtons.addSaveButton(this::saveVoucher);
        actionButtons.addClearButton(this::clearForm);

        // Main layout
        VBox mainContent = new VBox();
        mainContent.setSpacing(10);
        mainContent.setPadding(new Insets(15));
        mainContent.getChildren().addAll(titleLabel, formGrid, paymentSection, chequeSection, actionButtons);

        this.setCenter(mainContent);
    }

    private GridPane createFormGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(20);
        grid.setVgap(15);
        grid.setPadding(new Insets(10));
        grid.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 5;");

        // Row 1
        voucherNoField = new FormField("Voucher No", true);
        voucherNoField.setEditable(false);
        voucherNoField.setText("EXP-" + System.currentTimeMillis() % 10000);

        dateField = new DateField("Date", true);

        grid.add(voucherNoField, 0, 0);
        grid.add(dateField, 1, 0);

        // Row 2
        descriptionField = new FormField("Description", true);
        grid.add(descriptionField, 0, 1);
        GridPane.setColumnSpan(descriptionField, 2);

        // Row 3
        expenseCategoryField = new SelectField("Expense Category", true);
        expenseCategoryField.setItems("Office Supplies", "Travel", "Maintenance", "Utilities", "Other");

        grid.add(expenseCategoryField, 0, 2);

        return grid;
    }

    private VBox createPaymentSection() {
        VBox section = new VBox();
        section.setSpacing(10);
        section.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 5;");
        section.setPadding(new Insets(10));

        Label paymentTitle = new Label("Payment Details");
        paymentTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 12;");

        GridPane grid = new GridPane();
        grid.setHgap(20);
        grid.setVgap(10);

        cashAmountField = new FormField("Cash Amount");
        chequeAmountField = new FormField("Cheque Amount");

        grid.add(cashAmountField, 0, 0);
        grid.add(chequeAmountField, 1, 0);

        totalAmountLabel = new Label("Total Amount: Rs. 0");
        totalAmountLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #28a745; -fx-font-size: 12;");
        grid.add(totalAmountLabel, 0, 1);
        GridPane.setColumnSpan(totalAmountLabel, 2);

        section.getChildren().addAll(paymentTitle, grid);

        return section;
    }

    private VBox createChequeSection() {
        VBox section = new VBox();
        section.setSpacing(10);
        section.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 5;");
        section.setPadding(new Insets(10));

        Label chequeTitle = new Label("Cheque Details");
        chequeTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 12;");

        chequeTable = new DataTable();
        chequeTable.addColumn("Cheque Number", 150);
        chequeTable.addColumn("Amount", 120);
        chequeTable.addColumn("Bank", 150);
        chequeTable.addColumn("Date", 100);

        // Add sample data
        chequeTable.addRow("CHQ-001", "5000", "ABC Bank", "2026-05-10");

        section.getChildren().addAll(chequeTitle, chequeTable);
        VBox.setVgrow(chequeTable, Priority.ALWAYS);

        return section;
    }

    private void saveVoucher() {
        if (voucherNoField.validate() && dateField.validate() &&
                descriptionField.validate() && expenseCategoryField.validate()) {
            System.out.println("Expense Voucher saved!");
        }
    }

    private void clearForm() {
        voucherNoField.setText("EXP-" + System.currentTimeMillis() % 10000);
        dateField.clear();
        descriptionField.clear();
        expenseCategoryField.clear();
        cashAmountField.clear();
        chequeAmountField.clear();
        chequeTable.clearData();
        totalAmountLabel.setText("Total Amount: Rs. 0");
    }
}
