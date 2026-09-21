package com.smartpos.presentation.reports;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import com.smartpos.presentation.components.*;

/**
 * Report Center Module - Main report management interface
 */
public class ReportCenter extends BorderPane {
    private ReportSidebar sidebar;
    private ReportFilterPanel filterPanel;
    private DataTable reportTable;
    private VBox mainContent;

    public ReportCenter() {
        this.setStyle("-fx-background-color: #f5f5f5;");

        // Create sidebar with all report sections
        sidebar = new ReportSidebar();
        setupReportSections();
        this.setLeft(sidebar);

        // Create main content area
        mainContent = new VBox();
        mainContent.setSpacing(10);
        mainContent.setPadding(new Insets(15));

        // Filter panel
        filterPanel = new ReportFilterPanel();
        setupFilterPanel();

        // Report table
        reportTable = new DataTable();
        reportTable.addColumn("Date", 100);
        reportTable.addColumn("Reference", 120);
        reportTable.addColumn("Description", 200);
        reportTable.addColumn("Amount", 100);
        reportTable.addColumn("Status", 100);

        // Add mock data
        addMockData();

        mainContent.getChildren().addAll(filterPanel, reportTable);
        VBox.setVgrow(reportTable, Priority.ALWAYS);

        this.setCenter(mainContent);
    }

    private void setupReportSections() {
        // Stock Reports
        sidebar.addCollapsibleSection("Stock Reports",
                "Stock Summary",
                "Item Wise Stock",
                "Low Stock Items",
                "Stock Adjustment Report",
                "Stock Movement Report");

        // Sales Reports
        sidebar.addCollapsibleSection("Sales Reports",
                "Mini Day Summary",
                "Sales Summary",
                "User Wise Item Sales",
                "Day Summary By Payment Methods",
                "Credit Customer Payments",
                "Customer Cheque Payments",
                "Cash Retail Sales",
                "Credit Retail Sales",
                "Credit Wholesale",
                "Brand Wise Item Sales",
                "Brand Wise Item Sales By Date",
                "Supplier Wise Item Sales",
                "Supplier Wise Item Sales By Date",
                "Retail Sales On Hold",
                "Wholesale On Hold",
                "Salesperson Wise Retail Sales",
                "Salesperson Wise Wholesale Sales",
                "Item Wise Sales",
                "Item Wise Sales By Category",
                "Sales Returns",
                "Item Returns By Tokens",
                "Cancelled Invoices Log",
                "Wholesale Credit Settlements & Dues By Customer",
                "Receipts Summary");

        // Purchase Reports
        sidebar.addCollapsibleSection("Purchase Reports",
                "Purchases",
                "Top 10 Most Purchased Items",
                "Top 50 Most Purchased Items",
                "Top 100 Most Purchased Items",
                "Top 200 Most Purchased Items",
                "Top 300 Most Purchased Items",
                "Top 400 Most Purchased Items",
                "Top 500 Most Purchased Items",
                "Purchase Returns",
                "Brand Wise Item Purchases",
                "Brand Wise Item Purchases By Date",
                "Supplier Wise Purchases");

        // Accounting Reports
        sidebar.addCollapsibleSection("Accounting Reports",
                "Expense Summary",
                "Cash Voucher Report",
                "Bank Cash Deposit Report",
                "Value Receipt Report",
                "Account Balance Report");
    }

    private void setupFilterPanel() {
        // Add date range filters
        DateField dateFromField = new DateField("Date From", true);
        DateField dateToField = new DateField("Date To", true);
        filterPanel.addDateRangeFilter(dateFromField, dateToField, 0);

        // Add branch filter
        SelectField branchField = new SelectField("Branch", true);
        branchField.setItems("Main Branch", "Branch A", "Branch B", "Branch C");
        filterPanel.addFilterField("Branch", branchField, 2, 0);

        // Add action buttons
        filterPanel.getActionButtons().addCustomButton("Search", "#007bff", this::searchReport);
        filterPanel.getActionButtons().addPrintButton(this::printReport);
        filterPanel.getActionButtons().addExportButton(this::exportReport);

        // Add summary cards
        SummaryBox totalAmount = new SummaryBox("Total Amount", "Rs. 125,000", "#28a745");
        SummaryBox totalQuantity = new SummaryBox("Total Quantity", "450", "#007bff");
        SummaryBox recordCount = new SummaryBox("Records", "25", "#17a2b8");

        filterPanel.addSummaryCard(totalAmount);
        filterPanel.addSummaryCard(totalQuantity);
        filterPanel.addSummaryCard(recordCount);
    }

    private void addMockData() {
        reportTable.addRow("2026-05-04", "REF-001", "Sales Invoice", "Rs. 5,000", "Completed");
        reportTable.addRow("2026-05-03", "REF-002", "Purchase Order", "Rs. 8,500", "Completed");
        reportTable.addRow("2026-05-02", "REF-003", "Stock Adjustment", "Rs. 2,300", "Pending");
        reportTable.addRow("2026-05-01", "REF-004", "Credit Payment", "Rs. 15,000", "Completed");
        reportTable.addRow("2026-04-30", "REF-005", "Cash Deposit", "Rs. 10,200", "Completed");
    }

    private void searchReport() {
        System.out.println("Search report triggered");
        // Implementation for search functionality
    }

    private void printReport() {
        System.out.println("Print report triggered");
        // Implementation for print functionality
    }

    private void exportReport() {
        System.out.println("Export report triggered");
        // Implementation for export functionality
    }

    public ReportFilterPanel getFilterPanel() {
        return filterPanel;
    }

    public DataTable getReportTable() {
        return reportTable;
    }

    public ReportSidebar getSidebar() {
        return sidebar;
    }
}
