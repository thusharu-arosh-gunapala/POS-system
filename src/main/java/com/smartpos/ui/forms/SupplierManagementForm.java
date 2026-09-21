package com.smartpos.ui.forms;

import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import com.smartpos.model.Supplier;
import com.smartpos.dao.SupplierDAO;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Supplier Management Form
 * UI for managing suppliers with validation and search functionality
 */
public class SupplierManagementForm {

    private Stage stage;
    private SupplierDAO supplierDAO;
    private TableView<Supplier> supplierTable;
    private TextField supplierNameField, contactPersonField, phoneField, emailField, companyNameField, addressField;
    private ComboBox<String> supplierTypeCombo, statusCombo;
    private TextField searchField;
    private Supplier selectedSupplier = null;

    private static final String BUTTON_STYLE = "-fx-font-size: 12px; -fx-padding: 8px 15px; -fx-cursor: hand;";
    private static final String ADD_BUTTON_STYLE = BUTTON_STYLE
            + "-fx-background-color: #4CAF50; -fx-text-fill: white;";
    private static final String UPDATE_BUTTON_STYLE = BUTTON_STYLE
            + "-fx-background-color: #2196F3; -fx-text-fill: white;";
    private static final String DELETE_BUTTON_STYLE = BUTTON_STYLE
            + "-fx-background-color: #f44336; -fx-text-fill: white;";

    public SupplierManagementForm() {
        this.supplierDAO = new SupplierDAO();
    }

    public void show(Stage parentStage) {
        this.stage = parentStage;

        BorderPane root = new BorderPane();

        // Title
        VBox titleBox = createTitleBox();
        root.setTop(titleBox);

        // Main content
        HBox mainContent = createMainContent();
        root.setCenter(mainContent);

        Scene scene = new Scene(root, 1200, 750);
        stage.setTitle("Supplier Management");
        stage.setScene(scene);
        stage.show();

        loadSupplierTable();
    }

    private VBox createTitleBox() {
        VBox vbox = new VBox();
        vbox.setStyle("-fx-background-color: #2C3E50; -fx-padding: 15;");
        Label title = new Label("Supplier Management");
        title.setStyle("-fx-font-size: 24px; -fx-text-fill: white; -fx-font-weight: bold;");
        vbox.getChildren().add(title);
        return vbox;
    }

