package com.smartpos.presentation.components;

import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Reusable form field component with label and text field
 */
public class FormField extends VBox {
    private Label label;
    private TextField textField;
    private String fieldValue;
    private boolean required = false;

    public FormField(String labelText) {
        this(labelText, false);
    }

    public FormField(String labelText, boolean required) {
        this.required = required;
        this.setSpacing(5);
        this.setPadding(new Insets(10));
        this.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 5;");

        label = new Label(labelText);
        label.setStyle("-fx-font-weight: bold; -fx-font-size: 12;");
        if (required) {
            label.setText(labelText + " *");
            label.setStyle("-fx-font-weight: bold; -fx-font-size: 12; -fx-text-fill: red;");
        }

        textField = new TextField();
        textField.setStyle("-fx-padding: 8; -fx-font-size: 12; -fx-control-inner-background: #f9f9f9;");
        textField.setPrefHeight(35);

        this.getChildren().addAll(label, textField);
        VBox.setVgrow(textField, Priority.ALWAYS);
    }

    public TextField getTextField() {
        return textField;
    }

    public String getText() {
        return textField.getText();
    }

    public void setText(String text) {
        textField.setText(text != null ? text : "");
    }

    public void setPromptText(String prompt) {
        textField.setPromptText(prompt);
    }

    public void setEditable(boolean editable) {
        textField.setEditable(editable);
    }

    public void clear() {
        textField.clear();
    }

    public boolean validate() {
        if (required && (textField.getText() == null || textField.getText().trim().isEmpty())) {
            textField.setStyle("-fx-control-inner-background: #ffe6e6; -fx-border-color: red;");
            return false;
        }
        textField.setStyle("-fx-control-inner-background: #f9f9f9;");
        return true;
    }

    public boolean isRequired() {
        return required;
    }
}
