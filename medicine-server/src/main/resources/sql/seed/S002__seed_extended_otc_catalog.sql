-- =====================================================================
-- S002__seed_extended_otc_catalog.sql
-- 扩展 OTC 药品目录种子数据（14 个常见 OTC 药品）
--
-- 内容：
--   1. 新增 4 个药品分类（皮肤外用一级分类；腹泻用药、维生素补充、儿童肠胃二级分类）
--   2. 新增 14 个在售药品 SPU（SEED-OTC-014 ~ SEED-OTC-027）
--   3. 每个 SPU 各 1 个 SKU（SEED-SKU-014 ~ SEED-SKU-027）
--   4. SPU 与分类的多对多关联（drug_category_relation）
--
-- 数据口径（重要）：
--   - 说明书事实（通用名、批准文号、生产企业、成分、适应症、用法用量、禁忌、
--     不良反应、注意事项、贮藏等）来自小荷 AI 医生药品说明书、丁香园用药助手、
--     生产企业官网及国家药监局公开信息，2026-09 联网核验，来源见各 SPU 注释。
--   - OTC 甲/乙类别以丁香园用药助手标注及包装 OTC 标识颜色为准。
--   - 销售价、市场价、库存、预警阈值、销量为【演示经营数据】，非真实报价。
--   - 包装主图不写入本脚本，由 scripts/seed_drug_images.py 下载后以 LONGBLOB
--     写入 drug_image 表。
--
-- 幂等：全部使用 INSERT IGNORE，可重复执行；只补充不存在的数据，不覆盖人工数据。
-- =====================================================================

SET NAMES utf8mb4;
USE `zysd`;
START TRANSACTION;

-- ---------------------------------------------------------------------
-- 1. 新增分类
-- ---------------------------------------------------------------------
-- 一级分类：皮肤外用
INSERT IGNORE INTO drug_category (parent_id, name, code, description, sort, status)
VALUES (0, '皮肤外用', 'OTC_DERMATOLOGY', '皮肤外用非处方药品（抗细菌感染、糖皮质激素等）', 80, 1);

-- 二级分类：腹泻用药（挂在“胃肠消化”下）
INSERT IGNORE INTO drug_category (parent_id, name, code, description, sort, status)
SELECT id, '腹泻用药', 'OTC_DIARRHEA', '腹泻、暑湿胃肠不适等用药', 30, 1 FROM drug_category WHERE code='OTC_DIGESTIVE';

-- 二级分类：维生素补充（挂在“维生素矿物质”下）
INSERT IGNORE INTO drug_category (parent_id, name, code, description, sort, status)
SELECT id, '维生素补充', 'OTC_VITAMIN_SUPPLEMENT', '维生素与矿物质补充制剂', 20, 1 FROM drug_category WHERE code='OTC_VITAMINS_MINERALS';

-- 二级分类：儿童肠胃（挂在“儿童用药”下）
INSERT IGNORE INTO drug_category (parent_id, name, code, description, sort, status)
SELECT id, '儿童肠胃', 'OTC_CHILD_DIGESTIVE', '儿童腹泻、消化等肠胃用药', 30, 1 FROM drug_category WHERE code='OTC_CHILDREN';

-- ---------------------------------------------------------------------
-- 2. 新增 SPU（14 个）
-- ---------------------------------------------------------------------

-- 014 连花清瘟胶囊（以岭）
-- 来源：小荷药品说明书 https://search.xiaohe.cn/drug/document?drug_id=7436607613690782527
INSERT IGNORE INTO drug_spu
(spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,special_populations,storage_condition,search_keywords,status,sort,sales_count)
VALUES
('SEED-OTC-014','连花清瘟胶囊','以岭连花清瘟胶囊','以岭','国药准字Z20040063','石家庄以岭药业股份有限公司','OTC_A','胶囊',
 JSON_ARRAY(JSON_OBJECT('name','连翘'),JSON_OBJECT('name','金银花'),JSON_OBJECT('name','炙麻黄'),JSON_OBJECT('name','炒苦杏仁'),JSON_OBJECT('name','石膏'),JSON_OBJECT('name','板蓝根'),JSON_OBJECT('name','绵马贯众'),JSON_OBJECT('name','鱼腥草'),JSON_OBJECT('name','广藿香'),JSON_OBJECT('name','大黄'),JSON_OBJECT('name','红景天'),JSON_OBJECT('name','薄荷脑'),JSON_OBJECT('name','甘草'),JSON_OBJECT('name','玉米淀粉','role','辅料')),
 '清瘟解毒，宣肺泄热。用于治疗流行性感冒属热毒袭肺证，症见：发热或高热、恶寒、肌肉酸痛、鼻塞流涕、咳嗽、头痛、咽干咽痛，舌偏红、苔黄或黄腻等。',
 '对本品及本品成分过敏者忌服。',
 '口服，一次4粒，一日3次。',
 '可见恶心、呕吐、腹痛、腹泻、腹胀、反胃，以及皮疹、瘙痒、口干、头晕等。',
 '不宜在服药期间同时服用滋补性中药；如与其他药物同时使用可能会发生药物相互作用，详情请咨询医师或药师。',
 '忌烟、酒及辛辣、生冷、油腻食物；风寒感冒者不适用；高血压、心脏病患者慎用；肝病、糖尿病、肾病等慢性病严重者应在医师指导下服用；发热体温超过38.5℃或服药3天症状无缓解应去医院就诊；运动员慎用。',
 '儿童、孕妇、哺乳期妇女、年老体弱及脾虚便溏者应在医师指导下服用。',
 '密封，置阴凉处（不超过20℃）。',
 '连花清瘟 流感 发热 高热 肌肉酸痛 鼻塞 流涕 咳嗽 头痛 咽干咽痛 以岭 感冒','ON_SALE',140,980);

