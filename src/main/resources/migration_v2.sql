USE expense_iq_db;

-- Safely add role column (ignore if already exists)
SET @col_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = 'expense_iq_db' AND TABLE_NAME = 'users' AND COLUMN_NAME = 'role'
);
SET @sql = IF(@col_exists = 0,
  "ALTER TABLE users ADD COLUMN role VARCHAR(20) NOT NULL DEFAULT 'USER'",
  "SELECT 'role column already exists'"
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Token blacklist table
CREATE TABLE IF NOT EXISTS token_blacklist (
    id INT AUTO_INCREMENT PRIMARY KEY,
    token_hash VARCHAR(64) NOT NULL,
    expired_at TIMESTAMP NOT NULL,
    INDEX idx_token_hash (token_hash)
);
