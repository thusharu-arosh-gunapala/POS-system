-- V23__backup_and_reporting_infrastructure.sql
-- Backup/restore system and reporting configuration

CREATE TABLE IF NOT EXISTS backup_jobs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    job_name VARCHAR(120) NOT NULL,
    backup_type VARCHAR(40) NOT NULL,
    schedule_frequency VARCHAR(40),
    backup_time TIME,
    last_backup_date DATETIME,
    next_backup_date DATETIME,
    retention_days INT DEFAULT 30,
    storage_location VARCHAR(500),
    is_enabled TINYINT(1) NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_enabled (is_enabled)
);

CREATE TABLE IF NOT EXISTS backup_execution_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    backup_job_id BIGINT NOT NULL,
    backup_start_time DATETIME NOT NULL,
    backup_end_time DATETIME,
    backup_size_bytes BIGINT,
    file_path VARCHAR(500),
    backup_status VARCHAR(20) NOT NULL,
    error_message VARCHAR(500),
    record_count BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_job_date (backup_job_id, backup_start_time),
    KEY idx_status (backup_status),
    KEY idx_date (backup_start_time)
);

CREATE TABLE IF NOT EXISTS restore_operations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    restore_from_backup_id BIGINT NOT NULL,
    restore_start_time DATETIME NOT NULL,
    restore_end_time DATETIME,
    restore_status VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS',
    user_id BIGINT,
    reason VARCHAR(255),
    records_restored BIGINT,
    error_message VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_status (restore_status),
    KEY idx_date (restore_start_time)
);

CREATE TABLE IF NOT EXISTS report_templates (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_code VARCHAR(40) NOT NULL UNIQUE,
    report_name VARCHAR(120) NOT NULL,
    report_category VARCHAR(60),
    description TEXT,
    module VARCHAR(60),
    template_type VARCHAR(40),
    query_type VARCHAR(40),
    default_format VARCHAR(20) DEFAULT 'PDF',
    is_scheduled_report TINYINT(1) NOT NULL DEFAULT 0,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_category (report_category),
    KEY idx_active (is_active)
);

CREATE TABLE IF NOT EXISTS report_execution_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_template_id BIGINT NOT NULL,
    execution_start_time DATETIME NOT NULL,
    execution_end_time DATETIME,
    execution_status VARCHAR(20) NOT NULL,
    format_type VARCHAR(20),
    file_path VARCHAR(500),
    record_count INT,
    generated_by BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_template_date (report_template_id, execution_start_time),
    KEY idx_status (execution_status),
    KEY idx_date (execution_start_time)
);

-- Seed backup job
INSERT IGNORE INTO backup_jobs (job_name, backup_type, schedule_frequency, backup_time, is_enabled)
VALUES ('Daily Full Backup', 'FULL', 'DAILY', '23:30:00', 1);

-- Seed core report templates
INSERT IGNORE INTO report_templates (report_code, report_name, report_category, module, template_type, description)
VALUES
('SALES_SUMMARY', 'Daily Sales Summary', 'SALES', 'POS', 'SCHEDULED', 'Daily sales totals and payment methods'),
('INVENTORY_STOCK', 'Stock Level Report', 'INVENTORY', 'INVENTORY', 'ON_DEMAND', 'Current stock levels across branches'),
('EXPENSE_REPORT', 'Expense Summary', 'FINANCIAL', 'FINANCIAL', 'SCHEDULED', 'Daily/monthly expense breakdown'),
('PURCHASE_ANALYSIS', 'Purchase Analysis', 'PURCHASE', 'PURCHASE', 'ON_DEMAND', 'Supplier-wise purchase analysis'),
('CUSTOMER_REPORT', 'Customer Summary', 'CUSTOMER', 'CUSTOMER', 'ON_DEMAND', 'Customer transaction history'),
('PRODUCTION_YIELD', 'Production Yield Report', 'PRODUCTION', 'PRODUCTION', 'SCHEDULED', 'Production batches and yield analysis'),
('PROFIT_LOSS', 'Profit & Loss Statement', 'FINANCIAL', 'FINANCIAL', 'SCHEDULED', 'Monthly P&L statement'),
('TAX_REPORT', 'Tax Summary Report', 'TAX', 'FINANCIAL', 'ON_DEMAND', 'Tax liability summary');
