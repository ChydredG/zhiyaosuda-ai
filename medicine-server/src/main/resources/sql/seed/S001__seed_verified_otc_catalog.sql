-- 智药速达首批可核验 OTC 演示目录。
-- 执行日期：2026-09-02。脚本可重复执行，只补充不存在的数据，不删除或覆盖人工数据。
-- 药品说明、批准文号和规格来自生产企业公开说明书、国家药品数据查询结果或正规药品展示页。
-- 销售价、库存和销量是本项目演示经营数据，不代表生产企业指导价、实时市场价或真实库存。

SET NAMES utf8mb4;
USE `zysd`;
START TRANSACTION;

-- 一级分类
INSERT IGNORE INTO drug_category (parent_id, name, code, description, sort, status) VALUES
(0, '感冒呼吸', 'OTC_RESPIRATORY', '普通感冒及呼吸道常见症状用药', 10, 1),
(0, '胃肠消化', 'OTC_DIGESTIVE', '胃部不适和消化不良用药', 20, 1),
(0, '解热镇痛', 'OTC_PAIN_RELIEF', '发热及轻中度疼痛用药', 30, 1),
(0, '过敏用药', 'OTC_ALLERGY', '过敏性鼻炎、荨麻疹等症状用药', 40, 1),
(0, '咽喉口腔', 'OTC_THROAT_ORAL', '咽喉肿痛、声音嘶哑及口腔不适用药', 50, 1),
(0, '儿童用药', 'OTC_CHILDREN', '儿童适用的非处方药', 60, 1),
(0, '维生素矿物质', 'OTC_VITAMINS_MINERALS', '维生素及矿物质补充类药品', 70, 1);

-- 二级分类
INSERT IGNORE INTO drug_category (parent_id, name, code, description, sort, status)
SELECT id, '感冒用药', 'OTC_COLD', '缓解普通感冒相关症状', 10, 1 FROM drug_category WHERE code='OTC_RESPIRATORY';
INSERT IGNORE INTO drug_category (parent_id, name, code, description, sort, status)
SELECT id, '止咳化痰', 'OTC_COUGH', '咳嗽及咳痰症状用药', 20, 1 FROM drug_category WHERE code='OTC_RESPIRATORY';
INSERT IGNORE INTO drug_category (parent_id, name, code, description, sort, status)
SELECT id, '胃痛胃胀', 'OTC_STOMACH', '胃痛、胃胀及慢性胃炎相关症状用药', 10, 1 FROM drug_category WHERE code='OTC_DIGESTIVE';
INSERT IGNORE INTO drug_category (parent_id, name, code, description, sort, status)
SELECT id, '消化不良', 'OTC_INDIGESTION', '食积及消化不良用药', 20, 1 FROM drug_category WHERE code='OTC_DIGESTIVE';
INSERT IGNORE INTO drug_category (parent_id, name, code, description, sort, status)
SELECT id, '儿童感冒', 'OTC_CHILD_COLD', '儿童普通感冒症状用药', 10, 1 FROM drug_category WHERE code='OTC_CHILDREN';
INSERT IGNORE INTO drug_category (parent_id, name, code, description, sort, status)
SELECT id, '儿童咳嗽咽喉', 'OTC_CHILD_RESPIRATORY', '儿童咳嗽和咽喉症状用药', 20, 1 FROM drug_category WHERE code='OTC_CHILDREN';
INSERT IGNORE INTO drug_category (parent_id, name, code, description, sort, status)
SELECT id, '补钙', 'OTC_CALCIUM', '钙和维生素D补充药品', 10, 1 FROM drug_category WHERE code='OTC_VITAMINS_MINERALS';

