-- Read-only reconciliation for deploy/mysql/migrate-from-monolith.sql.
-- Run while the temporary source database `zysd` is still present in the
-- Docker MySQL instance. Every delta and issue_count should be 0.

SET NAMES utf8mb4;
SET time_zone = '+08:00';
SET SESSION information_schema_stats_expiry = 0;

SELECT check_name, source_count, target_count,
       source_count - target_count AS delta
FROM (
    SELECT 'user_account' check_name,
           (SELECT COUNT(*) FROM zysd.user_account) source_count,
           (SELECT COUNT(*) FROM medicine_account.user_account) target_count
    UNION ALL SELECT 'admin_user',
           (SELECT COUNT(*) FROM zysd.admin_user),
           (SELECT COUNT(*) FROM medicine_account.admin_user)
    UNION ALL SELECT 'user_address',
           (SELECT COUNT(*) FROM zysd.user_address),
           (SELECT COUNT(*) FROM medicine_account.user_address)
    UNION ALL SELECT 'rider_account',
           (SELECT COUNT(*) FROM zysd.rider),
           (SELECT COUNT(*) FROM medicine_account.rider_account)
    UNION ALL SELECT 'drug_category',
           (SELECT COUNT(*) FROM zysd.drug_category),
           (SELECT COUNT(*) FROM medicine_catalog.drug_category)
    UNION ALL SELECT 'drug_spu',
           (SELECT COUNT(*) FROM zysd.drug_spu),
           (SELECT COUNT(*) FROM medicine_catalog.drug_spu)
    UNION ALL SELECT 'drug_category_relation',
           (SELECT COUNT(*) FROM zysd.drug_category_relation),
           (SELECT COUNT(*) FROM medicine_catalog.drug_category_relation)
    UNION ALL SELECT 'drug_sku_base',
           (SELECT COUNT(*) FROM zysd.drug_sku),
           (SELECT COUNT(*) FROM medicine_catalog.drug_sku_base)
    UNION ALL SELECT 'drug_image',
           (SELECT COUNT(*) FROM zysd.drug_image),
           (SELECT COUNT(*) FROM medicine_catalog.drug_image)
    UNION ALL SELECT 'inventory',
           (SELECT COUNT(*) FROM zysd.drug_sku),
           (SELECT COUNT(*) FROM medicine_inventory.inventory)
    UNION ALL SELECT 'inventory_change',
           (SELECT COUNT(*) FROM zysd.inventory_change),
           (SELECT COUNT(*) FROM medicine_inventory.inventory_change)
    UNION ALL SELECT 'shopping_cart',
           (SELECT COUNT(*) FROM zysd.shopping_cart),
           (SELECT COUNT(*) FROM medicine_order.shopping_cart)
    UNION ALL SELECT 'orders',
           (SELECT COUNT(*) FROM zysd.orders),
           (SELECT COUNT(*) FROM medicine_order.orders)
    UNION ALL SELECT 'order_item',
           (SELECT COUNT(*) FROM zysd.order_item),
           (SELECT COUNT(*) FROM medicine_order.order_item)
    UNION ALL SELECT 'rider_state',
           (SELECT COUNT(*) FROM zysd.rider WHERE deleted = 0),
           (SELECT COUNT(*) FROM medicine_delivery.rider_state)
    UNION ALL SELECT 'delivery_task',
           (SELECT COUNT(*) FROM zysd.orders
            WHERE rider_id IS NOT NULL OR delivery_status IS NOT NULL),
           (SELECT COUNT(*) FROM medicine_delivery.delivery_task)
    UNION ALL SELECT 'delivery_event',
           (SELECT COUNT(*) FROM zysd.delivery_event),
           (SELECT COUNT(*) FROM medicine_delivery.delivery_event)
    UNION ALL SELECT 'ai_conversation',
           (SELECT COUNT(*) FROM zysd.ai_conversation),
           (SELECT COUNT(*) FROM medicine_ai.ai_conversation)
    UNION ALL SELECT 'ai_message',
           (SELECT COUNT(*) FROM zysd.ai_message),
           (SELECT COUNT(*) FROM medicine_ai.ai_message)
) counts
ORDER BY check_name;

SELECT check_name, source_value, target_value,
       source_value - target_value AS delta
