-- ============================================================
-- 2026-12-23：全表演示数据补充（与 fci_retail 实际数据保持一致）
-- 覆盖：CRM 会员/行为/储值、ART 变更/组合/配方、PUR 预约/询价/退供/对账/付款、
--       STK 冻结/冷链/召回、OMS 缺货替换、FIN 费用分摊、交易 outbox/consume。
-- 全部按固定 id / 业务唯一键 REPLACE 或条件插入，可重复执行。
-- ============================================================
CREATE DATABASE IF NOT EXISTS fci_retail DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE fci_retail;
SET NAMES utf8mb4;

-- 会员档案：清理测试账号，统一为真实演示会员（1~10）
REPLACE INTO `crm_member`
  (id, member_no, phone, nickname, real_name, gender, birthday, level_code, points_balance, points_total,
   growth_value, register_channel, register_store_id, register_time, last_order_time, order_count, total_amount,
   credit_score, anonymized_flag, status, remark, create_time, update_time, is_deleted) VALUES
  (1, 'M80000001', '13800000001', '张雅静', '张雅静', 2, '1995-06-18', 'GOLD', 720, 2380, 980, 'POS', 1, '2026-03-01 10:20:30', '2026-12-01 18:05:00', 42, 3650.50, 80, 0, 1, '门店常客，偏好浆果类', '2026-03-01 10:20:30', '2026-12-01 18:05:00', 0),
  (2, 'M80000002', '13800000002', '李小红', '李小红', 2, '1998-03-12', 'NORMAL', 120, 120, 50, 'STORE', 1, '2026-06-01 11:00:00', '2026-11-20 19:30:00', 6, 880.00, 72, 0, 1, NULL, '2026-06-01 11:00:00', '2026-11-20 19:30:00', 0),
  (3, 'M80000003', '13800000003', '王小蓝', '王小蓝', 2, '2000-09-09', 'SILVER', 260, 260, 320, 'MP', NULL, '2026-07-15 09:10:00', '2026-11-28 12:00:00', 12, 1680.00, 75, 0, 1, NULL, '2026-07-15 09:10:00', '2026-11-28 12:00:00', 0),
  (4, 'M80000004', '13800000004', '陈晨', '陈晨', 2, '1996-11-02', 'NORMAL', 60, 60, 20, 'POS', 1, '2026-08-08 16:30:00', '2026-11-25 10:12:00', 3, 260.00, 70, 0, 1, NULL, '2026-08-08 16:30:00', '2026-11-25 10:12:00', 0),
  (5, 'M80000005', '13800000005', '刘洋', '刘洋', 1, '1992-05-21', 'SILVER', 300, 620, 360, 'MP', NULL, '2026-04-18 08:45:00', '2026-11-30 20:18:00', 15, 2260.00, 78, 0, 1, '线上下单为主', '2026-04-18 08:45:00', '2026-11-30 20:18:00', 0),
  (6, 'M80000006', '13800000006', '赵敏', '赵敏', 2, '1990-01-09', 'GOLD', 860, 1920, 900, 'APP', 2, '2026-01-20 12:00:00', '2026-12-02 09:30:00', 28, 2860.00, 82, 0, 1, '高价值会员', '2026-01-20 12:00:00', '2026-12-02 09:30:00', 0),
  (7, 'M80000007', '13800000007', '周杰', '周杰', 1, '1999-12-12', 'NORMAL', 30, 30, 10, 'POS', 1, '2026-09-10 18:20:00', '2026-11-18 17:45:00', 2, 98.00, 65, 0, 1, NULL, '2026-09-10 18:20:00', '2026-11-18 17:45:00', 0),
  (8, 'M80000008', '13800000008', '孙悦', '孙悦', 2, '1988-07-07', 'PLATINUM', 2100, 2600, 2100, 'APP', 3, '2025-12-01 09:00:00', '2026-12-03 11:20:00', 66, 5820.00, 95, 0, 1, '铂金会员，家庭采购', '2025-12-01 09:00:00', '2026-12-03 11:20:00', 0),
  (9, 'M80000009', '13800000009', '何雨', '何雨', 2, '2001-03-25', 'NORMAL', 0, 0, 0, 'MP', NULL, '2026-11-11 10:00:00', NULL, 0, 0.00, 60, 0, 1, NULL, '2026-11-11 10:00:00', '2026-11-11 10:00:00', 0),
  (10, 'M80000010', '13800000010', '郭涛', '郭涛', 1, '1994-09-16', 'NORMAL', 0, 0, 0, 'POS', 1, '2026-11-28 15:00:00', NULL, 0, 0.00, 60, 0, 1, NULL, '2026-11-28 15:00:00', '2026-11-28 15:00:00', 0);