-- 015 板蓝根颗粒（白云山）
-- 来源：小荷药品说明书 https://search.xiaohe.cn/drug/document?drug_id=7436606184368644927
INSERT IGNORE INTO drug_spu
(spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,special_populations,storage_condition,search_keywords,status,sort,sales_count)
VALUES
('SEED-OTC-015','板蓝根颗粒','白云山板蓝根颗粒','白云山','国药准字Z44023485','广州白云山和记黄埔中药有限公司','OTC_A','颗粒',
 JSON_ARRAY(JSON_OBJECT('name','板蓝根'),JSON_OBJECT('name','蔗糖','role','辅料'),JSON_OBJECT('name','糊精','role','辅料')),
 '清热解毒，凉血利咽。用于肺胃热盛所致的咽喉肿痛、口咽干燥；急性扁桃体炎见上述证候者。',
 '对本品所含成份过敏者禁用。',
 '开水冲服，一次5～10克（半袋至1袋），一日3～4次。',
 '尚不明确。',
 '不宜在服药期间同时服用滋补性中药；如与其他药物同时使用可能会发生药物相互作用，详情请咨询医师或药师。',
 '忌烟、酒及辛辣、鱼腥食物；糖尿病患者及高血压、心脏病、肝病、肾病等慢性病严重者应在医师指导下服用；扁桃体有化脓性炎症或发热体温超过38.5℃应去医院就诊；服药3天症状无缓解应就医。',
 '儿童、孕妇、哺乳期妇女、年老体弱、脾虚便溏者应在医师指导下服用。',
 '密封。',
 '板蓝根 清热解毒 凉血利咽 咽喉肿痛 口咽干燥 急性扁桃体炎 白云山 感冒','ON_SALE',150,1120);

-- 016 复方氨酚烷胺片（感康）
-- 来源：小荷药品说明书 https://search.xiaohe.cn/drug/document?drug_id=7436618994406220598
INSERT IGNORE INTO drug_spu
(spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,special_populations,storage_condition,search_keywords,status,sort,sales_count)
VALUES
('SEED-OTC-016','复方氨酚烷胺片','感康复方氨酚烷胺片','感康','国药准字H22026193','吉林省吴太感康药业有限公司','OTC_A','片剂',
 JSON_ARRAY(JSON_OBJECT('name','对乙酰氨基酚','amount','250mg/片'),JSON_OBJECT('name','盐酸金刚烷胺','amount','100mg/片'),JSON_OBJECT('name','人工牛黄','amount','10mg/片'),JSON_OBJECT('name','咖啡因','amount','15mg/片'),JSON_OBJECT('name','马来酸氯苯那敏','amount','2mg/片')),
 '适用于缓解普通感冒及流行性感冒引起的发热、头痛、四肢酸痛、打喷嚏、流鼻涕、鼻塞、咽喉痛等症状。',
 '严重肝肾功能不全者、活动性消化性溃疡患者禁用；孕妇及哺乳期妇女禁用；对本品成份过敏者禁用。',
 '口服，成人一次1片，一日2次。',
 '有时有轻度头晕、乏力、恶心、上腹不适、口干、食欲缺乏和皮疹等，可自行恢复；过量使用对乙酰氨基酚可引起严重肝损伤。',
 '不能同时服用与本品成份相似的其他抗感冒药；不宜与氯霉素、巴比妥类（如苯巴比妥）、苯妥英钠并用；服用本品期间不得饮酒或含有酒精的饮料。',
 '用药3～7天症状未缓解请咨询医师或药师；服药后不得驾驶机、车、船，从事高空作业、机械作业及操作精密仪器；不得超量服用。',
 '老年人应在医师指导下使用；请将本品放在儿童不能接触的地方。',
 '密闭，在阴凉干燥处保存（不超过20℃）。',
 '感康 复方氨酚烷胺 感冒 发热 头痛 四肢酸痛 打喷嚏 流鼻涕 鼻塞 咽痛 吴太','ON_SALE',160,2450);

