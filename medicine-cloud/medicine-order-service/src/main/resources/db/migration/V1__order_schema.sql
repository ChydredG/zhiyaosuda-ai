CREATE TABLE IF NOT EXISTS shopping_cart (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT, user_id BIGINT UNSIGNED NOT NULL, sku_id BIGINT UNSIGNED NOT NULL,
    quantity INT NOT NULL, selected TINYINT NOT NULL DEFAULT 1,
    create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY(id), UNIQUE KEY uk_cart_user_sku(user_id,sku_id), KEY idx_cart_user_selected(user_id,selected)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS orders (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT, order_no VARCHAR(50) NOT NULL, user_id BIGINT UNSIGNED NOT NULL,
    status VARCHAR(30) NOT NULL, pay_status VARCHAR(20) NOT NULL DEFAULT 'UNPAID', payment_method VARCHAR(30), payment_no VARCHAR(100), payment_time DATETIME(3),
    goods_amount DECIMAL(10,2) NOT NULL, delivery_fee DECIMAL(10,2) NOT NULL, total_amount DECIMAL(10,2) NOT NULL,
    receiver_name VARCHAR(50) NOT NULL, receiver_phone VARCHAR(20) NOT NULL, delivery_address VARCHAR(500) NOT NULL,
    idempotency_key VARCHAR(100) NOT NULL, inventory_reservation_no VARCHAR(64),
    rider_id BIGINT UNSIGNED, delivery_status VARCHAR(30), prepare_time DATETIME(3),
    cancel_reason VARCHAR(500), cancel_time DATETIME(3), refund_amount DECIMAL(10,2), refund_reason VARCHAR(500), refund_time DATETIME(3),
    delivery_exception_reason VARCHAR(500), remark VARCHAR(500), order_time DATETIME(3) NOT NULL,
    create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3), version INT NOT NULL DEFAULT 0,
    PRIMARY KEY(id), UNIQUE KEY uk_order_no(order_no), UNIQUE KEY uk_order_idempotency(user_id,idempotency_key),
    KEY idx_order_user_time(user_id,order_time), KEY idx_order_status(status,order_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS order_item (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT, order_id BIGINT UNSIGNED NOT NULL,
    spu_id BIGINT UNSIGNED NOT NULL, sku_id BIGINT UNSIGNED NOT NULL,
    drug_name_snapshot VARCHAR(200) NOT NULL, sku_snapshot VARCHAR(200) NOT NULL,
    unit_price DECIMAL(10,2) NOT NULL, quantity INT NOT NULL, subtotal DECIMAL(10,2) NOT NULL,
    create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY(id), KEY idx_order_item_order(order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS outbox_event (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT, event_id VARCHAR(64) NOT NULL, aggregate_id VARCHAR(64) NOT NULL,
    event_type VARCHAR(50) NOT NULL, payload JSON NOT NULL, status VARCHAR(20) NOT NULL DEFAULT 'NEW', retry_count INT NOT NULL DEFAULT 0,
    next_retry_time DATETIME(3), create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), published_time DATETIME(3),
    PRIMARY KEY(id), UNIQUE KEY uk_outbox_event(event_id), KEY idx_outbox_publish(status,next_retry_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
