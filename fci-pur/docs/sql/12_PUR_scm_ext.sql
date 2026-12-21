-- ═══════════════════════════════════════════════════════════════
-- fci-pur 供应链采购补齐（SCM-002 询价比价 / SCM-004 到货预约 /
-- SCM-007 退供索赔 / SCM-008 供应商对账）
-- 统一库 fci_retail，单库多域；不建物理外键，跨表关联均为逻辑外键并建索引。
-- 金额一律 DECIMAL 两位小数，重量三位小数；写操作以 idempotency_key 幂等。
-- ═══════════════════════════════════════════════════════════════

-- [SCM-002] pur_inquiry | 询价单（单 SKU 询价，多家报价）
CREATE TABLE IF NOT EXISTS `pur_inquiry` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `inquiry_no` VARCHAR(32) NOT NULL COMMENT '询价单号',
  `store_id` BIGINT NOT NULL COMMENT '询价门店/仓ID',
  `sku_id` BIGINT NOT NULL COMMENT '询价 SKU ID',
  `purchase_qty` DECIMAL(10,3) NOT NULL COMMENT '计划采购数量kg/件',
  `expect_arrive_date` DATE COMMENT '期望到货日期',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-询价中 1-已定标 2-已取消）',
  `selected_supplier_id` BIGINT COMMENT '定标供应商ID',
  `remark` VARCHAR(255) COMMENT '备注',
  `idempotency_key` VARCHAR(64) COMMENT '创建幂等键',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_inquiry_no` (`inquiry_no`),
  UNIQUE KEY `uk_inquiry_idem` (`idempotency_key`),
  KEY `idx_inquiry_store_status` (`store_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='询价单';

-- [SCM-002] pur_inquiry_quote | 供应商报价与加权评分
CREATE TABLE IF NOT EXISTS `pur_inquiry_quote` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `inquiry_id` BIGINT NOT NULL COMMENT '询价单ID',
  `supplier_id` BIGINT NOT NULL COMMENT '报价供应商ID',
  `unit_price` DECIMAL(10,2) NOT NULL COMMENT '报价单价',
  `credit_days` INT NOT NULL DEFAULT 0 COMMENT '可给账期天数',
  `lead_time_days` INT NOT NULL DEFAULT 0 COMMENT '承诺到货时效（天）',
  `price_score` DECIMAL(5,2) COMMENT '价格得分（0-100）',
  `credit_score` DECIMAL(5,2) COMMENT '账期得分（0-100）',
  `lead_score` DECIMAL(5,2) COMMENT '时效得分（0-100）',
  `score` DECIMAL(5,2) COMMENT '综合加权得分（0-100）',
  `selected` TINYINT NOT NULL DEFAULT 0 COMMENT '是否中标：0-否 1-是',
  `remark` VARCHAR(255) COMMENT '备注',
  `idempotency_key` VARCHAR(64) COMMENT '报价幂等键',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_quote_idem` (`idempotency_key`),
  KEY `idx_quote_inquiry` (`inquiry_id`),
  KEY `idx_quote_inquiry_supplier` (`inquiry_id`, `supplier_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='询价供应商报价';

-- [SCM-004] pur_delivery_appointment | 供应商到货预约
CREATE TABLE IF NOT EXISTS `pur_delivery_appointment` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `appointment_no` VARCHAR(32) NOT NULL COMMENT '预约单号',
  `po_id` BIGINT COMMENT '关联采购单（可空）',
  `supplier_id` BIGINT NOT NULL COMMENT '供应商ID',
  `store_id` BIGINT NOT NULL COMMENT '到货门店/仓ID',
  `arrive_date` DATE NOT NULL COMMENT '预约到店日期',
  `time_window` VARCHAR(30) NOT NULL COMMENT '到店时间窗，如 05:00-07:00',
  `location_code` VARCHAR(30) COMMENT '卸货库位/月台编码',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-待确认 1-已确认 2-已到店 3-已取消）',
  `remark` VARCHAR(255) COMMENT '备注',
  `idempotency_key` VARCHAR(64) COMMENT '创建幂等键',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_appointment_no` (`appointment_no`),
  UNIQUE KEY `uk_appointment_idem` (`idempotency_key`),
  KEY `idx_appointment_store_date` (`store_id`, `arrive_date`),
  KEY `idx_appointment_supplier` (`supplier_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='供应商到货预约';

