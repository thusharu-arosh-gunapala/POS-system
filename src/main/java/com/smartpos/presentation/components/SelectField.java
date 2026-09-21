package com.smartpos.presentation.components;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Reusable select/dropdown field component
 */
public class SelectField extends VBox {
    private Label label;
    private ComboBox<String> comboBox;
    private boolean required = false;

    public SelectField(String labelText) {
        this(labelText, false);
    }

    public SelectField(String labelText, boolean required) {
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

        comboBox = new ComboBox<>();
        comboBox.setStyle("-fx-padding: 8; -fx-font-size: 12;");
        comboBox.setPrefHeight(35);
        comboBox.setEditable(true);

        this.getChildren().addAll(label, comboBox);
        VBox.setVgrow(comboBox, Priority.ALWAYS);
    }

    public ComboBox<String> getComboBox() {
        return comboBox;
    }

    public void setItems(ObservableList<String> items) {
        comboBox.setItems(items);
    }

    public void setItems(String... items) {
        comboBox.setItems(FXCollections.observableArrayList(items));
    }

    public String getValue() {
        return comboBox.getValue();
    }

    public void setValue(String value) {
        comboBox.setValue(value);
    }

    public void clear() {
        comboBox.setValue(null);
    }

    public boolean validate() {
        if (required && (comboBox.getValue() == null || comboBox.getValue().isEmpty())) {
            comboBox.setStyle("-fx-control-inner-background: #ffe6e6; -fx-border-color: red;");
            return false;
        }
        comboBox.setStyle("");
        return true;
    }

    public ObservableList<String> getItems() {
        return comboBox.getItems();
    }
}
