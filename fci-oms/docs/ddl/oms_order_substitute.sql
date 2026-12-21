-- ============================================================================
-- OMS 缺货等价替换记录（REQ-ORDER-010、BR-11 授权替换）
-- 单库 fci_retail；无物理外键（order_id / order_item_id / sku_id 均逻辑外键）。
-- 幂等：一行订单明细最多替换一次，order_item_id 唯一约束即幂等键。
-- ============================================================================
CREATE TABLE IF NOT EXISTS `oms_order_substitute` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `sub_no` VARCHAR(32) NOT NULL COMMENT '替换单号',
  `task_no` VARCHAR(32) NOT NULL COMMENT '拣货任务号（逻辑外键 oms_pick_task.task_no）',
  `order_id` BIGINT NOT NULL COMMENT '订单ID（逻辑外键 oms_order.id）',
  `order_item_id` BIGINT NOT NULL COMMENT '订单明细行ID（逻辑外键 oms_order_item.id，替换幂等键）',
  `original_sku_id` BIGINT NOT NULL COMMENT '原SKU ID',
  `replace_sku_id` BIGINT NOT NULL COMMENT '替换后SKU ID（等价品）',
  `weigh_type` TINYINT NOT NULL DEFAULT 1 COMMENT '计量方式快照（枚举：1-散称按重 2-计件）',
  `qty` DECIMAL(10,3) NOT NULL COMMENT '替换数量：散称为kg，计件为件数',
  `original_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '原行成交金额（替换前）',
  `replace_unit_price` DECIMAL(10,2) NOT NULL COMMENT '替换SKU成交单价（散称为元/500g）',
  `replace_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '替换后行金额',
  `diff_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '差额＝替换后金额−原金额（正为补收，负为退款）',
  `settle_type` TINYINT NOT NULL DEFAULT 0 COMMENT '差额结算方式（枚举：0-无差额 1-差额退款 2-差额补收）',
  `settle_status` TINYINT NOT NULL DEFAULT 0 COMMENT '结算状态（枚举：0-待处理 1-成功 2-失败待补偿）',
  `settle_ref_no` VARCHAR(64) COMMENT '结算凭证：退款单号 / 补收支付流水号',
  `authorize_type` TINYINT NOT NULL DEFAULT 1 COMMENT '顾客授权方式（枚举：1-线上授权 2-当面授权 3-客服代授权）',
  `authorize_ref` VARCHAR(64) COMMENT '授权凭证：授权记录号 / 工单号 / 通话流水',
  `operator_emp_id` BIGINT COMMENT '经办员工ID',
  `remark` VARCHAR(255) COMMENT '备注',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sub_no` (`sub_no`),
  UNIQUE KEY `uk_sub_order_item` (`order_item_id`),
  KEY `idx_sub_task` (`task_no`),
  KEY `idx_sub_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='缺货等价替换记录';