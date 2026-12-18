-- ═══════════ MQ 交易事件基础设施（发件箱 + 消费幂等）═══════════
-- 契约：design.md §2.2 C-MQ-TRADE@1（交易事件契约）
-- 说明：
--   1) 单库 fci_retail，无物理外键，高写入表以逻辑外键 + 唯一键保证一致性。
--   2) t_trade_outbox        —— OMS 本地事务内写入，事务提交后发送 MQ，失败由定时任务补偿重发。
--   3) t_trade_event_consume —— STK/CRM/OMP 消费者按 (event_id + consumer) 唯一键去重。
--   4) 本脚本可重复执行（IF NOT EXISTS）。
USE fci_retail;

-- [MQ 交易事件] t_trade_outbox | 交易事件发件箱
--   Producer：fci-oms-core（order.paid / order.cancelled）
--   幂等键：event_id 全局唯一；idempotency_key 生产端防重复入箱
CREATE TABLE IF NOT EXISTS `t_trade_outbox` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `event_id` VARCHAR(64) NOT NULL COMMENT '事件ID＝orderNo:事件类型（如 SO20261218001:PAID），全局唯一',
  `idempotency_key` VARCHAR(128) NOT NULL COMMENT '发件箱幂等键，生产端防重复入箱（同一业务事件仅一条）',
  `event_type` VARCHAR(32) NOT NULL COMMENT '事件类型（枚举：ORDER_PAID 对应 order.paid / ORDER_CANCELLED 对应 order.cancelled）',
  `routing_key` VARCHAR(64) NOT NULL COMMENT 'RabbitMQ 路由键：order.paid / order.cancelled',
  `exchange_name` VARCHAR(64) NOT NULL DEFAULT 'fci.trade' COMMENT '目标交换机',
  `order_no` VARCHAR(22) NOT NULL COMMENT '订单号（冗余，便于检索与复算）',
  `payload` JSON NOT NULL COMMENT 'TradeEvent 事件体 JSON 快照，补偿重发时按原文发送',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '发送状态（枚举：0-待发送 1-已发送 2-发送失败待重试 3-已进死信）',
  `retry_count` INT NOT NULL DEFAULT 0 COMMENT '已重试发送次数',
  `next_retry_time` DATETIME COMMENT '下次补偿重发时刻（定时任务扫描，建议指数退避）',
  `last_error` VARCHAR(500) COMMENT '最近一次发送失败原因',
  `sent_time` DATETIME COMMENT '发送成功时间',
  `create_time` DATETIME NOT NULL COMMENT '创建时间（随订单本地事务写入）',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_trade_outbox_event_id` (`event_id`),
  UNIQUE KEY `uk_trade_outbox_idempotency_key` (`idempotency_key`),
  KEY `idx_trade_outbox_status_retry` (`status`, `next_retry_time`),
  KEY `idx_trade_outbox_order` (`order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='交易事件发件箱（OMS 本地事务写，事务提交后发送 MQ，失败定时补偿）';

-- [MQ 交易事件] t_trade_event_consume | 交易事件消费幂等表
--   Consumers：fci-stk-core / fci-crm-core / fci-omp-core
--   幂等键：(event_id + consumer) 唯一，消费者先抢占该唯一键再执行业务副作用
CREATE TABLE IF NOT EXISTS `t_trade_event_consume` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `event_id` VARCHAR(64) NOT NULL COMMENT '事件ID（与 t_trade_outbox.event_id 一致）',
  `consumer` VARCHAR(64) NOT NULL COMMENT '消费者标识（如 stk.order-paid / crm.order-paid / omp.order-paid / stk.order-cancelled / crm.order-cancelled）',
  `event_type` VARCHAR(32) NOT NULL COMMENT '事件类型（枚举：ORDER_PAID / ORDER_CANCELLED）',
  `order_no` VARCHAR(22) NOT NULL COMMENT '订单号（冗余，便于排查）',
  `consume_status` TINYINT NOT NULL DEFAULT 0 COMMENT '消费状态（枚举：0-处理中 1-成功 2-失败）',
  `retry_count` INT NOT NULL DEFAULT 0 COMMENT '消费重试次数（达 3 次进 dlq.fci.trade）',
  `error_msg` VARCHAR(500) COMMENT '消费失败原因',
  `consume_time` DATETIME COMMENT '消费完成时间',
  `create_time` DATETIME NOT NULL COMMENT '创建时间（抢占幂等键时刻）',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_trade_event_consume_event_consumer` (`event_id`, `consumer`),
  KEY `idx_trade_event_consume_status` (`consume_status`, `create_time`),
  KEY `idx_trade_event_consume_order` (`order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='交易事件消费幂等表（event_id+consumer 唯一去重）';