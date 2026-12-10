-- ═══════════ ART 商品与定价域测试数据 ═══════════
-- 依赖：无（art_category 为分类树根，art_brand.supplier_id / art_product 引用 id=1 主数据）
SET NAMES utf8mb4;
-- 幂等：固定主键 + INSERT IGNORE，可重复执行
-- 顺序：SYS → ART → PUR …
USE fci_retail;

-- 商品分类：顶级「水果」+ 子级「浆果类」（物化路径 /1/ 与 /1/2/）
REPLACE INTO `art_category`
(`id`, `parent_id`, `category_name`, `category_code`, `level_no`, `path`, `near_expiry_days`, `storage_type`, `sort_order`, `status`, `create_time`, `update_time`, `is_deleted`) VALUES
(1, 0, '水果',   'FRUIT', 1, '/1/',   3, '常温', 1, 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 1, '浆果类', 'BERRY', 2, '/1/2/', 1, '冷藏', 1, 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 商品品牌
REPLACE INTO `art_brand`
(`id`, `brand_name`, `logo_url`, `supplier_id`, `is_own`, `sort_order`, `status`, `create_time`, `update_time`, `is_deleted`) VALUES
(1, '佳果源',   'https://cdn.example.com/brand/jiaguoyuan.png', 1, 0, 1, 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, '鲜丰果园', 'https://cdn.example.com/brand/xianfeng.png',   1, 1, 2, 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 商品 SPU（id=1 红富士苹果，id=2 智利蓝莓；status=2 销售中，供计价与上下架流转）
REPLACE INTO `art_product`
(`id`, `category_id`, `brand_id`, `product_code`, `product_name`, `pinyin_code`, `origin`, `storage_condition`, `default_grade`, `is_fresh`, `shelf_life_days`, `food_cert_flag`, `description`, `main_image_url`, `status`, `create_time`, `update_time`, `is_deleted`) VALUES
(1, 1, 1, 'PROD-FRUIT-0001', '红富士苹果', 'hfspg', '陕西洛川', '0-4℃冷藏', 'A', 1, 30, 1, '果径80mm 一级果', 'https://cdn.example.com/product/apple.png', 2, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 2, 2, 'PROD-BERRY-0001', '智利蓝莓',   'zllm',  '智利',     '0-4℃冷藏', 'B', 1,  7, 1, 'JJ级 果径14-16mm', 'https://cdn.example.com/product/blueberry.png', 2, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 商品 SKU（id=1 固定主数据 sku_code=FRUIT01001，单价 9.90，成本 6.50，销售中）
REPLACE INTO `art_sku`
(`id`, `product_id`, `sku_code`, `barcode`, `spec_json`, `weigh_type`, `sale_unit`, `tare_weight`, `pkg_weight`, `grade`, `shelf_life_days`, `price`, `cost_price`, `member_price`, `safety_qty`, `stock_threshold`, `min_order_qty`, `online_flag`, `status`, `create_time`, `update_time`, `is_deleted`) VALUES
(1, 1, 'FRUIT01001', '6901234500001', '{"净重":"500g","包装":"盒装"}', 1, '500g', 0.020, 5.500, 'A', 30, 9.90,  6.50,  8.90, 1.000, 10, 0.500, 1, 2, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 2, 'FRUIT01002', '6901234500002', '{"净重":"125g","包装":"盒装"}', 1, '500g', 0.010, 3.000, 'B',  7, 19.90, 13.00, 17.90, 1.000, 10, 0.500, 1, 2, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 价格方案（id=1 门店标价；id=2 全店会员价；生效窗口覆盖 2026-12）
REPLACE INTO `art_price_plan`
(`id`, `sku_id`, `store_id`, `batch_id`, `promo_id`, `price_type`, `price`, `discount_rate`, `effect_start`, `effect_end`, `stackable`, `priority`, `approval_id`, `operator_emp_id`, `status`, `create_time`, `update_time`, `is_deleted`) VALUES
(1, 1, 1, NULL, NULL, 1, 9.90, NULL,   '2026-12-01 00:00:00', '2026-12-31 23:59:59', 0, 1, NULL, 1, 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 1, 0, NULL, 1,    2, 8.90, 0.9000, '2026-12-01 00:00:00', '2026-12-31 23:59:59', 0, 2, NULL, 1, 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 促销活动（id=1 待开始，id=2 进行中）
REPLACE INTO `art_promotion`
(`id`, `promo_no`, `promo_name`, `promo_type`, `rule_json`, `stack_rule`, `scope_type`, `scope_json`, `start_time`, `end_time`, `budget_amount`, `used_amount`, `approval_id`, `status`, `create_time`, `update_time`, `is_deleted`) VALUES
(1, 'PR20261201001', '红富士苹果满50减5', 1, '{"满":50,"减":5}', 'WITH_COUPON', 3, '{"skuIds":[1]}', '2026-12-01 00:00:00', '2026-12-31 23:59:59', 1000.00, 0.00, NULL, 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 'PR20261201002', '会员日全场九折',     4, '{"折":0.9}',        'EXCLUSIVE',   1, '{"all":true}',  '2026-12-01 00:00:00', '2026-12-31 23:59:59',  500.00, 0.00, NULL, 2, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 陈列位（id=1 已绑定 SKU1，id=2 空位）
REPLACE INTO `art_shelf_position`
(`id`, `store_id`, `sku_id`, `position_code`, `area_code`, `shelf_no`, `layer_no`, `column_no`, `temp_zone`, `capacity`, `bind_time`, `status`, `create_time`, `update_time`, `is_deleted`) VALUES
(1, 1, 1,    'A01-1-1', '水果卖区', 'A01', 1, 1, '风幕柜', 20.000, '2026-12-01 10:00:00', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 1, NULL, 'A01-1-2', '水果卖区', 'A01', 1, 2, '风幕柜', 15.000, NULL,                  2, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);