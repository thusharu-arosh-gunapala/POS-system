package com.smartpos.presentation.components;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;

/**
 * Reusable action buttons component for common form actions
 */
public class ActionButtons extends HBox {
    private Button saveButton;
    private Button clearButton;
    private Button deleteButton;
    private Button closeButton;
    private Button printButton;
    private Button exportButton;

    public ActionButtons() {
        this.setSpacing(10);
        this.setPadding(new Insets(10));
        this.setAlignment(Pos.CENTER_RIGHT);
    }

    public Button addSaveButton(Runnable action) {
        saveButton = createButton("Save", "#28a745", action);
        this.getChildren().add(saveButton);
        return saveButton;
    }

    public Button addClearButton(Runnable action) {
        clearButton = createButton("Clear", "#6c757d", action);
        this.getChildren().add(clearButton);
        return clearButton;
    }

    public Button addDeleteButton(Runnable action) {
        deleteButton = createButton("Delete", "#dc3545", action);
        this.getChildren().add(deleteButton);
        return deleteButton;
    }

    public Button addCloseButton(Runnable action) {
        closeButton = createButton("Close", "#6c757d", action);
        this.getChildren().add(closeButton);
        return closeButton;
    }

    public Button addPrintButton(Runnable action) {
        printButton = createButton("Print", "#17a2b8", action);
        this.getChildren().add(printButton);
        return printButton;
    }

    public Button addExportButton(Runnable action) {
        exportButton = createButton("Export", "#ffc107", action);
        this.getChildren().add(exportButton);
        return exportButton;
    }

    public Button addCustomButton(String label, String color, Runnable action) {
        Button button = createButton(label, color, action);
        this.getChildren().add(button);
        return button;
    }

    private Button createButton(String label, String color, Runnable action) {
        Button button = new Button(label);
        button.setStyle("-fx-padding: 10 20; -fx-font-size: 12; -fx-font-weight: bold; " +
                "-fx-background-color: " + color + "; -fx-text-fill: white; -fx-cursor: hand;");
        button.setMinWidth(100);

        if (action != null) {
            button.setOnAction(e -> action.run());
        }

        button.setOnMouseEntered(e -> button.setStyle(button.getStyle() + "; -fx-opacity: 0.8;"));
        button.setOnMouseExited(e -> button.setStyle(button.getStyle().replace("; -fx-opacity: 0.8;", "")));

        return button;
    }

    public Button getSaveButton() {
        return saveButton;
    }

    public Button getClearButton() {
        return clearButton;
    }

    public Button getDeleteButton() {
        return deleteButton;
    }

    public Button getCloseButton() {
        return closeButton;
    }

    public Button getPrintButton() {
        return printButton;
    }

    public Button getExportButton() {
        return exportButton;
    }
}
