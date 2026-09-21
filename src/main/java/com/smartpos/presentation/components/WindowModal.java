package com.smartpos.presentation.components;

import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

/**
 * Reusable modal window component
 */
public class WindowModal extends Stage {
    private VBox contentPane;
    private BorderPane root;

    public WindowModal(String title, int width, int height) {
        this.setTitle(title);
        this.initModality(Modality.APPLICATION_MODAL);
        this.setWidth(width);
        this.setHeight(height);
        this.setResizable(true);

        root = new BorderPane();
        root.setPadding(new Insets(10));
        root.setStyle("-fx-background-color: #ffffff;");

        // Header
        HBox header = new HBox();
        header.setStyle("-fx-background-color: #f8f9fa; -fx-border-color: #e0e0e0; -fx-border-width: 0 0 1 0;");
        header.setPadding(new Insets(15));

        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-size: 16; -fx-font-weight: bold;");
        header.getChildren().add(titleLabel);
        HBox.setHgrow(header, Priority.ALWAYS);

        root.setTop(header);

        // Content pane
        contentPane = new VBox();
        contentPane.setPadding(new Insets(15));
        contentPane.setSpacing(10);

        root.setCenter(contentPane);

        Scene scene = new Scene(root);
        this.setScene(scene);
    }

    public VBox getContentPane() {
        return contentPane;
    }

    public void setContent(javafx.scene.Node content) {
        contentPane.getChildren().clear();
        contentPane.getChildren().add(content);
        VBox.setVgrow(content, Priority.ALWAYS);
    }

    public void addContent(javafx.scene.Node node) {
        contentPane.getChildren().add(node);
    }

    public void setFooter(javafx.scene.Node footer) {
        root.setBottom(footer);
    }

    public void showAndWait() {
        super.showAndWait();
    }
}
