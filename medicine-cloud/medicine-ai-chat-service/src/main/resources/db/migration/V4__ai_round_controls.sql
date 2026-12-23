ALTER TABLE ai_conversation
    ADD COLUMN active_request_id VARCHAR(64) NULL,
    ADD COLUMN execution_id CHAR(32) NULL,
    ADD COLUMN pending_tasks JSON NULL;

ALTER TABLE ai_message ADD COLUMN source_task_id CHAR(32) NULL;

-- 独立于正常消息历史，后续请求不能复用已取消的 requestId。
CREATE TABLE ai_cancelled_round (
    conversation_id BIGINT UNSIGNED NOT NULL,
    request_id VARCHAR(64) NOT NULL,
    execution_version INT NOT NULL,
    execution_id CHAR(32) NOT NULL,
    cancelled_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (conversation_id, request_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
