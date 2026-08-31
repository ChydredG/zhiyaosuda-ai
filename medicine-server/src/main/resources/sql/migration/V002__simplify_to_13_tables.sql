-- 智药速达数据库结构精简迁移
-- 前置条件：已执行 V001__init_zysd_schema.sql
-- 结果：16 张过渡表调整为 13 张 MVP 表，仅支持非处方药，暂不管理药品批次和支付。

SET NAMES utf8mb4;
SET time_zone = '+08:00';
USE `zysd`;

-- 1. 单管理员账号替代员工/角色模型。
CREATE TABLE `admin_user` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '管理员ID',
    `name` VARCHAR(50) NOT NULL COMMENT '管理员名称',
    `username` VARCHAR(50) NOT NULL COMMENT '登录账号',
    `password_hash` VARCHAR(100) NOT NULL COMMENT '密码摘要',
    `phone` VARCHAR(20) NULL COMMENT '手机号',
    `email` VARCHAR(100) NULL COMMENT '邮箱',
    `avatar_url` VARCHAR(500) NULL COMMENT '头像地址',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '0禁用，1启用，2锁定',
    `last_login_time` DATETIME(3) NULL COMMENT '最后登录时间',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '修改时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_admin_username` (`username`),
    UNIQUE KEY `uk_admin_phone` (`phone`),
    KEY `idx_admin_status` (`status`),
    CONSTRAINT `chk_admin_status` CHECK (`status` IN (0, 1, 2)),
    CONSTRAINT `chk_admin_deleted` CHECK (`deleted` IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='管理员账号';

INSERT INTO `admin_user` (
    `id`, `name`, `username`, `password_hash`, `phone`, `email`, `avatar_url`,
    `status`, `last_login_time`, `create_time`, `update_time`, `deleted`
)
SELECT
    `id`, `name`, `username`, `password_hash`, `phone`, `email`, `avatar_url`,
    `status`, `last_login_time`, `create_time`, `update_time`, `deleted`
FROM `sys_employee`;

-- 2. 药品与分类改为多对多关系。
CREATE TABLE `drug_category_relation` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '关联ID',
    `spu_id` BIGINT UNSIGNED NOT NULL COMMENT 'SPU ID，逻辑外键',
    `category_id` BIGINT UNSIGNED NOT NULL COMMENT '分类ID，逻辑外键',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_drug_category_relation` (`spu_id`, `category_id`),
    KEY `idx_category_relation_category` (`category_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='药品分类关联';

INSERT INTO `drug_category_relation` (`spu_id`, `category_id`)
SELECT `id`, `category_id`
FROM `drug_spu`
WHERE `category_id` IS NOT NULL;

-- 3. 图片使用独立表，允许 SPU 公共图片和 SKU 规格图片。
CREATE TABLE `drug_image` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '图片ID',
    `spu_id` BIGINT UNSIGNED NOT NULL COMMENT 'SPU ID，逻辑外键',
    `sku_id` BIGINT UNSIGNED NULL COMMENT 'SKU ID，空表示SPU公共图片',
    `image_url` VARCHAR(500) NOT NULL COMMENT '图片地址',
    `image_type` VARCHAR(20) NOT NULL DEFAULT 'DETAIL' COMMENT 'MAIN、DETAIL、PACKAGE、INSTRUCTION',
    `sort` INT NOT NULL DEFAULT 0 COMMENT '排序',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_drug_image_spu_type` (`spu_id`, `image_type`, `sort`),
    KEY `idx_drug_image_sku` (`sku_id`),
    CONSTRAINT `chk_drug_image_type` CHECK (`image_type` IN ('MAIN', 'DETAIL', 'PACKAGE', 'INSTRUCTION'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='药品图片';

INSERT INTO `drug_image` (`spu_id`, `image_url`, `image_type`, `sort`)
SELECT `id`, `main_image_url`, 'MAIN', 0
FROM `drug_spu`
WHERE `main_image_url` IS NOT NULL AND `main_image_url` <> '';

INSERT INTO `drug_image` (`spu_id`, `image_url`, `image_type`, `sort`)
SELECT `spu`.`id`, `images`.`image_url`, 'DETAIL', `images`.`sort`
FROM `drug_spu` AS `spu`
JOIN JSON_TABLE(
    COALESCE(`spu`.`detail_images`, JSON_ARRAY()),
    '$[*]' COLUMNS (
        `sort` FOR ORDINALITY,
        `image_url` VARCHAR(500) PATH '$'
    )
) AS `images`
WHERE `images`.`image_url` IS NOT NULL AND `images`.`image_url` <> '';

-- 4. 品牌和当前有效说明书合并到 SPU，只保留 OTC 甲/乙分类。
ALTER TABLE `drug_spu`
    ADD COLUMN `brand_name` VARCHAR(100) NULL COMMENT '品牌名称' AFTER `trade_name`,
    ADD COLUMN `otc_type` VARCHAR(20) NOT NULL DEFAULT 'OTC_B' COMMENT 'OTC_A、OTC_B' AFTER `manufacturer`,
    ADD COLUMN `indications` TEXT NULL COMMENT '适应症' AFTER `active_ingredients`,
    ADD COLUMN `contraindications` TEXT NULL COMMENT '禁忌' AFTER `indications`,
    ADD COLUMN `dosage` TEXT NULL COMMENT '用法用量' AFTER `contraindications`,
    ADD COLUMN `adverse_reactions` TEXT NULL COMMENT '不良反应' AFTER `dosage`,
    ADD COLUMN `interactions` TEXT NULL COMMENT '药物相互作用' AFTER `adverse_reactions`,
    ADD COLUMN `precautions` TEXT NULL COMMENT '注意事项' AFTER `interactions`,
    ADD COLUMN `special_populations` TEXT NULL COMMENT '儿童、老人、孕哺等特殊人群说明' AFTER `precautions`,
    ADD COLUMN `instruction_full_text` LONGTEXT NULL COMMENT '当前完整说明书文本' AFTER `special_populations`;

UPDATE `drug_spu` AS `spu`
LEFT JOIN `drug_brand` AS `brand` ON `brand`.`id` = `spu`.`brand_id`
SET
    `spu`.`brand_name` = `brand`.`name`,
    `spu`.`otc_type` = CASE
        WHEN `spu`.`drug_type` = 'OTC_A' THEN 'OTC_A'
        ELSE 'OTC_B'
    END,
    `spu`.`indications` = `spu`.`indications_summary`,
    `spu`.`contraindications` = `spu`.`contraindications_summary`;

UPDATE `drug_spu` AS `spu`
JOIN `drug_instruction` AS `instruction`
    ON `instruction`.`id` = (
        SELECT MAX(`current_instruction`.`id`)
        FROM `drug_instruction` AS `current_instruction`
        WHERE `current_instruction`.`spu_id` = `spu`.`id`
          AND `current_instruction`.`effective_status` = 1
    )
SET
    `spu`.`indications` = COALESCE(`instruction`.`indications`, `spu`.`indications`),
    `spu`.`contraindications` = COALESCE(`instruction`.`contraindications`, `spu`.`contraindications`),
    `spu`.`dosage` = `instruction`.`dosage`,
    `spu`.`adverse_reactions` = `instruction`.`adverse_reactions`,
    `spu`.`interactions` = `instruction`.`interactions`,
    `spu`.`precautions` = `instruction`.`precautions`,
    `spu`.`special_populations` = `instruction`.`special_populations`,
    `spu`.`instruction_full_text` = `instruction`.`full_text`,
    `spu`.`storage_condition` = COALESCE(`instruction`.`storage`, `spu`.`storage_condition`);

ALTER TABLE `drug_spu`
    DROP FOREIGN KEY `fk_spu_brand`,
    DROP FOREIGN KEY `fk_spu_category`,
    DROP COLUMN `brand_id`,
    DROP COLUMN `category_id`,
    DROP COLUMN `drug_type`,
    DROP COLUMN `indications_summary`,
    DROP COLUMN `contraindications_summary`,
    DROP COLUMN `main_image_url`,
    DROP COLUMN `detail_images`,
    RENAME INDEX `idx_spu_category_status` TO `idx_spu_status`,
    ADD KEY `idx_spu_brand_name` (`brand_name`),
    ADD CONSTRAINT `chk_spu_otc_type` CHECK (`otc_type` IN ('OTC_A', 'OTC_B'));

-- 5. 前期库存直接放在 SKU；批次和不同有效期后续再拆 inventory_batch。
ALTER TABLE `drug_sku`
    ADD COLUMN `stock_quantity` INT NOT NULL DEFAULT 0 COMMENT '总库存' AFTER `market_price`,
    ADD COLUMN `locked_quantity` INT NOT NULL DEFAULT 0 COMMENT '订单锁定库存' AFTER `stock_quantity`,
    ADD COLUMN `warning_threshold` INT NOT NULL DEFAULT 10 COMMENT '库存预警阈值' AFTER `locked_quantity`;

UPDATE `drug_sku` AS `sku`
JOIN `inventory_stock` AS `stock` ON `stock`.`sku_id` = `sku`.`id`
SET
    `sku`.`stock_quantity` = `stock`.`available_quantity` + `stock`.`locked_quantity`,
    `sku`.`locked_quantity` = `stock`.`locked_quantity`,
    `sku`.`warning_threshold` = `stock`.`warning_threshold`,
    `sku`.`version` = GREATEST(`sku`.`version`, `stock`.`version`);

ALTER TABLE `drug_sku`
    DROP FOREIGN KEY `fk_sku_spu`,
    ADD KEY `idx_sku_stock_status` (`status`, `stock_quantity`),
    ADD CONSTRAINT `chk_sku_stock` CHECK (
        `stock_quantity` >= 0
        AND `locked_quantity` >= 0
        AND `locked_quantity` <= `stock_quantity`
        AND `warning_threshold` >= 0
    );

-- 6. 前期订单不保存支付、退款信息，创建后直接进入待处理状态。
ALTER TABLE `orders`
    DROP FOREIGN KEY `fk_order_user`,
    DROP CHECK `chk_order_amounts`,
    CHANGE COLUMN `payable_amount` `total_amount` DECIMAL(10,2) NOT NULL COMMENT '订单总金额',
    ADD COLUMN `order_source` VARCHAR(20) NOT NULL DEFAULT 'CART' COMMENT 'CART、AI' AFTER `status`,
    ADD COLUMN `prepare_time` DATETIME(3) NULL COMMENT '开始备货时间' AFTER `order_time`,
    ADD COLUMN `delivery_time` DATETIME(3) NULL COMMENT '开始配送时间' AFTER `prepare_time`,
    DROP COLUMN `pay_status`,
    DROP COLUMN `pay_method`,
    DROP COLUMN `payment_no`,
    DROP COLUMN `discount_amount`,
    DROP COLUMN `paid_amount`,
    DROP COLUMN `refund_amount`,
    DROP COLUMN `refund_reason`,
    DROP COLUMN `expire_time`,
    DROP COLUMN `payment_time`,
    DROP COLUMN `refund_time`,
    DROP INDEX `idx_order_expire`,
    ALTER COLUMN `status` SET DEFAULT 'PENDING_PROCESSING',
    ADD CONSTRAINT `chk_order_source` CHECK (`order_source` IN ('CART', 'AI')),
    ADD CONSTRAINT `chk_order_amounts` CHECK (
        `item_amount` >= 0
        AND `delivery_fee` >= 0
        AND `total_amount` >= 0
    );

ALTER TABLE `order_item`
    DROP FOREIGN KEY `fk_order_item_order`,
    DROP FOREIGN KEY `fk_order_item_spu`,
    DROP FOREIGN KEY `fk_order_item_sku`,
    CHANGE COLUMN `spu_name` `drug_name` VARCHAR(200) NOT NULL COMMENT '药品名称快照',
    CHANGE COLUMN `drug_type` `otc_type` VARCHAR(20) NOT NULL COMMENT 'OTC类型快照';

-- 7. 其余业务关系统一使用逻辑外键和索引，由 Service 保证关联一致性。
ALTER TABLE `user_address`
    DROP FOREIGN KEY `fk_address_user`;

ALTER TABLE `shopping_cart`
    DROP FOREIGN KEY `fk_cart_user`,
    DROP FOREIGN KEY `fk_cart_sku`;

ALTER TABLE `ai_conversation`
    DROP FOREIGN KEY `fk_ai_conversation_user`,
    DROP CHECK `chk_ai_conversation_profile`,
    DROP COLUMN `use_health_profile`;

ALTER TABLE `ai_message`
    DROP FOREIGN KEY `fk_ai_message_conversation`;

-- 8. 删除已经合并或确定暂不实现的过渡表。
DROP TABLE `user_health_profile`;
DROP TABLE `drug_safety_rule`;
DROP TABLE `drug_instruction`;
DROP TABLE `inventory_stock`;
DROP TABLE `drug_brand`;
DROP TABLE `sys_employee`;
