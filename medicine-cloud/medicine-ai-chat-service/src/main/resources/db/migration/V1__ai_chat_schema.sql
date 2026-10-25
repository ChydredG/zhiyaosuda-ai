CREATE TABLE IF NOT EXISTS ai_conversation (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT, conversation_no VARCHAR(64) NOT NULL, user_id BIGINT UNSIGNED NOT NULL,
    title VARCHAR(100) NOT NULL DEFAULT '新对话', status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    risk_level VARCHAR(20), model_name VARCHAR(100), last_message_time DATETIME(3),
    create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted TINYINT NOT NULL DEFAULT 0, version INT NOT NULL DEFAULT 0,
    PRIMARY KEY(id), UNIQUE KEY uk_conversation_no(conversation_no), KEY idx_conversation_user(user_id,status,last_message_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS ai_message (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT, conversation_id BIGINT UNSIGNED NOT NULL,
    request_id VARCHAR(64) NOT NULL, role VARCHAR(20) NOT NULL, content LONGTEXT NOT NULL,
    structured_content JSON, input_tokens INT, output_tokens INT, latency_ms BIGINT,
    safety_status VARCHAR(20) NOT NULL DEFAULT 'PASS', error_code VARCHAR(50),
    model_name VARCHAR(100), prompt_version VARCHAR(100),
    create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY(id), UNIQUE KEY uk_message_round(conversation_id,request_id,role), KEY idx_message_conversation(conversation_id,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
