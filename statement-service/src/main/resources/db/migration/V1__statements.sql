CREATE TABLE statements (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    owner VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    card_id VARCHAR(36) NOT NULL,
    idempotency_key VARCHAR(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    cycle_start DATE NOT NULL,
    cycle_end DATE NOT NULL,
    due_date DATE NOT NULL,
    currency VARCHAR(3) NOT NULL,
    opening_balance DECIMAL(17,2) NOT NULL,
    purchases DECIMAL(17,2) NOT NULL,
    fees DECIMAL(17,2) NOT NULL,
    interest DECIMAL(17,2) NOT NULL,
    credits DECIMAL(17,2) NOT NULL,
    payments DECIMAL(17,2) NOT NULL,
    closing_balance DECIMAL(17,2) NOT NULL,
    minimum_due DECIMAL(17,2) NOT NULL,
    calculation_version VARCHAR(32) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT uk_statement_owner_key UNIQUE (owner, idempotency_key),
    CONSTRAINT uk_statement_cycle UNIQUE (owner, card_id, cycle_start, cycle_end)
);
CREATE INDEX idx_statement_owner_created ON statements(owner, created_at, id);

CREATE TABLE statement_lines (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    statement_id VARCHAR(36) NOT NULL,
    line_number INT NOT NULL,
    occurred_on DATE NOT NULL,
    line_type VARCHAR(16) NOT NULL,
    description VARCHAR(60) NOT NULL,
    amount DECIMAL(17,2) NOT NULL,
    CONSTRAINT fk_statement_line FOREIGN KEY (statement_id) REFERENCES statements(id),
    CONSTRAINT uk_statement_line_number UNIQUE(statement_id, line_number)
);

CREATE TABLE statement_document_access (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    statement_id VARCHAR(36) NOT NULL,
    accessed_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_statement_access FOREIGN KEY (statement_id) REFERENCES statements(id)
);
