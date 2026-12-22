CREATE TABLE limit_accounts (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    owner VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    card_id VARCHAR(36) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    permanent_limit DECIMAL(14,2) NOT NULL,
    used_amount DECIMAL(14,2) NOT NULL,
    temporary_limit DECIMAL(14,2),
    temporary_until TIMESTAMP(6),
    online_enabled BOOLEAN NOT NULL,
    contactless_enabled BOOLEAN NOT NULL,
    international_enabled BOOLEAN NOT NULL,
    cash_advance_enabled BOOLEAN NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT uk_limit_card UNIQUE (card_id)
);

CREATE TABLE limit_requests (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    owner VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    account_id VARCHAR(36) NOT NULL,
    requested_limit DECIMAL(14,2) NOT NULL,
    request_type VARCHAR(16) NOT NULL,
    duration_days INT,
    reason VARCHAR(120) CHARACTER SET utf8mb4 NOT NULL,
    status VARCHAR(16) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    resolved_at TIMESTAMP(6),
    version BIGINT NOT NULL,
    CONSTRAINT fk_limit_request_account FOREIGN KEY (account_id) REFERENCES limit_accounts(id)
);
CREATE INDEX idx_limit_request_owner_created ON limit_requests(owner, created_at, id);
CREATE INDEX idx_limit_request_account_status ON limit_requests(account_id, status);

CREATE TABLE limit_history (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    account_id VARCHAR(36) NOT NULL,
    actor VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    action VARCHAR(32) NOT NULL,
    request_id VARCHAR(36),
    before_limit DECIMAL(14,2),
    after_limit DECIMAL(14,2),
    temporary_until TIMESTAMP(6),
    control_type VARCHAR(24),
    before_enabled BOOLEAN,
    after_enabled BOOLEAN,
    occurred_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_limit_history_account FOREIGN KEY (account_id) REFERENCES limit_accounts(id)
);
CREATE INDEX idx_limit_history_account_time ON limit_history(account_id, occurred_at, id);

CREATE TABLE limit_commands (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    owner VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    request_key VARCHAR(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    operation VARCHAR(32) NOT NULL,
    fingerprint VARCHAR(1024) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    result_id VARCHAR(36) NOT NULL,
    result_status VARCHAR(24) NOT NULL,
    CONSTRAINT uk_limit_command_owner_key UNIQUE (owner, request_key)
);
