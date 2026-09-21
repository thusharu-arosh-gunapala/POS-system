-- V21__multi_branch_support.sql
-- Multi-branch management and organization

CREATE TABLE IF NOT EXISTS location_branches (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    branch_code VARCHAR(40) NOT NULL UNIQUE,
    branch_name VARCHAR(120) NOT NULL,
    branch_manager_name VARCHAR(120),
    city VARCHAR(60),
    district VARCHAR(60),
    address VARCHAR(255),
    phone VARCHAR(20),
    email VARCHAR(140),
    is_headquarter TINYINT(1) NOT NULL DEFAULT 0,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    opening_date DATE,
    notes VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_active (is_active),
    KEY idx_city (city)
);

CREATE TABLE IF NOT EXISTS branch_user_assignment (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    branch_id BIGINT NOT NULL,
    assignment_date DATE NOT NULL,
    is_primary_branch TINYINT(1) NOT NULL DEFAULT 0,
    can_view_other_branches TINYINT(1) NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_user_branch (user_id, branch_id),
    UNIQUE KEY uk_user_primary (user_id, is_primary_branch)
);

CREATE TABLE IF NOT EXISTS branch_stock_allocation (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    branch_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    allocated_quantity DECIMAL(14,3),
    minimum_stock_level DECIMAL(14,3),
    is_available TINYINT(1) NOT NULL DEFAULT 1,
    last_updated TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_branch_product (branch_id, product_id),
    UNIQUE KEY uk_branch_product (branch_id, product_id)
);

CREATE TABLE IF NOT EXISTS stock_transfers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    transfer_number VARCHAR(40) NOT NULL UNIQUE,
    from_branch_id BIGINT NOT NULL,
    to_branch_id BIGINT NOT NULL,
    transfer_date DATETIME NOT NULL,
    expected_delivery DATE,
    actual_delivery DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'INITIATED',
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_transfer_date (transfer_date),
    KEY idx_status (status),
    KEY idx_branches (from_branch_id, to_branch_id)
);

CREATE TABLE IF NOT EXISTS branch_performance (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    branch_id BIGINT NOT NULL,
    report_date DATE NOT NULL,
    daily_sales DECIMAL(14,2) DEFAULT 0,
    daily_profit DECIMAL(14,2) DEFAULT 0,
    transaction_count INT DEFAULT 0,
    avg_transaction_value DECIMAL(14,2) DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_branch_date (branch_id, report_date),
    UNIQUE KEY uk_branch_date (branch_id, report_date)
);

-- Insert default headquarters branch
INSERT IGNORE INTO location_branches (branch_code, branch_name, is_headquarter, is_active)
VALUES ('HQ-001', 'Headquarters', 1, 1);
