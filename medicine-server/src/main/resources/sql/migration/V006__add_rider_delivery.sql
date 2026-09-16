-- 新增骑手账号和订单配送任务字段。
-- 前置条件：已执行 V001～V005。

SET NAMES utf8mb4;
SET time_zone = '+08:00';
USE `zysd`;

CREATE TABLE `rider` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '骑手ID',
    `name` VARCHAR(50) NOT NULL COMMENT '骑手姓名',
    `phone` VARCHAR(20) NOT NULL COMMENT '登录和联系手机号',
    `avatar_url` VARCHAR(500) NULL COMMENT '头像地址',
    `work_status` VARCHAR(20) NOT NULL DEFAULT 'OFFLINE' COMMENT 'AVAILABLE、BUSY、OFFLINE',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '0禁用，1启用',
    `last_login_time` DATETIME(3) NULL COMMENT '最后登录时间',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_rider_phone` (`phone`),
    KEY `idx_rider_status_work` (`status`, `work_status`),
    CONSTRAINT `chk_rider_work_status` CHECK (`work_status` IN ('AVAILABLE', 'BUSY', 'OFFLINE')),
    CONSTRAINT `chk_rider_status` CHECK (`status` IN (0, 1)),
    CONSTRAINT `chk_rider_deleted` CHECK (`deleted` IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='骑手账号';

ALTER TABLE `orders`
    ADD COLUMN `rider_id` BIGINT UNSIGNED NULL COMMENT '指派骑手ID' AFTER `delivery_provider`,
    ADD COLUMN `delivery_status` VARCHAR(30) NULL COMMENT 'WAITING_PICKUP、DELIVERING、COMPLETED、EXCEPTION' AFTER `rider_id`,
    ADD COLUMN `rider_assigned_time` DATETIME(3) NULL COMMENT '骑手指派时间' AFTER `delivery_status`,
    ADD COLUMN `pickup_time` DATETIME(3) NULL COMMENT '骑手确认取货时间' AFTER `rider_assigned_time`,
    ADD COLUMN `delivery_exception_reason` VARCHAR(500) NULL COMMENT '配送异常原因' AFTER `pickup_time`,
    ADD KEY `idx_order_rider_delivery` (`rider_id`, `delivery_status`, `rider_assigned_time`),
    ADD CONSTRAINT `chk_order_delivery_status` CHECK (
        `delivery_status` IS NULL
        OR `delivery_status` IN ('WAITING_PICKUP', 'DELIVERING', 'COMPLETED', 'EXCEPTION')
    );
