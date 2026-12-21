-- ============================================================================
-- FIN 费用分摊明细（REQ-BI-003）
-- 单库 fci_retail；无物理外键（order_id / sku_id 逻辑外键）。
-- 分摊算法：按金额/数量比例或均摊，各行分摊额之和严格等于本次分摊总额（分位残差归末行）。
-- 幂等：idempotent_key = source_ref + expense_type + 目标维度，唯一约束防重复分摊。
-- ============================================================================
CREATE TABLE IF NOT EXISTS `fin_cost_allocation` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `alloc_no` VARCHAR(32) NOT NULL COMMENT '分摊单号',
  `biz_date` DATE NOT NULL COMMENT '业务日期',
  `expense_type` TINYINT NOT NULL COMMENT '费用类型（枚举：1-券让利 2-配送补贴 3-佣金）',
  `source_ref` VARCHAR(64) COMMENT '来源单号：券实例/补贴单/佣金结算单号',
  `order_id` BIGINT COMMENT '订单ID（逻辑外键，订单级分摊）',
  `order_no` VARCHAR(22) COMMENT '订单号',
  `store_id` BIGINT NOT NULL DEFAULT 0 COMMENT '门店ID，0为全店口径',
  `sku_id` BIGINT COMMENT 'SKU ID（SKU级分摊，订单/门店级为空）',
  `alloc_basis` VARCHAR(10) NOT NULL DEFAULT 'AMOUNT' COMMENT '分摊依据（枚举：AMOUNT按金额 QTY按数量 EVEN均摊）',
  `base_amount` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '该行分摊基数（金额/数量/均摊恒为1）',
  `alloc_ratio` DECIMAL(8,6) COMMENT '该行分摊比例（0~1）',
  `alloc_amount` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '该行分摊金额',
  `total_amount` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '本次分摊总额（同批各行一致）',
  `idempotent_key` VARCHAR(80) COMMENT '幂等键：source_ref+expense_type+维度',
  `metric_version` INT NOT NULL DEFAULT 1 COMMENT '口径版本',
  `operator_emp_id` BIGINT COMMENT '经办员工ID',
  `remark` VARCHAR(255) COMMENT '备注',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cost_alloc_no` (`alloc_no`),
  UNIQUE KEY `uk_cost_alloc_idem` (`idempotent_key`),
  KEY `idx_cost_alloc_date` (`biz_date`, `store_id`, `expense_type`),
  KEY `idx_cost_alloc_source` (`source_ref`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='费用分摊明细';