-- ============================================================
-- 2026-12-23：核心业务表演示数据第二次扩充
-- 目标：订单、商品、会员、库存等常用页面有足够可浏览数据。
-- 固定 ID + REPLACE，可重复执行；与 fci_retail_seed.sql 同步。
-- ============================================================
CREATE DATABASE IF NOT EXISTS fci_retail DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE fci_retail;
SET NAMES utf8mb4;

-- 商品主数据：将批量克隆行改为可读的真实商品
UPDATE `art_category` SET `category_name` = '叶菜类', `category_code` = 'LEAF', `parent_id` = 0, `near_expiry_days` = 2 WHERE `id` = 3;
UPDATE `art_category` SET `category_name` = '肉禽蛋', `category_code` = 'MEAT', `parent_id` = 0, `near_expiry_days` = 3 WHERE `id` = 4;
UPDATE `art_category` SET `category_name` = '热带水果', `category_code` = 'TROPICAL', `parent_id` = 1, `near_expiry_days` = 5 WHERE `id` = 5;
UPDATE `art_category` SET `category_name` = '根茎类', `category_code` = 'ROOT', `parent_id` = 0, `near_expiry_days` = 7 WHERE `id` = 6;

UPDATE `art_product` SET `product_name` = '山东红富士苹果', `product_code` = 'PROD-APPLE-0001', `category_id` = 1, `origin` = '山东烟台', `shelf_life_days` = 10, `status` = 1 WHERE `id` = 3;
UPDATE `art_product` SET `product_name` = '海南香蕉', `product_code` = 'PROD-BANANA-0001', `category_id` = 1, `origin` = '海南三亚', `shelf_life_days` = 7, `status` = 1 WHERE `id` = 4;
UPDATE `art_product` SET `product_name` = '广西砂糖橘', `product_code` = 'PROD-ORANGE-0001', `category_id` = 1, `origin` = '广西桂林', `shelf_life_days` = 12, `status` = 1 WHERE `id` = 5;
UPDATE `art_product` SET `product_name` = '泰国龙眼', `product_code` = 'PROD-LONGAN-0001', `category_id` = 5, `origin` = '泰国清迈', `shelf_life_days` = 5, `status` = 1 WHERE `id` = 6;

UPDATE `art_sku` SET `product_id` = 3, `sku_code` = 'APPLE-FUJI-25', `barcode` = '690000000003', `price` = 39.90, `cost_price` = 26.50, `member_price` = 37.90, `status` = 1, `online_flag` = 1 WHERE `id` = 3;
UPDATE `art_sku` SET `product_id` = 4, `sku_code` = 'BANANA-HN-10', `barcode` = '690000000004', `price` = 12.90, `cost_price` = 8.20, `member_price` = 11.90, `status` = 1, `online_flag` = 1 WHERE `id` = 4;
UPDATE `art_sku` SET `product_id` = 5, `sku_code` = 'ORANGE-GX-10', `barcode` = '690000000005', `price` = 15.90, `cost_price` = 9.80, `member_price` = 14.90, `status` = 1, `online_flag` = 1 WHERE `id` = 5;
UPDATE `art_sku` SET `product_id` = 6, `sku_code` = 'LONGAN-TH-450', `barcode` = '690000000006', `price` = 22.90, `cost_price` = 15.00, `member_price` = 21.90, `status` = 1, `online_flag` = 1 WHERE `id` = 6;

UPDATE `art_brand` SET `brand_name` = '攀枝花果业' WHERE `id` = 3;
UPDATE `art_promotion` SET `promo_name` = '周末满 99 减 10', `status` = 1 WHERE `id` = 3;
UPDATE `art_promotion` SET `promo_name` = '会员日全场九折', `status` = 1 WHERE `id` = 4;
UPDATE `art_promotion` SET `promo_name` = '新客首单立减 8 元', `status` = 1 WHERE `id` = 5;
UPDATE `art_promotion` SET `promo_name` = '临期商品七折清仓', `status` = 1 WHERE `id` = 6;

