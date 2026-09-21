package com.smartpos.presentation.contacts;

import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import com.smartpos.presentation.components.*;

/**
 * Contacts Form
 * Purpose: Manage customer and supplier contacts
 */
public class ContactsForm extends BorderPane {
    private FormField searchField;
    private FormField nameField;
    private FormField addressField;
    private FormField telephoneField;
    private FormField mobileField;
    private FormField faxField;
    private FormField emailField;
    private FormField webField;
    private SelectField typeField;
    private DataTable contactsTable;
    private VBox imageUploadArea;
    private ActionButtons actionButtons;

    public ContactsForm() {
        this.setStyle("-fx-background-color: #f5f5f5;");

        // Header
        Label titleLabel = new Label("Contacts");
        titleLabel.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-padding: 15;");

        // Search section
        HBox searchSection = createSearchSection();

        // Contact details section
        HBox detailsSection = createDetailsSection();

        // Contacts table section
        VBox tableSection = createTableSection();

        // Footer buttons
        actionButtons = new ActionButtons();
        actionButtons.addCustomButton("Add New", "#28a745", this::addContact);
        actionButtons.addCustomButton("Edit", "#17a2b8", this::editContact);
        actionButtons.addDeleteButton(this::deleteContact);
        actionButtons.addClearButton(this::clearForm);

        // Main layout
        VBox mainContent = new VBox();
        mainContent.setSpacing(10);
        mainContent.setPadding(new Insets(15));
        mainContent.getChildren().addAll(titleLabel, searchSection, detailsSection, tableSection, actionButtons);

        this.setCenter(mainContent);
    }

    private HBox createSearchSection() {
        HBox searchBox = new HBox();
        searchBox.setSpacing(10);
        searchBox.setPadding(new Insets(10));
        searchBox.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 5;");

        searchField = new FormField("Search");
        searchField.setPromptText("Search by name or contact...");

        searchBox.getChildren().add(searchField);
        HBox.setHgrow(searchField, Priority.ALWAYS);

        return searchBox;
    }

    private HBox createDetailsSection() {
        HBox detailsBox = new HBox();
        detailsBox.setSpacing(15);
        detailsBox.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 5;");
        detailsBox.setPadding(new Insets(10));

        // Left side: Form fields
        VBox formSection = new VBox();
        formSection.setSpacing(10);

        GridPane grid = new GridPane();
        grid.setHgap(20);
        grid.setVgap(10);

        nameField = new FormField("Name", true);
        telephoneField = new FormField("Telephone");
        emailField = new FormField("Email");

        addressField = new FormField("Address");
        mobileField = new FormField("Mobile");
        webField = new FormField("Web");

        faxField = new FormField("Fax");
        typeField = new SelectField("Type", true);
        typeField.setItems("Customer", "Supplier", "Bank", "Employee", "Other");

        grid.add(nameField, 0, 0);
        grid.add(telephoneField, 1, 0);
        grid.add(emailField, 2, 0);

        grid.add(addressField, 0, 1);
        grid.add(mobileField, 1, 1);
        grid.add(webField, 2, 1);

        grid.add(faxField, 0, 2);
        grid.add(typeField, 1, 2);

        formSection.getChildren().add(grid);

        // Right side: Image upload
        imageUploadArea = new VBox();
        imageUploadArea.setStyle("-fx-border-color: #ddd; -fx-border-style: dashed; -fx-border-width: 2;" +
                "-fx-alignment: center; -fx-padding: 20;");
        imageUploadArea.setMinWidth(200);
        imageUploadArea.setMinHeight(200);

        Label uploadLabel = new Label("Image/Logo\nDrop here or click");
        uploadLabel.setStyle("-fx-font-size: 12; -fx-text-alignment: center;");
        imageUploadArea.getChildren().add(uploadLabel);

        detailsBox.getChildren().addAll(formSection, imageUploadArea);
        HBox.setHgrow(formSection, Priority.ALWAYS);

        return detailsBox;
    }

    private VBox createTableSection() {
        VBox section = new VBox();
        section.setSpacing(10);
        section.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 5;");
        section.setPadding(new Insets(10));

        Label tableTitle = new Label("Contacts List");
        tableTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 12;");

        contactsTable = new DataTable();
        contactsTable.addColumn("Name", 150);
        contactsTable.addColumn("Telephone", 120);
        contactsTable.addColumn("Address", 250);

        // Add sample data
        contactsTable.addRow("John Customer", "0300-1234567", "123 Main St");
        contactsTable.addRow("ABC Supplier", "0300-9876543", "456 Trade St");
        contactsTable.addRow("XYZ Bank", "0300-5555555", "789 Bank St");

        section.getChildren().addAll(tableTitle, contactsTable);
        VBox.setVgrow(contactsTable, Priority.ALWAYS);

        return section;
    }

    private void addContact() {
        if (nameField.validate() && typeField.validate()) {
            String name = nameField.getText();
            String telephone = telephoneField.getText();
            String address = addressField.getText();
            contactsTable.addRow(name, telephone, address);
            clearForm();
        }
    }

    private void editContact() {
        System.out.println("Edit contact functionality");
    }

    private void deleteContact() {
        System.out.println("Delete contact functionality");
    }

    private void clearForm() {
        searchField.clear();
        nameField.clear();
        addressField.clear();
        telephoneField.clear();
        mobileField.clear();
        faxField.clear();
        emailField.clear();
        webField.clear();
        typeField.clear();
    }
}
