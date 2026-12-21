-- ============================================================================
-- FCI 智慧零售 · CRM 用户行为采集（BEHAV-001/002/004/005）
-- 事件表 + 授权留痕表；单库 fci_retail，无跨库物理外键。
-- 执行：mysql ... fci_retail < docs/ddl/fci_crm_behavior.sql
-- ============================================================================

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `crm_behavior_event` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `event_type` VARCHAR(20) NOT NULL COMMENT '事件类型标准码（ORDER 下单 / PAY 支付 / PICKUP 自提 / REVIEW 评价 / REFUND 退货）',
  `member_id` BIGINT COMMENT '会员ID，匿名化后置空',
  `member_code` VARCHAR(32) COMMENT '会员标准编码（BEHAV-002 统一编码）',
  `sku_id` BIGINT COMMENT 'SKU ID',
  `sku_code` VARCHAR(40) COMMENT 'SKU 标准编码',
  `store_id` BIGINT COMMENT '门店ID',
  `store_code` VARCHAR(40) COMMENT '门店标准编码',
  `channel` VARCHAR(20) COMMENT '原始渠道标识',
  `channel_code` VARCHAR(20) COMMENT '渠道标准编码（STORE 门店 / MP 小程序 / PLATFORM 平台 / POS / UNKNOWN）',
  `amount` DECIMAL(12,2) COMMENT '事件关联金额',
  `occur_time` DATETIME NOT NULL COMMENT '事件发生时间',
  `consent_status` TINYINT NOT NULL DEFAULT 0 COMMENT '授权状态（0-未授权 1-已授权 2-已撤回）',
  `anonymized` TINYINT NOT NULL DEFAULT 0 COMMENT '匿名化标记：0-否 1-是',
  `raw_payload` TEXT COMMENT '原始报文（匿名化后清空）',
  `idempotent_key` VARCHAR(64) NOT NULL COMMENT '幂等键（采集上报去重）',
  `create_time` DATETIME NOT NULL COMMENT '入库时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_behavior_idempotent` (`idempotent_key`),
  KEY `idx_behavior_type_time` (`event_type`, `occur_time`),
  KEY `idx_behavior_member_time` (`member_id`, `occur_time`),
  KEY `idx_behavior_channel` (`channel_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户行为事件';

CREATE TABLE IF NOT EXISTS `crm_behavior_consent` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` BIGINT NOT NULL COMMENT '会员ID',
  `member_code` VARCHAR(32) COMMENT '会员标准编码',
  `consent_status` TINYINT NOT NULL COMMENT '授权状态（1-授权 2-撤回）',
  `purpose` VARCHAR(100) COMMENT '授权用途（最小必要）',
  `source` VARCHAR(32) COMMENT '授权来源渠道',
  `remark` VARCHAR(255) COMMENT '备注',
  `idempotent_key` VARCHAR(64) COMMENT '幂等键（可空）',
  `create_time` DATETIME NOT NULL COMMENT '留痕时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_consent_idempotent` (`idempotent_key`),
  KEY `idx_consent_member_time` (`member_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户行为授权留痕';