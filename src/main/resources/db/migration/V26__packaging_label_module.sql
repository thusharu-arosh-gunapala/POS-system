-- V26__packaging_label_module.sql
-- Packaging and label printing tables. Printing is audit-only and never mutates stock.

CREATE TABLE IF NOT EXISTS packaging_label_sizes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    size_code VARCHAR(40) NOT NULL UNIQUE,
    label_name VARCHAR(120) NOT NULL,
    width_mm DECIMAL(10,2) NOT NULL,
    height_mm DECIMAL(10,2) NOT NULL,
    margin_mm DECIMAL(10,2) NOT NULL DEFAULT 0,
    orientation VARCHAR(20) NOT NULL DEFAULT 'PORTRAIT',
    is_custom TINYINT(1) NOT NULL DEFAULT 0,
    is_default TINYINT(1) NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS packaging_label_templates (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    template_code VARCHAR(40) NOT NULL UNIQUE,
    template_name VARCHAR(120) NOT NULL,
    template_type VARCHAR(40) NOT NULL,
    width_text VARCHAR(30) NOT NULL,
    height_text VARCHAR(30) NOT NULL,
    margin_text VARCHAR(30) NOT NULL,
    orientation VARCHAR(20) NOT NULL DEFAULT 'PORTRAIT',
    layout_definition LONGTEXT,
    is_default TINYINT(1) NOT NULL DEFAULT 0,
    created_by BIGINT NULL,
    updated_by BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS packaging_product_translations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    language_code VARCHAR(20) NOT NULL,
    translated_name VARCHAR(255),
    ingredients_text LONGTEXT,
    nutrition_text LONGTEXT,
    static_text LONGTEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_packaging_product_language (product_id, language_code),
    CONSTRAINT fk_packaging_product_translations_product FOREIGN KEY (product_id) REFERENCES products(id)
);

CREATE TABLE IF NOT EXISTS packaging_ingredients (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    language_code VARCHAR(20) NOT NULL,
    ingredients_text LONGTEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_packaging_ingredients (product_id, language_code),
    CONSTRAINT fk_packaging_ingredients_product FOREIGN KEY (product_id) REFERENCES products(id)
);

CREATE TABLE IF NOT EXISTS packaging_nutrition_information (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    energy VARCHAR(50),
    protein VARCHAR(50),
    total_fat VARCHAR(50),
    saturated_fat VARCHAR(50),
    trans_fat VARCHAR(50),
    carbohydrates VARCHAR(50),
    total_sugar VARCHAR(50),
    added_sugar VARCHAR(50),
    sodium VARCHAR(50),
    salt VARCHAR(50),
    fibre VARCHAR(50),
    calcium VARCHAR(50),
    iron VARCHAR(50),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_packaging_nutrition_product (product_id),
    CONSTRAINT fk_packaging_nutrition_product FOREIGN KEY (product_id) REFERENCES products(id)
);

CREATE TABLE IF NOT EXISTS packaging_batch_information (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    batch_number VARCHAR(80) NOT NULL,
    manufacture_date DATE NULL,
    expiry_date DATE NULL,
    repack_date DATE NULL,
    net_weight VARCHAR(50),
    gross_weight VARCHAR(50),
    auto_generated TINYINT(1) NOT NULL DEFAULT 0,
    created_by BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_packaging_batch_number (batch_number),
    CONSTRAINT fk_packaging_batch_product FOREIGN KEY (product_id) REFERENCES products(id)
);

CREATE TABLE IF NOT EXISTS packaging_quality_labels (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    batch_number VARCHAR(80) NOT NULL,
    packing_date DATE NULL,
    expiry_date DATE NULL,
    qc_number VARCHAR(80),
    inspector_name VARCHAR(140),
    packed_by VARCHAR(140),
    status VARCHAR(20) NOT NULL DEFAULT 'PASSED',
    signature_path VARCHAR(255),
    created_by BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_packaging_quality_product FOREIGN KEY (product_id) REFERENCES products(id)
);

CREATE TABLE IF NOT EXISTS packaging_nutrition_thresholds (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    metric_name VARCHAR(20) NOT NULL UNIQUE,
    low_max DECIMAL(10,3) NOT NULL,
    medium_max DECIMAL(10,3) NOT NULL,
    high_max DECIMAL(10,3) NOT NULL,
    updated_by BIGINT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS packaging_print_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NULL,
    product_code VARCHAR(40) NULL,
    product_name VARCHAR(255) NOT NULL,
    batch_number VARCHAR(80) NULL,
    label_type VARCHAR(60) NOT NULL,
    quantity_printed INT NOT NULL DEFAULT 1,
    copies_printed INT NOT NULL DEFAULT 1,
    language_code VARCHAR(50) NOT NULL,
    template_name VARCHAR(120) NOT NULL,
    printer_name VARCHAR(120) NULL,
    printed_by VARCHAR(140) NOT NULL,
    snapshot_text LONGTEXT NOT NULL,
    printed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_packaging_history_product_time (product_id, printed_at),
    INDEX idx_packaging_history_batch_time (batch_number, printed_at),
    INDEX idx_packaging_history_label_time (label_type, printed_at),
    CONSTRAINT fk_packaging_history_product FOREIGN KEY (product_id) REFERENCES products(id)
);

INSERT INTO packaging_label_sizes (size_code, label_name, width_mm, height_mm, margin_mm, orientation, is_custom, is_default)
VALUES
('40X25', '40 × 25 mm', 40, 25, 1, 'PORTRAIT', 0, 1),
('50X30', '50 × 30 mm', 50, 30, 1, 'PORTRAIT', 0, 0),
('75X50', '75 × 50 mm', 75, 50, 1.5, 'PORTRAIT', 0, 0),
('100X50', '100 × 50 mm', 100, 50, 2, 'LANDSCAPE', 0, 0)
ON DUPLICATE KEY UPDATE label_name = VALUES(label_name);

INSERT INTO packaging_nutrition_thresholds (metric_name, low_max, medium_max, high_max)
VALUES
('SUGAR', 5, 12, 9999),
('SALT', 0.3, 1, 9999),
('FAT', 3, 8, 9999)
ON DUPLICATE KEY UPDATE low_max = VALUES(low_max), medium_max = VALUES(medium_max), high_max = VALUES(high_max);

INSERT INTO packaging_label_templates (template_code, template_name, template_type, width_text, height_text, margin_text, orientation, layout_definition, is_default)
VALUES
('RETAIL-DEFAULT', 'Retail Label', 'Retail Label', '40', '25', '1', 'PORTRAIT', '', 1),
('QUALITY-DEFAULT', 'Quality Label', 'Quality Label', '40', '25', '1', 'PORTRAIT', '', 0),
('BARCODE-DEFAULT', 'Barcode Label', 'Barcode Label', '40', '25', '1', 'PORTRAIT', '', 0),
('PRICE-DEFAULT', 'Price Label', 'Price Label', '40', '25', '1', 'PORTRAIT', '', 0),
('SHELF-DEFAULT', 'Shelf Label', 'Shelf Label', '40', '25', '1', 'PORTRAIT', '', 0)
ON DUPLICATE KEY UPDATE template_name = VALUES(template_name), template_type = VALUES(template_type);