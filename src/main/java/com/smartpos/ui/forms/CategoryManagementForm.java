package com.smartpos.ui.forms;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import com.smartpos.model.Category;
import com.smartpos.dao.CategoryDAO;
import java.util.List;

/**
 * Category Management Form
 * UI for adding, updating, deleting, and searching categories
 * Professional POS-style layout with JavaFX
 */
public class CategoryManagementForm {

    private Stage stage;
    private CategoryDAO categoryDAO;
    private TableView<Category> categoryTable;
    private TextField categoryNameField;
    private TextArea descriptionField;
    private ComboBox<String> statusCombo;
    private TextField searchField;
    private Category selectedCategory = null;

    // Styling constants
    private static final String BUTTON_STYLE = "-fx-font-size: 12px; -fx-padding: 8px 15px; -fx-cursor: hand;";
    private static final String ADD_BUTTON_STYLE = BUTTON_STYLE
            + "-fx-background-color: #4CAF50; -fx-text-fill: white;";
    private static final String UPDATE_BUTTON_STYLE = BUTTON_STYLE
            + "-fx-background-color: #2196F3; -fx-text-fill: white;";
    private static final String DELETE_BUTTON_STYLE = BUTTON_STYLE
            + "-fx-background-color: #f44336; -fx-text-fill: white;";
    private static final String CLEAR_BUTTON_STYLE = BUTTON_STYLE
            + "-fx-background-color: #9E9E9E; -fx-text-fill: white;";

    public CategoryManagementForm() {
        this.categoryDAO = new CategoryDAO();
    }

    /**
     * Display the category management form
     * 
     * @param parentStage Parent stage
     */
    public void show(Stage parentStage) {
        this.stage = parentStage;

        BorderPane root = new BorderPane();

        // Title
        VBox titleBox = createTitleBox();
        root.setTop(titleBox);

        // Main content - Split between form and table
        HBox mainContent = createMainContent();
        root.setCenter(mainContent);

        // Set scene
        Scene scene = new Scene(root, 1000, 700);
        stage.setTitle("Category Management");
        stage.setScene(scene);
        stage.show();

        // Load initial data
        loadCategoryTable();
    }

    /**
     * Create title section
     */
    private VBox createTitleBox() {
        VBox vbox = new VBox();
        vbox.setStyle("-fx-background-color: #2C3E50; -fx-padding: 15;");
        Label title = new Label("Category Management");
        title.setStyle("-fx-font-size: 24px; -fx-text-fill: white; -fx-font-weight: bold;");
        vbox.getChildren().add(title);
        return vbox;
    }

    /**
     * Create main content area with form and table
     */
    private HBox createMainContent() {
        HBox mainContent = new HBox(15);
        mainContent.setPadding(new Insets(15));

        // Left side - Form
        VBox formSection = createFormSection();
        formSection.setPrefWidth(350);

        // Right side - Table
        VBox tableSection = createTableSection();
        HBox.setHgrow(tableSection, Priority.ALWAYS);

        mainContent.getChildren().addAll(formSection,
                new Separator(Separator.class.isInstance(null) ? javafx.geometry.Orientation.VERTICAL
                        : javafx.geometry.Orientation.VERTICAL),
                tableSection);

        return mainContent;
    }

