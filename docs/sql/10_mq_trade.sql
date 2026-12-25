-- ============================================================================
-- 模块：MQ 交易事件基础设施
-- 来源：本机 MySQL 9.3 实例 fci_retail 库实际落库结构（2026-12-25 导出）
-- 统计：2 张表，测试数据 12 行
-- 说明：本文件为最终建表 DDL（含 DROP TABLE IF EXISTS，执行将重建模块内全部表）。
-- 配套：同模块 seed 文件提供测试数据。
-- ============================================================================
CREATE DATABASE IF NOT EXISTS `fci_retail` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE `fci_retail`;

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;
DROP TABLE IF EXISTS `t_trade_event_consume`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_trade_event_consume` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ä¸»é”®',
  `event_id` varchar(64) NOT NULL COMMENT 'äº‹ä»¶IDï¼ˆä¸Ž t_trade_outbox.event_id ä¸€è‡´ï¼‰',
  `consumer` varchar(64) NOT NULL COMMENT 'æ¶ˆè´¹è€…æ ‡è¯†ï¼ˆå¦‚ stk.order-paid / crm.order-paid / omp.order-paid / stk.order-cancelled / crm.order-cancelledï¼‰',
  `event_type` varchar(32) NOT NULL COMMENT 'äº‹ä»¶ç±»åž‹ï¼ˆæžšä¸¾ï¼šORDER_PAID / ORDER_CANCELLEDï¼‰',
  `order_no` varchar(22) NOT NULL COMMENT 'è®¢å•å·ï¼ˆå†—ä½™ï¼Œä¾¿äºŽæŽ’æŸ¥ï¼‰',
  `consume_status` tinyint NOT NULL DEFAULT '0' COMMENT 'æ¶ˆè´¹çŠ¶æ€ï¼ˆæžšä¸¾ï¼š0-å¤„ç†ä¸­ 1-æˆåŠŸ 2-å¤±è´¥ï¼‰',
  `retry_count` int NOT NULL DEFAULT '0' COMMENT 'æ¶ˆè´¹é‡è¯•æ¬¡æ•°ï¼ˆè¾¾ 3 æ¬¡è¿› dlq.fci.tradeï¼‰',
  `error_msg` varchar(500) DEFAULT NULL COMMENT 'æ¶ˆè´¹å¤±è´¥åŽŸå› ',
  `consume_time` datetime DEFAULT NULL COMMENT 'æ¶ˆè´¹å®Œæˆæ—¶é—´',
  `create_time` datetime NOT NULL COMMENT 'åˆ›å»ºæ—¶é—´ï¼ˆæŠ¢å å¹‚ç­‰é”®æ—¶åˆ»ï¼‰',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'æ›´æ–°æ—¶é—´',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_trade_event_consume_event_consumer` (`event_id`,`consumer`),
  KEY `idx_trade_event_consume_status` (`consume_status`,`create_time`),
  KEY `idx_trade_event_consume_order` (`order_no`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='交易事件消费幂等表（event_id+consumer 唯一去重）';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `t_trade_outbox`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_trade_outbox` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ä¸»é”®',
  `event_id` varchar(64) NOT NULL COMMENT 'äº‹ä»¶IDï¼orderNo:äº‹ä»¶ç±»åž‹ï¼ˆå¦‚ SO20261218001:PAIDï¼‰ï¼Œå…¨å±€å”¯ä¸€',
  `idempotency_key` varchar(128) NOT NULL COMMENT 'å‘ä»¶ç®±å¹‚ç­‰é”®ï¼Œç”Ÿäº§ç«¯é˜²é‡å¤å…¥ç®±ï¼ˆåŒä¸€ä¸šåŠ¡äº‹ä»¶ä»…ä¸€æ¡ï¼‰',
  `event_type` varchar(32) NOT NULL COMMENT 'äº‹ä»¶ç±»åž‹ï¼ˆæžšä¸¾ï¼šORDER_PAID å¯¹åº” order.paid / ORDER_CANCELLED å¯¹åº” order.cancelledï¼‰',
  `routing_key` varchar(64) NOT NULL COMMENT 'RabbitMQ è·¯ç”±é”®ï¼šorder.paid / order.cancelled',
  `exchange_name` varchar(64) NOT NULL DEFAULT 'fci.trade' COMMENT 'ç›®æ ‡äº¤æ¢æœº',
  `order_no` varchar(22) NOT NULL COMMENT 'è®¢å•å·ï¼ˆå†—ä½™ï¼Œä¾¿äºŽæ£€ç´¢ä¸Žå¤ç®—ï¼‰',
  `payload` json NOT NULL COMMENT 'TradeEvent äº‹ä»¶ä½“ JSON å¿«ç…§ï¼Œè¡¥å¿é‡å‘æ—¶æŒ‰åŽŸæ–‡å‘é€',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT 'å‘é€çŠ¶æ€ï¼ˆæžšä¸¾ï¼š0-å¾…å‘é€ 1-å·²å‘é€ 2-å‘é€å¤±è´¥å¾…é‡è¯• 3-å·²è¿›æ­»ä¿¡ï¼‰',
  `retry_count` int NOT NULL DEFAULT '0' COMMENT 'å·²é‡è¯•å‘é€æ¬¡æ•°',
  `next_retry_time` datetime DEFAULT NULL COMMENT 'ä¸‹æ¬¡è¡¥å¿é‡å‘æ—¶åˆ»ï¼ˆå®šæ—¶ä»»åŠ¡æ‰«æï¼Œå»ºè®®æŒ‡æ•°é€€é¿ï¼‰',
  `last_error` varchar(500) DEFAULT NULL COMMENT 'æœ€è¿‘ä¸€æ¬¡å‘é€å¤±è´¥åŽŸå› ',
  `sent_time` datetime DEFAULT NULL COMMENT 'å‘é€æˆåŠŸæ—¶é—´',
  `create_time` datetime NOT NULL COMMENT 'åˆ›å»ºæ—¶é—´ï¼ˆéšè®¢å•æœ¬åœ°äº‹åŠ¡å†™å…¥ï¼‰',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'æ›´æ–°æ—¶é—´',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT 'è½¯åˆ é™¤æ ‡è®°ï¼š0-æ­£å¸¸ 1-å·²åˆ é™¤',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_trade_outbox_event_id` (`event_id`),
  UNIQUE KEY `uk_trade_outbox_idempotency_key` (`idempotency_key`),
  KEY `idx_trade_outbox_status_retry` (`status`,`next_retry_time`),
  KEY `idx_trade_outbox_order` (`order_no`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='交易事件发件箱（OMS 本地事务写，事务提交后发送 MQ，失败定时补偿）';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;