-- 门店与供应商、平台主数据
UPDATE `store_store` SET `store_name` = '高新万达店', `store_code` = 'GX002' WHERE `id` = 4;
UPDATE `store_store` SET `store_name` = '五象湖店', `store_code` = 'NN003' WHERE `id` = 5;
UPDATE `store_store` SET `store_name` = '临桂万达店', `store_code` = 'LG004' WHERE `id` = 6;
UPDATE `pur_supplier` SET `supplier_name` = '蒲江猕猴桃合作社', `supplier_code` = 'SUP-0002' WHERE `id` = 2;
UPDATE `pur_supplier` SET `supplier_name` = '云南蓝莓种植园', `supplier_code` = 'SUP-0003' WHERE `id` = 3;
UPDATE `pur_supplier` SET `supplier_name` = '攀枝花芒果基地', `supplier_code` = 'SUP-0004' WHERE `id` = 4;
UPDATE `pur_supplier` SET `supplier_name` = '海南荔枝合作社', `supplier_code` = 'SUP-0005' WHERE `id` = 5;
UPDATE `pur_supplier` SET `supplier_name` = '广西沃柑合作社', `supplier_code` = 'SUP-0006' WHERE `id` = 6;
UPDATE `omp_platform` SET `platform_name` = '饿了么', `platform_code` = 'ELE' WHERE `id` = 2;
UPDATE `omp_platform` SET `platform_name` = '美团外卖', `platform_code` = 'MT' WHERE `id` = 4;
UPDATE `omp_platform` SET `platform_name` = '京东到家', `platform_code` = 'JD' WHERE `id` = 5;
UPDATE `omp_platform` SET `platform_name` = '抖音小时达', `platform_code` = 'DY' WHERE `id` = 6;
UPDATE `omp_platform` SET `platform_name` = '快手本地生活', `platform_code` = 'KS' WHERE `id` = 7;

-- 会员储值账户补全到 10 个会员
REPLACE INTO `crm_member_balance` (id, member_id, balance, total_recharge, status, version, create_time, update_time, is_deleted) VALUES
  (4, 4, 100.00, 100.00, 1, 0, '2026-12-02 10:00:00', '2026-12-02 10:00:00', 0),
  (5, 5, 500.00, 600.00, 1, 0, '2026-12-02 10:00:00', '2026-12-02 10:00:00', 0),
  (6, 6, 800.00, 1000.00, 1, 0, '2026-12-02 10:00:00', '2026-12-02 10:00:00', 0),
  (7, 7, 0.00, 0.00, 1, 0, '2026-12-03 10:00:00', '2026-12-03 10:00:00', 0),
  (8, 8, 1500.00, 2000.00, 1, 0, '2026-12-03 10:00:00', '2026-12-03 10:00:00', 0),
  (9, 9, 0.00, 0.00, 1, 0, '2026-12-03 10:00:00', '2026-12-03 10:00:00', 0),
  (10, 10, 0.00, 0.00, 1, 0, '2026-12-03 10:00:00', '2026-12-03 10:00:00', 0);

-- 库存：多商品、多门店
REPLACE INTO `stk_inventory` (id, sku_id, store_id, warehouse_qty, shelf_qty, frozen_qty, available_qty, in_transit_qty, safety_qty, warn_flag, last_check_time, version, create_time, update_time, is_deleted) VALUES
  (3, 1, 2, 60.000, 80.000, 0.000, 140.000, 0.000, 10.000, 0, '2026-12-20 09:00:00', 0, '2026-12-01 10:00:00', '2026-12-20 09:00:00', 0),
  (4, 2, 2, 30.000, 40.000, 0.000, 70.000, 0.000, 5.000, 0, '2026-12-20 09:00:00', 0, '2026-12-01 10:00:00', '2026-12-20 09:00:00', 0),
  (5, 1, 3, 40.000, 60.000, 0.000, 100.000, 0.000, 10.000, 0, '2026-12-20 09:10:00', 0, '2026-12-01 10:00:00', '2026-12-20 09:10:00', 0),
  (6, 2, 3, 25.000, 35.000, 0.000, 60.000, 0.000, 5.000, 0, '2026-12-20 09:10:00', 0, '2026-12-01 10:00:00', '2026-12-20 09:10:00', 0),
  (7, 3, 1, 50.000, 60.000, 0.000, 110.000, 0.000, 8.000, 0, '2026-12-21 08:30:00', 0, '2026-12-10 10:00:00', '2026-12-21 08:30:00', 0),
  (8, 4, 1, 40.000, 45.000, 0.000, 85.000, 0.000, 8.000, 0, '2026-12-21 08:30:00', 0, '2026-12-10 10:00:00', '2026-12-21 08:30:00', 0),
  (9, 5, 2, 35.000, 40.000, 0.000, 75.000, 0.000, 8.000, 0, '2026-12-21 08:40:00', 0, '2026-12-10 10:00:00', '2026-12-21 08:40:00', 0),
  (10, 6, 3, 25.000, 30.000, 0.000, 55.000, 0.000, 6.000, 0, '2026-12-21 08:50:00', 0, '2026-12-10 10:00:00', '2026-12-21 08:50:00', 0),
  (11, 3, 2, 30.000, 35.000, 0.000, 65.000, 0.000, 8.000, 0, '2026-12-21 09:00:00', 0, '2026-12-10 10:00:00', '2026-12-21 09:00:00', 0),
  (12, 4, 3, 20.000, 25.000, 0.000, 45.000, 0.000, 6.000, 0, '2026-12-21 09:00:00', 0, '2026-12-10 10:00:00', '2026-12-21 09:00:00', 0);

