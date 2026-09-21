-- V22__hardware_integration.sql
-- Hardware device configuration and management

CREATE TABLE IF NOT EXISTS hardware_devices (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    device_code VARCHAR(40) NOT NULL UNIQUE,
    device_type VARCHAR(40) NOT NULL,
    device_name VARCHAR(120),
    brand VARCHAR(60),
    model VARCHAR(60),
    serial_number VARCHAR(80),
    connection_type VARCHAR(40),
    ip_address VARCHAR(45),
    port_number INT,
    physical_location VARCHAR(120),
    installation_date DATE,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    notes VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_type (device_type),
    KEY idx_active (is_active)
);

CREATE TABLE IF NOT EXISTS device_configuration (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    device_id BIGINT NOT NULL,
    config_key VARCHAR(100) NOT NULL,
    config_value VARCHAR(500),
    is_required TINYINT(1) NOT NULL DEFAULT 0,
    last_updated TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_device_config (device_id, config_key),
    UNIQUE KEY uk_device_key (device_id, config_key)
);

CREATE TABLE IF NOT EXISTS device_activity_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    device_id BIGINT NOT NULL,
    activity_type VARCHAR(60) NOT NULL,
    activity_status VARCHAR(20) NOT NULL,
    details VARCHAR(500),
    error_code VARCHAR(60),
    error_message VARCHAR(500),
    user_id BIGINT,
    duration_ms INT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_device_date (device_id, created_at),
    KEY idx_status (activity_status),
    KEY idx_date (created_at)
);

CREATE TABLE IF NOT EXISTS device_maintenance_schedule (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    device_id BIGINT NOT NULL,
    maintenance_type VARCHAR(40) NOT NULL,
    last_maintenance_date DATE,
    next_maintenance_date DATE,
    maintenance_notes TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_device_date (device_id, next_maintenance_date),
    KEY idx_status (status)
);

-- Seed device types
INSERT IGNORE INTO hardware_devices (device_code, device_type, device_name, is_active)
VALUES
('SCANNER-001', 'BARCODE_SCANNER', 'Barcode Scanner USB', 1),
('PRINTER-001', 'THERMAL_PRINTER', 'Thermal Receipt Printer 58mm', 1),
('DRAWER-001', 'CASH_DRAWER', 'Electronic Cash Drawer', 1),
('SCALE-001', 'WEIGHING_SCALE', 'Digital Weighing Scale', 1),
('DISPLAY-001', 'CUSTOMER_DISPLAY', 'Customer Display 2x20', 1);
