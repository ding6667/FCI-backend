-- =============================================================================
-- 17_mall_demo_seed.sql · 顾客端演示种子（可选：导入后页面与 customer-mini.html 叙事 1:1）
-- 依赖：先执行 17_mall_ddl.sql
-- 用法：mysql --host=127.0.0.1 --port=3306 --user=root --password=123456 --default-character-set=utf8mb4 < 17_mall_demo_seed.sql
-- 幂等：先按 9xxx/101-103 专属 id 段清理再插入
-- 账号：13800132046（苏小满，金卡 GOLD）；验证码 mock 固定 123456
-- =============================================================================

USE fci_retail;
SET NAMES utf8mb4;

-- ---------- 0. 清理（仅 9xxx / 101-103 / 历史订单 91001-91003 专属段） ----------
DELETE FROM omp_cart_item WHERE cart_id IN (SELECT id FROM omp_cart WHERE member_id = 9001);
DELETE FROM omp_cart WHERE member_id = 9001;
DELETE FROM crm_member_address WHERE id IN (9001, 9002);
DELETE FROM crm_member_coupon WHERE id BETWEEN 9001 AND 9004;
DELETE FROM crm_coupon WHERE id BETWEEN 9001 AND 9004;
DELETE FROM crm_points_record WHERE id BETWEEN 9101 AND 9103;
DELETE FROM omp_mall_sku_meta WHERE sku_id BETWEEN 9001 AND 9013;
DELETE FROM pur_supplier WHERE id = 9001;
DELETE FROM omp_campaign_slot WHERE id = 9001;
DELETE FROM omp_channel_alloc WHERE sku_id BETWEEN 9001 AND 9013 AND store_id IN (101, 102, 103);
DELETE FROM omp_delivery_area WHERE store_id IN (101, 102, 103);
DELETE FROM stk_cold_chain_record WHERE batch_id BETWEEN 9101 AND 9113;
DELETE FROM stk_batch WHERE id BETWEEN 9101 AND 9113;
DELETE FROM art_price_plan WHERE id = 9001;
DELETE FROM art_sku WHERE id BETWEEN 9001 AND 9013;
DELETE FROM art_product WHERE id BETWEEN 9001 AND 9013;
DELETE FROM art_category WHERE id BETWEEN 21 AND 26;
DELETE FROM oms_order_status_log WHERE order_id BETWEEN 91001 AND 91003;
DELETE FROM oms_order_item WHERE order_id BETWEEN 91001 AND 91003;
DELETE FROM oms_order WHERE id BETWEEN 91001 AND 91003;
DELETE FROM crm_member WHERE id = 9001;
DELETE FROM store_store WHERE id IN (101, 102, 103);

