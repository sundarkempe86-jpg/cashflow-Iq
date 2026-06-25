USE expense_iq_db;

-- Lending / Money owed tracker
CREATE TABLE IF NOT EXISTS reminders (
    reminder_id   INT AUTO_INCREMENT PRIMARY KEY,
    user_id       INT NOT NULL,
    person_name   VARCHAR(100) NOT NULL,
    amount        DECIMAL(12,2) NOT NULL,
    direction     ENUM('I_OWE','THEY_OWE') NOT NULL,
    note          VARCHAR(255),
    due_date      DATE,
    is_settled    TINYINT(1) DEFAULT 0,
    created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);