-- 001 感冒灵颗粒：https://www.999.com.cn/ProductIntro3/2023-12-15/496257.html
INSERT IGNORE INTO drug_spu
(spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,special_populations,storage_condition,search_keywords,status,sort,sales_count)
VALUES
('SEED-OTC-001','感冒灵颗粒','999感冒灵颗粒','999','国药准字Z44021940','华润三九（枣庄）药业有限公司','OTC_A','颗粒',
 JSON_ARRAY(JSON_OBJECT('name','三叉苦、金盏银盘、野菊花、岗梅','amount','中药提取物'),JSON_OBJECT('name','对乙酰氨基酚','amount','0.2g/袋'),JSON_OBJECT('name','咖啡因','amount','4mg/袋'),JSON_OBJECT('name','马来酸氯苯那敏','amount','4mg/袋')),
 '解热镇痛。用于感冒引起的头痛、发热、鼻塞、流涕、咽痛。','严重肝肾功能不全者禁用；对本品所含成份过敏者禁用。','开水冲服，一次10克，一日3次。','可见困倦、嗜睡、口渴、虚弱感等，具体以药品说明书为准。','不应与成份相似的其他抗感冒药同时服用；使用其他药品前请咨询医师或药师。','用药期间不得饮酒或驾驶车辆；症状持续不缓解应及时就医。','儿童、孕妇、哺乳期妇女及老年患者应在医师或药师指导下使用。','密封保存。','999 感冒 发热 头痛 鼻塞 流涕 咽痛 对乙酰氨基酚','ON_SALE',10,2860);

-- 002 小儿氨酚黄那敏颗粒：https://www.999.com.cn/ProductIntro5/2023-12-15/497541.html
INSERT IGNORE INTO drug_spu
(spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,special_populations,storage_condition,search_keywords,status,sort,sales_count)
VALUES
('SEED-OTC-002','小儿氨酚黄那敏颗粒','999小儿氨酚黄那敏颗粒','999','国药准字H42022510','华润三九（黄石）药业有限公司','OTC_A','颗粒',
 JSON_ARRAY(JSON_OBJECT('name','对乙酰氨基酚','amount','125mg/袋'),JSON_OBJECT('name','马来酸氯苯那敏','amount','0.5mg/袋'),JSON_OBJECT('name','人工牛黄','amount','5mg/袋')),
 '缓解儿童普通感冒及流行性感冒引起的发热、头痛、四肢酸痛、喷嚏、流涕、鼻塞和咽痛。','严重肝肾功能不全者禁用；对本品成份过敏者禁用。','温水冲服，按年龄和体重使用说明书剂量，一日3次。','有时有轻度头晕、乏力、恶心、上腹不适、口干、食欲缺乏和皮疹。','不宜与其他解热镇痛药、氯霉素或巴比妥类药物合用。','不得与含相同或相似成份的感冒药同服；服用期间不得饮酒。','不建议自行给2岁以下婴幼儿使用；儿童必须在成人监护下使用。','密封，在阴凉干燥处保存（不超过20℃）。','儿童感冒 发热 鼻塞 流鼻涕 打喷嚏 咽痛 小儿','ON_SALE',20,1910);

-- 003 小儿咳喘灵颗粒：https://www.999.com.cn/ProductIntro5/2023-12-15/497550.html
INSERT IGNORE INTO drug_spu
(spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,special_populations,storage_condition,search_keywords,status,sort,sales_count)
VALUES
('SEED-OTC-003','小儿咳喘灵颗粒','999小儿咳喘灵颗粒','999','国药准字Z20043002','华润三九（黄石）药业有限公司','OTC_A','颗粒',
 JSON_ARRAY(JSON_OBJECT('name','麻黄','amount',''),JSON_OBJECT('name','金银花','amount',''),JSON_OBJECT('name','苦杏仁','amount',''),JSON_OBJECT('name','板蓝根','amount',''),JSON_OBJECT('name','石膏','amount',''),JSON_OBJECT('name','甘草','amount',''),JSON_OBJECT('name','瓜蒌','amount','')),
 '宣肺、清热，止咳、祛痰。用于上呼吸道感染引起的咳嗽。','尚不明确；对本品及所含成份过敏者禁用。','开水冲服，2岁以内一次1克，3至4岁一次1.5克，5至7岁一次2克，一日3～4次。','尚不明确。','如与其他药物同时使用可能发生相互作用，请咨询医师或药师。','高热痰多、气促鼻煽、久咳不愈或服药3天无缓解时应就医；运动员慎用。','婴儿、糖尿病患儿及患高血压或心脏病的儿童应在医师指导下使用。','密封保存。','儿童咳嗽 止咳 祛痰 上呼吸道感染 小儿','ON_SALE',30,1280);

