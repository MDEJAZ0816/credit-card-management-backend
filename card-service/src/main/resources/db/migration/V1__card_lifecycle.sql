CREATE TABLE cards (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    owner VARCHAR(255) NOT NULL,
    card_type VARCHAR(16) NOT NULL,
    status VARCHAR(32) NOT NULL,
    processor_reference VARCHAR(128) NOT NULL,
    last_four VARCHAR(4) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    version BIGINT NOT NULL
);
CREATE INDEX idx_cards_owner ON cards (owner, created_at);

CREATE TABLE card_commands (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    owner VARCHAR(255) NOT NULL,
    request_key VARCHAR(128) NOT NULL,
    operation VARCHAR(16) NOT NULL,
    request_value VARCHAR(64) NOT NULL,
    card_id VARCHAR(36) NOT NULL,
    result_status VARCHAR(32) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT uk_card_command_owner_key UNIQUE (owner, request_key)
);

CREATE TABLE card_lifecycle_events (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    card_id VARCHAR(36) NOT NULL,
    actor VARCHAR(255) NOT NULL,
    previous_status VARCHAR(32),
    new_status VARCHAR(32) NOT NULL,
    occurred_at TIMESTAMP(6) NOT NULL
);
CREATE INDEX idx_card_events_card ON card_lifecycle_events (card_id, occurred_at);