-- 采购明细补全
REPLACE INTO `pur_purchase_order_item` (id, po_id, sku_id, grade_required, purchase_qty, tax_price, no_tax_price, amount, arrived_qty, rejected_qty, last_arrive_time, create_time, update_time, is_deleted) VALUES
  (6, 3, 1, 'A', 120.000, 52.00, 49.06, 6240.00, 0.000, 0.000, NULL, '2026-12-18 09:00:00', '2026-12-18 09:00:00', 0),
  (7, 3, 2, 'A', 80.000, 18.80, 17.74, 1504.00, 0.000, 0.000, NULL, '2026-12-18 09:00:00', '2026-12-18 09:00:00', 0),
  (8, 4, 3, 'A', 100.000, 38.00, 35.85, 3800.00, 0.000, 0.000, NULL, '2026-12-18 10:00:00', '2026-12-18 10:00:00', 0),
  (9, 4, 4, 'A', 60.000, 11.50, 10.85, 690.00, 0.000, 0.000, NULL, '2026-12-18 10:00:00', '2026-12-18 10:00:00', 0),
  (10, 5, 5, 'A', 90.000, 14.50, 13.68, 1305.00, 0.000, 0.000, NULL, '2026-12-19 09:00:00', '2026-12-19 09:00:00', 0);

