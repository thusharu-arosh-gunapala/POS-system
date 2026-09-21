-- V19__returns_module.sql
-- Returns management: Sales returns and purchase returns

CREATE TABLE IF NOT EXISTS sales_returns (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    return_number VARCHAR(40) NOT NULL UNIQUE,
    original_sale_id BIGINT NOT NULL,
    return_date DATETIME NOT NULL,
    return_type VARCHAR(30) NOT NULL,
    total_return_amount DECIMAL(14,2) NOT NULL,
    refund_method VARCHAR(20),
    refund_amount DECIMAL(14,2),
    credit_amount DECIMAL(14,2),
    reason_category VARCHAR(60),
    reason_details TEXT,
    approval_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_sale_date (original_sale_id, return_date),
    KEY idx_status (approval_status)
);

CREATE TABLE IF NOT EXISTS purchase_returns (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    return_number VARCHAR(40) NOT NULL UNIQUE,
    original_purchase_id BIGINT NOT NULL,
    supplier_id BIGINT NOT NULL,
    return_date DATETIME NOT NULL,
    total_return_amount DECIMAL(14,2) NOT NULL,
    reason_category VARCHAR(60),
    reason_details TEXT,
    approval_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_purchase_date (original_purchase_id, return_date),
    KEY idx_status (approval_status)
);

CREATE TABLE IF NOT EXISTS return_reasons (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    reason_code VARCHAR(40) NOT NULL UNIQUE,
    reason_description VARCHAR(255) NOT NULL,
    category VARCHAR(60),
    apply_to VARCHAR(20),
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Seed return reasons
INSERT IGNORE INTO return_reasons (reason_code, reason_description, category, apply_to)
VALUES
('DEFECT', 'Product is defective', 'Quality', 'SALES'),
('EXPIRED', 'Product expired', 'Quality', 'SALES'),
('DAMAGE', 'Product damaged/broken', 'Physical', 'SALES'),
('WRONG_ITEM', 'Wrong item received', 'Fulfillment', 'SALES'),
('CHANGE_MIND', 'Customer change of mind', 'Customer', 'SALES'),
('WRONG_QTY', 'Wrong quantity/items', 'Fulfillment', 'PURCHASE'),
('IN_TRANSIT_DAMAGE', 'Items damaged in transit', 'Logistics', 'PURCHASE'),
('QUALITY_ISSUE', 'Poor quality/specifications', 'Quality', 'PURCHASE');
