-- fci-pur 采购域测试数据（契约 C-SEED@1，按 SYS→ART→PUR 顺序导入）
-- 前提：fci_retail 已按新表名重建；本脚本只写 pur_* 表，跨域引用仅用固定 ID：
--   employee_employee id=1/2（创建人、验收人）、store_store id=1（收货门店）、art_sku id=1（采购 SKU）
-- 幂等：固定主键 + INSERT IGNORE，重复执行不产生主键/唯一键冲突
USE fci_retail;

-- 供应商档案：id=1 为跨域固定主数据（下单与验收默认引用）
REPLACE INTO pur_supplier
(id, supplier_code, supplier_name, supplier_type, contact_person, contact_phone, tax_no, main_origin,
 credit_days, quote_discount, qualification_expire_date, cooperation_score, coop_status, audit_status, remark, create_time)
VALUES
(1, 'SUP-0001', '果源供应商', 1, '王建国', '13800000001', '91510181MA6C1234X5', '四川都江堰',
 15, 0.9500, '2030-06-30', 92.50, 1, 1, '中心仓主供，夏季果品为主', '2026-12-01 10:00:00'),
(2, 'SUP-0002', '都江堰猕猴桃合作社', 1, '李秀兰', '13800000002', '91510181MA6C5678Y6', '四川都江堰',
 30, 0.9200, '2030-12-31', 88.00, 0, 1, '暂停合作，待重新评估', '2026-12-01 10:00:00');

-- 供应商证照：id=1 合格证（检验检疫证明）为固定主数据；三件套齐全以满足 BR-09 索证校验
REPLACE INTO pur_supplier_certificate
(id, supplier_id, cert_type, cert_no, issue_org, valid_from, valid_to, file_url,
 verify_status, warn_days, last_check_date, create_time)
VALUES
(1, 1, 'QUARANTINE', 'JY-510181-2026-001', '都江堰市农业农村局', '2026-01-01', '2030-12-31',
 'oss://cert/quarantine-001.jpg', 1, 30, '2026-11-01', '2026-12-01 10:00:00'),
(2, 1, 'BUSINESS_LICENSE', 'BL-91510181-2026-01', '都江堰市市场监督管理局', '2026-01-01', '2030-06-30',
 'oss://cert/business-license-001.jpg', 1, 30, '2026-11-01', '2026-12-01 10:00:00'),
(3, 1, 'FOOD_LICENSE', 'SP-510181-2026-001', '都江堰市市场监督管理局', '2026-01-01', '2030-06-30',
 'oss://cert/food-license-001.jpg', 1, 30, '2026-11-01', '2026-12-01 10:00:00');

-- 采购订单：id=1 已下达（供验收示例与详情查询），id=2 待审批（供关闭/作废示例）
REPLACE INTO pur_purchase_order
(id, po_no, supplier_id, store_id, order_type, suggest_source, expect_arrive_date, arrive_window,
 total_amount, tax_amount, freight_amount, arrived_amount, credit_days, approval_id, creator_emp_id,
 status, cancel_reason, create_time)
VALUES
(1, 'PO20261208001', 1, 1, 1, '安全库存', '2026-12-09', '05:00-07:00',
 3600.00, 414.00, 0.00, 2340.00, 15, NULL, 1, 2, NULL, '2026-12-01 10:00:00'),
(2, 'PO20261201001', 1, 1, 2, '季节销量', '2026-12-02', '06:00-08:00',
 1000.00, 115.00, 50.00, 0.00, 15, 9001, 2, 1, NULL, '2026-12-01 10:00:00');

-- 采购明细：唯一键 (po_id, sku_id, grade_required)
REPLACE INTO pur_purchase_order_item
(id, po_id, sku_id, grade_required, purchase_qty, tax_price, no_tax_price, amount,
 arrived_qty, rejected_qty, last_arrive_time, create_time)
VALUES
(1, 1, 1, 'A', 300.000, 12.00, 10.62, 3600.00, 200.000, 0.000, '2026-12-09 06:30:00', '2026-12-01 10:00:00'),
(2, 2, 1, 'B', 100.000, 10.00, 8.85, 1000.00, 0.000, 0.000, NULL, '2026-12-01 10:00:00');

-- 到货验收单：id=1 合格入库（详情示例），id=2 待验收
REPLACE INTO pur_goods_receipt
(id, receipt_no, po_id, store_id, supplier_id, arrive_time, vehicle_no, cold_chain_temp,
 total_gross_weight, total_tare_weight, total_net_weight, total_amount, cert_check_status, status,
 reject_reason, operator_emp_id, approver_emp_id, create_time)
VALUES
(1, 'GR20261209001', 1, 1, 1, '2026-12-09 05:30:00', '川A12345', 4.50,
 230.000, 20.000, 200.000, 2340.00, 1, 1, NULL, 1, NULL, '2026-12-01 10:00:00'),
(2, 'GR20261209002', 2, 1, 1, '2026-12-02 06:00:00', '川A12345', 4.80,
 105.000, 5.000, 100.000, 0.00, 1, 0, NULL, 2, NULL, '2026-12-01 10:00:00');

-- 验收定级明细：净重 = 毛重 - 皮重（BR-02），batch_id 为入库批次（STK 域，样例可为空）
REPLACE INTO pur_receipt_item
(id, receipt_id, sku_id, grade, gross_weight, tare_weight, net_weight, deduction_weight,
 qualified_ratio, unit_price, amount, batch_id, reject_weight, issue_type, create_time)
VALUES
(1, 1, 1, 'A', 210.000, 10.000, 200.000, 5.000,
 0.9500, 12.00, 2340.00, NULL, 0.000, '', '2026-12-01 10:00:00'),
(2, 2, 1, 'B', 105.000, 5.000, 100.000, 0.000,
 0.9800, 10.00, 1000.00, NULL, 0.000, '', '2026-12-01 10:00:00');