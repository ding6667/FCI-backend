-- ============================================================================
-- 模块：PUR 进货与供应商
-- 来源：本机 MySQL 9.3 实例 fci_retail 库实际落库结构（2026-12-25 导出）
-- 统计：12 张表，测试数据 75 行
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
DROP TABLE IF EXISTS `pur_delivery_appointment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `pur_delivery_appointment` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `appointment_no` varchar(32) NOT NULL COMMENT '预约单号',
  `po_id` bigint DEFAULT NULL COMMENT '关联采购单（可空）',
  `supplier_id` bigint NOT NULL COMMENT '供应商ID',
  `store_id` bigint NOT NULL COMMENT '到货门店/仓ID',
  `arrive_date` date NOT NULL COMMENT '预约到店日期',
  `time_window` varchar(30) NOT NULL COMMENT '到店时间窗，如 05:00-07:00',
  `location_code` varchar(30) DEFAULT NULL COMMENT '卸货库位/月台编码',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-待确认 1-已确认 2-已到店 3-已取消）',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `idempotency_key` varchar(64) DEFAULT NULL COMMENT '创建幂等键',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_appointment_no` (`appointment_no`),
  UNIQUE KEY `uk_appointment_idem` (`idempotency_key`),
  KEY `idx_appointment_store_date` (`store_id`,`arrive_date`),
  KEY `idx_appointment_supplier` (`supplier_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='供应商到货预约';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `pur_goods_receipt`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `pur_goods_receipt` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `receipt_no` varchar(32) NOT NULL COMMENT '验收单号',
  `po_id` bigint DEFAULT NULL COMMENT '关联采购单，无单收货为空',
  `store_id` bigint NOT NULL COMMENT '收货门店/仓',
  `supplier_id` bigint NOT NULL COMMENT '供应商',
  `arrive_time` datetime NOT NULL COMMENT '到货时间',
  `vehicle_no` varchar(20) DEFAULT NULL COMMENT '车牌号，冷链追溯',
  `cold_chain_temp` decimal(5,2) DEFAULT NULL COMMENT '到货实测温度℃（冷链果品）',
  `total_gross_weight` decimal(10,3) DEFAULT NULL COMMENT '总毛重kg',
  `total_tare_weight` decimal(10,3) DEFAULT NULL COMMENT '总皮重kg（BR-02）',
  `total_net_weight` decimal(10,3) NOT NULL DEFAULT '0.000' COMMENT '总净重kg',
  `total_amount` decimal(10,2) DEFAULT NULL COMMENT '验收合格金额',
  `cert_check_status` tinyint NOT NULL DEFAULT '0' COMMENT '索证校验结果（BR-09）（枚举：0-未校验 1-齐全 2-缺失）',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-待验收 1-合格入库 2-部分拒收 3-整批拒收）',
  `reject_reason` varchar(255) DEFAULT NULL COMMENT '拒收原因',
  `operator_emp_id` bigint NOT NULL COMMENT '验收人',
  `approver_emp_id` bigint DEFAULT NULL COMMENT '超标扣重审批人（BR-07）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_goods_receipt_receipt_no` (`receipt_no`),
  KEY `idx_receipt_po` (`po_id`),
  KEY `idx_receipt_store_time` (`store_id`,`arrive_time`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='到货验收单';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `pur_inquiry`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `pur_inquiry` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `inquiry_no` varchar(32) NOT NULL COMMENT '询价单号',
  `store_id` bigint NOT NULL COMMENT '询价门店/仓ID',
  `sku_id` bigint NOT NULL COMMENT '询价 SKU ID',
  `purchase_qty` decimal(10,3) NOT NULL COMMENT '计划采购数量kg/件',
  `expect_arrive_date` date DEFAULT NULL COMMENT '期望到货日期',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-询价中 1-已定标 2-已取消）',
  `selected_supplier_id` bigint DEFAULT NULL COMMENT '定标供应商ID',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `idempotency_key` varchar(64) DEFAULT NULL COMMENT '创建幂等键',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_inquiry_no` (`inquiry_no`),
  UNIQUE KEY `uk_inquiry_idem` (`idempotency_key`),
  KEY `idx_inquiry_store_status` (`store_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='询价单';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `pur_inquiry_quote`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `pur_inquiry_quote` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `inquiry_id` bigint NOT NULL COMMENT '询价单ID',
  `supplier_id` bigint NOT NULL COMMENT '报价供应商ID',
  `unit_price` decimal(10,2) NOT NULL COMMENT '报价单价',
  `credit_days` int NOT NULL DEFAULT '0' COMMENT '可给账期天数',
  `lead_time_days` int NOT NULL DEFAULT '0' COMMENT '承诺到货时效（天）',
  `price_score` decimal(5,2) DEFAULT NULL COMMENT '价格得分（0-100）',
  `credit_score` decimal(5,2) DEFAULT NULL COMMENT '账期得分（0-100）',
  `lead_score` decimal(5,2) DEFAULT NULL COMMENT '时效得分（0-100）',
  `score` decimal(5,2) DEFAULT NULL COMMENT '综合加权得分（0-100）',
  `selected` tinyint NOT NULL DEFAULT '0' COMMENT '是否中标：0-否 1-是',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `idempotency_key` varchar(64) DEFAULT NULL COMMENT '报价幂等键',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_quote_idem` (`idempotency_key`),
  KEY `idx_quote_inquiry` (`inquiry_id`),
  KEY `idx_quote_inquiry_supplier` (`inquiry_id`,`supplier_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='询价供应商报价';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `pur_purchase_order`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `pur_purchase_order` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `po_no` varchar(32) NOT NULL COMMENT '采购单号',
  `supplier_id` bigint NOT NULL COMMENT '供应商ID',
  `store_id` bigint NOT NULL COMMENT '收货门店/仓ID',
  `order_type` tinyint NOT NULL DEFAULT '1' COMMENT '采购类型（枚举：1-中心仓集采 2-门店直采 3-临期补采 4-果切转制领料）',
  `suggest_source` varchar(50) DEFAULT NULL COMMENT '补货建议依据：安全库存/季节销量/缺货回补',
  `expect_arrive_date` date NOT NULL COMMENT '要求到货日期',
  `arrive_window` varchar(30) DEFAULT NULL COMMENT '到货时间窗，如 05:00-07:00',
  `total_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '含税总额',
  `tax_amount` decimal(10,2) DEFAULT '0.00' COMMENT '税额',
  `freight_amount` decimal(10,2) DEFAULT '0.00' COMMENT '运费',
  `arrived_amount` decimal(10,2) DEFAULT '0.00' COMMENT '已到货金额（回写）',
  `credit_days` int DEFAULT NULL COMMENT '本单账期，快照自供应商',
  `approval_id` bigint DEFAULT NULL COMMENT '超额审批单（BR-07/BR-08）',
  `creator_emp_id` bigint NOT NULL COMMENT '创建人',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-草稿 1-待审批 2-已下达 3-部分到货 4-已完成 5-已关闭 6-已作废）',
  `cancel_reason` varchar(255) DEFAULT NULL COMMENT '关闭/作废原因',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_purchase_order_po_no` (`po_no`),
  KEY `idx_po_supplier` (`supplier_id`,`status`),
  KEY `idx_po_store_date` (`store_id`,`expect_arrive_date`),
  KEY `idx_po_status_time` (`status`,`create_time`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='采购订单';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `pur_purchase_order_item`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `pur_purchase_order_item` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `po_id` bigint NOT NULL COMMENT '采购单ID',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `grade_required` varchar(10) DEFAULT NULL COMMENT '要求等级：A/B/C',
  `purchase_qty` decimal(10,3) NOT NULL COMMENT '采购数量kg/件',
  `tax_price` decimal(10,2) NOT NULL COMMENT '含税单价',
  `no_tax_price` decimal(10,2) DEFAULT NULL COMMENT '不含税单价',
  `amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '行金额',
  `arrived_qty` decimal(10,3) NOT NULL DEFAULT '0.000' COMMENT '已到货量（验收回写）',
  `rejected_qty` decimal(10,3) NOT NULL DEFAULT '0.000' COMMENT '拒收量',
  `last_arrive_time` datetime DEFAULT NULL COMMENT '最近到货时间',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_po_item` (`po_id`,`sku_id`,`grade_required`),
  KEY `idx_poi_sku` (`sku_id`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='采购订单明细';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `pur_receipt_item`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `pur_receipt_item` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `receipt_id` bigint NOT NULL COMMENT '验收单ID',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `grade` varchar(10) NOT NULL COMMENT '实测定级（BR-08）（枚举：A B C 等外）',
  `gross_weight` decimal(10,3) NOT NULL COMMENT '毛重kg',
  `tare_weight` decimal(10,3) NOT NULL DEFAULT '0.000' COMMENT '皮重kg',
  `net_weight` decimal(10,3) NOT NULL COMMENT '净重kg＝毛-皮（BR-02）',
  `deduction_weight` decimal(10,3) DEFAULT '0.000' COMMENT '扣重kg（水分/破损/超标）',
  `qualified_ratio` decimal(5,4) DEFAULT NULL COMMENT '合格率，如0.9200',
  `unit_price` decimal(10,2) DEFAULT NULL COMMENT '实结单价（扣重后）',
  `amount` decimal(10,2) DEFAULT NULL COMMENT '实结金额',
  `batch_id` bigint DEFAULT NULL COMMENT '验收生成的批次',
  `reject_weight` decimal(10,3) DEFAULT '0.000' COMMENT '拒收量kg',
  `issue_type` varchar(30) DEFAULT NULL COMMENT '问题类型：腐烂/冻伤/规格不符/农残超标',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_ri_receipt` (`receipt_id`),
  KEY `idx_ri_sku_grade` (`sku_id`,`grade`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='验收定级明细';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `pur_return_claim`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `pur_return_claim` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `return_no` varchar(32) NOT NULL COMMENT '退供单号',
  `supplier_id` bigint NOT NULL COMMENT '供应商ID',
  `receipt_id` bigint DEFAULT NULL COMMENT '关联验收单ID',
  `po_id` bigint DEFAULT NULL COMMENT '关联采购单ID',
  `batch_id` bigint DEFAULT NULL COMMENT '不合格批次ID（STK 域逻辑外键）',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `return_qty` decimal(10,3) NOT NULL COMMENT '退供数量kg/件',
  `deduction_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '扣款金额',
  `claim_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '索赔金额',
  `total_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '合计（扣款+索赔）',
  `issue_type` varchar(30) DEFAULT NULL COMMENT '问题类型：腐烂/冻伤/规格不符/农残超标',
  `reason` varchar(255) DEFAULT NULL COMMENT '退供原因',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-待确认 1-已确认 2-已驳回）',
  `score_delta` decimal(5,2) DEFAULT NULL COMMENT '本次对供应商评分的扣减分值',
  `idempotency_key` varchar(64) DEFAULT NULL COMMENT '创建幂等键',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_return_no` (`return_no`),
  UNIQUE KEY `uk_return_idem` (`idempotency_key`),
  KEY `idx_return_supplier_status` (`supplier_id`,`status`),
  KEY `idx_return_receipt` (`receipt_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='退供索赔单';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `pur_supplier`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `pur_supplier` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `supplier_code` varchar(20) NOT NULL COMMENT '供应商编码',
  `supplier_name` varchar(100) NOT NULL COMMENT '供应商名称',
  `supplier_type` tinyint NOT NULL DEFAULT '1' COMMENT '类型（枚举：1-产地合作社 2-一批商 3-二批商 4-品牌直供）',
  `contact_person` varchar(50) DEFAULT NULL COMMENT '联系人',
  `contact_phone` varchar(20) DEFAULT NULL COMMENT '联系电话',
  `tax_no` varchar(30) DEFAULT NULL COMMENT '纳税人识别号',
  `main_origin` varchar(100) DEFAULT NULL COMMENT '主营产地',
  `credit_days` int NOT NULL DEFAULT '0' COMMENT '账期天数（D2 资质与结算口径）',
  `quote_discount` decimal(5,4) DEFAULT NULL COMMENT '报价折扣率',
  `qualification_expire_date` date DEFAULT NULL COMMENT '主体资质到期日（BR-09 兜底校验）',
  `cooperation_score` decimal(5,2) DEFAULT NULL COMMENT '合作评分：到货及时率/合格率加权',
  `coop_status` tinyint NOT NULL DEFAULT '1' COMMENT '合作状态（枚举：0-暂停 1-合作中 2-黑名单）',
  `audit_status` tinyint NOT NULL DEFAULT '0' COMMENT '审核状态（枚举：0-待审 1-通过 2-驳回）',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_supplier_supplier_code` (`supplier_code`),
  KEY `idx_supplier_status` (`coop_status`,`audit_status`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='供应商档案';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `pur_supplier_certificate`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `pur_supplier_certificate` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `supplier_id` bigint NOT NULL COMMENT '供应商ID',
  `cert_type` varchar(30) NOT NULL COMMENT '证照类型（枚举：BUSINESS_LICENSE 营业执照 / FOOD_LICENSE 食品经营许可 / QUARANTINE 检验检疫证明 / NUCLEAR 核酸检测 / IMPORT 报关单 / ORIGIN 产地证明）',
  `cert_no` varchar(80) NOT NULL COMMENT '证照编号',
  `issue_org` varchar(100) DEFAULT NULL COMMENT '签发机构',
  `valid_from` date DEFAULT NULL COMMENT '生效日',
  `valid_to` date NOT NULL COMMENT '到期日',
  `file_url` varchar(255) NOT NULL COMMENT '扫描件地址',
  `verify_status` tinyint NOT NULL DEFAULT '0' COMMENT '校验状态（枚举：0-待验 1-有效 2-过期 3-缺失）',
  `warn_days` int NOT NULL DEFAULT '30' COMMENT '到期前预警天数',
  `last_check_date` date DEFAULT NULL COMMENT '最近核查日期',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_cert_supplier_type` (`supplier_id`,`cert_type`),
  KEY `idx_cert_valid_to` (`valid_to`,`verify_status`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='供应商证照与索证记录';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `pur_supplier_payment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `pur_supplier_payment` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `payment_no` varchar(32) NOT NULL COMMENT '付款单号',
  `statement_id` bigint NOT NULL COMMENT '对账单ID',
  `supplier_id` bigint NOT NULL COMMENT '供应商ID',
  `amount` decimal(12,2) NOT NULL COMMENT '本次付款金额',
  `pay_date` date NOT NULL COMMENT '付款日期',
  `pay_method` varchar(20) DEFAULT NULL COMMENT '付款方式：TRANSFER/CASH',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态（枚举：1-成功 2-失败）',
  `idempotency_key` varchar(64) DEFAULT NULL COMMENT '付款幂等键',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_payment_no` (`payment_no`),
  UNIQUE KEY `uk_payment_idem` (`idempotency_key`),
  KEY `idx_payment_statement` (`statement_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='供应商账期付款记录';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `pur_supplier_statement`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `pur_supplier_statement` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `statement_no` varchar(32) NOT NULL COMMENT '对账单号',
  `supplier_id` bigint NOT NULL COMMENT '供应商ID',
  `period_start` date NOT NULL COMMENT '对账期间起',
  `period_end` date NOT NULL COMMENT '对账期间止',
  `receipt_amount` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '实收应付基数（验收合格金额汇总）',
  `claim_amount` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '索赔扣减（退供索赔汇总）',
  `payable_amount` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '应付金额（实收-索赔）',
  `paid_amount` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '已付金额',
  `credit_days` int DEFAULT NULL COMMENT '账期天数快照',
  `due_date` date DEFAULT NULL COMMENT '应付款到期日（period_end+账期）',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-待付款 1-部分付款 2-已结清）',
  `idempotency_key` varchar(64) DEFAULT NULL COMMENT '生成幂等键',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_statement_no` (`statement_no`),
  UNIQUE KEY `uk_statement_period` (`supplier_id`,`period_start`,`period_end`),
  KEY `idx_statement_supplier_status` (`supplier_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='供应商对账单';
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
