package com.smartpos.dao;

import com.smartpos.database.DatabaseConnection;
import com.smartpos.model.Category;
import java.sql.*;
import java.util.*;

/**
 * Category Data Access Object (DAO)
 * Handles all database operations for Category
 */
public class CategoryDAO {

    /**
     * Add new category to database
     * 
     * @param category Category object
     * @return true if successful, false otherwise
     */
    public boolean addCategory(Category category) {
        String sql = "INSERT INTO category (category_name, description, status) VALUES (?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, category.getCategoryName());
            stmt.setString(2, category.getDescription());
            stmt.setString(3, category.getStatus());

            int rowsAffected = stmt.executeUpdate();
            System.out.println("✓ Category added successfully");
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.out.println("✗ Error adding category: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Update existing category
     * 
     * @param category Category object with updated values
     * @return true if successful, false otherwise
     */
    public boolean updateCategory(Category category) {
        String sql = "UPDATE category SET category_name=?, description=?, status=? WHERE category_id=?";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, category.getCategoryName());
            stmt.setString(2, category.getDescription());
            stmt.setString(3, category.getStatus());
            stmt.setInt(4, category.getCategoryId());

            int rowsAffected = stmt.executeUpdate();
            System.out.println("✓ Category updated successfully");
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.out.println("✗ Error updating category: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Delete category by ID
     * 
     * @param categoryId Category ID to delete
     * @return true if successful, false otherwise
     */
    public boolean deleteCategory(int categoryId) {
        String sql = "DELETE FROM category WHERE category_id=?";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, categoryId);
            int rowsAffected = stmt.executeUpdate();
            System.out.println("✓ Category deleted successfully");
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.out.println("✗ Error deleting category: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Get category by ID
     * 
     * @param categoryId Category ID
     * @return Category object if found, null otherwise
     */
    public Category getCategoryById(int categoryId) {
        String sql = "SELECT * FROM category WHERE category_id=?";
        Category category = null;

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, categoryId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                category = new Category(
                        rs.getInt("category_id"),
                        rs.getString("category_name"),
                        rs.getString("description"),
                        rs.getString("status"));
            }

        } catch (SQLException e) {
            System.out.println("✗ Error fetching category: " + e.getMessage());
            e.printStackTrace();
        }

        return category;
    }

    /**
     * Get category by name
     * 
     * @param categoryName Category name
     * @return Category object if found, null otherwise
     */
    public Category getCategoryByName(String categoryName) {
        String sql = "SELECT * FROM category WHERE category_name=?";
        Category category = null;

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, categoryName);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                category = new Category(
                        rs.getInt("category_id"),
                        rs.getString("category_name"),
                        rs.getString("description"),
                        rs.getString("status"));
            }

        } catch (SQLException e) {
            System.out.println("✗ Error fetching category: " + e.getMessage());
            e.printStackTrace();
        }

        return category;
    }

    /**
     * Check if category name already exists
     * 
     * @param categoryName Category name
     * @return true if exists, false otherwise
     */
    public boolean isCategoryNameExists(String categoryName) {
        String sql = "SELECT COUNT(*) FROM category WHERE category_name=?";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, categoryName);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getInt(1) > 0;
            }

        } catch (SQLException e) {
            System.out.println("✗ Error checking category: " + e.getMessage());
            e.printStackTrace();
        }

        return false;
    }

    /**
     * Get all categories
     * 
     * @return List of all categories
     */
    public List<Category> getAllCategories() {
        String sql = "SELECT * FROM category ORDER BY category_id DESC";
        List<Category> categories = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Category category = new Category(
                        rs.getInt("category_id"),
                        rs.getString("category_name"),
                        rs.getString("description"),
                        rs.getString("status"));
                categories.add(category);
            }

        } catch (SQLException e) {
            System.out.println("✗ Error fetching categories: " + e.getMessage());
            e.printStackTrace();
        }

        return categories;
    }

    /**
     * Get all active categories
     * 
     * @return List of active categories
     */
    public List<Category> getActiveCategories() {
        String sql = "SELECT * FROM category WHERE status='Active' ORDER BY category_name";
        List<Category> categories = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Category category = new Category(
                        rs.getInt("category_id"),
                        rs.getString("category_name"),
                        rs.getString("description"),
                        rs.getString("status"));
                categories.add(category);
            }

        } catch (SQLException e) {
            System.out.println("✗ Error fetching active categories: " + e.getMessage());
            e.printStackTrace();
        }

        return categories;
    }

    /**
     * Search categories by name or ID
     * 
     * @param searchTerm Search keyword
     * @return List of matching categories
     */
    public List<Category> searchCategory(String searchTerm) {
        String sql = "SELECT * FROM category WHERE category_name LIKE ? OR category_id LIKE ? ORDER BY category_id DESC";
        List<Category> categories = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            String pattern = "%" + searchTerm + "%";
            stmt.setString(1, pattern);
            stmt.setString(2, pattern);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Category category = new Category(
                        rs.getInt("category_id"),
                        rs.getString("category_name"),
                        rs.getString("description"),
                        rs.getString("status"));
                categories.add(category);
            }

        } catch (SQLException e) {
            System.out.println("✗ Error searching categories: " + e.getMessage());
            e.printStackTrace();
        }

        return categories;
    }
}
