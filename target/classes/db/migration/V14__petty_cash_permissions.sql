INSERT IGNORE INTO permissions (module, action, code)
VALUES
('PETTY_CASH', 'APPROVE', 'petty_cash:approve'),
('PETTY_CASH', 'VIEW', 'petty_cash:view');

INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('petty_cash:approve', 'petty_cash:view')
WHERE r.name IN ('ADMIN', 'SYSTEM_ADMINISTRATOR');

INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('petty_cash:approve', 'petty_cash:view')
WHERE r.name = 'MANAGER';

INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'petty_cash:view'
WHERE r.name = 'CASHIER';
