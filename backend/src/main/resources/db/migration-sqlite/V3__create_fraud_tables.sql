-- V3: Create Fraud Rules, Alerts, and Alert Hits Tables (SQLite)

CREATE TABLE fraud_rules (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    rule_code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(255) NOT NULL,
    points INTEGER NOT NULL CHECK (points >= 0 AND points <= 100),
    is_enabled BOOLEAN NOT NULL DEFAULT 1,
    parameters_json TEXT NULL,
    updated_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_fraud_rules_enabled ON fraud_rules (is_enabled);

CREATE TABLE fraud_alerts (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    transaction_id INTEGER NOT NULL UNIQUE REFERENCES transactions(id) ON DELETE RESTRICT,
    risk_score INTEGER NOT NULL CHECK (risk_score >= 0 AND risk_score <= 100),
    risk_level VARCHAR(15) NOT NULL CHECK (risk_level IN ('LOW', 'MEDIUM', 'HIGH')),
    status VARCHAR(25) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'IN_REVIEW', 'RESOLVED_RELEASED', 'RESOLVED_BLOCKED')),
    assigned_to INTEGER NULL REFERENCES users(id) ON DELETE SET NULL,
    decision_notes TEXT NULL,
    created_at TIMESTAMP NOT NULL,
    resolved_at TIMESTAMP NULL
);

CREATE INDEX idx_fraud_alerts_status ON fraud_alerts (status);
CREATE INDEX idx_fraud_alerts_created_at ON fraud_alerts (created_at);
CREATE INDEX idx_fraud_alerts_assigned ON fraud_alerts (assigned_to);

CREATE TABLE fraud_alert_hits (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    alert_id INTEGER NOT NULL REFERENCES fraud_alerts(id) ON DELETE CASCADE,
    rule_code VARCHAR(30) NOT NULL REFERENCES fraud_rules(rule_code) ON DELETE RESTRICT ON UPDATE CASCADE,
    score_contribution INTEGER NOT NULL CHECK (score_contribution >= 0),
    reason_explanation VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_alert_hits_alert_id ON fraud_alert_hits (alert_id);
CREATE INDEX idx_alert_hits_rule_code ON fraud_alert_hits (rule_code);
