package com.smartpos.presentation.components;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;

/**
 * Reusable top menu bar component for navigation and search
 */
public class TopMenuBar extends HBox {
    private TextField searchField;
    private HBox navigationBox;
    private HBox actionBox;

    public TopMenuBar(String title) {
        this.setStyle("-fx-background-color: #2c3e50; -fx-padding: 10; -fx-border-color: #34495e;");
        this.setSpacing(10);
        this.setAlignment(Pos.CENTER_LEFT);
        this.setPrefHeight(60);

        // Title
        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-text-fill: white;");

        // Navigation box (for menu items)
        navigationBox = new HBox();
        navigationBox.setSpacing(5);
        navigationBox.setStyle("-fx-alignment: center-left;");

        // Search box
        searchField = new TextField();
        searchField.setPromptText("Search...");
        searchField.setPrefWidth(200);
        searchField.setStyle("-fx-padding: 5; -fx-font-size: 12;");

        // Action box (for buttons)
        actionBox = new HBox();
        actionBox.setSpacing(5);
        actionBox.setStyle("-fx-alignment: center-right;");

        this.getChildren().addAll(titleLabel, navigationBox, searchField, actionBox);
        HBox.setHgrow(navigationBox, Priority.ALWAYS);
    }

    public TextField getSearchField() {
        return searchField;
    }

    public void addNavigationItem(String label, Runnable action) {
        Button btn = new Button(label);
        btn.setStyle("-fx-padding: 5 15; -fx-font-size: 12; -fx-background-color: transparent; " +
                "-fx-text-fill: white; -fx-cursor: hand;");
        btn.setOnAction(e -> action.run());
        navigationBox.getChildren().add(btn);
    }

    public void addActionButton(String label, Runnable action) {
        Button btn = new Button(label);
        btn.setStyle("-fx-padding: 8 15; -fx-font-size: 12; -fx-background-color: #3498db; " +
                "-fx-text-fill: white; -fx-cursor: hand;");
        btn.setOnAction(e -> action.run());
        actionBox.getChildren().add(btn);
    }

    public HBox getNavigationBox() {
        return navigationBox;
    }

    public HBox getActionBox() {
        return actionBox;
    }
}
