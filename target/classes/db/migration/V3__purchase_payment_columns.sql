SET @payment_method_exists := (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'purchases'
      AND column_name = 'payment_method');

SET @ddl_payment_method := IF(
    @payment_method_exists = 0,
    'ALTER TABLE purchases ADD COLUMN payment_method VARCHAR(20) NOT NULL DEFAULT ''CASH'' AFTER grand_total',
    'SELECT 1');
PREPARE stmt_payment_method FROM @ddl_payment_method;
EXECUTE stmt_payment_method;
DEALLOCATE PREPARE stmt_payment_method;

SET @paid_amount_exists := (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'purchases'
      AND column_name = 'paid_amount');

SET @ddl_paid_amount := IF(
    @paid_amount_exists = 0,
    'ALTER TABLE purchases ADD COLUMN paid_amount DECIMAL(14,2) NOT NULL DEFAULT 0 AFTER payment_method',
    'SELECT 1');
PREPARE stmt_paid_amount FROM @ddl_paid_amount;
EXECUTE stmt_paid_amount;
DEALLOCATE PREPARE stmt_paid_amount;

SET @due_amount_exists := (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'purchases'
      AND column_name = 'due_amount');

SET @ddl_due_amount := IF(
    @due_amount_exists = 0,
    'ALTER TABLE purchases ADD COLUMN due_amount DECIMAL(14,2) NOT NULL DEFAULT 0 AFTER paid_amount',
    'SELECT 1');
PREPARE stmt_due_amount FROM @ddl_due_amount;
EXECUTE stmt_due_amount;
DEALLOCATE PREPARE stmt_due_amount;

SET @payment_status_exists := (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'purchases'
      AND column_name = 'payment_status');

SET @ddl_payment_status := IF(
    @payment_status_exists = 0,
    'ALTER TABLE purchases ADD COLUMN payment_status VARCHAR(20) NOT NULL DEFAULT ''UNPAID'' AFTER due_amount',
    'SELECT 1');
PREPARE stmt_payment_status FROM @ddl_payment_status;
EXECUTE stmt_payment_status;
DEALLOCATE PREPARE stmt_payment_status;

UPDATE purchases
SET paid_amount = CASE WHEN grand_total IS NULL THEN 0 ELSE grand_total END,
    due_amount = 0,
    payment_status = 'PAID'
WHERE (paid_amount IS NULL OR paid_amount = 0)
  AND (due_amount IS NULL OR due_amount = 0)
  AND (payment_status IS NULL OR payment_status = '' OR payment_status = 'UNPAID');
