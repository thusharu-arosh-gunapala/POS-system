package com.smartpos.presentation.components;

import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Reusable collapsible sidebar for reports
 */
public class ReportSidebar extends VBox {
    private ScrollPane scrollPane;
    private VBox contentBox;

    public ReportSidebar() {
        this.setStyle("-fx-background-color: #f5f5f5; -fx-border-color: #ddd;");
        this.setMinWidth(250);
        this.setMaxWidth(350);
        this.setPadding(new Insets(10));

        Label titleLabel = new Label("REPORT CENTER");
        titleLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 14; -fx-text-fill: #2c3e50;");
        titleLabel.setPadding(new Insets(0, 0, 10, 0));

        contentBox = new VBox();
        contentBox.setSpacing(5);
        contentBox.setStyle("-fx-background-color: #f5f5f5;");

        scrollPane = new ScrollPane(contentBox);
        scrollPane.setStyle("-fx-control-inner-background: #f5f5f5;");
        scrollPane.setFitToWidth(true);

        this.getChildren().addAll(titleLabel, scrollPane);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);
    }

    public void addSection(String sectionTitle, String... reportItems) {
        VBox sectionBox = new VBox();
        sectionBox.setSpacing(5);
        sectionBox.setPadding(new Insets(5));
        sectionBox.setStyle("-fx-border-color: #ddd; -fx-border-width: 0 0 1 0;");

        Label sectionLabel = new Label(sectionTitle);
        sectionLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 12; -fx-text-fill: #2c3e50;");
        sectionBox.getChildren().add(sectionLabel);

        for (String reportItem : reportItems) {
            Label reportLabel = new Label("• " + reportItem);
            reportLabel.setStyle("-fx-font-size: 11; -fx-text-fill: #555; -fx-cursor: hand; -fx-padding: 5;");
            reportLabel.setOnMouseEntered(
                    e -> reportLabel.setStyle("-fx-font-size: 11; -fx-text-fill: #007bff; -fx-cursor: hand; " +
                            "-fx-padding: 5; -fx-underline: true;"));
            reportLabel.setOnMouseExited(e -> reportLabel
                    .setStyle("-fx-font-size: 11; -fx-text-fill: #555; -fx-cursor: hand; -fx-padding: 5;"));
            sectionBox.getChildren().add(reportLabel);
        }

        contentBox.getChildren().add(sectionBox);
    }

    public void addCollapsibleSection(String sectionTitle, String... reportItems) {
        TitledPane titledPane = new TitledPane();
        titledPane.setText(sectionTitle);
        titledPane.setCollapsible(true);
        titledPane.setExpanded(true);
        titledPane.setStyle("-fx-font-weight: bold;");

        VBox itemBox = new VBox();
        itemBox.setSpacing(5);
        itemBox.setPadding(new Insets(5));

        for (String reportItem : reportItems) {
            Label reportLabel = new Label("• " + reportItem);
            reportLabel.setStyle("-fx-font-size: 11; -fx-text-fill: #555; -fx-cursor: hand; -fx-padding: 5;");
            reportLabel.setOnMouseEntered(
                    e -> reportLabel.setStyle("-fx-font-size: 11; -fx-text-fill: #007bff; -fx-cursor: hand; " +
                            "-fx-padding: 5; -fx-underline: true;"));
            reportLabel.setOnMouseExited(e -> reportLabel
                    .setStyle("-fx-font-size: 11; -fx-text-fill: #555; -fx-cursor: hand; -fx-padding: 5;"));
            itemBox.getChildren().add(reportLabel);
        }

        titledPane.setContent(itemBox);
        contentBox.getChildren().add(titledPane);
    }

    public VBox getContentBox() {
        return contentBox;
    }
}