FROM (
    SELECT 'stock_quantity' check_name,
           (SELECT COALESCE(SUM(stock_quantity), 0) FROM zysd.drug_sku) source_value,
           (SELECT COALESCE(SUM(stock_quantity), 0) FROM medicine_inventory.inventory) target_value
    UNION ALL SELECT 'locked_quantity',
           (SELECT COALESCE(SUM(locked_quantity), 0) FROM zysd.drug_sku),
           (SELECT COALESCE(SUM(locked_quantity), 0) FROM medicine_inventory.inventory)
    UNION ALL SELECT 'drug_image_bytes',
           (SELECT COALESCE(SUM(OCTET_LENGTH(image_data)), 0) FROM zysd.drug_image),
           (SELECT COALESCE(SUM(OCTET_LENGTH(image_data)), 0) FROM medicine_catalog.drug_image)
    UNION ALL SELECT 'order_total_amount',
           (SELECT COALESCE(SUM(total_amount), 0) FROM zysd.orders),
           (SELECT COALESCE(SUM(total_amount), 0) FROM medicine_order.orders)
    UNION ALL SELECT 'order_item_subtotal',
           (SELECT COALESCE(SUM(subtotal_amount), 0) FROM zysd.order_item),
           (SELECT COALESCE(SUM(subtotal), 0) FROM medicine_order.order_item)
) aggregates
ORDER BY check_name;

SELECT check_name, issue_count
FROM (
    SELECT 'source_user_id_missing' check_name, COUNT(*) issue_count
    FROM zysd.user_account s
    LEFT JOIN medicine_account.user_account t ON t.id = s.id
    WHERE t.id IS NULL
    UNION ALL SELECT 'source_admin_id_missing', COUNT(*)
    FROM zysd.admin_user s
    LEFT JOIN medicine_account.admin_user t ON t.id = s.id
    WHERE t.id IS NULL
    UNION ALL SELECT 'source_spu_id_missing', COUNT(*)
    FROM zysd.drug_spu s
    LEFT JOIN medicine_catalog.drug_spu t ON t.id = s.id
    WHERE t.id IS NULL
    UNION ALL SELECT 'source_sku_id_missing', COUNT(*)
    FROM zysd.drug_sku s
    LEFT JOIN medicine_catalog.drug_sku_base t ON t.id = s.id
    WHERE t.id IS NULL
    UNION ALL SELECT 'source_order_id_missing', COUNT(*)
    FROM zysd.orders s
    LEFT JOIN medicine_order.orders t ON t.id = s.id
    WHERE t.id IS NULL
    UNION ALL SELECT 'source_ai_conversation_id_missing', COUNT(*)
    FROM zysd.ai_conversation s
    LEFT JOIN medicine_ai.ai_conversation t ON t.id = s.id
    WHERE t.id IS NULL
    UNION ALL SELECT 'address_without_user', COUNT(*)
    FROM medicine_account.user_address a
    LEFT JOIN medicine_account.user_account u ON u.id = a.user_id
    WHERE u.id IS NULL
    UNION ALL SELECT 'relation_without_spu', COUNT(*)
    FROM medicine_catalog.drug_category_relation r
    LEFT JOIN medicine_catalog.drug_spu s ON s.id = r.spu_id
    WHERE s.id IS NULL
    UNION ALL SELECT 'relation_without_category', COUNT(*)
    FROM medicine_catalog.drug_category_relation r
    LEFT JOIN medicine_catalog.drug_category c ON c.id = r.category_id
    WHERE c.id IS NULL
    UNION ALL SELECT 'sku_without_spu', COUNT(*)
    FROM medicine_catalog.drug_sku_base k
    LEFT JOIN medicine_catalog.drug_spu s ON s.id = k.spu_id
    WHERE s.id IS NULL
    UNION ALL SELECT 'image_without_spu', COUNT(*)
    FROM medicine_catalog.drug_image i
    LEFT JOIN medicine_catalog.drug_spu s ON s.id = i.spu_id
    WHERE s.id IS NULL
    UNION ALL SELECT 'order_item_without_order', COUNT(*)
    FROM medicine_order.order_item i
    LEFT JOIN medicine_order.orders o ON o.id = i.order_id
    WHERE o.id IS NULL
    UNION ALL SELECT 'delivery_task_without_order', COUNT(*)
    FROM medicine_delivery.delivery_task d
    LEFT JOIN medicine_order.orders o ON o.id = d.order_id
    WHERE o.id IS NULL
    UNION ALL SELECT 'ai_message_without_conversation', COUNT(*)
    FROM medicine_ai.ai_message m
    LEFT JOIN medicine_ai.ai_conversation c ON c.id = m.conversation_id
    WHERE c.id IS NULL
) issues
ORDER BY check_name;

SELECT table_schema, COUNT(*) AS flyway_history_tables
FROM information_schema.tables
WHERE table_name = 'flyway_schema_history'
  AND table_schema IN (
      'medicine_account', 'medicine_catalog', 'medicine_inventory',
      'medicine_order', 'medicine_delivery', 'medicine_ai'
  )
GROUP BY table_schema
ORDER BY table_schema;

SELECT table_schema, table_name, auto_increment
FROM information_schema.tables
WHERE table_schema IN (
      'medicine_account', 'medicine_catalog', 'medicine_inventory',
      'medicine_order', 'medicine_delivery', 'medicine_ai'
  )
  AND auto_increment IS NOT NULL
ORDER BY table_schema, table_name;
