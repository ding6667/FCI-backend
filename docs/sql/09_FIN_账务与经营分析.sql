-- ============================================================================
-- 模块：FIN 账务与经营分析
-- 来源：本机 MySQL 9.3 实例 fci_retail 库实际落库结构（2026-12-25 导出）
-- 统计：9 张表，测试数据 54 行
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
DROP TABLE IF EXISTS `fin_bi_metric`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `fin_bi_metric` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `metric_code` varchar(10) NOT NULL COMMENT '指标编码 BI+3位序号（DI-13）',
  `metric_name` varchar(50) NOT NULL COMMENT '指标名称：销售额/损耗率/周转天数/缺货率/会员复购率',
  `metric_type` varchar(20) NOT NULL COMMENT '指标类别（枚举：SALES 销售 STOCK 库存周转 WASTE 损耗 STOCKOUT 缺货 MEMBER 会员经营 PROFIT 毛利）',
  `calc_formula` varchar(500) NOT NULL COMMENT '口径公式，如 损耗金额/进货金额',
  `unit` varchar(20) DEFAULT NULL COMMENT '单位：元/kg/天/次/%',
  `dim_json` json DEFAULT NULL COMMENT '支持下钻维度：门店/区域/品类/SKU/批次/渠道/时段',
  `source_tables` varchar(255) DEFAULT NULL COMMENT '取数来源表清单',
  `refresh_freq` varchar(20) NOT NULL DEFAULT 'DAILY' COMMENT '刷新频率（枚举：REALTIME HOURLY DAILY WEEKLY）',
  `owner_dept` varchar(50) DEFAULT NULL COMMENT '口径归口部门',
  `version` int NOT NULL DEFAULT '1' COMMENT '口径版本号，变更留痕',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态（枚举：0-停用 1-启用）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_bi_metric_metric_code` (`metric_code`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='BI 指标口径定义';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `fin_cost_allocation`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `fin_cost_allocation` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `alloc_no` varchar(32) NOT NULL COMMENT '分摊单号',
  `biz_date` date NOT NULL COMMENT '业务日期',
  `expense_type` tinyint NOT NULL COMMENT '费用类型（枚举：1-券让利 2-配送补贴 3-佣金）',
  `source_ref` varchar(64) DEFAULT NULL COMMENT '来源单号：券实例/补贴单/佣金结算单号',
  `order_id` bigint DEFAULT NULL COMMENT '订单ID（逻辑外键，订单级分摊）',
  `order_no` varchar(22) DEFAULT NULL COMMENT '订单号',
  `store_id` bigint NOT NULL DEFAULT '0' COMMENT '门店ID，0为全店口径',
  `sku_id` bigint DEFAULT NULL COMMENT 'SKU ID（SKU级分摊，订单/门店级为空）',
  `alloc_basis` varchar(10) NOT NULL DEFAULT 'AMOUNT' COMMENT '分摊依据（枚举：AMOUNT按金额 QTY按数量 EVEN均摊）',
  `base_amount` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '该行分摊基数（金额/数量/均摊恒为1）',
  `alloc_ratio` decimal(8,6) DEFAULT NULL COMMENT '该行分摊比例（0~1）',
  `alloc_amount` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '该行分摊金额',
  `total_amount` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '本次分摊总额（同批各行一致）',
  `idempotent_key` varchar(80) DEFAULT NULL COMMENT '幂等键：source_ref+expense_type+维度',
  `metric_version` int NOT NULL DEFAULT '1' COMMENT '口径版本',
  `operator_emp_id` bigint DEFAULT NULL COMMENT '经办员工ID',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cost_alloc_no` (`alloc_no`),
  UNIQUE KEY `uk_cost_alloc_idem` (`idempotent_key`),
  KEY `idx_cost_alloc_date` (`biz_date`,`store_id`,`expense_type`),
  KEY `idx_cost_alloc_source` (`source_ref`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='费用分摊明细';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `fin_invoice`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `fin_invoice` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `invoice_no` varchar(32) NOT NULL COMMENT '系统发票申请号',
  `tax_invoice_no` varchar(50) DEFAULT NULL COMMENT '税务发票号码（开票平台回填）',
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `member_id` bigint NOT NULL DEFAULT '0' COMMENT '会员ID，非会员开票为0',
  `title_type` tinyint NOT NULL DEFAULT '1' COMMENT '抬头类型（枚举：1-个人 2-企业）',
  `buyer_name` varchar(100) NOT NULL COMMENT '购方名称',
  `buyer_tax_no` varchar(30) DEFAULT NULL COMMENT '购方税号，企业抬头必填',
  `buyer_phone` varchar(20) DEFAULT NULL COMMENT '购方手机',
  `buyer_email` varchar(100) DEFAULT NULL COMMENT '接收邮箱',
  `invoice_type` tinyint NOT NULL DEFAULT '1' COMMENT '发票种类（枚举：1-电子普票 2-纸质专票 3-电子专票）',
  `amount_with_tax` decimal(10,2) NOT NULL COMMENT '价税合计',
  `tax_rate` decimal(5,4) DEFAULT NULL COMMENT '税率，鲜活农产品多为免税0.0000',
  `tax_amount` decimal(10,2) DEFAULT '0.00' COMMENT '税额',
  `item_json` json DEFAULT NULL COMMENT '开票行明细（商品名称/规格/数量/金额）',
  `apply_time` datetime NOT NULL COMMENT '申请时间',
  `issue_time` datetime DEFAULT NULL COMMENT '开具时间',
  `issue_status` tinyint NOT NULL DEFAULT '0' COMMENT '开票状态（枚举：0-申请中 1-已开具 2-开具失败 3-已红冲 4-已作废）',
  `red_invoice_no` varchar(50) DEFAULT NULL COMMENT '红冲对应原发票号',
  `pdf_url` varchar(255) DEFAULT NULL COMMENT '发票文件地址',
  `operator_emp_id` bigint DEFAULT NULL COMMENT '经办人',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_invoice_invoice_no` (`invoice_no`),
  KEY `idx_invoice_order` (`order_id`),
  KEY `idx_invoice_status` (`issue_status`,`apply_time`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='发票开具记录';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `fin_payment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `fin_payment` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `pay_no` varchar(32) NOT NULL COMMENT '系统支付流水号',
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `store_id` bigint NOT NULL COMMENT '收款门店',
  `counter_id` bigint DEFAULT NULL COMMENT '收银台',
  `member_id` bigint NOT NULL DEFAULT '0' COMMENT '会员ID，散客为0',
  `platform_trade_no` varchar(64) DEFAULT NULL COMMENT '平台支付流水号（DI-14）',
  `pay_channel` tinyint NOT NULL COMMENT '支付渠道（枚举：1-现金 2-微信 3-支付宝 4-银联 5-平台代收 6-会员余额 7-离线POS挂账）',
  `pay_amount` decimal(10,2) NOT NULL COMMENT '收款金额',
  `fee_amount` decimal(10,2) DEFAULT '0.00' COMMENT '手续费（D8）',
  `net_amount` decimal(10,2) DEFAULT NULL COMMENT '到账净额＝金额-手续费〔计算字段：pay_amount - fee_amount〕',
  `refund_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '累计已退金额',
  `pay_status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-待支付 1-支付中 2-支付成功 3-支付失败 4-部分退款 5-全额退款）',
  `idempotent_key` varchar(64) DEFAULT NULL COMMENT '回调幂等键',
  `request_time` datetime DEFAULT NULL COMMENT '发起时间',
  `callback_time` datetime DEFAULT NULL COMMENT '回执时间',
  `callback_json` json DEFAULT NULL COMMENT '平台原始回执，争议复盘依据',
  `recon_status` tinyint NOT NULL DEFAULT '0' COMMENT '对账状态（枚举：0-待对账 1-已平 2-差异 3-挂账）',
  `operator_emp_id` bigint DEFAULT NULL COMMENT '经手收银员',
  `create_time` datetime NOT NULL COMMENT '记账时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_payment_pay_no` (`pay_no`),
  UNIQUE KEY `uk_payment_platform_trade_no` (`platform_trade_no`),
  UNIQUE KEY `uk_payment_idempotent_key` (`idempotent_key`),
  KEY `idx_payment_order` (`order_id`),
  KEY `idx_payment_recon` (`recon_status`,`create_time`),
  KEY `idx_payment_channel_date` (`pay_channel`,`create_time`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='支付与收款流水';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `fin_reconciliation`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `fin_reconciliation` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `recon_no` varchar(32) NOT NULL COMMENT '对账批次明细号',
  `recon_date` date NOT NULL COMMENT '对账日期（T+1）',
  `channel` varchar(20) NOT NULL COMMENT '对账渠道：WECHAT/ALIPAY/MEITUAN/ELEME/DOUYIN/CASH',
  `platform_id` bigint DEFAULT NULL COMMENT '平台ID',
  `store_id` bigint NOT NULL DEFAULT '0' COMMENT '门店，平台级对账为0',
  `order_id` bigint DEFAULT NULL COMMENT '匹配到的系统订单（逻辑外键）',
  `order_no` varchar(22) DEFAULT NULL COMMENT '匹配用订单号',
  `platform_trade_no` varchar(64) DEFAULT NULL COMMENT '平台支付流水号（DI-14）',
  `trade_time` datetime DEFAULT NULL COMMENT '平台交易时间',
  `platform_amount` decimal(10,2) NOT NULL COMMENT '平台侧金额',
  `system_amount` decimal(10,2) DEFAULT '0.00' COMMENT '系统侧金额',
  `platform_fee` decimal(10,2) DEFAULT '0.00' COMMENT '平台手续费',
  `diff_amount` decimal(10,2) DEFAULT '0.00' COMMENT '差异金额',
  `match_status` tinyint NOT NULL DEFAULT '0' COMMENT '匹配结果（枚举：0-待匹配 1-已匹配 2-平台单边 3-系统单边 4-金额不符 5-挂账）',
  `match_method` varchar(30) DEFAULT NULL COMMENT '匹配方式（BR-27）（枚举：ORDER_NO_AMOUNT_TIME 订单号+金额+时间窗 / FUZZY 模糊 / MANUAL 人工）',
  `time_window_minutes` int DEFAULT NULL COMMENT '匹配时间窗分钟数',
  `idempotent_flag` tinyint NOT NULL DEFAULT '0' COMMENT '是否已幂等补账',
  `pool_enter_time` datetime DEFAULT NULL COMMENT '进入待对账池时间（超3日转人工）',
  `resolve_time` datetime DEFAULT NULL COMMENT '处理完成时间',
  `handler_emp_id` bigint DEFAULT NULL COMMENT '处理人',
  `credit_limit_hit` tinyint NOT NULL DEFAULT '0' COMMENT '是否触发 BR-26 挂账上限、限制继续发货',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_reconciliation_recon_no` (`recon_no`),
  KEY `idx_recon_date_channel` (`recon_date`,`channel`,`match_status`),
  KEY `idx_recon_order` (`order_id`),
  KEY `idx_recon_pool` (`match_status`,`pool_enter_time`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='渠道对账记录';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `fin_refund_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `fin_refund_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `pay_id` bigint NOT NULL COMMENT '原支付流水ID（fin_payment.id，逻辑外键）',
  `pay_no` varchar(32) NOT NULL COMMENT '原支付流水号，便于对账检索',
  `refund_no` varchar(32) NOT NULL COMMENT '退款单号',
  `refund_amount` decimal(10,2) NOT NULL COMMENT '本次退款金额',
  `idempotent_key` varchar(64) NOT NULL COMMENT '退款幂等键（订单+行+序号）',
  `reason` varchar(255) DEFAULT NULL COMMENT '退款原因',
  `refund_status` tinyint NOT NULL DEFAULT '0' COMMENT '退款状态（枚举：0-已发起 1-成功 2-失败）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_refund_log_idempotent_key` (`idempotent_key`),
  KEY `idx_refund_log_pay` (`pay_id`),
  KEY `idx_refund_log_no` (`refund_no`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='退款动作与幂等台账（FIN 侧）';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `fin_rpt_batch_waste`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `fin_rpt_batch_waste` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `stat_date` date NOT NULL COMMENT '统计日期',
  `store_id` bigint NOT NULL COMMENT '门店ID',
  `batch_id` bigint NOT NULL COMMENT '批次ID',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID（冗余）',
  `supplier_id` bigint NOT NULL COMMENT '供应商ID（冗余，责任归集）',
  `in_qty` decimal(10,3) NOT NULL COMMENT '入库量',
  `sold_qty` decimal(10,3) NOT NULL DEFAULT '0.000' COMMENT '已售量',
  `waste_qty` decimal(10,3) NOT NULL DEFAULT '0.000' COMMENT '损耗量',
  `stock_qty` decimal(10,3) NOT NULL DEFAULT '0.000' COMMENT '在库量',
  `waste_amount` decimal(10,2) DEFAULT '0.00' COMMENT '损耗金额',
  `loss_ratio` decimal(5,4) DEFAULT NULL COMMENT '损耗率＝损耗量/入库量',
  `stock_age_days` int DEFAULT '0' COMMENT '库龄天数',
  `turnover_days` decimal(10,2) DEFAULT NULL COMMENT '周转天数',
  `remaining_days` int DEFAULT NULL COMMENT '剩余效期',
  `expire_qty` decimal(10,3) DEFAULT '0.000' COMMENT '到期未售量',
  `etl_time` datetime NOT NULL COMMENT 'ETL 写入时间',
  `metric_version` int NOT NULL DEFAULT '1' COMMENT '指标口径版本',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_rpt_waste` (`stat_date`,`batch_id`),
  KEY `idx_rpt_waste_supplier` (`stat_date`,`supplier_id`),
  KEY `idx_rpt_waste_store` (`stat_date`,`store_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='批次损耗与周转汇总（反范式宽表）';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `fin_rpt_daily_sales`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `fin_rpt_daily_sales` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `stat_date` date NOT NULL COMMENT '统计日期',
  `store_id` bigint NOT NULL COMMENT '门店ID',
  `region` varchar(50) NOT NULL COMMENT '区域（冗余，免 JOIN 出区域报表）',
  `channel` tinyint NOT NULL COMMENT '渠道（冗余自 t_order）（枚举：1-门店POS 2-自营小程序 3-美团 4-饿了么 5-抖音）',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `category_id` bigint NOT NULL COMMENT '分类ID（冗余）',
  `brand_id` bigint NOT NULL DEFAULT '0' COMMENT '品牌ID（冗余）',
  `sale_qty` decimal(10,3) NOT NULL DEFAULT '0.000' COMMENT '销量',
  `net_weight` decimal(10,3) DEFAULT '0.000' COMMENT '销售净重kg',
  `sale_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '销售额',
  `discount_amount` decimal(10,2) DEFAULT '0.00' COMMENT '优惠额',
  `cost_amount` decimal(10,2) DEFAULT '0.00' COMMENT '成本额',
  `gross_profit` decimal(10,2) DEFAULT '0.00' COMMENT '毛利',
  `order_count` int NOT NULL DEFAULT '0' COMMENT '订单笔数',
  `member_count` int DEFAULT '0' COMMENT '会员购买人数',
  `new_member_count` int DEFAULT '0' COMMENT '新会员数',
  `waste_amount` decimal(10,2) DEFAULT '0.00' COMMENT '当日损耗额（同一行内并列便于算损耗率）',
  `etl_time` datetime NOT NULL COMMENT 'ETL 写入时间',
  `metric_version` int NOT NULL DEFAULT '1' COMMENT '取数时的指标口径版本',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_rpt_sales` (`stat_date`,`store_id`,`sku_id`,`channel`),
  KEY `idx_rpt_sales_region` (`stat_date`,`region`),
  KEY `idx_rpt_sales_category` (`stat_date`,`category_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='销售日汇总（反范式宽表）';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `fin_sku_cost`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `fin_sku_cost` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `store_id` bigint NOT NULL DEFAULT '0' COMMENT '门店，0为全店口径',
  `batch_id` bigint DEFAULT NULL COMMENT '批次实际成本快照',
  `cost_type` tinyint NOT NULL COMMENT '成本口径（枚举：1-采购到货成本 2-移动加权成本 3-转制分摊成本 4-调拨入账成本）',
  `cost_price` decimal(10,2) NOT NULL COMMENT '本次成本',
  `prev_cost_price` decimal(10,2) DEFAULT NULL COMMENT '上次成本',
  `change_reason` varchar(255) DEFAULT NULL COMMENT '变动原因：涨价/定级扣重/果切分摊',
  `ref_no` varchar(32) DEFAULT NULL COMMENT '来源单号：验收单/调拨单',
  `effective_date` date NOT NULL COMMENT '生效日',
  `approval_id` bigint DEFAULT NULL COMMENT '成本调整审批（BR-14）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_cost_sku_date` (`sku_id`,`store_id`,`effective_date`),
  KEY `idx_cost_batch` (`batch_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='SKU 成本变动记录';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;
