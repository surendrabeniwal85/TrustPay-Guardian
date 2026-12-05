-- V2: Create Beneficiaries and Transactions Tables (SQLite)

CREATE TABLE beneficiaries (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    recipient_account_id INTEGER NOT NULL REFERENCES accounts(id) ON DELETE RESTRICT,
    nickname VARCHAR(50) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT uk_beneficiaries_user_recipient UNIQUE (user_id, recipient_account_id)
);

CREATE INDEX idx_beneficiaries_user_id ON beneficiaries (user_id);
CREATE INDEX idx_beneficiaries_created_at ON beneficiaries (created_at);

CREATE TABLE transactions (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    reference_id VARCHAR(20) NOT NULL UNIQUE,
    idempotency_key VARCHAR(64) NOT NULL UNIQUE,
    source_account_id INTEGER NULL REFERENCES accounts(id) ON DELETE RESTRICT,
    destination_account_id INTEGER NOT NULL REFERENCES accounts(id) ON DELETE RESTRICT,
    amount DECIMAL(19,2) NOT NULL CHECK (amount > 0.00),
    currency VARCHAR(3) NOT NULL DEFAULT 'INR' CHECK (currency = 'INR'),
    type VARCHAR(20) NOT NULL CHECK (type IN ('TRANSFER', 'DEPOSIT')),
    status VARCHAR(25) NOT NULL CHECK (status IN ('PENDING_REVIEW', 'APPROVED_SIMULATED', 'BLOCKED', 'REJECTED', 'CANCELLED')),
    risk_score INTEGER NULL CHECK (risk_score IS NULL OR (risk_score >= 0 AND risk_score <= 100)),
    failure_reason VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL,
    completed_at TIMESTAMP NULL,
    CONSTRAINT chk_tx_type_source CHECK ((type = 'TRANSFER' AND source_account_id IS NOT NULL) OR (type = 'DEPOSIT' AND source_account_id IS NULL)),
    CONSTRAINT chk_tx_distinct_accounts CHECK (source_account_id IS NULL OR source_account_id <> destination_account_id)
);

CREATE INDEX idx_tx_source ON transactions (source_account_id);
CREATE INDEX idx_tx_destination ON transactions (destination_account_id);
CREATE INDEX idx_tx_status ON transactions (status);
CREATE INDEX idx_tx_created_at ON transactions (created_at);
CREATE INDEX idx_tx_source_created ON transactions (source_account_id, created_at);
