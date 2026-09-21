package com.smartpos.ui.forms;

import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import com.smartpos.model.Customer;
import com.smartpos.dao.CustomerDAO;
import java.util.List;
import java.util.regex.Pattern;
import java.math.BigDecimal;

/**
 * Customer Management Form
 * UI for managing customers with credit tracking
 */
public class CustomerManagementForm {

    private Stage stage;
    private CustomerDAO customerDAO;
    private TableView<Customer> customerTable;
    private TextField customerNameField, phoneField, emailField, addressField;
    private TextField creditLimitField, outstandingBalanceField;
    private ComboBox<String> customerTypeCombo, statusCombo;
    private TextField searchField;
    private Customer selectedCustomer = null;

    private static final String BUTTON_STYLE = "-fx-font-size: 12px; -fx-padding: 8px 15px; -fx-cursor: hand;";
    private static final String ADD_BUTTON_STYLE = BUTTON_STYLE
            + "-fx-background-color: #4CAF50; -fx-text-fill: white;";
    private static final String UPDATE_BUTTON_STYLE = BUTTON_STYLE
            + "-fx-background-color: #2196F3; -fx-text-fill: white;";
    private static final String DELETE_BUTTON_STYLE = BUTTON_STYLE
            + "-fx-background-color: #f44336; -fx-text-fill: white;";

    public CustomerManagementForm() {
        this.customerDAO = new CustomerDAO();
    }

    public void show(Stage parentStage) {
        this.stage = parentStage;

        BorderPane root = new BorderPane();

        VBox titleBox = createTitleBox();
        root.setTop(titleBox);

        HBox mainContent = createMainContent();
        root.setCenter(mainContent);

        Scene scene = new Scene(root, 1150, 700);
        stage.setTitle("Customer Management");
        stage.setScene(scene);
        stage.show();

        loadCustomerTable();
    }

    private VBox createTitleBox() {
        VBox vbox = new VBox();
        vbox.setStyle("-fx-background-color: #2C3E50; -fx-padding: 15;");
        Label title = new Label("Customer Management");
        title.setStyle("-fx-font-size: 24px; -fx-text-fill: white; -fx-font-weight: bold;");
        vbox.getChildren().add(title);
        return vbox;
    }

    private HBox createMainContent() {
        HBox mainContent = new HBox(15);
        mainContent.setPadding(new Insets(15));

        VBox formSection = createFormSection();
        formSection.setPrefWidth(380);

        VBox tableSection = createTableSection();
        HBox.setHgrow(tableSection, Priority.ALWAYS);

        mainContent.getChildren().addAll(formSection, tableSection);

        return mainContent;
    }

    private VBox createFormSection() {
        VBox formBox = new VBox(10);
        formBox.setStyle("-fx-border-color: #BDC3C7; -fx-border-radius: 5; -fx-padding: 15;");

        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);

        VBox fieldBox = new VBox(10);
        fieldBox.setPadding(new Insets(5));

        // Customer Name
        fieldBox.getChildren().addAll(
                createLabel("Customer Name *"),
                customerNameField = createTextField("Enter customer name"));

        // Phone & Email
        HBox phoneEmailBox = new HBox(10);
        VBox phoneBox = new VBox(5);
        phoneBox.getChildren().addAll(
                createLabel("Phone *"),
                phoneField = createTextField("10 digit phone"));
        VBox emailBox = new VBox(5);
        emailBox.getChildren().addAll(
                createLabel("Email"),
                emailField = createTextField("Enter email"));
        phoneEmailBox.getChildren().addAll(phoneBox, emailBox);
        HBox.setHgrow(phoneBox, Priority.ALWAYS);
        HBox.setHgrow(emailBox, Priority.ALWAYS);
        fieldBox.getChildren().add(phoneEmailBox);

        // Address
        fieldBox.getChildren().addAll(
                createLabel("Address"),
                addressField = createTextField("Enter address"));

        // Customer Type & Status
        HBox typeStatusBox = new HBox(10);
        VBox typeBox = new VBox(5);
        typeBox.getChildren().addAll(
                createLabel("Customer Type *"),
                customerTypeCombo = createComboBox("Retail", "Wholesale", "Shop"));
        VBox statusBox = new VBox(5);
        statusBox.getChildren().addAll(
                createLabel("Status *"),
                statusCombo = createComboBox("Active", "Inactive"));
        typeStatusBox.getChildren().addAll(typeBox, statusBox);
        HBox.setHgrow(typeBox, Priority.ALWAYS);
        HBox.setHgrow(statusBox, Priority.ALWAYS);
        fieldBox.getChildren().add(typeStatusBox);

