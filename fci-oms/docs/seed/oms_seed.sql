-- fci-oms 订单域测试数据（C-SEED@1）
-- 依赖前置模块主数据：store_store.id=1、crm_member.id=1、art_sku.id=1、stk_batch.id=1、pur_supplier.id=1、employee_employee.id=1
SET NAMES utf8mb4;
-- 幂等：重复执行使用 INSERT IGNORE，固定主键

USE fci_retail;

-- 订单主表：id=1 为跨模块固定主数据（order_no='O20261201001', store_id=1, member_id=1）
REPLACE INTO oms_order
(id, order_no, member_id, store_id, platform_id, channel, order_type, status, pay_status,
 goods_amount, discount_amount, freight_amount, pack_amount, receivable_amount, received_amount,
 member_coupon_id, points_used, points_gained, promise_arrive_time, arrive_time, finish_time, expire_pay_time,
 cancel_reason, receiver_name, receiver_phone, receiver_address, delivery_distance_km, pickup_code,
 invoice_status, remark, version, create_time, update_time, is_deleted)
VALUES
(1, 'O20261201001', 1, 1, 0, 1, 1, 1, 2, 19.80, 0.00, 0.00, 0.00, 19.80, 19.80,
 NULL, 0, 0, '2026-12-01 11:00:00', NULL, NULL, '2026-12-01 10:10:00',
 NULL, '张三', '13800000001', '中心店自提柜', NULL, '123456', 0, '正常订单', 0,
 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 'O20261201002', 1, 1, 0, 1, 2, 5, 2, 19.80, 0.00, 0.00, 0.00, 19.80, 19.80,
 NULL, 0, 0, '2026-12-01 12:00:00', NULL, NULL, '2026-12-01 10:40:00',
 NULL, '李四', '13800000002', '中心店自提柜', NULL, '654321', 0, '待自提订单', 0,
 '2026-12-01 10:30:00', '2026-12-01 10:30:00', 0),
(3, 'O20261201003', 1, 1, 0, 2, 3, 6, 2, 19.80, 0.00, 0.00, 0.00, 19.80, 19.80,
 NULL, 0, 19, NULL, '2026-12-01 09:10:00', '2026-12-01 09:10:00', NULL,
 NULL, '张三', '13800000001', '店内消费', NULL, NULL, 0, '已完成订单', 0,
 '2026-12-01 09:00:00', '2026-12-01 09:10:00', 0);

-- 订单明细：id=1 固定主数据（order_id=1, sku_id=1, qty=2）
REPLACE INTO oms_order_item
(id, order_id, line_no, sku_id, batch_id, product_name_snap, sku_code_snap, spec_json_snap,
 weigh_type, qty, est_net_weight, net_weight, tare_weight, unit_price, origin_price, discount_type,
 discount_amount, pay_amount, cost_amount, return_qty, return_amount, sub_status, replace_sku_id,
 create_time, update_time, is_deleted)
VALUES
(1, 1, 1, 1, 1, '红富士苹果', 'FRUIT01001', '{"规格":"5斤装"}',
 2, 2.000, 2.000, 2.000, 0.020, 9.90, 12.90, 1,
 0.00, 19.80, 12.00, 0.000, 0.00, 0, NULL,
 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 2, 1, 1, 1, '红富士苹果', 'FRUIT01001', '{"规格":"5斤装"}',
 2, 2.000, 2.000, 2.000, 0.020, 9.90, 12.90, 1,
 0.00, 19.80, 12.00, 0.000, 0.00, 0, NULL,
 '2026-12-01 10:30:00', '2026-12-01 10:30:00', 0),
(3, 2, 2, 1, 1, '红富士苹果', 'FRUIT01001', '{"规格":"5斤装"}',
 2, 1.000, 1.000, 1.000, 0.020, 9.90, 12.90, 1,
 0.00, 9.90, 6.00, 0.000, 0.00, 0, NULL,
 '2026-12-01 10:30:00', '2026-12-01 10:30:00', 0);

-- 订单优惠明细
REPLACE INTO oms_order_discount
(id, order_id, discount_seq, discount_type, ref_no, base_amount, discount_amount, priority,
 stack_flag, rule_snapshot_json, rejected_flag, reject_reason, create_time, update_time, is_deleted)
