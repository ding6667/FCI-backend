-- ============================================================================
-- 模块：OMP 线上商城
-- 来源：本机 MySQL 9.3 实例 fci_retail 库实际落库结构（2026-12-25 导出）
-- 统计：5 张表，测试数据 30 行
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
DROP TABLE IF EXISTS `omp_channel_alloc`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `omp_channel_alloc` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `store_id` bigint NOT NULL COMMENT '门店ID',
  `channel` varchar(20) NOT NULL COMMENT '渠道：POS/SELF_MP/MEITUAN/ELEME/DOUYIN',
  `alloc_ratio` decimal(5,4) NOT NULL DEFAULT '0.5000' COMMENT '线上分配比例（BR-10）',
  `total_available` decimal(10,3) NOT NULL DEFAULT '0.000' COMMENT '可用量快照',
  `alloc_qty` decimal(10,3) NOT NULL DEFAULT '0.000' COMMENT '分配给本渠道的量',
  `locked_qty` decimal(10,3) NOT NULL DEFAULT '0.000' COMMENT '本渠道已锁量',
  `sellable_qty` decimal(10,3) NOT NULL DEFAULT '0.000' COMMENT '对外可售量＝分配-已锁〔计算字段：alloc_qty - locked_qty〕',
  `conservative_flag` tinyint NOT NULL DEFAULT '0' COMMENT '是否按保守值下发（BR-18）',
  `sync_status` tinyint NOT NULL DEFAULT '0' COMMENT '同步状态（枚举：0-待同步 1-已同步 2-同步失败）',
  `sync_time` datetime DEFAULT NULL COMMENT '最近同步时间',
  `fail_reason` varchar(255) DEFAULT NULL COMMENT '失败原因，失败期间保守下发',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_channel_alloc` (`sku_id`,`store_id`,`channel`),
  KEY `idx_alloc_sync` (`sync_status`,`sync_time`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='渠道可售量分配与同步';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `omp_delivery_area`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `omp_delivery_area` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_id` bigint NOT NULL COMMENT '门店ID',
  `area_code` varchar(30) NOT NULL COMMENT '区域编码（街道/网格级）',
  `area_name` varchar(100) NOT NULL COMMENT '区域名称',
  `polygon_json` json DEFAULT NULL COMMENT '电子围栏坐标串',
  `radius_km` decimal(5,2) DEFAULT NULL COMMENT '直线半径兜底',
  `delivery_fee` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '配送费',
  `free_threshold` decimal(10,2) DEFAULT NULL COMMENT '免配送费门槛',
  `promise_minutes` int NOT NULL DEFAULT '45' COMMENT '承诺时长分钟（BR-15）',
  `peak_promise_minutes` int DEFAULT NULL COMMENT '高峰时段承诺时长',
  `rider_strategy` varchar(20) DEFAULT NULL COMMENT '运力策略（BR-20）（枚举：SELF_FIRST 自营优先 COMPARE 比价择优 THIRD_ONLY 仅第三方）',
  `time_slots` varchar(255) DEFAULT NULL COMMENT '可约时段',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态（枚举：0-关闭 1-开放）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_delivery_area` (`store_id`,`area_code`),
  KEY `idx_area_status` (`status`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='配送范围与时效承诺';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `omp_platform`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `omp_platform` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `platform_code` varchar(20) NOT NULL COMMENT '平台编码',
  `platform_name` varchar(50) NOT NULL COMMENT '平台名称：自营小程序/美团/饿了么/抖音',
  `api_type` varchar(30) DEFAULT NULL COMMENT '对接方式（枚举：OPEN_API PUSH 推送 PULL 拉单）',
  `app_id` varchar(80) DEFAULT NULL COMMENT '应用ID（密钥不落库，走配置中心引用）',
  `commission_rate` decimal(5,4) DEFAULT NULL COMMENT '平台佣金率',
  `auto_accept` tinyint NOT NULL DEFAULT '0' COMMENT '是否自动接单（映射齐全才允许）',
  `sync_status` tinyint NOT NULL DEFAULT '1' COMMENT '同步状态（枚举：0-中断 1-正常 2-降级）',
  `last_sync_time` datetime DEFAULT NULL COMMENT '最近同步时间',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态（枚举：0-停用 1-启用）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_platform_platform_code` (`platform_code`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='第三方平台档案';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `omp_platform_sku_mapping`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `omp_platform_sku_mapping` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `platform_id` bigint NOT NULL COMMENT '平台ID',
  `platform_sku_id` varchar(80) NOT NULL COMMENT '平台侧商品/SKU标识',
  `platform_shop_id` varchar(80) DEFAULT NULL COMMENT '平台侧门店标识',
  `sku_id` bigint NOT NULL COMMENT '本地SKU ID',
  `store_id` bigint NOT NULL COMMENT '本地门店ID',
  `platform_price` decimal(10,2) DEFAULT NULL COMMENT '平台标价，用于价格校验',
  `price_diff_limit` decimal(10,2) DEFAULT '2.00' COMMENT '允许价差，超出则挂起',
  `mapping_status` tinyint NOT NULL DEFAULT '0' COMMENT '映射状态（枚举：0-待映射 1-已映射 2-挂起（BR-29） 3-已停用）',
  `last_sync_time` datetime DEFAULT NULL COMMENT '最近同步时间',
  `hang_reason` varchar(255) DEFAULT NULL COMMENT '挂起原因：映射缺失/价差超限/平台改价',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_platform_sku` (`platform_id`,`platform_sku_id`,`store_id`),
  KEY `idx_psm_local_sku` (`sku_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='平台商品与本地SKU映射';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `omp_review`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `omp_review` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` bigint NOT NULL COMMENT '订单ID（逻辑外键）',
  `order_item_id` bigint DEFAULT NULL COMMENT '订单行',
  `member_id` bigint NOT NULL COMMENT '会员ID',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `store_id` bigint NOT NULL COMMENT '门店ID',
  `score_quality` tinyint NOT NULL DEFAULT '5' COMMENT '品质评分1-5',
  `score_delivery` tinyint DEFAULT NULL COMMENT '配送评分1-5',
  `score_service` tinyint DEFAULT NULL COMMENT '服务评分1-5',
  `content` varchar(1000) DEFAULT NULL COMMENT '评价内容',
  `image_json` json DEFAULT NULL COMMENT '图片地址列表',
  `issue_type` varchar(20) DEFAULT NULL COMMENT '识别到的问题类型（枚举：BAD_FRUIT 坏果 SHORT_WEIGHT 缺重 DAMAGE 破损 NONE 无）',
  `ticket_id` bigint DEFAULT NULL COMMENT '自动转生成的售后工单',
  `reply_content` varchar(500) DEFAULT NULL COMMENT '门店回复',
  `reply_time` datetime DEFAULT NULL COMMENT '回复时间',
  `visible_flag` tinyint NOT NULL DEFAULT '1' COMMENT '是否展示',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_review_sku_time` (`sku_id`,`create_time`),
  KEY `idx_review_order` (`order_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='购买评价';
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