DELETE FROM `crm_member` WHERE `id` > 10;

-- 会员储值账户与流水
REPLACE INTO `crm_member_balance` (id, member_id, balance, total_recharge, status, version, create_time, update_time, is_deleted) VALUES
  (1, 1, 1280.00, 2000.00, 1, 0, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
  (2, 2, 300.00, 300.00, 1, 0, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
  (3, 3, 50.00, 100.00, 1, 0, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);
REPLACE INTO `crm_member_balance_record` (id, member_id, change_type, amount, before_balance, after_balance, ref_no, remark, operator_emp_id, create_time) VALUES
  (1, 1, 1, 500.00, 780.00, 1280.00, 'RECHARGE20261201001', '门店储值充值 500 元', 1, '2026-12-01 10:00:00'),
  (2, 1, 2, -80.00, 1360.00, 1280.00, 'POS20261201001', '收银台消费扣减', 1010, '2026-12-01 18:00:00'),
  (3, 2, 1, 300.00, 0.00, 300.00, 'RECHARGE20261202001', '小程序充值 300 元', 1010, '2026-12-02 11:00:00'),
  (4, 3, 4, 50.00, 0.00, 50.00, 'BONUS20261203001', '新会员赠送储值', 1, '2026-12-03 09:00:00');

-- CRM 行为授权与行为事件
REPLACE INTO `crm_behavior_consent` (id, member_id, member_code, consent_status, purpose, source, remark, idempotent_key, create_time, update_time, is_deleted) VALUES
  (1, 1, 'M80000001', 1, '会员营销与服务改进', 'POS', '到店签署电子授权', 'CONSENT-1-20261201', '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
  (2, 2, 'M80000002', 1, '会员营销与服务改进', 'MP', '小程序授权', 'CONSENT-2-20261201', '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
  (3, 3, 'M80000003', 2, '撤回营销触达', 'APP', '用户撤回短信触达', 'CONSENT-3-20261202', '2026-12-02 10:00:00', '2026-12-02 10:00:00', 0),
  (4, 5, 'M80000005', 1, '个性化推荐', 'MP', '线上授权个性化推荐', 'CONSENT-5-20261203', '2026-12-03 10:00:00', '2026-12-03 10:00:00', 0);
REPLACE INTO `crm_behavior_event` (id, event_type, member_id, member_code, sku_id, sku_code, store_id, store_code, channel, channel_code, amount, occur_time, consent_status, anonymized, raw_payload, idempotent_key, create_time, update_time, is_deleted) VALUES
  (1, 'ORDER', 1, 'M80000001', 1, 'FRUITBERRY-JJ', 1, 'GX001', 'POS', 'POS', 119.80, '2026-12-01 18:00:00', 1, 0, '{"orderNo":"O20261201001"}', 'BEHAV-ORDER-20261201001', '2026-12-01 18:00:00', '2026-12-01 18:00:00', 0),
  (2, 'PAY', 1, 'M80000001', 1, 'FRUITBERRY-JJ', 1, 'GX001', 'POS', 'POS', 119.80, '2026-12-01 18:01:00', 1, 0, '{"payNo":"P20261201001"}', 'BEHAV-PAY-20261201001', '2026-12-01 18:01:00', '2026-12-01 18:01:00', 0),
  (3, 'PICKUP', 2, 'M80000002', 2, 'FRUIT01002', 1, 'GX001', 'MP', 'MP', 19.90, '2026-12-01 19:15:00', 1, 0, '{"orderNo":"O20261201002"}', 'BEHAV-PICKUP-20261201002', '2026-12-01 19:15:00', '2026-12-01 19:15:00', 0),
  (4, 'REVIEW', 3, 'M80000003', 1, 'FRUITBERRY-JJ', 1, 'GX001', 'APP', 'PLATFORM', 0.00, '2026-12-02 09:20:00', 1, 0, '{"rating":5}', 'BEHAV-REVIEW-20261202001', '2026-12-02 09:20:00', '2026-12-02 09:20:00', 0),
  (5, 'REFUND', 5, 'M80000005', 2, 'FRUIT01002', 2, 'S002', 'MP', 'MP', 19.90, '2026-12-03 12:10:00', 1, 0, '{"refundNo":"R20261203001"}', 'BEHAV-REFUND-20261203001', '2026-12-03 12:10:00', '2026-12-03 12:10:00', 0);

-- ART 变更日志、礼盒组合、果切配方
REPLACE INTO `art_change_log` (id, biz_type, biz_id, ref_sku_id, field_name, before_value, after_value, operator_emp_id, operator_type, change_time, remark, create_time, update_time, is_deleted) VALUES
  (1, 'PRODUCT', 1, 1, 'status', '2', '3', 1, 'EMPLOYEE', '2026-12-20 10:00:00', '商品下架', '2026-12-20 10:00:00', '2026-12-20 10:00:00', 0),
  (2, 'SKU', 2, 2, 'price', '21.90', '19.90', 1, 'EMPLOYEE', '2026-12-18 09:30:00', '周末促销调价', '2026-12-18 09:30:00', '2026-12-18 09:30:00', 0),
  (3, 'PRICE', 1, 1, 'price', '59.90', '55.90', 1, 'EMPLOYEE', '2026-12-16 15:20:00', '临期折价', '2026-12-16 15:20:00', '2026-12-16 15:20:00', 0),
  (4, 'PRODUCT', 2, 2, 'shelf_life_days', '5', '7', 5, 'SYSTEM', '2026-12-15 08:00:00', '品类保质期调整', '2026-12-15 08:00:00', '2026-12-15 08:00:00', 0);
REPLACE INTO `art_combo` (id, combo_no, combo_sku_id, combo_name, split_rule, status, remark, create_time, update_time, is_deleted) VALUES
  (1, 'CB20261223001', 1, '车厘子蓝莓双拼礼盒', 'BY_PRICE', 1, '节日礼盒组合', '2026-12-23 09:00:00', '2026-12-23 09:00:00', 0),
  (2, 'CB20261223002', 2, '莓果轻享组合装', 'BY_QTY', 1, '日常组合装', '2026-12-23 09:00:00', '2026-12-23 09:00:00', 0);
REPLACE INTO `art_combo_item` (id, combo_id, sku_id, qty, fixed_price, create_time, update_time, is_deleted) VALUES
  (1, 1, 1, 1.000, 35.00, '2026-12-23 09:00:00', '2026-12-23 09:00:00', 0),
  (2, 1, 2, 1.000, 24.90, '2026-12-23 09:00:00', '2026-12-23 09:00:00', 0),
  (3, 2, 2, 2.000, 19.90, '2026-12-23 09:00:00', '2026-12-23 09:00:00', 0),
  (4, 2, 1, 1.000, 55.90, '2026-12-23 09:00:00', '2026-12-23 09:00:00', 0);
REPLACE INTO `art_recipe` (id, recipe_no, output_sku_id, recipe_name, loss_rate, status, remark, create_time, update_time, is_deleted) VALUES
  (1, 'RC20261223001', 1, '车厘子果切标准配方', 0.0800, 1, '门店果切标准配方', '2026-12-23 09:00:00', '2026-12-23 09:00:00', 0),
  (2, 'RC20261223002', 2, '蓝莓鲜果杯配方', 0.0500, 1, '杯装果切配方', '2026-12-23 09:00:00', '2026-12-23 09:00:00', 0);
REPLACE INTO `art_recipe_item` (id, recipe_id, material_sku_id, ratio, loss_rate, remark, create_time, update_time, is_deleted) VALUES
  (1, 1, 1, 0.8500, 0.0800, '主料', '2026-12-23 09:00:00', '2026-12-23 09:00:00', 0),
  (2, 1, 2, 0.1500, 0.0500, '辅料', '2026-12-23 09:00:00', '2026-12-23 09:00:00', 0),
  (3, 2, 2, 1.0000, 0.0500, '主料', '2026-12-23 09:00:00', '2026-12-23 09:00:00', 0),
  (4, 2, 1, 0.1000, 0.0800, '装饰用', '2026-12-23 09:00:00', '2026-12-23 09:00:00', 0);

-- FIN 费用分摊
REPLACE INTO `fin_cost_allocation` (id, alloc_no, biz_date, expense_type, source_ref, order_id, order_no, store_id, sku_id, alloc_basis, base_amount, alloc_ratio, alloc_amount, total_amount, idempotent_key, metric_version, operator_emp_id, remark, create_time, update_time, is_deleted) VALUES
  (1, 'CA20261201001', '2026-12-01', 1, 'MC20261201001', 1, 'O20261201001', 1, 1, 'AMOUNT', 119.80, 0.150000, 15.00, 15.00, 'CA-1-20261201-1', 1, 5, '满减券让利分摊', '2026-12-01 20:00:00', '2026-12-01 20:00:00', 0),
  (2, 'CA20261201002', '2026-12-01', 2, 'DELIVERY20261201001', 1, 'O20261201001', 1, NULL, 'AMOUNT', 119.80, 1.000000, 5.00, 5.00, 'CA-2-20261201-1', 1, 5, '平台配送补贴', '2026-12-01 20:00:00', '2026-12-01 20:00:00', 0),
  (3, 'CA20261202001', '2026-12-02', 3, 'COMMISSION20261202001', 2, 'O20261201002', 2, NULL, 'EVEN', 1.00, 0.500000, 3.20, 6.40, 'CA-3-20261202-1', 1, 5, '第三方平台佣金', '2026-12-02 20:00:00', '2026-12-02 20:00:00', 0);

-- OMS 缺货等价替换
REPLACE INTO `oms_order_substitute` (id, sub_no, task_no, order_id, order_item_id, original_sku_id, replace_sku_id, weigh_type, qty, original_amount, replace_unit_price, replace_amount, diff_amount, settle_type, settle_status, settle_ref_no, authorize_type, authorize_ref, operator_emp_id, remark, create_time, update_time, is_deleted) VALUES
  (1, 'SUB20261201001', 'PT20261201001', 1, 1, 1, 2, 1, 1.000, 59.90, 19.90, 19.90, -40.00, 1, 1, 'R20261201001', 2, 'AUTH20261201001', 1010, '蓝莓等价替换车厘子', '2026-12-01 18:10:00', '2026-12-01 18:10:00', 0),
  (2, 'SUB20261201002', 'PT20261201002', 2, 2, 1, 2, 1, 2.000, 119.80, 19.90, 39.80, -80.00, 1, 0, NULL, 2, 'AUTH20261201002', 1010, '缺货替换待退款', '2026-12-01 19:20:00', '2026-12-01 19:20:00', 0);

-- PUR 预约、询价、退供、对账、付款
REPLACE INTO `pur_delivery_appointment` (id, appointment_no, po_id, supplier_id, store_id, arrive_date, time_window, location_code, status, remark, idempotency_key, create_time, update_time, is_deleted) VALUES
  (1, 'APPOINT20261224001', 1, 1, 1, '2026-12-24', '05:00-07:00', 'DOCK-A01', 1, '晨间到货', 'APPOINT-1-20261224', '2026-12-23 09:00:00', '2026-12-23 09:00:00', 0),
  (2, 'APPOINT20261224002', 2, 2, 2, '2026-12-24', '08:00-10:00', 'DOCK-B01', 0, '等待供应商确认', 'APPOINT-2-20261224', '2026-12-23 09:10:00', '2026-12-23 09:10:00', 0),
  (3, 'APPOINT20261225001', 3, 3, 3, '2026-12-25', '06:00-08:00', 'DOCK-C01', 2, '已到店待验收', 'APPOINT-3-20261225', '2026-12-23 09:20:00', '2026-12-25 06:10:00', 0);
REPLACE INTO `pur_inquiry` (id, inquiry_no, store_id, sku_id, purchase_qty, expect_arrive_date, status, selected_supplier_id, remark, idempotency_key, create_time, update_time, is_deleted) VALUES
  (1, 'INQ20261223001', 1, 1, 500.000, '2026-12-25', 1, 1, '周末车厘子补货', 'INQ-1-20261223', '2026-12-23 08:00:00', '2026-12-23 08:00:00', 0),
  (2, 'INQ20261223002', 2, 2, 300.000, '2026-12-26', 0, NULL, '蓝莓补货询价', 'INQ-2-20261223', '2026-12-23 08:10:00', '2026-12-23 08:10:00', 0);
REPLACE INTO `pur_inquiry_quote` (id, inquiry_id, supplier_id, unit_price, credit_days, lead_time_days, price_score, credit_score, lead_score, score, selected, remark, idempotency_key, create_time, update_time, is_deleted) VALUES
  (1, 1, 1, 52.00, 30, 2, 92.00, 88.00, 90.00, 90.00, 1, '综合评分最优', 'QUOTE-1-1-20261223', '2026-12-23 09:00:00', '2026-12-23 09:00:00', 0),
  (2, 1, 2, 50.50, 15, 3, 95.00, 70.00, 75.00, 82.00, 0, NULL, 'QUOTE-1-2-20261223', '2026-12-23 09:00:00', '2026-12-23 09:00:00', 0),
  (3, 2, 1, 18.80, 30, 1, 85.00, 90.00, 95.00, 90.00, 1, '次日达', 'QUOTE-2-1-20261223', '2026-12-23 10:00:00', '2026-12-23 10:00:00', 0),
  (4, 2, 3, 19.20, 45, 2, 80.00, 95.00, 88.00, 86.00, 0, NULL, 'QUOTE-2-3-20261223', '2026-12-23 10:00:00', '2026-12-23 10:00:00', 0);
REPLACE INTO `pur_return_claim` (id, return_no, supplier_id, receipt_id, po_id, batch_id, sku_id, return_qty, deduction_amount, claim_amount, total_amount, issue_type, reason, status, score_delta, idempotency_key, create_time, update_time, is_deleted) VALUES
  (1, 'RT20261201001', 1, 1, 1, 1, 1, 12.000, 240.00, 120.00, 360.00, '腐烂', '到货抽检发现腐烂果', 1, 2.00, 'RET-1-20261201', '2026-12-01 11:00:00', '2026-12-01 11:00:00', 0),
  (2, 'RT20261202001', 2, 2, 2, 2, 2, 6.000, 60.00, 30.00, 90.00, '规格不符', '蓝莓果径偏小', 0, 1.00, 'RET-2-20261202', '2026-12-02 14:00:00', '2026-12-02 14:00:00', 0);
REPLACE INTO `pur_supplier_statement` (id, statement_no, supplier_id, period_start, period_end, receipt_amount, claim_amount, payable_amount, paid_amount, credit_days, due_date, status, idempotency_key, create_time, update_time, is_deleted) VALUES
  (1, 'ST20261201001', 1, '2026-11-01', '2026-11-30', 12800.00, 360.00, 12440.00, 12440.00, 30, '2026-12-30', 2, 'ST-1-202611', '2026-12-01 09:00:00', '2026-12-01 09:00:00', 0),
  (2, 'ST20261201002', 2, '2026-11-01', '2026-11-30', 8600.00, 90.00, 8510.00, 5000.00, 15, '2026-12-15', 1, 'ST-2-202611', '2026-12-01 09:00:00', '2026-12-01 09:00:00', 0);
REPLACE INTO `pur_supplier_payment` (id, payment_no, statement_id, supplier_id, amount, pay_date, pay_method, status, idempotency_key, create_time, update_time, is_deleted) VALUES
  (1, 'PAY20261201001', 1, 1, 12440.00, '2026-12-01', 'TRANSFER', 1, 'PAY-1-20261201', '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
  (2, 'PAY20261205001', 2, 2, 5000.00, '2026-12-05', 'TRANSFER', 1, 'PAY-2-20261205', '2026-12-05 10:00:00', '2026-12-05 10:00:00', 0);

-- STK 批次冻结、冷链、召回
REPLACE INTO `stk_batch_freeze` (id, recall_id, batch_id, batch_no, freeze_status, reason, operator_emp_id, freeze_time, create_time, update_time, is_deleted) VALUES
  (1, 1, 1, 'B20261201001', 1, '供应商召回通知', 1, '2026-12-10 09:00:00', '2026-12-10 09:00:00', '2026-12-10 09:00:00', 0),
  (2, NULL, 2, 'B20261201002', 1, '抽检农残异常', 1, '2026-12-11 10:00:00', '2026-12-11 10:00:00', '2026-12-11 10:00:00', 0),
  (3, 2, 3, 'B20261202001', 0, '复检合格解冻', 1, '2026-12-12 15:00:00', '2026-12-12 15:00:00', '2026-12-12 15:00:00', 0);
REPLACE INTO `stk_cold_chain_record` (id, store_id, device_no, position, batch_id, sku_id, temperature, humidity, temp_min, temp_max, humidity_min, humidity_max, collected_at, alert_flag, alert_type, remark, create_time, update_time, is_deleted) VALUES
  (1, 1, 'DEV-COLD-001', '冷藏库A-01', 1, 1, 3.20, 68.00, 0.00, 8.00, 40.00, 90.00, '2026-12-23 08:00:00', 0, NULL, '正常', '2026-12-23 08:00:00', '2026-12-23 08:00:00', 0),
  (2, 1, 'DEV-COLD-001', '冷藏库A-01', 1, 1, 9.10, 70.00, 0.00, 8.00, 40.00, 90.00, '2026-12-23 09:00:00', 1, 'TEMP_HIGH', '温度越上限', '2026-12-23 09:00:00', '2026-12-23 09:00:00', 0),
  (3, 2, 'DEV-COLD-002', '冷藏库B-02', 2, 2, 2.80, 62.00, 0.00, 8.00, 40.00, 90.00, '2026-12-23 08:30:00', 0, NULL, '正常', '2026-12-23 08:30:00', '2026-12-23 08:30:00', 0),
  (4, 3, 'DEV-COLD-003', '冷藏库C-01', 3, 1, 1.50, 58.00, 0.00, 8.00, 40.00, 90.00, '2026-12-23 08:45:00', 0, NULL, '正常', '2026-12-23 08:45:00', '2026-12-23 08:45:00', 0);
REPLACE INTO `stk_recall` (id, recall_no, batch_id, batch_no, sku_id, store_id, reason, status, affected_order_count, operator_emp_id, remark, create_time, update_time, is_deleted) VALUES
  (1, 'RC20261210001', 1, 'B20261201001', 1, 1, '供应商主动召回', 1, 8, 1, '通知门店下架并冻结批次', '2026-12-10 09:00:00', '2026-12-10 09:00:00', 0),
  (2, 'RC20261212001', 3, 'B20261202001', 1, 1, '抽检异常复检', 2, 2, 1, '复检合格后关闭', '2026-12-12 15:00:00', '2026-12-12 15:00:00', 0);

-- 交易事件 outbox / consume
REPLACE INTO `t_trade_outbox` (id, event_id, idempotency_key, event_type, routing_key, exchange_name, order_no, payload, status, retry_count, next_retry_time, last_error, sent_time, create_time, update_time, is_deleted) VALUES
  (1, 'O20261201001:PAID', 'OUTBOX-O20261201001-PAID', 'ORDER_PAID', 'order.paid', 'fci.trade', 'O20261201001', '{"orderNo":"O20261201001","payNo":"P20261201001","amount":119.80}', 3, 0, NULL, NULL, '2026-12-01 18:02:00', '2026-12-01 18:02:00', '2026-12-01 18:02:00', 0),
  (2, 'O20261201002:PAID', 'OUTBOX-O20261201002-PAID', 'ORDER_PAID', 'order.paid', 'fci.trade', 'O20261201002', '{"orderNo":"O20261201002","payNo":"P20261201002","amount":39.80}', 1, 0, NULL, NULL, '2026-12-01 19:30:00', '2026-12-01 19:30:00', '2026-12-01 19:30:00', 0),
  (3, 'O20261201003:CANCELLED', 'OUTBOX-O20261201003-CANCELLED', 'ORDER_CANCELLED', 'order.cancelled', 'fci.trade', 'O20261201003', '{"orderNo":"O20261201003","reason":"用户取消"}', 0, 0, NULL, NULL, NULL, '2026-12-02 10:00:00', '2026-12-02 10:00:00', 0);
REPLACE INTO `t_trade_event_consume` (id, event_id, consumer, event_type, order_no, consume_status, retry_count, error_msg, consume_time, create_time, update_time) VALUES
  (1, 'O20261201001:PAID', 'stk.order-paid', 'ORDER_PAID', 'O20261201001', 1, 0, NULL, '2026-12-01 18:02:01', '2026-12-01 18:02:01', '2026-12-01 18:02:01'),
  (2, 'O20261201001:PAID', 'crm.order-paid', 'ORDER_PAID', 'O20261201001', 1, 0, NULL, '2026-12-01 18:02:02', '2026-12-01 18:02:02', '2026-12-01 18:02:02'),
  (3, 'O20261201002:PAID', 'stk.order-paid', 'ORDER_PAID', 'O20261201002', 0, 1, '库存锁定记录不存在，等待重试', NULL, '2026-12-01 19:30:01', '2026-12-01 19:30:01');