-- 新增 12 个订单（覆盖 3 家门店、5 个渠道、主要订单状态）
REPLACE INTO `oms_order` (id, order_no, member_id, store_id, platform_id, channel, order_type, status, pay_status,
  goods_amount, discount_amount, freight_amount, pack_amount, receivable_amount, received_amount,
  member_coupon_id, points_used, points_gained, promise_arrive_time, arrive_time, finish_time, expire_pay_time,
  cancel_reason, receiver_name, receiver_phone, receiver_address, delivery_distance_km, pickup_code,
  invoice_status, remark, version, create_time, update_time, is_deleted, idempotency_key) VALUES
  (4, 'O20261215001', 3, 1, 0, 2, 2, 2, 2, 88.80, 0.00, 0.00, 0.00, 88.80, 88.80, NULL, 0, 88, '2026-12-15 12:00:00', NULL, NULL, '2026-12-15 10:30:00', NULL, '王小蓝', '13800000003', '中心店自提柜', 0.00, 'A023', 0, '周末自提订单', 0, '2026-12-15 10:00:00', '2026-12-15 10:00:00', 0, 'O20261215001-CREATE'),
  (5, 'O20261215002', 5, 2, 0, 1, 1, 3, 2, 127.60, 10.00, 5.00, 1.00, 123.60, 123.60, NULL, 0, 123, '2026-12-15 14:00:00', NULL, NULL, '2026-12-15 12:30:00', NULL, '刘洋', '13800000005', '城南店配送', 1.20, NULL, 0, NULL, 0, '2026-12-15 11:30:00', '2026-12-15 11:30:00', 0, 'O20261215002-CREATE'),
  (6, 'O20261216001', 8, 3, 1, 3, 1, 4, 2, 158.60, 15.00, 6.00, 1.00, 150.60, 150.60, NULL, 0, 150, '2026-12-16 16:00:00', NULL, NULL, '2026-12-16 14:30:00', NULL, '孙悦', '13800000008', '城北店配送', 2.10, NULL, 0, NULL, 0, '2026-12-16 13:30:00', '2026-12-16 13:30:00', 0, 'O20261216001-CREATE'),
  (7, 'O20261216002', 4, 1, 0, 1, 3, 6, 2, 39.90, 0.00, 0.00, 0.00, 39.90, 39.90, NULL, 0, 39, '2026-12-16 18:00:00', NULL, '2026-12-16 18:20:00', '2026-12-16 17:30:00', NULL, '陈晨', '13800000004', '店内消费', 0.00, NULL, 2, '会员堂食', 0, '2026-12-16 17:10:00', '2026-12-16 17:10:00', 0, 'O20261216002-CREATE'),
  (8, 'O20261217001', 6, 2, 2, 4, 1, 5, 2, 226.00, 20.00, 0.00, 1.00, 207.00, 207.00, NULL, 0, 207, '2026-12-17 11:00:00', NULL, NULL, '2026-12-17 09:30:00', NULL, '赵敏', '13800000006', '城南店配送', 1.80, NULL, 0, NULL, 0, '2026-12-17 08:30:00', '2026-12-17 08:30:00', 0, 'O20261217001-CREATE'),
  (9, 'O20261217002', 7, 3, 0, 2, 2, 2, 2, 22.90, 0.00, 0.00, 0.00, 22.90, 22.90, NULL, 0, 22, '2026-12-17 16:00:00', NULL, NULL, '2026-12-17 14:30:00', NULL, '周杰', '13800000007', '城北店自提柜', 0.00, 'B018', 0, NULL, 0, '2026-12-17 14:00:00', '2026-12-17 14:00:00', 0, 'O20261217002-CREATE'),
  (10, 'O20261218001', 9, 1, 0, 5, 1, 3, 2, 78.80, 8.00, 0.00, 1.00, 71.80, 71.80, NULL, 0, 71, '2026-12-18 12:00:00', NULL, NULL, '2026-12-18 10:30:00', NULL, '何雨', '13800000009', '中心店配送', 0.80, NULL, 0, NULL, 0, '2026-12-18 09:30:00', '2026-12-18 09:30:00', 0, 'O20261218001-CREATE'),
  (11, 'O20261218002', 10, 2, 0, 1, 3, 4, 2, 51.80, 0.00, 0.00, 0.00, 51.80, 51.80, NULL, 0, 51, '2026-12-18 19:00:00', NULL, NULL, '2026-12-18 18:00:00', NULL, '郭涛', '13800000010', '店内消费', 0.00, NULL, 0, NULL, 0, '2026-12-18 17:40:00', '2026-12-18 17:40:00', 0, 'O20261218002-CREATE'),
  (12, 'O20261219001', 1, 3, 1, 2, 2, 5, 2, 119.80, 10.00, 0.00, 0.00, 109.80, 109.80, NULL, 0, 109, '2026-12-19 11:00:00', NULL, NULL, '2026-12-19 09:30:00', NULL, '张雅静', '13800000001', '城北店自提柜', 0.00, 'C006', 0, NULL, 0, '2026-12-19 09:00:00', '2026-12-19 09:00:00', 0, 'O20261219001-CREATE'),
  (13, 'O20261219002', 2, 1, 0, 1, 1, 6, 2, 75.60, 5.00, 0.00, 0.00, 70.60, 70.60, NULL, 0, 70, '2026-12-19 20:00:00', NULL, '2026-12-19 20:30:00', '2026-12-19 19:30:00', NULL, '李小红', '13800000002', '中心店配送', 1.00, NULL, 0, NULL, 0, '2026-12-19 19:00:00', '2026-12-19 19:00:00', 0, 'O20261219002-CREATE'),
  (14, 'O20261220001', 3, 2, 0, 3, 1, 2, 2, 63.60, 0.00, 4.00, 1.00, 68.60, 68.60, NULL, 0, 68, '2026-12-20 13:00:00', NULL, NULL, '2026-12-20 11:30:00', NULL, '王小蓝', '13800000003', '城南店配送', 1.50, NULL, 0, NULL, 0, '2026-12-20 11:00:00', '2026-12-20 11:00:00', 0, 'O20261220001-CREATE'),
  (15, 'O20261220002', 5, 3, 0, 4, 2, 3, 2, 90.80, 6.00, 0.00, 0.00, 84.80, 84.80, NULL, 0, 84, '2026-12-20 17:00:00', NULL, NULL, '2026-12-20 15:30:00', NULL, '刘洋', '13800000005', '城北店自提柜', 0.00, 'C009', 0, NULL, 0, '2026-12-20 15:00:00', '2026-12-20 15:00:00', 0, 'O20261220002-CREATE');

