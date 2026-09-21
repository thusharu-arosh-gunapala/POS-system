package com.smartpos.presentation.components;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/**
 * Reusable summary box component for displaying summary metrics
 */
public class SummaryBox extends VBox {
    private Label titleLabel;
    private Label valueLabel;

    public SummaryBox(String title, String initialValue) {
        this(title, initialValue, "#007bff");
    }

    public SummaryBox(String title, String initialValue, String backgroundColor) {
        this.setStyle("-fx-border-color: #ddd; -fx-border-radius: 5; -fx-background-color: " + backgroundColor +
                "; -fx-background-radius: 5;");
        this.setPadding(new Insets(15));
        this.setSpacing(8);
        this.setAlignment(Pos.CENTER);
        this.setMinWidth(150);

        titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-size: 12; -fx-text-fill: white; -fx-opacity: 0.7;");

        valueLabel = new Label(initialValue);
        valueLabel.setStyle("-fx-font-size: 24; -fx-font-weight: bold; -fx-text-fill: white;");

        this.getChildren().addAll(titleLabel, valueLabel);
    }

    public void setValue(String value) {
        valueLabel.setText(value);
    }

    public void setTitle(String title) {
        titleLabel.setText(title);
    }

    public String getValue() {
        return valueLabel.getText();
    }

    public String getTitle() {
        return titleLabel.getText();
    }
}
