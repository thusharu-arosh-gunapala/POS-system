package com.smartpos.presentation.packaging;

import com.smartpos.database.DatabaseConnection;
import com.smartpos.presentation.modules.ModuleDataService;
import com.smartpos.presentation.modules.ProductLookup;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.print.Printer;
import javafx.print.PrinterJob;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;

public final class PackagingLabelModulePage extends BorderPane {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ModuleDataService moduleDataService;
    private final String currentUserName;
    private final PackagingRepository repository = new PackagingRepository();

    private final TextField searchField = new TextField();
    private final TableView<ProductRow> productTable = new TableView<>();
    private final TableView<HistoryRow> historyTable = new TableView<>();

    private final ComboBox<String> templateCombo = new ComboBox<>();
    private final ComboBox<String> sizeCombo = new ComboBox<>();
    private final ComboBox<String> languageCombo = new ComboBox<>();
    private final ComboBox<Printer> printerCombo = new ComboBox<>();
    private final ComboBox<String> orientationCombo = new ComboBox<>();

    private final TextField productCodeField = new TextField();
    private final TextField barcodeField = new TextField();
    private final TextField productNameField = new TextField();
    private final TextField mrpField = new TextField();
    private final TextField batchField = new TextField();
    private final CheckBox autoBatchCheck = new CheckBox("Auto batch number");
    private final TextField netWeightField = new TextField();
    private final TextField grossWeightField = new TextField();
    private final DatePicker manufactureDatePicker = new DatePicker();
    private final DatePicker expiryDatePicker = new DatePicker();
    private final DatePicker repackDatePicker = new DatePicker();
    private final TextArea ingredientsField = new TextArea();

    private final TextField energyField = new TextField();
    private final TextField proteinField = new TextField();
    private final TextField totalFatField = new TextField();
    private final TextField saturatedFatField = new TextField();
    private final TextField transFatField = new TextField();
    private final TextField carbohydratesField = new TextField();
    private final TextField totalSugarField = new TextField();
    private final TextField addedSugarField = new TextField();
    private final TextField sodiumField = new TextField();
    private final TextField saltField = new TextField();
    private final TextField fibreField = new TextField();
    private final TextField calciumField = new TextField();
    private final TextField ironField = new TextField();

    private final TextField sugarLowField = new TextField();
    private final TextField sugarMediumField = new TextField();
    private final TextField saltLowField = new TextField();
    private final TextField saltMediumField = new TextField();
    private final TextField fatLowField = new TextField();
    private final TextField fatMediumField = new TextField();

    private final TextArea englishNameField = new TextArea();
    private final TextArea sinhalaNameField = new TextArea();
    private final TextArea tamilNameField = new TextArea();
    private final TextArea englishIngredientsField = new TextArea();
    private final TextArea sinhalaIngredientsField = new TextArea();
    private final TextArea tamilIngredientsField = new TextArea();
    private final TextArea englishNutritionField = new TextArea();
    private final TextArea sinhalaNutritionField = new TextArea();
    private final TextArea tamilNutritionField = new TextArea();
    private final TextArea englishStaticField = new TextArea();
    private final TextArea sinhalaStaticField = new TextArea();
    private final TextArea tamilStaticField = new TextArea();

    private final TextField widthField = new TextField("40");
    private final TextField heightField = new TextField("25");
    private final TextField marginField = new TextField("1");
    private final Spinner<Integer> labelCountSpinner = new Spinner<>(1, 1000, 1);
    private final Spinner<Integer> copyCountSpinner = new Spinner<>(1, 100, 1);
    private final Spinner<Integer> startPositionSpinner = new Spinner<>(1, 1000, 1);

    private final StackPane previewHost = new StackPane();
    private final Pane designerCanvas = new Pane();
    private final Label designerName = new Label("Product Name");
    private final Label designerPrice = new Label("MRP");
    private final Label designerBarcode = new Label("Barcode");
    private final Label designerBatch = new Label("Batch");
    private final Label designerDates = new Label("Dates");
    private final Label designerIngredients = new Label("Ingredients");
    private final Label designerNutrition = new Label("Nutrition");
    private final Label designerTraffic = new Label("Traffic Light");

    private ProductLookup selectedProduct;
    private PackagingTemplate selectedTemplate;

    public PackagingLabelModulePage(ModuleDataService moduleDataService, Long currentUserId, String currentUserName,
            boolean admin) {
        this.moduleDataService = moduleDataService;
        this.currentUserName = currentUserName == null ? "" : currentUserName;
        buildUi();
        loadInitialState();
    }

    private void buildUi() {
        setPadding(new Insets(18));
        Label title = new Label("Packaging & Label Printing");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");
        Label subtitle = new Label("Search products, compose multilingual labels, and print without touching stock.");
        subtitle.setStyle("-fx-text-fill: #667085;");

        TabPane tabPane = new TabPane();
        tabPane.getTabs().addAll(composeTab(), designerTab(), historyTab());

        VBox header = new VBox(4, title, subtitle);
        header.setPadding(new Insets(0, 0, 10, 0));
        setTop(header);
        setCenter(tabPane);
    }

    private Tab composeTab() {
        Tab tab = new Tab("Compose & Print");
        tab.setClosable(false);

        searchField.setPromptText("Search by barcode, product name, SKU, or product code");
        Button searchButton = new Button("Search");
        searchButton.setOnAction(event -> refreshProducts());
        searchField.setOnAction(event -> refreshProducts());

        HBox searchBar = new HBox(8, searchField, searchButton);
        HBox.setHgrow(searchField, Priority.ALWAYS);

        setupProductTable();
        VBox searchCard = card("Product Search", searchBar, productTable);

        GridPane productForm = buildProductForm();
        VBox labelSettings = buildLabelSettingsCard();
        VBox languageSupport = buildLanguageSupportCard();
        VBox nutritionCard = buildNutritionCard();
        VBox trafficCard = buildTrafficCard();

        VBox leftColumn = new VBox(12, searchCard, productForm, actionsRow());
        VBox rightColumn = new VBox(12, labelSettings, languageSupport, nutritionCard, trafficCard, previewCard());

        HBox content = new HBox(12, leftColumn, rightColumn);
        HBox.setHgrow(leftColumn, Priority.ALWAYS);
        HBox.setHgrow(rightColumn, Priority.ALWAYS);

        ScrollPane root = new ScrollPane(content);
        root.setFitToWidth(true);
        root.setPannable(true);
        tab.setContent(root);
        return tab;
    }

