-- ============================================================
-- SmartPOS Pro - Complete Database Schema
-- For Category, Supplier, Customer, and Purchase Management
-- ============================================================

-- Drop tables if they exist (for fresh setup)
DROP TABLE IF EXISTS purchase_items;
DROP TABLE IF EXISTS purchase;
DROP TABLE IF EXISTS customer;
DROP TABLE IF EXISTS supplier;
DROP TABLE IF EXISTS category;
DROP TABLE IF EXISTS product;

-- ============================================================
-- 1. CATEGORY TABLE
-- ============================================================
CREATE TABLE category (
    category_id INT PRIMARY KEY AUTO_INCREMENT,
    category_name VARCHAR(100) UNIQUE NOT NULL,
    description TEXT,
    status VARCHAR(20) DEFAULT 'Active',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 2. SUPPLIER TABLE
-- ============================================================
CREATE TABLE supplier (
    supplier_id INT PRIMARY KEY AUTO_INCREMENT,
    supplier_name VARCHAR(150) NOT NULL,
    contact_person VARCHAR(150),
    phone VARCHAR(20) UNIQUE,
    email VARCHAR(100),
    address TEXT,
    company_name VARCHAR(150),
    supplier_type VARCHAR(50),
    status VARCHAR(20) DEFAULT 'Active',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_phone (phone),
    INDEX idx_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 3. CUSTOMER TABLE
-- ============================================================
CREATE TABLE customer (
    customer_id INT PRIMARY KEY AUTO_INCREMENT,
    customer_name VARCHAR(150) NOT NULL,
    phone VARCHAR(20) UNIQUE,
    email VARCHAR(100),
    address TEXT,
    customer_type VARCHAR(50),
    credit_limit DECIMAL(10,2) DEFAULT 0.00,
    outstanding_balance DECIMAL(10,2) DEFAULT 0.00,
    status VARCHAR(20) DEFAULT 'Active',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_phone (phone),
    INDEX idx_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 4. PRODUCT TABLE (Inventory)
-- ============================================================
CREATE TABLE product (
    product_id INT PRIMARY KEY AUTO_INCREMENT,
    product_name VARCHAR(150) NOT NULL,
    category_id INT,
    supplier_id INT,
    stock_quantity DECIMAL(10,2) DEFAULT 0,
    buying_price DECIMAL(10,2),
    selling_price DECIMAL(10,2),
    unit_type VARCHAR(50),
    status VARCHAR(20) DEFAULT 'Active',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (category_id) REFERENCES category(category_id),
    FOREIGN KEY (supplier_id) REFERENCES supplier(supplier_id),
    INDEX idx_category (category_id),
    INDEX idx_supplier (supplier_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 5. PURCHASE TABLE
-- ============================================================
CREATE TABLE purchase (
    purchase_id INT PRIMARY KEY AUTO_INCREMENT,
    supplier_id INT NOT NULL,
    invoice_number VARCHAR(100) UNIQUE NOT NULL,
    purchase_date DATE NOT NULL,
    grand_total DECIMAL(10,2) DEFAULT 0.00,
    discount DECIMAL(10,2) DEFAULT 0.00,
    paid_amount DECIMAL(10,2) DEFAULT 0.00,
    balance_amount DECIMAL(10,2) DEFAULT 0.00,
    payment_method VARCHAR(50),
    purchase_status VARCHAR(50) DEFAULT 'Pending',
    notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (supplier_id) REFERENCES supplier(supplier_id),
    INDEX idx_supplier (supplier_id),
    INDEX idx_date (purchase_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 6. PURCHASE_ITEMS TABLE
-- ============================================================
CREATE TABLE purchase_items (
    purchase_item_id INT PRIMARY KEY AUTO_INCREMENT,
    purchase_id INT NOT NULL,
    product_id INT,
    category_id INT,
    quantity DECIMAL(10,2),
    unit_type VARCHAR(50),
    buying_price DECIMAL(10,2),
    selling_price DECIMAL(10,2),
    total_amount DECIMAL(10,2),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (purchase_id) REFERENCES purchase(purchase_id) ON DELETE CASCADE,
    FOREIGN KEY (product_id) REFERENCES product(product_id),
    FOREIGN KEY (category_id) REFERENCES category(category_id),
    INDEX idx_purchase (purchase_id),
    INDEX idx_product (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- Sample data for testing
-- ============================================================

-- Insert sample categories
INSERT INTO category (category_name, description, status) VALUES
('Grains & Rice', 'Rice varieties and grain products', 'Active'),
('Dairy & Milk', 'Milk, yogurt, and dairy products', 'Active'),
('Bakery', 'Bread, biscuits, and bakery items', 'Active'),
('Oils & Condiments', 'Cooking oils and condiments', 'Active'),
('Beverages', 'Tea, coffee, and beverages', 'Active');

-- Insert sample suppliers
INSERT INTO supplier (supplier_name, contact_person, phone, email, address, company_name, supplier_type, status) VALUES
('Metro Supplies Ltd', 'Mr. Rajesh Kumar', '0771234567', 'rajesh@metrosupplies.com', '45 Main Street, Colombo', 'Metro Group', 'Product Supplier', 'Active'),
('National Wholesale Co', 'Ms. Priya Silva', '0772345678', 'priya@nationalwholesale.com', '78 Galle Road, Colombo', 'National Group', 'Ingredient Supplier', 'Active'),
('Fresh Farms Ltd', 'Mr. Arjun Perera', '0773456789', 'arjun@freshfarms.lk', '123 Flower Road, Kandy', 'Fresh Group', 'Both', 'Active');

-- Insert sample customers
INSERT INTO customer (customer_name, phone, email, address, customer_type, credit_limit, outstanding_balance, status) VALUES
('Roshan Kumara', '0712345678', 'roshan@email.com', '456 Palm Avenue, Colombo', 'Retail', 5000.00, 0.00, 'Active'),
('Amila Silva', '0723456789', 'amila@email.com', '78 Green Lane, Kandy', 'Wholesale', 15000.00, 3000.00, 'Active'),
('Priya Sharma', '0734567890', 'priya@email.com', '123 Rose Garden, Colombo', 'Shop Customer', 2000.00, 500.00, 'Active');

-- ============================================================
-- Create Indexes for Performance
-- ============================================================
CREATE INDEX idx_category_status ON category(status);
CREATE INDEX idx_supplier_status ON supplier(status);
CREATE INDEX idx_customer_status ON customer(status);
CREATE INDEX idx_product_category ON product(category_id);
CREATE INDEX idx_product_status ON product(status);
CREATE INDEX idx_purchase_status ON purchase(purchase_status);

-- ============================================================
-- Database setup complete!
-- ============================================================
