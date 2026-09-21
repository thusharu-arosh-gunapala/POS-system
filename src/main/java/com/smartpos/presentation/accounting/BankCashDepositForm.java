package com.smartpos.presentation.accounting;

import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import com.smartpos.presentation.components.*;

/**
 * Bank Cash Deposit Form
 * Purpose: Perform bank cash deposits
 */
public class BankCashDepositForm extends BorderPane {
    private FormField voucherNoField;
    private DateField dateField;
    private SelectField bankAccountField;
    private FormField descriptionField;
    private FormField cashAmountField;
    private ActionButtons actionButtons;

    public BankCashDepositForm() {
        this.setStyle("-fx-background-color: #f5f5f5;");

        // Header
        Label titleLabel = new Label("Bank Cash Deposit");
        titleLabel.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-padding: 15;");

        // Form section
        GridPane formGrid = createFormGrid();

        // Footer buttons
        actionButtons = new ActionButtons();
        actionButtons.addSaveButton(this::saveDeposit);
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
        voucherNoField = new FormField("Voucher No", true);
        voucherNoField.setEditable(false);
        voucherNoField.setText("BCD-" + System.currentTimeMillis() % 10000);

        dateField = new DateField("Date", true);

        grid.add(voucherNoField, 0, 0);
        grid.add(dateField, 1, 0);

        // Row 2
        bankAccountField = new SelectField("Bank Account", true);
        bankAccountField.setItems("HBL Account", "UBL Account", "MCB Account", "Faysal Account");

        grid.add(bankAccountField, 0, 1);
        GridPane.setColumnSpan(bankAccountField, 2);

        // Row 3
        descriptionField = new FormField("Description");
        descriptionField.setPromptText("Enter deposit description");
        grid.add(descriptionField, 0, 2);
        GridPane.setColumnSpan(descriptionField, 2);

        // Row 4
        cashAmountField = new FormField("Cash Amount", true);
        cashAmountField.setPromptText("Enter deposit amount");
        grid.add(cashAmountField, 0, 3);
        GridPane.setColumnSpan(cashAmountField, 2);

        return grid;
    }

    private void saveDeposit() {
        if (voucherNoField.validate() && dateField.validate() &&
                bankAccountField.validate() && cashAmountField.validate()) {
            // Validate amount > 0
            try {
                double amount = Double.parseDouble(cashAmountField.getText());
                if (amount <= 0) {
                    System.out.println("Amount must be greater than zero!");
                    return;
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid amount format!");
                return;
            }
            System.out.println("Bank Cash Deposit saved!");
        }
    }

    private void clearForm() {
        voucherNoField.setText("BCD-" + System.currentTimeMillis() % 10000);
        dateField.clear();
        bankAccountField.clear();
        descriptionField.clear();
        cashAmountField.clear();
    }
}
