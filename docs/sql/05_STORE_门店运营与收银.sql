-- ============================================================================
-- 模块：STORE 门店运营与收银
-- 来源：本机 MySQL 9.3 实例 fci_retail 库实际落库结构（2026-12-25 导出）
-- 统计：10 张表，测试数据 60 行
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
DROP TABLE IF EXISTS `store_cashier_shift_detail`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `store_cashier_shift_detail` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `cashier_emp_id` bigint NOT NULL COMMENT '收银员',
  `counter_id` bigint NOT NULL COMMENT '收银台ID',
  `shift_date` date NOT NULL COMMENT '班次日期',
  `shift_time` varchar(10) NOT NULL COMMENT '班次时段（枚举：早班 中班 晚班）',
  `shift_start` datetime DEFAULT NULL COMMENT '实际上岗时间',
  `shift_end` datetime DEFAULT NULL COMMENT '实际离岗时间',
  `start_cash` decimal(10,2) DEFAULT '0.00' COMMENT '开班钱箱备用金',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注：顶班/换班说明',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cashier_shift` (`cashier_emp_id`,`counter_id`,`shift_date`,`shift_time`),
  KEY `idx_csd_emp` (`cashier_emp_id`,`shift_date`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='收银员排班明细表（BCNF 分解表2）';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `store_counter`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `store_counter` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_id` bigint NOT NULL COMMENT '门店ID',
  `counter_code` varchar(10) NOT NULL COMMENT '收银台编号，如 A01',
  `counter_name` varchar(50) DEFAULT NULL COMMENT '收银台名称',
  `counter_type` tinyint NOT NULL DEFAULT '1' COMMENT '类型（枚举：1-人工 2-自助 3-移动POS）',
  `device_no` varchar(50) DEFAULT NULL COMMENT 'POS 终端号',
  `scale_no` varchar(50) DEFAULT NULL COMMENT '电子秤编号（计量检定关联）',
  `printer_no` varchar(50) DEFAULT NULL COMMENT '小票打印机编号',
  `offline_capable` tinyint NOT NULL DEFAULT '0' COMMENT '是否支持离线收银',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态（枚举：0-停用 1-可用 2-故障）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_counter_counter_code` (`counter_code`),
  KEY `idx_counter_store` (`store_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='收银台与设备';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `store_counter_shift`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `store_counter_shift` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `counter_id` bigint NOT NULL COMMENT '收银台ID',
  `store_id` bigint NOT NULL COMMENT '门店ID',
  `shift_date` date NOT NULL COMMENT '班次日期',
  `shift_time` varchar(10) NOT NULL COMMENT '班次时段（枚举：早班 中班 晚班）',
  `cashier_emp_id` bigint NOT NULL COMMENT '本班次唯一负责人',
  `scheduled_by` bigint NOT NULL COMMENT '排班人',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-排定 1-出勤 2-换班 3-缺勤）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_counter_shift` (`counter_id`,`shift_date`,`shift_time`),
  KEY `idx_shift_store_date` (`store_id`,`shift_date`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='收银台班次岗位表（BCNF 分解表1）';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `store_daily_settlement`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `store_daily_settlement` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_id` bigint NOT NULL COMMENT '门店ID',
  `counter_id` bigint NOT NULL DEFAULT '0' COMMENT '收银台，0为全店汇总',
  `biz_date` date NOT NULL COMMENT '营业日期',
  `order_count` int NOT NULL DEFAULT '0' COMMENT '订单笔数',
  `receivable_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '应收合计',
  `received_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '实收合计',
  `cash_amount` decimal(10,2) DEFAULT '0.00' COMMENT '现金',
  `wechat_amount` decimal(10,2) DEFAULT '0.00' COMMENT '微信',
  `alipay_amount` decimal(10,2) DEFAULT '0.00' COMMENT '支付宝',
  `platform_amount` decimal(10,2) DEFAULT '0.00' COMMENT '三方平台代收',
  `refund_amount` decimal(10,2) DEFAULT '0.00' COMMENT '当日退款',
  `diff_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '差异＝实收-应收',
  `diff_level` tinyint DEFAULT NULL COMMENT '差异分级（判定树）（枚举：1-平账 |Δ|≤0.50 2-复核平账 0.50<|Δ|≤5.00 3-挂账上报 |Δ|>5.00）',
  `diff_reason` varchar(255) DEFAULT NULL COMMENT '差异原因',
  `cashier_emp_id` bigint NOT NULL COMMENT '当班收银员',
  `checker_emp_id` bigint DEFAULT NULL COMMENT '值班经理复核',
  `approval_id` bigint DEFAULT NULL COMMENT '挂账上报审批',
  `sign_url` varchar(255) DEFAULT NULL COMMENT '签字版日结单',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-待结 1-已平账 2-复核已平 3-挂账待核）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_settlement` (`store_id`,`counter_id`,`biz_date`,`cashier_emp_id`),
  KEY `idx_settlement_date` (`biz_date`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='日结单与长短款核对';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `store_food_safety_ledger`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `store_food_safety_ledger` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_id` bigint NOT NULL COMMENT '门店ID',
  `ledger_type` varchar(30) NOT NULL COMMENT '台账类型（枚举：INBOUND 进货查验 / MORNING 每日晨检 / TEMP 温控记录 / DISINFECT 消毒记录 / UNQUALIFIED 不合格品处置 / RETURN 退货销毁）',
  `biz_date` date NOT NULL COMMENT '业务日期',
  `sku_id` bigint DEFAULT NULL COMMENT '涉及SKU',
  `batch_id` bigint DEFAULT NULL COMMENT '涉及批次（逻辑外键）',
  `record_json` json DEFAULT NULL COMMENT '台账内容：温度曲线/人员/处置方式等',
  `operator_emp_id` bigint NOT NULL COMMENT '记录人',
  `checker_emp_id` bigint DEFAULT NULL COMMENT '复核人',
  `check_result` tinyint DEFAULT NULL COMMENT '监管核查结论（枚举：1-通过 2-限期整改 3-不合格）',
  `attachment_url` varchar(255) DEFAULT NULL COMMENT '凭证附件',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_ledger_store_date` (`store_id`,`biz_date`,`ledger_type`),
  KEY `idx_ledger_batch` (`batch_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='食安台账';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `store_reservation`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `store_reservation` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `book_no` varchar(32) NOT NULL COMMENT '预订单号',
  `store_id` bigint NOT NULL COMMENT '门店ID',
  `member_id` bigint NOT NULL COMMENT '会员ID',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `batch_id` bigint DEFAULT NULL COMMENT '锁定的批次（定金即锁货）',
  `reserve_qty` decimal(10,3) NOT NULL COMMENT '预订数量',
  `total_amount` decimal(10,2) NOT NULL COMMENT '预估总额',
  `deposit_amount` decimal(10,2) NOT NULL COMMENT '已收定金',
  `balance_amount` decimal(10,2) DEFAULT '0.00' COMMENT '待收尾款',
  `pickup_deadline` datetime NOT NULL COMMENT '自提截止时间',
  `pickup_code` varchar(10) DEFAULT NULL COMMENT '自提核销码',
  `order_id` bigint DEFAULT NULL COMMENT '转正后的正式订单',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-待付定金 1-已锁货 2-待自提 3-已核销 4-超时取消 5-违约没收）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_reservation_book_no` (`book_no`),
  KEY `idx_reservation_member` (`member_id`,`status`),
  KEY `idx_reservation_deadline` (`status`,`pickup_deadline`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='店内预订与定金锁货';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `store_shift_handover`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `store_shift_handover` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_id` bigint NOT NULL COMMENT '门店ID',
  `counter_id` bigint NOT NULL COMMENT '收银台',
  `shift_date` date NOT NULL COMMENT '班次日期',
  `shift_time` varchar(10) NOT NULL COMMENT '班次时段',
  `from_emp_id` bigint NOT NULL COMMENT '交班人',
  `to_emp_id` bigint NOT NULL COMMENT '接班人',
  `handover_cash` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '交接时钱箱现金',
  `sale_amount` decimal(10,2) DEFAULT '0.00' COMMENT '本班销售额',
  `cash_amount` decimal(10,2) DEFAULT '0.00' COMMENT '本班现金收款',
  `diff_amount` decimal(10,2) DEFAULT '0.00' COMMENT '本班长短款差异',
  `ticket_no_list` varchar(255) DEFAULT NULL COMMENT '未完结小票/退货单号',
  `checker_emp_id` bigint DEFAULT NULL COMMENT '监交人（值班经理）',
  `sign_time` datetime DEFAULT NULL COMMENT '双方签字时间',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-待交接 1-已交接 2-差异待核）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_handover` (`counter_id`,`shift_date`,`shift_time`),
  KEY `idx_handover_store` (`store_id`,`shift_date`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='交接班记录';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `store_store`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `store_store` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_code` varchar(50) NOT NULL COMMENT '门店编码',
  `store_name` varchar(100) NOT NULL COMMENT '门店名称',
  `region` varchar(50) NOT NULL COMMENT '所属区域，BI 下钻维度',
  `address` varchar(255) NOT NULL COMMENT '地址',
  `longitude` decimal(10,6) DEFAULT NULL COMMENT '经度，配送范围计算用',
  `latitude` decimal(10,6) DEFAULT NULL COMMENT '纬度',
  `contact_phone` varchar(20) DEFAULT NULL COMMENT '联系电话',
  `store_type` tinyint NOT NULL DEFAULT '1' COMMENT '类型（枚举：1-直营 2-加盟 3-前置仓）',
  `area_m2` decimal(10,2) DEFAULT NULL COMMENT '营业面积㎡',
  `business_hours` varchar(50) DEFAULT NULL COMMENT '营业时段，如 07:30-22:00',
  `open_date` date DEFAULT NULL COMMENT '开业日期',
  `manager_emp_id` bigint DEFAULT NULL COMMENT '店长员工ID（逻辑外键，避免与 t_employee.store_id 互指成环）',
  `supports_delivery` tinyint NOT NULL DEFAULT '1' COMMENT '是否支持配送',
  `supports_pickup` tinyint NOT NULL DEFAULT '1' COMMENT '是否支持自提',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态（枚举：0-停业 1-营业 2-筹备中）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_store_store_code` (`store_code`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='门店档案';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `store_store_license`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `store_store_license` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_id` bigint NOT NULL COMMENT '门店ID',
  `license_type` varchar(30) NOT NULL COMMENT '证照类型（枚举：BUSINESS 营业执照 / FOOD 食品经营许可证 / METER 计量器具检定证书 / FIRE 消防验收 / HEALTH 从业人员健康证汇总）',
  `license_no` varchar(80) NOT NULL COMMENT '证照编号',
  `issue_org` varchar(100) DEFAULT NULL COMMENT '发证机关',
  `valid_from` date DEFAULT NULL COMMENT '生效日',
  `valid_to` date NOT NULL COMMENT '到期日',
  `file_url` varchar(255) NOT NULL COMMENT '扫描件地址',
  `verify_status` tinyint NOT NULL DEFAULT '1' COMMENT '校验状态（枚举：0-待验 1-有效 2-过期 3-缺失）',
  `last_check_date` date DEFAULT NULL COMMENT '门店最近自查日期',
  `regulator_check_date` date DEFAULT NULL COMMENT '监管部门最近检查日期',
  `warn_days` int NOT NULL DEFAULT '60' COMMENT '到期预警天数',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_license_store` (`store_id`,`license_type`),
  KEY `idx_license_expire` (`valid_to`,`verify_status`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='门店证照';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `store_weighing_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `store_weighing_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `weigh_no` varchar(32) NOT NULL COMMENT '称重流水号',
  `store_id` bigint NOT NULL COMMENT '门店ID',
  `counter_id` bigint DEFAULT NULL COMMENT '收银台',
  `order_id` bigint DEFAULT NULL COMMENT '关联订单（逻辑外键）',
  `order_item_id` bigint DEFAULT NULL COMMENT '关联订单行（逻辑外键）',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `batch_id` bigint DEFAULT NULL COMMENT '批次（果切/预包装可空）',
  `weigh_source` tinyint NOT NULL DEFAULT '1' COMMENT '称重来源（枚举：1-店内电子秤 2-拣货复秤 3-顾客争议复秤 4-手工改重）',
  `gross_weight` decimal(10,3) NOT NULL COMMENT '毛重kg（DI-05）',
  `tare_weight` decimal(10,3) NOT NULL DEFAULT '0.000' COMMENT '皮重kg',
  `net_weight` decimal(10,3) NOT NULL COMMENT '净重kg＝毛-皮（BR-02）',
  `unit_price` decimal(10,2) NOT NULL COMMENT '计价单价 元/500g（DI-07）',
  `calc_amount` decimal(10,2) NOT NULL COMMENT '计价金额（BR-01 舍入后）',
  `diff_amount` decimal(10,2) DEFAULT '0.00' COMMENT '补差金额（BR-19）',
  `diff_flag` tinyint NOT NULL DEFAULT '0' COMMENT '是否超出补差阈值需顾客确认',
  `scale_no` varchar(50) DEFAULT NULL COMMENT '设备号，计量检定追溯',
  `operator_emp_id` bigint NOT NULL COMMENT '操作员',
  `approval_id` bigint DEFAULT NULL COMMENT '手工改重审批（BR-07）',
  `create_time` datetime NOT NULL COMMENT '称重时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_weighing_record_weigh_no` (`weigh_no`),
  KEY `idx_weigh_order` (`order_id`),
  KEY `idx_weigh_sku_time` (`sku_id`,`create_time`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='称重与复秤记录';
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