    private Tab designerTab() {
        Tab tab = new Tab("Designer");
        tab.setClosable(false);

        designerCanvas.setPrefSize(640, 360);
        designerCanvas.setStyle("-fx-background-color: white; -fx-border-color: #cbd5e1; -fx-border-radius: 12;");
        designerCanvas.getChildren().addAll(
                drag(designerName, 20, 20),
                drag(designerPrice, 20, 70),
                drag(designerBarcode, 20, 120),
                drag(designerBatch, 20, 170),
                drag(designerDates, 20, 220),
                drag(designerIngredients, 280, 20),
                drag(designerNutrition, 280, 120),
                drag(designerTraffic, 280, 220));

        Button saveTemplate = new Button("Save Template");
        saveTemplate.setOnAction(event -> saveTemplate());
        Button loadTemplate = new Button("Load Template");
        loadTemplate.setOnAction(event -> loadSelectedTemplate());
        Button resetLayout = new Button("Reset Layout");
        resetLayout.setOnAction(event -> resetDesignerLayout());

        VBox content = card("Drag the label elements to reposition them", designerCanvas,
                new HBox(10, saveTemplate, loadTemplate, resetLayout));
        tab.setContent(content);
        return tab;
    }

    private Tab historyTab() {
        Tab tab = new Tab("History");
        tab.setClosable(false);

        setupHistoryTable();
        Button reprint = new Button("Reprint");
        reprint.setOnAction(event -> reprintSelected());
        Button refresh = new Button("Refresh");
        refresh.setOnAction(event -> refreshHistory());
        VBox content = card("Audit-only print history", new HBox(10, reprint, refresh), historyTable);
        tab.setContent(content);
        return tab;
    }

    private void loadInitialState() {
        setupCommonControls();
        loadSizes();
        loadTemplates();
        loadThresholds();
        refreshProducts();
        refreshHistory();
    }

    private void setupCommonControls() {
        templateCombo.getItems().setAll("Retail Label", "Quality Label", "Barcode Label", "Price Label", "Shelf Label");
        templateCombo.getSelectionModel().selectFirst();
        sizeCombo.getItems().setAll("40 × 25 mm", "50 × 30 mm", "75 × 50 mm", "100 × 50 mm", "Custom");
        sizeCombo.getSelectionModel().selectFirst();
        languageCombo.getItems().setAll("English", "Sinhala", "Tamil");
        languageCombo.getSelectionModel().selectFirst();
        languageCombo.setOnAction(event -> refreshPreview());
        orientationCombo.getItems().setAll("Portrait", "Landscape");
        orientationCombo.getSelectionModel().selectFirst();
        printerCombo.getItems().setAll(Printer.getAllPrinters());
        if (!printerCombo.getItems().isEmpty()) {
            printerCombo.getSelectionModel().selectFirst();
        }
        configureTextField(productCodeField, true);
        configureTextField(barcodeField, true);
        configureTextField(productNameField, true);
        configureTextField(mrpField, false);
        configureTextField(batchField, false);
        configureTextField(netWeightField, false);
        configureTextField(grossWeightField, false);
        configureTextField(widthField, false);
        configureTextField(heightField, false);
        configureTextField(marginField, false);
        configureTextField(sugarLowField, false);
        configureTextField(sugarMediumField, false);
        configureTextField(saltLowField, false);
        configureTextField(saltMediumField, false);
        configureTextField(fatLowField, false);
        configureTextField(fatMediumField, false);
        configureDatePicker(manufactureDatePicker);
        configureDatePicker(expiryDatePicker);
        configureDatePicker(repackDatePicker);
        autoBatchCheck.setSelected(true);
        setupTextAreas();
    }

    private void setupTextAreas() {
        for (TextArea area : List.of(ingredientsField, englishNameField, sinhalaNameField, tamilNameField,
                englishIngredientsField, sinhalaIngredientsField, tamilIngredientsField,
                englishNutritionField, sinhalaNutritionField, tamilNutritionField,
                englishStaticField, sinhalaStaticField, tamilStaticField)) {
            area.setPrefRowCount(2);
            area.setWrapText(true);
        }
    }

