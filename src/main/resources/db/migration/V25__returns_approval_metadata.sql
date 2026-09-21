-- V25__returns_approval_metadata.sql
-- Adds approval metadata for sales/purchase return workflow.

ALTER TABLE sales_returns
    ADD COLUMN approved_by BIGINT NULL AFTER approval_status,
    ADD COLUMN approved_at DATETIME NULL AFTER approved_by,
    ADD COLUMN rejection_reason VARCHAR(255) NULL AFTER approved_at;

ALTER TABLE sales_returns
    ADD INDEX idx_sales_returns_approved_by (approved_by);

ALTER TABLE sales_returns
    ADD CONSTRAINT fk_sales_returns_approved_by
        FOREIGN KEY (approved_by) REFERENCES users(id);

ALTER TABLE purchase_returns
    ADD COLUMN approved_by BIGINT NULL AFTER approval_status,
    ADD COLUMN approved_at DATETIME NULL AFTER approved_by,
    ADD COLUMN rejection_reason VARCHAR(255) NULL AFTER approved_at;

ALTER TABLE purchase_returns
    ADD INDEX idx_purchase_returns_approved_by (approved_by);

ALTER TABLE purchase_returns
    ADD CONSTRAINT fk_purchase_returns_approved_by
        FOREIGN KEY (approved_by) REFERENCES users(id);
