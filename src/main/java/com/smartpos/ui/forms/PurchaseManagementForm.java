package com.smartpos.ui.forms;

import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.concurrent.Task;
import javafx.application.Platform;
import com.smartpos.model.*;
import com.smartpos.dao.*;
import java.util.List;
import java.util.ArrayList;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.math.BigDecimal;

/**
 * Purchase Management Form
 * Complex multi-section form for complete purchase order workflow
 * Includes automatic stock updates when purchase is saved
 */
public class PurchaseManagementForm {

    private Stage stage;
    private PurchaseDAO purchaseDAO;
    private PurchaseItemDAO purchaseItemDAO;
    private ProductDAO productDAO;
    private SupplierDAO supplierDAO;
    private CategoryDAO categoryDAO;

    // Header section controls
    private ComboBox<Supplier> supplierCombo;
    private TextField invoiceNumberField, purchaseDateField;
    private ComboBox<String> paymentMethodField;

    // Add items section controls
    private ComboBox<Category> categoryCombo;
    private ComboBox<Product> productCombo;
    private TextField quantityField, buyingPriceField, sellingPriceField;

    // Items table
    private TableView<PurchaseItem> itemsTable;
    private List<PurchaseItem> currentItems = new ArrayList<>();

    // Payment summary controls
    private Label grandTotalLabel, balanceLabel;
    private TextField discountField, paidAmountField;
    private TextArea notesField;

    // DAOs for lookups
    private List<Supplier> supplierList;
    private List<Category> categoryList;
    private List<Product> productList;

    private static final String BUTTON_STYLE = "-fx-font-size: 12px; -fx-padding: 8px 15px; -fx-cursor: hand;";
    private static final String SAVE_BUTTON_STYLE = BUTTON_STYLE
            + "-fx-background-color: #4CAF50; -fx-text-fill: white;";
    private static final String DELETE_BUTTON_STYLE = BUTTON_STYLE
            + "-fx-background-color: #f44336; -fx-text-fill: white;";

    public PurchaseManagementForm() {
        this.purchaseDAO = new PurchaseDAO();
        this.purchaseItemDAO = new PurchaseItemDAO();
        this.productDAO = new ProductDAO();
        this.supplierDAO = new SupplierDAO();
        this.categoryDAO = new CategoryDAO();
    }

    public void show(Stage parentStage) {
        this.stage = parentStage;

        BorderPane root = new BorderPane();

        // Title
        VBox titleBox = createTitleBox();
        root.setTop(titleBox);

        // Main content
        VBox mainContent = createMainContent();
        root.setCenter(mainContent);

        // Buttons at bottom
        HBox bottomButtons = createBottomButtons();
        root.setBottom(bottomButtons);

        Scene scene = new Scene(root, 1180, 600);
        stage.setTitle("Purchase Management");
        stage.setScene(scene);
        stage.show();

        // Load data after stage is shown
        javafx.application.Platform.runLater(() -> {
            loadData();
        });
    }

    private VBox createTitleBox() {
        VBox vbox = new VBox();
        vbox.setStyle("-fx-background-color: #2C3E50; -fx-padding: 15;");
        Label title = new Label("Purchase Order Management");
        title.setStyle("-fx-font-size: 22px; -fx-text-fill: white; -fx-font-weight: bold;");
        vbox.getChildren().add(title);
        return vbox;
    }

    private VBox createMainContent() {
        VBox mainBox = new VBox(10);
        mainBox.setPadding(new Insets(15));

        // Section 1: Purchase Header
        TitledPane headerSection = createHeaderSection();

        // Section 2: Add Items
        TitledPane addItemsSection = createAddItemsSection();

        // Section 3: Items Table
        TitledPane itemsTableSection = createItemsTableSection();

        // Section 4: Payment Summary
        TitledPane paymentSection = createPaymentSection();

        Accordion accordion = new Accordion();
        accordion.getPanes().addAll(headerSection, addItemsSection, itemsTableSection, paymentSection);
        accordion.setExpandedPane(headerSection);

        mainBox.getChildren().add(accordion);
        VBox.setVgrow(accordion, Priority.ALWAYS);

        return mainBox;
    }

