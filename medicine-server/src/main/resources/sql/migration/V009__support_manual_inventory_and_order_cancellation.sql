-- 支持人工库存调整与取消订单回库。
-- 前置条件：已执行 V001～V008。

SET NAMES utf8mb4;
SET time_zone = '+08:00';
USE `zysd`;

ALTER TABLE `inventory_change`
    MODIFY COLUMN `order_id` BIGINT UNSIGNED NULL COMMENT '关联订单ID，人工调整时为空',
    MODIFY COLUMN `order_item_id` BIGINT UNSIGNED NULL COMMENT '关联订单明细ID，人工调整时为空',
    ADD COLUMN `operator_type` VARCHAR(20) NOT NULL DEFAULT 'SYSTEM' COMMENT 'ADMIN、SYSTEM' AFTER `business_key`,
    ADD COLUMN `operator_id` BIGINT UNSIGNED NULL COMMENT '操作者ID' AFTER `operator_type`,
    ADD COLUMN `reason` VARCHAR(500) NULL COMMENT '变更原因' AFTER `operator_id`,
    DROP CHECK `chk_inventory_change_type`,
    ADD CONSTRAINT `chk_inventory_change_type` CHECK (
        `change_type` IN ('SALE_OUT', 'REFUND_IN', 'CANCEL_IN', 'MANUAL_IN', 'MANUAL_OUT')
    );

