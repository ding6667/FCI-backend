-- ============================================================================
-- FCI 智慧零售 · CRM 会员经营与促销测试数据（crm_seed.sql）
-- 统一库 fci_retail，表名按模块前缀 crm_*；固定主键，INSERT IGNORE 幂等，可重复导入。
-- 导入顺序：SYS→ART→PUR→STK→STORE→OMP→OMS→CRM→FIN，本脚本只写 CRM 表。
-- ============================================================================

USE fci_retail;
SET NAMES utf8mb4;

-- 会员等级配置：id=1 为跨模块引用的基准等级
REPLACE INTO crm_member_level_config
  (id, level_code, level_name, discount_rate, threshold_growth, points_rate, birthday_bonus_json,
   free_freight_threshold, valid_from, status, create_time, update_time, is_deleted) VALUES
  (1, 'NORMAL', '普通会员', 1.0000, 0, 1.0000, '{"coupon":false}', 99.00, '2026-01-01', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
  (2, 'SILVER', '银卡会员', 0.9500, 300, 1.0000, '{"coupon":false}', 88.00, '2026-01-01', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
  (3, 'GOLD', '金卡会员', 0.9000, 800, 1.2000, '{"coupon":true,"discount":0.1000}', 68.00, '2026-01-01', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
  (4, 'PLATINUM', '铂金会员', 0.8500, 2000, 1.5000, '{"coupon":true,"discount":0.1500}', 58.00, '2026-01-01', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 会员档案：id=1 为固定主数据（phone=13800000001）
REPLACE INTO crm_member
  (id, member_no, phone, nickname, real_name, gender, birthday, level_code, points_balance, points_total,
   growth_value, register_channel, register_store_id, register_time, last_order_time, order_count, total_amount,
   credit_score, anonymized_flag, status, remark, create_time, update_time, is_deleted) VALUES
  (1, 'M80000001', '13800000001', '测试会员', '张会员', 1, '1995-06-18', 'GOLD', 620, 2380, 980, 'POS', 1,
   '2026-03-01 10:20:30', '2026-12-01 18:05:00', 42, 3650.50, 80, 0, 1, '门店大客户',
   '2026-03-01 10:20:30', '2026-12-01 18:05:00', 0),
  (2, 'M80000002', '13800000002', '李小红', '李小红', 2, '1998-03-12', 'NORMAL', 120, 120, 50, 'STORE', 1,
   '2026-06-01 11:00:00', '2026-11-20 19:30:00', 6, 880.00, 72, 0, 1, NULL,
   '2026-06-01 11:00:00', '2026-11-20 19:30:00', 0),
  (3, 'M80000003', '13800000003', '王小蓝', '王小蓝', 2, '2000-09-09', 'SILVER', 260, 260, 320, 'MP', NULL,
   '2026-07-15 09:10:00', '2026-11-28 12:00:00', 12, 1680.00, 75, 0, 1, NULL,
   '2026-07-15 09:10:00', '2026-11-28 12:00:00', 0);

-- 积分流水：事实表，流水与会员余额缓存保持口径一致
REPLACE INTO crm_points_record
  (id, member_id, change_type, points_change, before_balance, after_balance, source, ref_no, amount_base,
   expire_date, operator_emp_id, approval_id, remark, create_time) VALUES
  (1, 1, 1, 128, 492, 620, 'ORDER', 'O20261201001', 128.00, '2027-12-01', NULL, NULL, '订单消费获积分', '2026-12-01 10:00:00'),
  (2, 2, 5, 100, 20, 120, 'MANUAL', 'MANUAL20261201001', NULL, NULL, 1, NULL, '老会员关怀补赠', '2026-12-01 10:00:00');

-- 优惠券模板：id=2 的券被会员持券行引用，作核销默认示例
REPLACE INTO crm_coupon
  (id, coupon_no, coupon_name, coupon_type, discount_amount, discount_rate, threshold_amount, scope_type,
   scope_json, valid_type, valid_from, valid_to, valid_days, total_num, issued_num, used_num,
   per_member_limit, stackable, channel_limit, promo_id, cost_bearer, approval_id, status,
   create_time, update_time, is_deleted) VALUES
  (1, 'C20261201001', '满99减15券', 1, 15.00, NULL, 99.00, 1, '{"categoryIds":[3,5]}', 2, NULL, NULL, 30,
   1000, 320, 57, 1, 0, 'APP,POS', NULL, 'MERCHANT', NULL, 1, '2026-12-01 09:00:00', '2026-12-01 09:00:00', 0),
  (2, 'C20261201002', '满88减10券', 1, 10.00, NULL, 88.00, 1, NULL, 2, NULL, NULL, 30,
   500, 10, 2, 5, 0, 'APP,POS', NULL, 'MERCHANT', NULL, 1, '2026-12-01 09:00:00', '2026-12-01 09:00:00', 0);

-- 会员持券实例：id=1 券码为核销/确认/退券默认参数
REPLACE INTO crm_member_coupon
  (id, member_id, coupon_id, coupon_code, receive_time, receive_channel, valid_from, valid_to, use_time,
   order_id, verify_store_id, verify_emp_id, discount_amount, status, rollback_reason,
   create_time, update_time, is_deleted) VALUES
  (1, 1, 2, 'MC202612090001', '2026-12-09 10:00:00', 'STORE', '2026-12-09 10:00:00', '2027-01-08 10:00:00', NULL,
   NULL, NULL, NULL, NULL, 0, NULL, '2026-12-09 10:00:00', '2026-12-09 10:00:00', 0),
  (2, 2, 2, 'MC202612090002', '2026-12-09 10:00:00', 'MKT', '2026-12-09 10:00:00', '2027-01-08 10:00:00', NULL,
   NULL, NULL, NULL, NULL, 0, NULL, '2026-12-09 10:00:00', '2026-12-09 10:00:00', 0);

-- 标签定义与会员标签快照：tag_id=1 供人群圈选与打标签默认参数
REPLACE INTO crm_tag
  (id, tag_code, tag_name, tag_type, calc_rule_json, refresh_freq, source, status,
   create_time, update_time, is_deleted) VALUES
  (1, 'RFM_HIGH_VALUE', '高价值客户', 3, '{"rDays":30,"fMin":3,"mMin":500}', 'DAILY', 'ORDER', 1,
   '2026-12-01 09:00:00', '2026-12-01 09:00:00', 0),
  (2, 'CATEGORY_BERRY', '浆果偏好', 4, '{"categoryIds":[3]}', 'WEEKLY', 'ORDER', 1,
   '2026-12-01 09:00:00', '2026-12-01 09:00:00', 0);

REPLACE INTO crm_member_tag
  (id, member_id, tag_id, tag_value, score, calc_date, source, create_time, update_time, is_deleted) VALUES
  (1, 1, 1, 'HIGH', 0.8850, '2026-12-09', 'MANUAL', '2026-12-09 08:00:00', '2026-12-09 08:00:00', 0),
  (2, 2, 1, 'HIGH', 0.8200, '2026-12-09', 'MANUAL', '2026-12-09 08:00:00', '2026-12-09 08:00:00', 0),
  (3, 3, 1, 'MID', 0.6500, '2026-12-09', 'MANUAL', '2026-12-09 08:00:00', '2026-12-09 08:00:00', 0);

-- 触达任务：id=1 为可启动/统计的示例任务
REPLACE INTO crm_outreach_task
  (id, task_no, task_name, crowd_type, tag_id, crowd_json, member_count, channel, coupon_id, template_content,
   plan_time, budget_amount, approval_id, operator_emp_id, status, create_time, update_time, is_deleted) VALUES
  (1, 'OT20261209001', '双十二高价值会员回馈', 1, 1, NULL, 3, 'SMS', 1,
   '尊敬的{nickname}，您有一张满99减15券待领取', '2026-12-12 09:00:00', 500.00, NULL, 1, 0,
   '2026-12-09 09:00:00', '2026-12-09 09:00:00', 0),
  (2, 'OT20261201002', '新客唤醒计划', 2, NULL, '{"memberIds":[1,2]}', 2, 'MP_MSG', NULL,
   '您好{nickname}，新客专享礼包已到账', '2026-12-15 09:00:00', 100.00, NULL, 1, 3,
   '2026-12-01 09:00:00', '2026-12-01 09:00:00', 0);

-- 触达回执：发送/到达/点击/转化示例
REPLACE INTO crm_outreach_receipt
  (id, task_id, member_id, send_time, send_status, fail_reason, arrive_time, click_time, coupon_received_flag,
   convert_order_no, convert_amount, cost, create_time, update_time, is_deleted) VALUES
  (1, 1, 1, '2026-12-12 09:00:05', 1, NULL, '2026-12-12 09:00:06', '2026-12-12 09:12:00', 1,
   'O20261212001', 128.00, 0.05, '2026-12-12 09:00:05', '2026-12-12 09:00:05', 0),
  (2, 1, 2, '2026-12-12 09:00:05', 1, NULL, '2026-12-12 09:00:06', NULL, 0,
   NULL, 0.00, 0.05, '2026-12-12 09:00:05', '2026-12-12 09:00:05', 0),
  (3, 1, 3, '2026-12-12 09:00:05', 2, '短信通道限流', NULL, NULL, 0,
   NULL, 0.00, 0.00, '2026-12-12 09:00:05', '2026-12-12 09:00:05', 0);