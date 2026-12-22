CREATE TABLE fraud_alerts (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    owner VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    card_id VARCHAR(36) NOT NULL,
    transaction_id VARCHAR(36) NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT uk_fraud_transaction UNIQUE(transaction_id)
);
CREATE INDEX idx_fraud_alert_owner_created ON fraud_alerts(owner, created_at, id);

CREATE TABLE fraud_cases (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    alert_id VARCHAR(36) NOT NULL,
    owner VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    status VARCHAR(32) NOT NULL,
    disposition VARCHAR(32),
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT uk_fraud_case_alert UNIQUE(alert_id),
    CONSTRAINT fk_fraud_case_alert FOREIGN KEY(alert_id) REFERENCES fraud_alerts(id)
);
CREATE INDEX idx_fraud_case_owner_created ON fraud_cases(owner, created_at, id);

CREATE TABLE fraud_history (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    alert_id VARCHAR(36) NOT NULL,
    case_id VARCHAR(36),
    event_type VARCHAR(48) NOT NULL,
    actor_type VARCHAR(24) NOT NULL,
    channel VARCHAR(24) NOT NULL,
    occurred_at TIMESTAMP(6) NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT fk_fraud_history_alert FOREIGN KEY(alert_id) REFERENCES fraud_alerts(id),
    CONSTRAINT fk_fraud_history_case FOREIGN KEY(case_id) REFERENCES fraud_cases(id)
);
CREATE INDEX idx_fraud_history_alert_time ON fraud_history(alert_id, occurred_at, id);

CREATE TABLE fraud_commands (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    owner VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    request_key VARCHAR(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    operation VARCHAR(32) NOT NULL,
    fingerprint VARCHAR(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    result_id VARCHAR(36) NOT NULL,
    result_status VARCHAR(32) NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT uk_fraud_command_owner_key UNIQUE(owner, request_key)
);
