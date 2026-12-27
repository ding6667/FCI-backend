-- ============================================================================
-- 模块：SYS 员工管理
-- 来源：本机 MySQL 9.3 实例 fci_retail 库实际落库结构（2026-12-25 导出）
-- 统计：14 张表，测试数据 889 行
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
DROP TABLE IF EXISTS `employee_approval_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `employee_approval_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `approval_no` varchar(32) NOT NULL COMMENT '审批单号',
  `biz_type` varchar(30) NOT NULL COMMENT '业务类型（枚举：PRICE-改价 WASTE-报损 REFUND-退款 RETURN-退货 WEIGHT-手工改重 TRANSFER-调拨 PURCHASE-采购 EXPIRY-临期折价 INVOICE-开票）',
  `biz_id` bigint NOT NULL COMMENT '被审批业务主键',
  `biz_no` varchar(32) DEFAULT NULL COMMENT '被审批业务单据号（冗余便于检索）',
  `apply_emp_id` bigint NOT NULL COMMENT '申请人员工ID',
  `apply_amount` decimal(10,2) DEFAULT '0.00' COMMENT '申请涉及金额',
  `need_level` tinyint NOT NULL DEFAULT '1' COMMENT '所需审批层级',
  `approver_emp_id` bigint DEFAULT NULL COMMENT '审批人员工ID',
  `approve_result` tinyint NOT NULL DEFAULT '0' COMMENT '审批结果（枚举：0-待审 1-通过 2-驳回 3-撤回）',
  `approve_time` datetime DEFAULT NULL COMMENT '审批时间',
  `approve_remark` varchar(255) DEFAULT NULL COMMENT '审批意见（驳回必填）',
  `snapshot_json` json DEFAULT NULL COMMENT '申请时业务快照，防止事后被改',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_approval_record_approval_no` (`approval_no`),
  KEY `idx_approval_biz` (`biz_type`,`biz_id`),
  KEY `idx_approval_approver` (`approver_emp_id`,`approve_result`)
) ENGINE=InnoDB AUTO_INCREMENT=20 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='敏感操作审批留痕';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `employee_attendance`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `employee_attendance` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `employee_id` bigint NOT NULL,
  `store_id` bigint NOT NULL,
  `work_date` date NOT NULL,
  `should_minutes` int NOT NULL DEFAULT '0' COMMENT '应出勤分钟',
  `actual_minutes` int NOT NULL DEFAULT '0' COMMENT '实出勤分钟',
  `late_minutes` int NOT NULL DEFAULT '0',
  `early_minutes` int NOT NULL DEFAULT '0',
  `absent_flag` tinyint NOT NULL DEFAULT '0',
  `overtime_minutes` int NOT NULL DEFAULT '0',
  `locked_flag` tinyint NOT NULL DEFAULT '0' COMMENT '鐢ㄤ簬绠楄柂鍚庨攣瀹',
  `source` tinyint NOT NULL DEFAULT '1' COMMENT '1导入 2手工 3补卡',
  `create_time` datetime NOT NULL,
  `update_time` datetime NOT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_attendance_emp_date` (`employee_id`,`work_date`),
  KEY `idx_attendance_store_date` (`store_id`,`work_date`)
) ENGINE=InnoDB AUTO_INCREMENT=42 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='鑰冨嫟鏃ユ眹鎬';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `employee_attendance_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `employee_attendance_record` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `employee_id` bigint NOT NULL,
  `punch_time` datetime NOT NULL,
  `device_id` varchar(50) DEFAULT NULL,
  `source` tinyint NOT NULL DEFAULT '1' COMMENT '1打卡机 2手工补卡',
  `create_time` datetime NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_punch_emp_time` (`employee_id`,`punch_time`)
) ENGINE=InnoDB AUTO_INCREMENT=1016 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='鎵撳崱鏄庣粏锛堝?閮ㄥ?鍏ワ級';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `employee_employee`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `employee_employee` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `emp_no` varchar(20) NOT NULL COMMENT '员工编号',
  `emp_name` varchar(50) NOT NULL COMMENT '姓名',
  `phone` varchar(20) NOT NULL COMMENT '手机号',
  `store_id` bigint DEFAULT NULL COMMENT '所属门店ID',
  `login_name` varchar(50) NOT NULL COMMENT '登录名',
  `pwd_hash` varchar(128) NOT NULL COMMENT '口令散列（bcrypt，不存明文）',
  `job_title` varchar(50) DEFAULT NULL COMMENT '岗位：店长/值班经理/收银员/仓管/采购',
  `approval_limit` decimal(10,2) DEFAULT '0.00' COMMENT '可自批额度（BR-07 额度制）',
  `health_cert_no` varchar(50) DEFAULT NULL COMMENT '健康证编号（食安从业要求）',
  `health_cert_expire` date DEFAULT NULL COMMENT '健康证到期日',
  `entry_date` date DEFAULT NULL COMMENT '入职日期',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态（枚举：0-离职 1-在职 2-冻结）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  `id_card` varchar(30) DEFAULT NULL COMMENT '身份证号（脱敏展示）',
  `gender` tinyint DEFAULT NULL COMMENT '性别（枚举：1-男 2-女）',
  `birth_date` date DEFAULT NULL COMMENT '出生日期',
  `emergency_contact` varchar(50) DEFAULT NULL COMMENT '紧急联系人',
  `emergency_phone` varchar(20) DEFAULT NULL COMMENT '紧急联系电话',
  `address` varchar(255) DEFAULT NULL COMMENT '住址',
  `employment_type` tinyint NOT NULL DEFAULT '1' COMMENT '用工类型（枚举：1-全职 2-兼职 3-小时工）',
  `probation_end` date DEFAULT NULL COMMENT '试用期结束日',
  `contract_start` date DEFAULT NULL COMMENT '合同起始日',
  `contract_end` date DEFAULT NULL COMMENT '合同到期日',
  `leave_date` date DEFAULT NULL COMMENT '离职日期',
  `leave_reason` varchar(255) DEFAULT NULL COMMENT '离职原因',
  `supervisor_id` bigint DEFAULT NULL COMMENT '直属上级员工ID（逻辑外键）',
  `rehire_flag` tinyint NOT NULL DEFAULT '0' COMMENT '是否可复职（枚举：0-否 1-是）',
  `last_login_time` datetime DEFAULT NULL COMMENT '最近登录时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_employee_emp_no` (`emp_no`),
  UNIQUE KEY `uk_employee_phone` (`phone`),
  UNIQUE KEY `uk_employee_login_name` (`login_name`)
) ENGINE=InnoDB AUTO_INCREMENT=19 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='员工与账号';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `employee_employee_certificate`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `employee_employee_certificate` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `employee_id` bigint NOT NULL,
  `cert_type` varchar(30) NOT NULL COMMENT 'HEALTH/ONBOARD/TRAINING/OTHER',
  `cert_no` varchar(50) DEFAULT NULL,
  `issuer` varchar(100) DEFAULT NULL,
  `valid_from` date DEFAULT NULL,
  `valid_to` date DEFAULT NULL,
  `attachment` varchar(255) DEFAULT NULL,
  `create_time` datetime NOT NULL,
  `update_time` datetime NOT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_cert_emp` (`employee_id`),
  KEY `idx_cert_valid_to` (`valid_to`)
) ENGINE=InnoDB AUTO_INCREMENT=1011 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='鍛樺伐璇佺収鍙拌处';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `employee_employee_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `employee_employee_role` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `employee_id` bigint NOT NULL COMMENT '员工ID',
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `grant_by` bigint DEFAULT NULL COMMENT '授权人员工ID',
  `grant_time` datetime NOT NULL COMMENT '授权时间',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_employee_role` (`employee_id`,`role_id`)
) ENGINE=InnoDB AUTO_INCREMENT=23 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='员工-角色关联（M:N 中间表）';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `employee_leave_balance`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `employee_leave_balance` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `employee_id` bigint NOT NULL,
  `leave_type` varchar(20) NOT NULL,
  `year` int NOT NULL,
  `total_hours` decimal(8,2) NOT NULL DEFAULT '0.00',
  `used_hours` decimal(8,2) NOT NULL DEFAULT '0.00',
  `create_time` datetime NOT NULL,
  `update_time` datetime NOT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_balance_emp_type_year` (`employee_id`,`leave_type`,`year`)
) ENGINE=InnoDB AUTO_INCREMENT=55 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='鍋囨湡浣欓?';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `employee_leave_request`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `employee_leave_request` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `employee_id` bigint NOT NULL,
  `leave_type` varchar(20) NOT NULL COMMENT 'ANNUAL/SICK/PERSONAL/MARRIAGE/FUNERAL/MATERNITY/COMPENSATORY',
  `start_time` datetime NOT NULL,
  `end_time` datetime NOT NULL,
  `duration_hours` decimal(8,2) NOT NULL,
  `reason` varchar(255) DEFAULT NULL,
  `attachment` varchar(255) DEFAULT NULL,
  `approval_no` varchar(32) DEFAULT NULL,
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '0待审 1通过 2驳回 3撤销',
  `create_time` datetime NOT NULL,
  `update_time` datetime NOT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_leave_emp_status` (`employee_id`,`status`),
  KEY `idx_leave_approval` (`approval_no`)
) ENGINE=InnoDB AUTO_INCREMENT=1007 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='璇峰亣鍗';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `employee_operation_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `employee_operation_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `operator_emp_id` bigint DEFAULT NULL COMMENT '操作人（顾客侧动作为空）',
  `operator_type` tinyint NOT NULL DEFAULT '1' COMMENT '操作人类型（枚举：1-员工 2-顾客 3-系统任务 4-第三方平台回调）',
  `module` varchar(30) NOT NULL COMMENT '模块：ART/PUR/STK/STORE/OMP/OMS/CRM/FIN',
  `action` varchar(50) NOT NULL COMMENT '动作，如 PRICE_CHANGE',
  `target_type` varchar(30) DEFAULT NULL COMMENT '对象类型',
  `target_id` bigint DEFAULT NULL COMMENT '对象主键',
  `before_json` json DEFAULT NULL COMMENT '变更前内容',
  `after_json` json DEFAULT NULL COMMENT '变更后内容',
  `client_ip` varchar(50) DEFAULT NULL COMMENT '来源IP',
  `create_time` datetime NOT NULL COMMENT '操作时间',
  PRIMARY KEY (`id`),
  KEY `idx_oplog_module_time` (`module`,`create_time`),
  KEY `idx_oplog_target` (`target_type`,`target_id`)
) ENGINE=InnoDB AUTO_INCREMENT=1073 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='操作审计日志';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `employee_permission`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `employee_permission` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `perm_code` varchar(80) NOT NULL COMMENT '权限编码，如 art:price:change',
  `perm_name` varchar(50) NOT NULL COMMENT '权限名称',
  `perm_type` tinyint NOT NULL DEFAULT '1' COMMENT '类型（枚举：1-菜单 2-按钮 3-接口）',
  `parent_id` bigint DEFAULT '0' COMMENT '父权限ID（自关联，0为根）',
  `api_path` varchar(255) DEFAULT NULL COMMENT '受控接口路径',
  `sort_order` int DEFAULT '0' COMMENT '排序',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_permission_perm_code` (`perm_code`)
) ENGINE=InnoDB AUTO_INCREMENT=9007 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='权限点';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `employee_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `employee_role` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `role_code` varchar(50) NOT NULL COMMENT '角色编码',
  `role_name` varchar(50) NOT NULL COMMENT '角色名称',
  `data_scope` varchar(20) NOT NULL DEFAULT 'STORE' COMMENT '数据范围（枚举：ALL-总部 REGION-区域 STORE-本店 SELF-本人）',
  `is_builtin` tinyint NOT NULL DEFAULT '0' COMMENT '是否内置角色（不可删）',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态（枚举：0-停用 1-启用）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_role_code` (`role_code`)
) ENGINE=InnoDB AUTO_INCREMENT=13 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `employee_role_permission`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `employee_role_permission` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `perm_id` bigint NOT NULL COMMENT '权限ID',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_perm` (`role_id`,`perm_id`)
) ENGINE=InnoDB AUTO_INCREMENT=831 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色-权限关联（M:N 中间表）';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `employee_shift`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `employee_shift` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `store_id` bigint NOT NULL COMMENT '门店',
  `shift_code` varchar(20) NOT NULL COMMENT '班次编码',
  `shift_name` varchar(50) NOT NULL,
  `start_time` time NOT NULL,
  `end_time` time NOT NULL,
  `break_minutes` int NOT NULL DEFAULT '0',
  `cross_day` tinyint NOT NULL DEFAULT '0' COMMENT '是否跨天',
  `status` tinyint NOT NULL DEFAULT '1',
  `remark` varchar(255) DEFAULT NULL,
  `create_time` datetime NOT NULL,
  `update_time` datetime NOT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_shift_store_code` (`store_id`,`shift_code`),
  KEY `idx_shift_store` (`store_id`)
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='鐝??瀹氫箟';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `employee_work_schedule`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `employee_work_schedule` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `store_id` bigint NOT NULL,
  `employee_id` bigint NOT NULL,
  `work_date` date NOT NULL,
  `shift_id` bigint NOT NULL,
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '0草稿 1发布 2锁定',
  `published_by` bigint DEFAULT NULL,
  `published_time` datetime DEFAULT NULL,
  `remark` varchar(255) DEFAULT NULL,
  `create_time` datetime NOT NULL,
  `update_time` datetime NOT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_schedule_emp_date` (`employee_id`,`work_date`),
  KEY `idx_schedule_store_date` (`store_id`,`work_date`),
  KEY `idx_schedule_shift` (`shift_id`)
) ENGINE=InnoDB AUTO_INCREMENT=52 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='鎺掔彮锛堜竴浜轰竴澶╂渶澶氫竴鐝?級';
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