    private HBox createMainContent() {
        HBox mainContent = new HBox(15);
        mainContent.setPadding(new Insets(15));

        VBox formSection = createFormSection();
        formSection.setPrefWidth(400);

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

        // Supplier Name
        fieldBox.getChildren().addAll(
                createLabel("Supplier Name *"),
                supplierNameField = createTextField("Enter supplier name"),
                createLabel("Contact Person"),
                contactPersonField = createTextField("Enter contact person name"));

        // Phone & Email
        HBox phoneEmailBox = new HBox(10);
        VBox phoneBox = new VBox(5);
        phoneBox.getChildren().addAll(
                createLabel("Phone *"),
                phoneField = createTextField("Enter phone number"));
        VBox emailBox = new VBox(5);
        emailBox.getChildren().addAll(
                createLabel("Email"),
                emailField = createTextField("Enter email address"));
        phoneEmailBox.getChildren().addAll(phoneBox, emailBox);
        HBox.setHgrow(phoneBox, Priority.ALWAYS);
        HBox.setHgrow(emailBox, Priority.ALWAYS);
        fieldBox.getChildren().add(phoneEmailBox);

        // Address
        fieldBox.getChildren().addAll(
                createLabel("Address"),
                addressField = createTextField("Enter address"));

        // Company Name
        fieldBox.getChildren().addAll(
                createLabel("Company Name"),
                companyNameField = createTextField("Enter company name"));

        // Supplier Type & Status
        HBox typeStatusBox = new HBox(10);
        VBox typeBox = new VBox(5);
        typeBox.getChildren().addAll(
                createLabel("Supplier Type *"),
                supplierTypeCombo = createComboBox("Product Supplier", "Ingredient Supplier", "Both"));
        VBox statusBox = new VBox(5);
        statusBox.getChildren().addAll(
                createLabel("Status *"),
                statusCombo = createComboBox("Active", "Inactive"));
        typeStatusBox.getChildren().addAll(typeBox, statusBox);
        HBox.setHgrow(typeBox, Priority.ALWAYS);
        HBox.setHgrow(statusBox, Priority.ALWAYS);
        fieldBox.getChildren().add(typeStatusBox);

        // Search section
        fieldBox.getChildren().addAll(
                new Separator(),
                createLabel("Search Supplier"),
                searchField = createTextField("Search by name, phone, or company..."));

        Button searchBtn = new Button("🔍 Search");
        searchBtn.setStyle(BUTTON_STYLE + "-fx-background-color: #FF9800; -fx-text-fill: white;");
        searchBtn.setPrefWidth(Double.MAX_VALUE);
        searchBtn.setOnAction(e -> searchSupplier());
        fieldBox.getChildren().add(searchBtn);

        // Buttons
        fieldBox.getChildren().add(new Separator());

        HBox btnBox1 = new HBox(10);
        btnBox1.setPrefWidth(Double.MAX_VALUE);
        Button addBtn = new Button("➕ Add");
        addBtn.setStyle(ADD_BUTTON_STYLE);
        addBtn.setPrefWidth(Double.MAX_VALUE);
        addBtn.setOnAction(e -> addSupplier());
        Button updateBtn = new Button("✏️ Update");
        updateBtn.setStyle(UPDATE_BUTTON_STYLE);
        updateBtn.setPrefWidth(Double.MAX_VALUE);
        updateBtn.setOnAction(e -> updateSupplier());
        btnBox1.getChildren().addAll(addBtn, updateBtn);

        HBox btnBox2 = new HBox(10);
        btnBox2.setPrefWidth(Double.MAX_VALUE);
        Button deleteBtn = new Button("🗑️ Delete");
        deleteBtn.setStyle(DELETE_BUTTON_STYLE);
        deleteBtn.setPrefWidth(Double.MAX_VALUE);
        deleteBtn.setOnAction(e -> deleteSupplier());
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

        Label tableLabel = new Label("Supplier List");
        tableLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");

        supplierTable = new TableView<>();
        supplierTable.setStyle("-fx-font-size: 10px;");

        TableColumn<Supplier, Integer> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getSupplierId()));
        idCol.setPrefWidth(40);

        TableColumn<Supplier, String> nameCol = new TableColumn<>("Supplier Name");
        nameCol.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getSupplierName()));
        nameCol.setPrefWidth(120);

        TableColumn<Supplier, String> contactCol = new TableColumn<>("Contact Person");
        contactCol.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getContactPerson()));
        contactCol.setPrefWidth(100);

        TableColumn<Supplier, String> phoneCol = new TableColumn<>("Phone");
        phoneCol.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getPhone()));
        phoneCol.setPrefWidth(90);

        TableColumn<Supplier, String> emailCol = new TableColumn<>("Email");
        emailCol.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getEmail()));
        emailCol.setPrefWidth(120);

        TableColumn<Supplier, String> typeCol = new TableColumn<>("Type");
        typeCol.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getSupplierType()));
        typeCol.setPrefWidth(80);

        TableColumn<Supplier, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getStatus()));
        statusCol.setPrefWidth(70);

        supplierTable.getColumns().addAll(idCol, nameCol, contactCol, phoneCol, emailCol, typeCol, statusCol);

        supplierTable.setRowFactory(tv -> {
            TableRow<Supplier> row = new TableRow<Supplier>() {
                @Override
                protected void updateItem(Supplier item, boolean empty) {
                    super.updateItem(item, empty);
                }
            };
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 1 && !row.isEmpty()) {
                    selectedSupplier = row.getItem();
                    populateFormFields(selectedSupplier);
                }
            });
            return row;
        });

        tableBox.getChildren().addAll(tableLabel, supplierTable);
        VBox.setVgrow(supplierTable, Priority.ALWAYS);

        return tableBox;
    }

    private void loadSupplierTable() {
        try {
            List<Supplier> suppliers = supplierDAO.getAllSuppliers();
            supplierTable.getItems().clear();
            supplierTable.getItems().addAll(suppliers);
        } catch (Exception ex) {
            showError("Error loading suppliers: " + ex.getMessage());
        }
    }

    private void addSupplier() {
        if (!validateForm())
            return;

        String phone = phoneField.getText().trim();
        String email = emailField.getText().trim();

        if (!phone.isEmpty() && supplierDAO.isPhoneExists(phone)) {
            showError("Phone number already exists!");
            return;
        }

        if (!email.isEmpty() && !isValidEmail(email)) {
            showError("Invalid email format!");
            return;
        }

        if (!email.isEmpty() && supplierDAO.isEmailExists(email)) {
            showError("Email already exists!");
            return;
        }

        Supplier supplier = new Supplier(
                supplierNameField.getText().trim(),
                contactPersonField.getText().trim(),
                phone,
                email,
                addressField.getText().trim(),
                companyNameField.getText().trim(),
                supplierTypeCombo.getValue(),
                statusCombo.getValue());

        if (supplierDAO.addSupplier(supplier)) {
            showSuccess("Supplier added successfully!");
            clearForm();
            loadSupplierTable();
        } else {
            showError("Failed to add supplier!");
        }
    }

    private void updateSupplier() {
        if (selectedSupplier == null) {
            showError("Please select a supplier to update!");
            return;
        }

        if (!validateForm())
            return;

        selectedSupplier.setSupplierName(supplierNameField.getText().trim());
        selectedSupplier.setContactPerson(contactPersonField.getText().trim());
        selectedSupplier.setPhone(phoneField.getText().trim());
        selectedSupplier.setEmail(emailField.getText().trim());
        selectedSupplier.setAddress(addressField.getText().trim());
        selectedSupplier.setCompanyName(companyNameField.getText().trim());
        selectedSupplier.setSupplierType(supplierTypeCombo.getValue());
        selectedSupplier.setStatus(statusCombo.getValue());

        if (supplierDAO.updateSupplier(selectedSupplier)) {
            showSuccess("Supplier updated successfully!");
            clearForm();
            loadSupplierTable();
            selectedSupplier = null;
        } else {
            showError("Failed to update supplier!");
        }
    }

    private void deleteSupplier() {
        if (selectedSupplier == null) {
            showError("Please select a supplier to delete!");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirm Delete");
        alert.setContentText("Are you sure you want to delete this supplier?");

        if (alert.showAndWait().get() == ButtonType.OK) {
            if (supplierDAO.deleteSupplier(selectedSupplier.getSupplierId())) {
                showSuccess("Supplier deleted successfully!");
                clearForm();
                loadSupplierTable();
                selectedSupplier = null;
            } else {
                showError("Failed to delete supplier!");
            }
        }
    }

    private void searchSupplier() {
        String searchTerm = searchField.getText().trim();

        if (searchTerm.isEmpty()) {
            loadSupplierTable();
            return;
        }

        try {
            List<Supplier> results = supplierDAO.searchSupplier(searchTerm);
            supplierTable.getItems().clear();
            supplierTable.getItems().addAll(results);
        } catch (Exception ex) {
            showError("Error searching suppliers: " + ex.getMessage());
        }
    }

    private void populateFormFields(Supplier supplier) {
        supplierNameField.setText(supplier.getSupplierName());
        contactPersonField.setText(supplier.getContactPerson() != null ? supplier.getContactPerson() : "");
        phoneField.setText(supplier.getPhone() != null ? supplier.getPhone() : "");
        emailField.setText(supplier.getEmail() != null ? supplier.getEmail() : "");
        addressField.setText(supplier.getAddress() != null ? supplier.getAddress() : "");
        companyNameField.setText(supplier.getCompanyName() != null ? supplier.getCompanyName() : "");
        supplierTypeCombo.setValue(supplier.getSupplierType());
        statusCombo.setValue(supplier.getStatus());
    }

    private void clearForm() {
        supplierNameField.clear();
        contactPersonField.clear();
        phoneField.clear();
        emailField.clear();
        addressField.clear();
        companyNameField.clear();
        supplierTypeCombo.setValue("Product Supplier");
        statusCombo.setValue("Active");
        searchField.clear();
        selectedSupplier = null;
    }

    private boolean validateForm() {
        if (supplierNameField.getText().trim().isEmpty()) {
            showError("Supplier name is required!");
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

        return true;
    }

    private boolean isValidPhone(String phone) {
        return phone.matches("\\d{10}");
    }

    private boolean isValidEmail(String email) {
        String emailPattern = "^[A-Za-z0-9+_.-]+@(.+)$";
        return Pattern.compile(emailPattern).matcher(email).matches();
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
