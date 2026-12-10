-- ============================================================================
-- FCI 智慧零售 · FIN 账务域测试数据（库 fci_retail，表名见 C-PREFIX@1）
-- 依赖：infra/sql/fci_retail_schema.sql 已建 fin_payment / fin_invoice /
--       fin_reconciliation / fin_sku_cost / fin_bi_metric / fin_rpt_daily_sales /
--       fin_rpt_batch_waste / fin_refund_log
-- 导入顺序：SYS→ART→PUR→STK→STORE→OMP→OMS→CRM→FIN（本脚本最后执行）
-- 幂等：固定主键 + INSERT IGNORE，可重复执行
-- 固定主数据：fin_payment id=1 pay_no='P20261201001'、order_id=1、amount=19.80；
--             fin_sku_cost id=1；fin_bi_metric id=1..6
-- ============================================================================

USE fci_retail;

SET NAMES utf8mb4;

REPLACE INTO fin_payment
  (id, pay_no, order_id, store_id, counter_id, member_id, platform_trade_no, pay_channel,
   pay_amount, fee_amount, net_amount, refund_amount, pay_status, idempotent_key,
   request_time, callback_time, callback_json, recon_status, operator_emp_id, create_time)
VALUES
  (1, 'P20261201001', 1, 1, 1, 1, '4200001234202612010001', 2,
   19.80, 0.00, 19.80, 0.00, 2, NULL,
   '2026-12-01 10:00:00', '2026-12-01 10:01:03', '{"trade_state":"SUCCESS"}', 0, 1, '2026-12-01 10:00:00'),
  (2, 'P20261201002', 2, 1, 1, 0, NULL, 1,
   30.00, 0.00, 30.00, 8.00, 4, NULL,
   '2026-12-01 11:00:00', '2026-12-01 11:00:00', NULL, 0, 1, '2026-12-01 11:00:00');

REPLACE INTO fin_invoice
  (id, invoice_no, tax_invoice_no, order_id, member_id, title_type, buyer_name, buyer_tax_no,
   buyer_phone, buyer_email, invoice_type, amount_with_tax, tax_rate, tax_amount, item_json,
   apply_time, issue_time, issue_status, red_invoice_no, pdf_url, operator_emp_id, remark,
   create_time, update_time)
VALUES
  (1, 'INV20261201001', NULL, 1, 1, 1, '张三', NULL, '13800000001', NULL, 1, 19.80, 0.0000, 0.00,
   '[{"name":"红富士苹果","qty":2,"amount":19.80}]',
   '2026-12-01 10:30:00', NULL, 0, NULL, NULL, 1, '电子普票',
   '2026-12-01 10:30:00', '2026-12-01 10:30:00'),
  (2, 'INV20261201002', '044031900011', 2, 0, 2, '果链智联科技有限公司', '91310115MA1K3XYZ9Q',
   '13800138000', 'finance@fci.com', 3, 30.00, 0.0000, 0.00,
   '[{"name":"红富士苹果","qty":2,"amount":30.00}]',
   '2026-12-01 11:00:00', '2026-12-01 11:30:00', 1, NULL,
   'https://fci.com/invoice/20261201/INV20261201002.pdf', 1, '电子专票',
   '2026-12-01 11:00:00', '2026-12-01 11:30:00');

REPLACE INTO fin_reconciliation
  (id, recon_no, recon_date, channel, platform_id, store_id, order_id, order_no,
   platform_trade_no, trade_time, platform_amount, system_amount, platform_fee, diff_amount,
   match_status, match_method, time_window_minutes, idempotent_flag, pool_enter_time, resolve_time,
   handler_emp_id, credit_limit_hit, remark, create_time, update_time)
VALUES
  (1, 'RE20261201WECHAT0009', '2026-12-01', 'WECHAT', 1, 1, 1, 'P20261201001',
   '4200001234202612010001', '2026-12-01 10:00:00', 19.80, 0.00, 0.00, 0.00,
   0, NULL, 30, 0, NULL, NULL, NULL, 0, '待匹配', '2026-12-01 12:00:00', '2026-12-01 12:00:00'),
  (2, 'RE20261201WECHAT0010', '2026-12-01', 'WECHAT', 1, 1, NULL, 'P20261201999',
   NULL, '2026-12-01 13:00:00', 9.90, 0.00, 0.00, 0.00,
   0, NULL, 30, 0, NULL, NULL, NULL, 0, '平台单边待匹配', '2026-12-01 12:30:00', '2026-12-01 12:30:00');

REPLACE INTO fin_sku_cost
  (id, sku_id, store_id, batch_id, cost_type, cost_price, prev_cost_price, change_reason,
   ref_no, effective_date, approval_id, create_time, update_time)
VALUES
  (1, 1, 1, 1, 1, 6.80, NULL, '采购到货', NULL, '2026-12-01', NULL,
   '2026-12-01 09:00:00', '2026-12-01 09:00:00'),
  (2, 1, 1, 2, 2, 7.20, 6.80, '产地涨价', 'GR20261201002', '2026-12-02', NULL,
   '2026-12-02 09:00:00', '2026-12-02 09:00:00');