VALUES
(1, 1, 1, 2, 'MEMBER20261201', 19.80, 0.00, 1, 0, '{"rule":"会员价"}', 0, NULL,
 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 1, 2, 3, 'C20261201001', 19.80, 0.00, 2, 1, '{"rule":"满20减0"}', 0, NULL,
 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(3, 2, 1, 1, 'MEMBER20261201', 19.80, 0.00, 1, 0, '{"rule":"会员价"}', 0, NULL,
 '2026-12-01 10:30:00', '2026-12-01 10:30:00', 0);

-- 订单状态流转日志
REPLACE INTO oms_order_status_log
(id, order_id, order_no, from_status, to_status, event, operator_type, operator_id, remark, create_time)
VALUES
(1, 1, 'O20261201001', NULL, 0, 'ORDER_CREATED', 3, NULL, '创建订单', '2026-12-01 10:00:00'),
(2, 1, 'O20261201001', 0, 1, 'PAY_SUCCESS', 4, NULL, '支付成功', '2026-12-01 10:02:00'),
(3, 2, 'O20261201002', NULL, 5, 'PICKUP_READY', 3, 1, '待自提', '2026-12-01 10:30:00'),
(4, 3, 'O20261201003', NULL, 6, 'ORDER_FINISHED', 3, 1, '店内消费完成', '2026-12-01 09:10:00');

-- 拣货任务
REPLACE INTO oms_pick_task
(id, task_no, order_id, store_id, picker_emp_id, checker_emp_id, wave_no, pick_route,
 shortage_flag, shortage_json, reweigh_diff_amount, need_customer_confirm, start_time, finish_time,
 status, create_time, update_time, is_deleted)
VALUES
(1, 'PT20261201001', 1, 1, 1, 1, 'W20261201001', 'A1-A2-B1',
 0, NULL, 0.00, 0, '2026-12-01 10:05:00', NULL,
 1, '2026-12-01 10:03:00', '2026-12-01 10:05:00', 0),
(2, 'PT20261201002', 2, 1, NULL, NULL, 'W20261201001', 'A1-B2',
 0, NULL, 0.00, 0, NULL, '2026-12-01 10:40:00',
 3, '2026-12-01 10:35:00', '2026-12-01 10:40:00', 0),
(3, 'PT20261201003', 1, 1, 1, 1, 'W20261201003', 'A1-A2',
 0, NULL, 0.00, 0, NULL, NULL,
 0, '2026-12-01 10:50:00', '2026-12-01 10:50:00', 0);

-- 配送单
REPLACE INTO oms_delivery_order
(id, delivery_no, order_id, store_id, platform_id, area_id, delivery_type, rider_name, rider_phone,
 rider_emp_id, package_no, distance_km, promise_arrive_time, dispatch_time, pickup_time, arrive_time,
 sign_status, overtime_minutes, delivery_fee, abnormal_reason, status, create_time, update_time, is_deleted)
VALUES
(1, 'D20261201001', 1, 1, 1, 1, 1, '王五', '138****0005',
 1, 'DF20261201001', 2.50, '2026-12-01 11:00:00', '2026-12-01 10:05:00', '2026-12-01 10:10:00', NULL,
 0, 0, 5.00, NULL, 3, '2026-12-01 10:00:00', '2026-12-01 10:05:00', 0),
(2, 'D20261201002', 2, 1, 1, 1, 3, NULL, NULL,
 NULL, NULL, NULL, '2026-12-01 12:00:00', NULL, NULL, NULL,
 1, 0, 0.00, NULL, 4, '2026-12-01 10:31:00', '2026-12-01 11:00:00', 0);

-- 售后工单
REPLACE INTO oms_after_sale_ticket
(id, ticket_no, order_id, order_item_id, member_id, store_id, batch_id, supplier_id, type, source_channel,
 apply_reason, issue_ratio, evidence_json, expect_amount, approved_amount, final_amount, fast_track_flag,
 member_credit_score, deadline, handler_emp_id, approval_id, visit_result, responsibility, status,
 create_time, update_time, is_deleted)
VALUES
(1, 'AS20261201001', 1, 1, 1, 1, 1, 1, 3, 1,
 '苹果有压伤', 0.3000, '{"images":[]}', 19.80, 5.00, 5.00, 0,
 80, '2026-12-02 10:00:00', 1, NULL, '顾客接受赔付', 'SUPPLIER', 3,
 '2026-12-01 10:00:00', '2026-12-01 11:00:00', 0),
(2, 'AS20261201002', 2, 3, 1, 1, NULL, NULL, 2, 1,
 '不想要了', NULL, NULL, 19.80, NULL, 0.00, 0,
 90, '2026-12-02 11:00:00', NULL, NULL, NULL, NULL, 0,
 '2026-12-01 10:40:00', '2026-12-01 10:40:00', 0);

-- 退款流水
REPLACE INTO oms_refund_record
(id, refund_no, ticket_id, order_id, pay_id, member_id, refund_amount, refund_channel, idempotent_key,
 platform_refund_no, coupon_returned, points_deducted, refund_status, apply_time, finish_time, fail_reason,
 create_time, update_time, is_deleted)
VALUES
(1, 'RF20261201001', 1, 1, 1, 1, 19.80, 1, 'IDEM-ORDER1-TICKET1-0001',
 'PAYRF20261201001', 0, 0, 2, '2026-12-01 11:00:00', '2026-12-01 11:00:00', '支付平台超时',
 '2026-12-01 11:00:00', '2026-12-01 11:00:00', 0),
(2, 'RF20261201002', 2, 2, 2, 1, 19.80, 1, 'IDEM-ORDER2-TICKET2-0001',
 NULL, 0, 0, 0, '2026-12-01 10:45:00', NULL, NULL,
 '2026-12-01 10:45:00', '2026-12-01 10:45:00', 0);

-- 赔付/补偿单
REPLACE INTO oms_compensation
(id, comp_no, ticket_id, order_id, member_id, comp_type, comp_amount, coupon_id, member_coupon_id,
 points, reason_code, standard_amount, diff_from_standard, approval_id, operator_emp_id, occur_time,
 status, create_time, update_time, is_deleted)
VALUES
(1, 'CP20261201001', 1, 1, 1, 1, 5.00, NULL, NULL,
 0, 'BAD_FRUIT', 5.00, 0.00, NULL, 1, '2026-12-01 11:00:00',
 1, '2026-12-01 11:00:00', '2026-12-01 11:00:00', 0),
(2, 'CP20261201002', 2, 2, 1, 4, 0.00, NULL, NULL,
 100, 'TIMEOUT', 0.00, 0.00, NULL, 1, '2026-12-01 10:50:00',
 0, '2026-12-01 10:50:00', '2026-12-01 10:50:00', 0);