-- 017 急支糖浆（太极）
-- 来源：小荷药品说明书 https://search.xiaohe.cn/drug/document?drug_id=7436624134500606731
--       批准文号 Z50020615、生产企业以包装实物及太极集团重庆涪陵制药厂为准
INSERT IGNORE INTO drug_spu
(spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,special_populations,storage_condition,search_keywords,status,sort,sales_count)
VALUES
('SEED-OTC-017','急支糖浆','太极急支糖浆','太极','国药准字Z50020615','太极集团重庆涪陵制药厂有限公司','OTC_A','糖浆',
 JSON_ARRAY(JSON_OBJECT('name','鱼腥草'),JSON_OBJECT('name','金荞麦'),JSON_OBJECT('name','四季青'),JSON_OBJECT('name','麻黄'),JSON_OBJECT('name','紫菀'),JSON_OBJECT('name','前胡'),JSON_OBJECT('name','枳壳'),JSON_OBJECT('name','甘草'),JSON_OBJECT('name','蔗糖','role','辅料'),JSON_OBJECT('name','苯甲酸','role','辅料'),JSON_OBJECT('name','山梨酸钾','role','辅料')),
 '清热化痰，宣肺止咳。用于外感风热所致的咳嗽，症见发热、恶寒、胸膈满闷、咳嗽咽痛；急性支气管炎、慢性支气管炎急性发作见上述证候者。',
 '对本品所含成份过敏者禁用；糖尿病患者禁服（含糖型）。',
 '口服。成人一次20～30毫升，一日3～4次；儿童一岁以内一次5毫升、一至三岁7毫升、三至七岁10毫升、七岁以上15毫升，一日3～4次。',
 '尚不明确。',
 '不宜在服药期间同时服用滋补性中药；如与其他药物同时使用可能会发生药物相互作用，详情请咨询医师或药师。',
 '忌烟、酒及辛辣、生冷、油腻食物；风寒咳嗽者不适用；高血压、心脏病患者慎用；服药3天症状无缓解，或发热体温超过38.5℃、喘促气急者应去医院就诊；运动员慎用。',
 '儿童、孕妇、哺乳期妇女、年老体弱者应在医师指导下服用。',
 '密封。',
 '急支糖浆 清热化痰 宣肺止咳 风热咳嗽 咽痛 急性支气管炎 太极 止咳','ON_SALE',170,860);

-- 018 布洛芬混悬液（美林，儿童退热）
-- 来源：西安杨森官网说明书 PDF（国药准字H20000359）、丁香园用药助手（OTC甲类）
INSERT IGNORE INTO drug_spu
(spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,special_populations,storage_condition,search_keywords,status,sort,sales_count)
VALUES
('SEED-OTC-018','布洛芬混悬液','美林布洛芬混悬液','美林','国药准字H20000359','上海强生制药有限公司','OTC_A','混悬液',
 JSON_ARRAY(JSON_OBJECT('name','布洛芬','amount','20mg/ml'),JSON_OBJECT('name','甘油','role','辅料'),JSON_OBJECT('name','蔗糖','role','辅料'),JSON_OBJECT('name','苯甲酸钠','role','辅料')),
 '用于儿童普通感冒或流行性感冒引起的发热，也用于缓解儿童轻至中度疼痛，如头痛、关节痛、偏头痛、牙痛、肌肉痛、神经痛。',
 '对布洛芬或其他非甾体抗炎药过敏者禁用；对阿司匹林过敏的哮喘患者禁用。',
 '口服，12岁以下小儿：1～3岁（体重10～15kg）一次4ml，4～6岁（16～21kg）一次5ml，7～9岁（22～27kg）一次8ml，10～12岁（28～32kg）一次10ml；若持续疼痛或发热，可间隔4～6小时重复用药1次，24小时不超过4次。',
 '少数病人可出现恶心、呕吐、胃烧灼感或轻度消化不良、胃肠道溃疡及出血、头痛、头晕、耳鸣、嗜睡、皮疹等。',
 '不能同时服用其他含有解热镇痛药的药品（如某些复方抗感冒药）；与阿司匹林、抗凝药、肝素等合用时需谨慎。',
 '本品为对症治疗药，用于止痛不得超过5天、解热不得超过3天，症状不缓解请咨询医师或药师；1岁以下儿童应在医师指导下使用。',
 '儿童必须在成人监护下使用；孕妇及哺乳期妇女用药前请咨询医师。',
 '遮光，密闭保存。',
 '美林 布洛芬 混悬液 儿童退热 退烧 发热 头痛 牙痛 感冒 强生','ON_SALE',180,1340);

