USE `zysd`;

-- 演示支付：订单确认后直接视为付款成功，不接入第三方支付渠道。
ALTER TABLE `orders`
    ADD COLUMN `pay_status` VARCHAR(20) NOT NULL DEFAULT 'UNPAID' COMMENT 'UNPAID、PAID、REFUNDED' AFTER `order_source`,
    ADD COLUMN `pay_method` VARCHAR(20) NULL COMMENT '当前新订单固定 MOCK' AFTER `pay_status`,
    ADD COLUMN `paid_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '模拟实付金额' AFTER `total_amount`,
    ADD COLUMN `payment_time` DATETIME(3) NULL COMMENT '模拟付款时间' AFTER `order_time`,
    ADD COLUMN `refund_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '退款金额' AFTER `cancel_reason`,
    ADD COLUMN `refund_reason` VARCHAR(500) NULL COMMENT '退款原因' AFTER `refund_amount`,
    ADD COLUMN `refund_time` DATETIME(3) NULL COMMENT '退款完成时间' AFTER `refund_reason`,
    ADD COLUMN `rider_id` BIGINT UNSIGNED NULL COMMENT '当前配送骑手ID' AFTER `delivery_provider`,
    ADD COLUMN `rider_name` VARCHAR(50) NULL COMMENT '骑手姓名快照' AFTER `rider_id`,
    ADD COLUMN `rider_phone` VARCHAR(20) NULL COMMENT '骑手手机号快照' AFTER `rider_name`,
    ADD COLUMN `assign_time` DATETIME(3) NULL COMMENT '骑手指派时间' AFTER `rider_phone`,
    ADD KEY `idx_order_rider_status` (`rider_id`, `status`),
    ADD CONSTRAINT `chk_order_payment_amounts` CHECK (`paid_amount` >= 0 AND `refund_amount` >= 0);

UPDATE `orders`
SET `pay_status` = 'PAID',
    `pay_method` = 'MOCK',
    `paid_amount` = `total_amount`,
    `payment_time` = COALESCE(`payment_time`, `order_time`)
WHERE `status` <> 'CANCELED';

CREATE TABLE `rider` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '骑手ID',
    `rider_no` VARCHAR(64) NOT NULL COMMENT '骑手业务编号',
    `name` VARCHAR(50) NOT NULL COMMENT '骑手姓名',
    `phone` VARCHAR(20) NOT NULL COMMENT '手机号',
    `status` VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE' COMMENT 'AVAILABLE、DELIVERING、OFFLINE、DISABLED',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_rider_no` (`rider_no`),
    UNIQUE KEY `uk_rider_phone` (`phone`),
    KEY `idx_rider_status` (`status`),
    CONSTRAINT `chk_rider_status` CHECK (`status` IN ('AVAILABLE', 'DELIVERING', 'OFFLINE', 'DISABLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='配送骑手';
