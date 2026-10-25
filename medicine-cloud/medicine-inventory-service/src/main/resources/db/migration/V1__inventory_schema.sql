CREATE TABLE IF NOT EXISTS inventory (
    sku_id BIGINT UNSIGNED NOT NULL,
    stock_quantity INT NOT NULL DEFAULT 0,
    locked_quantity INT NOT NULL DEFAULT 0,
    warning_threshold INT NOT NULL DEFAULT 10,
    status TINYINT NOT NULL DEFAULT 1,
    version INT NOT NULL DEFAULT 0,
    create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY(sku_id), KEY idx_inventory_warning(status,stock_quantity,locked_quantity)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS inventory_reservation (
    reservation_no VARCHAR(64) NOT NULL,
    business_key VARCHAR(100) NOT NULL,
    status VARCHAR(20) NOT NULL,
    expire_time DATETIME(3) NOT NULL,
    confirm_time DATETIME(3), release_time DATETIME(3), reason VARCHAR(500),
    create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY(reservation_no), UNIQUE KEY uk_reservation_business(business_key), KEY idx_reservation_expire(status,expire_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS inventory_reservation_line (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT, reservation_no VARCHAR(64) NOT NULL,
    sku_id BIGINT UNSIGNED NOT NULL, quantity INT NOT NULL,
    PRIMARY KEY(id), UNIQUE KEY uk_reservation_sku(reservation_no,sku_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS inventory_change (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT, sku_id BIGINT UNSIGNED NOT NULL,
    change_type VARCHAR(30) NOT NULL, change_quantity INT NOT NULL, business_key VARCHAR(100) NOT NULL,
    operator_type VARCHAR(20), operator_id BIGINT UNSIGNED, reason VARCHAR(500),
    create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY(id), UNIQUE KEY uk_inventory_business(business_key,sku_id), KEY idx_change_sku_time(sku_id,create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
