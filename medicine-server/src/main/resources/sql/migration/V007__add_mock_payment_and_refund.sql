-- 为演示版订单补回模拟支付和退款字段。
-- 前置条件：已执行 V001～V006。

SET NAMES utf8mb4;
SET time_zone = '+08:00';
USE `zysd`;

ALTER TABLE `orders`
    ADD COLUMN `pay_status` VARCHAR(20) NULL COMMENT 'PAID、REFUNDED' AFTER `total_amount`,
    ADD COLUMN `pay_method` VARCHAR(20) NULL COMMENT '当前演示版固定为 MOCK' AFTER `pay_status`,
    ADD COLUMN `payment_no` VARCHAR(100) NULL COMMENT '模拟支付流水号' AFTER `pay_method`,
    ADD COLUMN `payment_time` DATETIME(3) NULL COMMENT '支付时间' AFTER `payment_no`,
    ADD COLUMN `refund_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '退款金额' AFTER `payment_time`,
    ADD COLUMN `refund_reason` VARCHAR(500) NULL COMMENT '退款原因' AFTER `refund_amount`,
    ADD COLUMN `refund_time` DATETIME(3) NULL COMMENT '退款时间' AFTER `refund_reason`,
    ADD KEY `idx_order_pay_status` (`pay_status`, `payment_time`),
    ADD CONSTRAINT `chk_order_refund_amount` CHECK (`refund_amount` >= 0);
