package com.smartpos.presentation.components;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Reusable report filter panel component
 */
public class ReportFilterPanel extends VBox {
    private GridPane filterGrid;
    private ActionButtons actionButtons;
    private VBox summaryBox;

    public ReportFilterPanel() {
        this.setPadding(new Insets(15));
        this.setSpacing(15);
        this.setStyle("-fx-background-color: #ffffff; -fx-border-color: #e0e0e0;");

        // Title
        Label title = new Label("Report Filters");
        title.setStyle("-fx-font-size: 14; -fx-font-weight: bold;");

        // Filter grid
        filterGrid = new GridPane();
        filterGrid.setHgap(20);
        filterGrid.setVgap(15);
        filterGrid.setPadding(new Insets(10));
        filterGrid.setStyle("-fx-border-color: #f0f0f0; -fx-border-radius: 5;");

        // Summary cards box
        summaryBox = new VBox();
        summaryBox.setSpacing(15);
        summaryBox.setStyle("-fx-padding: 10;");

        // Action buttons
        actionButtons = new ActionButtons();
        actionButtons.setAlignment(Pos.CENTER_RIGHT);

        // Scroll pane for filters
        ScrollPane scrollPane = new ScrollPane(filterGrid);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-control-inner-background: #f9f9f9;");

        this.getChildren().addAll(title, scrollPane, summaryBox, actionButtons);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);
    }

    public void addFilterField(String label, javafx.scene.Node field, int row, int column) {
        Label filterLabel = new Label(label);
        filterLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 12;");
        filterGrid.add(filterLabel, column, row);
        filterGrid.add(field, column, row + 1);
        GridPane.setHgrow(field, Priority.ALWAYS);
    }

    public void addDateRangeFilter(DateField dateFromField, DateField dateToField, int row) {
        Label dateLabel = new Label("Date Range");
        dateLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 12;");

        HBox dateBox = new HBox();
        dateBox.setSpacing(10);
        dateBox.getChildren().addAll(dateFromField, dateToField);

        filterGrid.add(dateLabel, 0, row);
        filterGrid.add(dateBox, 0, row + 1);
    }

    public void addSummaryCard(SummaryBox summaryCard) {
        summaryBox.getChildren().add(summaryCard);
    }

    public void clearSummaryCards() {
        summaryBox.getChildren().clear();
    }

    public ActionButtons getActionButtons() {
        return actionButtons;
    }

    public GridPane getFilterGrid() {
        return filterGrid;
    }

    public VBox getSummaryBox() {
        return summaryBox;
    }
}
