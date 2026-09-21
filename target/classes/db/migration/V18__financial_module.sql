-- V18__financial_module.sql
-- Financial module: Cash management, expenses, vouchers, petty cash

CREATE TABLE IF NOT EXISTS expense_categories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(255),
    budget_limit DECIMAL(14,2),
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS cash_register_sessions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    session_number VARCHAR(40) NOT NULL UNIQUE,
    cashier_id BIGINT NOT NULL,
    opening_balance DECIMAL(14,2) NOT NULL DEFAULT 0,
    opening_time DATETIME NOT NULL,
    expected_closing_balance DECIMAL(14,2),
    actual_closing_balance DECIMAL(14,2),
    closing_time DATETIME,
    variance_amount DECIMAL(14,2),
    variance_reason VARCHAR(255),
    approved_by BIGINT,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    notes VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_cash_session_cashier FOREIGN KEY (cashier_id) REFERENCES users(id),
    CONSTRAINT fk_cash_session_approver FOREIGN KEY (approved_by) REFERENCES users(id),
    KEY idx_cashier_session_date (cashier_id, opening_time)
);

CREATE TABLE IF NOT EXISTS cash_in_out_entries (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    session_id BIGINT NOT NULL,
    entry_type VARCHAR(20) NOT NULL,
    amount DECIMAL(14,2) NOT NULL,
    reason VARCHAR(255) NOT NULL,
    reference_type VARCHAR(40),
    reference_id BIGINT,
    notes VARCHAR(255),
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_cash_entry_session FOREIGN KEY (session_id) REFERENCES cash_register_sessions(id),
    CONSTRAINT fk_cash_entry_user FOREIGN KEY (created_by) REFERENCES users(id),
    KEY idx_session_date (session_id, created_at)
);

CREATE TABLE IF NOT EXISTS expenses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    expense_number VARCHAR(40) NOT NULL UNIQUE,
    expense_date DATETIME NOT NULL,
    category_id BIGINT NOT NULL,
    amount DECIMAL(14,2) NOT NULL,
    description TEXT,
    invoice_number VARCHAR(60),
    supplier_id BIGINT,
    payment_method VARCHAR(20) NOT NULL,
    reference_number VARCHAR(100),
    approved_by BIGINT,
    approval_date DATETIME,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    notes VARCHAR(500),
    created_by BIGINT NOT NULL,
    updated_by BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_expense_category FOREIGN KEY (category_id) REFERENCES expense_categories(id),
    CONSTRAINT fk_expense_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers(id),
    CONSTRAINT fk_expense_approver FOREIGN KEY (approved_by) REFERENCES users(id),
    CONSTRAINT fk_expense_created_by FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT fk_expense_updated_by FOREIGN KEY (updated_by) REFERENCES users(id),
    KEY idx_expense_date_category (expense_date, category_id),
    KEY idx_expense_status (status)
);

CREATE TABLE IF NOT EXISTS vouchers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    voucher_number VARCHAR(40) NOT NULL UNIQUE,
    voucher_type VARCHAR(30) NOT NULL,
    voucher_date DATETIME NOT NULL,
    amount DECIMAL(14,2) NOT NULL,
    description TEXT,
    reason VARCHAR(255),
    reference_type VARCHAR(40),
    reference_id BIGINT,
    approved_by BIGINT,
    approval_date DATETIME,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    notes VARCHAR(500),
    created_by BIGINT NOT NULL,
    updated_by BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_voucher_approver FOREIGN KEY (approved_by) REFERENCES users(id),
    CONSTRAINT fk_voucher_created_by FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT fk_voucher_updated_by FOREIGN KEY (updated_by) REFERENCES users(id),
    KEY idx_voucher_date (voucher_date),
    KEY idx_voucher_type (voucher_type),
    KEY idx_voucher_ref (reference_type, reference_id)
);

