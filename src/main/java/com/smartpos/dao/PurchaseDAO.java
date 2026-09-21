package com.smartpos.dao;

import com.smartpos.database.DatabaseConnection;
import com.smartpos.model.Purchase;
import java.sql.*;
import java.util.*;
import java.math.BigDecimal;

/**
 * Purchase Data Access Object (DAO)
 * Handles all database operations for Purchase
 */
public class PurchaseDAO {

    /**
     * Add new purchase to database
     * 
     * @param purchase Purchase object
     * @return Purchase ID if successful, 0 otherwise
     */
    public int addPurchase(Purchase purchase) {
        String sql = "INSERT INTO purchase (supplier_id, invoice_number, purchase_date, grand_total, discount, paid_amount, balance_amount, payment_method, purchase_status, notes) "
                +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        int purchaseId = 0;

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setInt(1, purchase.getSupplierId());
            stmt.setString(2, purchase.getInvoiceNumber());
            stmt.setDate(3, java.sql.Date.valueOf(purchase.getPurchaseDate()));
            stmt.setBigDecimal(4, purchase.getGrandTotal());
            stmt.setBigDecimal(5, purchase.getDiscount());
            stmt.setBigDecimal(6, purchase.getPaidAmount());
            stmt.setBigDecimal(7, purchase.getBalanceAmount());
            stmt.setString(8, purchase.getPaymentMethod());
            stmt.setString(9, purchase.getPurchaseStatus());
            stmt.setString(10, purchase.getNotes());

            int rowsAffected = stmt.executeUpdate();

            if (rowsAffected > 0) {
                ResultSet generatedKeys = stmt.getGeneratedKeys();
                if (generatedKeys.next()) {
                    purchaseId = generatedKeys.getInt(1);
                    System.out.println("✓ Purchase added successfully with ID: " + purchaseId);
                }
            }

        } catch (SQLException e) {
            System.out.println("✗ Error adding purchase: " + e.getMessage());
            e.printStackTrace();
        }

        return purchaseId;
    }

    /**
     * Update purchase record
     * 
     * @param purchase Purchase object
     * @return true if successful, false otherwise
     */
    public boolean updatePurchase(Purchase purchase) {
        String sql = "UPDATE purchase SET supplier_id=?, invoice_number=?, purchase_date=?, grand_total=?, " +
                "discount=?, paid_amount=?, balance_amount=?, payment_method=?, purchase_status=?, notes=? WHERE purchase_id=?";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, purchase.getSupplierId());
            stmt.setString(2, purchase.getInvoiceNumber());
            stmt.setDate(3, java.sql.Date.valueOf(purchase.getPurchaseDate()));
            stmt.setBigDecimal(4, purchase.getGrandTotal());
            stmt.setBigDecimal(5, purchase.getDiscount());
            stmt.setBigDecimal(6, purchase.getPaidAmount());
            stmt.setBigDecimal(7, purchase.getBalanceAmount());
            stmt.setString(8, purchase.getPaymentMethod());
            stmt.setString(9, purchase.getPurchaseStatus());
            stmt.setString(10, purchase.getNotes());
            stmt.setInt(11, purchase.getPurchaseId());

            int rowsAffected = stmt.executeUpdate();
            System.out.println("✓ Purchase updated successfully");
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.out.println("✗ Error updating purchase: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Get all purchases
     * 
     * @return List of all purchases
     */
    public List<Purchase> getAllPurchases() {
        String sql = "SELECT p.*, s.supplier_name FROM purchase p " +
                "LEFT JOIN supplier s ON p.supplier_id = s.supplier_id " +
                "ORDER BY p.purchase_id DESC";
        List<Purchase> purchases = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Purchase purchase = new Purchase(
                        rs.getInt("purchase_id"),
                        rs.getInt("supplier_id"),
                        rs.getString("invoice_number"),
                        rs.getDate("purchase_date").toLocalDate(),
                        rs.getBigDecimal("grand_total"),
                        rs.getBigDecimal("discount"),
                        rs.getBigDecimal("paid_amount"),
                        rs.getBigDecimal("balance_amount"),
                        rs.getString("payment_method"),
                        rs.getString("purchase_status"));
                purchase.setSupplierName(rs.getString("supplier_name"));
                purchases.add(purchase);
            }

        } catch (SQLException e) {
            System.out.println("✗ Error fetching purchases: " + e.getMessage());
            e.printStackTrace();
        }

        return purchases;
    }

    /**
     * Get purchase by ID
     * 
     * @param purchaseId Purchase ID
     * @return Purchase object if found, null otherwise
     */
    public Purchase getPurchaseById(int purchaseId) {
        String sql = "SELECT p.*, s.supplier_name FROM purchase p " +
                "LEFT JOIN supplier s ON p.supplier_id = s.supplier_id " +
                "WHERE p.purchase_id=?";
        Purchase purchase = null;

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, purchaseId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                purchase = new Purchase(
                        rs.getInt("purchase_id"),
                        rs.getInt("supplier_id"),
                        rs.getString("invoice_number"),
                        rs.getDate("purchase_date").toLocalDate(),
                        rs.getBigDecimal("grand_total"),
                        rs.getBigDecimal("discount"),
                        rs.getBigDecimal("paid_amount"),
                        rs.getBigDecimal("balance_amount"),
                        rs.getString("payment_method"),
                        rs.getString("purchase_status"));
                purchase.setSupplierName(rs.getString("supplier_name"));
            }

        } catch (SQLException e) {
            System.out.println("✗ Error fetching purchase: " + e.getMessage());
            e.printStackTrace();
        }

        return purchase;
    }

    /**
     * Search purchases by supplier, invoice number, or date
     * 
     * @param searchTerm Search keyword
     * @return List of matching purchases
     */
    public List<Purchase> searchPurchase(String searchTerm) {
        String sql = "SELECT p.*, s.supplier_name FROM purchase p " +
                "LEFT JOIN supplier s ON p.supplier_id = s.supplier_id " +
                "WHERE s.supplier_name LIKE ? OR p.invoice_number LIKE ? OR p.purchase_id LIKE ? " +
                "ORDER BY p.purchase_id DESC";
        List<Purchase> purchases = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            String pattern = "%" + searchTerm + "%";
            stmt.setString(1, pattern);
            stmt.setString(2, pattern);
            stmt.setString(3, pattern);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Purchase purchase = new Purchase(
                        rs.getInt("purchase_id"),
                        rs.getInt("supplier_id"),
                        rs.getString("invoice_number"),
                        rs.getDate("purchase_date").toLocalDate(),
                        rs.getBigDecimal("grand_total"),
                        rs.getBigDecimal("discount"),
                        rs.getBigDecimal("paid_amount"),
                        rs.getBigDecimal("balance_amount"),
                        rs.getString("payment_method"),
                        rs.getString("purchase_status"));
                purchase.setSupplierName(rs.getString("supplier_name"));
                purchases.add(purchase);
            }

        } catch (SQLException e) {
            System.out.println("✗ Error searching purchases: " + e.getMessage());
            e.printStackTrace();
        }

        return purchases;
    }

    /**
     * Check if invoice number already exists
     * 
     * @param invoiceNumber Invoice number
     * @return true if exists, false otherwise
     */
    public boolean isInvoiceNumberExists(String invoiceNumber) {
        String sql = "SELECT COUNT(*) FROM purchase WHERE invoice_number=?";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, invoiceNumber);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getInt(1) > 0;
            }

        } catch (SQLException e) {
            System.out.println("✗ Error checking invoice: " + e.getMessage());
            e.printStackTrace();
        }

        return false;
    }
}