-- 订单明细：每个新订单至少一行，覆盖水果商品
REPLACE INTO `oms_order_item` (id, order_id, line_no, sku_id, batch_id, product_name_snap, sku_code_snap, spec_json_snap,
  weigh_type, qty, est_net_weight, net_weight, tare_weight, unit_price, origin_price, discount_type, discount_amount, pay_amount,
  cost_amount, return_qty, return_amount, sub_status, replace_sku_id, create_time, update_time, is_deleted) VALUES
  (4, 4, 1, 1, 1, '智利车厘子', 'FRUITBERRY-JJ', '{"spec":"500g"}', 1, 1.000, 1.000, 1.000, 0.000, 59.90, 59.90, 0, 0.00, 59.90, 40.00, 0.000, 0.00, 0, NULL, '2026-12-15 10:00:00', '2026-12-15 10:00:00', 0),
  (5, 4, 2, 2, 2, '智利蓝莓', 'FRUIT01002', '{"spec":"125g×4"}', 2, 1.000, NULL, NULL, 0.000, 19.90, 19.90, 0, 0.00, 19.90, 12.00, 0.000, 0.00, 0, NULL, '2026-12-15 10:00:00', '2026-12-15 10:00:00', 0),
  (6, 5, 1, 3, NULL, '山东红富士苹果', 'APPLE-FUJI-25', '{"spec":"2.5kg"}', 2, 2.000, NULL, NULL, 0.000, 39.90, 39.90, 0, 0.00, 79.80, 53.00, 0.000, 0.00, 0, NULL, '2026-12-15 11:30:00', '2026-12-15 11:30:00', 0),
  (7, 5, 2, 4, NULL, '海南香蕉', 'BANANA-HN-10', '{"spec":"1kg"}', 2, 2.000, NULL, NULL, 0.000, 12.90, 12.90, 0, 0.00, 25.80, 16.40, 0.000, 0.00, 0, NULL, '2026-12-15 11:30:00', '2026-12-15 11:30:00', 0),
  (8, 6, 1, 1, 1, '智利车厘子', 'FRUITBERRY-JJ', '{"spec":"500g"}', 1, 1.500, 1.500, 1.500, 0.000, 59.90, 59.90, 0, 0.00, 89.85, 60.00, 0.000, 0.00, 0, NULL, '2026-12-16 13:30:00', '2026-12-16 13:30:00', 0),
  (9, 6, 2, 5, NULL, '广西砂糖橘', 'ORANGE-GX-10', '{"spec":"1kg"}', 2, 3.000, NULL, NULL, 0.000, 15.90, 15.90, 0, 0.00, 47.70, 29.40, 0.000, 0.00, 0, NULL, '2026-12-16 13:30:00', '2026-12-16 13:30:00', 0),
  (10, 7, 1, 3, NULL, '山东红富士苹果', 'APPLE-FUJI-25', '{"spec":"2.5kg"}', 2, 1.000, NULL, NULL, 0.000, 39.90, 39.90, 0, 0.00, 39.90, 26.50, 0.000, 0.00, 0, NULL, '2026-12-16 17:10:00', '2026-12-16 17:10:00', 0),
  (11, 8, 1, 6, NULL, '泰国龙眼', 'LONGAN-TH-450', '{"spec":"450g"}', 2, 2.000, NULL, NULL, 0.000, 22.90, 22.90, 0, 0.00, 45.80, 30.00, 0.000, 0.00, 0, NULL, '2026-12-17 08:30:00', '2026-12-17 08:30:00', 0),
  (12, 8, 2, 3, NULL, '山东红富士苹果', 'APPLE-FUJI-25', '{"spec":"2.5kg"}', 2, 4.500, NULL, NULL, 0.000, 39.90, 39.90, 0, 0.00, 179.55, 119.00, 0.000, 0.00, 0, NULL, '2026-12-17 08:30:00', '2026-12-17 08:30:00', 0),
  (13, 9, 1, 6, NULL, '泰国龙眼', 'LONGAN-TH-450', '{"spec":"450g"}', 2, 1.000, NULL, NULL, 0.000, 22.90, 22.90, 0, 0.00, 22.90, 15.00, 0.000, 0.00, 0, NULL, '2026-12-17 14:00:00', '2026-12-17 14:00:00', 0),
  (14, 10, 1, 1, 2, '智利车厘子', 'FRUITBERRY-JJ', '{"spec":"500g"}', 1, 1.000, 1.000, 1.000, 0.000, 59.90, 59.90, 0, 0.00, 59.90, 40.00, 0.000, 0.00, 0, NULL, '2026-12-18 09:30:00', '2026-12-18 09:30:00', 0),
  (15, 11, 1, 4, NULL, '海南香蕉', 'BANANA-HN-10', '{"spec":"1kg"}', 2, 2.000, NULL, NULL, 0.000, 12.90, 12.90, 0, 0.00, 25.80, 16.40, 0.000, 0.00, 0, NULL, '2026-12-18 17:40:00', '2026-12-18 17:40:00', 0),
  (16, 12, 1, 1, 1, '智利车厘子', 'FRUITBERRY-JJ', '{"spec":"500g"}', 1, 2.000, 2.000, 2.000, 0.000, 59.90, 59.90, 0, 0.00, 119.80, 80.00, 0.000, 0.00, 0, NULL, '2026-12-19 09:00:00', '2026-12-19 09:00:00', 0),
  (17, 13, 1, 3, NULL, '山东红富士苹果', 'APPLE-FUJI-25', '{"spec":"2.5kg"}', 2, 1.000, NULL, NULL, 0.000, 39.90, 39.90, 0, 0.00, 39.90, 26.50, 0.000, 0.00, 0, NULL, '2026-12-19 19:00:00', '2026-12-19 19:00:00', 0),
  (18, 13, 2, 5, NULL, '广西砂糖橘', 'ORANGE-GX-10', '{"spec":"1kg"}', 2, 2.000, NULL, NULL, 0.000, 15.90, 15.90, 0, 0.00, 31.80, 19.60, 0.000, 0.00, 0, NULL, '2026-12-19 19:00:00', '2026-12-19 19:00:00', 0),
  (19, 14, 1, 2, 2, '智利蓝莓', 'FRUIT01002', '{"spec":"125g×4"}', 2, 2.000, NULL, NULL, 0.000, 19.90, 19.90, 0, 0.00, 39.80, 24.00, 0.000, 0.00, 0, NULL, '2026-12-20 11:00:00', '2026-12-20 11:00:00', 0),
  (20, 14, 2, 4, NULL, '海南香蕉', 'BANANA-HN-10', '{"spec":"1kg"}', 2, 1.000, NULL, NULL, 0.000, 12.90, 12.90, 0, 0.00, 12.90, 8.20, 0.000, 0.00, 0, NULL, '2026-12-20 11:00:00', '2026-12-20 11:00:00', 0),
  (21, 15, 1, 1, 1, '智利车厘子', 'FRUITBERRY-JJ', '{"spec":"500g"}', 1, 1.500, 1.500, 1.500, 0.000, 59.90, 59.90, 0, 0.00, 89.85, 60.00, 0.000, 0.00, 0, NULL, '2026-12-20 15:00:00', '2026-12-20 15:00:00', 0);

