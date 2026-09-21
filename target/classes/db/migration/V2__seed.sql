INSERT INTO roles (name, description, is_system_role) VALUES
('ADMIN', 'Full system access', 1),
('MANAGER', 'Overview and reports', 1),
('CASHIER', 'Billing and sales operations', 1),
('STOCK_KEEPER', 'Products, purchases, stock operations', 1),
('PACKAGING_OFFICER', 'Conversion and stock repacking', 1);

INSERT INTO permissions (module, action, code) VALUES
('DASHBOARD', 'VIEW', 'dashboard:view'),
('USERS', 'VIEW', 'users:view'),
('USERS', 'ADD', 'users:add'),
('USERS', 'EDIT', 'users:edit'),
('USERS', 'DELETE', 'users:delete'),
('USERS', 'ACTIVATE', 'users:activate'),
('USERS', 'ASSIGN_ROLE', 'users:assign_role'),
('USERS', 'ASSIGN_PERMISSION', 'users:assign_permission'),
('PRODUCTS', 'VIEW', 'products:view'),
('PRODUCTS', 'ADD', 'products:add'),
('PRODUCTS', 'EDIT', 'products:edit'),
('PRODUCTS', 'DELETE', 'products:delete'),
('CATEGORIES', 'VIEW', 'categories:view'),
('CATEGORIES', 'ADD', 'categories:add'),
('CATEGORIES', 'EDIT', 'categories:edit'),
('CATEGORIES', 'DELETE', 'categories:delete'),
('SUPPLIERS', 'VIEW', 'suppliers:view'),
('SUPPLIERS', 'ADD', 'suppliers:add'),
('SUPPLIERS', 'EDIT', 'suppliers:edit'),
('SUPPLIERS', 'DELETE', 'suppliers:delete'),
('CUSTOMERS', 'VIEW', 'customers:view'),
('CUSTOMERS', 'ADD', 'customers:add'),
('CUSTOMERS', 'EDIT', 'customers:edit'),
('CUSTOMERS', 'DELETE', 'customers:delete'),
('POS', 'VIEW', 'pos:view'),
('POS', 'SELL', 'pos:sell'),
('POS', 'HOLD_RESUME', 'pos:hold_resume'),
('SALES', 'VIEW', 'sales:view'),
('SALES', 'REPRINT', 'sales:reprint'),
('PURCHASES', 'VIEW', 'purchases:view'),
('PURCHASES', 'ADD', 'purchases:add'),
('STOCK', 'VIEW', 'stock:view'),
('STOCK', 'MANAGE', 'stock:manage'),
('STOCK', 'ADJUST', 'stock:adjust'),
('CONVERSION_RULES', 'VIEW', 'conversion_rules:view'),
('CONVERSION_RULES', 'ADD', 'conversion_rules:add'),
('CONVERSION_RULES', 'EDIT', 'conversion_rules:edit'),
('CONVERSION_RULES', 'DELETE', 'conversion_rules:delete'),
('CONVERSIONS', 'VIEW', 'conversions:view'),
('CONVERSIONS', 'ADD', 'conversions:add'),
('CONVERSIONS', 'EDIT', 'conversions:edit'),
('CONVERSIONS', 'DELETE', 'conversions:delete'),
('REPORTS', 'VIEW', 'reports:view'),
('REPORTS', 'EXPORT', 'reports:export'),
('REPORTS', 'PRINT', 'reports:print'),
('SETTINGS', 'VIEW', 'settings:view'),
('SETTINGS', 'EDIT', 'settings:edit');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p WHERE r.name = 'ADMIN';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
'dashboard:view', 'reports:view', 'reports:export', 'reports:print',
'sales:view', 'stock:view', 'purchases:view', 'products:view', 'customers:view'
)
WHERE r.name = 'MANAGER';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
'dashboard:view', 'pos:view', 'pos:sell', 'pos:hold_resume',
'sales:view', 'sales:reprint', 'customers:view', 'customers:add', 'customers:edit'
)
WHERE r.name = 'CASHIER';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
'dashboard:view', 'products:view', 'products:add', 'products:edit',
'purchases:view', 'purchases:add', 'stock:view', 'stock:manage', 'stock:adjust',
'suppliers:view', 'suppliers:add', 'suppliers:edit'
)
WHERE r.name = 'STOCK_KEEPER';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
'dashboard:view', 'products:view', 'stock:view',
'conversion_rules:view', 'conversion_rules:add', 'conversion_rules:edit',
'conversions:view', 'conversions:add', 'conversions:edit'
)
WHERE r.name = 'PACKAGING_OFFICER';

INSERT INTO users (username, full_name, email, phone, password_hash, role_id, is_active)
SELECT
'admin',
'System Administrator',
'admin@smartpos.local',
'+000000000',
'$2a$10$89EMuHfN6jLl2J1fXSmh4eaK8Q4LkGF3fMFrv4Dyl8i2hNfR7R4fG',
r.id,
1
FROM roles r
WHERE r.name = 'ADMIN';

INSERT INTO categories (name, description, status) VALUES
('Sugar', 'Sugar products', 'ACTIVE'),
('Rice', 'Rice products', 'ACTIVE');

INSERT INTO products
(product_code, barcode, name, category_id, product_type, unit, cost_price, selling_price, min_stock_level, current_stock, status)
VALUES
('SUG-BULK-100', '100000001', 'Sugar Bulk 100kg', 1, 'BULK', 'kg', 1.20, 1.50, 20, 100, 'ACTIVE'),
('SUG-PACK-1', '100000002', 'Sugar Packet 1kg', 1, 'PACKED', 'packet', 1.50, 2.10, 30, 20, 'ACTIVE'),
('RIC-BULK-50', '100000003', 'Rice Bulk 50kg', 2, 'BULK', 'kg', 0.90, 1.20, 20, 80, 'ACTIVE'),
('RIC-PACK-1', '100000004', 'Rice Packet 1kg', 2, 'PACKED', 'packet', 1.20, 1.80, 30, 15, 'ACTIVE');

INSERT INTO conversion_rules
(source_product_id, target_product_id, source_qty_per_batch, target_qty_per_batch, ratio_decimal, is_active, created_by)
VALUES
(1, 2, 1, 1, 1.000000, 1, 1),
(3, 4, 1, 1, 1.000000, 1, 1);

INSERT INTO settings (`key`, value_text)
VALUES
('company.name', 'SmartPOS Demo Store'),
('currency.code', 'USD'),
('tax.rate', '0.00'),
('receipt.header', 'Welcome to SmartPOS'),
('receipt.footer', 'Thank you for your purchase');
