ALTER TABLE ai_conversation ADD COLUMN reception_state VARCHAR(20) NULL;

CREATE TABLE ai_reception (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    conversation_id BIGINT UNSIGNED NOT NULL,
    request_id VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    target VARCHAR(16) NOT NULL,
    summary VARCHAR(240) NOT NULL DEFAULT '',
    state VARCHAR(20) NOT NULL,
    owner_id BIGINT UNSIGNED NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    expires_at DATETIME(3) NOT NULL,
    UNIQUE KEY uk_reception_request(conversation_id, request_id),
    KEY idx_reception_latest(conversation_id, id),
    KEY idx_reception_queue(target, state, owner_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE ai_reception_event (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    ticket_id BIGINT UNSIGNED NOT NULL,
    actor VARCHAR(16) NOT NULL,
    actor_id BIGINT UNSIGNED NOT NULL,
    request_id VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    kind VARCHAR(20) NOT NULL,
    body VARCHAR(500) NOT NULL DEFAULT '',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_reception_event(ticket_id, actor, actor_id, request_id),
    KEY idx_reception_timeline(ticket_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
