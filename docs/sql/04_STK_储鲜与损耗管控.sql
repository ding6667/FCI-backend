-- ============================================================================
-- 模块：STK 储鲜与损耗管控
-- 来源：本机 MySQL 9.3 实例 fci_retail 库实际落库结构（2026-12-25 导出）
-- 统计：12 张表，测试数据 80 行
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
DROP TABLE IF EXISTS `stk_batch`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `stk_batch` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `batch_no` varchar(18) NOT NULL COMMENT '批次号＝SKU+入库日期+供应商码+序号',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `store_id` bigint NOT NULL COMMENT '所在门店/仓',
  `shelf_position_id` bigint DEFAULT NULL COMMENT '当前陈列位',
  `receipt_id` bigint DEFAULT NULL COMMENT '来源验收单',
  `po_id` bigint DEFAULT NULL COMMENT '来源采购单（追溯用）',
  `supplier_id` bigint NOT NULL COMMENT '供应商（BR-12 批次绑定）',
  `grade` varchar(10) DEFAULT NULL COMMENT '等级快照',
  `in_qty` decimal(10,3) NOT NULL COMMENT '入库量',
  `available_qty` decimal(10,3) NOT NULL COMMENT '可售量',
  `locked_qty` decimal(10,3) NOT NULL DEFAULT '0.000' COMMENT '锁定量',
  `sold_qty` decimal(10,3) NOT NULL DEFAULT '0.000' COMMENT '已售量（累计）',
  `waste_qty` decimal(10,3) NOT NULL DEFAULT '0.000' COMMENT '损耗量',
  `production_date` date DEFAULT NULL COMMENT '生产日期/采摘日期',
  `expire_date` date NOT NULL COMMENT '到期日',
  `remaining_days` int NOT NULL DEFAULT '0' COMMENT '剩余效期天数（DI-04，日终刷新）',
  `near_expiry_flag` tinyint NOT NULL DEFAULT '0' COMMENT '是否已触发临期（BR-13）',
  `discount_rate` decimal(5,4) DEFAULT NULL COMMENT '当前折价率（BR-05 阶梯档）',
  `cost_price` decimal(10,2) DEFAULT NULL COMMENT '批次成本，毛利与赔付计算依据',
  `check_time` datetime DEFAULT NULL COMMENT '最近盘点时间',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-在库 1-临期 2-折价中 3-停售 4-已清 5-已报损）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_batch_batch_no` (`batch_no`),
  KEY `idx_batch_pick` (`sku_id`,`store_id`,`remaining_days`),
  KEY `idx_batch_expiry` (`status`,`expire_date`),
  KEY `idx_batch_supplier` (`supplier_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='库存批次（效期与追溯主键）';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `stk_batch_freeze`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `stk_batch_freeze` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `recall_id` bigint DEFAULT NULL COMMENT '关联召回任务（逻辑外键 stk_recall.id）',
  `batch_id` bigint NOT NULL COMMENT '批次ID（逻辑外键 stk_batch.id）',
  `batch_no` varchar(18) NOT NULL COMMENT '批次号',
  `freeze_status` tinyint NOT NULL DEFAULT '1' COMMENT '冻结状态：0-已解冻 1-冻结中',
  `reason` varchar(255) DEFAULT NULL COMMENT '冻结原因',
  `operator_emp_id` bigint DEFAULT NULL COMMENT '操作人',
  `freeze_time` datetime NOT NULL COMMENT '冻结时间',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_freeze_batch` (`batch_id`),
  KEY `idx_freeze_recall` (`recall_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='批次冻结记录';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `stk_cold_chain_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `stk_cold_chain_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_id` bigint NOT NULL COMMENT '门店ID',
  `device_no` varchar(50) DEFAULT NULL COMMENT '采集设备编号',
  `position` varchar(100) DEFAULT NULL COMMENT '库位/货架位置',
  `batch_id` bigint DEFAULT NULL COMMENT '关联批次（逻辑外键 stk_batch.id）',
  `sku_id` bigint DEFAULT NULL COMMENT '关联SKU',
  `temperature` decimal(6,2) NOT NULL COMMENT '温度（℃）',
  `humidity` decimal(6,2) DEFAULT NULL COMMENT '湿度（%RH）',
  `temp_min` decimal(6,2) DEFAULT NULL COMMENT '温度下限阈值（空用系统默认）',
  `temp_max` decimal(6,2) DEFAULT NULL COMMENT '温度上限阈值（空用系统默认）',
  `humidity_min` decimal(6,2) DEFAULT NULL COMMENT '湿度下限阈值（空用系统默认）',
  `humidity_max` decimal(6,2) DEFAULT NULL COMMENT '湿度上限阈值（空用系统默认）',
  `collected_at` datetime NOT NULL COMMENT '采集时间',
  `alert_flag` tinyint NOT NULL DEFAULT '0' COMMENT '是否越限：0-正常 1-越限',
  `alert_type` varchar(100) DEFAULT NULL COMMENT '越限类型（TEMP_HIGH/TEMP_LOW/HUMIDITY_HIGH/HUMIDITY_LOW，逗号拼接）',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_cold_store_time` (`store_id`,`collected_at`),
  KEY `idx_cold_alert` (`alert_flag`,`collected_at`),
  KEY `idx_cold_batch` (`batch_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='冷链温湿度采集记录';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `stk_inventory`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `stk_inventory` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `store_id` bigint NOT NULL COMMENT '门店ID',
  `warehouse_qty` decimal(10,3) NOT NULL DEFAULT '0.000' COMMENT '后仓库存（未上架）',
  `shelf_qty` decimal(10,3) NOT NULL DEFAULT '0.000' COMMENT '在架库存（可销售）',
  `frozen_qty` decimal(10,3) NOT NULL DEFAULT '0.000' COMMENT '冻结库存（已锁定待发货）',
  `available_qty` decimal(10,3) NOT NULL DEFAULT '0.000' COMMENT '可用库存〔计算字段：shelf_qty - frozen_qty〕',
  `in_transit_qty` decimal(10,3) DEFAULT '0.000' COMMENT '在途量（调拨未入库）',
  `safety_qty` decimal(10,3) DEFAULT '0.000' COMMENT '安全余量快照（BR-03）',
  `warn_flag` tinyint NOT NULL DEFAULT '0' COMMENT '是否低于补货阈值',
  `last_check_time` datetime DEFAULT NULL COMMENT '最近盘点时间',
  `version` int NOT NULL DEFAULT '0' COMMENT '乐观锁版本号，防超卖',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_inventory_sku_store` (`sku_id`,`store_id`),
  KEY `idx_inventory_store` (`store_id`,`warn_flag`)
) ENGINE=InnoDB AUTO_INCREMENT=13 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='库存汇总（SKU×门店）';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `stk_inventory_lock`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `stk_inventory_lock` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `lock_no` varchar(32) NOT NULL COMMENT '锁定流水号',
  `order_id` bigint NOT NULL COMMENT '订单ID（逻辑外键，高写入表不建物理约束）',
  `order_no` varchar(22) NOT NULL COMMENT '订单号冗余，便于对账',
  `batch_id` bigint NOT NULL COMMENT '锁定批次',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `store_id` bigint NOT NULL COMMENT '门店ID',
  `lock_qty` decimal(10,3) NOT NULL COMMENT '锁定量',
  `released_qty` decimal(10,3) NOT NULL DEFAULT '0.000' COMMENT '已释放量',
  `deducted_qty` decimal(10,3) NOT NULL DEFAULT '0.000' COMMENT '已扣减量',
  `lock_time` datetime NOT NULL COMMENT '锁定时间',
  `release_time` datetime NOT NULL COMMENT '计划释放时间（T+10min，BR-16）',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-锁定中 1-已扣减 2-已释放 3-部分扣减）',
  `release_reason` varchar(50) DEFAULT NULL COMMENT '释放原因（枚举：超时未支付 顾客取消 缺货关闭）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_inventory_lock_lock_no` (`lock_no`),
  KEY `idx_lock_order` (`order_id`),
  KEY `idx_lock_timeout` (`status`,`release_time`),
  KEY `idx_lock_batch` (`batch_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='库存锁定与释放记录';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `stk_inventory_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `stk_inventory_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `store_id` bigint NOT NULL COMMENT '门店ID',
  `batch_id` bigint DEFAULT NULL COMMENT '批次ID，散称/批次变动必填',
  `change_type` tinyint NOT NULL COMMENT '变动类型（枚举：1-采购入库 2-销售扣减 3-锁定 4-释放 5-调拨入 6-调拨出 7-报损 8-转制果切 9-盘盈 10-盘亏 11-退货回库）',
  `before_qty` decimal(10,3) NOT NULL COMMENT '变动前数量',
  `change_qty` decimal(10,3) NOT NULL COMMENT '变动数量（带符号）',
  `after_qty` decimal(10,3) NOT NULL COMMENT '变动后数量',
  `ref_type` varchar(20) DEFAULT NULL COMMENT '来源单据类型：ORDER/TRANSFER/RECEIPT/WASTE/STOCKTAKE',
  `ref_no` varchar(32) DEFAULT NULL COMMENT '来源单据号',
  `operator_emp_id` bigint DEFAULT NULL COMMENT '操作人，系统任务为空',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime NOT NULL COMMENT '发生时间',
  PRIMARY KEY (`id`),
  KEY `idx_log_sku_time` (`sku_id`,`create_time`),
  KEY `idx_log_ref` (`ref_type`,`ref_no`),
  KEY `idx_log_store_time` (`store_id`,`change_type`,`create_time`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='库存变动流水（审计与BI数据源）';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `stk_recall`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `stk_recall` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `recall_no` varchar(32) NOT NULL COMMENT '召回任务单号',
  `batch_id` bigint NOT NULL COMMENT '主批次ID（逻辑外键 stk_batch.id）',
  `batch_no` varchar(18) NOT NULL COMMENT '批次号',
  `sku_id` bigint DEFAULT NULL COMMENT 'SKU ID',
  `store_id` bigint DEFAULT NULL COMMENT '门店ID',
  `reason` varchar(255) NOT NULL COMMENT '召回原因',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态：0-待处理 1-处理中 2-已完成 3-已关闭',
  `affected_order_count` int NOT NULL DEFAULT '0' COMMENT '受影响订单数',
  `operator_emp_id` bigint DEFAULT NULL COMMENT '发起人',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_recall_no` (`recall_no`),
  KEY `idx_recall_store_status` (`store_id`,`status`),
  KEY `idx_recall_batch` (`batch_no`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='批次召回任务';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `stk_stocktake`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `stk_stocktake` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `stocktake_no` varchar(32) NOT NULL COMMENT '盘点单号',
  `store_id` bigint NOT NULL COMMENT '门店ID',
  `stocktake_type` tinyint NOT NULL DEFAULT '1' COMMENT '类型（枚举：1-全盘 2-循环盘 3-临期抽盘 4-交接班盘）',
  `scope_json` json DEFAULT NULL COMMENT '盘点范围：分类/SKU/库区清单',
  `plan_date` date NOT NULL COMMENT '计划盘点日期',
  `start_time` datetime DEFAULT NULL COMMENT '开始时间',
  `end_time` datetime DEFAULT NULL COMMENT '结束时间',
  `diff_count` int DEFAULT '0' COMMENT '差异行数',
  `diff_amount` decimal(10,2) DEFAULT '0.00' COMMENT '差异金额',
  `operator_emp_id` bigint NOT NULL COMMENT '盘点人',
  `checker_emp_id` bigint DEFAULT NULL COMMENT '复盘/监盘人',
  `approval_id` bigint DEFAULT NULL COMMENT '差异调整审批（BR-07）',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-待盘 1-盘点中 2-差异待审 3-已完成 4-已作废）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_stocktake_stocktake_no` (`stocktake_no`),
  KEY `idx_stocktake_store` (`store_id`,`plan_date`),
  KEY `idx_stocktake_status` (`status`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='盘点单';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `stk_stocktake_item`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `stk_stocktake_item` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `stocktake_id` bigint NOT NULL COMMENT '盘点单ID',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `batch_id` bigint NOT NULL COMMENT '批次ID',
  `shelf_position_id` bigint DEFAULT NULL COMMENT '陈列位',
  `book_qty` decimal(10,3) NOT NULL COMMENT '账面数量',
  `real_qty` decimal(10,3) NOT NULL COMMENT '实盘数量',
  `diff_qty` decimal(10,3) NOT NULL COMMENT '差异＝实盘-账面',
  `unit_cost` decimal(10,2) DEFAULT NULL COMMENT '单位成本',
  `diff_amount` decimal(10,2) DEFAULT NULL COMMENT '差异金额',
  `reason` varchar(255) DEFAULT NULL COMMENT '差异原因：失水/偷盗/漏扫/错绑陈列位',
  `handle_type` tinyint DEFAULT NULL COMMENT '处置（枚举：1-盘盈调整 2-盘亏调整 3-转报损 4-追查中）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_stocktake_batch` (`stocktake_id`,`batch_id`),
  KEY `idx_stki_sku` (`sku_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='盘点明细';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `stk_transfer_item`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `stk_transfer_item` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `transfer_id` bigint NOT NULL COMMENT '调拨单ID',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `batch_id` bigint NOT NULL COMMENT '批次ID，调拨以批次为最小单位',
  `apply_qty` decimal(10,3) NOT NULL COMMENT '申请量',
  `out_qty` decimal(10,3) DEFAULT '0.000' COMMENT '实发量',
  `in_qty` decimal(10,3) DEFAULT '0.000' COMMENT '实收量',
  `diff_qty` decimal(10,3) DEFAULT '0.000' COMMENT '差异量',
  `cost_price` decimal(10,2) DEFAULT NULL COMMENT '批次成本，决定调拨结算价',
  `diff_reason` varchar(255) DEFAULT NULL COMMENT '差异原因：运损/失水/短装',
  `handle_type` tinyint DEFAULT NULL COMMENT '差异处置（枚举：1-报损 2-向承运索赔 3-调整入库 4-追查）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_transfer_batch` (`transfer_id`,`batch_id`),
  KEY `idx_ti_sku` (`sku_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='调拨明细（按批次）';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `stk_transfer_order`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `stk_transfer_order` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `transfer_no` varchar(32) NOT NULL COMMENT '调拨单号',
  `from_store_id` bigint NOT NULL COMMENT '调出门店',
  `to_store_id` bigint NOT NULL COMMENT '调入门店',
  `transfer_type` tinyint NOT NULL DEFAULT '1' COMMENT '类型（枚举：1-店间调拨 2-仓到店 3-退仓 4-果切转制领用）',
  `apply_reason` varchar(255) DEFAULT NULL COMMENT '申请原因：缺货/临期消化/陈列调整',
  `apply_emp_id` bigint NOT NULL COMMENT '申请人',
  `approval_id` bigint DEFAULT NULL COMMENT '审批单（BR-07 额度制）',
  `total_apply_qty` decimal(10,3) DEFAULT '0.000' COMMENT '申请总量',
  `total_out_qty` decimal(10,3) DEFAULT '0.000' COMMENT '实发量',
  `total_in_qty` decimal(10,3) DEFAULT '0.000' COMMENT '实收量',
  `diff_qty` decimal(10,3) DEFAULT '0.000' COMMENT '差异量（运损短少）',
  `carrier` varchar(50) DEFAULT NULL COMMENT '承运方式/自提',
  `out_time` datetime DEFAULT NULL COMMENT '出库时间',
  `in_time` datetime DEFAULT NULL COMMENT '入库时间',
  `deadline` datetime DEFAULT NULL COMMENT '效期约束：调入后须在到期前售完',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-草稿 1-审批中 2-待出库 3-在途 4-已入库 5-差异处理中 6-已关闭 7-已驳回）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_transfer_order_transfer_no` (`transfer_no`),
  KEY `idx_transfer_from` (`from_store_id`,`status`),
  KEY `idx_transfer_to` (`to_store_id`,`status`),
  KEY `idx_transfer_status` (`status`,`create_time`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='库存调拨单';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `stk_waste_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `stk_waste_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `waste_no` varchar(32) NOT NULL COMMENT '报损/转制单号',
  `store_id` bigint NOT NULL COMMENT '门店ID',
  `sku_id` bigint NOT NULL COMMENT '原SKU',
  `batch_id` bigint NOT NULL COMMENT '批次ID',
  `target_sku_id` bigint DEFAULT NULL COMMENT '转制产出的果切SKU（转制时必填）',
  `waste_type` tinyint NOT NULL COMMENT '类型（枚举：1-报损 2-折价转制果切 3-过期下架 4-运损 5-盘点损失 6-试吃）',
  `waste_qty` decimal(10,3) NOT NULL COMMENT '损耗数量',
  `net_weight` decimal(10,3) DEFAULT NULL COMMENT '损耗净重kg',
  `unit_cost` decimal(10,2) DEFAULT NULL COMMENT '批次成本',
  `waste_amount` decimal(10,2) NOT NULL COMMENT '损耗金额（进入BI损耗率分子）',
  `reason_code` varchar(30) DEFAULT NULL COMMENT '原因码：ROT/CRUSH/EXPIRED/MISMATCH',
  `evidence_url` varchar(255) DEFAULT NULL COMMENT '照片凭证（超额报损必须留证）',
  `approval_id` bigint NOT NULL COMMENT '审批单（BR-07/BR-14）',
  `operator_emp_id` bigint NOT NULL COMMENT '经办人',
  `occur_time` datetime NOT NULL COMMENT '发生时间',
  `handle_status` tinyint NOT NULL DEFAULT '0' COMMENT '处置状态（枚举：0-待处理 1-已下账 2-已转制 3-已索赔）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_waste_record_waste_no` (`waste_no`),
  KEY `idx_waste_store_time` (`store_id`,`occur_time`),
  KEY `idx_waste_batch` (`batch_id`),
  KEY `idx_waste_type` (`waste_type`,`waste_amount`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='报损与转制果切记录';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;