    /**
     * Create form section with input fields
     */
    private VBox createFormSection() {
        VBox formBox = new VBox(12);
        formBox.setStyle("-fx-border-color: #BDC3C7; -fx-border-radius: 5; -fx-padding: 15;");

        // Category Name
        Label nameLabel = new Label("Category Name *");
        nameLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: bold;");
        categoryNameField = new TextField();
        categoryNameField.setPromptText("Enter category name");

        // Description
        Label descLabel = new Label("Description");
        descLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: bold;");
        descriptionField = new TextArea();
        descriptionField.setPromptText("Enter description (optional)");
        descriptionField.setWrapText(true);
        descriptionField.setPrefRowCount(4);
        descriptionField.setStyle("-fx-control-inner-background: #f5f5f5;");

        // Status
        Label statusLabel = new Label("Status *");
        statusLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: bold;");
        statusCombo = new ComboBox<>();
        statusCombo.getItems().addAll("Active", "Inactive");
        statusCombo.setValue("Active");
        statusCombo.setPrefWidth(Double.MAX_VALUE);

        // Search section
        Label searchLabel = new Label("Search Category");
        searchLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: bold;");
        searchField = new TextField();
        searchField.setPromptText("Search by name or ID...");

        Button searchBtn = new Button("🔍 Search");
        searchBtn.setStyle(BUTTON_STYLE + "-fx-background-color: #FF9800; -fx-text-fill: white;");
        searchBtn.setPrefWidth(Double.MAX_VALUE);
        searchBtn.setOnAction(e -> searchCategory());

        // Buttons
        HBox buttonBox1 = new HBox(10);
        buttonBox1.setPrefWidth(Double.MAX_VALUE);

        Button addBtn = new Button("➕ Add");
        addBtn.setStyle(ADD_BUTTON_STYLE);
        addBtn.setPrefWidth(Double.MAX_VALUE);
        addBtn.setOnAction(e -> addCategory());

        Button updateBtn = new Button("✏️ Update");
        updateBtn.setStyle(UPDATE_BUTTON_STYLE);
        updateBtn.setPrefWidth(Double.MAX_VALUE);
        updateBtn.setOnAction(e -> updateCategory());

        buttonBox1.getChildren().addAll(addBtn, updateBtn);

        HBox buttonBox2 = new HBox(10);
        buttonBox2.setPrefWidth(Double.MAX_VALUE);

        Button deleteBtn = new Button("🗑️ Delete");
        deleteBtn.setStyle(DELETE_BUTTON_STYLE);
        deleteBtn.setPrefWidth(Double.MAX_VALUE);
        deleteBtn.setOnAction(e -> deleteCategory());

        Button clearBtn = new Button("🔄 Clear");
        clearBtn.setStyle(CLEAR_BUTTON_STYLE);
        clearBtn.setPrefWidth(Double.MAX_VALUE);
        clearBtn.setOnAction(e -> clearForm());

        buttonBox2.getChildren().addAll(deleteBtn, clearBtn);

        formBox.getChildren().addAll(
                nameLabel, categoryNameField,
                descLabel, descriptionField,
                statusLabel, statusCombo,
                new Separator(),
                searchLabel, searchField, searchBtn,
                new Separator(),
                buttonBox1, buttonBox2);

        return formBox;
    }

