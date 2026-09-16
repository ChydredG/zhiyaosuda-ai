-- 完善配送状态机，并增加配送轨迹与库存变更流水。
-- 前置条件：已执行 V001～V007。

SET NAMES utf8mb4;
SET time_zone = '+08:00';
USE `zysd`;

ALTER TABLE `orders`
    DROP CHECK `chk_order_delivery_status`,
    ADD CONSTRAINT `chk_order_delivery_status` CHECK (
        `delivery_status` IS NULL
        OR `delivery_status` IN ('WAITING_ACCEPT', 'WAITING_PICKUP', 'DELIVERING', 'COMPLETED', 'EXCEPTION')
    );

CREATE TABLE `delivery_event` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '配送事件ID',
    `order_id` BIGINT UNSIGNED NOT NULL COMMENT '订单ID',
    `rider_id` BIGINT UNSIGNED NULL COMMENT '事件发生时的骑手ID',
    `event_type` VARCHAR(30) NOT NULL COMMENT 'ASSIGNED、REASSIGNED、ACCEPTED、REJECTED、PICKED_UP、COMPLETED、EXCEPTION_REPORTED',
    `reason` VARCHAR(500) NULL COMMENT '拒单、异常等原因',
    `operator_type` VARCHAR(20) NOT NULL COMMENT 'ADMIN、RIDER、SYSTEM',
    `operator_id` BIGINT UNSIGNED NULL COMMENT '操作者ID',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '事件时间',
    PRIMARY KEY (`id`),
    KEY `idx_delivery_event_order_time` (`order_id`, `create_time`, `id`),
    KEY `idx_delivery_event_rider_time` (`rider_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='配送事件轨迹';

CREATE TABLE `inventory_change` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '库存流水ID',
    `sku_id` BIGINT UNSIGNED NOT NULL COMMENT 'SKU ID',
    `order_id` BIGINT UNSIGNED NOT NULL COMMENT '订单ID',
    `order_item_id` BIGINT UNSIGNED NOT NULL COMMENT '订单明细ID',
    `change_type` VARCHAR(30) NOT NULL COMMENT 'SALE_OUT、REFUND_IN',
    `change_quantity` INT NOT NULL COMMENT '有符号变化数量',
    `business_key` VARCHAR(120) NOT NULL COMMENT '幂等业务键',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_inventory_change_business` (`business_key`),
    KEY `idx_inventory_change_sku_time` (`sku_id`, `create_time`),
    KEY `idx_inventory_change_order` (`order_id`, `order_item_id`),
    CONSTRAINT `chk_inventory_change_quantity` CHECK (`change_quantity` <> 0),
    CONSTRAINT `chk_inventory_change_type` CHECK (`change_type` IN ('SALE_OUT', 'REFUND_IN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='库存变更流水';