-- 订单优惠
REPLACE INTO `oms_order_discount` (id, order_id, discount_seq, discount_type, ref_no, base_amount, discount_amount, priority, stack_flag, rule_snapshot_json, rejected_flag, reject_reason, create_time, update_time, is_deleted) VALUES
  (4, 5, 1, 2, 'C20261201001', 88.80, 10.00, 1, 0, '{"coupon":"满99减15"}', 0, NULL, '2026-12-15 11:30:00', '2026-12-15 11:30:00', 0),
  (5, 6, 1, 2, 'C20261201002', 158.60, 15.00, 1, 0, '{"coupon":"满88减10"}', 0, NULL, '2026-12-16 13:30:00', '2026-12-16 13:30:00', 0),
  (6, 8, 1, 2, 'C20261201001', 226.00, 20.00, 1, 0, '{"coupon":"满99减15"}', 0, NULL, '2026-12-17 08:30:00', '2026-12-17 08:30:00', 0),
  (7, 12, 1, 2, 'C20261201002', 119.80, 10.00, 1, 0, '{"coupon":"满88减10"}', 0, NULL, '2026-12-19 09:00:00', '2026-12-19 09:00:00', 0);

-- 订单状态日志
REPLACE INTO `oms_order_status_log` (id, order_id, order_no, from_status, to_status, event, operator_type, operator_id, remark, create_time) VALUES
  (5, 4, 'O20261215001', 0, 2, 'CREATE', 1, 1010, '订单创建并支付成功', '2026-12-15 10:00:00'),
  (6, 5, 'O20261215002', 0, 3, 'CREATE', 1, 1010, '订单创建并支付成功', '2026-12-15 11:30:00'),
  (7, 6, 'O20261216001', 0, 4, 'DISPATCH', 1, 1003, '骑手已接单', '2026-12-16 13:35:00'),
  (8, 7, 'O20261216002', 0, 6, 'FINISH', 1, 1010, '门店自提完成', '2026-12-16 18:20:00'),
  (9, 8, 'O20261217001', 0, 5, 'PACK', 1, 1010, '拣货完成待打包', '2026-12-17 09:00:00'),
  (10, 9, 'O20261217002', 0, 2, 'CREATE', 1, 1010, '订单创建', '2026-12-17 14:00:00'),
  (11, 10, 'O20261218001', 0, 3, 'CREATE', 1, 1010, '订单创建', '2026-12-18 09:30:00'),
  (12, 11, 'O20261218002', 0, 4, 'DISPATCH', 1, 1003, '骑手取货', '2026-12-18 17:50:00'),
  (13, 12, 'O20261219001', 0, 5, 'PACK', 1, 1010, '等待打包', '2026-12-19 09:30:00'),
  (14, 13, 'O20261219002', 0, 6, 'FINISH', 1, 1010, '配送签收完成', '2026-12-19 20:30:00'),
  (15, 14, 'O20261220001', 0, 2, 'CREATE', 1, 1010, '订单创建', '2026-12-20 11:00:00'),
  (16, 15, 'O20261220002', 0, 3, 'CREATE', 1, 1010, '订单创建', '2026-12-20 15:00:00');

