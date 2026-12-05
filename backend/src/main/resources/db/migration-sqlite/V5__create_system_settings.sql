-- V5: Create System Settings Table (SQLite)

CREATE TABLE system_settings (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    setting_key VARCHAR(50) NOT NULL UNIQUE,
    setting_value VARCHAR(100) NOT NULL,
    description VARCHAR(255) NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    updated_by INTEGER NULL REFERENCES users(id) ON DELETE SET NULL
);