-- ---------- 1. 门店 101-103 ----------
INSERT INTO store_store (id, store_code, store_name, region, address, longitude, latitude, contact_phone, store_type, business_hours, open_date, supports_delivery, supports_pickup, status, create_time, update_time, is_deleted) VALUES
 (101, 'MALL-WJL', '望江路店', '成都', '成都市武侯区望江路 12 号', 104.0750, 30.6400, '028-86010001', 1, '07:00-22:00', '2026-03-01', 1, 1, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (102, 'MALL-YLL', '玉林路店', '成都', '成都市武侯区玉林路 8 号', 104.0600, 30.6300, '028-86010002', 1, '08:00-22:00', '2026-03-01', 0, 1, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (103, 'MALL-CXL', '春熙路店', '成都', '成都市锦江区春熙路 66 号', 104.0800, 30.6550, '028-86010003', 1, '09:00-22:00', '2026-03-01', 1, 1, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0);

-- ---------- 2. 配送区（102 仅自提，不配区） ----------
INSERT INTO omp_delivery_area (id, store_id, area_code, area_name, radius_km, delivery_fee, free_threshold, promise_minutes, peak_promise_minutes, status, create_time, update_time, is_deleted) VALUES
 (9101, 101, 'WJL-3KM', '望江路店 3 公里配送圈', 3.00, 3.00, 39.00, 45, 60, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9102, 103, 'CXL-3KM', '春熙路店 3 公里配送圈', 3.00, 3.00, 39.00, 45, 60, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0);

-- ---------- 3. 分类 21-26（挂在 1-水果 下） ----------
INSERT INTO art_category (id, parent_id, category_name, category_code, level_no, near_expiry_days, sort_order, status, create_time, update_time, is_deleted) VALUES
 (21, 1, '时令', 'MALL_SEASON', 2, 3, 1, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (22, 1, '浆果', 'MALL_BERRY', 2, 3, 2, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (23, 1, '柑橘', 'MALL_CITRUS', 2, 3, 3, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (24, 1, '瓜果', 'MALL_MELON', 2, 3, 4, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (25, 1, '果切', 'MALL_CUT', 2, 2, 5, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (26, 1, '礼盒', 'MALL_GIFT', 2, 5, 6, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0);

-- ---------- 4. 13 款商品 + SKU ----------
INSERT INTO art_product (id, category_id, brand_id, product_code, product_name, pinyin_code, origin, storage_condition, default_grade, is_fresh, shelf_life_days, food_cert_flag, description, status, create_time, update_time, is_deleted) VALUES
 (9001, 21, 0, 'MALL9001', '丹东草莓', 'dandongcaomei ddcm', '辽宁丹东', '0-4℃冷藏', '一级果', 1, 4, 0, '甜度 12°，凌晨采摘后冷链直达门店。', 2, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9002, 22, 0, 'MALL9002', '智利车厘子', 'zhilicheizi zlclz', '智利', '0-4℃冷藏', 'JJ级', 1, 12, 0, '空运直达，果肉紧实脆甜。', 2, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9003, 21, 0, 'MALL9003', '海南小台芒', 'hainanxiaotaimang hnxm', '海南三亚', '常温', '一级果', 1, 5, 0, '树上熟小台芒，香气浓、纤维少。', 2, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9004, 21, 0, 'MALL9004', '红富士苹果', 'hongfushipingguo hfspg', '山东烟台', '0-4℃冷藏', '一级果', 1, 15, 0, '脆甜多汁，散称按实称重。', 2, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9005, 23, 0, 'MALL9005', '赣南脐橙', 'gannanqicheng gnqc', '江西赣州', '常温', '一级果', 1, 15, 0, '当季口粮橙，维 C 满满。', 2, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9006, 24, 0, 'MALL9006', '麒麟西瓜', 'qilinxigua qlxg', '宁夏', '常温', '一级果', 1, 10, 0, '沙瓤爆汁，冰镇更爽。', 2, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9007, 22, 0, 'MALL9007', '阳光玫瑰', 'yangguangmeigui ygmg', '云南', '0-4℃冷藏', '特级果', 1, 5, 0, '无籽玫瑰香，玉林路店仅支持到店自提。', 2, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9008, 22, 0, 'MALL9008', '云南蓝莓', 'yunnanlanmei ynlm', '云南', '0-4℃冷藏', '大果', 1, 4, 0, '125g 小盒装，果粉完整。', 2, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9009, 25, 0, 'MALL9009', '每日果切拼盘', 'meiriguoqiepinpan mrgs', '门店现切', '0-4℃冷藏', 'A级', 1, 2, 0, '4 种鲜果现切，当日食用。', 2, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9010, 25, 0, 'MALL9010', '金枕榴莲肉', 'jinzhenliulianrou jzllr', '泰国', '0-4℃冷藏', '一级果', 1, 3, 0, '纯果肉盒装，即开即食。', 2, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9011, 21, 0, 'MALL9011', '秋月梨', 'qiuyueli qyl', '山东', '0-4℃冷藏', '一级果', 1, 12, 0, '细嫩多汁，清甜无渣。', 2, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9012, 22, 0, 'MALL9012', '千禧小番茄', 'qianxixiaofanqie qxxfq', '山东', '0-4℃冷藏', '一级果', 1, 6, 0, '当零食吃的小番茄，酸甜爆汁。', 2, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9013, 26, 0, 'MALL9013', '果链鲜果礼盒', 'guolianxianguolihe glxglh', '多产地', '常温', '礼盒装', 1, 8, 0, '4 款当季鲜果 + 礼袋，送礼体面。', 2, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0);

INSERT INTO art_sku (id, product_id, sku_code, spec_json, weigh_type, sale_unit, grade, shelf_life_days, price, cost_price, member_price, safety_qty, online_flag, status, create_time, update_time, is_deleted) VALUES
 (9001, 9001, 'MALL-SKU-9001', '{"净重":"500g","等级":"一级果"}', 2, '500g', '一级果', 4, 19.90, 11.00, NULL, 0, 1, 2, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9002, 9002, 'MALL-SKU-9002', '{"净重":"500g","等级":"JJ级"}', 2, '500g', 'JJ级', 12, 39.90, 26.00, NULL, 0, 1, 2, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9003, 9003, 'MALL-SKU-9003', '{"净重":"500g","等级":"一级果"}', 2, '500g', '一级果', 5, 12.90, 7.00, NULL, 0, 1, 2, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9004, 9004, 'MALL-SKU-9004', '{"净重":"500g","等级":"一级果"}', 1, '500g', '一级果', 15, 8.80, 4.80, NULL, 0, 1, 2, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9005, 9005, 'MALL-SKU-9005', '{"净重":"500g","等级":"一级果"}', 1, '500g', '一级果', 15, 6.90, 3.50, NULL, 0, 1, 2, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9006, 9006, 'MALL-SKU-9006', '{"净重":"500g","等级":"一级果"}', 1, '500g', '一级果', 10, 3.90, 1.90, NULL, 0, 1, 2, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9007, 9007, 'MALL-SKU-9007', '{"净重":"500g","等级":"特级果"}', 2, '500g', '特级果', 5, 25.90, 15.00, NULL, 0, 1, 2, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9008, 9008, 'MALL-SKU-9008', '{"净重":"125g","等级":"大果"}', 2, '125g', '大果', 4, 15.90, 9.00, NULL, 0, 1, 2, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9009, 9009, 'MALL-SKU-9009', '{"净重":"350g"}', 2, '盒', 'A级', 2, 24.10, 12.00, NULL, 0, 1, 2, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9010, 9010, 'MALL-SKU-9010', '{"净重":"300g"}', 2, '盒', '一级果', 3, 49.90, 32.00, NULL, 0, 1, 2, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9011, 9011, 'MALL-SKU-9011', '{"净重":"500g","等级":"一级果"}', 1, '500g', '一级果', 12, 9.90, 5.00, NULL, 0, 1, 2, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9012, 9012, 'MALL-SKU-9012', '{"净重":"500g","等级":"一级果"}', 2, '500g', '一级果', 6, 9.90, 5.20, NULL, 0, 1, 2, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9013, 9013, 'MALL-SKU-9013', '{"规格":"4 款当季果"}', 2, '盒', '礼盒装', 8, 128.00, 78.00, NULL, 0, 1, 2, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0);

-- 果切临期 7 折价格方案（price_type=4 临期折价 → 顾客端映射为 5）
INSERT INTO art_price_plan (id, sku_id, store_id, batch_id, promo_id, price_type, price, discount_rate, effect_start, effect_end, stackable, priority, approval_id, operator_emp_id, status, create_time, update_time, is_deleted) VALUES
 (9001, 9009, 0, NULL, NULL, 4, 16.90, 0.70, DATE_SUB(UTC_TIMESTAMP(), INTERVAL 1 DAY), DATE_ADD(UTC_TIMESTAMP(), INTERVAL 60 DAY), 0, 1, NULL, 1, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0);

-- ---------- 5. 批次 9101-9113（含糖度 / 农残） ----------
-- 演示供应商 9001（顾客端批次溯源展示用，挂在 9xxx 专属 id 段）
INSERT INTO pur_supplier (id, supplier_code, supplier_name, supplier_type, contact_person, contact_phone, main_origin, credit_days, coop_status, audit_status, remark, create_time, update_time, is_deleted) VALUES
 (9001, 'SUP-9013', '果链供应链', 1, '林场长', '13800009001', '全国产地直采', 30, 1, 1, '顾客端演示供应商', NOW(), NOW(), 0);

INSERT INTO stk_batch (id, batch_no, sku_id, store_id, supplier_id, grade, in_qty, available_qty, locked_qty, sold_qty, waste_qty, production_date, expire_date, remaining_days, near_expiry_flag, discount_rate, sugar_degree, pesticide_result, cost_price, status, create_time, update_time, is_deleted) VALUES
 (9101, 'B20261102-01', 9001, 101, 9001, '一级果', 200.000, 200.000, 0, 0, 0, DATE_SUB(CURDATE(), INTERVAL 1 DAY), DATE_ADD(CURDATE(), INTERVAL 4 DAY), 4, 0, NULL, 12.1, '合格', 11.00, 0, NOW(), NOW(), 0),
 (9102, 'B20261031-01', 9002, 101, 9001, 'JJ级', 200.000, 200.000, 0, 0, 0, DATE_SUB(CURDATE(), INTERVAL 1 DAY), DATE_ADD(CURDATE(), INTERVAL 6 DAY), 6, 0, NULL, 18.5, '合格', 26.00, 0, NOW(), NOW(), 0),
 (9103, 'B20261101-04', 9003, 101, 4, '一级果', 200.000, 200.000, 0, 0, 0, DATE_SUB(CURDATE(), INTERVAL 1 DAY), DATE_ADD(CURDATE(), INTERVAL 5 DAY), 5, 0, NULL, 16.2, '合格', 7.00, 0, NOW(), NOW(), 0),
 (9104, 'B20261101-02', 9004, 101, 9001, '一级果', 300.000, 300.000, 0, 0, 0, DATE_SUB(CURDATE(), INTERVAL 1 DAY), DATE_ADD(CURDATE(), INTERVAL 7 DAY), 7, 0, NULL, 13.6, '合格', 4.80, 0, NOW(), NOW(), 0),
 (9105, 'B20261030-02', 9005, 101, 9001, '一级果', 300.000, 300.000, 0, 0, 0, DATE_SUB(CURDATE(), INTERVAL 1 DAY), DATE_ADD(CURDATE(), INTERVAL 9 DAY), 9, 0, NULL, 11.8, '合格', 3.50, 0, NOW(), NOW(), 0),
 (9106, 'B20261101-05', 9006, 101, 9001, '一级果', 300.000, 300.000, 0, 0, 0, DATE_SUB(CURDATE(), INTERVAL 1 DAY), DATE_ADD(CURDATE(), INTERVAL 6 DAY), 6, 0, NULL, 11.5, '合格', 1.90, 0, NOW(), NOW(), 0),
 (9107, 'B20261030-07', 9007, 102, 1, '特级果', 60.000, 60.000, 0, 0, 0, DATE_SUB(CURDATE(), INTERVAL 1 DAY), DATE_ADD(CURDATE(), INTERVAL 1 DAY), 1, 1, NULL, 19.0, '合格', 15.00, 1, NOW(), NOW(), 0),
 (9108, 'B20261029-11', 9008, 101, 3, '大果', 120.000, 120.000, 0, 0, 0, DATE_SUB(CURDATE(), INTERVAL 1 DAY), DATE_ADD(CURDATE(), INTERVAL 3 DAY), 3, 0, NULL, 14.0, '合格', 9.00, 0, NOW(), NOW(), 0),
 (9109, 'B20261028-09', 9009, 101, 9001, 'A级', 40.000, 40.000, 0, 0, 0, DATE_SUB(CURDATE(), INTERVAL 3 DAY), DATE_ADD(CURDATE(), INTERVAL 2 DAY), 2, 1, 0.7000, 12.5, '合格', 12.00, 2, NOW(), NOW(), 0),
 (9110, 'B20261101-09', 9010, 101, 9001, '一级果', 50.000, 50.000, 0, 0, 0, DATE_SUB(CURDATE(), INTERVAL 1 DAY), DATE_ADD(CURDATE(), INTERVAL 4 DAY), 4, 0, NULL, 22.0, '合格', 32.00, 0, NOW(), NOW(), 0),
 (9111, 'B20261031-03', 9011, 101, 9001, '一级果', 200.000, 200.000, 0, 0, 0, DATE_SUB(CURDATE(), INTERVAL 1 DAY), DATE_ADD(CURDATE(), INTERVAL 8 DAY), 8, 0, NULL, 13.0, '合格', 5.00, 0, NOW(), NOW(), 0),
 (9112, 'B20261031-06', 9012, 101, 6, '一级果', 200.000, 200.000, 0, 0, 0, DATE_SUB(CURDATE(), INTERVAL 1 DAY), DATE_ADD(CURDATE(), INTERVAL 5 DAY), 5, 0, NULL, 9.5, '合格', 5.20, 0, NOW(), NOW(), 0),
 (9113, 'B20261102-08', 9013, 101, 9001, '礼盒装', 80.000, 80.000, 0, 0, 0, DATE_SUB(CURDATE(), INTERVAL 1 DAY), DATE_ADD(CURDATE(), INTERVAL 5 DAY), 5, 0, NULL, 12.0, '合格', 78.00, 0, NOW(), NOW(), 0);

-- 草莓批次冷链记录（2–8℃）
INSERT INTO stk_cold_chain_record (store_id, device_no, position, batch_id, sku_id, temperature, humidity, collected_at, alert_flag, create_time, update_time, is_deleted) VALUES
 (101, 'CC-101-01', '冷藏库 A 区', 9101, 9001, 2.0, 88.0, DATE_SUB(NOW(), INTERVAL 9 HOUR), 0, NOW(), NOW(), 0),
 (101, 'CC-101-01', '冷藏库 A 区', 9101, 9001, 8.0, 85.0, DATE_SUB(NOW(), INTERVAL 5 HOUR), 0, NOW(), NOW(), 0);

-- ---------- 6. 渠道可售量（101 全部 13 款；102 仅阳光玫瑰） ----------
INSERT INTO omp_channel_alloc (sku_id, store_id, channel, alloc_ratio, total_available, alloc_qty, locked_qty, sellable_qty, conservative_flag, sync_status, create_time, update_time, is_deleted) VALUES
 (9001, 101, 'MINI', 0.3000, 200.000, 60.000, 0, 60.000, 0, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9002, 101, 'MINI', 0.3000, 200.000, 45.000, 0, 45.000, 0, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9003, 101, 'MINI', 0.3000, 200.000, 50.000, 0, 50.000, 0, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9004, 101, 'MINI', 0.3000, 300.000, 80.000, 0, 80.000, 0, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9005, 101, 'MINI', 0.3000, 300.000, 80.000, 0, 80.000, 0, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9006, 101, 'MINI', 0.3000, 300.000, 100.000, 0, 100.000, 0, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9007, 102, 'MINI', 0.3000, 60.000, 20.000, 0, 20.000, 0, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9008, 101, 'MINI', 0.3000, 120.000, 40.000, 0, 40.000, 0, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9009, 101, 'MINI', 0.6000, 40.000, 30.000, 0, 30.000, 0, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9010, 101, 'MINI', 0.3000, 50.000, 20.000, 0, 20.000, 0, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9011, 101, 'MINI', 0.3000, 200.000, 60.000, 0, 60.000, 0, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9012, 101, 'MINI', 0.3000, 200.000, 60.000, 0, 60.000, 0, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9013, 101, 'MINI', 0.3000, 80.000, 30.000, 0, 30.000, 0, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0);

-- ---------- 7. 顾客端商品展示元数据 ----------
INSERT INTO omp_mall_sku_meta (sku_id, en_name, icon_key, badge_text, badge_type, spec_text, story, hero_desc, hero_stamp, vc_mg, ai_tag, ai_why, arrive_time, season_flag, fresh_flag, update_time) VALUES
 (9001, 'STRAWBERRY', 'strawberry', NULL, NULL, '500g/盒 · 头茬', '甜度 12°，凌晨采摘后冷链直达门店。', '甜度 12°，从枝头到店 18 小时。今日 06:00 冷链到仓。', '12°', 47.0, '头茬', '甜度 12°，今晨 06:10 到仓', '06:10', 1, 1, UTC_TIMESTAMP()),
 (9002, 'CHERRY', 'cherry', '空运', 'soft', '500g/盒 · JJ 级', 'JJ 级大果，空运直达，脆甜多汁。', NULL, NULL, 10.0, '空运', 'JJ 级大果，脆甜多汁', NULL, 0, 0, UTC_TIMESTAMP()),
 (9003, 'MANGO', 'mango', NULL, NULL, '500g/盒 · 树上熟', '树上熟小台芒，香气浓、纤维少。', NULL, NULL, 36.0, '树上熟', '香气浓、纤维少，今晨到仓', '06:25', 0, 1, UTC_TIMESTAMP()),
 (9004, 'APPLE', 'apple', NULL, NULL, '散称 · 按实称重', '脆甜多汁，散称按实称重。', NULL, NULL, 4.6, '耐放', '耐放耐囤，全家都爱吃', NULL, 0, 0, UTC_TIMESTAMP()),
 (9005, 'ORANGE', 'orange', NULL, NULL, '散称 · 按实称重', '当季口粮橙，维 C 满满。', NULL, NULL, 53.0, '当季', '维 C 最高的当季口粮橙', NULL, 1, 0, UTC_TIMESTAMP()),
 (9006, 'WATERMELON', 'watermelon', NULL, NULL, '散称 · 按实称重', '沙瓤爆汁，冰镇更爽。', NULL, NULL, 6.0, '解渴', '沙瓤爆汁，解渴首选', NULL, 0, 0, UTC_TIMESTAMP()),
 (9007, 'GRAPE', 'grape', '玉林路自提', 'pickup', '500g/盒 · 无籽', '无籽玫瑰香，玉林路店仅支持到店自提。', NULL, NULL, 4.0, '玫瑰香', '无籽玫瑰香，一口一朵', NULL, 0, 0, UTC_TIMESTAMP()),
 (9008, 'BLUEBERRY', 'blueberry', NULL, NULL, '125g/盒 · 大果', '125g 小盒装，果粉完整。', NULL, NULL, 9.7, '大果', '大果蓝莓，果粉完整，今晨到仓', '06:40', 0, 1, UTC_TIMESTAMP()),
 (9009, 'CUT', 'cut', NULL, NULL, '350g/盒 · 4 种鲜果', '4 种鲜果现切，当日食用。', NULL, NULL, 20.0, '临期 7 折', '4 种鲜果现切，临期 7 折', NULL, 0, 0, UTC_TIMESTAMP()),
 (9010, 'DURIAN', 'durian', NULL, NULL, '300g/盒 · 纯果肉', '纯果肉盒装，即开即食。', NULL, NULL, 19.7, '即食', '纯果肉免剥壳，即开即食', NULL, 0, 0, UTC_TIMESTAMP()),
 (9011, 'PEAR', 'pear', NULL, NULL, '散称 · 按实称重', '细嫩多汁，清甜无渣。', NULL, NULL, 6.0, '多汁', '细嫩多汁，清甜无渣', NULL, 1, 0, UTC_TIMESTAMP()),
 (9012, 'TOMATO', 'tomato', NULL, NULL, '500g/盒 · 千禧', '当零食吃的小番茄，酸甜爆汁。', NULL, NULL, 33.0, '当零食', '酸甜爆汁，当零食刚刚好', NULL, 1, 0, UTC_TIMESTAMP()),
 (9013, 'GIFT', 'gift', '礼盒', 'soft', '4 款当季果 · 礼袋装', '4 款当季鲜果 + 礼袋，送礼体面。', NULL, NULL, 30.0, '送礼', '4 款当季果配礼袋，送礼体面', '06:55', 0, 1, UTC_TIMESTAMP());

-- 首页头茬投放位（望江路店 → 丹东草莓）
INSERT INTO omp_campaign_slot (id, slot_code, slot_name, slot_type, store_id, channel_code, sku_id, start_time, end_time, sort_order, status, create_time, update_time) VALUES
 (9001, 'HERO-WJL', '望江路店-今日头茬', 1, 101, 'MINI', 9001, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 30 DAY), 1, 1, NOW(), NOW());

-- ---------- 8. 演示会员 9001 · 苏小满（GOLD 金卡） ----------
INSERT INTO crm_member (id, member_no, phone, nickname, gender, level_code, points_balance, points_total, growth_value, register_channel, register_store_id, register_time, order_count, total_amount, credit_score, anonymized_flag, status, create_time, update_time, is_deleted) VALUES
 (9001, 'M00132046', '13800132046', '苏小满', 2, 'GOLD', 1280, 3520, 1620, 'MP', 101, '2026-03-01 10:20:30', 3, 193.90, 85, 0, 1, '2026-03-01 10:20:30', UTC_TIMESTAMP(), 0);

-- 积分流水 2 条
INSERT INTO crm_points_record (id, member_id, change_type, points_change, before_balance, after_balance, source, ref_no, amount_base, expire_date, remark, create_time) VALUES
 (9101, 9001, 1, 960, 0, 960, 'ORDER', 'O2026102000088', 960.00, DATE_ADD(CURDATE(), INTERVAL 300 DAY), '消费获积', DATE_SUB(NOW(), INTERVAL 20 DAY)),
 (9102, 9001, 1, 320, 960, 1280, 'ORDER', 'O2026110100149', 65.20, DATE_ADD(CURDATE(), INTERVAL 340 DAY), '消费获积', DATE_SUB(NOW(), INTERVAL 3 DAY));

-- 收货地址 2 条
INSERT INTO crm_member_address (id, member_id, tag, receiver_name, receiver_phone, detail, is_default, create_time, update_time, is_deleted) VALUES
 (9001, 9001, '家', '苏小满', '13800132046', '成都市武侯区望江路 12 号 3 栋 201', 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9002, 9001, '公司', '苏小满', '13800132046', '成都市高新区天府三街 199 号 A 座 8 楼', 0, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0);

-- ---------- 9. 优惠券模板 9001-9004 + 苏小满持券 ----------
INSERT INTO crm_coupon (id, coupon_no, coupon_name, coupon_type, discount_amount, discount_rate, threshold_amount, scope_type, scope_json, valid_type, valid_from, valid_to, valid_days, total_num, issued_num, used_num, per_member_limit, stackable, channel_limit, cost_bearer, status, create_time, update_time, is_deleted) VALUES
 (9001, 'MALL-CP-9001', '满 49 减 5', 1, 5.00, NULL, 49.00, 1, NULL, 1, DATE_SUB(UTC_TIMESTAMP(), INTERVAL 10 DAY), DATE_ADD(UTC_TIMESTAMP(), INTERVAL 30 DAY), NULL, 10000, 1, 0, 1, 1, 'MINI', 'MERCHANT', 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9002, 'MALL-CP-9002', '满 99 减 12', 1, 12.00, NULL, 99.00, 1, NULL, 1, DATE_SUB(UTC_TIMESTAMP(), INTERVAL 10 DAY), DATE_ADD(UTC_TIMESTAMP(), INTERVAL 30 DAY), NULL, 10000, 1, 0, 1, 1, 'MINI', 'MERCHANT', 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9003, 'MALL-CP-9003', '浆果品类 9 折', 2, NULL, 0.9000, 0.00, 2, '{"categoryIds":[22]}', 1, DATE_SUB(UTC_TIMESTAMP(), INTERVAL 10 DAY), DATE_ADD(UTC_TIMESTAMP(), INTERVAL 30 DAY), NULL, 10000, 1, 0, 1, 0, 'MINI', 'MERCHANT', 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9004, 'MALL-CP-9004', '新人 8 元券', 1, 8.00, NULL, 29.00, 1, NULL, 1, DATE_SUB(UTC_TIMESTAMP(), INTERVAL 10 DAY), DATE_ADD(UTC_TIMESTAMP(), INTERVAL 30 DAY), NULL, 10000, 1, 0, 1, 1, 'MINI', 'MERCHANT', 1, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0);

INSERT INTO crm_member_coupon (id, member_id, coupon_id, coupon_code, receive_time, receive_channel, valid_from, valid_to, status, create_time, update_time, is_deleted) VALUES
 (9001, 9001, 9001, 'MC90010001', DATE_SUB(UTC_TIMESTAMP(), INTERVAL 10 DAY), 'MP', DATE_SUB(UTC_TIMESTAMP(), INTERVAL 10 DAY), DATE_ADD(UTC_TIMESTAMP(), INTERVAL 30 DAY), 0, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9002, 9001, 9002, 'MC90010002', DATE_SUB(UTC_TIMESTAMP(), INTERVAL 10 DAY), 'MP', DATE_SUB(UTC_TIMESTAMP(), INTERVAL 10 DAY), DATE_ADD(UTC_TIMESTAMP(), INTERVAL 30 DAY), 0, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9003, 9001, 9003, 'MC90010003', DATE_SUB(UTC_TIMESTAMP(), INTERVAL 10 DAY), 'MP', DATE_SUB(UTC_TIMESTAMP(), INTERVAL 10 DAY), DATE_ADD(UTC_TIMESTAMP(), INTERVAL 30 DAY), 0, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (9004, 9001, 9004, 'MC90010004', DATE_SUB(UTC_TIMESTAMP(), INTERVAL 10 DAY), 'MP', DATE_SUB(UTC_TIMESTAMP(), INTERVAL 10 DAY), DATE_ADD(UTC_TIMESTAMP(), INTERVAL 30 DAY), 0, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0);

-- ---------- 10. 历史订单 3 条（配送中 / 已完成自提 / 已完成配送） ----------
INSERT INTO oms_order (id, order_no, member_id, store_id, platform_id, channel, order_type, status, pay_status, goods_amount, discount_amount, freight_amount, pack_amount, receivable_amount, received_amount, member_coupon_id, points_used, points_gained, promise_arrive_time, arrive_time, finish_time, expire_pay_time, receiver_name, receiver_phone, receiver_address, pickup_code, invoice_status, version, create_time, update_time, is_deleted, idempotency_key, fulfillment_warehouse_id) VALUES
 (91001, 'O2026110300198', 9001, 101, 0, 2, 1, 4, 2, 95.00, 0.00, 0.00, 0.00, 95.00, 95.00, NULL, 0, 114, DATE_ADD(UTC_TIMESTAMP(), INTERVAL 25 MINUTE), NULL, NULL, DATE_ADD(UTC_TIMESTAMP(), INTERVAL 10 MINUTE), '苏小满', '13800132046', '成都市武侯区望江路 12 号 3 栋 201', NULL, 0, 0, DATE_SUB(TIMESTAMP(CURDATE(), '09:12:00'), INTERVAL 8 HOUR), UTC_TIMESTAMP(), 0, 'seed-91001', 101),
 (91002, 'O2026110200182', 9001, 102, 0, 2, 2, 6, 2, 41.80, 0.00, 0.00, 0.00, 41.80, 41.80, NULL, 0, 50, NULL, DATE_SUB(TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '19:12:00'), INTERVAL 8 HOUR), DATE_SUB(TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '19:12:00'), INTERVAL 8 HOUR), DATE_SUB(TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:50:00'), INTERVAL 8 HOUR), '到店自提', NULL, '玉林路店·到店自提', '483920', 0, 0, DATE_SUB(TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:40:00'), INTERVAL 8 HOUR), UTC_TIMESTAMP(), 0, 'seed-91002', 102),
 (91003, 'O2026110100149', 9001, 101, 0, 2, 1, 6, 2, 89.50, 0.00, 0.00, 0.00, 89.50, 89.50, NULL, 0, 107, NULL, DATE_SUB(TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '11:11:00'), INTERVAL 8 HOUR), DATE_SUB(TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '11:11:00'), INTERVAL 8 HOUR), DATE_SUB(TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:36:00'), INTERVAL 8 HOUR), '苏小满', '13800132046', '成都市武侯区望江路 12 号 3 栋 201', NULL, 0, 0, DATE_SUB(TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:26:00'), INTERVAL 8 HOUR), UTC_TIMESTAMP(), 0, 'seed-91003', 101);

INSERT INTO oms_order_item (order_id, line_no, sku_id, product_name_snap, sku_code_snap, spec_json_snap, weigh_type, qty, est_net_weight, unit_price, origin_price, discount_type, discount_amount, pay_amount, return_qty, return_amount, sub_status, create_time, update_time, is_deleted) VALUES
 (91001, 1, 9001, '丹东草莓', 'MALL-SKU-9001', '{"净重":"500g","等级":"一级果"}', 2, 1.000, NULL, 19.90, 19.90, 0, 0.00, 19.90, 0.000, 0.00, 0, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (91001, 2, 9002, '智利车厘子', 'MALL-SKU-9002', '{"净重":"500g","等级":"JJ级"}', 2, 1.000, NULL, 39.90, 39.90, 0, 0.00, 39.90, 0.000, 0.00, 0, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (91001, 3, 9004, '红富士苹果', 'MALL-SKU-9004', '{"净重":"500g","等级":"一级果"}', 1, 2.000, 2.000, 8.80, 8.80, 0, 0.00, 35.20, 0.000, 0.00, 0, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (91002, 1, 9007, '阳光玫瑰', 'MALL-SKU-9007', '{"净重":"500g","等级":"特级果"}', 2, 1.000, NULL, 25.90, 25.90, 0, 0.00, 25.90, 0.000, 0.00, 0, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (91002, 2, 9008, '云南蓝莓', 'MALL-SKU-9008', '{"净重":"125g","等级":"大果"}', 2, 1.000, NULL, 15.90, 15.90, 0, 0.00, 15.90, 0.000, 0.00, 0, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (91003, 1, 9011, '秋月梨', 'MALL-SKU-9011', '{"净重":"500g","等级":"一级果"}', 1, 1.500, 1.500, 9.90, 9.90, 0, 0.00, 29.70, 0.000, 0.00, 0, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (91003, 2, 9012, '千禧小番茄', 'MALL-SKU-9012', '{"净重":"500g","等级":"一级果"}', 2, 1.000, NULL, 9.90, 9.90, 0, 0.00, 9.90, 0.000, 0.00, 0, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0),
 (91003, 3, 9010, '金枕榴莲肉', 'MALL-SKU-9010', '{"净重":"300g"}', 2, 1.000, NULL, 49.90, 49.90, 0, 0.00, 49.90, 0.000, 0.00, 0, UTC_TIMESTAMP(), UTC_TIMESTAMP(), 0);

INSERT INTO oms_order_status_log (order_id, order_no, from_status, to_status, event, operator_type, remark, create_time) VALUES
 (91001, 'O2026110300198', NULL, 0, 'CREATE', 1, NULL, DATE_SUB(TIMESTAMP(CURDATE(), '09:12:00'), INTERVAL 8 HOUR)),
 (91001, 'O2026110300198', 0, 2, 'PAY_SUCCESS', 4, 'seed pay', DATE_SUB(TIMESTAMP(CURDATE(), '09:14:00'), INTERVAL 8 HOUR)),
 (91001, 'O2026110300198', 2, 3, 'PICKING', 2, NULL, DATE_SUB(TIMESTAMP(CURDATE(), '09:18:00'), INTERVAL 8 HOUR)),
 (91001, 'O2026110300198', 3, 4, 'DELIVERING', 2, NULL, DATE_SUB(TIMESTAMP(CURDATE(), '09:30:00'), INTERVAL 8 HOUR)),
 (91002, 'O2026110200182', NULL, 0, 'CREATE', 1, NULL, DATE_SUB(TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:40:00'), INTERVAL 8 HOUR)),
 (91002, 'O2026110200182', 0, 5, 'PAY_SUCCESS', 4, 'seed pay', DATE_SUB(TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:42:00'), INTERVAL 8 HOUR)),
 (91002, 'O2026110200182', 5, 6, 'PICKUP_VERIFY', 2, NULL, DATE_SUB(TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '19:12:00'), INTERVAL 8 HOUR)),
 (91003, 'O2026110100149', NULL, 0, 'CREATE', 1, NULL, DATE_SUB(TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:26:00'), INTERVAL 8 HOUR)),
 (91003, 'O2026110100149', 0, 2, 'PAY_SUCCESS', 4, 'seed pay', DATE_SUB(TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:28:00'), INTERVAL 8 HOUR)),
 (91003, 'O2026110100149', 2, 3, 'PICKING', 2, NULL, DATE_SUB(TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:32:00'), INTERVAL 8 HOUR)),
 (91003, 'O2026110100149', 3, 4, 'DELIVERING', 2, NULL, DATE_SUB(TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:40:00'), INTERVAL 8 HOUR)),
 (91003, 'O2026110100149', 4, 6, 'SIGNED', 2, NULL, DATE_SUB(TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '11:11:00'), INTERVAL 8 HOUR));

-- 完成后把会员 9001 的持有计数回填为 1（模板 issued_num 已在上方 INSERT 中写为 1）

-- ============================================================
-- 18) 顾客端商品展示图（V1.2）：13 款商品主图地址写入 art_product.main_image_url 与 art_product_image(1 主图)
--     图片文件位于 fci-backend/resource/products/<skuId>.jpg
--     访问链路：fci-omp 静态映射 /m/res/** → 网关 /api/omp/m/res/**（网关白名单放行，<img> 免令牌直连）
-- ============================================================
UPDATE art_product p
JOIN art_sku s ON s.product_id = p.id
SET p.main_image_url = CONCAT('/api/omp/m/res/products/', s.id, '.jpg')
WHERE s.id BETWEEN 9001 AND 9013;

INSERT INTO art_product_image (product_id, image_url, image_type, sort_order, create_time, is_deleted)
SELECT s.product_id, CONCAT('/api/omp/m/res/products/', s.id, '.jpg'), 1, 1, NOW(), 0
FROM art_sku s
WHERE s.id BETWEEN 9001 AND 9013
  AND NOT EXISTS (
    SELECT 1 FROM art_product_image i
    WHERE i.product_id = s.product_id AND i.image_type = 1
      AND i.image_url = CONCAT('/api/omp/m/res/products/', s.id, '.jpg')
  );
-- 19. 清理遗留演示 SKU：商城商品（9001–9013）上线后，旧的演示「智利蓝莓」SKU 下架（status 2→1），
--     避免与 9008 云南蓝莓重复出现在收银台在售目录（/api/art/skus 无参 → 销售中 SKU 目录）
UPDATE art_sku SET status = 1, update_time = NOW() WHERE id = 2 AND sku_code = 'FRUIT01002' AND status = 2;
