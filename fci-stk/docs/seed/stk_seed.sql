-- ═══════════════════════════════════════════════════════════════
-- fci-stk 库存域测试数据（design C-SEED@1）
-- 执行顺序：SYS→ART→PUR→STK→STORE→OMP→OMS→CRM→FIN，本脚本为 STK 段
-- 固定主数据：stk_batch id=1（batch_no='B20261201001'，sku_id=1，store_id=1，
--   可用量 100.000，status=1）、stk_inventory id=1（sku_id=1，store_id=1，available_qty=100）
-- 幂等：INSERT IGNORE + 固定主键，重复执行不报错；时间统一 2026-12-01 10:00:00
-- ═══════════════════════════════════════════════════════════════
USE fci_retail;

-- 库存批次：id=1 为跨模块固定主数据（PUR/OMS/ART 引用 sku_id=1、store_id=1）
REPLACE INTO stk_batch (id, batch_no, sku_id, store_id, shelf_position_id, receipt_id, po_id,
	supplier_id, grade, in_qty, available_qty, locked_qty, sold_qty, waste_qty, production_date,
	expire_date, remaining_days, near_expiry_flag, discount_rate, cost_price, check_time, status,
	create_time, update_time, is_deleted)
VALUES
	(1, 'B20261201001', 1, 1, 1, 1, 1, 1, 'A', 100.000, 100.000, 0.000, 0.000, 0.000,
	 '2026-11-25', '2026-12-31', 21, 0, NULL, 8.50, '2026-12-01 10:00:00', 1,
	 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
	(2, 'B20261201002', 1, 1, 1, 1, 1, 1, 'B', 50.000, 50.000, 0.000, 0.000, 0.000,
	 '2026-11-28', '2026-12-20', 10, 1, 0.9000, 6.80, NULL, 1,
	 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 库存汇总：id=1 为固定主数据（available_qty=100）
REPLACE INTO stk_inventory (id, sku_id, store_id, warehouse_qty, shelf_qty, frozen_qty,
	available_qty, in_transit_qty, safety_qty, warn_flag, last_check_time, version,
	create_time, update_time, is_deleted)
VALUES
	(1, 1, 1, 50.000, 100.000, 0.000, 100.000, 0.000, 10.000, 0, '2026-12-01 10:00:00', 0,
	 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
	(2, 2, 1, 20.000, 30.000, 0.000, 30.000, 0.000, 5.000, 0, NULL, 0,
	 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 库存锁定：订单号与 OMS 固定主数据 oms_order.order_no='O20261201001' 对齐
REPLACE INTO stk_inventory_lock (id, lock_no, order_id, order_no, batch_id, sku_id, store_id,
	lock_qty, released_qty, deducted_qty, lock_time, release_time, status, release_reason,
	create_time, update_time, is_deleted)
VALUES
	(1, 'LK2026120100001', 1, 'O20261201001', 1, 1, 1, 5.000, 0.000, 0.000,
	 '2026-12-01 10:00:00', '2026-12-01 10:10:00', 0, NULL,
	 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
	(2, 'LK2026120100002', 1, 'O20261201001', 2, 1, 1, 3.000, 3.000, 0.000,
	 '2026-12-01 10:00:00', '2026-12-01 10:10:00', 2, '超时未支付',
	 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 库存变动流水：type=1 采购入库、type=4 释放
REPLACE INTO stk_inventory_log (id, sku_id, store_id, batch_id, change_type, before_qty,
	change_qty, after_qty, ref_type, ref_no, operator_emp_id, remark, create_time)
VALUES
	(1, 1, 1, 1, 1, 0.000, 100.000, 100.000, 'RECEIPT', 'GR20261201001', 1,
	 '验收单 GR20261201001 入库', '2026-12-01 10:00:00'),
	(2, 1, 1, 2, 1, 0.000, 50.000, 50.000, 'RECEIPT', 'GR20261201002', 1,
	 '验收单 GR20261201002 入库', '2026-12-01 10:00:00');

-- 调拨单：id=1 status=1 审批中（可执行 approve 链路），id=2 status=4 已入库
REPLACE INTO stk_transfer_order (id, transfer_no, from_store_id, to_store_id, transfer_type,
	apply_reason, apply_emp_id, approval_id, total_apply_qty, total_out_qty, total_in_qty, diff_qty,
	carrier, out_time, in_time, deadline, status, create_time, update_time, is_deleted)
VALUES
	(1, 'TF20261201001', 1, 2, 1, '临期消化', 1, NULL, 20.000, 0.000, 0.000, 0.000,
	 '店间自提', NULL, NULL, '2026-12-01 10:00:00', 1,
	 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
	(2, 'TF20261201002', 1, 2, 1, '缺货', 1, 1, 10.000, 10.000, 10.000, 0.000,
	 '店间自提', '2026-12-01 10:00:00', '2026-12-01 10:00:00', '2026-12-01 10:00:00', 4,
	 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 调拨明细：按批次
REPLACE INTO stk_transfer_item (id, transfer_id, sku_id, batch_id, apply_qty, out_qty, in_qty,
	diff_qty, cost_price, diff_reason, handle_type, create_time, update_time, is_deleted)
VALUES
	(1, 1, 1, 1, 10.000, 0.000, 0.000, 0.000, 8.50, NULL, NULL,
	 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
	(2, 1, 1, 2, 10.000, 0.000, 0.000, 0.000, 6.80, NULL, NULL,
	 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 盘点单：id=1 待盘，id=2 已完成
REPLACE INTO stk_stocktake (id, stocktake_no, store_id, stocktake_type, scope_json, plan_date,
	start_time, end_time, diff_count, diff_amount, operator_emp_id, checker_emp_id, approval_id,
	status, create_time, update_time, is_deleted)
VALUES
	(1, 'ST20261201001', 1, 1, '{"skus":[1,2]}', '2026-12-01', NULL, NULL, 0, 0.00, 1, NULL, NULL,
	 0, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
	(2, 'ST20261201002', 1, 2, NULL, '2026-12-01', '2026-12-01 10:00:00', '2026-12-01 11:00:00',
	 1, 17.00, 1, 2, NULL, 3, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 盘点明细：id=1 盘亏 2kg 失水
REPLACE INTO stk_stocktake_item (id, stocktake_id, sku_id, batch_id, shelf_position_id,
	book_qty, real_qty, diff_qty, unit_cost, diff_amount, reason, handle_type, create_time,
	update_time, is_deleted)
VALUES
	(1, 1, 1, 1, 1, 100.000, 98.000, -2.000, 8.50, -17.00, '失水', 2,
	 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
	(2, 1, 1, 2, 1, 50.000, 50.000, 0.000, 6.80, 0.00, NULL, NULL,
	 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 报损与转制记录：id=1 报损、id=2 转制果切
REPLACE INTO stk_waste_record (id, waste_no, store_id, sku_id, batch_id, target_sku_id, waste_type,
	waste_qty, net_weight, unit_cost, waste_amount, reason_code, evidence_url, approval_id,
	operator_emp_id, occur_time, handle_status, create_time, update_time, is_deleted)
VALUES
	(1, 'WS20261201001', 1, 1, 1, NULL, 1, 5.000, 2.500, 8.50, 42.50, 'ROT',
	 'waste-20261201-1.jpg', 1, 1, '2026-12-01 10:00:00', 1,
	 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
	(2, 'WS20261201002', 1, 1, 2, 2, 2, 2.000, 1.000, 6.80, 13.60, 'CRUSH',
	 'waste-20261201-2.jpg', 1, 1, '2026-12-01 10:00:00', 2,
	 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);