package com.smartpos.dao;

import com.smartpos.database.DatabaseConnection;
import com.smartpos.model.Supplier;
import java.sql.*;
import java.util.*;

/**
 * Supplier Data Access Object (DAO)
 * Handles all database operations for Supplier
 */
public class SupplierDAO {

    /**
     * Add new supplier to database
     * 
     * @param supplier Supplier object
     * @return true if successful, false otherwise
     */
    public boolean addSupplier(Supplier supplier) {
        String sql = "INSERT INTO supplier (supplier_name, contact_person, phone, email, address, company_name, supplier_type, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, supplier.getSupplierName());
            stmt.setString(2, supplier.getContactPerson());
            stmt.setString(3, supplier.getPhone());
            stmt.setString(4, supplier.getEmail());
            stmt.setString(5, supplier.getAddress());
            stmt.setString(6, supplier.getCompanyName());
            stmt.setString(7, supplier.getSupplierType());
            stmt.setString(8, supplier.getStatus());

            int rowsAffected = stmt.executeUpdate();
            System.out.println("✓ Supplier added successfully");
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.out.println("✗ Error adding supplier: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Update existing supplier
     * 
     * @param supplier Supplier object with updated values
     * @return true if successful, false otherwise
     */
    public boolean updateSupplier(Supplier supplier) {
        String sql = "UPDATE supplier SET supplier_name=?, contact_person=?, phone=?, email=?, address=?, company_name=?, supplier_type=?, status=? WHERE supplier_id=?";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, supplier.getSupplierName());
            stmt.setString(2, supplier.getContactPerson());
            stmt.setString(3, supplier.getPhone());
            stmt.setString(4, supplier.getEmail());
            stmt.setString(5, supplier.getAddress());
            stmt.setString(6, supplier.getCompanyName());
            stmt.setString(7, supplier.getSupplierType());
            stmt.setString(8, supplier.getStatus());
            stmt.setInt(9, supplier.getSupplierId());

            int rowsAffected = stmt.executeUpdate();
            System.out.println("✓ Supplier updated successfully");
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.out.println("✗ Error updating supplier: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Delete supplier by ID
     * 
     * @param supplierId Supplier ID to delete
     * @return true if successful, false otherwise
     */
    public boolean deleteSupplier(int supplierId) {
        String sql = "DELETE FROM supplier WHERE supplier_id=?";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, supplierId);
            int rowsAffected = stmt.executeUpdate();
            System.out.println("✓ Supplier deleted successfully");
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.out.println("✗ Error deleting supplier: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Get supplier by ID
     * 
     * @param supplierId Supplier ID
     * @return Supplier object if found, null otherwise
     */
    public Supplier getSupplierById(int supplierId) {
        String sql = "SELECT * FROM supplier WHERE supplier_id=?";
        Supplier supplier = null;

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, supplierId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                supplier = new Supplier(
                        rs.getInt("supplier_id"),
                        rs.getString("supplier_name"),
                        rs.getString("contact_person"),
                        rs.getString("phone"),
                        rs.getString("email"),
                        rs.getString("address"),
                        rs.getString("company_name"),
                        rs.getString("supplier_type"),
                        rs.getString("status"));
            }

        } catch (SQLException e) {
            System.out.println("✗ Error fetching supplier: " + e.getMessage());
            e.printStackTrace();
        }

        return supplier;
    }

    /**
     * Check if phone number already exists
     * 
     * @param phone Phone number
     * @return true if exists, false otherwise
     */
    public boolean isPhoneExists(String phone) {
        String sql = "SELECT COUNT(*) FROM supplier WHERE phone=?";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, phone);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getInt(1) > 0;
            }

        } catch (SQLException e) {
            System.out.println("✗ Error checking phone: " + e.getMessage());
            e.printStackTrace();
        }

        return false;
    }

    /**
     * Check if email already exists
     * 
     * @param email Email address
     * @return true if exists, false otherwise
     */
    public boolean isEmailExists(String email) {
        String sql = "SELECT COUNT(*) FROM supplier WHERE email=?";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, email);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getInt(1) > 0;
            }

        } catch (SQLException e) {
            System.out.println("✗ Error checking email: " + e.getMessage());
            e.printStackTrace();
        }

        return false;
    }

    /**
     * Get all suppliers
     * 
     * @return List of all suppliers
     */
    public List<Supplier> getAllSuppliers() {
        String sql = "SELECT * FROM supplier ORDER BY supplier_id DESC";
        List<Supplier> suppliers = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Supplier supplier = new Supplier(
                        rs.getInt("supplier_id"),
                        rs.getString("supplier_name"),
                        rs.getString("contact_person"),
                        rs.getString("phone"),
                        rs.getString("email"),
                        rs.getString("address"),
                        rs.getString("company_name"),
                        rs.getString("supplier_type"),
                        rs.getString("status"));
                suppliers.add(supplier);
            }

        } catch (SQLException e) {
            System.out.println("✗ Error fetching suppliers: " + e.getMessage());
            e.printStackTrace();
        }

        return suppliers;
    }

    /**
     * Get all active suppliers
     * 
     * @return List of active suppliers
     */
    public List<Supplier> getActiveSuppliers() {
        String sql = "SELECT * FROM supplier WHERE status='Active' ORDER BY supplier_name";
        List<Supplier> suppliers = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Supplier supplier = new Supplier(
                        rs.getInt("supplier_id"),
                        rs.getString("supplier_name"),
                        rs.getString("contact_person"),
                        rs.getString("phone"),
                        rs.getString("email"),
                        rs.getString("address"),
                        rs.getString("company_name"),
                        rs.getString("supplier_type"),
                        rs.getString("status"));
                suppliers.add(supplier);
            }

        } catch (SQLException e) {
            System.out.println("✗ Error fetching active suppliers: " + e.getMessage());
            e.printStackTrace();
        }

        return suppliers;
    }

    /**
     * Search suppliers by name, phone, company, or ID
     * 
     * @param searchTerm Search keyword
     * @return List of matching suppliers
     */
    public List<Supplier> searchSupplier(String searchTerm) {
        String sql = "SELECT * FROM supplier WHERE supplier_name LIKE ? OR phone LIKE ? OR company_name LIKE ? OR supplier_id LIKE ? ORDER BY supplier_id DESC";
        List<Supplier> suppliers = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            String pattern = "%" + searchTerm + "%";
            stmt.setString(1, pattern);
            stmt.setString(2, pattern);
            stmt.setString(3, pattern);
            stmt.setString(4, pattern);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Supplier supplier = new Supplier(
                        rs.getInt("supplier_id"),
                        rs.getString("supplier_name"),
                        rs.getString("contact_person"),
                        rs.getString("phone"),
                        rs.getString("email"),
                        rs.getString("address"),
                        rs.getString("company_name"),
                        rs.getString("supplier_type"),
                        rs.getString("status"));
                suppliers.add(supplier);
            }

        } catch (SQLException e) {
            System.out.println("✗ Error searching suppliers: " + e.getMessage());
            e.printStackTrace();
        }

        return suppliers;
    }
}
