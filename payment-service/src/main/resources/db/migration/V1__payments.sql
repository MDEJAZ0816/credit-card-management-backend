CREATE TABLE payment_intents (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    owner VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    card_id VARCHAR(36) NOT NULL,
    amount DECIMAL(14,2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    scenario VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL,
    idempotency_key VARCHAR(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    provider_reference VARCHAR(64) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT uk_payment_owner_key UNIQUE (owner, idempotency_key)
);
CREATE INDEX idx_payment_owner_created ON payment_intents (owner, created_at, id);

CREATE TABLE payment_history (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    payment_id VARCHAR(36) NOT NULL,
    status VARCHAR(32) NOT NULL,
    occurred_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_payment_history FOREIGN KEY (payment_id) REFERENCES payment_intents(id)
);
CREATE INDEX idx_payment_history ON payment_history (payment_id, occurred_at);