-- 交易 outbox 补充
REPLACE INTO `t_trade_outbox` (id, event_id, idempotency_key, event_type, routing_key, exchange_name, order_no, payload, status, retry_count, next_retry_time, last_error, sent_time, create_time, update_time, is_deleted) VALUES
  (4, 'O20261215001:PAID', 'OUTBOX-O20261215001-PAID', 'ORDER_PAID', 'order.paid', 'fci.trade', 'O20261215001', '{"orderNo":"O20261215001","amount":88.80}', 3, 0, NULL, NULL, '2026-12-15 10:01:00', '2026-12-15 10:01:00', '2026-12-15 10:01:00', 0),
  (5, 'O20261216001:PAID', 'OUTBOX-O20261216001-PAID', 'ORDER_PAID', 'order.paid', 'fci.trade', 'O20261216001', '{"orderNo":"O20261216001","amount":150.60}', 3, 0, NULL, NULL, '2026-12-16 13:31:00', '2026-12-16 13:31:00', '2026-12-16 13:31:00', 0),
  (6, 'O20261219002:PAID', 'OUTBOX-O20261219002-PAID', 'ORDER_PAID', 'order.paid', 'fci.trade', 'O20261219002', '{"orderNo":"O20261219002","amount":70.60}', 1, 0, NULL, NULL, '2026-12-19 19:01:00', '2026-12-19 19:01:00', '2026-12-19 19:01:00', 0);