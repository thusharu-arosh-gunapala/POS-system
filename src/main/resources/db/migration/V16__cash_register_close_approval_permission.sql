INSERT IGNORE INTO permissions (module, action, code)
VALUES ('PETTY_CASH', 'APPROVE_CLOSE', 'petty_cash:approve_close');

INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'petty_cash:approve_close'
WHERE r.name IN ('ADMIN', 'MANAGER', 'SYSTEM_ADMINISTRATOR');