-- 004 小儿咽扁颗粒：https://www.999.com.cn/ProductIntro5/2023-12-15/497547.html
INSERT IGNORE INTO drug_spu
(spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,special_populations,storage_condition,search_keywords,status,sort,sales_count)
VALUES
('SEED-OTC-004','小儿咽扁颗粒','999小儿咽扁颗粒','999','国药准字Z42021105','华润三九（黄石）药业有限公司','OTC_A','颗粒',
 JSON_ARRAY(JSON_OBJECT('name','金银花','amount',''),JSON_OBJECT('name','射干','amount',''),JSON_OBJECT('name','金果榄','amount',''),JSON_OBJECT('name','桔梗','amount',''),JSON_OBJECT('name','玄参','amount',''),JSON_OBJECT('name','麦冬','amount',''),JSON_OBJECT('name','人工牛黄','amount',''),JSON_OBJECT('name','冰片','amount','')),
 '清热利咽，解毒止痛。用于儿童咽喉肿痛、咳嗽痰盛、口舌糜烂，以及符合证候的急性咽炎和急性扁桃体炎。','糖尿病患儿禁服；对本品及所含成份过敏者禁用。','开水冲服：1至2岁一次4克、一日2次；3至5岁一次4克、一日3次；6至14岁一次8克、一日2～3次。','可见腹泻、恶心、呕吐、腹痛、皮疹、瘙痒、红斑、潮红、食欲减退和水肿等。','如与其他药物同时使用可能发生相互作用，请咨询医师或药师。','急性喉炎、扁桃体化脓、高热或服药3天无缓解时应及时就医。','婴儿及患慢性病儿童应在医师指导下服用，儿童必须在成人监护下使用。','密封保存。','儿童咽痛 咽喉肿痛 咳嗽 急性咽炎 扁桃体炎 小儿','ON_SALE',40,960);

-- 005 气滞胃痛颗粒：https://www.999.com.cn/wcxh/2023-12-12/494360.html
INSERT IGNORE INTO drug_spu
(spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,special_populations,storage_condition,search_keywords,status,sort,sales_count)
VALUES
('SEED-OTC-005','气滞胃痛颗粒','999气滞胃痛颗粒','999','国药准字Z21021522','辽宁华润本溪三药有限公司','OTC_A','颗粒',
 JSON_ARRAY(JSON_OBJECT('name','柴胡','amount',''),JSON_OBJECT('name','延胡索（炙）','amount',''),JSON_OBJECT('name','枳壳','amount',''),JSON_OBJECT('name','香附（炙）','amount',''),JSON_OBJECT('name','白芍','amount',''),JSON_OBJECT('name','炙甘草','amount','')),
 '舒肝理气，和胃止痛。用于肝郁气滞、胸痞胀满、胃脘疼痛。','有糖型不适合糖尿病患者；对本品成份过敏者禁用。','开水冲服，有糖型一次5克，无糖型一次2.5克，一日3次。','尚不明确。','如与其他药物同时使用可能发生相互作用，请咨询医师或药师。','忌气怒和辛辣食物；重度胃痛或服药3天无改善应就医。','孕妇慎用；儿童及年老体弱者应在医师指导下服用。','密封、防潮。','胃痛 胃胀 胸痞胀满 肝郁气滞 和胃','ON_SALE',50,1410);

-- 006 养胃舒颗粒：https://www.999.com.cn/wcxh/2023-12-12/494326.html
INSERT IGNORE INTO drug_spu
(spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,special_populations,storage_condition,search_keywords,status,sort,sales_count)
VALUES
('SEED-OTC-006','养胃舒颗粒','三九胃泰养胃舒颗粒','999','国药准字Z34020289','合肥华润神鹿药业有限公司','OTC_A','颗粒',
 JSON_ARRAY(JSON_OBJECT('name','党参','amount',''),JSON_OBJECT('name','陈皮','amount',''),JSON_OBJECT('name','黄精（蒸）','amount',''),JSON_OBJECT('name','山药','amount',''),JSON_OBJECT('name','玄参','amount',''),JSON_OBJECT('name','乌梅','amount',''),JSON_OBJECT('name','山楂（炒）','amount',''),JSON_OBJECT('name','北沙参','amount',''),JSON_OBJECT('name','干姜','amount',''),JSON_OBJECT('name','菟丝子','amount',''),JSON_OBJECT('name','白术（炒）','amount','')),
 '滋阴养胃。用于慢性胃炎、胃脘灼热和隐隐作痛。','对本品及所含成份过敏者禁用。','开水冲服，一次1～2袋，一日2次。','尚不明确。','如与其他药物同时使用可能发生相互作用，请咨询医师或药师。','服药期间注意饮食清淡；症状持续或加重应及时就医。','孕妇、哺乳期妇女、儿童和老年患者应在医师或药师指导下使用。','密封保存。','慢性胃炎 胃痛 胃脘灼热 养胃 滋阴','ON_SALE',60,1180);

