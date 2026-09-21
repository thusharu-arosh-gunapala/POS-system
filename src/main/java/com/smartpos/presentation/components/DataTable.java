package com.smartpos.presentation.components;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Reusable data table component
 */
public class DataTable extends VBox {
    private TableView<ObservableList<String>> tableView;

    public DataTable() {
        this.setPadding(new Insets(10));
        this.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 5;");

        tableView = new TableView<>();
        tableView.setStyle("-fx-font-size: 11;");
        tableView.setPrefHeight(400);

        this.getChildren().add(tableView);
        VBox.setVgrow(tableView, Priority.ALWAYS);
    }

    public TableView<ObservableList<String>> getTableView() {
        return tableView;
    }

    public void addColumn(String columnName, int width) {
        TableColumn<ObservableList<String>, String> column = new TableColumn<>(columnName);
        column.setPrefWidth(width);
        column.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty(
                cellData.getValue().size() > tableView.getColumns().size()
                        ? cellData.getValue().get(tableView.getColumns().size())
                        : ""));
        tableView.getColumns().add(column);
    }

    public void setData(ObservableList<ObservableList<String>> data) {
        tableView.setItems(data);
    }

    public void addRow(String... values) {
        ObservableList<String> row = FXCollections.observableArrayList(values);
        tableView.getItems().add(row);
    }

    public void clearData() {
        tableView.getItems().clear();
    }

    public ObservableList<ObservableList<String>> getData() {
        return tableView.getItems();
    }

    public void setColumnResizePolicy(TableView.ResizeFeatures resizeFeatures) {
        tableView.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
    }
}
