-- ═══════════ STORE 门店域测试数据（C-SEED@1 store 部分）═══════════
SET NAMES utf8mb4;
-- 幂等：固定主键 + INSERT IGNORE；固定主数据 store_store.id = 1（store_code='S001'）供跨模块引用。
-- 导入顺序：SYS → ART → PUR → STK → STORE → OMP → OMS → CRM → FIN。
USE fci_retail;

-- 门店档案
REPLACE INTO store_store
(id, store_code, store_name, region, address, longitude, latitude, contact_phone, store_type, area_m2,
 business_hours, open_date, manager_emp_id, supports_delivery, supports_pickup, status,
 create_time, update_time, is_deleted)
VALUES
(1, 'S001', '中心店', '华南', '桂林市中山中路1号', 116.400000, 39.900000, '0773-1234567', 1, 120.00,
 '07:30-22:00', '2026-01-01', 1, 1, 1, 1,
 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 'S002', '城南店', '华南', '桂林市中山南路2号', 116.410000, 39.910000, '0773-7654321', 1, 90.00,
 '08:00-21:30', '2026-02-01', 6, 1, 0, 1,
 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(3, 'S003', '城北店', '成都', '成都市成华区城北大道 88 号', NULL, NULL, NULL, 1, NULL,
 NULL, NULL, 7, 1, 1, 1,
 '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0);

-- 门店证照
REPLACE INTO store_store_license
(id, store_id, license_type, license_no, issue_org, valid_from, valid_to, file_url, verify_status,
 last_check_date, regulator_check_date, warn_days, create_time, update_time, is_deleted)
VALUES
(1, 1, 'FOOD', 'JY1234567890', '桂林市市场监督管理局', '2026-01-01', '2027-12-31',
 '/files/license/food-1.pdf', 1, '2026-11-01', '2026-10-15', 60,
 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 1, 'BUSINESS', 'BL1234567890', '桂林市市场监督管理局', '2026-01-01', '2028-12-31',
 '/files/license/business-1.pdf', 1, '2026-11-01', '2026-10-15', 60,
 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 食安台账
REPLACE INTO store_food_safety_ledger
(id, store_id, ledger_type, biz_date, sku_id, batch_id, record_json, operator_emp_id, checker_emp_id,
 check_result, attachment_url, create_time, update_time, is_deleted)
VALUES
(1, 1, 'INBOUND', '2026-12-01', 1, 1, '{"supplier":"果源供应商","temperature":4.5}', 1, 2,
 1, '/files/ledger/inbound-1.jpg', '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 1, 'TEMP', '2026-12-02', 1, 1, '{"temperature":3.8,"humidity":65}', 2, 1,
 1, '/files/ledger/temp-1.jpg', '2026-12-02 09:00:00', '2026-12-02 09:00:00', 0);

-- 收银台与设备
REPLACE INTO store_counter
(id, store_id, counter_code, counter_name, counter_type, device_no, scale_no, printer_no,
 offline_capable, status, create_time, update_time, is_deleted)
VALUES
(1, 1, 'A01', '一号收银台', 1, 'POS001', 'SC001', 'PR001', 0, 1,
 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 1, 'A02', '二号收银台', 1, 'POS002', 'SC002', 'PR002', 1, 1,
 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 收银台班次岗位表
REPLACE INTO store_counter_shift
(id, counter_id, store_id, shift_date, shift_time, cashier_emp_id, scheduled_by, status,
 create_time, update_time, is_deleted)
VALUES
(1, 1, 1, '2026-12-01', '早班', 1, 1, 0,
 '2026-12-01 08:00:00', '2026-12-01 08:00:00', 0),
(2, 1, 1, '2026-12-01', '中班', 2, 1, 0,
 '2026-12-01 08:00:00', '2026-12-01 08:00:00', 0);

-- 收银员排班明细表
REPLACE INTO store_cashier_shift_detail
(id, cashier_emp_id, counter_id, shift_date, shift_time, shift_start, shift_end, start_cash, remark,
 create_time, update_time, is_deleted)
VALUES
(1, 1, 1, '2026-12-01', '早班', '2026-12-01 08:00:00', '2026-12-01 14:00:00', 500.00, '正常开班',
 '2026-12-01 08:00:00', '2026-12-01 08:00:00', 0),
(2, 2, 1, '2026-12-01', '中班', '2026-12-01 14:00:00', '2026-12-01 20:00:00', 500.00, '正常开班',
 '2026-12-01 14:00:00', '2026-12-01 14:00:00', 0);

-- 交接班记录
REPLACE INTO store_shift_handover
(id, store_id, counter_id, shift_date, shift_time, from_emp_id, to_emp_id, handover_cash, sale_amount,
 cash_amount, diff_amount, ticket_no_list, checker_emp_id, sign_time, status,
 create_time, update_time, is_deleted)
VALUES
(1, 1, 1, '2026-12-01', '早班', 1, 2, 3000.00, 5000.00, 3000.00, 0.00, '', 2,
 '2026-12-01 14:00:00', 1, '2026-12-01 14:00:00', '2026-12-01 14:00:00', 0),
(2, 1, 1, '2026-12-01', '中班', 2, 1, 3200.00, 4200.00, 3200.00, 0.00, '', 1,
 '2026-12-01 20:00:00', 1, '2026-12-01 20:00:00', '2026-12-01 20:00:00', 0);

-- 称重与复秤记录（只追加，无 update_time / is_deleted）
REPLACE INTO store_weighing_record
(id, weigh_no, store_id, counter_id, order_id, order_item_id, sku_id, batch_id, weigh_source,
 gross_weight, tare_weight, net_weight, unit_price, calc_amount, diff_amount, diff_flag,
 scale_no, operator_emp_id, approval_id, create_time)
VALUES
(1, 'W20261201001', 1, 1, 1, 1, 1, 1, 1, 1.500, 0.200, 1.300, 9.90, 25.74, 0.00, 0,
 'SC001', 1, NULL, '2026-12-01 10:00:00'),
(2, 'W20261201002', 1, 1, 1, 2, 1, 1, 1, 2.000, 0.100, 1.900, 9.90, 37.62, 0.00, 0,
 'SC001', 1, NULL, '2026-12-01 10:05:00');

-- 日结单与长短款核对
REPLACE INTO store_daily_settlement
(id, store_id, counter_id, biz_date, order_count, receivable_amount, received_amount, cash_amount,
 wechat_amount, alipay_amount, platform_amount, refund_amount, diff_amount, diff_level, diff_reason,
 cashier_emp_id, checker_emp_id, approval_id, sign_url, status, create_time, update_time, is_deleted)
VALUES
(1, 1, 1, '2026-12-01', 10, 198.00, 198.00, 98.00, 100.00, 0.00, 0.00, 0.00, 0.00, 1, '平账',
 1, 2, NULL, '/files/settlement/20261201-a01.png', 1,
 '2026-12-01 22:00:00', '2026-12-01 22:00:00', 0),
(2, 1, 0, '2026-12-01', 20, 396.00, 395.50, 196.00, 199.50, 0.00, 0.00, 0.00, -0.50, 1, '找零误差',
 1, 2, NULL, '/files/settlement/20261201-all.png', 1,
 '2026-12-01 22:30:00', '2026-12-01 22:30:00', 0);

-- 店内预订与定金锁货
REPLACE INTO store_reservation
(id, book_no, store_id, member_id, sku_id, batch_id, reserve_qty, total_amount, deposit_amount,
 balance_amount, pickup_deadline, pickup_code, order_id, status, create_time, update_time, is_deleted)
VALUES
(1, 'R20261201001', 1, 1, 1, 1, 2.000, 100.00, 20.00, 80.00, '2026-12-10 18:00:00', 'P001', 1, 1,
 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 'R20261201002', 1, 1, 1, 1, 1.000, 50.00, 10.00, 40.00, '2026-12-11 18:00:00', 'P002', NULL, 2,
 '2026-12-01 11:00:00', '2026-12-01 11:00:00', 0);