-- 019 蒙脱石散（思密达）
-- 来源：小荷药品说明书 https://search.xiaohe.cn/drug/document?drug_id=7436613890873664292
INSERT IGNORE INTO drug_spu
(spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,special_populations,storage_condition,search_keywords,status,sort,sales_count)
VALUES
('SEED-OTC-019','蒙脱石散','思密达蒙脱石散','思密达','国药准字H20000690','博福-益普生（天津）制药有限公司','OTC_A','散',
 JSON_ARRAY(JSON_OBJECT('name','蒙脱石','amount','3g/袋'),JSON_OBJECT('name','一水葡萄糖','role','辅料'),JSON_OBJECT('name','糖精钠','role','辅料'),JSON_OBJECT('name','香精','role','辅料')),
 '用于成人急、慢性腹泻，儿童急性腹泻。',
 '对本品活性成份或任何辅料过敏者禁用。',
 '口服。成人每次1袋（3g），一日3次；儿童1岁以下每日1袋、分3次，1～2岁每日1～2袋、分3次，2岁以上每日2～3袋、分3次；倒入半杯温开水（约50ml）中混匀快速服完，治疗急性腹泻时首次剂量加倍。',
 '便秘（成人约7%、儿童约1%）是最常见的不良反应，如出现便秘可暂停或减量；过量服用可能导致重度便秘或胃肠结石。',
 '如需同服肠道杀菌药，请咨询医师；如与其他药物同时使用可能会发生药物相互作用，详情请咨询医师或药师。',
 '治疗急性腹泻时应注意纠正脱水；儿童急性腹泻服用本品1天后症状未改善请咨询医师或药师；过敏体质者慎用。',
 '体弱患者及儿童应根据腹泻严重程度及时口服补液或静脉补液；儿童必须在成人监护下使用。',
 '密封，在干燥处保存。',
 '思密达 蒙脱石散 腹泻 急性腹泻 慢性腹泻 止泻 儿童腹泻 益普生','ON_SALE',190,1580);

-- 020 藿香正气口服液（太极）
-- 来源：小荷药品说明书 https://search.xiaohe.cn/drug/document?drug_id=7436607874488492841
INSERT IGNORE INTO drug_spu
(spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,special_populations,storage_condition,search_keywords,status,sort,sales_count)
VALUES
('SEED-OTC-020','藿香正气口服液','太极藿香正气口服液','太极','国药准字Z50020409','太极集团重庆涪陵制药厂有限公司','OTC_A','合剂',
 JSON_ARRAY(JSON_OBJECT('name','苍术'),JSON_OBJECT('name','陈皮'),JSON_OBJECT('name','厚朴（姜制）'),JSON_OBJECT('name','白芷'),JSON_OBJECT('name','茯苓'),JSON_OBJECT('name','大腹皮'),JSON_OBJECT('name','生半夏'),JSON_OBJECT('name','甘草浸膏'),JSON_OBJECT('name','广藿香油'),JSON_OBJECT('name','紫苏叶油'),JSON_OBJECT('name','聚山梨酯80','role','辅料'),JSON_OBJECT('name','肉桂油','role','辅料')),
 '解表化湿，理气和中。用于外感风寒、内伤湿滞或夏伤暑湿所致的感冒，症见头痛昏重、胸膈痞闷、脘腹胀痛、呕吐泄泻；胃肠型感冒见上述证候者。',
 '对本品及所含成份过敏者禁用。',
 '口服，一次5～10毫升，一日2次，用时摇匀。',
 '可能引起恶心、呕吐、皮疹、瘙痒、头晕等。',
 '不宜在服药期间同时服用滋补性中药；如与其他药物同时使用可能会发生药物相互作用，详情请咨询医师或药师。',
 '忌烟、酒及辛辣、生冷、油腻食物，饮食宜清淡；本品含生半夏，应严格按用法用量服用，不宜过量或长期服用；吐泻严重者应及时就医；服药3天症状无缓解应就医。',
 '儿童、孕妇、哺乳期妇女慎用且应有医师指导；年老体弱者应在医师指导下服用。',
 '密封。',
 '藿香正气口服液 藿香正气 暑湿感冒 头痛昏重 脘腹胀痛 呕吐泄泻 胃肠型感冒 太极','ON_SALE',200,2210);

