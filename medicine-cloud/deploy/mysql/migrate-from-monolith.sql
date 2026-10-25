-- Copy data from the existing monolith database `zysd` into service-owned databases.
-- Prerequisites:
--   1. Back up `zysd`.
--   2. Start every database-backed service once so Flyway creates target tables.
--   3. Stop business writes to the monolith while this script runs.
-- This script never drops or updates data in `zysd`.

SET NAMES utf8mb4;
SET time_zone = '+08:00';

START TRANSACTION;

INSERT INTO medicine_account.user_account
    (id,phone,nickname,avatar_url,gender,birthday,status,last_login_time,create_time,update_time,deleted)
SELECT id,phone,nickname,avatar_url,gender,birthday,status,last_login_time,create_time,update_time,deleted
FROM zysd.user_account
ON DUPLICATE KEY UPDATE phone=VALUES(phone),nickname=VALUES(nickname),avatar_url=VALUES(avatar_url),
    gender=VALUES(gender),birthday=VALUES(birthday),status=VALUES(status),last_login_time=VALUES(last_login_time),
    update_time=VALUES(update_time),deleted=VALUES(deleted);

INSERT INTO medicine_account.admin_user
    (id,name,username,password_hash,phone,email,avatar_url,status,last_login_time,create_time,update_time,deleted)
SELECT id,name,username,password_hash,phone,email,avatar_url,status,last_login_time,create_time,update_time,deleted
FROM zysd.admin_user
ON DUPLICATE KEY UPDATE id=VALUES(id),name=VALUES(name),username=VALUES(username),password_hash=VALUES(password_hash),phone=VALUES(phone),email=VALUES(email),
    avatar_url=VALUES(avatar_url),status=VALUES(status),last_login_time=VALUES(last_login_time),
    create_time=VALUES(create_time),update_time=VALUES(update_time),deleted=VALUES(deleted);

INSERT INTO medicine_account.user_address
    (id,user_id,consignee,phone,province_name,city_name,district_name,detail,label,is_default,create_time,update_time,deleted)
SELECT id,user_id,consignee,phone,province_name,city_name,district_name,detail,label,is_default,create_time,update_time,deleted
FROM zysd.user_address
ON DUPLICATE KEY UPDATE consignee=VALUES(consignee),phone=VALUES(phone),province_name=VALUES(province_name),
    city_name=VALUES(city_name),district_name=VALUES(district_name),detail=VALUES(detail),label=VALUES(label),
    is_default=VALUES(is_default),update_time=VALUES(update_time),deleted=VALUES(deleted);

INSERT INTO medicine_account.rider_account
    (id,name,phone,avatar_url,status,last_login_time,create_time,update_time,deleted)
SELECT id,name,phone,avatar_url,status,last_login_time,create_time,update_time,deleted
FROM zysd.rider
ON DUPLICATE KEY UPDATE name=VALUES(name),phone=VALUES(phone),avatar_url=VALUES(avatar_url),status=VALUES(status),
    last_login_time=VALUES(last_login_time),update_time=VALUES(update_time),deleted=VALUES(deleted);

INSERT INTO medicine_catalog.drug_category
SELECT id,parent_id,name,code,icon_url,description,sort,status,create_time,update_time,deleted
FROM zysd.drug_category
ON DUPLICATE KEY UPDATE parent_id=VALUES(parent_id),name=VALUES(name),icon_url=VALUES(icon_url),
    description=VALUES(description),sort=VALUES(sort),status=VALUES(status),update_time=VALUES(update_time),deleted=VALUES(deleted);

INSERT INTO medicine_catalog.drug_spu
    (id,spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,
     active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,
     special_populations,instruction_full_text,storage_condition,search_keywords,status,sort,sales_count,
     create_time,update_time,deleted,version)
SELECT id,spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,
       active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,
       special_populations,instruction_full_text,storage_condition,search_keywords,status,sort,sales_count,
       create_time,update_time,deleted,version