CREATE TABLE IF NOT EXISTS petty_cash_advances (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    advance_number VARCHAR(40) NOT NULL UNIQUE,
    employee_id BIGINT NOT NULL,
    advance_amount DECIMAL(14,2) NOT NULL,
    advance_date DATETIME NOT NULL,
    purpose VARCHAR(255) NOT NULL,
    expected_settlement_date DATE,
    actual_settlement_date DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    notes VARCHAR(500),
    approved_by BIGINT,
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_petty_advance_employee FOREIGN KEY (employee_id) REFERENCES users(id),
    CONSTRAINT fk_petty_advance_approver FOREIGN KEY (approved_by) REFERENCES users(id),
    CONSTRAINT fk_petty_advance_created_by FOREIGN KEY (created_by) REFERENCES users(id),
    KEY idx_employee_status (employee_id, status)
);

CREATE TABLE IF NOT EXISTS petty_cash_settlements (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    advance_id BIGINT NOT NULL,
    settlement_date DATETIME NOT NULL,
    amount_settled DECIMAL(14,2) NOT NULL,
    items_count INT,
    description TEXT,
    approved_by BIGINT,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    notes VARCHAR(500),
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_settlement_advance FOREIGN KEY (advance_id) REFERENCES petty_cash_advances(id),
    CONSTRAINT fk_settlement_approver FOREIGN KEY (approved_by) REFERENCES users(id),
    CONSTRAINT fk_settlement_created_by FOREIGN KEY (created_by) REFERENCES users(id),
    KEY idx_advance_settlement (advance_id, settlement_date)
);

CREATE TABLE IF NOT EXISTS bank_accounts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    account_number VARCHAR(30) NOT NULL UNIQUE,
    bank_name VARCHAR(120) NOT NULL,
    account_holder_name VARCHAR(120) NOT NULL,
    account_type VARCHAR(30) NOT NULL,
    branch_code VARCHAR(20),
    opening_balance DECIMAL(14,2) NOT NULL DEFAULT 0,
    current_balance DECIMAL(14,2) NOT NULL DEFAULT 0,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    last_reconciliation_date DATE,
    notes VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS bank_reconciliation (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    account_id BIGINT NOT NULL,
    reconciliation_date DATE NOT NULL,
    bank_statement_balance DECIMAL(14,2) NOT NULL,
    system_balance DECIMAL(14,2) NOT NULL,
    variance_amount DECIMAL(14,2),
    reconciliation_status VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS',
    approved_by BIGINT,
    approval_date DATETIME,
    notes TEXT,
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_recon_account FOREIGN KEY (account_id) REFERENCES bank_accounts(id),
    CONSTRAINT fk_recon_approver FOREIGN KEY (approved_by) REFERENCES users(id),
    CONSTRAINT fk_recon_created_by FOREIGN KEY (created_by) REFERENCES users(id),
    UNIQUE KEY uk_account_date (account_id, reconciliation_date)
);

-- Indexes for performance
CREATE INDEX idx_expense_categories_active ON expense_categories(is_active);
CREATE INDEX idx_cash_sessions_status ON cash_register_sessions(status);
CREATE INDEX idx_vouchers_ref_type ON vouchers(reference_type, reference_id);

-- Permission seeds for financial module
INSERT IGNORE INTO permissions (module, action, code)
VALUES
('FINANCIAL', 'VIEW', 'financial:view'),
('FINANCIAL', 'MANAGE_CASH', 'financial:manage_cash'),
('FINANCIAL', 'MANAGE_EXPENSES', 'financial:manage_expenses'),
('FINANCIAL', 'MANAGE_VOUCHERS', 'financial:manage_vouchers'),
('FINANCIAL', 'RECONCILE', 'financial:reconcile'),
('FINANCIAL', 'APPROVE_EXPENSES', 'financial:approve_expenses'),
('FINANCIAL', 'VIEW_REPORTS', 'financial:view_reports');

-- Assign financial permissions to roles
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'financial:view',
    'financial:manage_cash',
    'financial:manage_expenses',
    'financial:manage_vouchers',
    'financial:reconcile',
    'financial:approve_expenses',
    'financial:view_reports'
)
WHERE r.name IN ('ADMIN', 'MANAGER', 'ACCOUNTANT');

INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'financial:view',
    'financial:view_reports'
)
WHERE r.name = 'CASHIER';
