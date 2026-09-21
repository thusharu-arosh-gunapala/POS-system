-- V20__user_activity_logs.sql
-- Complete user activity audit trail system

CREATE TABLE IF NOT EXISTS user_activity_logs_extended (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    activity_type VARCHAR(60) NOT NULL,
    module VARCHAR(60) NOT NULL,
    action VARCHAR(60) NOT NULL,
    entity_type VARCHAR(60),
    entity_id BIGINT,
    details_json JSON,
    ipaddress VARCHAR(45),
    status VARCHAR(20) DEFAULT 'SUCCESS',
    error_message VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_user_date (user_id, created_at),
    KEY idx_activity (activity_type),
    KEY idx_module_action (module, action),
    KEY idx_date (created_at)
);

CREATE TABLE IF NOT EXISTS entity_audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    entity_type VARCHAR(60) NOT NULL,
    entity_id BIGINT NOT NULL,
    operation VARCHAR(20) NOT NULL,
    old_values JSON,
    new_values JSON,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_entity (entity_type, entity_id),
    KEY idx_operation (operation),
    KEY idx_date (created_at)
);

CREATE TABLE IF NOT EXISTS login_audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    username VARCHAR(100) NOT NULL,
    login_status VARCHAR(20) NOT NULL,
    failure_reason VARCHAR(255),
    ipaddress VARCHAR(45),
    login_time DATETIME NOT NULL,
    logout_time DATETIME,
    session_duration_seconds INT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_user (user_id),
    KEY idx_status (login_status),
    KEY idx_date (login_time)
);

CREATE TABLE IF NOT EXISTS data_export_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    export_type VARCHAR(60) NOT NULL,
    export_format VARCHAR(20) NOT NULL,
    row_count INT,
    file_size_bytes BIGINT,
    export_reason VARCHAR(255),
    export_result VARCHAR(20) DEFAULT 'SUCCESS',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_user_date (user_id, created_at),
    KEY idx_type (export_type),
    KEY idx_date (created_at)
);
