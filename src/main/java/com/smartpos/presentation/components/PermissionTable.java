package com.smartpos.presentation.components;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Reusable permission table component for user permissions
 */
public class PermissionTable extends VBox {
    private TableView<PermissionRow> tableView;
    private ObservableList<PermissionRow> permissions;

    public static class PermissionRow {
        public String module;
        public javafx.beans.property.SimpleBooleanProperty view;
        public javafx.beans.property.SimpleBooleanProperty add;
        public javafx.beans.property.SimpleBooleanProperty edit;
        public javafx.beans.property.SimpleBooleanProperty delete;
        public javafx.beans.property.SimpleBooleanProperty rePrint;

        public PermissionRow(String module, boolean view, boolean add, boolean edit, boolean delete, boolean rePrint) {
            this.module = module;
            this.view = new javafx.beans.property.SimpleBooleanProperty(view);
            this.add = new javafx.beans.property.SimpleBooleanProperty(add);
            this.edit = new javafx.beans.property.SimpleBooleanProperty(edit);
            this.delete = new javafx.beans.property.SimpleBooleanProperty(delete);
            this.rePrint = new javafx.beans.property.SimpleBooleanProperty(rePrint);
        }
    }

    public PermissionTable() {
        this.setPadding(new Insets(10));
        this.setStyle("-fx-border-color: #e0e0e0; -fx-border-radius: 5;");

        Label titleLabel = new Label("Module Permissions");
        titleLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 14;");

        tableView = new TableView<>();
        tableView.setStyle("-fx-font-size: 11;");
        tableView.setPrefHeight(400);
        tableView.setEditable(true);

        // Module column
        TableColumn<PermissionRow, String> moduleCol = new TableColumn<>("Module");
        moduleCol.setPrefWidth(200);
        moduleCol.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().module));

        // View column
        TableColumn<PermissionRow, Boolean> viewCol = new TableColumn<>("View");
        viewCol.setPrefWidth(80);
        viewCol.setCellValueFactory(cellData -> cellData.getValue().view);
        viewCol.setCellFactory(CheckBoxTableCell.forTableColumn(viewCol));

        // Add column
        TableColumn<PermissionRow, Boolean> addCol = new TableColumn<>("Add");
        addCol.setPrefWidth(80);
        addCol.setCellValueFactory(cellData -> cellData.getValue().add);
        addCol.setCellFactory(CheckBoxTableCell.forTableColumn(addCol));

        // Edit column
        TableColumn<PermissionRow, Boolean> editCol = new TableColumn<>("Edit");
        editCol.setPrefWidth(80);
        editCol.setCellValueFactory(cellData -> cellData.getValue().edit);
        editCol.setCellFactory(CheckBoxTableCell.forTableColumn(editCol));

        // Delete column
        TableColumn<PermissionRow, Boolean> deleteCol = new TableColumn<>("Delete");
        deleteCol.setPrefWidth(80);
        deleteCol.setCellValueFactory(cellData -> cellData.getValue().delete);
        deleteCol.setCellFactory(CheckBoxTableCell.forTableColumn(deleteCol));

        // Re-Print column
        TableColumn<PermissionRow, Boolean> rePrintCol = new TableColumn<>("Re-Print");
        rePrintCol.setPrefWidth(80);
        rePrintCol.setCellValueFactory(cellData -> cellData.getValue().rePrint);
        rePrintCol.setCellFactory(CheckBoxTableCell.forTableColumn(rePrintCol));

        tableView.getColumns().addAll(moduleCol, viewCol, addCol, editCol, deleteCol, rePrintCol);

        permissions = FXCollections.observableArrayList();
        tableView.setItems(permissions);

        this.getChildren().addAll(titleLabel, tableView);
        VBox.setVgrow(tableView, Priority.ALWAYS);
    }

    public void addPermissionRow(String module) {
        permissions.add(new PermissionRow(module, false, false, false, false, false));
    }

    public void addPermissionRow(String module, boolean view, boolean add, boolean edit, boolean delete,
            boolean rePrint) {
        permissions.add(new PermissionRow(module, view, add, edit, delete, rePrint));
    }

    public ObservableList<PermissionRow> getPermissions() {
        return permissions;
    }

    public void clearPermissions() {
        permissions.clear();
    }
}