REPLACE INTO fin_bi_metric
  (id, metric_code, metric_name, metric_type, calc_formula, unit, dim_json, source_tables,
   refresh_freq, owner_dept, version, status, create_time, update_time)
VALUES
  (1, 'BI001', '销售额', 'SALES', 'SUM(oms_order.received_amount) 按营业日/门店/渠道汇总', '元',
   '["store","region","channel","time"]', 'oms_order,oms_order_item,fin_payment', 'DAILY', '财务部', 1, 1,
   '2026-12-01 09:00:00', '2026-12-01 09:00:00'),
  (2, 'BI002', '损耗率', 'WASTE', 'SUM(stk_waste_record.waste_amount)/SUM(批次入库成本)', '%',
   '["store","category","sku","batch"]', 'stk_waste_record,stk_batch,fin_sku_cost', 'DAILY', '运营部', 1, 1,
   '2026-12-01 09:00:00', '2026-12-01 09:00:00'),
  (3, 'BI003', '库存周转天数', 'STOCK', '平均在库金额/日均销售成本', '天',
   '["store","category","sku"]', 'stk_inventory,stk_batch,fin_rpt_daily_sales', 'DAILY', '运营部', 1, 1,
   '2026-12-01 09:00:00', '2026-12-01 09:00:00'),
  (4, 'BI004', '缺货率', 'STOCKOUT', '线上缺货关闭订单数/有效订单数', '%',
   '["store","channel","sku"]', 'oms_order,stk_inventory_lock,omp_channel_alloc', 'HOURLY', '运营部', 1, 1,
   '2026-12-01 09:00:00', '2026-12-01 09:00:00'),
  (5, 'BI005', '会员复购率', 'MEMBER', '90天内下单≥2次会员数/活跃会员数', '%',
   '["store","member"]', 'oms_order,crm_member', 'WEEKLY', '会员部', 1, 1,
   '2026-12-01 09:00:00', '2026-12-01 09:00:00'),
  (6, 'BI006', '坏果赔付率', 'PROFIT', 'SUM(oms_compensation.comp_amount)/SUM(销售额)', '%',
   '["store","supplier","sku"]', 'oms_compensation,oms_after_sale_ticket,oms_order', 'DAILY', '财务部', 1, 1,
   '2026-12-01 09:00:00', '2026-12-01 09:00:00');

REPLACE INTO fin_rpt_daily_sales
  (id, stat_date, store_id, region, channel, sku_id, category_id, brand_id, sale_qty, net_weight,
   sale_amount, discount_amount, cost_amount, gross_profit, order_count, member_count,
   new_member_count, waste_amount, etl_time, metric_version, create_time, update_time)
VALUES
  (1, '2026-12-01', 1, '华东', 1, 1, 1, 1, 2.000, 2.000,
   19.80, 0.00, 12.00, 7.80, 1, 1, 0, 0.00,
   '2026-12-01 23:00:00', 1, '2026-12-01 23:00:00', '2026-12-01 23:00:00'),
  (2, '2026-12-01', 1, '华东', 2, 1, 1, 1, 1.000, 1.000,
   9.90, 0.00, 6.00, 3.90, 1, 0, 1, 0.00,
   '2026-12-01 23:00:00', 1, '2026-12-01 23:00:00', '2026-12-01 23:00:00');

REPLACE INTO fin_rpt_batch_waste
  (id, stat_date, store_id, batch_id, sku_id, supplier_id, in_qty, sold_qty, waste_qty,
   stock_qty, waste_amount, loss_ratio, stock_age_days, turnover_days, remaining_days,
   expire_qty, etl_time, metric_version, create_time, update_time)
VALUES
  (1, '2026-12-01', 1, 1, 1, 1, 100.000, 98.000, 2.000,
   0.000, 12.00, 0.0200, 1, 1.00, 5,
   0.000, '2026-12-01 23:00:00', 1, '2026-12-01 23:00:00', '2026-12-01 23:00:00'),
  (2, '2026-12-02', 1, 2, 1, 1, 50.000, 45.000, 5.000,
   0.000, 25.00, 0.1000, 2, 1.20, 3,
   1.000, '2026-12-02 23:00:00', 1, '2026-12-02 23:00:00', '2026-12-02 23:00:00');

REPLACE INTO fin_refund_log
  (id, pay_id, pay_no, refund_no, refund_amount, idempotent_key, reason, refund_status, create_time)
VALUES
  (1, 2, 'P20261201002', 'R20261201001', 5.00, 'R2-1-1', '部分退货', 1, '2026-12-01 13:00:00'),
  (2, 2, 'P20261201002', 'R20261201002', 3.00, 'R2-1-2', '质量问题', 1, '2026-12-01 14:00:00');