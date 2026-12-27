-- ============================================================
-- FCI 扩展功能建表脚本（2026-12-25）
-- 覆盖：SYS薪酬、ART分级标准/图册、PUR供应商评分、STORE离线交易、
--      OMP购物车/投放位、OMS退货收货/履约策略、CRM成长值/团购分佣
-- 单库 fci_retail，无物理外键，utf8mb4
-- ============================================================
USE fci_retail;

CREATE TABLE IF NOT EXISTS `employee_payroll` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `payroll_no` VARCHAR(32) NOT NULL COMMENT '工资单号',
  `employee_id` BIGINT NOT NULL COMMENT '员工ID（逻辑外键）',
  `store_id` BIGINT NULL COMMENT '门店ID（逻辑外键）',
  `period` VARCHAR(7) NOT NULL COMMENT '薪资期间 yyyy-MM',
  `base_salary` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '基本工资',
  `attendance_days` INT NOT NULL DEFAULT 0 COMMENT '出勤天数',
  `overtime_minutes` INT NOT NULL DEFAULT 0 COMMENT '加班分钟',
  `commission_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '提成金额',
  `deduction_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '扣款金额',
  `gross_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '应发合计',
  `net_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '实发金额',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0草稿 1已核算 2已发放',
  `pay_time` DATETIME NULL COMMENT '发放时间',
  `remark` VARCHAR(255) NULL,
  `create_time` DATETIME NOT NULL,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_payroll_no` (`payroll_no`),
  KEY `idx_payroll_emp_period` (`employee_id`,`period`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='员工工资单（简化算薪，三期能力基础）';

CREATE TABLE IF NOT EXISTS `art_grade_standard` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `category_id` BIGINT NOT NULL COMMENT '商品分类ID（逻辑外键）',
  `grade_code` VARCHAR(10) NOT NULL COMMENT '等级编码：A/B/C/等外',
  `grade_name` VARCHAR(20) NOT NULL COMMENT '等级名称',
  `min_weight` DECIMAL(10,3) NULL COMMENT '单果重下限(g)',
  `max_weight` DECIMAL(10,3) NULL COMMENT '单果重上限(g)',
  `min_sugar` DECIMAL(5,2) NULL COMMENT '糖度下限',
  `max_sugar` DECIMAL(5,2) NULL COMMENT '糖度上限',
  `appearance_pass_rate` DECIMAL(5,4) NULL COMMENT '外观合格率',
  `price_factor` DECIMAL(5,2) NOT NULL DEFAULT 1.00 COMMENT '等级价系数',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：0停用 1启用',
  `create_time` DATETIME NOT NULL,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_grade_category_code` (`category_id`,`grade_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='果品分级标准（REQ-PROD-003）';

CREATE TABLE IF NOT EXISTS `art_product_image` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `product_id` BIGINT NOT NULL COMMENT '商品ID（逻辑外键）',
  `image_url` VARCHAR(255) NOT NULL COMMENT '图片地址',
  `image_type` TINYINT NOT NULL DEFAULT 1 COMMENT '类型：1主图 2详情 3图册',
  `sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序',
  `create_time` DATETIME NOT NULL,
  `is_deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_image_product` (`product_id`,`image_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品图片/图册';

CREATE TABLE IF NOT EXISTS `pur_supplier_score` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `supplier_id` BIGINT NOT NULL COMMENT '供应商ID（逻辑外键）',
  `period` VARCHAR(7) NOT NULL COMMENT '评分周期 yyyy-MM',
  `receipt_pass_rate` DECIMAL(5,4) NOT NULL DEFAULT 1.0000 COMMENT '验收合格率',
  `on_time_rate` DECIMAL(5,4) NOT NULL DEFAULT 1.0000 COMMENT '准时到货率',
  `claim_count` INT NOT NULL DEFAULT 0 COMMENT '索赔次数',
  `claim_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '索赔金额',
  `score` DECIMAL(5,2) NOT NULL DEFAULT 0.00 COMMENT '综合评分',
  `grade` VARCHAR(2) NOT NULL DEFAULT 'B' COMMENT '评级：A/B/C',
  `order_limit` INT NOT NULL DEFAULT 20 COMMENT '周期限单量（0=停止下单）',
  `create_time` DATETIME NOT NULL,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_supplier_period` (`supplier_id`,`period`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='供应商周期评分与限单（REQ-SCM-006）';

CREATE TABLE IF NOT EXISTS `store_offline_trade` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `trade_no` VARCHAR(32) NOT NULL COMMENT '离线交易号',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `employee_id` BIGINT NULL COMMENT '收银员ID',
  `trade_time` DATETIME NOT NULL COMMENT '交易时间',
  `amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '金额',
  `payment_method` VARCHAR(20) NOT NULL DEFAULT 'CASH' COMMENT '支付方式',
  `payload_json` TEXT NULL COMMENT '离线交易原始报文',
  `sync_status` TINYINT NOT NULL DEFAULT 0 COMMENT '同步状态：0待同步 1已同步 2同步失败',
  `idempotency_key` VARCHAR(64) NULL COMMENT '幂等键',
  `create_time` DATETIME NOT NULL,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_offline_trade_no` (`trade_no`),
  UNIQUE KEY `uk_offline_idem` (`idempotency_key`),
  KEY `idx_offline_store_status` (`store_id`,`sync_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='离线收银交易（断网补传）';

CREATE TABLE IF NOT EXISTS `omp_cart` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` BIGINT NOT NULL COMMENT '会员ID',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `create_time` DATETIME NOT NULL,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cart_member_store` (`member_id`,`store_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='线上购物车';

CREATE TABLE IF NOT EXISTS `omp_cart_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `cart_id` BIGINT NOT NULL COMMENT '购物车ID',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `qty` DECIMAL(10,3) NOT NULL DEFAULT 1.000 COMMENT '数量',
  `unit_price` DECIMAL(10,2) NULL COMMENT '加车单价',
  `create_time` DATETIME NOT NULL,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cart_sku` (`cart_id`,`sku_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='购物车明细';

CREATE TABLE IF NOT EXISTS `omp_campaign_slot` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `slot_code` VARCHAR(32) NOT NULL COMMENT '投放位编码',
  `slot_name` VARCHAR(50) NOT NULL COMMENT '投放位名称',
  `slot_type` TINYINT NOT NULL DEFAULT 1 COMMENT '类型：1首页 2专题 3活动',
  `store_id` BIGINT NOT NULL DEFAULT 0 COMMENT '门店ID，0=全部门店',
  `channel_code` VARCHAR(20) NULL COMMENT '渠道编码',
  `sku_id` BIGINT NULL COMMENT '关联SKU',
  `start_time` DATETIME NULL COMMENT '开始时间',
  `end_time` DATETIME NULL COMMENT '结束时间',
  `sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：0停用 1启用',
  `create_time` DATETIME NOT NULL,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_slot_code` (`slot_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='渠道投放位（首页/专题/活动）';

CREATE TABLE IF NOT EXISTS `oms_return_receipt` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `receipt_no` VARCHAR(32) NOT NULL COMMENT '退货收货单号',
  `ticket_no` VARCHAR(32) NOT NULL COMMENT '售后工单号',
  `order_id` BIGINT NOT NULL COMMENT '订单ID',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `batch_id` BIGINT NULL COMMENT '批次ID',
  `return_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '退货数量',
  `inspect_result` TINYINT NOT NULL DEFAULT 0 COMMENT '复检结果：0待检 1合格 2不合格',
  `inspect_remark` VARCHAR(255) NULL COMMENT '复检备注',
  `stock_action` TINYINT NOT NULL DEFAULT 0 COMMENT '库存动作：0待处理 1回库 2报损',
  `operator_emp_id` BIGINT NULL COMMENT '操作人',
  `create_time` DATETIME NOT NULL,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_return_receipt_no` (`receipt_no`),
  KEY `idx_return_ticket` (`ticket_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='退货实物回收与复检单';

CREATE TABLE IF NOT EXISTS `oms_fulfillment_policy` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `policy_code` VARCHAR(32) NOT NULL COMMENT '策略编码',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `warehouse_id` BIGINT NOT NULL COMMENT '履约仓ID',
  `priority` INT NOT NULL DEFAULT 1 COMMENT '优先级，小者优先',
  `min_stock_rate` DECIMAL(5,4) NOT NULL DEFAULT 0.2000 COMMENT '最低库存满足率',
  `radius_km` DECIMAL(8,2) NOT NULL DEFAULT 10.00 COMMENT '覆盖半径(km)',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：0停用 1启用',
  `create_time` DATETIME NOT NULL,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_policy_code` (`policy_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单履约路由策略（中心仓/门店直发）';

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

-- 工资单流水（薪酬核算状态变更）
CREATE TABLE IF NOT EXISTS `employee_payroll_log` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `payroll_id` BIGINT NOT NULL COMMENT '工资单ID',
  `action` VARCHAR(20) NOT NULL COMMENT '动作：CREATE/PAY/ADJUST',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0草稿 1已核算 2已发放',
  `remark` VARCHAR(255) NULL COMMENT '备注',
  `operator_emp_id` BIGINT NULL COMMENT '操作人',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_payroll_log` (`payroll_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='员工工资单流水';


CREATE TABLE IF NOT EXISTS `omp_platform_order` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `platform_id` BIGINT NOT NULL COMMENT '平台ID',
  `platform_order_no` VARCHAR(64) NOT NULL COMMENT '平台订单号',
  `sku_id` BIGINT NULL COMMENT 'SKU ID',
  `qty` INT NOT NULL DEFAULT 1 COMMENT '数量',
  `amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '订单金额',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0待接单 1已接单 2已完成 3失败',
  `retry_count` INT NOT NULL DEFAULT 0 COMMENT '重试次数',
  `payload_json` TEXT NULL COMMENT '平台原始报文',
  `create_time` DATETIME NOT NULL,
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_platform_order_no` (`platform_order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='第三方平台订单接入';
