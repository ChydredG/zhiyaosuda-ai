CREATE TABLE IF NOT EXISTS order_event_inbox (
    event_id VARCHAR(64) NOT NULL,
    event_type VARCHAR(50) NOT NULL,
    order_id BIGINT UNSIGNED NOT NULL,
    payload JSON NOT NULL,
    consumed_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY(event_id),
    KEY idx_order_event_inbox_order(order_id, consumed_time),
    KEY idx_order_event_inbox_type(event_type, consumed_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