-- 021 铝碳酸镁咀嚼片（达喜）
-- 来源：达喜官网说明书（国药准字H20013410）https://www.talcid.com.cn/node/901.html
INSERT IGNORE INTO drug_spu
(spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,special_populations,storage_condition,search_keywords,status,sort,sales_count)
VALUES
('SEED-OTC-021','铝碳酸镁咀嚼片','达喜铝碳酸镁咀嚼片','达喜','国药准字H20013410','拜耳医药保健有限公司','OTC_A','片剂',
 JSON_ARRAY(JSON_OBJECT('name','铝碳酸镁','amount','0.5g/片')),
 '用于慢性胃炎，以及与胃酸有关的胃部不适症状，如胃痛、胃灼热感（烧心）、酸性嗳气、饱胀等。',
 '对本品过敏者禁用；严重肾功能不全者（肌酐清除率＜30ml/min）禁用；低磷血症者禁用。',
 '咀嚼后咽下（嚼服），餐后1～2小时、睡前或胃部不适时服用，一次1～2片，一日3次。',
 '偶见便秘、稀便、口干和食欲缺乏。',
 '服药后1～2小时内应避免服用其他药物，因铝制剂可与四环素类、喹诺酮类抗菌药、铁剂、地高辛等结合而降低吸收。',
 '本品性状发生改变时禁止使用；请放在儿童不能接触的地方。',
 '儿童用量请咨询医师或药师；孕妇及哺乳期妇女应在医师或药师指导下使用。',
 '密封保存。',
 '达喜 铝碳酸镁 咀嚼片 慢性胃炎 胃痛 烧心 胃酸 酸性嗳气 饱胀 拜耳','ON_SALE',210,1760);

-- 022 多潘立酮片（吗丁啉）
-- 来源：小荷药品说明书 https://search.xiaohe.cn/drug/document?drug_id=7436606757838906123
INSERT IGNORE INTO drug_spu
(spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,special_populations,storage_condition,search_keywords,status,sort,sales_count)
VALUES
('SEED-OTC-022','多潘立酮片','吗丁啉多潘立酮片','吗丁啉','国药准字H10910003','西安杨森制药有限公司','OTC_A','片剂',
 JSON_ARRAY(JSON_OBJECT('name','多潘立酮','amount','10mg/片'),JSON_OBJECT('name','玉米淀粉','role','辅料'),JSON_OBJECT('name','乳糖','role','辅料'),JSON_OBJECT('name','硬脂酸镁','role','辅料')),
 '用于由胃排空延缓、胃食管反流、食道炎引起的消化不良，症见上腹部胀闷感、腹胀、上腹疼痛、嗳气、肠胃胀气、恶心、呕吐、口中带有或不带有反流胃内容物的胃烧灼感。',
 '对本品成份过敏者禁用；嗜铬细胞瘤、乳癌、机械性肠梗阻、胃肠出血等患者禁用。',
 '口服，应在饭前15～30分钟服用；成人（体重≥35kg）一日3次、一次10mg，每日不得超过40mg。',
 '偶见口干、头痛、偏头痛、腹泻、皮疹、瘙痒、乳房胀痛或泌乳等。',
 '与酮康唑、红霉素等CYP3A4强效抑制剂，以及其他可能延长QT间期的药物合用时应咨询医师。',
 '本品不宜长期、大量使用；用药后如出现心悸、晕厥等症状应停药就医；药品性状发生改变时禁止使用。',
 '12岁以下或体重低于35kg的儿童不建议自行使用；孕妇慎用，哺乳期妇女使用前请咨询医师。',
 '遮光，密闭保存。',
 '吗丁啉 多潘立酮 消化不良 腹胀 嗳气 恶心 呕吐 胃动力 胃食管反流 杨森','ON_SALE',220,1290);

-- 023 莫匹罗星软膏（百多邦）
-- 来源：小荷药物知识（国药准字H10930064，中美天津史克制药有限公司）
INSERT IGNORE INTO drug_spu
(spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,special_populations,storage_condition,search_keywords,status,sort,sales_count)
VALUES
('SEED-OTC-023','莫匹罗星软膏','百多邦莫匹罗星软膏','百多邦','国药准字H10930064','中美天津史克制药有限公司','OTC_A','软膏',
 JSON_ARRAY(JSON_OBJECT('name','莫匹罗星','amount','2%（20mg/g）'),JSON_OBJECT('name','聚乙二醇','role','辅料')),
 '用于革兰阳性球菌引起的皮肤感染，如脓疱病、疖肿、毛囊炎等原发性皮肤感染，以及湿疹合并感染、不超过10cm×10cm面积的浅表性创伤合并感染等继发性皮肤感染。',
 '对莫匹罗星或其他含聚乙二醇软膏过敏者禁用；皮肤大面积破损特别是合并肾脏疾病者避免使用。',
 '外用，局部涂于患处，一日3次，5天为一疗程，必要时可重复一疗程；患处可用敷料包扎或敷盖。',
 '偶见局部烧灼感、蛰刺感及瘙痒、红斑、干燥等，一般不需停药；罕见皮疹、肿胀等过敏反应。',
 '不要与其他乳液、乳霜或软膏类产品同时混用，避免因稀释而影响疗效。',
 '本品仅供皮肤给药，请勿用于眼、鼻、口等黏膜部位，勿用于身体插管处附近皮肤；使用一疗程后症状无好转或加重应立即就医。',
 '儿童必须在成人监护下使用；孕妇及哺乳期妇女慎用。',
 '密闭，在阴凉干燥处保存。',
 '百多邦 莫匹罗星 软膏 皮肤感染 脓疱病 疖肿 毛囊炎 湿疹感染 创伤感染 史克','ON_SALE',230,940);

