-- ============================================================================
-- fci-stk 冷链监控（INV-009）+ 隔离与召回（INV-007 批次冻结/召回任务）
-- 目标库：单库 fci_retail（与 fci-stk-core/application.yml 默认 MYSQL_DB=fci_retail 一致）
-- 约定：snake_case、无物理外键（跨表以逻辑外键）。JPA 实体见 com.fci.stk.entity.T*。
-- ============================================================================
USE `fci_retail`;

CREATE TABLE IF NOT EXISTS `stk_cold_chain_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `device_no` VARCHAR(50) COMMENT '采集设备编号',
  `position` VARCHAR(100) COMMENT '库位/货架位置',
  `batch_id` BIGINT COMMENT '关联批次（逻辑外键 stk_batch.id）',
  `sku_id` BIGINT COMMENT '关联SKU',
  `temperature` DECIMAL(6,2) NOT NULL COMMENT '温度（℃）',
  `humidity` DECIMAL(6,2) COMMENT '湿度（%RH）',
  `temp_min` DECIMAL(6,2) COMMENT '温度下限阈值（空用系统默认）',
  `temp_max` DECIMAL(6,2) COMMENT '温度上限阈值（空用系统默认）',
  `humidity_min` DECIMAL(6,2) COMMENT '湿度下限阈值（空用系统默认）',
  `humidity_max` DECIMAL(6,2) COMMENT '湿度上限阈值（空用系统默认）',
  `collected_at` DATETIME NOT NULL COMMENT '采集时间',
  `alert_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '是否越限：0-正常 1-越限',
  `alert_type` VARCHAR(100) COMMENT '越限类型（TEMP_HIGH/TEMP_LOW/HUMIDITY_HIGH/HUMIDITY_LOW，逗号拼接）',
  `remark` VARCHAR(255) COMMENT '备注',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_cold_store_time` (`store_id`, `collected_at`),
  KEY `idx_cold_alert` (`alert_flag`, `collected_at`),
  KEY `idx_cold_batch` (`batch_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='冷链温湿度采集记录';

CREATE TABLE IF NOT EXISTS `stk_recall` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `recall_no` VARCHAR(32) NOT NULL COMMENT '召回任务单号',
  `batch_id` BIGINT NOT NULL COMMENT '主批次ID（逻辑外键 stk_batch.id）',
  `batch_no` VARCHAR(18) NOT NULL COMMENT '批次号',
  `sku_id` BIGINT COMMENT 'SKU ID',
  `store_id` BIGINT COMMENT '门店ID',
  `reason` VARCHAR(255) NOT NULL COMMENT '召回原因',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0-待处理 1-处理中 2-已完成 3-已关闭',
  `affected_order_count` INT NOT NULL DEFAULT 0 COMMENT '受影响订单数',
  `operator_emp_id` BIGINT COMMENT '发起人',
  `remark` VARCHAR(255) COMMENT '备注',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_recall_no` (`recall_no`),
  KEY `idx_recall_store_status` (`store_id`, `status`),
  KEY `idx_recall_batch` (`batch_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='批次召回任务';

CREATE TABLE IF NOT EXISTS `stk_batch_freeze` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `recall_id` BIGINT COMMENT '关联召回任务（逻辑外键 stk_recall.id）',
  `batch_id` BIGINT NOT NULL COMMENT '批次ID（逻辑外键 stk_batch.id）',
  `batch_no` VARCHAR(18) NOT NULL COMMENT '批次号',
  `freeze_status` TINYINT NOT NULL DEFAULT 1 COMMENT '冻结状态：0-已解冻 1-冻结中',
  `reason` VARCHAR(255) COMMENT '冻结原因',
  `operator_emp_id` BIGINT COMMENT '操作人',
  `freeze_time` DATETIME NOT NULL COMMENT '冻结时间',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_freeze_batch` (`batch_id`),
  KEY `idx_freeze_recall` (`recall_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='批次冻结记录';