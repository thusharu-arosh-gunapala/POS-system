CREATE TABLE petty_cash (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    opening_amount DECIMAL(12, 2) NOT NULL,
    closing_amount DECIMAL(12, 2),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    approved_by BIGINT,
    approved_at DATETIME,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (approved_by) REFERENCES users(id) ON DELETE SET NULL
);

CREATE INDEX idx_petty_cash_user ON petty_cash(user_id);
CREATE INDEX idx_petty_cash_status ON petty_cash(status);
CREATE INDEX idx_petty_cash_created ON petty_cash(created_at);
