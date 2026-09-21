package com.smartpos.presentation.components;

import javafx.geometry.Insets;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Reusable main application layout component
 */
public class AppLayout extends BorderPane {
    private TopMenuBar topMenuBar;
    private ReportSidebar sidebar;
    private VBox mainContent;

    public AppLayout(String appTitle) {
        this.setStyle("-fx-background-color: #ffffff;");

        // Top menu bar
        topMenuBar = new TopMenuBar(appTitle);
        this.setTop(topMenuBar);

        // Main content area
        mainContent = new VBox();
        mainContent.setPadding(new Insets(10));
        mainContent.setSpacing(10);
        mainContent.setStyle("-fx-background-color: #f5f5f5;");

        this.setCenter(mainContent);
    }

    public AppLayout(String appTitle, boolean withSidebar) {
        this(appTitle);

        if (withSidebar) {
            sidebar = new ReportSidebar();
            this.setLeft(sidebar);
        }
    }

    public TopMenuBar getTopMenuBar() {
        return topMenuBar;
    }

    public ReportSidebar getSidebar() {
        return sidebar;
    }

    public VBox getMainContent() {
        return mainContent;
    }

    public void setMainContent(javafx.scene.Node content) {
        mainContent.getChildren().clear();
        mainContent.getChildren().add(content);
        VBox.setVgrow(content, Priority.ALWAYS);
    }

    public void addToMainContent(javafx.scene.Node content) {
        mainContent.getChildren().add(content);
    }

    public void clearMainContent() {
        mainContent.getChildren().clear();
    }
}
