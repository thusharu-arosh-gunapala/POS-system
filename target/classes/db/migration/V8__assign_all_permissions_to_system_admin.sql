INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON 1 = 1
WHERE UPPER(r.name) IN ('ADMIN', 'SYSTEM_ADMINISTRATOR');
