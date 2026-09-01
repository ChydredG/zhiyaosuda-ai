USE `zysd`;

-- 当前项目不依赖 OSS 或静态文件服务，药品图片直接保存到 MySQL。
-- 执行本迁移前需确认旧 image_url 数据已处理；当前开发库 drug_image 为空。
ALTER TABLE `drug_image`
    DROP COLUMN `image_url`,
    ADD COLUMN `image_data` LONGBLOB NOT NULL COMMENT '图片二进制内容' AFTER `sku_id`,
    ADD COLUMN `content_type` VARCHAR(100) NOT NULL COMMENT 'MIME 类型' AFTER `image_data`,
    ADD COLUMN `original_name` VARCHAR(255) NOT NULL COMMENT '原文件名' AFTER `content_type`,
    ADD COLUMN `file_size` BIGINT UNSIGNED NOT NULL COMMENT '文件大小，字节' AFTER `original_name`;

-- 订单明细不重复保存图片，也不保存外部 URL；展示时按 SPU/SKU 查询当前商品图。
ALTER TABLE `order_item`
    DROP COLUMN `image_url`;