-- 007 健胃消食片：https://www.yixinchina.com/product-jwxs.html
INSERT IGNORE INTO drug_spu
(spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,special_populations,storage_condition,search_keywords,status,sort,sales_count)
VALUES
('SEED-OTC-007','健胃消食片','江中健胃消食片（成人）','江中','国药准字Z20013220','江中药业股份有限公司','OTC_A','片剂',
 JSON_ARRAY(JSON_OBJECT('name','太子参','amount',''),JSON_OBJECT('name','陈皮','amount',''),JSON_OBJECT('name','山药','amount',''),JSON_OBJECT('name','炒麦芽','amount',''),JSON_OBJECT('name','山楂','amount','')),
 '健胃消食。用于脾胃虚弱所致的食积、不思饮食、嗳腐酸臭、脘腹胀满及消化不良。','对本品及所含成份过敏者禁用。','口服，可咀嚼，一次3片，一日3次。','尚不明确。','如与其他药物同时使用可能发生相互作用，请咨询医师或药师。','饮食宜清淡；服药3天症状无缓解应就医。','儿童、孕妇、哺乳期妇女及年老体弱者应在医师指导下使用。','密封保存。','消化不良 食积 胃胀 食欲不振 健胃 江中','ON_SALE',70,2350);

-- 008 复方草珊瑚含片：https://pharm.ncmi.cn/zysjk/ypgcyp/202312/t20231205_408932.html
INSERT IGNORE INTO drug_spu
(spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,special_populations,storage_condition,search_keywords,status,sort,sales_count)
VALUES
('SEED-OTC-008','复方草珊瑚含片','江中复方草珊瑚含片','江中','国药准字Z36021460','江中药业股份有限公司','OTC_B','片剂',
 JSON_ARRAY(JSON_OBJECT('name','肿节风浸膏','amount',''),JSON_OBJECT('name','薄荷脑','amount',''),JSON_OBJECT('name','薄荷素油','amount','')),
 '疏风清热，消肿止痛，清利咽喉。用于外感风热所致的咽喉肿痛、声哑失音及急性咽喉炎。','对本品及所含成份过敏者禁用。','含服，一次2片（小片），每隔2小时一次，一日6次。','尚不明确。','如与其他药物同时使用可能发生相互作用，请咨询医师或药师。','忌烟酒及辛辣、鱼腥食物；服药3天无缓解应就医。','儿童应在成人监护和医师指导下使用。','密封保存。','咽喉肿痛 声音嘶哑 咽喉炎 含片 草珊瑚 江中','ON_SALE',80,1760);

-- 009 西瓜霜润喉片：https://www.sanjin.com.cn/site1/products/cpylb/index.shtml
INSERT IGNORE INTO drug_spu
(spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,special_populations,storage_condition,search_keywords,status,sort,sales_count)
VALUES
('SEED-OTC-009','西瓜霜润喉片','三金西瓜霜润喉片','三金','国药准字Z45021646','桂林三金药业股份有限公司','OTC_B','片剂',
 JSON_ARRAY(JSON_OBJECT('name','西瓜霜','amount',''),JSON_OBJECT('name','冰片','amount',''),JSON_OBJECT('name','薄荷素油','amount',''),JSON_OBJECT('name','薄荷脑','amount','')),
 '清音利咽，消肿止痛。用于咽喉肿痛、声音嘶哑、口舌生疮、扁桃体炎和口腔溃疡。','对本品及所含成份过敏者禁用。','含服，按包装说明书规定剂量使用。','尚不明确。','如与其他药物同时使用可能发生相互作用，请咨询医师或药师。','忌烟酒及辛辣、鱼腥食物；服药3天无缓解应就医。','儿童应在成人监护和医师指导下使用。','密封、避光。','咽喉肿痛 声音嘶哑 口腔溃疡 扁桃体炎 润喉 三金','ON_SALE',90,2030);