    private GridPane buildProductForm() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(12));
        grid.setStyle(
                "-fx-background-color: white; -fx-background-radius: 12; -fx-border-color: #e5e7eb; -fx-border-radius: 12;");

        grid.add(fieldBox("Product Code", productCodeField), 0, 0);
        grid.add(fieldBox("Barcode", barcodeField), 1, 0);
        grid.add(fieldBox("Product Name", productNameField), 2, 0);
        grid.add(fieldBox("MRP", mrpField), 3, 0);
        grid.add(fieldBox("Manufacture Date", manufactureDatePicker), 0, 1);
        grid.add(fieldBox("Expiry Date", expiryDatePicker), 1, 1);
        grid.add(fieldBox("Repack Date", repackDatePicker), 2, 1);
        grid.add(fieldBox("Batch Number", batchField), 3, 1);
        grid.add(autoBatchCheck, 0, 2);
        grid.add(fieldBox("Net Weight", netWeightField), 1, 2);
        grid.add(fieldBox("Gross Weight", grossWeightField), 2, 2);
        grid.add(fieldBox("Start Position", startPositionSpinner), 3, 2);
        return grid;
    }

    private VBox buildLabelSettingsCard() {
        HBox row1 = new HBox(10,
                fieldBox("Template", templateCombo),
                fieldBox("Label Size", sizeCombo),
                fieldBox("Language", languageCombo),
                fieldBox("Printer", printerCombo));
        HBox row2 = new HBox(10,
                fieldBox("Width mm", widthField),
                fieldBox("Height mm", heightField),
                fieldBox("Margin mm", marginField),
                fieldBox("Orientation", orientationCombo));
        HBox row3 = new HBox(10,
                fieldBox("Labels", labelCountSpinner),
                fieldBox("Copies", copyCountSpinner));
        return card("Label Settings", row1, row2, row3);
    }

    private VBox buildLanguageSupportCard() {
        TabPane tabs = new TabPane();
        tabs.getTabs().addAll(
                languageTab("English", englishNameField, englishIngredientsField, englishNutritionField,
                        englishStaticField),
                languageTab("Sinhala", sinhalaNameField, sinhalaIngredientsField, sinhalaNutritionField,
                        sinhalaStaticField),
                languageTab("Tamil", tamilNameField, tamilIngredientsField, tamilNutritionField, tamilStaticField));
        return card("Language Support", tabs);
    }

    private Tab languageTab(String name, TextArea productName, TextArea ingredients, TextArea nutrition,
            TextArea statics) {
        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        grid.add(fieldBox(name + " Name", productName), 0, 0);
        grid.add(fieldBox(name + " Ingredients", ingredients), 0, 1);
        grid.add(fieldBox(name + " Nutrition Labels", nutrition), 0, 2);
        grid.add(fieldBox(name + " Static Text", statics), 0, 3);
        Tab tab = new Tab(name, grid);
        tab.setClosable(false);
        return tab;
    }

    private VBox buildNutritionCard() {
        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        grid.add(fieldBox("Energy", energyField), 0, 0);
        grid.add(fieldBox("Protein", proteinField), 1, 0);
        grid.add(fieldBox("Total Fat", totalFatField), 0, 1);
        grid.add(fieldBox("Saturated Fat", saturatedFatField), 1, 1);
        grid.add(fieldBox("Trans Fat", transFatField), 0, 2);
        grid.add(fieldBox("Carbohydrates", carbohydratesField), 1, 2);
        grid.add(fieldBox("Total Sugar", totalSugarField), 0, 3);
        grid.add(fieldBox("Added Sugar", addedSugarField), 1, 3);
        grid.add(fieldBox("Sodium", sodiumField), 0, 4);
        grid.add(fieldBox("Salt", saltField), 1, 4);
        grid.add(fieldBox("Fibre", fibreField), 0, 5);
        grid.add(fieldBox("Calcium", calciumField), 1, 5);
        grid.add(fieldBox("Iron", ironField), 0, 6);
        return card("Nutrition Information", grid);
    }

    private VBox buildTrafficCard() {
        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        grid.add(fieldBox("Sugar Low", sugarLowField), 0, 0);
        grid.add(fieldBox("Sugar Medium", sugarMediumField), 1, 0);
        grid.add(fieldBox("Salt Low", saltLowField), 0, 1);
        grid.add(fieldBox("Salt Medium", saltMediumField), 1, 1);
        grid.add(fieldBox("Fat Low", fatLowField), 0, 2);
        grid.add(fieldBox("Fat Medium", fatMediumField), 1, 2);
        Button save = new Button("Save Thresholds");
        save.setOnAction(event -> repository.saveThresholds(currentThresholds()));
        grid.add(save, 0, 3);
        return card("Traffic Light Configuration", grid);
    }

    private Node previewCard() {
        previewHost.setStyle(
                "-fx-background-color: white; -fx-background-radius: 12; -fx-border-color: #e5e7eb; -fx-border-radius: 12;");
        previewHost.setMinSize(320, 220);
        refreshPreview();
        return card("Label Preview", previewHost);
    }

    private HBox actionsRow() {
        Button printButton = new Button("Print");
        printButton.setOnAction(event -> printLabels());
        Button previewButton = new Button("Refresh Preview");
        previewButton.setOnAction(event -> refreshPreview());
        Button saveDraft = new Button("Save Draft");
        saveDraft.setOnAction(event -> saveDraft());
        return new HBox(10, printButton, previewButton, saveDraft);
    }

    private void setupProductTable() {
        TableColumn<ProductRow, String> code = new TableColumn<>("Code");
        code.setCellValueFactory(data -> data.getValue().productCodeProperty());
        TableColumn<ProductRow, String> name = new TableColumn<>("Name");
        name.setCellValueFactory(data -> data.getValue().nameProperty());
        TableColumn<ProductRow, String> barcode = new TableColumn<>("Barcode");
        barcode.setCellValueFactory(data -> data.getValue().barcodeProperty());
        TableColumn<ProductRow, String> price = new TableColumn<>("MRP");
        price.setCellValueFactory(data -> data.getValue().priceProperty());

        productTable.getColumns().setAll(Arrays.asList(code, name, barcode, price));
        productTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        productTable.setPrefHeight(240);
        productTable.setOnMouseClicked(event -> {
            ProductRow row = productTable.getSelectionModel().getSelectedItem();
            if (row != null) {
                selectProduct(row.lookup());
            }
        });
    }

    private void setupHistoryTable() {
        if (!historyTable.getColumns().isEmpty()) {
            return;
        }
        TableColumn<HistoryRow, String> product = new TableColumn<>("Product");
        product.setCellValueFactory(data -> data.getValue().productNameProperty());
        TableColumn<HistoryRow, String> batch = new TableColumn<>("Batch");
        batch.setCellValueFactory(data -> data.getValue().batchNumberProperty());
        TableColumn<HistoryRow, String> type = new TableColumn<>("Label Type");
        type.setCellValueFactory(data -> data.getValue().labelTypeProperty());
        TableColumn<HistoryRow, String> qty = new TableColumn<>("Quantity");
        qty.setCellValueFactory(data -> data.getValue().quantityPrintedProperty());
        TableColumn<HistoryRow, String> by = new TableColumn<>("Printed By");
        by.setCellValueFactory(data -> data.getValue().printedByProperty());
        TableColumn<HistoryRow, String> at = new TableColumn<>("Date & Time");
        at.setCellValueFactory(data -> data.getValue().printedAtProperty());
        TableColumn<HistoryRow, String> lang = new TableColumn<>("Language");
        lang.setCellValueFactory(data -> data.getValue().languageCodeProperty());
        TableColumn<HistoryRow, String> tpl = new TableColumn<>("Template");
        tpl.setCellValueFactory(data -> data.getValue().templateNameProperty());
        historyTable.getColumns().setAll(Arrays.asList(product, batch, type, qty, by, at, lang, tpl));
        historyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }

    private void refreshProducts() {
        List<ProductRow> rows = new ArrayList<>();
        for (ProductLookup lookup : moduleDataService.searchProducts(searchField.getText(), 120)) {
            rows.add(new ProductRow(lookup));
        }
        productTable.setItems(FXCollections.observableArrayList(rows));
        if (!rows.isEmpty()) {
            productTable.getSelectionModel().selectFirst();
            selectProduct(rows.get(0).lookup());
        }
    }

    private void selectProduct(ProductLookup lookup) {
        selectedProduct = lookup;
        productCodeField.setText(lookup.productCode());
        barcodeField.setText(lookup.barcode());
        productNameField.setText(lookup.name());
        mrpField.setText(lookup.sellingPrice() == null ? "0.00" : lookup.sellingPrice().toPlainString());
        if (autoBatchCheck.isSelected() || batchField.getText().isBlank()) {
            batchField.setText(generateBatchNumber());
        }
        englishNameField.setText(lookup.name());
        refreshPreview();
    }

    private String selectedLanguage() {
        return Objects.toString(languageCombo.getValue(), "English");
    }

    private TextArea activeNameField() {
        return switch (selectedLanguage()) {
            case "Sinhala" -> sinhalaNameField;
            case "Tamil" -> tamilNameField;
            default -> englishNameField;
        };
    }

    private TextArea activeIngredientsField() {
        return switch (selectedLanguage()) {
            case "Sinhala" -> sinhalaIngredientsField;
            case "Tamil" -> tamilIngredientsField;
            default -> englishIngredientsField;
        };
    }

    private TextArea activeNutritionField() {
        return switch (selectedLanguage()) {
            case "Sinhala" -> sinhalaNutritionField;
            case "Tamil" -> tamilNutritionField;
            default -> englishNutritionField;
        };
    }

    private TextArea activeStaticField() {
        return switch (selectedLanguage()) {
            case "Sinhala" -> sinhalaStaticField;
            case "Tamil" -> tamilStaticField;
            default -> englishStaticField;
        };
    }

    private String fieldText(TextArea area) {
        return area == null ? "" : safe(area.getText());
    }

    private String labelText(TextArea area, String fallback) {
        String value = fieldText(area);
        return value.isBlank() ? fallback : value;
    }

    private void refreshPreview() {
        Label name = new Label(currentLabelName());
        name.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-alignment: center;");
        Label barcode = new Label("Barcode: " + safe(barcodeField.getText()));
        Label price = new Label("MRP: " + safe(mrpField.getText()));
        Label batch = new Label("Batch: " + safe(batchField.getText()));
        Label dates = new Label("MFG: " + formatDate(manufactureDatePicker.getValue()) + " | EXP: "
                + formatDate(expiryDatePicker.getValue()) + " | REP: " + formatDate(repackDatePicker.getValue()));
        Label ingredients = new Label(currentLabelIngredients());
        ingredients.setWrapText(true);
        Label nutrition = new Label(currentLabelNutrition());
        nutrition.setWrapText(true);
        Label staticText = new Label(currentLabelStaticText());
        staticText.setWrapText(true);

        VBox label = new VBox(8, name, price, barcode, batch, dates, ingredients, nutrition, staticText);
        label.setPadding(new Insets(14));
        label.setAlignment(Pos.TOP_CENTER);
        label.setStyle("-fx-background-color: white; -fx-border-color: #cbd5e1; -fx-border-radius: 12;");

        previewHost.getChildren().setAll(label);
        previewHost.setMinSize(labelWidthPx(), labelHeightPx());
    }

    private VBox card(String title, Node... children) {
        Label heading = new Label(title);
        heading.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");
        VBox box = new VBox(10);
        box.setPadding(new Insets(12));
        box.setStyle(
                "-fx-background-color: white; -fx-background-radius: 12; -fx-border-color: #e5e7eb; -fx-border-radius: 12;");
        box.getChildren().add(heading);
        for (Node child : children) {
            box.getChildren().add(child);
            if (child instanceof Region region) {
                VBox.setVgrow(region, Priority.ALWAYS);
            }
        }
        return box;
    }

    private VBox fieldBox(String label, Node control) {
        Label title = new Label(label);
        title.setStyle("-fx-font-size: 11px; -fx-font-weight: bold;");
        VBox box = new VBox(4, title, control);
        box.setFillWidth(true);
        if (control instanceof Region region) {
            region.setMaxWidth(Double.MAX_VALUE);
        }
        return box;
    }

    private void printLabels() {
        if (selectedProduct == null) {
            warn("Select a product before printing.");
            return;
        }
        Printer printer = printerCombo.getValue();
        if (printer == null) {
            warn("Select a printer first.");
            return;
        }

        refreshPreview();
        PrinterJob job = PrinterJob.createPrinterJob(printer);
        if (job == null) {
            warn("Unable to create printer job.");
            return;
        }

        int labels = labelCountSpinner.getValue();
        int copies = copyCountSpinner.getValue();
        try {
            for (int copy = 0; copy < copies; copy++) {
                for (int label = 0; label < labels; label++) {
                    if (!job.printPage(previewHost.getChildren().get(0))) {
                        throw new IllegalStateException("Printing was cancelled.");
                    }
                }
            }
            job.endJob();
            repository.insertHistory(historySnapshot(labels, copies, printer.getName()));
            refreshHistory();
        } catch (RuntimeException ex) {
            job.cancelJob();
            warn(ex.getMessage());
            return;
        }
        info("Printed labels were recorded in history only. Inventory was not touched.");
    }

    private void saveDraft() {
        repository.insertHistory(historySnapshot(labelCountSpinner.getValue(), copyCountSpinner.getValue(), "Draft"));
        refreshHistory();
        info("Draft saved to print history.");
    }

    private void refreshHistory() {
        historyTable.setItems(FXCollections.observableArrayList(repository.fetchHistory(100)));
    }

    private void reprintSelected() {
        HistoryRow row = historyTable.getSelectionModel().getSelectedItem();
        if (row == null) {
            warn("Select a history row to reprint.");
            return;
        }
        restoreSnapshotText(row.snapshotText());
        printLabels();
    }

    private void saveTemplate() {
        repository.upsertTemplate(new PackagingTemplate(
                null,
                selectedTemplate == null ? "TPL-DEFAULT" : selectedTemplate.templateCode(),
                Objects.toString(templateCombo.getValue(), "Retail Label"),
                Objects.toString(templateCombo.getValue(), "Retail Label"),
                widthField.getText(),
                heightField.getText(),
                marginField.getText(),
                orientationCombo.getValue(),
                serializeDesignerLayout()));
        info("Template saved.");
    }

    private void loadSelectedTemplate() {
        List<PackagingTemplate> templates = repository.fetchTemplates();
        if (templates.isEmpty()) {
            warn("No saved templates found.");
            return;
        }
        selectedTemplate = templates.get(0);
        templateCombo.setValue(selectedTemplate.templateName());
        widthField.setText(selectedTemplate.widthText());
        heightField.setText(selectedTemplate.heightText());
        marginField.setText(selectedTemplate.marginText());
        orientationCombo.setValue(selectedTemplate.orientation());
        deserializeDesignerLayout(selectedTemplate.layoutDefinition());
        refreshPreview();
    }

    private void loadTemplates() {
        List<PackagingTemplate> templates = repository.fetchTemplates();
        if (!templates.isEmpty()) {
            selectedTemplate = templates.get(0);
            templateCombo.setItems(FXCollections.observableArrayList(
                    templates.stream().map(PackagingTemplate::templateName).distinct().toList()));
            templateCombo.getSelectionModel().selectFirst();
        }
    }

    private void loadSizes() {
        List<PackagingLabelSize> sizes = repository.fetchSizes();
        if (sizes.isEmpty()) {
            return;
        }
        sizeCombo.setItems(FXCollections.observableArrayList(
                sizes.stream().map(PackagingLabelSize::labelName).distinct().toList()));
        sizeCombo.getSelectionModel().selectFirst();
        PackagingLabelSize size = sizes.get(0);
        widthField.setText(String.valueOf(size.widthMm()));
        heightField.setText(String.valueOf(size.heightMm()));
        marginField.setText(String.valueOf(size.marginMm()));
        orientationCombo.setValue(size.orientation());
    }

    private void loadThresholds() {
        repository.fetchThresholds().ifPresent(thresholds -> {
            sugarLowField.setText(String.valueOf(thresholds.sugarLow()));
            sugarMediumField.setText(String.valueOf(thresholds.sugarMedium()));
            saltLowField.setText(String.valueOf(thresholds.saltLow()));
            saltMediumField.setText(String.valueOf(thresholds.saltMedium()));
            fatLowField.setText(String.valueOf(thresholds.fatLow()));
            fatMediumField.setText(String.valueOf(thresholds.fatMedium()));
        });
    }

    private void resetDesignerLayout() {
        designerCanvas.getChildren().clear();
        designerCanvas.getChildren().addAll(
                drag(designerName, 20, 20),
                drag(designerPrice, 20, 70),
                drag(designerBarcode, 20, 120),
                drag(designerBatch, 20, 170),
                drag(designerDates, 20, 220),
                drag(designerIngredients, 280, 20),
                drag(designerNutrition, 280, 120),
                drag(designerTraffic, 280, 220));
    }

    private Node drag(Label label, double x, double y) {
        label.setLayoutX(x);
        label.setLayoutY(y);
        label.setStyle(
                "-fx-padding: 6 10 6 10; -fx-background-color: rgba(255,255,255,0.8); -fx-border-color: #d0d5dd; -fx-border-radius: 8; -fx-background-radius: 8;");
        final double[] offset = new double[2];
        label.addEventHandler(MouseEvent.MOUSE_PRESSED, event -> {
            offset[0] = event.getX();
            offset[1] = event.getY();
        });
        label.addEventHandler(MouseEvent.MOUSE_DRAGGED, event -> {
            label.setLayoutX(event.getSceneX() - offset[0]);
            label.setLayoutY(event.getSceneY() - offset[1]);
        });
        return label;
    }

    private String preferredLabelName() {
        return labelText(activeNameField(), safe(productNameField.getText()));
    }

    private String resolveIngredients() {
        return labelText(activeIngredientsField(), safe(ingredientsField.getText()));
    }

    private String nutritionSummary() {
        return String.join(" | ",
                "E " + safe(energyField.getText()),
                "P " + safe(proteinField.getText()),
                "Fat " + safe(totalFatField.getText()),
                "Carb " + safe(carbohydratesField.getText()),
                "Sugar " + safe(totalSugarField.getText()),
                "Salt " + safe(saltField.getText()));
    }

    private String trafficSummary() {
        double sugar = parseDouble(totalSugarField.getText(), 0);
        double salt = parseDouble(saltField.getText(), 0);
        double fat = parseDouble(totalFatField.getText(), 0);
        return "Sugar: " + trafficColor(sugar, parseDouble(sugarLowField.getText(), 0), parseDouble(sugarMediumField.getText(), 0)) + 
               " | Salt: " + trafficColor(salt, parseDouble(saltLowField.getText(), 0), parseDouble(saltMediumField.getText(), 0)) + 
               " | Fat: " + trafficColor(fat, parseDouble(fatLowField.getText(), 0), parseDouble(fatMediumField.getText(), 0));
        }

    private String trafficColor(double value, double low, double medium) {
        if (value <= low) {
            return "Yellow";
        }
        if (value <= medium) {
            return "Orange";
        }
        return "Red";
    }

    private String currentLabelName() {
        return preferredLabelName();
    }

    private String currentLabelIngredients() {
        return resolveIngredients();
    }

    private String currentLabelNutrition() {
        String value = fieldText(activeNutritionField());
        return value.isBlank() ? nutritionSummary() : value;
    }

    private String currentLabelStaticText() {
        return fieldText(activeStaticField());
    }

    private String generateBatchNumber() {
        return "B" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + String.format("%03d",
                (int) (System.currentTimeMillis() % 1000));
    }

    private double labelWidthPx() {
        return parseDouble(widthField.getText(), 40) * 8;
    }

    private double labelHeightPx() {
        return parseDouble(heightField.getText(), 25) * 8;
    }

    private String formatDate(LocalDate date) {
        return date == null ? "" : DATE_FORMAT.format(date);
    }

    private LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value, DATE_FORMAT);
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private double parseDouble(String value, double fallback) {
        try {
            return Double.parseDouble(safe(value));
        } catch (Exception ex) {
            return fallback;
        }
    }

    private PackagingThresholds currentThresholds() {
        return new PackagingThresholds(
                parseDouble(sugarLowField.getText(), 0),
                parseDouble(sugarMediumField.getText(), 0),
                parseDouble(saltLowField.getText(), 0),
                parseDouble(saltMediumField.getText(), 0),
                parseDouble(fatLowField.getText(), 0),
                parseDouble(fatMediumField.getText(), 0));
    }

    private Properties buildSnapshot() {
        Properties props = new Properties();
        props.setProperty("productId", selectedProduct == null ? "" : String.valueOf(selectedProduct.productId()));
        props.setProperty("productCode", safe(productCodeField.getText()));
        props.setProperty("barcode", safe(barcodeField.getText()));
        props.setProperty("productName", safe(productNameField.getText()));
        props.setProperty("batchNumber", safe(batchField.getText()));
        props.setProperty("language", selectedLanguage());
        props.setProperty("templateName", Objects.toString(templateCombo.getValue(), "Retail Label"));
        props.setProperty("labelType", Objects.toString(templateCombo.getValue(), "Retail Label"));
        props.setProperty("quantityPrinted", String.valueOf(labelCountSpinner.getValue()));
        props.setProperty("copiesPrinted", String.valueOf(copyCountSpinner.getValue()));
        props.setProperty("printedBy", currentUserName);
        props.setProperty("printerName", printerCombo.getValue() == null ? "" : printerCombo.getValue().getName());
        props.setProperty("nameText", currentLabelName());
        props.setProperty("ingredients", currentLabelIngredients());
        props.setProperty("nutritionText", currentLabelNutrition());
        props.setProperty("staticText", currentLabelStaticText());
        props.setProperty("snapshotLayout", serializeDesignerLayout());
        props.setProperty("manufactureDate", formatDate(manufactureDatePicker.getValue()));
        props.setProperty("expiryDate", formatDate(expiryDatePicker.getValue()));
        props.setProperty("repackDate", formatDate(repackDatePicker.getValue()));
        return props;
    }

    private Properties historySnapshot(int labels, int copies, String printerName) {
        Properties props = buildSnapshot();
        props.setProperty("quantityPrinted", String.valueOf(labels));
        props.setProperty("copiesPrinted", String.valueOf(copies));
        props.setProperty("printerName", printerName == null ? "" : printerName);
        return props;
    }

    private String serializeSnapshot(Properties props) {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            props.store(output, "packaging-history");
            return output.toString();
        } catch (IOException ex) {
            return "";
        }
    }

    private String serializeDesignerLayout() {
        Properties props = new Properties();
        props.setProperty("name", positionOf(designerName));
        props.setProperty("price", positionOf(designerPrice));
        props.setProperty("barcode", positionOf(designerBarcode));
        props.setProperty("batch", positionOf(designerBatch));
        props.setProperty("dates", positionOf(designerDates));
        props.setProperty("ingredients", positionOf(designerIngredients));
        props.setProperty("nutrition", positionOf(designerNutrition));
        props.setProperty("traffic", positionOf(designerTraffic));
        return serializeSnapshot(props);
    }

    private void deserializeDesignerLayout(String serialized) {
        if (serialized == null || serialized.isBlank()) {
            return;
        }
        Properties props = new Properties();
        try (ByteArrayInputStream input = new ByteArrayInputStream(serialized.getBytes())) {
            props.load(input);
        } catch (IOException ex) {
            return;
        }
        applyPosition(designerName, props.getProperty("name"));
        applyPosition(designerPrice, props.getProperty("price"));
        applyPosition(designerBarcode, props.getProperty("barcode"));
        applyPosition(designerBatch, props.getProperty("batch"));
        applyPosition(designerDates, props.getProperty("dates"));
        applyPosition(designerIngredients, props.getProperty("ingredients"));
        applyPosition(designerNutrition, props.getProperty("nutrition"));
        applyPosition(designerTraffic, props.getProperty("traffic"));
    }

    private void applyPosition(Label label, String encoded) {
        if (encoded == null || encoded.isBlank()) {
            return;
        }
        String[] parts = encoded.split(",");
        if (parts.length == 2) {
            label.setLayoutX(parseDouble(parts[0], label.getLayoutX()));
            label.setLayoutY(parseDouble(parts[1], label.getLayoutY()));
        }
    }

    private String positionOf(Label label) {
        return label.getLayoutX() + "," + label.getLayoutY();
    }

    private void restoreSnapshotText(String snapshotText) {
        Properties props = new Properties();
        try (ByteArrayInputStream input = new ByteArrayInputStream(snapshotText.getBytes())) {
            props.load(input);
        } catch (IOException ex) {
            return;
        }
        productCodeField.setText(props.getProperty("productCode", productCodeField.getText()));
        barcodeField.setText(props.getProperty("barcode", barcodeField.getText()));
        productNameField.setText(props.getProperty("productName", productNameField.getText()));
        batchField.setText(props.getProperty("batchNumber", batchField.getText()));
        languageCombo.setValue(props.getProperty("language", languageCombo.getValue()));
        templateCombo.setValue(props.getProperty("templateName", templateCombo.getValue()));
        if ("Sinhala".equals(selectedLanguage())) {
            sinhalaNameField.setText(props.getProperty("nameText", sinhalaNameField.getText()));
            sinhalaIngredientsField.setText(props.getProperty("ingredients", sinhalaIngredientsField.getText()));
            sinhalaNutritionField.setText(props.getProperty("nutritionText", sinhalaNutritionField.getText()));
            sinhalaStaticField.setText(props.getProperty("staticText", sinhalaStaticField.getText()));
        } else if ("Tamil".equals(selectedLanguage())) {
            tamilNameField.setText(props.getProperty("nameText", tamilNameField.getText()));
            tamilIngredientsField.setText(props.getProperty("ingredients", tamilIngredientsField.getText()));
            tamilNutritionField.setText(props.getProperty("nutritionText", tamilNutritionField.getText()));
            tamilStaticField.setText(props.getProperty("staticText", tamilStaticField.getText()));
        } else {
            englishNameField.setText(props.getProperty("nameText", englishNameField.getText()));
            englishIngredientsField.setText(props.getProperty("ingredients", englishIngredientsField.getText()));
            englishNutritionField.setText(props.getProperty("nutritionText", englishNutritionField.getText()));
            englishStaticField.setText(props.getProperty("staticText", englishStaticField.getText()));
        }
        manufactureDatePicker.setValue(parseDate(props.getProperty("manufactureDate")));
        expiryDatePicker.setValue(parseDate(props.getProperty("expiryDate")));
        repackDatePicker.setValue(parseDate(props.getProperty("repackDate")));
        String layout = props.getProperty("snapshotLayout");
        if (layout != null) {
            deserializeDesignerLayout(layout);
        }
        refreshPreview();
    }

    private void configureTextField(TextField field, boolean readOnly) {
        field.setEditable(!readOnly);
        field.setMaxWidth(Double.MAX_VALUE);
        if (readOnly) {
            field.setStyle("-fx-background-color: #f8fafc;");
        }
    }

    private void configureDatePicker(DatePicker picker) {
        picker.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate object) {
                return formatDate(object);
            }

            @Override
            public LocalDate fromString(String string) {
                return parseDate(string);
            }
        });
        picker.setPromptText("dd/MM/yyyy");
    }

    private void info(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    private void warn(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING, message);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    private static final class ProductRow {
        private final ProductLookup lookup;

        private ProductRow(ProductLookup lookup) {
            this.lookup = lookup;
        }

        private ProductLookup lookup() {
            return lookup;
        }

        public javafx.beans.property.SimpleStringProperty productCodeProperty() {
            return new javafx.beans.property.SimpleStringProperty(lookup.productCode());
        }

        public javafx.beans.property.SimpleStringProperty barcodeProperty() {
            return new javafx.beans.property.SimpleStringProperty(lookup.barcode());
        }

        public javafx.beans.property.SimpleStringProperty nameProperty() {
            return new javafx.beans.property.SimpleStringProperty(lookup.name());
        }

        public javafx.beans.property.SimpleStringProperty priceProperty() {
            return new javafx.beans.property.SimpleStringProperty(
                    lookup.sellingPrice() == null ? "0.00" : lookup.sellingPrice().toPlainString());
        }
    }

    private record PackagingLabelSize(Long id, String code, String labelName, double widthMm, double heightMm,
            double marginMm, String orientation) {
    }

    private record PackagingTemplate(Long id, String templateCode, String templateName, String type, String widthText,
            String heightText, String marginText, String orientation, String layoutDefinition) {
    }

    private static final class HistoryRow {
        private final String productName;
        private final String batchNumber;
        private final String labelType;
        private final String quantityPrinted;
        private final String printedBy;
        private final String printedAt;
        private final String languageCode;
        private final String templateName;
        private final String snapshotText;

        private HistoryRow(Long id, String productName, String batchNumber, String labelType, String quantityPrinted,
                String printedBy, String printedAt, String languageCode, String templateName, String snapshotText) {
            this.productName = productName;
            this.batchNumber = batchNumber;
            this.labelType = labelType;
            this.quantityPrinted = quantityPrinted;
            this.printedBy = printedBy;
            this.printedAt = printedAt;
            this.languageCode = languageCode;
            this.templateName = templateName;
            this.snapshotText = snapshotText;
        }

        public javafx.beans.property.SimpleStringProperty productNameProperty() {
            return new javafx.beans.property.SimpleStringProperty(productName);
        }

        public javafx.beans.property.SimpleStringProperty batchNumberProperty() {
            return new javafx.beans.property.SimpleStringProperty(batchNumber);
        }

        public javafx.beans.property.SimpleStringProperty labelTypeProperty() {
            return new javafx.beans.property.SimpleStringProperty(labelType);
        }

        public javafx.beans.property.SimpleStringProperty quantityPrintedProperty() {
            return new javafx.beans.property.SimpleStringProperty(quantityPrinted);
        }

        public javafx.beans.property.SimpleStringProperty printedByProperty() {
            return new javafx.beans.property.SimpleStringProperty(printedBy);
        }

        public javafx.beans.property.SimpleStringProperty printedAtProperty() {
            return new javafx.beans.property.SimpleStringProperty(printedAt);
        }

        public javafx.beans.property.SimpleStringProperty languageCodeProperty() {
            return new javafx.beans.property.SimpleStringProperty(languageCode);
        }

        public javafx.beans.property.SimpleStringProperty templateNameProperty() {
            return new javafx.beans.property.SimpleStringProperty(templateName);
        }

        private String snapshotText() {
            return snapshotText;
        }
    }

    private record PackagingThresholds(double sugarLow, double sugarMedium, double saltLow, double saltMedium,
            double fatLow, double fatMedium) {
    }

    private static final class PackagingRepository {
        List<PackagingTemplate> fetchTemplates() {
            List<PackagingTemplate> templates = new ArrayList<>();
            try (Connection conn = DatabaseConnection.getConnection();
                    PreparedStatement stmt = conn.prepareStatement(
                            "SELECT id, template_code, template_name, template_type, width_text, height_text, margin_text, orientation, layout_definition FROM packaging_label_templates ORDER BY is_default DESC, template_name")) {
                ResultSet rs = stmt.executeQuery();
                while (rs.next()) {
                    templates.add(new PackagingTemplate(rs.getLong(1), rs.getString(2), rs.getString(3),
                            rs.getString(4),
                            rs.getString(5), rs.getString(6), rs.getString(7), rs.getString(8), rs.getString(9)));
                }
            } catch (SQLException ex) {
                return List.of();
            }
            return templates;
        }

        List<PackagingLabelSize> fetchSizes() {
            List<PackagingLabelSize> sizes = new ArrayList<>();
            try (Connection conn = DatabaseConnection.getConnection();
                    PreparedStatement stmt = conn.prepareStatement(
                            "SELECT id, size_code, label_name, width_mm, height_mm, margin_mm, orientation FROM packaging_label_sizes ORDER BY is_default DESC, label_name")) {
                ResultSet rs = stmt.executeQuery();
                while (rs.next()) {
                    sizes.add(new PackagingLabelSize(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getDouble(4),
                            rs.getDouble(5), rs.getDouble(6), rs.getString(7)));
                }
            } catch (SQLException ex) {
                return List.of();
            }
            return sizes;
        }

        List<HistoryRow> fetchHistory(int limit) {
            List<HistoryRow> rows = new ArrayList<>();
            try (Connection conn = DatabaseConnection.getConnection();
                    PreparedStatement stmt = conn.prepareStatement(
                            "SELECT id, product_name, batch_number, label_type, quantity_printed, printed_by, DATE_FORMAT(printed_at, '%d/%m/%Y %H:%i:%s'), language_code, template_name, snapshot_text FROM packaging_print_history ORDER BY printed_at DESC LIMIT ?")) {
                stmt.setInt(1, limit);
                ResultSet rs = stmt.executeQuery();
                while (rs.next()) {
                    rows.add(new HistoryRow(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4),
                            String.valueOf(rs.getInt(5)), rs.getString(6), rs.getString(7), rs.getString(8),
                            rs.getString(9),
                            rs.getString(10)));
                }
            } catch (SQLException ex) {
                return List.of();
            }
            return rows;
        }

        void insertHistory(Properties snapshot) {
            try (Connection conn = DatabaseConnection.getConnection();
                    PreparedStatement stmt = conn.prepareStatement(
                            "INSERT INTO packaging_print_history (product_id, product_code, product_name, batch_number, label_type, quantity_printed, copies_printed, language_code, template_name, printer_name, printed_by, snapshot_text) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                String productId = snapshot.getProperty("productId", "");
                if (productId.isBlank()) {
                    stmt.setObject(1, null);
                } else {
                    stmt.setLong(1, Long.parseLong(productId));
                }
                stmt.setString(2, snapshot.getProperty("productCode", ""));
                stmt.setString(3, snapshot.getProperty("productName", ""));
                stmt.setString(4, snapshot.getProperty("batchNumber", ""));
                stmt.setString(5, snapshot.getProperty("labelType", "Retail Label"));
                stmt.setInt(6, Integer.parseInt(snapshot.getProperty("quantityPrinted", "1")));
                stmt.setInt(7, Integer.parseInt(snapshot.getProperty("copiesPrinted", "1")));
                stmt.setString(8, snapshot.getProperty("language", "English only"));
                stmt.setString(9, snapshot.getProperty("templateName", "Retail Label"));
                stmt.setString(10, snapshot.getProperty("printerName", ""));
                stmt.setString(11, snapshot.getProperty("printedBy", ""));
                stmt.setString(12, serialize(snapshot));
                stmt.executeUpdate();
            } catch (SQLException ex) {
                // best effort audit trail
            }
        }

        void upsertTemplate(PackagingTemplate template) {
            try (Connection conn = DatabaseConnection.getConnection();
                    PreparedStatement stmt = conn.prepareStatement(
                            "INSERT INTO packaging_label_templates (template_code, template_name, template_type, width_text, height_text, margin_text, orientation, layout_definition, is_default, created_by, updated_by) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0, ?, ?) ON DUPLICATE KEY UPDATE template_name = VALUES(template_name), template_type = VALUES(template_type), width_text = VALUES(width_text), height_text = VALUES(height_text), margin_text = VALUES(margin_text), orientation = VALUES(orientation), layout_definition = VALUES(layout_definition), updated_by = VALUES(updated_by), updated_at = CURRENT_TIMESTAMP")) {
                stmt.setString(1, template.templateCode());
                stmt.setString(2, template.templateName());
                stmt.setString(3, template.type());
                stmt.setString(4, template.widthText());
                stmt.setString(5, template.heightText());
                stmt.setString(6, template.marginText());
                stmt.setString(7, template.orientation());
                stmt.setString(8, template.layoutDefinition());
                stmt.setObject(9, null);
                stmt.setObject(10, null);
                stmt.executeUpdate();
            } catch (SQLException ex) {
                // best effort
            }
        }

        void saveThresholds(PackagingThresholds thresholds) {
            try (Connection conn = DatabaseConnection.getConnection();
                    PreparedStatement stmt = conn.prepareStatement(
                            "INSERT INTO packaging_nutrition_thresholds (metric_name, low_max, medium_max, high_max) VALUES ('SUGAR', ?, ?, 9999), ('SALT', ?, ?, 9999), ('FAT', ?, ?, 9999) ON DUPLICATE KEY UPDATE low_max = VALUES(low_max), medium_max = VALUES(medium_max), high_max = VALUES(high_max), updated_at = CURRENT_TIMESTAMP")) {
                stmt.setDouble(1, thresholds.sugarLow());
                stmt.setDouble(2, thresholds.sugarMedium());
                stmt.setDouble(3, thresholds.saltLow());
                stmt.setDouble(4, thresholds.saltMedium());
                stmt.setDouble(5, thresholds.fatLow());
                stmt.setDouble(6, thresholds.fatMedium());
                stmt.executeUpdate();
            } catch (SQLException ex) {
                // best effort
            }
        }

        Optional<PackagingThresholds> fetchThresholds() {
            try (Connection conn = DatabaseConnection.getConnection();
                    PreparedStatement stmt = conn.prepareStatement(
                            "SELECT metric_name, low_max, medium_max FROM packaging_nutrition_thresholds ORDER BY metric_name")) {
                ResultSet rs = stmt.executeQuery();
                double sugarLow = 5, sugarMedium = 12, saltLow = 0.3, saltMedium = 1, fatLow = 3, fatMedium = 8;
                while (rs.next()) {
                    String metric = rs.getString(1);
                    double low = rs.getDouble(2);
                    double medium = rs.getDouble(3);
                    if ("SUGAR".equalsIgnoreCase(metric)) {
                        sugarLow = low;
                        sugarMedium = medium;
                    } else if ("SALT".equalsIgnoreCase(metric)) {
                        saltLow = low;
                        saltMedium = medium;
                    } else if ("FAT".equalsIgnoreCase(metric)) {
                        fatLow = low;
                        fatMedium = medium;
                    }
                }
                return Optional
                        .of(new PackagingThresholds(sugarLow, sugarMedium, saltLow, saltMedium, fatLow, fatMedium));
            } catch (SQLException ex) {
                return Optional.empty();
            }
        }

        private String serialize(Properties props) {
            try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                props.store(output, "packaging-history");
                return output.toString();
            } catch (IOException ex) {
                return "";
            }
        }
    }
}