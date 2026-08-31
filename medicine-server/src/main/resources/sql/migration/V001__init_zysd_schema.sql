-- AI 药品外卖项目 MVP 初始化脚本
-- MySQL 8.0+；仅创建当前骨架需要的 16 张核心表。
-- 后续权限、批次、支付、配送、处方、RAG 等能力通过增量迁移添加。

SET NAMES utf8mb4;
SET time_zone = '+08:00';

CREATE DATABASE IF NOT EXISTS `zysd`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE `zysd`;

-- 1. 后台员工（MVP：一个员工一个角色）
CREATE TABLE IF NOT EXISTS `sys_employee` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '员工ID',
    `name` VARCHAR(50) NOT NULL COMMENT '员工姓名',
    `username` VARCHAR(50) NOT NULL COMMENT '登录账号',
    `password_hash` VARCHAR(100) NOT NULL COMMENT '密码摘要',
    `phone` VARCHAR(20) NULL COMMENT '手机号',
    `email` VARCHAR(100) NULL COMMENT '邮箱',
    `avatar_url` VARCHAR(500) NULL COMMENT '头像地址',
    `role_code` VARCHAR(50) NOT NULL DEFAULT 'OPERATOR' COMMENT 'SUPER_ADMIN、OPERATOR、WAREHOUSE、SERVICE、PHARMACIST',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '0禁用，1启用，2锁定',
    `last_login_time` DATETIME(3) NULL COMMENT '最后登录时间',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '修改时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_employee_username` (`username`),
    UNIQUE KEY `uk_employee_phone` (`phone`),
    KEY `idx_employee_role_status` (`role_code`, `status`),
    CONSTRAINT `chk_employee_status` CHECK (`status` IN (0, 1, 2)),
    CONSTRAINT `chk_employee_deleted` CHECK (`deleted` IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='后台员工';

-- 2. 用户
CREATE TABLE IF NOT EXISTS `user_account` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    `phone` VARCHAR(20) NOT NULL COMMENT '登录手机号',
    `password_hash` VARCHAR(100) NULL COMMENT '密码摘要，验证码登录可为空',
    `nickname` VARCHAR(50) NULL COMMENT '昵称',
    `avatar_url` VARCHAR(500) NULL COMMENT '头像地址',
    `gender` TINYINT NOT NULL DEFAULT 0 COMMENT '0未知，1男，2女',
    `birthday` DATE NULL COMMENT '出生日期',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '0禁用，1正常，2注销',
    `last_login_time` DATETIME(3) NULL COMMENT '最后登录时间',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '注册时间',
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_phone` (`phone`),
    KEY `idx_user_status` (`status`),
    CONSTRAINT `chk_user_gender` CHECK (`gender` IN (0, 1, 2)),
    CONSTRAINT `chk_user_status` CHECK (`status` IN (0, 1, 2)),
    CONSTRAINT `chk_user_deleted` CHECK (`deleted` IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户账号';

CREATE TABLE IF NOT EXISTS `user_address` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '地址ID',
    `user_id` BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    `consignee` VARCHAR(50) NOT NULL COMMENT '收货人',
    `phone` VARCHAR(20) NOT NULL COMMENT '联系电话',
    `province_name` VARCHAR(50) NOT NULL COMMENT '省名称',
    `city_name` VARCHAR(50) NOT NULL COMMENT '市名称',
    `district_name` VARCHAR(50) NOT NULL COMMENT '区县名称',
    `detail` VARCHAR(255) NOT NULL COMMENT '详细地址',
    `longitude` DECIMAL(10,7) NULL COMMENT '经度',
    `latitude` DECIMAL(10,7) NULL COMMENT '纬度',
    `label` VARCHAR(30) NULL COMMENT '地址标签',
    `is_default` TINYINT NOT NULL DEFAULT 0 COMMENT '是否默认地址',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '修改时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    KEY `idx_address_user` (`user_id`, `deleted`),
    CONSTRAINT `fk_address_user` FOREIGN KEY (`user_id`) REFERENCES `user_account` (`id`),
    CONSTRAINT `chk_address_default` CHECK (`is_default` IN (0, 1)),
    CONSTRAINT `chk_address_deleted` CHECK (`deleted` IN (0, 1)),
    CONSTRAINT `chk_address_longitude` CHECK (`longitude` IS NULL OR `longitude` BETWEEN -180 AND 180),
    CONSTRAINT `chk_address_latitude` CHECK (`latitude` IS NULL OR `latitude` BETWEEN -90 AND 90)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户地址';

CREATE TABLE IF NOT EXISTS `user_health_profile` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '健康档案ID',
    `user_id` BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    `birth_year` SMALLINT NULL COMMENT '出生年份',
    `gender` TINYINT NOT NULL DEFAULT 0 COMMENT '0未知，1男，2女',
    `pregnancy_status` VARCHAR(20) NOT NULL DEFAULT 'UNKNOWN' COMMENT 'NONE、PREGNANT、BREASTFEEDING、UNKNOWN',
    `allergy_ingredients` JSON NULL COMMENT '过敏成分列表',
    `chronic_diseases` JSON NULL COMMENT '慢性病列表',
    `current_medications` JSON NULL COMMENT '当前用药列表',
    `other_notes` VARCHAR(1000) NULL COMMENT '用户补充说明',
    `allow_ai_use` TINYINT NOT NULL DEFAULT 0 COMMENT '是否允许AI读取',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '修改时间',
    `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_health_profile_user` (`user_id`),
    CONSTRAINT `fk_health_profile_user` FOREIGN KEY (`user_id`) REFERENCES `user_account` (`id`),
    CONSTRAINT `chk_health_gender` CHECK (`gender` IN (0, 1, 2)),
    CONSTRAINT `chk_health_ai_use` CHECK (`allow_ai_use` IN (0, 1)),
    CONSTRAINT `chk_health_version` CHECK (`version` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户健康档案';

-- 3. 药品目录
CREATE TABLE IF NOT EXISTS `drug_category` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '分类ID',
    `parent_id` BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '父分类ID，0为根节点',
    `name` VARCHAR(50) NOT NULL COMMENT '分类名称',
    `code` VARCHAR(50) NOT NULL COMMENT '分类编码',
    `icon_url` VARCHAR(500) NULL COMMENT '分类图标地址',
    `description` VARCHAR(255) NULL COMMENT '分类描述',
    `sort` INT NOT NULL DEFAULT 0 COMMENT '排序',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '0禁用，1启用',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '修改时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_category_code` (`code`),
    UNIQUE KEY `uk_category_parent_name` (`parent_id`, `name`, `deleted`),
    KEY `idx_category_status_sort` (`status`, `sort`),
    CONSTRAINT `chk_category_status` CHECK (`status` IN (0, 1)),
    CONSTRAINT `chk_category_deleted` CHECK (`deleted` IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='药品分类';

CREATE TABLE IF NOT EXISTS `drug_brand` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '品牌ID',
    `name` VARCHAR(100) NOT NULL COMMENT '品牌名称',
    `logo_url` VARCHAR(500) NULL COMMENT 'Logo地址',
    `description` VARCHAR(500) NULL COMMENT '品牌简介',
    `sort` INT NOT NULL DEFAULT 0 COMMENT '排序',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '0禁用，1启用',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '修改时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_brand_name` (`name`),
    KEY `idx_brand_status_sort` (`status`, `sort`),
    CONSTRAINT `chk_brand_status` CHECK (`status` IN (0, 1)),
    CONSTRAINT `chk_brand_deleted` CHECK (`deleted` IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='药品品牌';

CREATE TABLE IF NOT EXISTS `drug_spu` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT 'SPU ID',
    `spu_code` VARCHAR(50) NOT NULL COMMENT '内部SPU编码',
    `generic_name` VARCHAR(100) NOT NULL COMMENT '药品通用名',
    `trade_name` VARCHAR(100) NULL COMMENT '商品名',
    `brand_id` BIGINT UNSIGNED NULL COMMENT '品牌ID',
    `category_id` BIGINT UNSIGNED NOT NULL COMMENT '分类ID',
    `approval_number` VARCHAR(100) NOT NULL COMMENT '批准文号',
    `manufacturer` VARCHAR(200) NOT NULL COMMENT '生产企业',
    `drug_type` VARCHAR(20) NOT NULL COMMENT 'OTC_A、OTC_B、RX',
    `dosage_form` VARCHAR(50) NOT NULL COMMENT '剂型',
    `active_ingredients` JSON NOT NULL COMMENT '主要成分结构化列表',
    `indications_summary` VARCHAR(1000) NULL COMMENT '适应症摘要',
    `contraindications_summary` VARCHAR(1000) NULL COMMENT '禁忌摘要',
    `storage_condition` VARCHAR(255) NULL COMMENT '储存条件',
    `search_keywords` VARCHAR(500) NULL COMMENT '搜索关键词',
    `main_image_url` VARCHAR(500) NULL COMMENT '主图地址',
    `detail_images` JSON NULL COMMENT '详情图地址列表',
    `status` VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT、ON_SALE、OFF_SALE',
    `sort` INT NOT NULL DEFAULT 0 COMMENT '展示排序',
    `sales_count` BIGINT NOT NULL DEFAULT 0 COMMENT '销量',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '修改时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_spu_code` (`spu_code`),
    UNIQUE KEY `uk_spu_approval_number` (`approval_number`),
    KEY `idx_spu_category_status` (`category_id`, `status`),
    KEY `idx_spu_brand` (`brand_id`),
    KEY `idx_spu_generic_name` (`generic_name`),
    CONSTRAINT `fk_spu_brand` FOREIGN KEY (`brand_id`) REFERENCES `drug_brand` (`id`) ON DELETE SET NULL,
    CONSTRAINT `fk_spu_category` FOREIGN KEY (`category_id`) REFERENCES `drug_category` (`id`),
    CONSTRAINT `chk_spu_sales` CHECK (`sales_count` >= 0),
    CONSTRAINT `chk_spu_deleted` CHECK (`deleted` IN (0, 1)),
    CONSTRAINT `chk_spu_version` CHECK (`version` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='药品SPU';

CREATE TABLE IF NOT EXISTS `drug_sku` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT 'SKU ID',
    `spu_id` BIGINT UNSIGNED NOT NULL COMMENT '所属SPU',
    `sku_code` VARCHAR(50) NOT NULL COMMENT '内部SKU编码',
    `barcode` VARCHAR(50) NULL COMMENT '商品条码',
    `specification` VARCHAR(200) NOT NULL COMMENT '规格',
    `package_unit` VARCHAR(20) NOT NULL COMMENT '包装单位',
    `sale_price` DECIMAL(10,2) NOT NULL COMMENT '销售价',
    `market_price` DECIMAL(10,2) NULL COMMENT '划线价',
    `min_purchase_quantity` INT NOT NULL DEFAULT 1 COMMENT '最小购买数量',
    `max_purchase_quantity` INT NOT NULL DEFAULT 99 COMMENT '单次限购数量',
    `status` TINYINT NOT NULL DEFAULT 0 COMMENT '0下架，1上架',
    `sort` INT NOT NULL DEFAULT 0 COMMENT '排序',
    `sales_count` BIGINT NOT NULL DEFAULT 0 COMMENT '销量',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '修改时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sku_code` (`sku_code`),
    UNIQUE KEY `uk_sku_barcode` (`barcode`),
    KEY `idx_sku_spu_status` (`spu_id`, `status`),
    CONSTRAINT `fk_sku_spu` FOREIGN KEY (`spu_id`) REFERENCES `drug_spu` (`id`),
    CONSTRAINT `chk_sku_price` CHECK (`sale_price` >= 0 AND (`market_price` IS NULL OR `market_price` >= 0)),
    CONSTRAINT `chk_sku_purchase` CHECK (`min_purchase_quantity` > 0 AND `max_purchase_quantity` >= `min_purchase_quantity`),
    CONSTRAINT `chk_sku_status` CHECK (`status` IN (0, 1)),
    CONSTRAINT `chk_sku_sales` CHECK (`sales_count` >= 0),
    CONSTRAINT `chk_sku_deleted` CHECK (`deleted` IN (0, 1)),
    CONSTRAINT `chk_sku_version` CHECK (`version` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='药品SKU';

CREATE TABLE IF NOT EXISTS `drug_instruction` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '说明书ID',
    `spu_id` BIGINT UNSIGNED NOT NULL COMMENT 'SPU ID',
    `version_no` VARCHAR(30) NOT NULL DEFAULT '1.0' COMMENT '版本号',
    `indications` TEXT NULL COMMENT '适应症',
    `dosage` TEXT NULL COMMENT '用法用量',
    `contraindications` TEXT NULL COMMENT '禁忌',
    `adverse_reactions` TEXT NULL COMMENT '不良反应',
    `interactions` TEXT NULL COMMENT '药物相互作用',
    `precautions` TEXT NULL COMMENT '注意事项',
    `special_populations` TEXT NULL COMMENT '儿童、老人、孕哺等',
    `storage` TEXT NULL COMMENT '储存方式',
    `full_text` LONGTEXT NULL COMMENT '说明书全文',
    `structured_content` JSON NULL COMMENT 'AI使用的结构化内容',
    `effective_status` TINYINT NOT NULL DEFAULT 1 COMMENT '0草稿，1有效，2历史',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '修改时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_instruction_spu_version` (`spu_id`, `version_no`),
    KEY `idx_instruction_spu_status` (`spu_id`, `effective_status`),
    CONSTRAINT `fk_instruction_spu` FOREIGN KEY (`spu_id`) REFERENCES `drug_spu` (`id`),
    CONSTRAINT `chk_instruction_status` CHECK (`effective_status` IN (0, 1, 2))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='药品说明书';

CREATE TABLE IF NOT EXISTS `drug_safety_rule` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '规则ID',
    `rule_code` VARCHAR(80) NOT NULL COMMENT '规则编码',
    `rule_name` VARCHAR(100) NOT NULL COMMENT '规则名称',
    `rule_type` VARCHAR(30) NOT NULL COMMENT 'AGE、PREGNANCY、ALLERGY、DISEASE、INTERACTION、DUPLICATE',
    `spu_id` BIGINT UNSIGNED NULL COMMENT '关联SPU，为空表示全局规则',
    `condition_json` JSON NOT NULL COMMENT '触发条件',
    `action_level` VARCHAR(20) NOT NULL COMMENT 'BLOCK、WARN、INFO',
    `message_template` VARCHAR(1000) NOT NULL COMMENT '命中提示',
    `priority` INT NOT NULL DEFAULT 100 COMMENT '优先级，越小越优先',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '修改时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_safety_rule_code` (`rule_code`),
    KEY `idx_safety_rule_type_status` (`rule_type`, `status`, `priority`),
    KEY `idx_safety_rule_spu` (`spu_id`),
    CONSTRAINT `fk_safety_rule_spu` FOREIGN KEY (`spu_id`) REFERENCES `drug_spu` (`id`) ON DELETE CASCADE,
    CONSTRAINT `chk_safety_rule_status` CHECK (`status` IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='药品安全规则';

-- MVP 将单个 SKU 的当前批次摘要合并在库存表；多批次 FEFO 后续拆表。
CREATE TABLE IF NOT EXISTS `inventory_stock` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '库存ID',
    `sku_id` BIGINT UNSIGNED NOT NULL COMMENT 'SKU ID',
    `batch_no` VARCHAR(100) NULL COMMENT '当前批次号',
    `production_date` DATE NULL COMMENT '生产日期',
    `expiry_date` DATE NULL COMMENT '有效期',
    `available_quantity` INT NOT NULL DEFAULT 0 COMMENT '可售库存',
    `locked_quantity` INT NOT NULL DEFAULT 0 COMMENT '订单锁定库存',
    `warning_threshold` INT NOT NULL DEFAULT 10 COMMENT '缺货预警阈值',
    `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_inventory_stock_sku` (`sku_id`),
    KEY `idx_stock_expiry` (`expiry_date`),
    KEY `idx_stock_available` (`available_quantity`),
    CONSTRAINT `fk_inventory_stock_sku` FOREIGN KEY (`sku_id`) REFERENCES `drug_sku` (`id`),
    CONSTRAINT `chk_stock_dates` CHECK (`production_date` IS NULL OR `expiry_date` IS NULL OR `expiry_date` >= `production_date`),
    CONSTRAINT `chk_stock_quantities` CHECK (`available_quantity` >= 0 AND `locked_quantity` >= 0 AND `warning_threshold` >= 0),
    CONSTRAINT `chk_stock_version` CHECK (`version` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='SKU库存';

-- 4. 购物车与订单
CREATE TABLE IF NOT EXISTS `shopping_cart` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '购物车项ID',
    `user_id` BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    `sku_id` BIGINT UNSIGNED NOT NULL COMMENT 'SKU ID',
    `quantity` INT NOT NULL DEFAULT 1 COMMENT '数量',
    `selected` TINYINT NOT NULL DEFAULT 1 COMMENT '是否选中结算',
    `source` VARCHAR(20) NOT NULL DEFAULT 'MANUAL' COMMENT 'MANUAL、AI',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '加购时间',
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_cart_user_sku` (`user_id`, `sku_id`),
    KEY `idx_cart_sku` (`sku_id`),
    CONSTRAINT `fk_cart_user` FOREIGN KEY (`user_id`) REFERENCES `user_account` (`id`),
    CONSTRAINT `fk_cart_sku` FOREIGN KEY (`sku_id`) REFERENCES `drug_sku` (`id`),
    CONSTRAINT `chk_cart_quantity` CHECK (`quantity` > 0),
    CONSTRAINT `chk_cart_selected` CHECK (`selected` IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='购物车';

CREATE TABLE IF NOT EXISTS `orders` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '订单ID',
    `order_no` VARCHAR(64) NOT NULL COMMENT '订单号',
    `user_id` BIGINT UNSIGNED NOT NULL COMMENT '下单用户',
    `status` VARCHAR(30) NOT NULL DEFAULT 'PENDING_PAYMENT' COMMENT '订单状态',
    `pay_status` VARCHAR(20) NOT NULL DEFAULT 'UNPAID' COMMENT 'UNPAID、PAID、REFUNDED',
    `pay_method` VARCHAR(20) NULL COMMENT 'MOCK、WECHAT、ALIPAY',
    `payment_no` VARCHAR(100) NULL COMMENT '支付流水号',
    `consignee` VARCHAR(50) NOT NULL COMMENT '收货人快照',
    `phone` VARCHAR(20) NOT NULL COMMENT '手机号快照',
    `address_snapshot` VARCHAR(500) NOT NULL COMMENT '完整地址快照',
    `item_amount` DECIMAL(10,2) NOT NULL COMMENT '商品合计',
    `delivery_fee` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '配送费',
    `discount_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '优惠金额',
    `payable_amount` DECIMAL(10,2) NOT NULL COMMENT '应付金额',
    `paid_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '实付金额',
    `delivery_no` VARCHAR(100) NULL COMMENT '配送单号',
    `delivery_provider` VARCHAR(50) NULL COMMENT '配送服务商',
    `user_remark` VARCHAR(500) NULL COMMENT '用户备注',
    `cancel_reason` VARCHAR(500) NULL COMMENT '取消原因',
    `refund_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '退款金额',
    `refund_reason` VARCHAR(500) NULL COMMENT '退款原因',
    `idempotency_key` VARCHAR(100) NULL COMMENT '下单幂等键',
    `order_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '下单时间',
    `expire_time` DATETIME(3) NULL COMMENT '待支付过期时间',
    `payment_time` DATETIME(3) NULL COMMENT '支付时间',
    `complete_time` DATETIME(3) NULL COMMENT '完成时间',
    `cancel_time` DATETIME(3) NULL COMMENT '取消时间',
    `refund_time` DATETIME(3) NULL COMMENT '退款时间',
    `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    UNIQUE KEY `uk_order_idempotency` (`user_id`, `idempotency_key`),
    KEY `idx_order_user_time` (`user_id`, `order_time`),
    KEY `idx_order_status_time` (`status`, `order_time`),
    KEY `idx_order_expire` (`status`, `expire_time`),
    CONSTRAINT `fk_order_user` FOREIGN KEY (`user_id`) REFERENCES `user_account` (`id`),
    CONSTRAINT `chk_order_amounts` CHECK (`item_amount` >= 0 AND `delivery_fee` >= 0 AND `discount_amount` >= 0 AND `payable_amount` >= 0 AND `paid_amount` >= 0 AND `refund_amount` >= 0),
    CONSTRAINT `chk_order_version` CHECK (`version` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单';

CREATE TABLE IF NOT EXISTS `order_item` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '订单明细ID',
    `order_id` BIGINT UNSIGNED NOT NULL COMMENT '订单ID',
    `spu_id` BIGINT UNSIGNED NOT NULL COMMENT 'SPU ID',
    `sku_id` BIGINT UNSIGNED NOT NULL COMMENT 'SKU ID',
    `spu_name` VARCHAR(200) NOT NULL COMMENT '药品名称快照',
    `sku_specification` VARCHAR(200) NOT NULL COMMENT '规格快照',
    `approval_number` VARCHAR(100) NULL COMMENT '批准文号快照',
    `manufacturer` VARCHAR(200) NULL COMMENT '生产企业快照',
    `drug_type` VARCHAR(20) NOT NULL COMMENT '药品类型快照',
    `image_url` VARCHAR(500) NULL COMMENT '主图快照',
    `unit_price` DECIMAL(10,2) NOT NULL COMMENT '下单单价',
    `quantity` INT NOT NULL COMMENT '购买数量',
    `subtotal_amount` DECIMAL(10,2) NOT NULL COMMENT '小计金额',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_order_item_order` (`order_id`),
    KEY `idx_order_item_sku` (`sku_id`),
    CONSTRAINT `fk_order_item_order` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_order_item_spu` FOREIGN KEY (`spu_id`) REFERENCES `drug_spu` (`id`),
    CONSTRAINT `fk_order_item_sku` FOREIGN KEY (`sku_id`) REFERENCES `drug_sku` (`id`),
    CONSTRAINT `chk_order_item_values` CHECK (`unit_price` >= 0 AND `quantity` > 0 AND `subtotal_amount` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单商品明细';

-- 5. AI 咨询（评估和推荐结果暂存在 structured_content）
CREATE TABLE IF NOT EXISTS `ai_conversation` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '会话ID',
    `conversation_no` VARCHAR(64) NOT NULL COMMENT '对外会话编号',
    `user_id` BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    `title` VARCHAR(100) NULL COMMENT '会话标题',
    `status` VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE、CLOSED、DELETED',
    `risk_level` VARCHAR(20) NULL COMMENT '当前最高风险等级',
    `model_name` VARCHAR(100) NULL COMMENT '模型名称快照',
    `use_health_profile` TINYINT NOT NULL DEFAULT 0 COMMENT '是否授权读取健康档案',
    `last_message_time` DATETIME(3) NULL COMMENT '最后消息时间',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_ai_conversation_no` (`conversation_no`),
    KEY `idx_ai_conversation_user_time` (`user_id`, `last_message_time`),
    CONSTRAINT `fk_ai_conversation_user` FOREIGN KEY (`user_id`) REFERENCES `user_account` (`id`),
    CONSTRAINT `chk_ai_conversation_profile` CHECK (`use_health_profile` IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI会话';

CREATE TABLE IF NOT EXISTS `ai_message` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '消息ID',
    `conversation_id` BIGINT UNSIGNED NOT NULL COMMENT '会话ID',
    `role` VARCHAR(20) NOT NULL COMMENT 'SYSTEM、USER、ASSISTANT、TOOL',
    `content` LONGTEXT NULL COMMENT '展示文本',
    `structured_content` JSON NULL COMMENT '症状评估、风险分级和推荐结果',
    `input_tokens` INT NULL COMMENT '输入Token数',
    `output_tokens` INT NULL COMMENT '输出Token数',
    `latency_ms` BIGINT NULL COMMENT '响应耗时',
    `safety_status` VARCHAR(20) NOT NULL DEFAULT 'PASS' COMMENT 'PASS、WARN、BLOCK',
    `error_code` VARCHAR(50) NULL COMMENT '错误码',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '消息时间',
    PRIMARY KEY (`id`),
    KEY `idx_ai_message_conversation` (`conversation_id`, `create_time`),
    CONSTRAINT `fk_ai_message_conversation` FOREIGN KEY (`conversation_id`) REFERENCES `ai_conversation` (`id`) ON DELETE CASCADE,
    CONSTRAINT `chk_ai_message_tokens` CHECK ((`input_tokens` IS NULL OR `input_tokens` >= 0) AND (`output_tokens` IS NULL OR `output_tokens` >= 0)),
    CONSTRAINT `chk_ai_message_latency` CHECK (`latency_ms` IS NULL OR `latency_ms` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI消息';