-- 024 丁酸氢化可的松乳膏（尤卓尔）
-- 来源：丁香园用药助手（国药准字H10940095，甲类OTC）、津药药业说明书
INSERT IGNORE INTO drug_spu
(spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,special_populations,storage_condition,search_keywords,status,sort,sales_count)
VALUES
('SEED-OTC-024','丁酸氢化可的松乳膏','尤卓尔丁酸氢化可的松乳膏','尤卓尔','国药准字H10940095','天津金耀药业有限公司','OTC_A','乳膏',
 JSON_ARRAY(JSON_OBJECT('name','丁酸氢化可的松','amount','0.1%'),JSON_OBJECT('name','甘油','role','辅料'),JSON_OBJECT('name','丙二醇','role','辅料'),JSON_OBJECT('name','凡士林','role','辅料'),JSON_OBJECT('name','十八醇','role','辅料'),JSON_OBJECT('name','液状石蜡','role','辅料')),
 '用于过敏性皮炎、脂溢性皮炎、过敏性湿疹及苔藓样瘙痒症等。',
 '感染性皮肤病患者禁用；不得用于皮肤破溃处；对本品成份过敏者禁用。',
 '局部外用，取适量涂于患处，一日2次。',
 '长期使用可致皮肤萎缩、毛细血管扩张、色素沉着以及继发感染；偶见过敏反应。',
 '如与其他药物同时使用可能会发生药物相互作用，详情请咨询医师或药师。',
 '避免接触眼睛和其他黏膜（如口、鼻等）；不宜大面积、长期使用，用药1周后症状未缓解请咨询医师；用药部位如有烧灼感、瘙痒、红肿应停药并将局部药物洗净。',
 '儿童、孕妇和哺乳期妇女应在医师指导下使用；儿童必须在成人监护下使用。',
 '避光，密闭，在阴凉处（不超过20℃）保存。',
 '尤卓尔 丁酸氢化可的松 乳膏 过敏性皮炎 脂溢性皮炎 过敏性湿疹 瘙痒 皮肤外用 激素软膏','ON_SALE',240,720);

-- 025 红霉素软膏（仁和）
-- 来源：江西仁和药业官网（国药准字H36020018）http://www.jxrenheyaoye.com/?p=6260
INSERT IGNORE INTO drug_spu
(spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,special_populations,storage_condition,search_keywords,status,sort,sales_count)
VALUES
('SEED-OTC-025','红霉素软膏','仁和红霉素软膏','仁和','国药准字H36020018','江西德成制药有限公司','OTC_A','软膏',
 JSON_ARRAY(JSON_OBJECT('name','红霉素','amount','1%（10mg/g）'),JSON_OBJECT('name','黄凡士林','role','辅料'),JSON_OBJECT('name','液状石蜡','role','辅料'),JSON_OBJECT('name','羟苯乙酯','role','辅料')),
 '用于脓疱疮等化脓性皮肤病、小面积烧伤、溃疡面的感染和寻常痤疮。',
 '对本品成份过敏者禁用。',
 '局部外用，取本品适量涂于患处，一日2次。',
 '偶见刺激症状和过敏反应。',
 '与氯霉素及林可霉素有拮抗作用，应避免合用；如与其他药物同时使用可能会发生药物相互作用，详情请咨询医师或药师。',
 '避免接触眼睛和其他黏膜（如口、鼻等）；用药部位如有烧灼感、瘙痒、红肿等情况应停药，并将局部药物洗净，必要时向医师咨询。',
 '孕妇及哺乳期妇女应在医师指导下使用；儿童必须在成人监护下使用。',
 '密闭，在阴凉（不超过20℃）干燥处保存。',
 '红霉素软膏 化脓性皮肤病 脓疱疮 小面积烧伤 溃疡面感染 寻常痤疮 皮肤外用 仁和','ON_SALE',250,3100);

