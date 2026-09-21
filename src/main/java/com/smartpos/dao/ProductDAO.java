package com.smartpos.dao;

import com.smartpos.database.DatabaseConnection;
import com.smartpos.model.Product;
import java.sql.*;
import java.util.*;
import java.math.BigDecimal;

/**
 * Product Data Access Object (DAO)
 * Handles all database operations for Product/Inventory
 */
public class ProductDAO {

    /**
     * Add new product to database
     * 
     * @param product Product object
     * @return true if successful, false otherwise
     */
    public boolean addProduct(Product product) {
        String sql = "INSERT INTO product (product_name, category_id, supplier_id, stock_quantity, buying_price, selling_price, unit_type, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, product.getProductName());
            stmt.setInt(2, product.getCategoryId());
            stmt.setInt(3, product.getSupplierId());
            stmt.setBigDecimal(4, product.getStockQuantity());
            stmt.setBigDecimal(5, product.getBuyingPrice());
            stmt.setBigDecimal(6, product.getSellingPrice());
            stmt.setString(7, product.getUnitType());
            stmt.setString(8, product.getStatus());

            int rowsAffected = stmt.executeUpdate();
            System.out.println("✓ Product added successfully");
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.out.println("✗ Error adding product: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Update stock quantity (for purchase updates)
     * 
     * @param productId     Product ID
     * @param quantityToAdd Quantity to add
     * @return true if successful, false otherwise
     */
    public boolean updateStockQuantity(int productId, BigDecimal quantityToAdd) {
        String sql = "UPDATE product SET stock_quantity = stock_quantity + ? WHERE product_id=?";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setBigDecimal(1, quantityToAdd);
            stmt.setInt(2, productId);

            int rowsAffected = stmt.executeUpdate();
            System.out.println("✓ Stock quantity updated successfully");
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.out.println("✗ Error updating stock: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Get all products by category
     * 
     * @param categoryId Category ID
     * @return List of products in that category
     */
    public List<Product> getProductsByCategory(int categoryId) {
        String sql = "SELECT p.*, c.category_name, s.supplier_name FROM product p " +
                "LEFT JOIN category c ON p.category_id = c.category_id " +
                "LEFT JOIN supplier s ON p.supplier_id = s.supplier_id " +
                "WHERE p.category_id=? ORDER BY p.product_id DESC";
        List<Product> products = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, categoryId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Product product = new Product(
                        rs.getInt("product_id"),
                        rs.getString("product_name"),
                        rs.getInt("category_id"),
                        rs.getInt("supplier_id"),
                        rs.getBigDecimal("stock_quantity"),
                        rs.getBigDecimal("buying_price"),
                        rs.getBigDecimal("selling_price"),
                        rs.getString("unit_type"),
                        rs.getString("status"));
                product.setCategoryName(rs.getString("category_name"));
                product.setSupplierName(rs.getString("supplier_name"));
                products.add(product);
            }

        } catch (SQLException e) {
            System.out.println("✗ Error fetching products: " + e.getMessage());
            e.printStackTrace();
        }

        return products;
    }

    /**
     * Get all products
     * 
     * @return List of all products
     */
    public List<Product> getAllProducts() {
        String sql = "SELECT p.*, c.category_name, s.supplier_name FROM product p " +
                "LEFT JOIN category c ON p.category_id = c.category_id " +
                "LEFT JOIN supplier s ON p.supplier_id = s.supplier_id " +
                "ORDER BY p.product_id DESC";
        List<Product> products = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Product product = new Product(
                        rs.getInt("product_id"),
                        rs.getString("product_name"),
                        rs.getInt("category_id"),
                        rs.getInt("supplier_id"),
                        rs.getBigDecimal("stock_quantity"),
                        rs.getBigDecimal("buying_price"),
                        rs.getBigDecimal("selling_price"),
                        rs.getString("unit_type"),
                        rs.getString("status"));
                product.setCategoryName(rs.getString("category_name"));
                product.setSupplierName(rs.getString("supplier_name"));
                products.add(product);
            }

        } catch (SQLException e) {
            System.out.println("✗ Error fetching products: " + e.getMessage());
            e.printStackTrace();
        }

        return products;
    }

    /**
     * Search products by name or category
     * 
     * @param searchTerm Search keyword
     * @return List of matching products
     */
    public List<Product> searchProduct(String searchTerm) {
        String sql = "SELECT p.*, c.category_name, s.supplier_name FROM product p " +
                "LEFT JOIN category c ON p.category_id = c.category_id " +
                "LEFT JOIN supplier s ON p.supplier_id = s.supplier_id " +
                "WHERE p.product_name LIKE ? OR c.category_name LIKE ? ORDER BY p.product_id DESC";
        List<Product> products = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            String pattern = "%" + searchTerm + "%";
            stmt.setString(1, pattern);
            stmt.setString(2, pattern);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Product product = new Product(
                        rs.getInt("product_id"),
                        rs.getString("product_name"),
                        rs.getInt("category_id"),
                        rs.getInt("supplier_id"),
                        rs.getBigDecimal("stock_quantity"),
                        rs.getBigDecimal("buying_price"),
                        rs.getBigDecimal("selling_price"),
                        rs.getString("unit_type"),
                        rs.getString("status"));
                product.setCategoryName(rs.getString("category_name"));
                product.setSupplierName(rs.getString("supplier_name"));
                products.add(product);
            }

        } catch (SQLException e) {
            System.out.println("✗ Error searching products: " + e.getMessage());
            e.printStackTrace();
        }

        return products;
    }

    /**
     * Get product by ID
     * 
     * @param productId Product ID
     * @return Product object if found, null otherwise
     */
    public Product getProductById(int productId) {
        String sql = "SELECT p.*, c.category_name, s.supplier_name FROM product p " +
                "LEFT JOIN category c ON p.category_id = c.category_id " +
                "LEFT JOIN supplier s ON p.supplier_id = s.supplier_id " +
                "WHERE p.product_id=?";
        Product product = null;

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, productId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                product = new Product(
                        rs.getInt("product_id"),
                        rs.getString("product_name"),
                        rs.getInt("category_id"),
                        rs.getInt("supplier_id"),
                        rs.getBigDecimal("stock_quantity"),
                        rs.getBigDecimal("buying_price"),
                        rs.getBigDecimal("selling_price"),
                        rs.getString("unit_type"),
                        rs.getString("status"));
                product.setCategoryName(rs.getString("category_name"));
                product.setSupplierName(rs.getString("supplier_name"));
            }

        } catch (SQLException e) {
            System.out.println("✗ Error fetching product: " + e.getMessage());
            e.printStackTrace();
        }

        return product;
    }
}
