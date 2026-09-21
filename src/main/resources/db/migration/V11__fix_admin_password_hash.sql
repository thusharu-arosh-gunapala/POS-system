-- Ensure admin password hash is correct (admin123)
UPDATE users
SET password_hash = '$2a$10$89EMuHfN6jLl2J1fXSmh4eaK8Q4LkGF3fMFrv4Dyl8i2hNfR7R4fG'
WHERE username = 'admin';
