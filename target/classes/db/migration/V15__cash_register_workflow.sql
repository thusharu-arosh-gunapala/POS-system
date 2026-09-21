CREATE TABLE cash_register (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    opening_amount DECIMAL(12, 2) NOT NULL,
    closing_amount DECIMAL(12, 2),
    expected_amount DECIMAL(12, 2),
    difference_amount DECIMAL(12, 2),
    status VARCHAR(30) NOT NULL DEFAULT 'pending_open',
    approved_open_by BIGINT,
    approved_close_by BIGINT,
    open_notes VARCHAR(500),
    close_notes VARCHAR(500),
    open_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    close_time DATETIME,
    open_date DATE GENERATED ALWAYS AS (DATE(open_time)) STORED,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_cash_register_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_cash_register_open_approver FOREIGN KEY (approved_open_by) REFERENCES users(id),
    CONSTRAINT fk_cash_register_close_approver FOREIGN KEY (approved_close_by) REFERENCES users(id),
    UNIQUE KEY uk_cash_register_user_date (user_id, open_date)
);

CREATE INDEX idx_cash_register_status ON cash_register(status);
CREATE INDEX idx_cash_register_open_time ON cash_register(open_time);
