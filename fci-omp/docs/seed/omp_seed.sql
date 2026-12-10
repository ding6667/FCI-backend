-- OMP 线上商城域测试数据（C-SEED@1）
-- 幂等：固定主键 + INSERT IGNORE，可重复执行。
USE fci_retail;

-- 1. omp_platform 第三方平台档案
REPLACE INTO omp_platform
(id, platform_code, platform_name, api_type, app_id, commission_rate, auto_accept, sync_status, last_sync_time, status, create_time, update_time, is_deleted)
VALUES
(1, 'MT', '美团', 'OPEN_API', 'app-mt-001', 0.1000, 1, 1, '2026-12-01 10:00:00', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 'ELE', '饿了么', 'OPEN_API', 'app-ele-001', 0.0800, 0, 1, '2026-12-01 10:00:00', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 2. omp_platform_sku_mapping 平台商品与本地 SKU 映射
REPLACE INTO omp_platform_sku_mapping
(id, platform_id, platform_sku_id, platform_shop_id, sku_id, store_id, platform_price, price_diff_limit, mapping_status, last_sync_time, hang_reason, create_time, update_time, is_deleted)
VALUES
(1, 1, 'MT-SKU-001', 'MT-SHOP-01', 1, 1, 8.90, 2.00, 2, '2026-12-01 10:00:00', NULL, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 2, 'ELE-SKU-001', 'ELE-SHOP-01', 1, 1, 9.90, 2.00, 1, '2026-12-01 10:00:00', NULL, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 3. omp_channel_alloc 渠道可售量分配与同步
REPLACE INTO omp_channel_alloc
(id, sku_id, store_id, channel, alloc_ratio, total_available, alloc_qty, locked_qty, sellable_qty, conservative_flag, sync_status, sync_time, fail_reason, create_time, update_time, is_deleted)
VALUES
(1, 1, 1, 'MEITUAN', 0.5000, 100.000, 50.000, 0.000, 50.000, 0, 1, '2026-12-01 10:00:00', NULL, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 1, 1, 'SELF_MP', 0.3000, 100.000, 30.000, 0.000, 30.000, 0, 0, '2026-12-01 10:00:00', NULL, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 4. omp_delivery_area 配送范围与时效承诺
REPLACE INTO omp_delivery_area
(id, store_id, area_code, area_name, polygon_json, radius_km, delivery_fee, free_threshold, promise_minutes, peak_promise_minutes, rider_strategy, time_slots, status, create_time, update_time, is_deleted)
VALUES
(1, 1, 'AREA001', '中心店商圈', '[[116.40,39.90],[116.41,39.90],[116.41,39.91],[116.40,39.91]]', 3.00, 3.00, 39.00, 45, 60, 'SELF_FIRST', '09:00-21:00', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 1, 'AREA002', '中山路商圈', '[[116.41,39.90],[116.42,39.90],[116.42,39.91],[116.41,39.91]]', 2.00, 5.00, 59.00, 60, 75, 'COMPARE', '10:00-20:00', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 5. omp_review 购买评价
REPLACE INTO omp_review
(id, order_id, order_item_id, member_id, sku_id, store_id, score_quality, score_delivery, score_service, content, image_json, issue_type, ticket_id, reply_content, reply_time, visible_flag, create_time, update_time, is_deleted)
VALUES
(1, 1, 1, 1, 1, 1, 5, 5, 5, '水果很新鲜，配送很快', '[]', 'NONE', NULL, '感谢您的评价，我们会持续改进', '2026-12-01 10:00:00', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 1, 1, 2, 1, 1, 3, 4, 4, '有一个苹果轻微磕碰', '[]', 'BAD_FRUIT', NULL, NULL, NULL, 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);