    private TitledPane createHeaderSection() {
        VBox vbox = new VBox(10);
        vbox.setPadding(new Insets(10));

        GridPane grid = new GridPane();
        grid.setHgap(15);
        grid.setVgap(10);

        // Supplier
        Label supplierLabel = createLabel("Supplier *");
        supplierCombo = new ComboBox<>();
        supplierCombo.setPrefWidth(Double.MAX_VALUE);
        supplierCombo.setPrefHeight(30);
        supplierCombo.setVisibleRowCount(8);
        supplierCombo.setStyle("-fx-font-size: 12px; -fx-padding: 5px; -fx-control-inner-background: #FFFFFF; -fx-text-fill: #000000;");
        supplierCombo.setCellFactory(lv -> new ListCell<Supplier>() {
            @Override
            protected void updateItem(Supplier item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item.getSupplierName() + " (" + item.getSupplierId() + ")");
                    setStyle("-fx-text-fill: #000000; -fx-padding: 5px; -fx-font-size: 11px;");
                    if (isSelected()) {
                        setStyle("-fx-text-fill: #FFFFFF; -fx-background-color: #2196F3; -fx-padding: 5px; -fx-font-size: 11px;");
                    }
                }
            }
        });
        supplierCombo.setButtonCell(new ListCell<Supplier>() {
            @Override
            protected void updateItem(Supplier item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item.getSupplierName());
                    setStyle("-fx-text-fill: #000000; -fx-padding: 5px; -fx-font-size: 12px;");
                }
            }
        });
        grid.add(supplierLabel, 0, 0);
        grid.add(supplierCombo, 1, 0);

        // Invoice Number
        Label invoiceLabel = createLabel("Invoice Number *");
        invoiceNumberField = new TextField();
        invoiceNumberField.setPromptText("Auto-generated");
        invoiceNumberField.setDisable(true);
        grid.add(invoiceLabel, 2, 0);
        grid.add(invoiceNumberField, 3, 0);

        // Purchase Date
        Label dateLabel = createLabel("Purchase Date *");
        purchaseDateField = new TextField();
        purchaseDateField.setText(LocalDate.now().toString());
        grid.add(dateLabel, 0, 1);
        grid.add(purchaseDateField, 1, 1);

        // Payment Method
        Label paymentLabel = createLabel("Payment Method *");
        paymentMethodField = new ComboBox<>();
        paymentMethodField.getItems().addAll("Cash", "Card", "Bank Transfer", "Credit");
        paymentMethodField.setValue("Cash");
        grid.add(paymentLabel, 2, 1);
        grid.add(paymentMethodField, 3, 1);

        ColumnConstraints col0 = new ColumnConstraints();
        col0.setPercentWidth(15);
        ColumnConstraints col1 = new ColumnConstraints();
        col1.setPercentWidth(35);
        ColumnConstraints col2 = new ColumnConstraints();
        col2.setPercentWidth(15);
        ColumnConstraints col3 = new ColumnConstraints();
        col3.setPercentWidth(35);
        grid.getColumnConstraints().addAll(col0, col1, col2, col3);

        vbox.getChildren().add(grid);

        return new TitledPane("Purchase Header", vbox);
    }

    private TitledPane createAddItemsSection() {
        VBox vbox = new VBox(10);
        vbox.setPadding(new Insets(10));

        GridPane grid = new GridPane();
        grid.setHgap(15);
        grid.setVgap(10);

        // Category
        Label categoryLabel = createLabel("Category *");
        categoryCombo = new ComboBox<>();
        categoryCombo.setPrefWidth(Double.MAX_VALUE);
        categoryCombo.setPrefHeight(30);
        categoryCombo.setVisibleRowCount(8);
        categoryCombo.setStyle("-fx-font-size: 12px; -fx-padding: 5px; -fx-control-inner-background: #FFFFFF; -fx-text-fill: #000000;");
        categoryCombo.setCellFactory(lv -> new ListCell<Category>() {
            @Override
            protected void updateItem(Category item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item.getCategoryName());
                    setStyle("-fx-text-fill: #000000; -fx-padding: 5px; -fx-font-size: 11px;");
                    if (isSelected()) {
                        setStyle("-fx-text-fill: #FFFFFF; -fx-background-color: #2196F3; -fx-padding: 5px; -fx-font-size: 11px;");
                    }
                }
            }
        });
        categoryCombo.setButtonCell(new ListCell<Category>() {
            @Override
            protected void updateItem(Category item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item.getCategoryName());
                    setStyle("-fx-text-fill: #000000; -fx-padding: 5px; -fx-font-size: 12px;");
                }
            }
        });
        categoryCombo.setOnAction(e -> loadProductsByCategory());
        grid.add(categoryLabel, 0, 0);
        grid.add(categoryCombo, 1, 0);

        // Product
        Label productLabel = createLabel("Product *");
        productCombo = new ComboBox<>();
        productCombo.setPrefWidth(Double.MAX_VALUE);
        productCombo.setPrefHeight(30);
        productCombo.setVisibleRowCount(8);
        productCombo.setStyle("-fx-font-size: 12px; -fx-padding: 5px; -fx-control-inner-background: #FFFFFF; -fx-text-fill: #000000;");
        productCombo.setCellFactory(lv -> new ListCell<Product>() {
            @Override
            protected void updateItem(Product item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item.getProductName());
                    setStyle("-fx-text-fill: #000000; -fx-padding: 5px; -fx-font-size: 11px;");
                    if (isSelected()) {
                        setStyle("-fx-text-fill: #FFFFFF; -fx-background-color: #2196F3; -fx-padding: 5px; -fx-font-size: 11px;");
                    }
                }
            }
        });
        productCombo.setButtonCell(new ListCell<Product>() {
            @Override
            protected void updateItem(Product item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item.getProductName());
                    setStyle("-fx-text-fill: #000000; -fx-padding: 5px; -fx-font-size: 12px;");
                }
            }
        });
        productCombo.setOnAction(e -> loadProductPrices());
        grid.add(productLabel, 2, 0);
        grid.add(productCombo, 3, 0);

        // Quantity
        Label quantityLabel = createLabel("Quantity *");
        quantityField = new TextField();
        quantityField.setPromptText("0.00");
        grid.add(quantityLabel, 0, 1);
        grid.add(quantityField, 1, 1);

        // Buying Price
        Label buyingLabel = createLabel("Buying Price *");
        buyingPriceField = new TextField();
        buyingPriceField.setPromptText("0.00");
        buyingPriceField.setDisable(true);
        grid.add(buyingLabel, 2, 1);
        grid.add(buyingPriceField, 3, 1);

        // Selling Price
        Label sellingLabel = createLabel("Selling Price");
        sellingPriceField = new TextField();
        sellingPriceField.setPromptText("0.00");
        sellingPriceField.setDisable(true);
        grid.add(sellingLabel, 0, 2);
        grid.add(sellingPriceField, 1, 2);

        // Add Item Button
        Button addItemBtn = new Button("➕ Add Item to Cart");
        addItemBtn.setStyle(SAVE_BUTTON_STYLE);
        addItemBtn.setPrefWidth(Double.MAX_VALUE);
        addItemBtn.setOnAction(e -> addItemToCart());
        grid.add(addItemBtn, 2, 2);
        GridPane.setColumnSpan(addItemBtn, 2);

        ColumnConstraints col0 = new ColumnConstraints();
        col0.setPercentWidth(15);
        ColumnConstraints col1 = new ColumnConstraints();
        col1.setPercentWidth(35);
        ColumnConstraints col2 = new ColumnConstraints();
        col2.setPercentWidth(15);
        ColumnConstraints col3 = new ColumnConstraints();
        col3.setPercentWidth(35);
        grid.getColumnConstraints().addAll(col0, col1, col2, col3);

        vbox.getChildren().add(grid);

        return new TitledPane("Add Items", vbox);
    }

    private TitledPane createItemsTableSection() {
        VBox vbox = new VBox(10);
        vbox.setPadding(new Insets(10));

        itemsTable = new TableView<>();
        itemsTable.setStyle("-fx-font-size: 11px;");
        itemsTable.setPrefHeight(200);

        TableColumn<PurchaseItem, String> productCol = new TableColumn<>("Product Name");
        productCol.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getProductName()));
        productCol.setPrefWidth(150);

        TableColumn<PurchaseItem, BigDecimal> qtyCol = new TableColumn<>("Quantity");
        qtyCol.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getQuantity()));
        qtyCol.setPrefWidth(80);

        TableColumn<PurchaseItem, String> unitCol = new TableColumn<>("Unit");
        unitCol.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getUnitType()));
        unitCol.setPrefWidth(60);

        TableColumn<PurchaseItem, BigDecimal> buyingCol = new TableColumn<>("Buying Price");
        buyingCol.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getBuyingPrice()));
        buyingCol.setPrefWidth(100);

        TableColumn<PurchaseItem, BigDecimal> totalCol = new TableColumn<>("Total Amount");
        totalCol.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getTotalAmount()));
        totalCol.setPrefWidth(120);

        TableColumn<PurchaseItem, Void> deleteCol = new TableColumn<>("Action");
        deleteCol.setPrefWidth(80);
        deleteCol.setCellFactory(param -> new TableCell<PurchaseItem, Void>() {
            private final Button deleteBtn = new Button("Remove");
            {
                deleteBtn.setStyle(DELETE_BUTTON_STYLE);
                deleteBtn.setPrefWidth(70);
                deleteBtn.setOnAction(event -> {
                    PurchaseItem item = getTableView().getItems().get(getIndex());
                    currentItems.remove(item);
                    itemsTable.getItems().remove(item);
                    updatePaymentSummary();
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : deleteBtn);
            }
        });

        itemsTable.getColumns().addAll(productCol, qtyCol, unitCol, buyingCol, totalCol, deleteCol);

        vbox.getChildren().add(itemsTable);
        VBox.setVgrow(itemsTable, Priority.ALWAYS);

        return new TitledPane("Purchase Items", vbox);
    }

    private TitledPane createPaymentSection() {
        VBox vbox = new VBox(10);
        vbox.setPadding(new Insets(10));

        GridPane grid = new GridPane();
        grid.setHgap(15);
        grid.setVgap(10);

        // Grand Total (Read-only)
        Label grandTotalLabelText = createLabel("Grand Total");
        grandTotalLabel = new Label("0.00");
        grandTotalLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #2196F3;");
        grid.add(grandTotalLabelText, 0, 0);
        grid.add(grandTotalLabel, 1, 0);

        // Discount
        Label discountLabel = createLabel("Discount");
        discountField = new TextField("0.00");
        discountField.setTextFormatter(new TextFormatter<>(new javafx.util.StringConverter<Double>() {
            @Override
            public String toString(Double object) {
                return object == null ? "0.00" : object.toString();
            }

            @Override
            public Double fromString(String string) {
                try {
                    return Double.parseDouble(string);
                } catch (NumberFormatException e) {
                    return 0.0;
                }
            }
        }));
        discountField.setOnKeyReleased(e -> updatePaymentSummary());
        grid.add(discountLabel, 2, 0);
        grid.add(discountField, 3, 0);

        // Paid Amount
        Label paidLabel = createLabel("Paid Amount");
        paidAmountField = new TextField("0.00");
        paidAmountField.setOnKeyReleased(e -> updatePaymentSummary());
        grid.add(paidLabel, 0, 1);
        grid.add(paidAmountField, 1, 1);

        // Balance Amount (Read-only)
        Label balanceLabelText = createLabel("Balance Amount");
        balanceLabel = new Label("0.00");
        balanceLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #f44336;");
        grid.add(balanceLabelText, 2, 1);
        grid.add(balanceLabel, 3, 1);

        // Notes
        Label notesLabel = createLabel("Notes");
        notesField = new TextArea();
        notesField.setPromptText("Enter purchase notes (optional)");
        notesField.setWrapText(true);
        notesField.setPrefRowCount(4);
        grid.add(notesLabel, 0, 2);
        grid.add(notesField, 1, 3);
        GridPane.setColumnSpan(notesField, 3);
        GridPane.setRowSpan(notesField, 2);

        ColumnConstraints col0 = new ColumnConstraints();
        col0.setPercentWidth(15);
        ColumnConstraints col1 = new ColumnConstraints();
        col1.setPercentWidth(35);
        ColumnConstraints col2 = new ColumnConstraints();
        col2.setPercentWidth(15);
        ColumnConstraints col3 = new ColumnConstraints();
        col3.setPercentWidth(35);
        grid.getColumnConstraints().addAll(col0, col1, col2, col3);

        vbox.getChildren().add(grid);

        return new TitledPane("Payment Summary", vbox);
    }

    private HBox createBottomButtons() {
        HBox buttonBox = new HBox(10);
        buttonBox.setPadding(new Insets(15));
        buttonBox.setStyle("-fx-background-color: #ecf0f1;");

        Button saveBtn = new Button("💾 Save Purchase");
        saveBtn.setStyle(SAVE_BUTTON_STYLE);
        saveBtn.setPrefWidth(150);
        saveBtn.setOnAction(e -> savePurchase());

        Button printBtn = new Button("🖨️ Print Invoice");
        printBtn.setStyle(BUTTON_STYLE + "-fx-background-color: #FF9800; -fx-text-fill: white;");
        printBtn.setPrefWidth(150);
        printBtn.setOnAction(e -> printInvoice());

        Button clearBtn = new Button("🔄 Clear Form");
        clearBtn.setStyle(BUTTON_STYLE + "-fx-background-color: #9E9E9E; -fx-text-fill: white;");
        clearBtn.setPrefWidth(150);
        clearBtn.setOnAction(e -> clearForm());

        Separator sep = new Separator(Separator.class.isInstance(null) ? javafx.geometry.Orientation.VERTICAL
                : javafx.geometry.Orientation.VERTICAL);

        Button searchBtn = new Button("🔍 Search Purchase");
        searchBtn.setStyle(BUTTON_STYLE + "-fx-background-color: #2196F3; -fx-text-fill: white;");
        searchBtn.setPrefWidth(150);
        searchBtn.setOnAction(e -> searchPurchase());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        buttonBox.getChildren().addAll(saveBtn, printBtn, clearBtn, spacer, searchBtn);

        return buttonBox;
    }

    private void loadData() {
        System.out.println("\n=== Starting Data Load Task ===");
        
        Task<Void> loadTask = new Task<Void>() {
            @Override
            protected Void call() throws Exception {
                try {
                    System.out.println("Loading suppliers from database...");
                    List<Supplier> suppliers = supplierDAO.getAllSuppliers();
                    System.out.println("✓ Got " + suppliers.size() + " suppliers");
                    
                    Platform.runLater(() -> {
                        supplierList.clear();
                        supplierList.addAll(suppliers);
                        supplierCombo.getItems().clear();
                        supplierCombo.getItems().addAll(suppliers);
                        System.out.println("✓ Suppliers UI updated: " + supplierCombo.getItems().size() + " items");
                    });
                } catch (Exception e) {
                    System.out.println("✗ Supplier error: " + e.getMessage());
                    e.printStackTrace();
                }
                
                try {
                    System.out.println("Loading categories from database...");
                    List<Category> categories = categoryDAO.getAllCategories();
                    System.out.println("✓ Got " + categories.size() + " categories");
                    
                    Platform.runLater(() -> {
                        categoryList.clear();
                        categoryList.addAll(categories);
                        categoryCombo.getItems().clear();
                        categoryCombo.getItems().addAll(categories);
                        System.out.println("✓ Categories UI updated: " + categoryCombo.getItems().size() + " items");
                    });
                } catch (Exception e) {
                    System.out.println("✗ Category error: " + e.getMessage());
                    e.printStackTrace();
                }
                
                try {
                    System.out.println("Loading products from database...");
                    List<Product> products = productDAO.getAllProducts();
                    System.out.println("✓ Got " + products.size() + " products");
                    
                    Platform.runLater(() -> {
                        productList.clear();
                        productList.addAll(products);
                        System.out.println("✓ Products ready: " + productList.size() + " items");
                    });
                } catch (Exception e) {
                    System.out.println("✗ Product error: " + e.getMessage());
                    e.printStackTrace();
                }
                
                return null;
            }
        };
        
        System.out.println("Executing data load task...");
        Thread dataThread = new Thread(loadTask);
        dataThread.setDaemon(true);
        dataThread.start();
        System.out.println("=== Data Load Task Started ===\n");
    }

    private void loadProductsByCategory() {
        if (categoryCombo.getValue() == null)
            return;

        int categoryId = categoryCombo.getValue().getCategoryId();
        List<Product> categoryProducts = productDAO.getProductsByCategory(categoryId);

        productCombo.getItems().clear();
        productCombo.getItems().addAll(categoryProducts);
    }

    private void loadProductPrices() {
        if (productCombo.getValue() == null)
            return;

        Product product = productCombo.getValue();
        buyingPriceField.setText(product.getBuyingPrice().toString());
        sellingPriceField.setText(product.getSellingPrice().toString());
    }

    private void addItemToCart() {
        if (!validateItemFields())
            return;

        if (currentItems == null)
            currentItems = new ArrayList<>();

        Product product = productCombo.getValue();
        BigDecimal quantity = new BigDecimal(quantityField.getText());
        BigDecimal buyingPrice = new BigDecimal(buyingPriceField.getText());
        BigDecimal sellingPrice = new BigDecimal(sellingPriceField.getText());
        BigDecimal totalAmount = quantity.multiply(buyingPrice);

        PurchaseItem item = new PurchaseItem(
                0,
                0,
                product.getProductId(),
                product.getCategoryId(),
                quantity,
                product.getUnitType(),
                buyingPrice,
                sellingPrice,
                totalAmount);
        item.setProductName(product.getProductName());
        item.setCategoryName(product.getCategoryName());

        currentItems.add(item);
        itemsTable.getItems().add(item);

        // Clear item fields
        quantityField.clear();
        buyingPriceField.clear();
        sellingPriceField.clear();
        productCombo.setValue(null);

        updatePaymentSummary();
        showSuccess("Item added to cart!");
    }

    private void updatePaymentSummary() {
        // Calculate grand total
        BigDecimal grandTotal = BigDecimal.ZERO;
        for (PurchaseItem item : currentItems) {
            grandTotal = grandTotal.add(item.getTotalAmount());
        }

        grandTotalLabel.setText(grandTotal.setScale(2, java.math.RoundingMode.HALF_UP).toString());

        // Calculate balance
        try {
            BigDecimal discount = new BigDecimal(discountField.getText().isEmpty() ? "0" : discountField.getText());
            BigDecimal paidAmount = new BigDecimal(
                    paidAmountField.getText().isEmpty() ? "0" : paidAmountField.getText());
            BigDecimal balance = grandTotal.subtract(discount).subtract(paidAmount);
            balanceLabel.setText(balance.setScale(2, java.math.RoundingMode.HALF_UP).toString());
        } catch (NumberFormatException ex) {
            balanceLabel.setText("0.00");
        }
    }

    private void savePurchase() {
        if (!validatePurchase())
            return;

        try {
            // Generate invoice number
            String invoiceNumber = "PO-" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "-"
                    + System.nanoTime() % 10000;

            BigDecimal grandTotal = new BigDecimal(grandTotalLabel.getText());
            BigDecimal discount = new BigDecimal(discountField.getText().isEmpty() ? "0" : discountField.getText());
            BigDecimal paidAmount = new BigDecimal(
                    paidAmountField.getText().isEmpty() ? "0" : paidAmountField.getText());
            BigDecimal balanceAmount = grandTotal.subtract(discount).subtract(paidAmount);

            Purchase purchase = new Purchase(
                    supplierCombo.getValue().getSupplierId(),
                    invoiceNumber,
                    LocalDate.parse(purchaseDateField.getText()),
                    grandTotal,
                    discount,
                    paidAmount,
                    balanceAmount,
                    paymentMethodField.getValue(),
                    "Completed");
            purchase.setNotes(notesField.getText());

            // Save purchase and get ID
            int purchaseId = purchaseDAO.addPurchase(purchase);

            if (purchaseId <= 0) {
                showError("Failed to save purchase!");
                return;
            }

            // Save items and update stock
            ProductDAO productDAOForStock = new ProductDAO();
            for (PurchaseItem item : currentItems) {
                item.setPurchaseId(purchaseId);
                if (!purchaseItemDAO.addPurchaseItem(item)) {
                    showError("Failed to save purchase item!");
                    return;
                }

                // Update stock - this is the KEY FEATURE
                if (!productDAOForStock.updateStockQuantity(item.getProductId(), item.getQuantity())) {
                    showError("Failed to update stock quantity!");
                    return;
                }
            }

            showSuccess("Purchase saved successfully!\nInvoice: " + invoiceNumber + "\nStock updated automatically!");
            clearForm();

        } catch (Exception ex) {
            showError("Error saving purchase: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void printInvoice() {
        if (currentItems.isEmpty()) {
            showError("No items to print!");
            return;
        }

        StringBuilder invoice = new StringBuilder();
        invoice.append("====== PURCHASE INVOICE ======\n\n");
        invoice.append("Supplier: ").append(supplierCombo.getValue().getSupplierName()).append("\n");
        invoice.append("Date: ").append(purchaseDateField.getText()).append("\n");
        invoice.append("Payment Method: ").append(paymentMethodField.getValue()).append("\n\n");

        invoice.append("ITEMS:\n");
        invoice.append("-----------------------------------\n");
        for (PurchaseItem item : currentItems) {
            invoice.append(item.getProductName()).append(" x ").append(item.getQuantity())
                    .append(" @ ").append(item.getBuyingPrice()).append(" = ").append(item.getTotalAmount())
                    .append("\n");
        }

        invoice.append("-----------------------------------\n");
        invoice.append("Grand Total: ").append(grandTotalLabel.getText()).append("\n");
        invoice.append("Discount: ").append(discountField.getText()).append("\n");
        invoice.append("Paid Amount: ").append(paidAmountField.getText()).append("\n");
        invoice.append("Balance: ").append(balanceLabel.getText()).append("\n");

        // Show in dialog
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Purchase Invoice");
        alert.setHeaderText(null);
        TextArea textArea = new TextArea(invoice.toString());
        textArea.setEditable(false);
        textArea.setWrapText(true);
        alert.getDialogPane().setContent(textArea);
        alert.showAndWait();
    }

    private void searchPurchase() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Search Purchase");
        dialog.setHeaderText("Search by supplier, invoice number, or ID");
        dialog.setContentText("Search term:");

        if (dialog.showAndWait().isPresent()) {
            String searchTerm = dialog.getResult();
            List<Purchase> results = purchaseDAO.searchPurchase(searchTerm);

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Search Results");
            StringBuilder sb = new StringBuilder();
            for (Purchase p : results) {
                sb.append("ID: ").append(p.getPurchaseId()).append(", Invoice: ").append(p.getInvoiceNumber())
                        .append(", Supplier: ").append(p.getSupplierName()).append(", Total: ")
                        .append(p.getGrandTotal()).append("\n");
            }
            alert.setContentText(sb.toString().isEmpty() ? "No results found" : sb.toString());
            alert.showAndWait();
        }
    }

    private void clearForm() {
        supplierCombo.setValue(null);
        invoiceNumberField.clear();
        purchaseDateField.setText(LocalDate.now().toString());
        paymentMethodField.setValue("Cash");

        categoryCombo.setValue(null);
        productCombo.setValue(null);
        quantityField.clear();
        buyingPriceField.clear();
        sellingPriceField.clear();

        currentItems.clear();
        itemsTable.getItems().clear();

        discountField.setText("0.00");
        paidAmountField.setText("0.00");
        notesField.clear();

        updatePaymentSummary();
    }

    private boolean validateItemFields() {
        if (supplierCombo.getValue() == null) {
            showError("Please select a supplier first!");
            return false;
        }

        if (productCombo.getValue() == null) {
            showError("Please select a product!");
            return false;
        }

        if (quantityField.getText().trim().isEmpty()) {
            showError("Quantity is required!");
            return false;
        }

        try {
            BigDecimal qty = new BigDecimal(quantityField.getText());
            if (qty.compareTo(BigDecimal.ZERO) <= 0) {
                showError("Quantity must be greater than 0!");
                return false;
            }
        } catch (NumberFormatException ex) {
            showError("Invalid quantity format!");
            return false;
        }

        return true;
    }

    private boolean validatePurchase() {
        if (supplierCombo.getValue() == null) {
            showError("Please select a supplier!");
            return false;
        }

        if (currentItems.isEmpty()) {
            showError("Please add at least one item!");
            return false;
        }

        return true;
    }

    private Label createLabel(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: 12px; -fx-font-weight: bold;");
        return label;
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
