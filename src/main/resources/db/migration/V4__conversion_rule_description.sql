SET @has_description := (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'conversion_rules'
      AND column_name = 'description'
);

SET @ddl := IF(
    @has_description = 0,
    'ALTER TABLE conversion_rules ADD COLUMN description VARCHAR(255) NULL AFTER is_active',
    'SELECT 1'
);

PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
