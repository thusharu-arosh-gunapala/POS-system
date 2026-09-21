INSERT INTO settings (`key`, value_text, updated_by)
VALUES
('pos.auto.maximize.cashier', 'true', NULL),
('pos.skip.dashboard.cashier', 'true', NULL)
ON DUPLICATE KEY UPDATE value_text = VALUES(value_text);