-- 010 布洛芬缓释胶囊：北京市药监局非处方药说明书范本
-- https://yjj.beijing.gov.cn/eportal/fileDir/yjj/publish/main/33/20141028164058513156973/fujian.pdf
INSERT IGNORE INTO drug_spu
(spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,special_populations,storage_condition,search_keywords,status,sort,sales_count)
VALUES
('SEED-OTC-010','布洛芬缓释胶囊','芬必得布洛芬缓释胶囊','芬必得','国药准字H20013062','中美天津史克制药有限公司','OTC_A','胶囊',
 JSON_ARRAY(JSON_OBJECT('name','布洛芬','amount','0.4g/粒')),
 '缓解牙痛、头痛、原发性痛经、肩痛、肌痛、运动损伤疼痛和关节肿痛，以及普通感冒或流感引起的发热。','对布洛芬、阿司匹林或其他非甾体抗炎药过敏者禁用；活动期消化道溃疡患者禁用。','口服，成人及12岁以上儿童一次1粒，每日2次（早晚各一次）。','可见胃肠不适、恶心、腹痛、头晕、耳鸣、皮疹等，严重反应应立即就医。','与其他非甾体抗炎药、抗凝药等合用前应咨询医师或药师。','用于退热不超过3天、止痛不超过5天；不得超量服用。','孕妇、哺乳期妇女、老年人及12岁以下儿童使用前应咨询医师。','密封，在阴凉干燥处保存。','布洛芬 芬必得 发热 退烧 头痛 牙痛 痛经 关节痛 缓释','ON_SALE',100,3180);

-- 011 氯雷他定片：https://www.xian-janssen.com.cn/sites/default/files/PDF/9_xi_si_min_ni_yin_zhi_ban_shuo_ming_shu_-lotatadine_tablets-chp2020_update__0.pdf
INSERT IGNORE INTO drug_spu
(spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,special_populations,storage_condition,search_keywords,status,sort,sales_count)
VALUES
('SEED-OTC-011','氯雷他定片','开瑞坦氯雷他定片','开瑞坦','国药准字H10970410','拜耳医药保健有限公司启东分公司','OTC_A','片剂',
 JSON_ARRAY(JSON_OBJECT('name','氯雷他定','amount','10mg/片')),
 '缓解过敏性鼻炎有关的喷嚏、流涕、鼻痒、鼻塞和眼部瘙痒，也用于缓解慢性荨麻疹及其他过敏性皮肤病症状。','对氯雷他定或本品其他成份过敏者禁用。','成人及12岁以上儿童一日1次，一次1片（10毫克）；儿童按说明书体重剂量使用。','常见乏力、头痛、嗜睡、口干和胃肠不适等。','与酮康唑、红霉素、西咪替丁及影响肝脏代谢的药物合用前应咨询医师。','肝功能不全者应在医师指导下使用；服药后出现过敏反应应立即停药就医。','孕妇、哺乳期妇女及儿童应在医师指导下使用。','遮光、密封保存。','氯雷他定 开瑞坦 过敏性鼻炎 鼻痒 喷嚏 流涕 荨麻疹 过敏','ON_SALE',110,2240);

-- 012 碳酸钙D3片（Ⅰ）：https://www.yaopinnet.com/H/H29/H10950029.htm
INSERT IGNORE INTO drug_spu
(spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,special_populations,storage_condition,search_keywords,status,sort,sales_count)
VALUES
('SEED-OTC-012','碳酸钙D3片（Ⅰ）','钙尔奇碳酸钙D3片','钙尔奇','国药准字H10950029','赫力昂（苏州）制药有限公司','OTC_B','片剂',
 JSON_ARRAY(JSON_OBJECT('name','钙','amount','600mg/片'),JSON_OBJECT('name','维生素D3','amount','125IU/片')),
 '用于妊娠和哺乳期妇女、更年期妇女、老年人等的钙补充，并帮助防治骨质疏松症。','高钙血症、高尿酸血症患者禁用；对本品成份过敏者禁用。','口服，一次1片，一日1～2次，具体按说明书或医师建议使用。','可见嗳气、便秘；过量服用可能发生高钙血症。','不宜与洋地黄类药物合用；与其他药物合用时注意间隔并咨询医师或药师。','肾功能不全或肾结石患者慎用，不得长期超量服用。','孕妇、哺乳期妇女和老年人可按说明书补充，儿童使用成人规格前应咨询医师。','密闭，室温干燥处保存。','钙尔奇 补钙 维生素D3 骨质疏松 钙片 中老年','ON_SALE',120,1690);

