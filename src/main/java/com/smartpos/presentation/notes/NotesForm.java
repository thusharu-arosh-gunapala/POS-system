package com.smartpos.presentation.notes;

import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import com.smartpos.presentation.components.*;

/**
 * Notes Form
 * Purpose: Store and manage notes with attachments
 */
public class NotesForm extends BorderPane {
    private TabPane tabPane;
    private TextArea noteTextArea;
    private SelectField shareWithField;
    private DataTable attachmentsTable;
    private FormField fileNameField;
    private FormField fileTypeField;
    private FormField fileSizeField;
    private ActionButtons actionButtons;

    public NotesForm() {
        this.setStyle("-fx-background-color: #f5f5f5;");

        // Header
        Label titleLabel = new Label("Notes");
        titleLabel.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-padding: 15;");

        // Tab pane section
        tabPane = createTabPane();

        // Footer buttons
        actionButtons = new ActionButtons();
        actionButtons.addSaveButton(this::saveNote);
        actionButtons.addCustomButton("Add Attachment", "#17a2b8", this::addAttachment);
        actionButtons.addCustomButton("Clear", "#6c757d", this::clearNote);
        actionButtons.addCustomButton("Reset", "#ffc107", this::resetNote);

        // Main layout
        VBox mainContent = new VBox();
        mainContent.setSpacing(10);
        mainContent.setPadding(new Insets(15));
        mainContent.getChildren().addAll(titleLabel, tabPane, actionButtons);
        VBox.setVgrow(tabPane, Priority.ALWAYS);

        this.setCenter(mainContent);
    }

    private TabPane createTabPane() {
        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        // Note tab
        Tab noteTab = new Tab();
        noteTab.setText("Note");
        noteTab.setContent(createNoteTabContent());

        // Add New tab
        Tab addNewTab = new Tab();
        addNewTab.setText("Add New");
        addNewTab.setContent(createAddNewTabContent());

        tabs.getTabs().addAll(noteTab, addNewTab);

        return tabs;
    }

    private VBox createNoteTabContent() {
        VBox noteContent = new VBox();
        noteContent.setSpacing(10);
        noteContent.setPadding(new Insets(10));
        noteContent.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 5;");

        // Share with dropdown
        HBox shareBox = new HBox();
        shareBox.setSpacing(10);

        shareWithField = new SelectField("Share With");
        shareWithField.setItems("Only Me", "All Users", "Admins Only");
        shareWithField.setValue("Only Me");

        shareBox.getChildren().add(shareWithField);
        HBox.setHgrow(shareWithField, Priority.ALWAYS);

        // Text area for note
        noteTextArea = new TextArea();
        noteTextArea.setWrapText(true);
        noteTextArea.setStyle("-fx-padding: 10; -fx-font-size: 12; -fx-control-inner-background: #f9f9f9;");
        noteTextArea.setPrefHeight(200);

        // Attachments section
        VBox attachmentSection = createAttachmentSection();

        noteContent.getChildren().addAll(shareBox, new Label("Note Content:"), noteTextArea, attachmentSection);
        VBox.setVgrow(noteTextArea, Priority.ALWAYS);
        VBox.setVgrow(attachmentSection, Priority.ALWAYS);

        return noteContent;
    }

    private VBox createAddNewTabContent() {
        VBox addNewContent = new VBox();
        addNewContent.setSpacing(10);
        addNewContent.setPadding(new Insets(10));
        addNewContent.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 5;");

        Label addNewLabel = new Label("Create New Note");
        addNewLabel.setStyle("-fx-font-size: 14; -fx-font-weight: bold;");

        TextArea newNoteArea = new TextArea();
        newNoteArea.setWrapText(true);
        newNoteArea.setPromptText("Start typing your new note here...");
        newNoteArea.setStyle("-fx-padding: 10; -fx-font-size: 12; -fx-control-inner-background: #f9f9f9;");

        addNewContent.getChildren().addAll(addNewLabel, newNoteArea);
        VBox.setVgrow(newNoteArea, Priority.ALWAYS);

        return addNewContent;
    }

    private VBox createAttachmentSection() {
        VBox section = new VBox();
        section.setSpacing(10);
        section.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 5;");
        section.setPadding(new Insets(10));

        Label attachmentTitle = new Label("Attachments");
        attachmentTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 12;");

        // File details grid
        GridPane fileGrid = new GridPane();
        fileGrid.setHgap(15);
        fileGrid.setVgap(10);

        fileNameField = new FormField("File Name");
        fileTypeField = new FormField("File Type");
        fileSizeField = new FormField("File Size");

        fileNameField.setEditable(false);
        fileTypeField.setEditable(false);
        fileSizeField.setEditable(false);

        fileGrid.add(fileNameField, 0, 0);
        fileGrid.add(fileTypeField, 1, 0);
        fileGrid.add(fileSizeField, 2, 0);

        // Attachments table
        attachmentsTable = new DataTable();
        attachmentsTable.addColumn("File Name", 150);
        attachmentsTable.addColumn("File Type", 100);
        attachmentsTable.addColumn("File Size", 100);

        // Add sample data
        attachmentsTable.addRow("document.pdf", "PDF", "256 KB");

        section.getChildren().addAll(attachmentTitle, fileGrid, attachmentsTable);
        VBox.setVgrow(attachmentsTable, Priority.ALWAYS);

        return section;
    }

    private void saveNote() {
        String noteContent = noteTextArea.getText();
        String sharedWith = shareWithField.getValue();
        System.out.println("Note saved! Shared with: " + sharedWith);
    }

    private void addAttachment() {
        System.out.println("Add attachment functionality");
        // Add sample attachment to table
        attachmentsTable.addRow("newfile.docx", "DOCX", "512 KB");
    }

    private void clearNote() {
        noteTextArea.clear();
        shareWithField.setValue("Only Me");
        attachmentsTable.clearData();
    }

    private void resetNote() {
        noteTextArea.clear();
        shareWithField.setValue("Only Me");
        attachmentsTable.clearData();
        fileNameField.clear();
        fileTypeField.clear();
        fileSizeField.clear();
    }
}