        // Credit Limit & Outstanding Balance
        HBox creditBox = new HBox(10);
        VBox creditLimitBox = new VBox(5);
        creditLimitBox.getChildren().addAll(
                createLabel("Credit Limit"),
                creditLimitField = createTextField("0.00"));
        VBox balanceBox = new VBox(5);
        balanceBox.getChildren().addAll(
                createLabel("Outstanding Balance"),
                outstandingBalanceField = createTextField("0.00"));
        creditBox.getChildren().addAll(creditLimitBox, balanceBox);
        HBox.setHgrow(creditLimitBox, Priority.ALWAYS);
        HBox.setHgrow(balanceBox, Priority.ALWAYS);
        fieldBox.getChildren().add(creditBox);

        // Available Credit Display
        Label availableCreditLabel = new Label();
        availableCreditLabel.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #2196F3;");
        fieldBox.getChildren().add(availableCreditLabel);

        // Update credit display when values change
        creditLimitField.textProperty().addListener((obs, old, neu) -> updateAvailableCredit(availableCreditLabel));
        outstandingBalanceField.textProperty()
                .addListener((obs, old, neu) -> updateAvailableCredit(availableCreditLabel));

        // Search section
        fieldBox.getChildren().addAll(
                new Separator(),
                createLabel("Search Customer"),
                searchField = createTextField("Search by name, phone, or ID..."));

        Button searchBtn = new Button("🔍 Search");
        searchBtn.setStyle(BUTTON_STYLE + "-fx-background-color: #FF9800; -fx-text-fill: white;");
        searchBtn.setPrefWidth(Double.MAX_VALUE);
        searchBtn.setOnAction(e -> searchCustomer());
        fieldBox.getChildren().add(searchBtn);

        // Buttons
        fieldBox.getChildren().add(new Separator());

        HBox btnBox1 = new HBox(10);
        btnBox1.setPrefWidth(Double.MAX_VALUE);
        Button addBtn = new Button("➕ Add");
        addBtn.setStyle(ADD_BUTTON_STYLE);
        addBtn.setPrefWidth(Double.MAX_VALUE);
        addBtn.setOnAction(e -> addCustomer());
        Button updateBtn = new Button("✏️ Update");
        updateBtn.setStyle(UPDATE_BUTTON_STYLE);
        updateBtn.setPrefWidth(Double.MAX_VALUE);
        updateBtn.setOnAction(e -> updateCustomer());
        btnBox1.getChildren().addAll(addBtn, updateBtn);

        HBox btnBox2 = new HBox(10);
        btnBox2.setPrefWidth(Double.MAX_VALUE);
        Button deleteBtn = new Button("🗑️ Delete");
        deleteBtn.setStyle(DELETE_BUTTON_STYLE);
        deleteBtn.setPrefWidth(Double.MAX_VALUE);
        deleteBtn.setOnAction(e -> deleteCustomer());
        Button clearBtn = new Button("🔄 Clear");
        clearBtn.setStyle(BUTTON_STYLE + "-fx-background-color: #9E9E9E; -fx-text-fill: white;");
        clearBtn.setPrefWidth(Double.MAX_VALUE);
        clearBtn.setOnAction(e -> clearForm());
        btnBox2.getChildren().addAll(deleteBtn, clearBtn);

        fieldBox.getChildren().addAll(btnBox1, btnBox2);