-- 013 金嗓子喉片：https://m.yaofangwang.com/medicine/584085/31501604.html
INSERT IGNORE INTO drug_spu
(spu_code,generic_name,trade_name,brand_name,approval_number,manufacturer,otc_type,dosage_form,active_ingredients,indications,contraindications,dosage,adverse_reactions,interactions,precautions,special_populations,storage_condition,search_keywords,status,sort,sales_count)
VALUES
('SEED-OTC-013','金嗓子喉片','金嗓子喉片','金嗓子','国药准字B20020993','广西金嗓子有限责任公司','OTC_B','片剂',
 JSON_ARRAY(JSON_OBJECT('name','薄荷脑','amount',''),JSON_OBJECT('name','金银花','amount',''),JSON_OBJECT('name','罗汉果','amount',''),JSON_OBJECT('name','青果','amount',''),JSON_OBJECT('name','桉油','amount',''),JSON_OBJECT('name','石斛','amount','')),
 '疏风清热，解毒利咽，芳香辟秽。用于改善急性咽炎所致的咽喉肿痛、干燥灼热和声音嘶哑。','对本品及所含成份过敏者禁用。','含服，一次1片，一日6次。','尚不明确。','如与其他药物同时使用可能发生相互作用，请咨询医师或药师。','忌烟酒及辛辣、鱼腥食物；症状持续不缓解或加重时应及时就医。','儿童、孕妇及哺乳期妇女使用前应咨询医师或药师。','密封保存。','金嗓子 咽喉肿痛 咽干 声音嘶哑 急性咽炎 含片','ON_SALE',130,1880);

-- SKU：价格、库存与销量为演示数据。
INSERT IGNORE INTO drug_sku
(spu_id,sku_code,barcode,specification,package_unit,sale_price,market_price,stock_quantity,locked_quantity,warning_threshold,min_purchase_quantity,max_purchase_quantity,status,sort,sales_count)
SELECT id,'SEED-SKU-001',NULL,'10g×9袋','盒',15.80,18.00,160,0,20,1,5,1,10,1860 FROM drug_spu WHERE spu_code='SEED-OTC-001'
UNION ALL SELECT id,'SEED-SKU-002A',NULL,'6g×10袋','盒',12.80,15.00,120,0,15,1,5,1,10,860 FROM drug_spu WHERE spu_code='SEED-OTC-002'
UNION ALL SELECT id,'SEED-SKU-002B',NULL,'6g×18袋','盒',20.80,24.00,90,0,12,1,5,1,20,610 FROM drug_spu WHERE spu_code='SEED-OTC-002'
UNION ALL SELECT id,'SEED-SKU-002C',NULL,'6g×20袋','盒',22.80,26.00,75,0,10,1,5,1,30,440 FROM drug_spu WHERE spu_code='SEED-OTC-002'
UNION ALL SELECT id,'SEED-SKU-003',NULL,'2g×10袋','盒',18.80,22.00,105,0,15,1,5,1,10,1280 FROM drug_spu WHERE spu_code='SEED-OTC-003'
UNION ALL SELECT id,'SEED-SKU-004',NULL,'8g×10袋','盒',16.80,20.00,88,0,12,1,5,1,10,960 FROM drug_spu WHERE spu_code='SEED-OTC-004'
UNION ALL SELECT id,'SEED-SKU-005A',NULL,'5g×12袋（有糖型）','盒',24.80,29.00,115,0,15,1,5,1,10,980 FROM drug_spu WHERE spu_code='SEED-OTC-005'
UNION ALL SELECT id,'SEED-SKU-005B',NULL,'2.5g×12袋（无糖型）','盒',27.80,32.00,72,0,10,1,5,1,20,430 FROM drug_spu WHERE spu_code='SEED-OTC-005'
UNION ALL SELECT id,'SEED-SKU-006A',NULL,'10g×6袋','盒',28.80,33.00,96,0,12,1,5,1,10,720 FROM drug_spu WHERE spu_code='SEED-OTC-006'
UNION ALL SELECT id,'SEED-SKU-006B',NULL,'10g×10袋','盒',42.80,49.00,62,0,10,1,5,1,20,460 FROM drug_spu WHERE spu_code='SEED-OTC-006'
UNION ALL SELECT id,'SEED-SKU-007',NULL,'0.8g×32片','盒',10.80,13.00,180,0,20,1,8,1,10,2350 FROM drug_spu WHERE spu_code='SEED-OTC-007'
UNION ALL SELECT id,'SEED-SKU-008A',NULL,'0.44g×48片','盒',9.80,12.00,150,0,20,1,8,1,10,1260 FROM drug_spu WHERE spu_code='SEED-OTC-008'
UNION ALL SELECT id,'SEED-SKU-008B',NULL,'1g×24片','盒',11.80,14.00,85,0,12,1,8,1,20,500 FROM drug_spu WHERE spu_code='SEED-OTC-008'
UNION ALL SELECT id,'SEED-SKU-009',NULL,'0.6g×36片','盒',8.80,10.00,170,0,20,1,8,1,10,2030 FROM drug_spu WHERE spu_code='SEED-OTC-009'
UNION ALL SELECT id,'SEED-SKU-010',NULL,'0.4g×12粒×2板','盒',28.80,32.00,145,0,20,1,3,1,10,3180 FROM drug_spu WHERE spu_code='SEED-OTC-010'
UNION ALL SELECT id,'SEED-SKU-011A',NULL,'10mg×6片','盒',22.80,26.00,128,0,15,1,3,1,10,1420 FROM drug_spu WHERE spu_code='SEED-OTC-011'
UNION ALL SELECT id,'SEED-SKU-011B',NULL,'10mg×12片','盒',38.80,45.00,82,0,12,1,3,1,20,820 FROM drug_spu WHERE spu_code='SEED-OTC-011'
UNION ALL SELECT id,'SEED-SKU-012',NULL,'600mg钙/125IU维生素D3×30片','瓶',58.80,68.00,76,0,10,1,3,1,10,1690 FROM drug_spu WHERE spu_code='SEED-OTC-012'
UNION ALL SELECT id,'SEED-SKU-013',NULL,'2g×6片×2板','盒',12.80,15.00,132,0,15,1,8,1,10,1880 FROM drug_spu WHERE spu_code='SEED-OTC-013';