FROM zysd.drug_spu
ON DUPLICATE KEY UPDATE generic_name=VALUES(generic_name),trade_name=VALUES(trade_name),brand_name=VALUES(brand_name),
    manufacturer=VALUES(manufacturer),otc_type=VALUES(otc_type),dosage_form=VALUES(dosage_form),
    active_ingredients=VALUES(active_ingredients),indications=VALUES(indications),contraindications=VALUES(contraindications),
    dosage=VALUES(dosage),adverse_reactions=VALUES(adverse_reactions),interactions=VALUES(interactions),
    precautions=VALUES(precautions),special_populations=VALUES(special_populations),
    instruction_full_text=VALUES(instruction_full_text),storage_condition=VALUES(storage_condition),
    search_keywords=VALUES(search_keywords),status=VALUES(status),sort=VALUES(sort),sales_count=VALUES(sales_count),
    update_time=VALUES(update_time),deleted=VALUES(deleted),version=VALUES(version);

INSERT INTO medicine_catalog.drug_category_relation(id,spu_id,category_id,create_time)
SELECT id,spu_id,category_id,create_time FROM zysd.drug_category_relation
ON DUPLICATE KEY UPDATE spu_id=VALUES(spu_id),category_id=VALUES(category_id);

INSERT INTO medicine_catalog.drug_sku_base
    (id,spu_id,sku_code,barcode,specification,package_unit,sale_price,market_price,min_purchase_quantity,
     max_purchase_quantity,status,sort,create_time,update_time,deleted,version)
SELECT id,spu_id,sku_code,barcode,specification,package_unit,sale_price,market_price,min_purchase_quantity,
       max_purchase_quantity,status,sort,create_time,update_time,deleted,version
FROM zysd.drug_sku
ON DUPLICATE KEY UPDATE spu_id=VALUES(spu_id),barcode=VALUES(barcode),specification=VALUES(specification),
    package_unit=VALUES(package_unit),sale_price=VALUES(sale_price),market_price=VALUES(market_price),
    min_purchase_quantity=VALUES(min_purchase_quantity),max_purchase_quantity=VALUES(max_purchase_quantity),
    status=VALUES(status),sort=VALUES(sort),update_time=VALUES(update_time),deleted=VALUES(deleted),version=VALUES(version);

INSERT INTO medicine_catalog.drug_image
    (id,spu_id,sku_id,image_data,content_type,original_name,file_size,image_type,sort,create_time)
SELECT id,spu_id,sku_id,image_data,content_type,original_name,file_size,image_type,sort,create_time
FROM zysd.drug_image
ON DUPLICATE KEY UPDATE spu_id=VALUES(spu_id),sku_id=VALUES(sku_id),image_data=VALUES(image_data),
    content_type=VALUES(content_type),original_name=VALUES(original_name),file_size=VALUES(file_size),
    image_type=VALUES(image_type),sort=VALUES(sort);

INSERT INTO medicine_inventory.inventory
    (sku_id,stock_quantity,locked_quantity,warning_threshold,status,version,create_time,update_time)
SELECT id,stock_quantity,locked_quantity,warning_threshold,IF(deleted=0,1,0),version,create_time,update_time
FROM zysd.drug_sku
ON DUPLICATE KEY UPDATE stock_quantity=VALUES(stock_quantity),locked_quantity=VALUES(locked_quantity),
    warning_threshold=VALUES(warning_threshold),status=VALUES(status),version=VALUES(version),update_time=VALUES(update_time);

INSERT INTO medicine_inventory.inventory_change
    (id,sku_id,change_type,change_quantity,business_key,operator_type,operator_id,reason,create_time)
SELECT id,sku_id,change_type,change_quantity,business_key,operator_type,operator_id,reason,create_time
FROM zysd.inventory_change
ON DUPLICATE KEY UPDATE change_type=VALUES(change_type),change_quantity=VALUES(change_quantity),
    operator_type=VALUES(operator_type),operator_id=VALUES(operator_id),reason=VALUES(reason);

