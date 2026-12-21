-- ============================================================================
-- fci-art 加工品与组合装（PROD-007）+ 档案变更追溯（PROD-008）
-- 目标库：单库 fci_retail（与 fci-art-core/application.yml 默认 MYSQL_DB=fci_retail 一致）
-- 约定：snake_case、无物理外键（跨表以逻辑外键）。JPA 实体映射见 com.fci.art.entity.T*。
-- ============================================================================
USE `fci_retail`;

CREATE TABLE IF NOT EXISTS `art_recipe` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `recipe_no` VARCHAR(32) NOT NULL COMMENT '配方编号',
  `output_sku_id` BIGINT NOT NULL COMMENT '产出加工品SKU（逻辑外键 art_sku.id）',
  `recipe_name` VARCHAR(100) NOT NULL COMMENT '配方名称',
  `loss_rate` DECIMAL(6,4) DEFAULT 0.0000 COMMENT '整体损耗率（0~1）',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：0-停用 1-启用',
  `remark` VARCHAR(255) COMMENT '备注',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_recipe_no` (`recipe_no`),
  KEY `idx_recipe_output_sku` (`output_sku_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='果切加工配方主表';

CREATE TABLE IF NOT EXISTS `art_recipe_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `recipe_id` BIGINT NOT NULL COMMENT '配方ID（逻辑外键 art_recipe.id）',
  `material_sku_id` BIGINT NOT NULL COMMENT '原料SKU（逻辑外键 art_sku.id）',
  `ratio` DECIMAL(7,4) NOT NULL DEFAULT 0.0000 COMMENT '原料占比（0~1）',
  `loss_rate` DECIMAL(6,4) DEFAULT 0.0000 COMMENT '该原料损耗率（0~1）',
  `remark` VARCHAR(255) COMMENT '备注',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_recipe_item_recipe` (`recipe_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='果切加工配方原料明细';

CREATE TABLE IF NOT EXISTS `art_combo` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `combo_no` VARCHAR(32) NOT NULL COMMENT '组合编号',
  `combo_sku_id` BIGINT NOT NULL COMMENT '礼盒组合SKU（逻辑外键 art_sku.id）',
  `combo_name` VARCHAR(100) NOT NULL COMMENT '组合名称',
  `split_rule` VARCHAR(20) NOT NULL DEFAULT 'BY_PRICE' COMMENT '拆价规则：BY_PRICE-按价占比 BY_QTY-按数量占比 FIXED-固定额',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：0-停用 1-启用',
  `remark` VARCHAR(255) COMMENT '备注',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_combo_no` (`combo_no`),
  KEY `idx_combo_sku` (`combo_sku_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='礼盒组合主表';

CREATE TABLE IF NOT EXISTS `art_combo_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `combo_id` BIGINT NOT NULL COMMENT '组合ID（逻辑外键 art_combo.id）',
  `sku_id` BIGINT NOT NULL COMMENT '组合内SKU（逻辑外键 art_sku.id）',
  `qty` DECIMAL(10,3) NOT NULL DEFAULT 1.000 COMMENT '数量',
  `fixed_price` DECIMAL(10,2) COMMENT '固定拆价（FIXED 规则用）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_combo_item_combo` (`combo_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='礼盒组合明细与拆价';

CREATE TABLE IF NOT EXISTS `art_change_log` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `biz_type` VARCHAR(20) NOT NULL COMMENT '业务类型：PRODUCT/SKU/PRICE',
  `biz_id` BIGINT NOT NULL COMMENT '业务单据ID',
  `ref_sku_id` BIGINT COMMENT '关联SKU（按SKU查询用，商品级变更可为空）',
  `field_name` VARCHAR(50) NOT NULL COMMENT '变更字段',
  `before_value` VARCHAR(500) COMMENT '变更前值',
  `after_value` VARCHAR(500) COMMENT '变更后值',
  `operator_emp_id` BIGINT COMMENT '操作人',
  `operator_type` VARCHAR(20) COMMENT '操作人类型：EMPLOYEE/SYSTEM',
  `change_time` DATETIME NOT NULL COMMENT '变更时间',
  `remark` VARCHAR(255) COMMENT '备注',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_change_biz` (`biz_type`, `biz_id`),
  KEY `idx_change_sku` (`ref_sku_id`),
  KEY `idx_change_operator` (`operator_emp_id`),
  KEY `idx_change_time` (`change_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品/价格关键字段变更追溯';