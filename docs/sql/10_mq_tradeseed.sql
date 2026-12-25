-- ============================================================================
-- 模块：MQ 交易事件基础设施 · 测试数据
-- 来源：本机 MySQL 9.3 实例 fci_retail 库实际数据（2026-12-25 导出）
-- 统计：2 张表，共 12 行；按表先 DELETE 再 INSERT，可重复执行。
-- 前置：先执行同模块 DDL 文件建表。
-- ============================================================================
CREATE DATABASE IF NOT EXISTS `fci_retail` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE `fci_retail`;
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ---------------------------- t_trade_event_consume (6 行) ----------------------------
DELETE FROM `t_trade_event_consume`;
INSERT INTO `t_trade_event_consume` (`id`, `event_id`, `consumer`, `event_type`, `order_no`, `consume_status`, `retry_count`, `error_msg`, `consume_time`, `create_time`, `update_time`) VALUES (1,'O20261201001:PAID','stk.order-paid','ORDER_PAID','O20261201001',1,0,NULL,'2026-12-01 18:02:01','2026-12-01 18:02:01','2026-12-01 18:02:01');
INSERT INTO `t_trade_event_consume` (`id`, `event_id`, `consumer`, `event_type`, `order_no`, `consume_status`, `retry_count`, `error_msg`, `consume_time`, `create_time`, `update_time`) VALUES (2,'O20261201001:PAID','crm.order-paid','ORDER_PAID','O20261201001',1,0,NULL,'2026-12-01 18:02:02','2026-12-01 18:02:02','2026-12-01 18:02:02');
INSERT INTO `t_trade_event_consume` (`id`, `event_id`, `consumer`, `event_type`, `order_no`, `consume_status`, `retry_count`, `error_msg`, `consume_time`, `create_time`, `update_time`) VALUES (3,'O20261201002:PAID','stk.order-paid','ORDER_PAID','O20261201002',0,1,'库存锁定记录不存在，等待重试',NULL,'2026-12-01 19:30:01','2026-12-01 19:30:01');
INSERT INTO `t_trade_event_consume` (`id`, `event_id`, `consumer`, `event_type`, `order_no`, `consume_status`, `retry_count`, `error_msg`, `consume_time`, `create_time`, `update_time`) VALUES (4,'O20261201001:PAID','stk.order-paid-D1','ORDER_PAID','O20261201001',1,0,NULL,'2026-12-01 18:02:01','2026-12-01 18:02:01','2026-12-01 18:02:01');
INSERT INTO `t_trade_event_consume` (`id`, `event_id`, `consumer`, `event_type`, `order_no`, `consume_status`, `retry_count`, `error_msg`, `consume_time`, `create_time`, `update_time`) VALUES (5,'O20261201001:PAID','stk.order-paid-D2','ORDER_PAID','O20261201001',1,0,NULL,'2026-12-01 18:02:01','2026-12-01 18:02:01','2026-12-01 18:02:01');
INSERT INTO `t_trade_event_consume` (`id`, `event_id`, `consumer`, `event_type`, `order_no`, `consume_status`, `retry_count`, `error_msg`, `consume_time`, `create_time`, `update_time`) VALUES (6,'O20261201001:PAID','stk.order-paid-D3','ORDER_PAID','O20261201001',1,0,NULL,'2026-12-01 18:02:01','2026-12-01 18:02:01','2026-12-01 18:02:01');