INSERT INTO medicine_order.shopping_cart(id,user_id,sku_id,quantity,selected,create_time,update_time)
SELECT id,user_id,sku_id,quantity,selected,create_time,update_time FROM zysd.shopping_cart
ON DUPLICATE KEY UPDATE quantity=VALUES(quantity),selected=VALUES(selected),update_time=VALUES(update_time);

INSERT INTO medicine_order.orders
    (id,order_no,user_id,status,pay_status,payment_method,payment_no,payment_time,goods_amount,delivery_fee,total_amount,
     receiver_name,receiver_phone,delivery_address,idempotency_key,rider_id,delivery_status,prepare_time,cancel_reason,
     cancel_time,refund_amount,refund_reason,refund_time,delivery_exception_reason,remark,order_time,create_time,update_time,version)
SELECT id,order_no,user_id,status,COALESCE(pay_status,'PAID'),pay_method,payment_no,payment_time,item_amount,
       delivery_fee,total_amount,consignee,phone,address_snapshot,COALESCE(idempotency_key,CONCAT('MIGRATED:',id)),
       rider_id,delivery_status,prepare_time,cancel_reason,cancel_time,COALESCE(refund_amount,0),refund_reason,
       refund_time,delivery_exception_reason,user_remark,order_time,order_time,update_time,version
FROM zysd.orders
ON DUPLICATE KEY UPDATE status=VALUES(status),pay_status=VALUES(pay_status),payment_method=VALUES(payment_method),
    payment_no=VALUES(payment_no),payment_time=VALUES(payment_time),goods_amount=VALUES(goods_amount),
    delivery_fee=VALUES(delivery_fee),total_amount=VALUES(total_amount),receiver_name=VALUES(receiver_name),
    receiver_phone=VALUES(receiver_phone),delivery_address=VALUES(delivery_address),rider_id=VALUES(rider_id),
    delivery_status=VALUES(delivery_status),prepare_time=VALUES(prepare_time),cancel_reason=VALUES(cancel_reason),
    cancel_time=VALUES(cancel_time),refund_amount=VALUES(refund_amount),refund_reason=VALUES(refund_reason),
    refund_time=VALUES(refund_time),delivery_exception_reason=VALUES(delivery_exception_reason),
    remark=VALUES(remark),update_time=VALUES(update_time),version=VALUES(version);

INSERT INTO medicine_order.order_item
    (id,order_id,spu_id,sku_id,drug_name_snapshot,sku_snapshot,unit_price,quantity,subtotal,create_time)
SELECT id,order_id,spu_id,sku_id,drug_name,sku_specification,unit_price,quantity,subtotal_amount,create_time
FROM zysd.order_item
ON DUPLICATE KEY UPDATE drug_name_snapshot=VALUES(drug_name_snapshot),sku_snapshot=VALUES(sku_snapshot),
    unit_price=VALUES(unit_price),quantity=VALUES(quantity),subtotal=VALUES(subtotal);

INSERT INTO medicine_delivery.rider_state(rider_id,name,phone,status,work_status,create_time,update_time)
SELECT id,name,phone,status,work_status,create_time,update_time FROM zysd.rider WHERE deleted=0
ON DUPLICATE KEY UPDATE name=VALUES(name),phone=VALUES(phone),status=VALUES(status),
    work_status=VALUES(work_status),update_time=VALUES(update_time);

INSERT INTO medicine_delivery.delivery_task
    (order_id,order_no,rider_id,delivery_status,receiver_name,receiver_phone,delivery_address,total_amount,
     assigned_time,pickup_time,completed_time,exception_reason,version,create_time,update_time)
SELECT id,order_no,rider_id,COALESCE(delivery_status,'WAITING_ACCEPT'),consignee,phone,address_snapshot,total_amount,
       COALESCE(rider_assigned_time,order_time),pickup_time,complete_time,delivery_exception_reason,version,order_time,update_time
