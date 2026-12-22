CREATE TABLE card_transactions (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    owner VARCHAR(255) NOT NULL,
    card_id VARCHAR(36) NOT NULL,
    merchant VARCHAR(100) NOT NULL,
    amount DECIMAL(14,2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    status VARCHAR(32) NOT NULL,
    authorization_reference VARCHAR(64) NOT NULL,
    clearing_reference VARCHAR(64),
    ledger_reference VARCHAR(64),
    authorized_at TIMESTAMP(6) NOT NULL,
    posted_at TIMESTAMP(6),
    version BIGINT NOT NULL
);
CREATE INDEX idx_transaction_owner_date ON card_transactions (owner, authorized_at, id);
CREATE INDEX idx_transaction_owner_card ON card_transactions (owner, card_id, authorized_at);

CREATE TABLE transaction_history (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    transaction_id VARCHAR(36) NOT NULL,
    status VARCHAR(32) NOT NULL,
    occurred_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_transaction_history FOREIGN KEY (transaction_id) REFERENCES card_transactions(id)
);
CREATE INDEX idx_transaction_history ON transaction_history (transaction_id, occurred_at);

CREATE TABLE transaction_simulation_commands (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    owner VARCHAR(255) NOT NULL,
    request_key VARCHAR(128) NOT NULL,
    operation VARCHAR(16) NOT NULL,
    transaction_id VARCHAR(36) NOT NULL,
    card_id VARCHAR(36) NOT NULL,
    merchant VARCHAR(100) NOT NULL,
    amount DECIMAL(14,2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    result_status VARCHAR(32) NOT NULL,
    CONSTRAINT uk_transaction_command UNIQUE (owner, request_key),
    CONSTRAINT fk_transaction_command FOREIGN KEY (transaction_id) REFERENCES card_transactions(id)
);
