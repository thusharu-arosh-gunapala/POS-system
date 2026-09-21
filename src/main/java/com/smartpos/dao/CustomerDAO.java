package com.smartpos.dao;

import com.smartpos.database.DatabaseConnection;
import com.smartpos.model.Customer;
import java.sql.*;
import java.util.*;
import java.math.BigDecimal;

/**
 * Customer Data Access Object (DAO)
 * Handles all database operations for Customer
 */
public class CustomerDAO {

    /**
     * Add new customer to database
     * 
     * @param customer Customer object
     * @return true if successful, false otherwise
     */
    public boolean addCustomer(Customer customer) {
        String sql = "INSERT INTO customer (customer_name, phone, email, address, customer_type, credit_limit, outstanding_balance, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, customer.getCustomerName());
            stmt.setString(2, customer.getPhone());
            stmt.setString(3, customer.getEmail());
            stmt.setString(4, customer.getAddress());
            stmt.setString(5, customer.getCustomerType());
            stmt.setBigDecimal(6, customer.getCreditLimit());
            stmt.setBigDecimal(7, customer.getOutstandingBalance());
            stmt.setString(8, customer.getStatus());

            int rowsAffected = stmt.executeUpdate();
            System.out.println("✓ Customer added successfully");
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.out.println("✗ Error adding customer: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Update existing customer
     * 
     * @param customer Customer object with updated values
     * @return true if successful, false otherwise
     */
    public boolean updateCustomer(Customer customer) {
        String sql = "UPDATE customer SET customer_name=?, phone=?, email=?, address=?, customer_type=?, credit_limit=?, outstanding_balance=?, status=? WHERE customer_id=?";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, customer.getCustomerName());
            stmt.setString(2, customer.getPhone());
            stmt.setString(3, customer.getEmail());
            stmt.setString(4, customer.getAddress());
            stmt.setString(5, customer.getCustomerType());
            stmt.setBigDecimal(6, customer.getCreditLimit());
            stmt.setBigDecimal(7, customer.getOutstandingBalance());
            stmt.setString(8, customer.getStatus());
            stmt.setInt(9, customer.getCustomerId());

            int rowsAffected = stmt.executeUpdate();
            System.out.println("✓ Customer updated successfully");
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.out.println("✗ Error updating customer: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Delete customer by ID
     * 
     * @param customerId Customer ID to delete
     * @return true if successful, false otherwise
     */
    public boolean deleteCustomer(int customerId) {
        String sql = "DELETE FROM customer WHERE customer_id=?";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, customerId);
            int rowsAffected = stmt.executeUpdate();
            System.out.println("✓ Customer deleted successfully");
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.out.println("✗ Error deleting customer: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Get customer by ID
     * 
     * @param customerId Customer ID
     * @return Customer object if found, null otherwise
     */
    public Customer getCustomerById(int customerId) {
        String sql = "SELECT * FROM customer WHERE customer_id=?";
        Customer customer = null;

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, customerId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                customer = new Customer(
                        rs.getInt("customer_id"),
                        rs.getString("customer_name"),
                        rs.getString("phone"),
                        rs.getString("email"),
                        rs.getString("address"),
                        rs.getString("customer_type"),
                        rs.getBigDecimal("credit_limit"),
                        rs.getBigDecimal("outstanding_balance"),
                        rs.getString("status"));
            }

        } catch (SQLException e) {
            System.out.println("✗ Error fetching customer: " + e.getMessage());
            e.printStackTrace();
        }

        return customer;
    }

    /**
     * Check if phone number already exists
     * 
     * @param phone Phone number
     * @return true if exists, false otherwise
     */
    public boolean isPhoneExists(String phone) {
        String sql = "SELECT COUNT(*) FROM customer WHERE phone=?";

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
        String sql = "SELECT COUNT(*) FROM customer WHERE email=?";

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
     * Get all customers
     * 
     * @return List of all customers
     */
    public List<Customer> getAllCustomers() {
        String sql = "SELECT * FROM customer ORDER BY customer_id DESC";
        List<Customer> customers = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Customer customer = new Customer(
                        rs.getInt("customer_id"),
                        rs.getString("customer_name"),
                        rs.getString("phone"),
                        rs.getString("email"),
                        rs.getString("address"),
                        rs.getString("customer_type"),
                        rs.getBigDecimal("credit_limit"),
                        rs.getBigDecimal("outstanding_balance"),
                        rs.getString("status"));
                customers.add(customer);
            }

        } catch (SQLException e) {
            System.out.println("✗ Error fetching customers: " + e.getMessage());
            e.printStackTrace();
        }

        return customers;
    }

    /**
     * Get all active customers
     * 
     * @return List of active customers
     */
    public List<Customer> getActiveCustomers() {
        String sql = "SELECT * FROM customer WHERE status='Active' ORDER BY customer_name";
        List<Customer> customers = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Customer customer = new Customer(
                        rs.getInt("customer_id"),
                        rs.getString("customer_name"),
                        rs.getString("phone"),
                        rs.getString("email"),
                        rs.getString("address"),
                        rs.getString("customer_type"),
                        rs.getBigDecimal("credit_limit"),
                        rs.getBigDecimal("outstanding_balance"),
                        rs.getString("status"));
                customers.add(customer);
            }

        } catch (SQLException e) {
            System.out.println("✗ Error fetching active customers: " + e.getMessage());
            e.printStackTrace();
        }

        return customers;
    }

    /**
     * Search customers by name, phone, or ID
     * 
     * @param searchTerm Search keyword
     * @return List of matching customers
     */
    public List<Customer> searchCustomer(String searchTerm) {
        String sql = "SELECT * FROM customer WHERE customer_name LIKE ? OR phone LIKE ? OR customer_id LIKE ? ORDER BY customer_id DESC";
        List<Customer> customers = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            String pattern = "%" + searchTerm + "%";
            stmt.setString(1, pattern);
            stmt.setString(2, pattern);
            stmt.setString(3, pattern);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Customer customer = new Customer(
                        rs.getInt("customer_id"),
                        rs.getString("customer_name"),
                        rs.getString("phone"),
                        rs.getString("email"),
                        rs.getString("address"),
                        rs.getString("customer_type"),
                        rs.getBigDecimal("credit_limit"),
                        rs.getBigDecimal("outstanding_balance"),
                        rs.getString("status"));
                customers.add(customer);
            }

        } catch (SQLException e) {
            System.out.println("✗ Error searching customers: " + e.getMessage());
            e.printStackTrace();
        }

        return customers;
    }
}
