package com.smartpos.database;

import com.smartpos.config.AppProperties;
import java.sql.*;

/**
 * Database Connection Manager
 * Handles all database connection operations
 * Configure your database credentials here
 */
public class DatabaseConnection {

    // Database Configuration
    private static final String DB_URL = AppProperties.get("db.url");
    private static final String DB_USER = AppProperties.get("db.username");
    private static final String DB_PASSWORD = AppProperties.get("db.password");
    private static final String DB_DRIVER = "com.mysql.cj.jdbc.Driver";

    /**
     * Establish connection to database
     * 
     * @return Connection object
     */
    public static Connection getConnection() {
        Connection conn = null;
        try {
            // Load MySQL JDBC Driver
            Class.forName(DB_DRIVER);

            // Create connection
            conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
            System.out.println("✓ Database connected successfully");

        } catch (ClassNotFoundException e) {
            System.out.println("✗ MySQL JDBC Driver not found: " + e.getMessage());
            e.printStackTrace();
        } catch (SQLException e) {
            System.out.println("✗ Database connection failed: " + e.getMessage());
            e.printStackTrace();
        }

        return conn;
    }

    /**
     * Close database connection
     * 
     * @param conn Connection object to close
     */
    public static void closeConnection(Connection conn) {
        try {
            if (conn != null && !conn.isClosed()) {
                conn.close();
                System.out.println("✓ Database connection closed");
            }
        } catch (SQLException e) {
            System.out.println("✗ Error closing connection: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Test database connection
     */
    public static void testConnection() {
        Connection conn = getConnection();
        if (conn != null) {
            System.out.println("✓ Database test connection successful");
            closeConnection(conn);
        } else {
            System.out.println("✗ Database test connection failed");
        }
    }
}
