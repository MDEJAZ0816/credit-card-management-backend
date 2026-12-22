CREATE TABLE reward_accounts (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    owner VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    card_id VARCHAR(36) NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT uk_reward_card UNIQUE(card_id)
);

CREATE TABLE reward_entries (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    account_id VARCHAR(36) NOT NULL,
    entry_type VARCHAR(16) NOT NULL,
    points BIGINT NOT NULL,
    transaction_id VARCHAR(36),
    related_entry_id VARCHAR(36),
    catalogue_item VARCHAR(32),
    rule_version VARCHAR(32) NOT NULL,
    expires_at TIMESTAMP(6),
    created_at TIMESTAMP(6) NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT fk_reward_entry_account FOREIGN KEY(account_id) REFERENCES reward_accounts(id),
    CONSTRAINT fk_reward_entry_original FOREIGN KEY(related_entry_id) REFERENCES reward_entries(id),
    CONSTRAINT uk_reward_transaction_type UNIQUE(transaction_id, entry_type),
    CONSTRAINT uk_reward_original_type UNIQUE(account_id, related_entry_id, entry_type)
);
CREATE INDEX idx_reward_entry_account_created ON reward_entries(account_id, created_at, id);
CREATE INDEX idx_reward_entry_accruals ON reward_entries(account_id, entry_type, expires_at);

CREATE TABLE reward_allocations (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    debit_entry_id VARCHAR(36) NOT NULL,
    accrual_entry_id VARCHAR(36) NOT NULL,
    points BIGINT NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT fk_reward_allocation_debit FOREIGN KEY(debit_entry_id) REFERENCES reward_entries(id),
    CONSTRAINT fk_reward_allocation_accrual FOREIGN KEY(accrual_entry_id) REFERENCES reward_entries(id),
    CONSTRAINT uk_reward_allocation UNIQUE(debit_entry_id, accrual_entry_id)
);
CREATE INDEX idx_reward_allocation_accrual ON reward_allocations(accrual_entry_id);

CREATE TABLE reward_commands (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    owner VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    request_key VARCHAR(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    operation VARCHAR(32) NOT NULL,
    fingerprint VARCHAR(256) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    result_id VARCHAR(36) NOT NULL,
    result_status VARCHAR(24) NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT uk_reward_command_owner_key UNIQUE(owner, request_key)
);