-- 026 维生素C片（华南牌）
-- 来源：小荷药品说明书 https://search.xiaohe.cn/drug/document?drug_id=7436618256670171945
INSERT IGNORE INTO drug_spu
(spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,special_populations,storage_condition,search_keywords,status,sort,sales_count)
VALUES
('SEED-OTC-026','维生素C片','华南牌维生素C片','华南牌','国药准字H44020774','广东华南药业集团有限公司','OTC_B','片剂',
 JSON_ARRAY(JSON_OBJECT('name','维生素C','amount','100mg/片'),JSON_OBJECT('name','预胶化淀粉','role','辅料'),JSON_OBJECT('name','硬脂酸镁','role','辅料')),
 '用于预防坏血病，也可用于各种急慢性传染疾病及紫癜等的辅助治疗。',
 '对本品成份过敏者禁用。',
 '口服。用于补充维生素C：成人一日1片；用于治疗维生素C缺乏：成人一次1～2片、一日3次，儿童一日1～3片，至少服2周。',
 '长期服用每日2～3g可引起停药后坏血病；长期大量服用可引起尿酸盐、半胱氨酸盐或草酸盐结石；过量（每日1g以上）可引起腹泻、皮肤红而亮、头痛、尿频、恶心呕吐、胃痉挛。',
 '口服大剂量维生素C可干扰抗凝药的抗凝效果；与巴比妥或扑米酮等合用可促使维生素C排泄；水杨酸类能增加维生素C的排泄。',
 '不宜长期过量服用，否则突然停药有可能出现坏血病症状；痛风、高草酸盐尿症、尿酸盐性肾结石、葡萄糖-6-磷酸脱氢酶缺乏症等患者慎用。',
 '本品可通过胎盘并分泌入乳汁，孕妇服用过量可诱发新生儿坏血病；儿童必须在成人监护下使用。',
 '遮光，密封保存。',
 '维生素C VC 坏血病 维生素补充 紫癜 传染病辅助治疗 华南牌 100mg','ON_SALE',260,2680);

-- 027 葡萄糖酸锌口服溶液（三精）
-- 来源：小荷药品说明书 https://search.xiaohe.cn/drug/document?drug_id=7436607232076260150
--       OTC 甲类经丁香园用药助手核验
INSERT IGNORE INTO drug_spu
(spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,special_populations,storage_condition,search_keywords,status,sort,sales_count)
VALUES
('SEED-OTC-027','葡萄糖酸锌口服溶液','三精葡萄糖酸锌口服溶液','三精','国药准字H20173013','哈药集团三精制药有限公司','OTC_A','口服溶液',
 JSON_ARRAY(JSON_OBJECT('name','葡萄糖酸锌','amount','3.5mg/ml（相当于锌0.5mg/ml）'),JSON_OBJECT('name','蔗糖','role','辅料'),JSON_OBJECT('name','枸橼酸','role','辅料'),JSON_OBJECT('name','山梨酸钾','role','辅料'),JSON_OBJECT('name','香精','role','辅料')),
 '用于治疗缺锌引起的营养不良、厌食症、异食癖、口腔溃疡、痤疮、儿童生长发育迟缓等。',
 '对本品成份过敏者禁用。',
 '口服。12岁以上儿童及成人一次20ml、一日2次；12岁以下儿童一日用量：1～3岁（10～15kg）10～15ml，4～6岁（16～21kg）15～20ml，7～9岁（22～27kg）20～25ml，10～12岁（28～32kg）25～30ml，可分次服用。',
 '有轻度恶心、呕吐、便秘等消化道反应。',
 '勿与牛奶同服；勿与铝盐、钙盐、碳酸盐、鞣酸等同时使用；可降低青霉胺、四环素类药品的作用。',
 '宜餐后服用以减少胃肠道刺激；应在确诊为缺锌症时使用，如需长期服用必须在医师指导下使用；过敏体质者慎用。',
 '儿童必须在成人监护下使用；请放在儿童不能接触的地方。',
 '遮光，密封保存。',
 '葡萄糖酸锌 补锌 缺锌 厌食 异食癖 口腔溃疡 痤疮 儿童生长发育迟缓 三精 蓝瓶','ON_SALE',270,1050);

