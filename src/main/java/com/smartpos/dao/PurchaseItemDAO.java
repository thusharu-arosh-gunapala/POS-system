package com.smartpos.dao;

import com.smartpos.database.DatabaseConnection;
import com.smartpos.model.PurchaseItem;
import java.sql.*;
import java.util.*;
import java.math.BigDecimal;

/**
 * Purchase Item Data Access Object (DAO)
 * Handles all database operations for PurchaseItem (line items in a purchase)
 */
public class PurchaseItemDAO {

    /**
     * Add purchase item to database
     * 
     * @param purchaseItem PurchaseItem object
     * @return true if successful, false otherwise
     */
    public boolean addPurchaseItem(PurchaseItem purchaseItem) {
        String sql = "INSERT INTO purchase_items (purchase_id, product_id, category_id, quantity, unit_type, buying_price, selling_price, total_amount) "
                +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, purchaseItem.getPurchaseId());
            stmt.setInt(2, purchaseItem.getProductId());
            stmt.setInt(3, purchaseItem.getCategoryId());
            stmt.setBigDecimal(4, purchaseItem.getQuantity());
            stmt.setString(5, purchaseItem.getUnitType());
            stmt.setBigDecimal(6, purchaseItem.getBuyingPrice());
            stmt.setBigDecimal(7, purchaseItem.getSellingPrice());
            stmt.setBigDecimal(8, purchaseItem.getTotalAmount());

            int rowsAffected = stmt.executeUpdate();
            System.out.println("✓ Purchase item added successfully");
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.out.println("✗ Error adding purchase item: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Get all items for a specific purchase
     * 
     * @param purchaseId Purchase ID
     * @return List of purchase items
     */
    public List<PurchaseItem> getPurchaseItemsByPurchaseId(int purchaseId) {
        String sql = "SELECT pi.*, p.product_name, c.category_name FROM purchase_items pi " +
                "LEFT JOIN product p ON pi.product_id = p.product_id " +
                "LEFT JOIN category c ON pi.category_id = c.category_id " +
                "WHERE pi.purchase_id=? ORDER BY pi.purchase_item_id";
        List<PurchaseItem> items = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, purchaseId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                PurchaseItem item = new PurchaseItem(
                        rs.getInt("purchase_item_id"),
                        rs.getInt("purchase_id"),
                        rs.getInt("product_id"),
                        rs.getInt("category_id"),
                        rs.getBigDecimal("quantity"),
                        rs.getString("unit_type"),
                        rs.getBigDecimal("buying_price"),
                        rs.getBigDecimal("selling_price"),
                        rs.getBigDecimal("total_amount"));
                item.setProductName(rs.getString("product_name"));
                item.setCategoryName(rs.getString("category_name"));
                items.add(item);
            }

        } catch (SQLException e) {
            System.out.println("✗ Error fetching purchase items: " + e.getMessage());
            e.printStackTrace();
        }

        return items;
    }

    /**
     * Delete purchase item
     * 
     * @param purchaseItemId Purchase Item ID
     * @return true if successful, false otherwise
     */
    public boolean deletePurchaseItem(int purchaseItemId) {
        String sql = "DELETE FROM purchase_items WHERE purchase_item_id=?";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, purchaseItemId);
            int rowsAffected = stmt.executeUpdate();
            System.out.println("✓ Purchase item deleted successfully");
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.out.println("✗ Error deleting purchase item: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Delete all items for a purchase
     * 
     * @param purchaseId Purchase ID
     * @return true if successful, false otherwise
     */
    public boolean deleteAllItemsByPurchaseId(int purchaseId) {
        String sql = "DELETE FROM purchase_items WHERE purchase_id=?";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, purchaseId);
            int rowsAffected = stmt.executeUpdate();
            System.out.println("✓ Purchase items deleted successfully");
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.out.println("✗ Error deleting purchase items: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Get total amount for all items in a purchase
     * 
     * @param purchaseId Purchase ID
     * @return Total amount, 0 if no items
     */
    public BigDecimal getTotalAmountByPurchaseId(int purchaseId) {
        String sql = "SELECT SUM(total_amount) as total FROM purchase_items WHERE purchase_id=?";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, purchaseId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                BigDecimal total = rs.getBigDecimal("total");
                return total != null ? total : BigDecimal.ZERO;
            }

        } catch (SQLException e) {
            System.out.println("✗ Error calculating total: " + e.getMessage());
            e.printStackTrace();
        }

        return BigDecimal.ZERO;
    }
}