-- ---------------------------- t_trade_outbox (6 行) ----------------------------
DELETE FROM `t_trade_outbox`;
INSERT INTO `t_trade_outbox` (`id`, `event_id`, `idempotency_key`, `event_type`, `routing_key`, `exchange_name`, `order_no`, `payload`, `status`, `retry_count`, `next_retry_time`, `last_error`, `sent_time`, `create_time`, `update_time`, `is_deleted`) VALUES (1,'O20261201001:PAID','OUTBOX-O20261201001-PAID','ORDER_PAID','order.paid','fci.trade','O20261201001','{\"payNo\": \"P20261201001\", \"amount\": 119.8, \"orderNo\": \"O20261201001\"}',3,0,NULL,NULL,'2026-12-01 18:02:00','2026-12-01 18:02:00','2026-12-01 18:02:00',0);
INSERT INTO `t_trade_outbox` (`id`, `event_id`, `idempotency_key`, `event_type`, `routing_key`, `exchange_name`, `order_no`, `payload`, `status`, `retry_count`, `next_retry_time`, `last_error`, `sent_time`, `create_time`, `update_time`, `is_deleted`) VALUES (2,'O20261201002:PAID','OUTBOX-O20261201002-PAID','ORDER_PAID','order.paid','fci.trade','O20261201002','{\"payNo\": \"P20261201002\", \"amount\": 39.8, \"orderNo\": \"O20261201002\"}',1,0,NULL,NULL,'2026-12-01 19:30:00','2026-12-01 19:30:00','2026-12-01 19:30:00',0);
INSERT INTO `t_trade_outbox` (`id`, `event_id`, `idempotency_key`, `event_type`, `routing_key`, `exchange_name`, `order_no`, `payload`, `status`, `retry_count`, `next_retry_time`, `last_error`, `sent_time`, `create_time`, `update_time`, `is_deleted`) VALUES (3,'O20261201003:CANCELLED','OUTBOX-O20261201003-CANCELLED','ORDER_CANCELLED','order.cancelled','fci.trade','O20261201003','{\"reason\": \"用户取消\", \"orderNo\": \"O20261201003\"}',3,5,'2026-12-23 13:30:52','java.net.ConnectException: Connection refused: getsockopt',NULL,'2026-12-02 10:00:00','2026-12-23 13:31:06',0);
INSERT INTO `t_trade_outbox` (`id`, `event_id`, `idempotency_key`, `event_type`, `routing_key`, `exchange_name`, `order_no`, `payload`, `status`, `retry_count`, `next_retry_time`, `last_error`, `sent_time`, `create_time`, `update_time`, `is_deleted`) VALUES (4,'O20261215001:PAID','OUTBOX-O20261215001-PAID','ORDER_PAID','order.paid','fci.trade','O20261215001','{\"amount\": 88.8, \"orderNo\": \"O20261215001\"}',3,0,NULL,NULL,'2026-12-15 10:01:00','2026-12-15 10:01:00','2026-12-15 10:01:00',0);
INSERT INTO `t_trade_outbox` (`id`, `event_id`, `idempotency_key`, `event_type`, `routing_key`, `exchange_name`, `order_no`, `payload`, `status`, `retry_count`, `next_retry_time`, `last_error`, `sent_time`, `create_time`, `update_time`, `is_deleted`) VALUES (5,'O20261216001:PAID','OUTBOX-O20261216001-PAID','ORDER_PAID','order.paid','fci.trade','O20261216001','{\"amount\": 150.6, \"orderNo\": \"O20261216001\"}',3,0,NULL,NULL,'2026-12-16 13:31:00','2026-12-16 13:31:00','2026-12-16 13:31:00',0);
INSERT INTO `t_trade_outbox` (`id`, `event_id`, `idempotency_key`, `event_type`, `routing_key`, `exchange_name`, `order_no`, `payload`, `status`, `retry_count`, `next_retry_time`, `last_error`, `sent_time`, `create_time`, `update_time`, `is_deleted`) VALUES (6,'O20261219002:PAID','OUTBOX-O20261219002-PAID','ORDER_PAID','order.paid','fci.trade','O20261219002','{\"amount\": 70.6, \"orderNo\": \"O20261219002\"}',1,0,NULL,NULL,'2026-12-19 19:01:00','2026-12-19 19:01:00','2026-12-19 19:01:00',0);

SET FOREIGN_KEY_CHECKS = 1;