    /**
     * Create table section
     */
    private VBox createTableSection() {
        VBox tableBox = new VBox(10);
        tableBox.setStyle("-fx-border-color: #BDC3C7; -fx-border-radius: 5; -fx-padding: 15;");

        Label tableLabel = new Label("Category List");
        tableLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");

        // Create table
        categoryTable = new TableView<>();
        categoryTable.setStyle("-fx-font-size: 11px;");

        // Create columns
        TableColumn<Category, Integer> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getCategoryId()));
        idCol.setPrefWidth(50);

        TableColumn<Category, String> nameCol = new TableColumn<>("Category Name");
        nameCol.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getCategoryName()));
        nameCol.setPrefWidth(150);

        TableColumn<Category, String> descCol = new TableColumn<>("Description");
        descCol.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getDescription()));
        descCol.setPrefWidth(180);

        TableColumn<Category, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getStatus()));
        statusCol.setPrefWidth(100);

        categoryTable.getColumns().addAll(idCol, nameCol, descCol, statusCol);

        // Double-click to select
        categoryTable.setRowFactory(tv -> {
            TableRow<Category> row = new TableRow<Category>() {
                @Override
                protected void updateItem(Category item, boolean empty) {
                    super.updateItem(item, empty);
                }
            };
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 1 && !row.isEmpty()) {
                    selectedCategory = row.getItem();
                    populateFormFields(selectedCategory);
                }
            });
            return row;
        });

        tableBox.getChildren().addAll(tableLabel, categoryTable);
        VBox.setVgrow(categoryTable, Priority.ALWAYS);

        return tableBox;
    }

    /**
     * Load all categories into table
     */
    private void loadCategoryTable() {
        try {
            List<Category> categories = categoryDAO.getAllCategories();
            categoryTable.getItems().clear();
            categoryTable.getItems().addAll(categories);
        } catch (Exception ex) {
            showError("Error loading categories: " + ex.getMessage());
        }
    }

    /**
     * Add new category
     */
    private void addCategory() {
        if (!validateForm()) {
            return;
        }

        String categoryName = categoryNameField.getText().trim();

        // Check for duplicate
        if (categoryDAO.isCategoryNameExists(categoryName)) {
            showError("Category name already exists!");
            return;
        }

        Category category = new Category(
                categoryName,
                descriptionField.getText().trim(),
                statusCombo.getValue());

        if (categoryDAO.addCategory(category)) {
            showSuccess("Category added successfully!");
            clearForm();
            loadCategoryTable();
        } else {
            showError("Failed to add category!");
        }
    }

    /**
     * Update selected category
     */
    private void updateCategory() {
        if (selectedCategory == null) {
            showError("Please select a category to update!");
            return;
        }

        if (!validateForm()) {
            return;
        }

        selectedCategory.setCategoryName(categoryNameField.getText().trim());
        selectedCategory.setDescription(descriptionField.getText().trim());
        selectedCategory.setStatus(statusCombo.getValue());

        if (categoryDAO.updateCategory(selectedCategory)) {
            showSuccess("Category updated successfully!");
            clearForm();
            loadCategoryTable();
            selectedCategory = null;
        } else {
            showError("Failed to update category!");
        }
    }

    /**
     * Delete selected category
     */
    private void deleteCategory() {
        if (selectedCategory == null) {
            showError("Please select a category to delete!");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirm Delete");
        alert.setHeaderText("Delete Category");
        alert.setContentText("Are you sure you want to delete this category?");

        if (alert.showAndWait().get() == ButtonType.OK) {
            if (categoryDAO.deleteCategory(selectedCategory.getCategoryId())) {
                showSuccess("Category deleted successfully!");
                clearForm();
                loadCategoryTable();
                selectedCategory = null;
            } else {
                showError("Failed to delete category!");
            }
        }
    }

    /**
     * Search categories
     */
    private void searchCategory() {
        String searchTerm = searchField.getText().trim();

        if (searchTerm.isEmpty()) {
            loadCategoryTable();
            return;
        }

        try {
            List<Category> results = categoryDAO.searchCategory(searchTerm);
            categoryTable.getItems().clear();
            categoryTable.getItems().addAll(results);
        } catch (Exception ex) {
            showError("Error searching categories: " + ex.getMessage());
        }
    }

    /**
     * Populate form with selected category data
     */
    private void populateFormFields(Category category) {
        categoryNameField.setText(category.getCategoryName());
        descriptionField.setText(category.getDescription() != null ? category.getDescription() : "");
        statusCombo.setValue(category.getStatus());
    }

    /**
     * Clear form fields
     */
    private void clearForm() {
        categoryNameField.clear();
        descriptionField.clear();
        statusCombo.setValue("Active");
        searchField.clear();
        selectedCategory = null;
    }

    /**
     * Validate form inputs
     */
    private boolean validateForm() {
        if (categoryNameField.getText().trim().isEmpty()) {
            showError("Category name is required!");
            return false;
        }

        if (statusCombo.getValue() == null) {
            showError("Status is required!");
            return false;
        }

        return true;
    }

    /**
     * Show error message
     */
    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * Show success message
     */
    private void showSuccess(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Success");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
