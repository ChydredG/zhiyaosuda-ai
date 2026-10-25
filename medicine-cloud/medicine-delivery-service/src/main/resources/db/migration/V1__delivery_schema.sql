CREATE TABLE IF NOT EXISTS rider_state (
    rider_id BIGINT UNSIGNED NOT NULL, name VARCHAR(50) NOT NULL, phone VARCHAR(20) NOT NULL,
    status TINYINT NOT NULL DEFAULT 1, work_status VARCHAR(20) NOT NULL DEFAULT 'OFFLINE',
    create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY(rider_id), UNIQUE KEY uk_rider_phone(phone), KEY idx_rider_work(status,work_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS delivery_task (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT, order_id BIGINT UNSIGNED NOT NULL, order_no VARCHAR(50) NOT NULL,
    rider_id BIGINT UNSIGNED, delivery_status VARCHAR(30) NOT NULL,
    receiver_name VARCHAR(50) NOT NULL, receiver_phone VARCHAR(20) NOT NULL, delivery_address VARCHAR(500) NOT NULL,
    total_amount DECIMAL(10,2) NOT NULL, assigned_time DATETIME(3), pickup_time DATETIME(3), completed_time DATETIME(3),
    exception_reason VARCHAR(500), version INT NOT NULL DEFAULT 0,
    create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY(id), UNIQUE KEY uk_delivery_order(order_id), KEY idx_delivery_rider(rider_id,delivery_status,assigned_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS delivery_event (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT, order_id BIGINT UNSIGNED NOT NULL, rider_id BIGINT UNSIGNED,
    event_type VARCHAR(30) NOT NULL, reason VARCHAR(500), operator_type VARCHAR(20), operator_id BIGINT UNSIGNED,
    create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY(id), KEY idx_delivery_event(order_id,create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
