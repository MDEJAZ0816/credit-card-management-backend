CREATE TABLE notification_preferences (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    owner VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    email_enabled BOOLEAN NOT NULL,
    sms_enabled BOOLEAN NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT uk_notification_preference_owner UNIQUE(owner)
);

CREATE TABLE notifications (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    owner VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    event_id VARCHAR(36) NOT NULL,
    template VARCHAR(32) NOT NULL,
    template_version VARCHAR(32) NOT NULL,
    message VARCHAR(256) NOT NULL,
    channel VARCHAR(16) NOT NULL,
    status VARCHAR(32) NOT NULL,
    attempt_count INT NOT NULL,
    next_attempt_at TIMESTAMP(6),
    read_at TIMESTAMP(6),
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT uk_notification_event_channel UNIQUE(owner, event_id, channel)
);
CREATE INDEX idx_notification_owner_created ON notifications(owner, created_at, id);

CREATE TABLE notification_attempts (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    notification_id VARCHAR(36) NOT NULL,
    attempt_number INT NOT NULL,
    outcome VARCHAR(32) NOT NULL,
    simulated_reference VARCHAR(48),
    occurred_at TIMESTAMP(6) NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT fk_notification_attempt FOREIGN KEY(notification_id) REFERENCES notifications(id),
    CONSTRAINT uk_notification_attempt_number UNIQUE(notification_id, attempt_number)
);
CREATE INDEX idx_notification_attempts_time ON notification_attempts(notification_id, occurred_at, id);

CREATE TABLE notification_commands (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    owner VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    request_key VARCHAR(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    operation VARCHAR(32) NOT NULL,
    fingerprint VARCHAR(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    result_id VARCHAR(36) NOT NULL,
    result_status VARCHAR(32) NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT uk_notification_command_owner_key UNIQUE(owner, request_key)
);
