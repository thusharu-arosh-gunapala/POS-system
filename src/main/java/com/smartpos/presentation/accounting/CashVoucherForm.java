package com.smartpos.presentation.accounting;

import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import com.smartpos.presentation.components.*;

/**
 * Cash Voucher Form
 * Purpose: Perform cash payments
 */
public class CashVoucherForm extends BorderPane {
    private FormField voucherNoField;
    private DateField dateField;
    private FormField descriptionField;
    private SelectField accountField;
    private FormField accountBalanceField;
    private FormField amountField;
    private DataTable paymentTable;
    private Label totalAmountLabel;
    private ActionButtons actionButtons;

    public CashVoucherForm() {
        this.setStyle("-fx-background-color: #f5f5f5;");

        // Header
        Label titleLabel = new Label("Cash Voucher");
        titleLabel.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-padding: 15;");

        // Top form section
        GridPane formGrid = createFormGrid();

        // Payment details section
        VBox paymentSection = createPaymentDetailsSection();

        // Payment table section
        VBox tableSection = createTableSection();

        // Footer buttons
        actionButtons = new ActionButtons();
        actionButtons.addCustomButton("Add Line", "#17a2b8", this::addPaymentLine);
        actionButtons.addSaveButton(this::saveVoucher);
        actionButtons.addClearButton(this::clearForm);

        // Main layout
        VBox mainContent = new VBox();
        mainContent.setSpacing(10);
        mainContent.setPadding(new Insets(15));
        mainContent.getChildren().addAll(titleLabel, formGrid, paymentSection, tableSection, actionButtons);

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
        voucherNoField.setText("CV-" + System.currentTimeMillis() % 10000);

        dateField = new DateField("Date", true);

        grid.add(voucherNoField, 0, 0);
        grid.add(dateField, 1, 0);

        // Row 2
        descriptionField = new FormField("Description", true);
        grid.add(descriptionField, 0, 1);
        GridPane.setColumnSpan(descriptionField, 2);

        return grid;
    }

    private VBox createPaymentDetailsSection() {
        VBox section = new VBox();
        section.setSpacing(10);
        section.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 5;");
        section.setPadding(new Insets(10));

        Label paymentTitle = new Label("Payment Details");
        paymentTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 12;");

        GridPane grid = new GridPane();
        grid.setHgap(20);
        grid.setVgap(10);

        accountField = new SelectField("A/C Code", true);
        accountField.setItems("ACC001", "ACC002", "ACC003", "ACC004");

        accountBalanceField = new FormField("Account Name");
        accountBalanceField.setEditable(false);

        amountField = new FormField("Amount", true);

        grid.add(accountField, 0, 0);
        grid.add(accountBalanceField, 1, 0);
        grid.add(amountField, 2, 0);

        section.getChildren().addAll(paymentTitle, grid);

        return section;
    }

    private VBox createTableSection() {
        VBox section = new VBox();
        section.setSpacing(10);
        section.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 5;");
        section.setPadding(new Insets(10));

        Label tableTitle = new Label("Payment Lines");
        tableTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 12;");

        paymentTable = new DataTable();
        paymentTable.addColumn("A/C Code", 120);
        paymentTable.addColumn("Account Name", 200);
        paymentTable.addColumn("Amount", 120);

        // Add sample data
        paymentTable.addRow("ACC001", "Bank Account", "10000");

        totalAmountLabel = new Label("Total Amount: Rs. 10,000");
        totalAmountLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #28a745; -fx-font-size: 12;");

        section.getChildren().addAll(tableTitle, paymentTable, totalAmountLabel);
        VBox.setVgrow(paymentTable, Priority.ALWAYS);

        return section;
    }

    private void addPaymentLine() {
        if (accountField.validate() && amountField.validate()) {
            String account = accountField.getValue();
            String amount = amountField.getText();
            paymentTable.addRow(account, "Account", amount);
            amountField.clear();
            accountField.clear();
        }
    }

    private void saveVoucher() {
        if (voucherNoField.validate() && dateField.validate() && descriptionField.validate()) {
            System.out.println("Cash Voucher saved!");
        }
    }

    private void clearForm() {
        voucherNoField.setText("CV-" + System.currentTimeMillis() % 10000);
        dateField.clear();
        descriptionField.clear();
        accountField.clear();
        accountBalanceField.clear();
        amountField.clear();
        paymentTable.clearData();
        totalAmountLabel.setText("Total Amount: Rs. 0");
    }
}
