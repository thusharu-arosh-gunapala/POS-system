CREATE TABLE IF NOT EXISTS production (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    production_no VARCHAR(40) NOT NULL UNIQUE,
    batch_no VARCHAR(60) NOT NULL UNIQUE,
    production_at DATETIME NOT NULL,
    production_type VARCHAR(30) NOT NULL,
    status VARCHAR(20) NOT NULL,
    finished_product_id BIGINT NOT NULL,
    finished_product_code VARCHAR(40) NOT NULL,
    finished_product_name VARCHAR(160) NOT NULL,
    finished_barcode VARCHAR(80),
    finished_category VARCHAR(120),
    finished_unit VARCHAR(30) NOT NULL,
    selling_unit VARCHAR(30) NOT NULL,
    qty_produced DECIMAL(14,3) NOT NULL DEFAULT 0,
    packed_date DATE,
    expiry_date DATE,
    image_path VARCHAR(255),
    notes VARCHAR(500),
    packaging_cost DECIMAL(14,2) NOT NULL DEFAULT 0,
    labor_cost DECIMAL(14,2) NOT NULL DEFAULT 0,
    transport_cost DECIMAL(14,2) NOT NULL DEFAULT 0,
    utility_cost DECIMAL(14,2) NOT NULL DEFAULT 0,
    other_cost DECIMAL(14,2) NOT NULL DEFAULT 0,
    raw_material_cost DECIMAL(14,2) NOT NULL DEFAULT 0,
    total_production_cost DECIMAL(14,2) NOT NULL DEFAULT 0,
    cost_per_unit DECIMAL(14,4) NOT NULL DEFAULT 0,
    suggested_selling_price DECIMAL(14,2) NOT NULL DEFAULT 0,
    profit_margin_pct DECIMAL(8,2) NOT NULL DEFAULT 0,
    wastage_qty DECIMAL(14,3) NOT NULL DEFAULT 0,
    wastage_type VARCHAR(60),
    wastage_reason VARCHAR(255),
    branch_name VARCHAR(120),
    approved_by BIGINT,
    created_by BIGINT NOT NULL,
    updated_by BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_production_finished_product FOREIGN KEY (finished_product_id) REFERENCES products(id),
    CONSTRAINT fk_production_approved_by FOREIGN KEY (approved_by) REFERENCES users(id),
    CONSTRAINT fk_production_created_by FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT fk_production_updated_by FOREIGN KEY (updated_by) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS production_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    production_id BIGINT NOT NULL,
    raw_material_id BIGINT NOT NULL,
    raw_material_code VARCHAR(40) NOT NULL,
    raw_material_name VARCHAR(160) NOT NULL,
    available_stock DECIMAL(14,3) NOT NULL DEFAULT 0,
    unit VARCHAR(30) NOT NULL,
    qty_required DECIMAL(14,3) NOT NULL DEFAULT 0,
    cost_per_unit DECIMAL(14,2) NOT NULL DEFAULT 0,
    total_cost DECIMAL(14,2) NOT NULL DEFAULT 0,
    CONSTRAINT fk_production_items_production FOREIGN KEY (production_id) REFERENCES production(id) ON DELETE CASCADE,
    CONSTRAINT fk_production_items_raw_product FOREIGN KEY (raw_material_id) REFERENCES products(id)
);

CREATE TABLE IF NOT EXISTS wastage (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    production_id BIGINT NOT NULL,
    qty DECIMAL(14,3) NOT NULL,
    wastage_type VARCHAR(60),
    reason VARCHAR(255),
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_wastage_production FOREIGN KEY (production_id) REFERENCES production(id) ON DELETE CASCADE,
    CONSTRAINT fk_wastage_created_by FOREIGN KEY (created_by) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS approvals (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ref_type VARCHAR(40) NOT NULL,
    ref_id BIGINT NOT NULL,
    action VARCHAR(40),
    approved_by BIGINT,
    remarks VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_approvals_approved_by FOREIGN KEY (approved_by) REFERENCES users(id)
);

CREATE INDEX idx_production_date_status ON production(production_at, status);
CREATE INDEX idx_production_finished_product ON production(finished_product_id);
CREATE INDEX idx_production_items_production ON production_items(production_id);
CREATE INDEX idx_wastage_production ON wastage(production_id);
CREATE INDEX idx_approvals_ref ON approvals(ref_type, ref_id);

INSERT IGNORE INTO permissions (module, action, code)
VALUES
('PRODUCTION', 'VIEW', 'production:view'),
('PRODUCTION', 'ADD', 'production:add'),
('PRODUCTION', 'EDIT', 'production:edit'),
('PRODUCTION', 'DELETE', 'production:delete'),
('PRODUCTION', 'COMPLETE', 'production:complete'),
('PRODUCTION', 'CANCEL', 'production:cancel'),
('PRODUCTION', 'APPROVE', 'production:approve'),
('PRODUCTION', 'PRINT', 'production:print');

INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'production:view',
    'production:add',
    'production:edit',
    'production:delete',
    'production:complete',
    'production:cancel',
    'production:approve',
    'production:print'
)
WHERE r.name IN ('ADMIN', 'MANAGER');

INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'production:view',
    'production:add',
    'production:edit',
    'production:complete',
    'production:print'
)
WHERE r.name IN ('STOCK_KEEPER', 'PACKAGING_OFFICER');
