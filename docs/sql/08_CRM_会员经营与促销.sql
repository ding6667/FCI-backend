-- ============================================================================
-- 模块：CRM 会员经营与促销
-- 来源：本机 MySQL 9.3 实例 fci_retail 库实际落库结构（2026-12-25 导出）
-- 统计：13 张表，测试数据 86 行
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
DROP TABLE IF EXISTS `crm_behavior_consent`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `crm_behavior_consent` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '会员ID',
  `member_code` varchar(32) DEFAULT NULL COMMENT '会员标准编码',
  `consent_status` tinyint NOT NULL COMMENT '授权状态（1-授权 2-撤回）',
  `purpose` varchar(100) DEFAULT NULL COMMENT '授权用途（最小必要）',
  `source` varchar(32) DEFAULT NULL COMMENT '授权来源渠道',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `idempotent_key` varchar(64) DEFAULT NULL COMMENT '幂等键（可空）',
  `create_time` datetime NOT NULL COMMENT '留痕时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_consent_idempotent` (`idempotent_key`),
  KEY `idx_consent_member_time` (`member_id`,`create_time`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户行为授权留痕';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `crm_behavior_event`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `crm_behavior_event` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `event_type` varchar(20) NOT NULL COMMENT '事件类型标准码（ORDER 下单 / PAY 支付 / PICKUP 自提 / REVIEW 评价 / REFUND 退货）',
  `member_id` bigint DEFAULT NULL COMMENT '会员ID，匿名化后置空',
  `member_code` varchar(32) DEFAULT NULL COMMENT '会员标准编码（BEHAV-002 统一编码）',
  `sku_id` bigint DEFAULT NULL COMMENT 'SKU ID',
  `sku_code` varchar(40) DEFAULT NULL COMMENT 'SKU 标准编码',
  `store_id` bigint DEFAULT NULL COMMENT '门店ID',
  `store_code` varchar(40) DEFAULT NULL COMMENT '门店标准编码',
  `channel` varchar(20) DEFAULT NULL COMMENT '原始渠道标识',
  `channel_code` varchar(20) DEFAULT NULL COMMENT '渠道标准编码（STORE 门店 / MP 小程序 / PLATFORM 平台 / POS / UNKNOWN）',
  `amount` decimal(12,2) DEFAULT NULL COMMENT '事件关联金额',
  `occur_time` datetime NOT NULL COMMENT '事件发生时间',
  `consent_status` tinyint NOT NULL DEFAULT '0' COMMENT '授权状态（0-未授权 1-已授权 2-已撤回）',
  `anonymized` tinyint NOT NULL DEFAULT '0' COMMENT '匿名化标记：0-否 1-是',
  `raw_payload` text COMMENT '原始报文（匿名化后清空）',
  `idempotent_key` varchar(64) NOT NULL COMMENT '幂等键（采集上报去重）',
  `create_time` datetime NOT NULL COMMENT '入库时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_behavior_idempotent` (`idempotent_key`),
  KEY `idx_behavior_type_time` (`event_type`,`occur_time`),
  KEY `idx_behavior_member_time` (`member_id`,`occur_time`),
  KEY `idx_behavior_channel` (`channel_code`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户行为事件';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `crm_coupon`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `crm_coupon` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `coupon_no` varchar(32) NOT NULL COMMENT '券模板编号',
  `coupon_name` varchar(100) NOT NULL COMMENT '券名称',
  `coupon_type` tinyint NOT NULL COMMENT '券类型（枚举：1-满减券 2-折扣券 3-无门槛券 4-运费券 5-果切体验券）',
  `discount_amount` decimal(10,2) DEFAULT NULL COMMENT '面额（满减/无门槛券）',
  `discount_rate` decimal(5,4) DEFAULT NULL COMMENT '折扣率（折扣券）',
  `threshold_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '使用门槛（MKT_003 判定依据）',
  `scope_type` tinyint NOT NULL DEFAULT '1' COMMENT '适用范围（枚举：1-全场 2-分类 3-SKU 4-门店）',
  `scope_json` json DEFAULT NULL COMMENT '范围明细ID列表',
  `valid_type` tinyint NOT NULL DEFAULT '1' COMMENT '有效期方式（枚举：1-固定起止 2-领取后N天）',
  `valid_from` datetime DEFAULT NULL COMMENT '固定生效开始',
  `valid_to` datetime DEFAULT NULL COMMENT '固定生效结束',
  `valid_days` int DEFAULT NULL COMMENT '领取后有效天数',
  `total_num` int NOT NULL DEFAULT '0' COMMENT '发行总量',
  `issued_num` int NOT NULL DEFAULT '0' COMMENT '已发放量',
  `used_num` int NOT NULL DEFAULT '0' COMMENT '已核销量',
  `per_member_limit` int NOT NULL DEFAULT '1' COMMENT '每人限领张数',
  `stackable` tinyint NOT NULL DEFAULT '0' COMMENT '是否可与活动叠加（BR-06）',
  `channel_limit` varchar(50) DEFAULT NULL COMMENT '渠道限制，如仅线上/仅门店',
  `promo_id` bigint DEFAULT NULL COMMENT '归属促销活动',
  `cost_bearer` varchar(20) DEFAULT NULL COMMENT '成本归属：总部/门店/平台',
  `approval_id` bigint DEFAULT NULL COMMENT '发行审批',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-草稿 1-发放中 2-已停发 3-已结束）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_coupon_coupon_no` (`coupon_no`),
  KEY `idx_coupon_status_time` (`status`,`valid_to`),
  KEY `idx_coupon_promo` (`promo_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='优惠券模板（券种）';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `crm_member`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `crm_member` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_no` varchar(12) NOT NULL COMMENT '会员编号＝M+手机号后8位（DI-01）',
  `phone` varchar(20) NOT NULL COMMENT '手机号，全局唯一（BR-28）',
  `nickname` varchar(50) DEFAULT NULL COMMENT '昵称',
  `real_name` varchar(50) DEFAULT NULL COMMENT '姓名，开票/配送用',
  `gender` tinyint DEFAULT '0' COMMENT '性别（枚举：0-未知 1-男 2-女）',
  `birthday` date DEFAULT NULL COMMENT '生日（会员日权益与快赔信用输入）',
  `open_id` varchar(80) DEFAULT NULL COMMENT '小程序 openid',
  `union_id` varchar(80) DEFAULT NULL COMMENT '开放平台 unionid',
  `level_code` varchar(20) NOT NULL DEFAULT 'NORMAL' COMMENT '等级编码',
  `points_balance` int NOT NULL DEFAULT '0' COMMENT '积分余额',
  `points_total` int NOT NULL DEFAULT '0' COMMENT '累计获得积分',
  `growth_value` int NOT NULL DEFAULT '0' COMMENT '成长值，等级判定依据',
  `register_channel` varchar(20) DEFAULT NULL COMMENT '注册渠道（枚举：STORE 门店 POS / MP 小程序 / PLATFORM 平台导流）',
  `register_store_id` bigint DEFAULT NULL COMMENT '注册门店',
  `register_time` datetime NOT NULL COMMENT '注册日期（DS-05）',
  `last_order_time` datetime DEFAULT NULL COMMENT '最近消费时间，RFM 标签输入',
  `order_count` int DEFAULT '0' COMMENT '累计订单数（冗余统计）',
  `total_amount` decimal(10,2) DEFAULT '0.00' COMMENT '累计消费金额（冗余统计）',
  `credit_score` int NOT NULL DEFAULT '60' COMMENT '会员信用分（BR-25 快赔判据）',
  `cancel_time` datetime DEFAULT NULL COMMENT '注销时间（BR-30）',
  `anonymized_flag` tinyint NOT NULL DEFAULT '0' COMMENT '是否已匿名化（BR-30）',
  `legal_retain_until` date DEFAULT NULL COMMENT '法定留存截止日',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态（枚举：0-冻结 1-正常 2-已注销）',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_member_member_no` (`member_no`),
  UNIQUE KEY `uk_member_phone` (`phone`),
  UNIQUE KEY `uk_member_open_id` (`open_id`),
  KEY `idx_member_level` (`level_code`,`points_balance`),
  KEY `idx_member_last_order` (`last_order_time`),
  KEY `idx_member_status` (`status`,`register_time`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会员档案';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `crm_member_balance`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `crm_member_balance` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '会员ID（逻辑外键 crm_member.id）',
  `balance` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '储值余额',
  `total_recharge` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '累计充值入账（本金+赠送）',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '账户状态（枚举：0-冻结 1-正常）',
  `version` int NOT NULL DEFAULT '0' COMMENT '乐观锁版本号',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_balance_member` (`member_id`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会员储值账户';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `crm_member_balance_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `crm_member_balance_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '会员ID（逻辑外键 crm_member.id）',
  `change_type` tinyint NOT NULL COMMENT '变动类型（枚举：1-充值 2-消费 3-退款 4-赠送）',
  `amount` decimal(12,2) NOT NULL COMMENT '本次变动金额（正数增加、负数减少）',
  `before_balance` decimal(12,2) NOT NULL COMMENT '变动前余额',
  `after_balance` decimal(12,2) NOT NULL COMMENT '变动后余额',
  `ref_no` varchar(64) NOT NULL COMMENT '关联单号（幂等键，配合 member_id+change_type 唯一）',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `operator_emp_id` bigint DEFAULT NULL COMMENT '操作人',
  `create_time` datetime NOT NULL COMMENT '发生时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_balance_record_idem` (`member_id`,`change_type`,`ref_no`),
  KEY `idx_balance_record_member` (`member_id`,`id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会员储值流水';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `crm_member_coupon`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `crm_member_coupon` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '会员ID',
  `coupon_id` bigint NOT NULL COMMENT '券模板ID',
  `coupon_code` varchar(32) NOT NULL COMMENT '券码，核销凭据',
  `receive_time` datetime NOT NULL COMMENT '领取时间',
  `receive_channel` varchar(20) DEFAULT NULL COMMENT '领取渠道（枚举：MP 小程序领券中心 / STORE 门店发券 / TASK 触达直塞 / ORDER 下单返券）',
  `valid_from` datetime NOT NULL COMMENT '本张券生效开始（快照自模板规则）',
  `valid_to` datetime NOT NULL COMMENT '本张券失效时间',
  `use_time` datetime DEFAULT NULL COMMENT '核销时间',
  `order_id` bigint DEFAULT NULL COMMENT '核销所在订单',
  `verify_store_id` bigint DEFAULT NULL COMMENT '核销门店',
  `verify_emp_id` bigint DEFAULT NULL COMMENT '核销操作员（离线POS核销）',
  `discount_amount` decimal(10,2) DEFAULT NULL COMMENT '本张券实际抵扣金额',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-未使用 1-使用中 2-已使用 3-已过期 4-已退回）',
  `rollback_reason` varchar(255) DEFAULT NULL COMMENT '退回原因（BR-22 整单全额退且未过期）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_member_coupon_coupon_code` (`coupon_code`),
  KEY `idx_mc_member_status` (`member_id`,`status`,`valid_to`),
  KEY `idx_mc_order` (`order_id`),
  KEY `idx_mc_expire` (`status`,`valid_to`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会员持券实例';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `crm_member_level_config`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `crm_member_level_config` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `level_code` varchar(20) NOT NULL COMMENT '等级编码',
  `level_name` varchar(30) NOT NULL COMMENT '等级名称：普通/银卡/金卡/铂金',
  `discount_rate` decimal(5,4) NOT NULL DEFAULT '1.0000' COMMENT '会员价折扣率，0.9000＝九折',
  `threshold_growth` int NOT NULL DEFAULT '0' COMMENT '升级所需成长值',
  `points_rate` decimal(5,4) NOT NULL DEFAULT '1.0000' COMMENT '积分倍率（BR-31）',
  `birthday_bonus_json` json DEFAULT NULL COMMENT '生日权益配置',
  `free_freight_threshold` decimal(10,2) DEFAULT NULL COMMENT '免运费门槛',
  `valid_from` date DEFAULT NULL COMMENT '本配置生效日，历史等级变更留痕',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态（枚举：0-停用 1-启用）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_member_level_config_level_code` (`level_code`),
  KEY `idx_level_threshold` (`threshold_growth`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会员等级配置';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `crm_member_tag`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `crm_member_tag` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '会员ID',
  `tag_id` bigint NOT NULL COMMENT '标签ID',
  `tag_value` varchar(50) DEFAULT NULL COMMENT '标签取值，如RFM分层结果',
  `score` decimal(5,4) DEFAULT NULL COMMENT '命中强度0~1',
  `calc_date` date NOT NULL COMMENT '计算批次日期',
  `source` varchar(20) DEFAULT NULL COMMENT '来源：规则计算/人工标注/模型预测',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_member_tag` (`member_id`,`tag_id`,`calc_date`),
  KEY `idx_mt_tag` (`tag_id`,`tag_value`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会员-标签关联（M:N 中间表）';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `crm_outreach_receipt`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `crm_outreach_receipt` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `task_id` bigint NOT NULL COMMENT '任务ID',
  `member_id` bigint NOT NULL COMMENT '会员ID',
  `send_time` datetime NOT NULL COMMENT '发送时间',
  `send_status` tinyint NOT NULL DEFAULT '0' COMMENT '发送状态（枚举：0-待发送 1-成功 2-失败 3-退订）',
  `fail_reason` varchar(255) DEFAULT NULL COMMENT '失败原因：无手机号/频控命中/模板审核未过',
  `arrive_time` datetime DEFAULT NULL COMMENT '送达时间',
  `click_time` datetime DEFAULT NULL COMMENT '点击时间',
  `coupon_received_flag` tinyint NOT NULL DEFAULT '0' COMMENT '是否领券',
  `convert_order_no` varchar(22) DEFAULT NULL COMMENT '转化订单号',
  `convert_amount` decimal(10,2) DEFAULT '0.00' COMMENT '转化金额',
  `cost` decimal(10,2) DEFAULT '0.00' COMMENT '本条触达成本',
  `visit_status` tinyint DEFAULT NULL COMMENT '回访状态：0待回访 1已完成 2未联系上',
  `visit_result` varchar(255) DEFAULT NULL COMMENT '回访结果',
  `visit_time` datetime DEFAULT NULL COMMENT '回访时间',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_receipt_task` (`task_id`,`send_status`),
  KEY `idx_receipt_convert` (`convert_order_no`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='触达回执与转化';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `crm_outreach_task`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `crm_outreach_task` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `task_no` varchar(32) NOT NULL COMMENT '任务编号',
  `task_name` varchar(100) NOT NULL COMMENT '任务名称',
  `crowd_type` tinyint NOT NULL DEFAULT '1' COMMENT '人群来源（枚举：1-标签圈选 2-手工名单 3-RFM分层 4-沉睡唤醒）',
  `tag_id` bigint DEFAULT NULL COMMENT '圈选标签',
  `crowd_json` json DEFAULT NULL COMMENT '圈选条件快照',
  `member_count` int DEFAULT '0' COMMENT '命中人数',
  `channel` varchar(20) NOT NULL COMMENT '触达渠道（枚举：SMS 短信 / MP_MSG 小程序订阅消息 / WECOM 企业微信 / COUPON 券直塞）',
  `coupon_id` bigint DEFAULT NULL COMMENT '随任务发放的券模板',
  `template_content` varchar(500) DEFAULT NULL COMMENT '内容模板',
  `plan_time` datetime NOT NULL COMMENT '计划执行时间',
  `budget_amount` decimal(10,2) DEFAULT NULL COMMENT '任务预算',
  `approval_id` bigint DEFAULT NULL COMMENT '预算与内容审批（防骚扰合规）',
  `operator_emp_id` bigint NOT NULL COMMENT '发起人',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-待执行 1-执行中 2-已完成 3-已终止）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_outreach_task_task_no` (`task_no`),
  KEY `idx_outreach_plan` (`status`,`plan_time`),
  KEY `idx_outreach_tag` (`tag_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='触达任务';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `crm_points_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `crm_points_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '会员ID',
  `change_type` tinyint NOT NULL COMMENT '变动类型（枚举：1-消费获积 2-退款扣回 3-积分兑换 4-过期清零 5-人工调整 6-赔付赠送）',
  `points_change` int NOT NULL COMMENT '变动积分（带符号）',
  `before_balance` int NOT NULL COMMENT '变动前余额',
  `after_balance` int NOT NULL COMMENT '变动后余额',
  `source` varchar(20) NOT NULL COMMENT '来源（枚举：ORDER PROMOTION REFUND EXPIRE MANUAL COMPENSATION）',
  `ref_no` varchar(32) DEFAULT NULL COMMENT '关联单号：订单号/退款单号',
  `amount_base` decimal(10,2) DEFAULT NULL COMMENT '计算基数实付金额（每1元1分）',
  `expire_date` date DEFAULT NULL COMMENT '本笔积分过期日（BR-31 过期周期）',
  `operator_emp_id` bigint DEFAULT NULL COMMENT '人工调整经办人',
  `approval_id` bigint DEFAULT NULL COMMENT '人工调整审批',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime NOT NULL COMMENT '发生时间',
  PRIMARY KEY (`id`),
  KEY `idx_points_member_time` (`member_id`,`create_time`),
  KEY `idx_points_expire` (`expire_date`,`change_type`),
  KEY `idx_points_ref` (`ref_no`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='积分流水';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `crm_tag`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `crm_tag` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tag_code` varchar(30) NOT NULL COMMENT '标签编码',
  `tag_name` varchar(50) NOT NULL COMMENT '标签名称，如"浆果偏好""周末采购"',
  `tag_type` tinyint NOT NULL DEFAULT '1' COMMENT '类型（枚举：1-人口属性 2-消费行为 3-RFM 4-品类偏好 5-价格敏感）',
  `calc_rule_json` json DEFAULT NULL COMMENT '计算规则/口径',
  `refresh_freq` varchar(20) DEFAULT NULL COMMENT '刷新频率（枚举：DAILY WEEKLY MONTHLY REALTIME）',
  `source` varchar(30) DEFAULT NULL COMMENT '数据来源：订单/评价/浏览',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态（枚举：0-停用 1-启用）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tag_tag_code` (`tag_code`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='画像标签定义';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;


-- ============================================================
-- 扩展功能建表（2026-12-25，已同步落库 fci_retail）
-- ============================================================
CREATE TABLE IF NOT EXISTS `crm_growth_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` BIGINT NOT NULL COMMENT '会员ID',
  `change_value` INT NOT NULL COMMENT '成长值变动',
  `before_value` INT NOT NULL DEFAULT 0 COMMENT '变动前',
  `after_value` INT NOT NULL DEFAULT 0 COMMENT '变动后',
  `reason` VARCHAR(255) NULL COMMENT '变动原因',
  `biz_no` VARCHAR(64) NULL COMMENT '业务单号',
  `create_time` DATETIME NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_growth_member` (`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员成长值流水';

CREATE TABLE IF NOT EXISTS `crm_group_buy` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `group_no` VARCHAR(32) NOT NULL COMMENT '团购单号',
  `sku_id` BIGINT NOT NULL COMMENT '商品SKU',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `leader_member_id` BIGINT NULL COMMENT '团长会员ID',
  `target_qty` INT NOT NULL DEFAULT 1 COMMENT '成团目标件数',
  `joined_qty` INT NOT NULL DEFAULT 0 COMMENT '已参团件数',
  `group_price` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '团购价',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0拼团中 1已成团 2失败 3已取消',
  `expire_time` DATETIME NULL COMMENT '截止时间',
  `create_time` DATETIME NOT NULL,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_group_no` (`group_no`),
  KEY `idx_group_store_status` (`store_id`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社群团购活动';

CREATE TABLE IF NOT EXISTS `crm_group_member` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `group_id` BIGINT NOT NULL COMMENT '团购ID',
  `member_id` BIGINT NOT NULL COMMENT '会员ID',
  `qty` INT NOT NULL DEFAULT 1 COMMENT '购买件数',
  `pay_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '支付金额',
  `join_time` DATETIME NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_group_member` (`group_id`,`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='团购参团记录';

CREATE TABLE IF NOT EXISTS `crm_commission` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `group_id` BIGINT NOT NULL COMMENT '团购ID',
  `member_id` BIGINT NOT NULL COMMENT '团长会员ID',
  `commission_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '佣金金额',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0待结算 1已结算',
  `settle_time` DATETIME NULL COMMENT '结算时间',
  `create_time` DATETIME NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_commission_group` (`group_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='团长佣金';
