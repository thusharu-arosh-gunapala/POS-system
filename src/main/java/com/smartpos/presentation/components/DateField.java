package com.smartpos.presentation.components;

import javafx.geometry.Insets;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import java.time.LocalDate;

/**
 * Reusable date field component with label and date picker
 */
public class DateField extends VBox {
    private Label label;
    private DatePicker datePicker;
    private boolean required = false;

    public DateField(String labelText) {
        this(labelText, false);
    }

    public DateField(String labelText, boolean required) {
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

        datePicker = new DatePicker(LocalDate.now());
        datePicker.setStyle("-fx-padding: 8; -fx-font-size: 12;");
        datePicker.setPrefHeight(35);

        this.getChildren().addAll(label, datePicker);
        VBox.setVgrow(datePicker, Priority.ALWAYS);
    }

    public DatePicker getDatePicker() {
        return datePicker;
    }

    public LocalDate getValue() {
        return datePicker.getValue();
    }

    public void setValue(LocalDate date) {
        datePicker.setValue(date != null ? date : LocalDate.now());
    }

    public void clear() {
        datePicker.setValue(LocalDate.now());
    }

    public boolean validate() {
        if (required && datePicker.getValue() == null) {
            datePicker.setStyle("-fx-control-inner-background: #ffe6e6; -fx-border-color: red;");
            return false;
        }
        datePicker.setStyle("");
        return true;
    }
}
