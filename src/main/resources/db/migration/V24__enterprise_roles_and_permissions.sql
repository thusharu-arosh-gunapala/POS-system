-- V24__enterprise_roles_and_permissions.sql
-- Adds enterprise roles and module permissions for financial, returns,
-- multi-branch, hardware, activity logs, and backup/restore.

INSERT IGNORE INTO roles (name, description, is_system_role) VALUES
('ACCOUNTANT', 'Financial operations, expenses, and reconciliation', 1),
('PRODUCTION_MANAGER', 'Production planning, GIN/GPN, and output tracking', 1),
('BRANCH_MANAGER', 'Branch-level operations and reporting', 1);

INSERT IGNORE INTO permissions (module, action, code) VALUES
('FINANCIAL', 'VIEW', 'financial:view'),
('RETURNS', 'VIEW', 'returns:view'),
('MULTI_BRANCH', 'VIEW', 'multi_branch:view'),
('HARDWARE', 'VIEW', 'hardware:view'),
('ACTIVITY_LOGS', 'VIEW', 'activity_logs:view'),
('BACKUP_RESTORE', 'VIEW', 'backup_restore:view');

-- ADMIN receives all new module permissions.
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'financial:view',
    'returns:view',
    'multi_branch:view',
    'hardware:view',
    'activity_logs:view',
    'backup_restore:view'
)
WHERE r.name = 'ADMIN';

-- MANAGER gets financial, returns, and activity visibility.
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'financial:view',
    'returns:view',
    'activity_logs:view'
)
WHERE r.name = 'MANAGER';

-- ACCOUNTANT default visibility.
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'dashboard:view',
    'reports:view',
    'financial:view',
    'returns:view',
    'customers:view',
    'suppliers:view',
    'purchases:view',
    'sales:view'
)
WHERE r.name = 'ACCOUNTANT';

-- PRODUCTION_MANAGER default visibility.
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'dashboard:view',
    'products:view',
    'stock:view',
    'production:view',
    'conversions:view',
    'returns:view',
    'reports:view'
)
WHERE r.name = 'PRODUCTION_MANAGER';

-- BRANCH_MANAGER default visibility.
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'dashboard:view',
    'pos:view',
    'sales:view',
    'products:view',
    'customers:view',
    'suppliers:view',
    'purchases:view',
    'stock:view',
    'reports:view',
    'financial:view',
    'returns:view',
    'multi_branch:view',
    'activity_logs:view'
)
WHERE r.name = 'BRANCH_MANAGER';
