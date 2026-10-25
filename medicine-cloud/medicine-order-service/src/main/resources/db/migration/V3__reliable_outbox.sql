ALTER TABLE outbox_event
    ADD COLUMN last_error VARCHAR(1000) NULL AFTER next_retry_time,
    ADD COLUMN update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3) AFTER create_time;

ALTER TABLE outbox_event
    ADD KEY idx_outbox_stale(status, update_time);
