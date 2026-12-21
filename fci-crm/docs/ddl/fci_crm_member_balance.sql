-- ============================================================================
-- 会员储值余额（REQ-MEMBER-005）
-- 目标库：单库 fci_retail（与 fci-crm-core/application.yml 默认 MYSQL_DB=fci_retail 一致）
-- 约定：snake_case、无物理外键（member_id 为逻辑外键，指向 crm_member.id）。
-- 说明：crm-member 运行时统一库为 fci_retail（见 infra/sql/fci_retail_schema.sql），
--       本文件仅补齐储值账户与流水两张表，可幂等重复执行。
-- ============================================================================
USE `fci_retail`;

CREATE TABLE IF NOT EXISTS `crm_member_balance` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` BIGINT NOT NULL COMMENT '会员ID（逻辑外键 crm_member.id）',
  `balance` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '储值余额',
  `total_recharge` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '累计充值入账（本金+赠送）',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '账户状态（枚举：0-冻结 1-正常）',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_balance_member` (`member_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员储值账户';

CREATE TABLE IF NOT EXISTS `crm_member_balance_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` BIGINT NOT NULL COMMENT '会员ID（逻辑外键 crm_member.id）',
  `change_type` TINYINT NOT NULL COMMENT '变动类型（枚举：1-充值 2-消费 3-退款 4-赠送）',
  `amount` DECIMAL(12,2) NOT NULL COMMENT '本次变动金额（正数增加、负数减少）',
  `before_balance` DECIMAL(12,2) NOT NULL COMMENT '变动前余额',
  `after_balance` DECIMAL(12,2) NOT NULL COMMENT '变动后余额',
  `ref_no` VARCHAR(64) NOT NULL COMMENT '关联单号（幂等键，配合 member_id+change_type 唯一）',
  `remark` VARCHAR(255) COMMENT '备注',
  `operator_emp_id` BIGINT COMMENT '操作人',
  `create_time` DATETIME NOT NULL COMMENT '发生时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_balance_record_idem` (`member_id`, `change_type`, `ref_no`),
  KEY `idx_balance_record_member` (`member_id`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员储值流水';