        scrollPane.setContent(fieldBox);
        formBox.getChildren().add(scrollPane);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        return formBox;
    }

    private VBox createTableSection() {
        VBox tableBox = new VBox(10);
        tableBox.setStyle("-fx-border-color: #BDC3C7; -fx-border-radius: 5; -fx-padding: 15;");

        Label tableLabel = new Label("Customer List");
        tableLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");

        customerTable = new TableView<>();
        customerTable.setStyle("-fx-font-size: 10px;");

        TableColumn<Customer, Integer> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getCustomerId()));
        idCol.setPrefWidth(40);

        TableColumn<Customer, String> nameCol = new TableColumn<>("Customer Name");
        nameCol.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getCustomerName()));
        nameCol.setPrefWidth(130);

        TableColumn<Customer, String> phoneCol = new TableColumn<>("Phone");
        phoneCol.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getPhone()));
        phoneCol.setPrefWidth(100);

        TableColumn<Customer, String> emailCol = new TableColumn<>("Email");
        emailCol.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getEmail()));
        emailCol.setPrefWidth(130);

        TableColumn<Customer, String> typeCol = new TableColumn<>("Type");
        typeCol.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getCustomerType()));
        typeCol.setPrefWidth(70);

        TableColumn<Customer, BigDecimal> creditCol = new TableColumn<>("Credit Limit");
        creditCol.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getCreditLimit()));
        creditCol.setPrefWidth(100);

        TableColumn<Customer, BigDecimal> balanceCol = new TableColumn<>("Outstanding");
        balanceCol.setCellValueFactory(cellData -> new javafx.beans.property.SimpleObjectProperty<>(
                cellData.getValue().getOutstandingBalance()));
        balanceCol.setPrefWidth(100);

        TableColumn<Customer, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getStatus()));
        statusCol.setPrefWidth(70);

        customerTable.getColumns().addAll(idCol, nameCol, phoneCol, emailCol, typeCol, creditCol, balanceCol,
                statusCol);

        customerTable.setRowFactory(tv -> {
            TableRow<Customer> row = new TableRow<Customer>() {
                @Override
                protected void updateItem(Customer item, boolean empty) {
                    super.updateItem(item, empty);
                }
            };
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 1 && !row.isEmpty()) {
                    selectedCustomer = row.getItem();
                    populateFormFields(selectedCustomer);
                }
            });
            return row;
        });

        tableBox.getChildren().addAll(tableLabel, customerTable);
        VBox.setVgrow(customerTable, Priority.ALWAYS);

        return tableBox;
    }

    private void loadCustomerTable() {
        try {
            List<Customer> customers = customerDAO.getAllCustomers();
            customerTable.getItems().clear();
            customerTable.getItems().addAll(customers);
        } catch (Exception ex) {
            showError("Error loading customers: " + ex.getMessage());
        }
    }

    private void addCustomer() {
        if (!validateForm())
            return;

        String phone = phoneField.getText().trim();
        String email = emailField.getText().trim();

        if (customerDAO.isPhoneExists(phone)) {
            showError("Phone number already exists!");
            return;
        }

        if (!email.isEmpty() && !isValidEmail(email)) {
            showError("Invalid email format!");
            return;
        }

        if (!email.isEmpty() && customerDAO.isEmailExists(email)) {
            showError("Email already exists!");
            return;
        }

        BigDecimal creditLimit = new BigDecimal(
                creditLimitField.getText().trim().isEmpty() ? "0" : creditLimitField.getText().trim());
        BigDecimal outstandingBalance = new BigDecimal(
                outstandingBalanceField.getText().trim().isEmpty() ? "0" : outstandingBalanceField.getText().trim());

        Customer customer = new Customer(
                customerNameField.getText().trim(),
                phone,
                email,
                addressField.getText().trim(),
                customerTypeCombo.getValue(),
                creditLimit,
                outstandingBalance,
                statusCombo.getValue());

        if (customerDAO.addCustomer(customer)) {
            showSuccess("Customer added successfully!");
            clearForm();
            loadCustomerTable();
        } else {
            showError("Failed to add customer!");
        }
    }

    private void updateCustomer() {
        if (selectedCustomer == null) {
            showError("Please select a customer to update!");
            return;
        }

        if (!validateForm())
            return;

        selectedCustomer.setCustomerName(customerNameField.getText().trim());
        selectedCustomer.setPhone(phoneField.getText().trim());
        selectedCustomer.setEmail(emailField.getText().trim());
        selectedCustomer.setAddress(addressField.getText().trim());
        selectedCustomer.setCustomerType(customerTypeCombo.getValue());
        selectedCustomer.setCreditLimit(
                new BigDecimal(creditLimitField.getText().trim().isEmpty() ? "0" : creditLimitField.getText().trim()));
        selectedCustomer.setOutstandingBalance(new BigDecimal(
                outstandingBalanceField.getText().trim().isEmpty() ? "0" : outstandingBalanceField.getText().trim()));
        selectedCustomer.setStatus(statusCombo.getValue());

        if (customerDAO.updateCustomer(selectedCustomer)) {
            showSuccess("Customer updated successfully!");
            clearForm();
            loadCustomerTable();
            selectedCustomer = null;
        } else {
            showError("Failed to update customer!");
        }
    }

    private void deleteCustomer() {
        if (selectedCustomer == null) {
            showError("Please select a customer to delete!");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirm Delete");
        alert.setContentText("Are you sure you want to delete this customer?");

        if (alert.showAndWait().get() == ButtonType.OK) {
            if (customerDAO.deleteCustomer(selectedCustomer.getCustomerId())) {
                showSuccess("Customer deleted successfully!");
                clearForm();
                loadCustomerTable();
                selectedCustomer = null;
            } else {
                showError("Failed to delete customer!");
            }
        }
    }

    private void searchCustomer() {
        String searchTerm = searchField.getText().trim();

        if (searchTerm.isEmpty()) {
            loadCustomerTable();
            return;
        }

        try {
            List<Customer> results = customerDAO.searchCustomer(searchTerm);
            customerTable.getItems().clear();
            customerTable.getItems().addAll(results);
        } catch (Exception ex) {
            showError("Error searching customers: " + ex.getMessage());
        }
    }

    private void populateFormFields(Customer customer) {
        customerNameField.setText(customer.getCustomerName());
        phoneField.setText(customer.getPhone() != null ? customer.getPhone() : "");
        emailField.setText(customer.getEmail() != null ? customer.getEmail() : "");
        addressField.setText(customer.getAddress() != null ? customer.getAddress() : "");
        customerTypeCombo.setValue(customer.getCustomerType());
        creditLimitField.setText(customer.getCreditLimit().toString());
        outstandingBalanceField.setText(customer.getOutstandingBalance().toString());
        statusCombo.setValue(customer.getStatus());
    }

    private void clearForm() {
        customerNameField.clear();
        phoneField.clear();
        emailField.clear();
        addressField.clear();
        customerTypeCombo.setValue("Retail");
        creditLimitField.setText("0.00");
        outstandingBalanceField.setText("0.00");
        statusCombo.setValue("Active");
        searchField.clear();
        selectedCustomer = null;
    }

    private boolean validateForm() {
        if (customerNameField.getText().trim().isEmpty()) {
            showError("Customer name is required!");
            return false;
        }

        if (phoneField.getText().trim().isEmpty()) {
            showError("Phone number is required!");
            return false;
        }

        if (!isValidPhone(phoneField.getText().trim())) {
            showError("Invalid phone format! (Use 10 digits)");
            return false;
        }

        try {
            new BigDecimal(creditLimitField.getText().trim().isEmpty() ? "0" : creditLimitField.getText().trim());
            new BigDecimal(outstandingBalanceField.getText().trim().isEmpty() ? "0"
                    : outstandingBalanceField.getText().trim());
        } catch (NumberFormatException ex) {
            showError("Credit fields must be valid numbers!");
            return false;
        }

        return true;
    }

    private boolean isValidPhone(String phone) {
        return phone.matches("\\d{10}");
    }

    private boolean isValidEmail(String email) {
        String emailPattern = "^[A-Za-z0-9+_.-]+@(.+)$";
        return Pattern.compile(emailPattern).matcher(email).matches();
    }

    private void updateAvailableCredit(Label label) {
        try {
            BigDecimal limit = new BigDecimal(
                    creditLimitField.getText().trim().isEmpty() ? "0" : creditLimitField.getText().trim());
            BigDecimal balance = new BigDecimal(outstandingBalanceField.getText().trim().isEmpty() ? "0"
                    : outstandingBalanceField.getText().trim());
            BigDecimal available = limit.subtract(balance);
            label.setText("Available Credit: " + available.setScale(2, java.math.RoundingMode.HALF_UP));
        } catch (NumberFormatException ex) {
            label.setText("Available Credit: 0.00");
        }
    }

    private Label createLabel(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: 11px; -fx-font-weight: bold;");
        return label;
    }

    private TextField createTextField(String prompt) {
        TextField tf = new TextField();
        tf.setPromptText(prompt);
        return tf;
    }

    private ComboBox<String> createComboBox(String... items) {
        ComboBox<String> cb = new ComboBox<>();
        cb.getItems().addAll(items);
        cb.setValue(items[0]);
        cb.setPrefWidth(Double.MAX_VALUE);
        return cb;
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showSuccess(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Success");
        alert.setContentText(message);
        alert.showAndWait();
    }
}