-- [SCM-007] pur_return_claim | 退供索赔单
CREATE TABLE IF NOT EXISTS `pur_return_claim` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `return_no` VARCHAR(32) NOT NULL COMMENT '退供单号',
  `supplier_id` BIGINT NOT NULL COMMENT '供应商ID',
  `receipt_id` BIGINT COMMENT '关联验收单ID',
  `po_id` BIGINT COMMENT '关联采购单ID',
  `batch_id` BIGINT COMMENT '不合格批次ID（STK 域逻辑外键）',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `return_qty` DECIMAL(10,3) NOT NULL COMMENT '退供数量kg/件',
  `deduction_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '扣款金额',
  `claim_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '索赔金额',
  `total_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '合计（扣款+索赔）',
  `issue_type` VARCHAR(30) COMMENT '问题类型：腐烂/冻伤/规格不符/农残超标',
  `reason` VARCHAR(255) COMMENT '退供原因',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-待确认 1-已确认 2-已驳回）',
  `score_delta` DECIMAL(5,2) COMMENT '本次对供应商评分的扣减分值',
  `idempotency_key` VARCHAR(64) COMMENT '创建幂等键',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_return_no` (`return_no`),
  UNIQUE KEY `uk_return_idem` (`idempotency_key`),
  KEY `idx_return_supplier_status` (`supplier_id`, `status`),
  KEY `idx_return_receipt` (`receipt_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='退供索赔单';

-- [SCM-008] pur_supplier_statement | 供应商对账单（按实收与索赔生成应付）
CREATE TABLE IF NOT EXISTS `pur_supplier_statement` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `statement_no` VARCHAR(32) NOT NULL COMMENT '对账单号',
  `supplier_id` BIGINT NOT NULL COMMENT '供应商ID',
  `period_start` DATE NOT NULL COMMENT '对账期间起',
  `period_end` DATE NOT NULL COMMENT '对账期间止',
  `receipt_amount` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '实收应付基数（验收合格金额汇总）',
  `claim_amount` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '索赔扣减（退供索赔汇总）',
  `payable_amount` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '应付金额（实收-索赔）',
  `paid_amount` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '已付金额',
  `credit_days` INT COMMENT '账期天数快照',
  `due_date` DATE COMMENT '应付款到期日（period_end+账期）',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-待付款 1-部分付款 2-已结清）',
  `idempotency_key` VARCHAR(64) COMMENT '生成幂等键',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_statement_no` (`statement_no`),
  UNIQUE KEY `uk_statement_period` (`supplier_id`, `period_start`, `period_end`),
  KEY `idx_statement_supplier_status` (`supplier_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='供应商对账单';

-- [SCM-008] pur_supplier_payment | 供应商账期付款记录
CREATE TABLE IF NOT EXISTS `pur_supplier_payment` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `payment_no` VARCHAR(32) NOT NULL COMMENT '付款单号',
  `statement_id` BIGINT NOT NULL COMMENT '对账单ID',
  `supplier_id` BIGINT NOT NULL COMMENT '供应商ID',
  `amount` DECIMAL(12,2) NOT NULL COMMENT '本次付款金额',
  `pay_date` DATE NOT NULL COMMENT '付款日期',
  `pay_method` VARCHAR(20) COMMENT '付款方式：TRANSFER/CASH',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：1-成功 2-失败）',
  `idempotency_key` VARCHAR(64) COMMENT '付款幂等键',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_payment_no` (`payment_no`),
  UNIQUE KEY `uk_payment_idem` (`idempotency_key`),
  KEY `idx_payment_statement` (`statement_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='供应商账期付款记录';