-- ---------------------------------------------------------------------
-- 3. SKU：销售价、市场价、库存与销量为演示数据
-- ---------------------------------------------------------------------
INSERT IGNORE INTO drug_sku
(spu_id,sku_code,barcode,specification,package_unit,sale_price,market_price,stock_quantity,locked_quantity,warning_threshold,min_purchase_quantity,max_purchase_quantity,status,sort,sales_count)
SELECT id,'SEED-SKU-014',NULL,'0.35g×24粒','盒',15.80,18.00,140,0,20,1,5,1,140,980 FROM drug_spu WHERE spu_code='SEED-OTC-014'
UNION ALL SELECT id,'SEED-SKU-015',NULL,'10g×20袋','袋',19.80,24.00,130,0,15,1,5,1,150,1120 FROM drug_spu WHERE spu_code='SEED-OTC-015'
UNION ALL SELECT id,'SEED-SKU-016',NULL,'12片','盒',16.80,20.00,160,0,20,1,8,1,160,2450 FROM drug_spu WHERE spu_code='SEED-OTC-016'
UNION ALL SELECT id,'SEED-SKU-017',NULL,'180ml','瓶',13.80,16.00,110,0,15,1,3,1,170,860 FROM drug_spu WHERE spu_code='SEED-OTC-017'
UNION ALL SELECT id,'SEED-SKU-018',NULL,'30ml:0.6g','瓶',21.80,26.00,95,0,12,1,3,1,180,1340 FROM drug_spu WHERE spu_code='SEED-OTC-018'
UNION ALL SELECT id,'SEED-SKU-019',NULL,'3g×10袋','盒',25.80,30.00,120,0,15,1,5,1,190,1580 FROM drug_spu WHERE spu_code='SEED-OTC-019'
UNION ALL SELECT id,'SEED-SKU-020',NULL,'10ml×6支','盒',12.80,15.00,150,0,20,1,5,1,200,2210 FROM drug_spu WHERE spu_code='SEED-OTC-020'
UNION ALL SELECT id,'SEED-SKU-021',NULL,'0.5g×30片','盒',27.80,32.00,125,0,15,1,8,1,210,1760 FROM drug_spu WHERE spu_code='SEED-OTC-021'
UNION ALL SELECT id,'SEED-SKU-022',NULL,'10mg×30片','盒',24.80,29.00,105,0,12,1,3,1,220,1290 FROM drug_spu WHERE spu_code='SEED-OTC-022'
UNION ALL SELECT id,'SEED-SKU-023',NULL,'2%×5g','支',18.80,22.00,140,0,15,1,5,1,230,940 FROM drug_spu WHERE spu_code='SEED-OTC-023'
UNION ALL SELECT id,'SEED-SKU-024',NULL,'0.1%×15g','支',15.80,19.00,98,0,12,1,5,1,240,720 FROM drug_spu WHERE spu_code='SEED-OTC-024'
UNION ALL SELECT id,'SEED-SKU-025',NULL,'1%×15g','支',4.80,6.00,200,0,20,1,5,1,250,3100 FROM drug_spu WHERE spu_code='SEED-OTC-025'
UNION ALL SELECT id,'SEED-SKU-026',NULL,'100mg×100片','瓶',6.80,9.00,180,0,20,1,8,1,260,2680 FROM drug_spu WHERE spu_code='SEED-OTC-026'
UNION ALL SELECT id,'SEED-SKU-027',NULL,'10ml:35mg×12支','盒',22.80,27.00,88,0,12,1,5,1,270,1050 FROM drug_spu WHERE spu_code='SEED-OTC-027';

-- ---------------------------------------------------------------------
-- 4. SPU-分类关联
-- ---------------------------------------------------------------------
INSERT IGNORE INTO drug_category_relation (spu_id,category_id)
SELECT s.id,c.id FROM drug_spu s JOIN drug_category c ON c.code='OTC_COLD'
WHERE s.spu_code IN ('SEED-OTC-014','SEED-OTC-015','SEED-OTC-016');
INSERT IGNORE INTO drug_category_relation (spu_id,category_id)
SELECT s.id,c.id FROM drug_spu s JOIN drug_category c ON c.code='OTC_COUGH'
WHERE s.spu_code='SEED-OTC-017';
INSERT IGNORE INTO drug_category_relation (spu_id,category_id)
SELECT s.id,c.id FROM drug_spu s JOIN drug_category c ON c.code='OTC_CHILD_COLD'
WHERE s.spu_code='SEED-OTC-018';
INSERT IGNORE INTO drug_category_relation (spu_id,category_id)
SELECT s.id,c.id FROM drug_spu s JOIN drug_category c ON c.code='OTC_DIARRHEA'
WHERE s.spu_code IN ('SEED-OTC-019','SEED-OTC-020');
INSERT IGNORE INTO drug_category_relation (spu_id,category_id)
SELECT s.id,c.id FROM drug_spu s JOIN drug_category c ON c.code='OTC_STOMACH'
WHERE s.spu_code='SEED-OTC-021';
INSERT IGNORE INTO drug_category_relation (spu_id,category_id)
SELECT s.id,c.id FROM drug_spu s JOIN drug_category c ON c.code='OTC_INDIGESTION'
WHERE s.spu_code='SEED-OTC-022';
INSERT IGNORE INTO drug_category_relation (spu_id,category_id)
SELECT s.id,c.id FROM drug_spu s JOIN drug_category c ON c.code='OTC_DERMATOLOGY'
WHERE s.spu_code IN ('SEED-OTC-023','SEED-OTC-024','SEED-OTC-025');
INSERT IGNORE INTO drug_category_relation (spu_id,category_id)
SELECT s.id,c.id FROM drug_spu s JOIN drug_category c ON c.code='OTC_VITAMIN_SUPPLEMENT'
WHERE s.spu_code IN ('SEED-OTC-026','SEED-OTC-027');
-- 板蓝根颗粒同时归入咽喉口腔
INSERT IGNORE INTO drug_category_relation (spu_id,category_id)
SELECT s.id,c.id FROM drug_spu s JOIN drug_category c ON c.code='OTC_THROAT_ORAL'
WHERE s.spu_code='SEED-OTC-015';
-- 蒙脱石散同时归入儿童肠胃
INSERT IGNORE INTO drug_category_relation (spu_id,category_id)
SELECT s.id,c.id FROM drug_spu s JOIN drug_category c ON c.code='OTC_CHILD_DIGESTIVE'
WHERE s.spu_code='SEED-OTC-019';

COMMIT;