FROM zysd.orders WHERE rider_id IS NOT NULL OR delivery_status IS NOT NULL
ON DUPLICATE KEY UPDATE rider_id=VALUES(rider_id),delivery_status=VALUES(delivery_status),
    assigned_time=VALUES(assigned_time),pickup_time=VALUES(pickup_time),completed_time=VALUES(completed_time),
    exception_reason=VALUES(exception_reason),version=VALUES(version),update_time=VALUES(update_time);

INSERT INTO medicine_delivery.delivery_event(id,order_id,rider_id,event_type,reason,operator_type,operator_id,create_time)
SELECT id,order_id,rider_id,event_type,reason,operator_type,operator_id,create_time FROM zysd.delivery_event
ON DUPLICATE KEY UPDATE rider_id=VALUES(rider_id),event_type=VALUES(event_type),reason=VALUES(reason),
    operator_type=VALUES(operator_type),operator_id=VALUES(operator_id);

INSERT INTO medicine_ai.ai_conversation
    (id,conversation_no,user_id,title,status,risk_level,model_name,last_message_time,create_time,update_time)
SELECT id,conversation_no,user_id,COALESCE(title,'新对话'),status,risk_level,model_name,last_message_time,create_time,update_time
FROM zysd.ai_conversation
ON DUPLICATE KEY UPDATE title=VALUES(title),status=VALUES(status),risk_level=VALUES(risk_level),
    model_name=VALUES(model_name),last_message_time=VALUES(last_message_time),update_time=VALUES(update_time);

INSERT INTO medicine_ai.ai_message
    (id,conversation_id,request_id,role,content,structured_content,input_tokens,output_tokens,latency_ms,
     safety_status,error_code,create_time)
SELECT id,conversation_id,COALESCE(request_id,CONCAT('MIGRATED-',id)),role,COALESCE(content,''),structured_content,
       input_tokens,output_tokens,latency_ms,safety_status,error_code,create_time
FROM zysd.ai_message
ON DUPLICATE KEY UPDATE content=VALUES(content),structured_content=VALUES(structured_content),
    input_tokens=VALUES(input_tokens),output_tokens=VALUES(output_tokens),latency_ms=VALUES(latency_ms),
    safety_status=VALUES(safety_status),error_code=VALUES(error_code);

COMMIT;

-- The target database contains a Flyway-seeded administrator. When the source
-- administrator matches it by username, MySQL executes the duplicate-key
-- update path and does not necessarily advance the AUTO_INCREMENT counter.
-- Recalculate it explicitly so the next administrator insert cannot reuse a
-- migrated primary key.
SET @next_admin_id = (SELECT COALESCE(MAX(id), 0) + 1 FROM medicine_account.admin_user);
SET @reset_admin_auto_increment = CONCAT(
    'ALTER TABLE medicine_account.admin_user AUTO_INCREMENT = ',
    @next_admin_id
);
PREPARE reset_admin_auto_increment_stmt FROM @reset_admin_auto_increment;
EXECUTE reset_admin_auto_increment_stmt;
DEALLOCATE PREPARE reset_admin_auto_increment_stmt;

-- Verification counts (compare these with the source rows relevant to each domain).
SELECT 'medicine_account.user_account' target, COUNT(*) row_count FROM medicine_account.user_account
UNION ALL SELECT 'medicine_catalog.drug_spu', COUNT(*) FROM medicine_catalog.drug_spu
UNION ALL SELECT 'medicine_inventory.inventory', COUNT(*) FROM medicine_inventory.inventory
UNION ALL SELECT 'medicine_order.orders', COUNT(*) FROM medicine_order.orders
UNION ALL SELECT 'medicine_delivery.delivery_task', COUNT(*) FROM medicine_delivery.delivery_task
UNION ALL SELECT 'medicine_ai.ai_conversation', COUNT(*) FROM medicine_ai.ai_conversation;