-- 多分类关联。
INSERT IGNORE INTO drug_category_relation (spu_id,category_id)
SELECT s.id,c.id FROM drug_spu s JOIN drug_category c ON c.code='OTC_COLD' WHERE s.spu_code IN ('SEED-OTC-001','SEED-OTC-002','SEED-OTC-010');
INSERT IGNORE INTO drug_category_relation (spu_id,category_id)
SELECT s.id,c.id FROM drug_spu s JOIN drug_category c ON c.code='OTC_COUGH' WHERE s.spu_code='SEED-OTC-003';
INSERT IGNORE INTO drug_category_relation (spu_id,category_id)
SELECT s.id,c.id FROM drug_spu s JOIN drug_category c ON c.code='OTC_CHILD_COLD' WHERE s.spu_code='SEED-OTC-002';
INSERT IGNORE INTO drug_category_relation (spu_id,category_id)
SELECT s.id,c.id FROM drug_spu s JOIN drug_category c ON c.code='OTC_CHILD_RESPIRATORY' WHERE s.spu_code IN ('SEED-OTC-003','SEED-OTC-004');
INSERT IGNORE INTO drug_category_relation (spu_id,category_id)
SELECT s.id,c.id FROM drug_spu s JOIN drug_category c ON c.code='OTC_STOMACH' WHERE s.spu_code IN ('SEED-OTC-005','SEED-OTC-006');
INSERT IGNORE INTO drug_category_relation (spu_id,category_id)
SELECT s.id,c.id FROM drug_spu s JOIN drug_category c ON c.code='OTC_INDIGESTION' WHERE s.spu_code='SEED-OTC-007';
INSERT IGNORE INTO drug_category_relation (spu_id,category_id)
SELECT s.id,c.id FROM drug_spu s JOIN drug_category c ON c.code='OTC_THROAT_ORAL' WHERE s.spu_code IN ('SEED-OTC-004','SEED-OTC-008','SEED-OTC-009','SEED-OTC-013');
INSERT IGNORE INTO drug_category_relation (spu_id,category_id)
SELECT s.id,c.id FROM drug_spu s JOIN drug_category c ON c.code='OTC_PAIN_RELIEF' WHERE s.spu_code='SEED-OTC-010';
INSERT IGNORE INTO drug_category_relation (spu_id,category_id)
SELECT s.id,c.id FROM drug_spu s JOIN drug_category c ON c.code='OTC_ALLERGY' WHERE s.spu_code='SEED-OTC-011';
INSERT IGNORE INTO drug_category_relation (spu_id,category_id)
SELECT s.id,c.id FROM drug_spu s JOIN drug_category c ON c.code='OTC_CALCIUM' WHERE s.spu_code='SEED-OTC-012';

COMMIT;
