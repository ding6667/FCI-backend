-- ============================================================================
-- fci_retail 全库最终建表脚本（99 张表）
-- 来源：本机 MySQL 9.3 实例 fci_retail 库实际落库结构（2026-12-25 导出）
-- 统计：99 张表，测试数据 1453 行；各模块拆分见同目录 01~10 脚本。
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
DROP TABLE IF EXISTS `art_brand`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `art_brand` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `brand_name` varchar(100) NOT NULL COMMENT '品牌名称',
  `logo_url` varchar(255) DEFAULT NULL COMMENT '品牌Logo',
  `supplier_id` bigint DEFAULT NULL COMMENT '主供货供应商ID',
  `is_own` tinyint NOT NULL DEFAULT '0' COMMENT '是否自有品牌（果切/礼盒）',
  `sort_order` int DEFAULT '0' COMMENT '排序',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态（枚举：0-停用 1-启用）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_brand_brand_name` (`brand_name`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品品牌';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `art_category`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `art_category` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `parent_id` bigint NOT NULL DEFAULT '0' COMMENT '父分类ID，0为顶级（自关联）',
  `category_name` varchar(100) NOT NULL COMMENT '分类名称',
  `category_code` varchar(20) NOT NULL COMMENT '分类编码，参与 SKU 编码生成',
  `level_no` tinyint NOT NULL DEFAULT '1' COMMENT '层级，从1开始',
  `path` varchar(255) DEFAULT NULL COMMENT '物化路径，如 /1/12/128/，加速子树查询',
  `near_expiry_days` int NOT NULL DEFAULT '3' COMMENT '临期预警阈值天数（BR-13 按品类差异化）',
  `storage_type` varchar(20) DEFAULT NULL COMMENT '储存条件（枚举：常温 冷藏 冷冻 避光）',
  `sort_order` int DEFAULT '0' COMMENT '排序',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态（枚举：0-停用 1-启用）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_category_category_code` (`category_code`),
  KEY `idx_category_parent` (`parent_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品分类（自关联多级）';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `art_change_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `art_change_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `biz_type` varchar(20) NOT NULL COMMENT '业务类型：PRODUCT/SKU/PRICE',
  `biz_id` bigint NOT NULL COMMENT '业务单据ID',
  `ref_sku_id` bigint DEFAULT NULL COMMENT '关联SKU（按SKU查询用，商品级变更可为空）',
  `field_name` varchar(50) NOT NULL COMMENT '变更字段',
  `before_value` varchar(500) DEFAULT NULL COMMENT '变更前值',
  `after_value` varchar(500) DEFAULT NULL COMMENT '变更后值',
  `operator_emp_id` bigint DEFAULT NULL COMMENT '操作人',
  `operator_type` varchar(20) DEFAULT NULL COMMENT '操作人类型：EMPLOYEE/SYSTEM',
  `change_time` datetime NOT NULL COMMENT '变更时间',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_change_biz` (`biz_type`,`biz_id`),
  KEY `idx_change_sku` (`ref_sku_id`),
  KEY `idx_change_operator` (`operator_emp_id`),
  KEY `idx_change_time` (`change_time`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品/价格关键字段变更追溯';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `art_combo`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `art_combo` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `combo_no` varchar(32) NOT NULL COMMENT '组合编号',
  `combo_sku_id` bigint NOT NULL COMMENT '礼盒组合SKU（逻辑外键 art_sku.id）',
  `combo_name` varchar(100) NOT NULL COMMENT '组合名称',
  `split_rule` varchar(20) NOT NULL DEFAULT 'BY_PRICE' COMMENT '拆价规则：BY_PRICE-按价占比 BY_QTY-按数量占比 FIXED-固定额',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：0-停用 1-启用',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_combo_no` (`combo_no`),
  KEY `idx_combo_sku` (`combo_sku_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='礼盒组合主表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `art_combo_item`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `art_combo_item` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `combo_id` bigint NOT NULL COMMENT '组合ID（逻辑外键 art_combo.id）',
  `sku_id` bigint NOT NULL COMMENT '组合内SKU（逻辑外键 art_sku.id）',
  `qty` decimal(10,3) NOT NULL DEFAULT '1.000' COMMENT '数量',
  `fixed_price` decimal(10,2) DEFAULT NULL COMMENT '固定拆价（FIXED 规则用）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_combo_item_combo` (`combo_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='礼盒组合明细与拆价';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `art_price_plan`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `art_price_plan` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `store_id` bigint NOT NULL DEFAULT '0' COMMENT '门店ID，0为全部门店',
  `batch_id` bigint DEFAULT NULL COMMENT '批次ID，临期折价按批次生效',
  `promo_id` bigint DEFAULT NULL COMMENT '关联促销活动',
  `price_type` tinyint NOT NULL COMMENT '价格类型（枚举：1-门店标价 2-会员价 3-活动价 4-临期折价）',
  `price` decimal(10,2) NOT NULL COMMENT '到手价',
  `discount_rate` decimal(5,4) DEFAULT NULL COMMENT '折扣率，如0.7000表示七折（BR-05 阶梯档）',
  `effect_start` datetime NOT NULL COMMENT '生效开始',
  `effect_end` datetime NOT NULL COMMENT '生效结束',
  `stackable` tinyint NOT NULL DEFAULT '0' COMMENT '是否可与券叠加（BR-06）',
  `priority` tinyint NOT NULL DEFAULT '1' COMMENT '取用优先级，数值小者先',
  `approval_id` bigint DEFAULT NULL COMMENT '改价审批单',
  `operator_emp_id` bigint NOT NULL COMMENT '维护人',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态（枚举：0-停用 1-生效 2-待生效 3-已过期）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_price_lookup` (`sku_id`,`store_id`,`effect_start`,`effect_end`),
  KEY `idx_price_batch` (`batch_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='价格方案（标价/会员价/活动价/临期折价）';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `art_product`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `art_product` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `category_id` bigint NOT NULL COMMENT '分类ID',
  `brand_id` bigint NOT NULL DEFAULT '0' COMMENT '品牌ID，0为无品牌（散装农产品）',
  `product_code` varchar(50) NOT NULL COMMENT '商品编码（SKU 父级）',
  `product_name` varchar(200) NOT NULL COMMENT '商品名称',
  `pinyin_code` varchar(50) DEFAULT NULL COMMENT '拼音助记码，收银检索用',
  `origin` varchar(100) DEFAULT NULL COMMENT '产地（智利/广西/云南…），水果核心属性',
  `storage_condition` varchar(50) DEFAULT NULL COMMENT '储存条件：常温/0-4℃冷藏/-18℃冷冻',
  `default_grade` varchar(10) DEFAULT NULL COMMENT '默认等级（枚举：A B C 等外）',
  `is_fresh` tinyint NOT NULL DEFAULT '1' COMMENT '是否生鲜（决定走批次效期管理）',
  `shelf_life_days` int DEFAULT NULL COMMENT '标准保质期天数，入库生成批次时的默认值',
  `food_cert_flag` tinyint NOT NULL DEFAULT '0' COMMENT '食安必填项是否齐备（BR-09）',
  `description` text COMMENT '商品描述',
  `main_image_url` varchar(255) DEFAULT NULL COMMENT '主图',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-草稿 1-在库 2-销售中 3-已下架）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_product_product_code` (`product_code`),
  KEY `idx_product_category` (`category_id`),
  KEY `idx_product_status` (`status`),
  KEY `idx_product_name` (`product_name`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品基本信息（SPU）';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `art_promotion`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `art_promotion` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `promo_no` varchar(32) NOT NULL COMMENT '活动编号',
  `promo_name` varchar(100) NOT NULL COMMENT '活动名称',
  `promo_type` tinyint NOT NULL COMMENT '活动类型（枚举：1-满减 2-满折 3-第二件半价 4-会员日 5-临期专区）',
  `rule_json` json NOT NULL COMMENT '规则明细，如{"满":99,"减":10,"scope":["category:12"]}',
  `stack_rule` varchar(50) DEFAULT NULL COMMENT '叠加互斥声明（BR-06）（枚举：EXCLUSIVE 互斥 / WITH_COUPON 可叠券 / WITH_MEMBER 可叠会员价）',
  `scope_type` tinyint NOT NULL DEFAULT '1' COMMENT '适用范围（枚举：1-全场 2-分类 3-SKU 4-门店）',
  `scope_json` json DEFAULT NULL COMMENT '范围明细ID列表',
  `start_time` datetime NOT NULL COMMENT '活动开始',
  `end_time` datetime NOT NULL COMMENT '活动结束',
  `budget_amount` decimal(10,2) DEFAULT NULL COMMENT '预算补贴上限',
  `used_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '已补贴金额（回写）',
  `approval_id` bigint DEFAULT NULL COMMENT '活动审批单',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-草稿 1-待开始 2-进行中 3-已结束 4-已终止）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_promotion_promo_no` (`promo_no`),
  KEY `idx_promo_time_status` (`status`,`start_time`,`end_time`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='促销活动';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `art_recipe`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `art_recipe` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `recipe_no` varchar(32) NOT NULL COMMENT '配方编号',
  `output_sku_id` bigint NOT NULL COMMENT '产出加工品SKU（逻辑外键 art_sku.id）',
  `recipe_name` varchar(100) NOT NULL COMMENT '配方名称',
  `loss_rate` decimal(6,4) DEFAULT '0.0000' COMMENT '整体损耗率（0~1）',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：0-停用 1-启用',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_recipe_no` (`recipe_no`),
  KEY `idx_recipe_output_sku` (`output_sku_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='果切加工配方主表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `art_recipe_item`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `art_recipe_item` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `recipe_id` bigint NOT NULL COMMENT '配方ID（逻辑外键 art_recipe.id）',
  `material_sku_id` bigint NOT NULL COMMENT '原料SKU（逻辑外键 art_sku.id）',
  `ratio` decimal(7,4) NOT NULL DEFAULT '0.0000' COMMENT '原料占比（0~1）',
  `loss_rate` decimal(6,4) DEFAULT '0.0000' COMMENT '该原料损耗率（0~1）',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_recipe_item_recipe` (`recipe_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='果切加工配方原料明细';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `art_shelf_position`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `art_shelf_position` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_id` bigint NOT NULL COMMENT '门店ID',
  `sku_id` bigint DEFAULT NULL COMMENT '绑定SKU，空为空位',
  `position_code` varchar(30) NOT NULL COMMENT '陈列位编码，如 A01-2-3',
  `area_code` varchar(20) NOT NULL COMMENT '库区/卖区',
  `shelf_no` varchar(20) NOT NULL COMMENT '货架号',
  `layer_no` int NOT NULL DEFAULT '1' COMMENT '层号',
  `column_no` int NOT NULL DEFAULT '1' COMMENT '列号',
  `temp_zone` varchar(20) DEFAULT NULL COMMENT '温区：常温/风幕柜/冷柜',
  `capacity` decimal(10,3) DEFAULT NULL COMMENT '标准陈列量kg',
  `bind_time` datetime DEFAULT NULL COMMENT '最近绑定时间',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态（枚举：0-停用 1-已绑定 2-空位）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_shelf_position_position_code` (`position_code`),
  KEY `idx_position_store` (`store_id`,`status`),
  KEY `idx_position_sku` (`sku_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='陈列位（区/架/层/列）';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `art_sku`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `art_sku` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `product_id` bigint NOT NULL COMMENT '商品ID',
  `sku_code` varchar(50) NOT NULL COMMENT 'SKU编码（FRUIT+品类码+规格码）',
  `barcode` varchar(50) DEFAULT NULL COMMENT '商品条码（店内自打码也落此字段）',
  `spec_json` json DEFAULT NULL COMMENT '规格JSON，如{"净重":"550ml","包装":"利乐包"}',
  `weigh_type` tinyint NOT NULL DEFAULT '1' COMMENT '计量方式（枚举：1-散称按重 2-计件）',
  `sale_unit` varchar(10) NOT NULL DEFAULT '500g' COMMENT '计价单位：500g/个/盒/箱',
  `tare_weight` decimal(10,3) DEFAULT '0.000' COMMENT '单件皮重kg（BR-02 净重=毛重-皮重）',
  `pkg_weight` decimal(10,3) DEFAULT NULL COMMENT '整箱毛重kg，采购换算用',
  `grade` varchar(10) DEFAULT NULL COMMENT '等级：A/B/C，定级上架的分级维度（BR-08）',
  `shelf_life_days` int DEFAULT NULL COMMENT '本SKU保质期天数，覆盖商品默认值',
  `price` decimal(10,2) NOT NULL COMMENT '标准售价（门店标价兜底）',
  `cost_price` decimal(10,2) DEFAULT '0.00' COMMENT '最新成本价（BR-14 成本保护线基准）',
  `member_price` decimal(10,2) DEFAULT NULL COMMENT '会员价，为空则按等级折扣实时计算',
  `safety_qty` decimal(10,3) NOT NULL DEFAULT '0.000' COMMENT '安全余量（BR-03 可用量扣减项）',
  `stock_threshold` int DEFAULT '10' COMMENT '库存预警阈值，低于触发补货建议',
  `min_order_qty` decimal(10,3) DEFAULT NULL COMMENT '线上最小购买量',
  `online_flag` tinyint NOT NULL DEFAULT '1' COMMENT '是否上架线上渠道',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-草稿 1-在库 2-销售中 3-已下架）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sku_sku_code` (`sku_code`),
  UNIQUE KEY `uk_sku_barcode` (`barcode`),
  KEY `idx_sku_product` (`product_id`),
  KEY `idx_sku_online` (`online_flag`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品SKU（规格·价格·计量）';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `crm_behavior_consent`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `crm_behavior_consent` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '会员ID',
  `member_code` varchar(32) DEFAULT NULL COMMENT '会员标准编码',
  `consent_status` tinyint NOT NULL COMMENT '授权状态（1-授权 2-撤回）',
  `purpose` varchar(100) DEFAULT NULL COMMENT '授权用途（最小必要）',
  `source` varchar(32) DEFAULT NULL COMMENT '授权来源渠道',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `idempotent_key` varchar(64) DEFAULT NULL COMMENT '幂等键（可空）',
  `create_time` datetime NOT NULL COMMENT '留痕时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_consent_idempotent` (`idempotent_key`),
  KEY `idx_consent_member_time` (`member_id`,`create_time`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户行为授权留痕';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `crm_behavior_event`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `crm_behavior_event` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `event_type` varchar(20) NOT NULL COMMENT '事件类型标准码（ORDER 下单 / PAY 支付 / PICKUP 自提 / REVIEW 评价 / REFUND 退货）',
  `member_id` bigint DEFAULT NULL COMMENT '会员ID，匿名化后置空',
  `member_code` varchar(32) DEFAULT NULL COMMENT '会员标准编码（BEHAV-002 统一编码）',
  `sku_id` bigint DEFAULT NULL COMMENT 'SKU ID',
  `sku_code` varchar(40) DEFAULT NULL COMMENT 'SKU 标准编码',
  `store_id` bigint DEFAULT NULL COMMENT '门店ID',
  `store_code` varchar(40) DEFAULT NULL COMMENT '门店标准编码',
  `channel` varchar(20) DEFAULT NULL COMMENT '原始渠道标识',
  `channel_code` varchar(20) DEFAULT NULL COMMENT '渠道标准编码（STORE 门店 / MP 小程序 / PLATFORM 平台 / POS / UNKNOWN）',
  `amount` decimal(12,2) DEFAULT NULL COMMENT '事件关联金额',
  `occur_time` datetime NOT NULL COMMENT '事件发生时间',
  `consent_status` tinyint NOT NULL DEFAULT '0' COMMENT '授权状态（0-未授权 1-已授权 2-已撤回）',
  `anonymized` tinyint NOT NULL DEFAULT '0' COMMENT '匿名化标记：0-否 1-是',
  `raw_payload` text COMMENT '原始报文（匿名化后清空）',
  `idempotent_key` varchar(64) NOT NULL COMMENT '幂等键（采集上报去重）',
  `create_time` datetime NOT NULL COMMENT '入库时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_behavior_idempotent` (`idempotent_key`),
  KEY `idx_behavior_type_time` (`event_type`,`occur_time`),
  KEY `idx_behavior_member_time` (`member_id`,`occur_time`),
  KEY `idx_behavior_channel` (`channel_code`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户行为事件';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `crm_coupon`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `crm_coupon` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `coupon_no` varchar(32) NOT NULL COMMENT '券模板编号',
  `coupon_name` varchar(100) NOT NULL COMMENT '券名称',
  `coupon_type` tinyint NOT NULL COMMENT '券类型（枚举：1-满减券 2-折扣券 3-无门槛券 4-运费券 5-果切体验券）',
  `discount_amount` decimal(10,2) DEFAULT NULL COMMENT '面额（满减/无门槛券）',
  `discount_rate` decimal(5,4) DEFAULT NULL COMMENT '折扣率（折扣券）',
  `threshold_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '使用门槛（MKT_003 判定依据）',
  `scope_type` tinyint NOT NULL DEFAULT '1' COMMENT '适用范围（枚举：1-全场 2-分类 3-SKU 4-门店）',
  `scope_json` json DEFAULT NULL COMMENT '范围明细ID列表',
  `valid_type` tinyint NOT NULL DEFAULT '1' COMMENT '有效期方式（枚举：1-固定起止 2-领取后N天）',
  `valid_from` datetime DEFAULT NULL COMMENT '固定生效开始',
  `valid_to` datetime DEFAULT NULL COMMENT '固定生效结束',
  `valid_days` int DEFAULT NULL COMMENT '领取后有效天数',
  `total_num` int NOT NULL DEFAULT '0' COMMENT '发行总量',
  `issued_num` int NOT NULL DEFAULT '0' COMMENT '已发放量',
  `used_num` int NOT NULL DEFAULT '0' COMMENT '已核销量',
  `per_member_limit` int NOT NULL DEFAULT '1' COMMENT '每人限领张数',
  `stackable` tinyint NOT NULL DEFAULT '0' COMMENT '是否可与活动叠加（BR-06）',
  `channel_limit` varchar(50) DEFAULT NULL COMMENT '渠道限制，如仅线上/仅门店',
  `promo_id` bigint DEFAULT NULL COMMENT '归属促销活动',
  `cost_bearer` varchar(20) DEFAULT NULL COMMENT '成本归属：总部/门店/平台',
  `approval_id` bigint DEFAULT NULL COMMENT '发行审批',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-草稿 1-发放中 2-已停发 3-已结束）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_coupon_coupon_no` (`coupon_no`),
  KEY `idx_coupon_status_time` (`status`,`valid_to`),
  KEY `idx_coupon_promo` (`promo_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='优惠券模板（券种）';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `crm_member`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `crm_member` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_no` varchar(12) NOT NULL COMMENT '会员编号＝M+手机号后8位（DI-01）',
  `phone` varchar(20) NOT NULL COMMENT '手机号，全局唯一（BR-28）',
  `nickname` varchar(50) DEFAULT NULL COMMENT '昵称',
  `real_name` varchar(50) DEFAULT NULL COMMENT '姓名，开票/配送用',
  `gender` tinyint DEFAULT '0' COMMENT '性别（枚举：0-未知 1-男 2-女）',
  `birthday` date DEFAULT NULL COMMENT '生日（会员日权益与快赔信用输入）',
  `open_id` varchar(80) DEFAULT NULL COMMENT '小程序 openid',
  `union_id` varchar(80) DEFAULT NULL COMMENT '开放平台 unionid',
  `level_code` varchar(20) NOT NULL DEFAULT 'NORMAL' COMMENT '等级编码',
  `points_balance` int NOT NULL DEFAULT '0' COMMENT '积分余额',
  `points_total` int NOT NULL DEFAULT '0' COMMENT '累计获得积分',
  `growth_value` int NOT NULL DEFAULT '0' COMMENT '成长值，等级判定依据',
  `register_channel` varchar(20) DEFAULT NULL COMMENT '注册渠道（枚举：STORE 门店 POS / MP 小程序 / PLATFORM 平台导流）',
  `register_store_id` bigint DEFAULT NULL COMMENT '注册门店',
  `register_time` datetime NOT NULL COMMENT '注册日期（DS-05）',
  `last_order_time` datetime DEFAULT NULL COMMENT '最近消费时间，RFM 标签输入',
  `order_count` int DEFAULT '0' COMMENT '累计订单数（冗余统计）',
  `total_amount` decimal(10,2) DEFAULT '0.00' COMMENT '累计消费金额（冗余统计）',
  `credit_score` int NOT NULL DEFAULT '60' COMMENT '会员信用分（BR-25 快赔判据）',
  `cancel_time` datetime DEFAULT NULL COMMENT '注销时间（BR-30）',
  `anonymized_flag` tinyint NOT NULL DEFAULT '0' COMMENT '是否已匿名化（BR-30）',
  `legal_retain_until` date DEFAULT NULL COMMENT '法定留存截止日',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态（枚举：0-冻结 1-正常 2-已注销）',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_member_member_no` (`member_no`),
  UNIQUE KEY `uk_member_phone` (`phone`),
  UNIQUE KEY `uk_member_open_id` (`open_id`),
  KEY `idx_member_level` (`level_code`,`points_balance`),
  KEY `idx_member_last_order` (`last_order_time`),
  KEY `idx_member_status` (`status`,`register_time`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会员档案';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `crm_member_balance`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `crm_member_balance` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '会员ID（逻辑外键 crm_member.id）',
  `balance` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '储值余额',
  `total_recharge` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '累计充值入账（本金+赠送）',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '账户状态（枚举：0-冻结 1-正常）',
  `version` int NOT NULL DEFAULT '0' COMMENT '乐观锁版本号',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_balance_member` (`member_id`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会员储值账户';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `crm_member_balance_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `crm_member_balance_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '会员ID（逻辑外键 crm_member.id）',
  `change_type` tinyint NOT NULL COMMENT '变动类型（枚举：1-充值 2-消费 3-退款 4-赠送）',
  `amount` decimal(12,2) NOT NULL COMMENT '本次变动金额（正数增加、负数减少）',
  `before_balance` decimal(12,2) NOT NULL COMMENT '变动前余额',
  `after_balance` decimal(12,2) NOT NULL COMMENT '变动后余额',
  `ref_no` varchar(64) NOT NULL COMMENT '关联单号（幂等键，配合 member_id+change_type 唯一）',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `operator_emp_id` bigint DEFAULT NULL COMMENT '操作人',
  `create_time` datetime NOT NULL COMMENT '发生时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_balance_record_idem` (`member_id`,`change_type`,`ref_no`),
  KEY `idx_balance_record_member` (`member_id`,`id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会员储值流水';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `crm_member_coupon`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `crm_member_coupon` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '会员ID',
  `coupon_id` bigint NOT NULL COMMENT '券模板ID',
  `coupon_code` varchar(32) NOT NULL COMMENT '券码，核销凭据',
  `receive_time` datetime NOT NULL COMMENT '领取时间',
  `receive_channel` varchar(20) DEFAULT NULL COMMENT '领取渠道（枚举：MP 小程序领券中心 / STORE 门店发券 / TASK 触达直塞 / ORDER 下单返券）',
  `valid_from` datetime NOT NULL COMMENT '本张券生效开始（快照自模板规则）',
  `valid_to` datetime NOT NULL COMMENT '本张券失效时间',
  `use_time` datetime DEFAULT NULL COMMENT '核销时间',
  `order_id` bigint DEFAULT NULL COMMENT '核销所在订单',
  `verify_store_id` bigint DEFAULT NULL COMMENT '核销门店',
  `verify_emp_id` bigint DEFAULT NULL COMMENT '核销操作员（离线POS核销）',
  `discount_amount` decimal(10,2) DEFAULT NULL COMMENT '本张券实际抵扣金额',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-未使用 1-使用中 2-已使用 3-已过期 4-已退回）',
  `rollback_reason` varchar(255) DEFAULT NULL COMMENT '退回原因（BR-22 整单全额退且未过期）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_member_coupon_coupon_code` (`coupon_code`),
  KEY `idx_mc_member_status` (`member_id`,`status`,`valid_to`),
  KEY `idx_mc_order` (`order_id`),
  KEY `idx_mc_expire` (`status`,`valid_to`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会员持券实例';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `crm_member_level_config`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `crm_member_level_config` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `level_code` varchar(20) NOT NULL COMMENT '等级编码',
  `level_name` varchar(30) NOT NULL COMMENT '等级名称：普通/银卡/金卡/铂金',
  `discount_rate` decimal(5,4) NOT NULL DEFAULT '1.0000' COMMENT '会员价折扣率，0.9000＝九折',
  `threshold_growth` int NOT NULL DEFAULT '0' COMMENT '升级所需成长值',
  `points_rate` decimal(5,4) NOT NULL DEFAULT '1.0000' COMMENT '积分倍率（BR-31）',
  `birthday_bonus_json` json DEFAULT NULL COMMENT '生日权益配置',
  `free_freight_threshold` decimal(10,2) DEFAULT NULL COMMENT '免运费门槛',
  `valid_from` date DEFAULT NULL COMMENT '本配置生效日，历史等级变更留痕',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态（枚举：0-停用 1-启用）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_member_level_config_level_code` (`level_code`),
  KEY `idx_level_threshold` (`threshold_growth`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会员等级配置';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `crm_member_tag`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `crm_member_tag` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '会员ID',
  `tag_id` bigint NOT NULL COMMENT '标签ID',
  `tag_value` varchar(50) DEFAULT NULL COMMENT '标签取值，如RFM分层结果',
  `score` decimal(5,4) DEFAULT NULL COMMENT '命中强度0~1',
  `calc_date` date NOT NULL COMMENT '计算批次日期',
  `source` varchar(20) DEFAULT NULL COMMENT '来源：规则计算/人工标注/模型预测',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_member_tag` (`member_id`,`tag_id`,`calc_date`),
  KEY `idx_mt_tag` (`tag_id`,`tag_value`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='会员-标签关联（M:N 中间表）';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `crm_outreach_receipt`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `crm_outreach_receipt` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `task_id` bigint NOT NULL COMMENT '任务ID',
  `member_id` bigint NOT NULL COMMENT '会员ID',
  `send_time` datetime NOT NULL COMMENT '发送时间',
  `send_status` tinyint NOT NULL DEFAULT '0' COMMENT '发送状态（枚举：0-待发送 1-成功 2-失败 3-退订）',
  `fail_reason` varchar(255) DEFAULT NULL COMMENT '失败原因：无手机号/频控命中/模板审核未过',
  `arrive_time` datetime DEFAULT NULL COMMENT '送达时间',
  `click_time` datetime DEFAULT NULL COMMENT '点击时间',
  `coupon_received_flag` tinyint NOT NULL DEFAULT '0' COMMENT '是否领券',
  `convert_order_no` varchar(22) DEFAULT NULL COMMENT '转化订单号',
  `convert_amount` decimal(10,2) DEFAULT '0.00' COMMENT '转化金额',
  `cost` decimal(10,2) DEFAULT '0.00' COMMENT '本条触达成本',
  `visit_status` tinyint DEFAULT NULL COMMENT '回访状态：0待回访 1已完成 2未联系上',
  `visit_result` varchar(255) DEFAULT NULL COMMENT '回访结果',
  `visit_time` datetime DEFAULT NULL COMMENT '回访时间',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_receipt_task` (`task_id`,`send_status`),
  KEY `idx_receipt_convert` (`convert_order_no`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='触达回执与转化';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `crm_outreach_task`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `crm_outreach_task` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `task_no` varchar(32) NOT NULL COMMENT '任务编号',
  `task_name` varchar(100) NOT NULL COMMENT '任务名称',
  `crowd_type` tinyint NOT NULL DEFAULT '1' COMMENT '人群来源（枚举：1-标签圈选 2-手工名单 3-RFM分层 4-沉睡唤醒）',
  `tag_id` bigint DEFAULT NULL COMMENT '圈选标签',
  `crowd_json` json DEFAULT NULL COMMENT '圈选条件快照',
  `member_count` int DEFAULT '0' COMMENT '命中人数',
  `channel` varchar(20) NOT NULL COMMENT '触达渠道（枚举：SMS 短信 / MP_MSG 小程序订阅消息 / WECOM 企业微信 / COUPON 券直塞）',
  `coupon_id` bigint DEFAULT NULL COMMENT '随任务发放的券模板',
  `template_content` varchar(500) DEFAULT NULL COMMENT '内容模板',
  `plan_time` datetime NOT NULL COMMENT '计划执行时间',
  `budget_amount` decimal(10,2) DEFAULT NULL COMMENT '任务预算',
  `approval_id` bigint DEFAULT NULL COMMENT '预算与内容审批（防骚扰合规）',
  `operator_emp_id` bigint NOT NULL COMMENT '发起人',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-待执行 1-执行中 2-已完成 3-已终止）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_outreach_task_task_no` (`task_no`),
  KEY `idx_outreach_plan` (`status`,`plan_time`),
  KEY `idx_outreach_tag` (`tag_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='触达任务';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `crm_points_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `crm_points_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` bigint NOT NULL COMMENT '会员ID',
  `change_type` tinyint NOT NULL COMMENT '变动类型（枚举：1-消费获积 2-退款扣回 3-积分兑换 4-过期清零 5-人工调整 6-赔付赠送）',
  `points_change` int NOT NULL COMMENT '变动积分（带符号）',
  `before_balance` int NOT NULL COMMENT '变动前余额',
  `after_balance` int NOT NULL COMMENT '变动后余额',
  `source` varchar(20) NOT NULL COMMENT '来源（枚举：ORDER PROMOTION REFUND EXPIRE MANUAL COMPENSATION）',
  `ref_no` varchar(32) DEFAULT NULL COMMENT '关联单号：订单号/退款单号',
  `amount_base` decimal(10,2) DEFAULT NULL COMMENT '计算基数实付金额（每1元1分）',
  `expire_date` date DEFAULT NULL COMMENT '本笔积分过期日（BR-31 过期周期）',
  `operator_emp_id` bigint DEFAULT NULL COMMENT '人工调整经办人',
  `approval_id` bigint DEFAULT NULL COMMENT '人工调整审批',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime NOT NULL COMMENT '发生时间',
  PRIMARY KEY (`id`),
  KEY `idx_points_member_time` (`member_id`,`create_time`),
  KEY `idx_points_expire` (`expire_date`,`change_type`),
  KEY `idx_points_ref` (`ref_no`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='积分流水';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `crm_tag`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `crm_tag` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tag_code` varchar(30) NOT NULL COMMENT '标签编码',
  `tag_name` varchar(50) NOT NULL COMMENT '标签名称，如"浆果偏好""周末采购"',
  `tag_type` tinyint NOT NULL DEFAULT '1' COMMENT '类型（枚举：1-人口属性 2-消费行为 3-RFM 4-品类偏好 5-价格敏感）',
  `calc_rule_json` json DEFAULT NULL COMMENT '计算规则/口径',
  `refresh_freq` varchar(20) DEFAULT NULL COMMENT '刷新频率（枚举：DAILY WEEKLY MONTHLY REALTIME）',
  `source` varchar(30) DEFAULT NULL COMMENT '数据来源：订单/评价/浏览',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态（枚举：0-停用 1-启用）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tag_tag_code` (`tag_code`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='画像标签定义';
/*!40101 SET character_set_client = @saved_cs_client */;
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
DROP TABLE IF EXISTS `oms_after_sale_ticket`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `oms_after_sale_ticket` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `ticket_no` varchar(32) NOT NULL COMMENT '工单号',
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `order_item_id` bigint DEFAULT NULL COMMENT '订单行，整单售后为空',
  `member_id` bigint NOT NULL COMMENT '会员ID',
  `store_id` bigint NOT NULL COMMENT '受理门店',
  `batch_id` bigint DEFAULT NULL COMMENT '责任批次（追溯定责）',
  `supplier_id` bigint DEFAULT NULL COMMENT '责任供应商',
  `type` tinyint NOT NULL COMMENT '工单类型（枚举：1-退货退款 2-仅退款 3-坏果赔付 4-缺重退差 5-补发 6-补偿券 7-投诉）',
  `source_channel` tinyint NOT NULL DEFAULT '1' COMMENT '发起渠道（BR-23）（枚举：1-线上申请 2-到店当面 3-客服外呼 4-评价自动转）',
  `apply_reason` varchar(255) NOT NULL COMMENT '顾客描述',
  `issue_ratio` decimal(5,4) DEFAULT NULL COMMENT '问题占比，如0.3000 表示三成坏果（BR-24）',
  `evidence_json` json DEFAULT NULL COMMENT '凭证图片/复秤记录',
  `expect_amount` decimal(10,2) DEFAULT NULL COMMENT '顾客期望赔付额',
  `approved_amount` decimal(10,2) DEFAULT NULL COMMENT '审核核定金额',
  `final_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '实际赔付金额',
  `fast_track_flag` tinyint NOT NULL DEFAULT '0' COMMENT '是否走快赔免凭证（BR-25）',
  `member_credit_score` int DEFAULT NULL COMMENT '受理时会员信用分快照（快赔判据）',
  `deadline` datetime DEFAULT NULL COMMENT '处理时限（签收后24h／线下当日）',
  `handler_emp_id` bigint DEFAULT NULL COMMENT '处理人',
  `approval_id` bigint DEFAULT NULL COMMENT '超额赔付审批',
  `visit_result` varchar(255) DEFAULT NULL COMMENT '回访结论',
  `responsibility` varchar(30) DEFAULT NULL COMMENT '定责结论（枚举：SUPPLIER 供应商 / STORE 门店 / LOGISTICS 物流 / CUSTOMER 顾客 / FORCE 不可抗力）',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-待受理 1-处理中 2-待顾客确认 3-已完结 4-已驳回 5-已关闭）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_after_sale_ticket_ticket_no` (`ticket_no`),
  KEY `idx_ticket_order` (`order_id`),
  KEY `idx_ticket_batch` (`batch_id`),
  KEY `idx_ticket_deadline` (`status`,`deadline`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='售后工单';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `oms_compensation`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `oms_compensation` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `comp_no` varchar(32) NOT NULL COMMENT '赔付单号',
  `ticket_id` bigint NOT NULL COMMENT '售后工单ID',
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `member_id` bigint NOT NULL COMMENT '会员ID',
  `comp_type` tinyint NOT NULL COMMENT '补偿方式（枚举：1-现金/原路退 2-发放优惠券 3-补发商品 4-赠送积分）',
  `comp_amount` decimal(10,2) DEFAULT '0.00' COMMENT '现金补偿金额',
  `coupon_id` bigint DEFAULT NULL COMMENT '发放的券模板',
  `member_coupon_id` bigint DEFAULT NULL COMMENT '发放的会员券实例',
  `points` int DEFAULT '0' COMMENT '补偿积分数',
  `reason_code` varchar(30) DEFAULT NULL COMMENT '原因码：TIMEOUT/BAD_FRUIT/SHORT_WEIGHT/DAMAGE',
  `standard_amount` decimal(10,2) DEFAULT NULL COMMENT '按 BR-21 标准算出的应赔额',
  `diff_from_standard` decimal(10,2) DEFAULT NULL COMMENT '与标准的偏离额（超标准须审批）',
  `approval_id` bigint DEFAULT NULL COMMENT '超标审批',
  `operator_emp_id` bigint NOT NULL COMMENT '经办人',
  `occur_time` datetime NOT NULL COMMENT '发放时间',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-待发放 1-已发放 2-发放失败 3-已撤回）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_compensation_comp_no` (`comp_no`),
  KEY `idx_comp_member` (`member_id`,`occur_time`),
  KEY `idx_comp_reason` (`reason_code`,`comp_amount`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='赔付与补偿发放';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `oms_delivery_order`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `oms_delivery_order` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `delivery_no` varchar(32) NOT NULL COMMENT '配送单号',
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `store_id` bigint NOT NULL COMMENT '发货门店',
  `platform_id` bigint DEFAULT NULL COMMENT '运力平台，自营运力为空',
  `area_id` bigint DEFAULT NULL COMMENT '配送区域',
  `delivery_type` tinyint NOT NULL DEFAULT '1' COMMENT '运力类型（枚举：1-自营骑手 2-第三方平台 3-顾客自提）',
  `rider_name` varchar(50) DEFAULT NULL COMMENT '骑手姓名',
  `rider_phone` varchar(20) DEFAULT NULL COMMENT '骑手电话（脱敏）',
  `rider_emp_id` bigint DEFAULT NULL COMMENT '自营骑手员工ID',
  `package_no` varchar(50) DEFAULT NULL COMMENT '包裹号（DF-20）',
  `distance_km` decimal(5,2) DEFAULT NULL COMMENT '实际配送距离',
  `promise_arrive_time` datetime DEFAULT NULL COMMENT '承诺送达时间',
  `dispatch_time` datetime DEFAULT NULL COMMENT '派车时间',
  `pickup_time` datetime DEFAULT NULL COMMENT '骑手取货时间',
  `arrive_time` datetime DEFAULT NULL COMMENT '送达时间',
  `sign_status` tinyint NOT NULL DEFAULT '0' COMMENT '签收状态（枚举：0-未签收 1-已签收 2-拒收 3-超时未签）',
  `overtime_minutes` int DEFAULT '0' COMMENT '超时分钟数（BR-21 赔付依据）',
  `delivery_fee` decimal(10,2) DEFAULT '0.00' COMMENT '运力成本',
  `abnormal_reason` varchar(255) DEFAULT NULL COMMENT '异常原因：联系不上/地址错误/交通管控',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-待派单 1-已派单 2-取货中 3-配送中 4-已送达 5-已完成 6-已取消）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_delivery_order_delivery_no` (`delivery_no`),
  KEY `idx_delivery_order` (`order_id`),
  KEY `idx_delivery_overtime` (`sign_status`,`promise_arrive_time`),
  KEY `idx_delivery_rider` (`rider_emp_id`,`dispatch_time`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='配送与签收';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `oms_order`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `oms_order` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_no` varchar(22) NOT NULL COMMENT '订单号＝渠道码+yyyyMMddHHmmss+4位序号',
  `member_id` bigint NOT NULL DEFAULT '0' COMMENT '会员ID，0为散客',
  `store_id` bigint NOT NULL COMMENT '履约/成交门店',
  `platform_id` bigint NOT NULL DEFAULT '0' COMMENT '来源平台，自营为0',
  `channel` tinyint NOT NULL COMMENT '下单渠道（枚举：1-门店POS 2-自营小程序 3-美团 4-饿了么 5-抖音）',
  `order_type` tinyint NOT NULL DEFAULT '1' COMMENT '订单类型（枚举：1-即时配送 2-到店自提 3-店内消费）',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '订单状态（DI-10）（枚举：0-待支付 1-已支付 2-待拣货 3-拣货中 4-配送中 5-待自提 6-已完成 7-已取消 8-售后中）',
  `pay_status` tinyint NOT NULL DEFAULT '0' COMMENT '支付状态（枚举：0-未支付 1-支付中 2-已支付 3-部分退款 4-已全额退款）',
  `goods_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '商品金额',
  `discount_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '优惠合计',
  `freight_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '配送费',
  `pack_amount` decimal(10,2) DEFAULT '0.00' COMMENT '包装/果切加工费',
  `receivable_amount` decimal(10,2) NOT NULL COMMENT '应收金额',
  `received_amount` decimal(10,2) DEFAULT '0.00' COMMENT '实收金额',
  `member_coupon_id` bigint DEFAULT NULL COMMENT '使用的会员券实例',
  `points_used` int DEFAULT '0' COMMENT '本单使用积分数',
  `points_gained` int DEFAULT '0' COMMENT '本单获得积分（BR-31）',
  `promise_arrive_time` datetime DEFAULT NULL COMMENT '承诺送达/自提时点（BR-15）',
  `arrive_time` datetime DEFAULT NULL COMMENT '实际送达/签收时间',
  `finish_time` datetime DEFAULT NULL COMMENT '完成时间',
  `expire_pay_time` datetime DEFAULT NULL COMMENT '支付超时时刻（BR-16，创建即 +10min）',
  `cancel_reason` varchar(255) DEFAULT NULL COMMENT '取消/关单原因',
  `receiver_name` varchar(50) DEFAULT NULL COMMENT '收货人',
  `receiver_phone` varchar(20) DEFAULT NULL COMMENT '收货电话（脱敏存储）',
  `receiver_address` varchar(255) DEFAULT NULL COMMENT '收货地址',
  `delivery_distance_km` decimal(5,2) DEFAULT NULL COMMENT '配送距离，运力择优依据（BR-20）',
  `pickup_code` varchar(10) DEFAULT NULL COMMENT '自提核销码',
  `invoice_status` tinyint NOT NULL DEFAULT '0' COMMENT '开票状态（枚举：0-未开 1-已申请 2-已开具 3-已红冲）',
  `remark` varchar(255) DEFAULT NULL COMMENT '顾客备注，如"不要塑料袋"',
  `version` int NOT NULL DEFAULT '0' COMMENT '乐观锁版本号',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  `idempotency_key` varchar(64) DEFAULT NULL COMMENT '下单幂等键（请求头 Idempotency-Key 或入参幂等键）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_order_no` (`order_no`),
  UNIQUE KEY `uk_order_idempotency` (`idempotency_key`),
  KEY `idx_order_member` (`member_id`,`create_time`),
  KEY `idx_order_store_status` (`store_id`,`status`,`create_time`),
  KEY `idx_order_timeout` (`status`,`expire_pay_time`),
  KEY `idx_order_channel_date` (`channel`,`create_time`)
) ENGINE=InnoDB AUTO_INCREMENT=16 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单主表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `oms_order_discount`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `oms_order_discount` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `discount_seq` int NOT NULL DEFAULT '1' COMMENT '优惠计算顺序号',
  `discount_type` tinyint NOT NULL COMMENT '类型（DI-11）（枚举：1-会员价 2-活动价 3-券抵扣 4-满减 5-临期折价 6-积分抵扣）',
  `ref_no` varchar(32) DEFAULT NULL COMMENT '来源单号：券码/活动号/积分流水',
  `base_amount` decimal(10,2) NOT NULL COMMENT '计算基数',
  `discount_amount` decimal(10,2) NOT NULL COMMENT '本条优惠金额',
  `priority` tinyint NOT NULL COMMENT '取用优先级',
  `stack_flag` tinyint NOT NULL DEFAULT '0' COMMENT '是否叠加（BR-06）',
  `rule_snapshot_json` json DEFAULT NULL COMMENT '命中的规则原文快照，供争议复盘',
  `rejected_flag` tinyint NOT NULL DEFAULT '0' COMMENT '曾候选但被互斥规则排除',
  `reject_reason` varchar(255) DEFAULT NULL COMMENT '排除原因',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_discount_seq` (`order_id`,`discount_seq`),
  KEY `idx_discount_ref` (`ref_no`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='优惠与计价快照';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `oms_order_item`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `oms_order_item` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `line_no` int NOT NULL DEFAULT '1' COMMENT '行号',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `batch_id` bigint DEFAULT NULL COMMENT '出库批次（散称锁批次后回填）',
  `product_name_snap` varchar(200) NOT NULL COMMENT '成交时商品名快照',
  `sku_code_snap` varchar(50) NOT NULL COMMENT '成交时SKU编码快照',
  `spec_json_snap` json DEFAULT NULL COMMENT '成交时规格快照',
  `weigh_type` tinyint NOT NULL DEFAULT '1' COMMENT '计量方式快照（枚举：1-散称按重 2-计件）',
  `qty` decimal(10,3) NOT NULL COMMENT '数量：散称为kg，计件为件数',
  `est_net_weight` decimal(10,3) DEFAULT NULL COMMENT '预估净重（下单时）',
  `net_weight` decimal(10,3) DEFAULT NULL COMMENT '实际净重（拣货复秤，BR-02/BR-19）',
  `tare_weight` decimal(10,3) DEFAULT NULL COMMENT '皮重',
  `unit_price` decimal(10,2) NOT NULL COMMENT '成交单价（散称为元/500g）',
  `origin_price` decimal(10,2) DEFAULT NULL COMMENT '原价，用于展示优惠力度',
  `discount_type` tinyint DEFAULT NULL COMMENT '优惠类型（DI-11）（枚举：0-无 1-会员价 2-活动价 3-券 4-满减 5-临期折价）',
  `discount_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '行优惠',
  `pay_amount` decimal(10,2) NOT NULL COMMENT '行成交金额（DI-08）',
  `cost_amount` decimal(10,2) DEFAULT NULL COMMENT '行成本，毛利分析用',
  `return_qty` decimal(10,3) DEFAULT '0.000' COMMENT '已退数量',
  `return_amount` decimal(10,2) DEFAULT '0.00' COMMENT '已退金额',
  `sub_status` tinyint NOT NULL DEFAULT '0' COMMENT '行状态（枚举：0-正常 1-缺货替换 2-已退 3-部分退 4-赔付）',
  `replace_sku_id` bigint DEFAULT NULL COMMENT '等价替换后的SKU（BR-11 授权替换）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_line` (`order_id`,`line_no`),
  KEY `idx_oi_sku` (`sku_id`),
  KEY `idx_oi_batch` (`batch_id`)
) ENGINE=InnoDB AUTO_INCREMENT=22 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单明细行';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `oms_order_status_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `oms_order_status_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` bigint NOT NULL COMMENT '订单ID（逻辑外键）',
  `order_no` varchar(22) NOT NULL COMMENT '订单号冗余',
  `from_status` tinyint DEFAULT NULL COMMENT '原状态',
  `to_status` tinyint NOT NULL COMMENT '新状态',
  `event` varchar(40) NOT NULL COMMENT '触发事件，如 PAY_SUCCESS / TIMEOUT_CLOSE',
  `operator_type` tinyint NOT NULL DEFAULT '1' COMMENT '触发方（枚举：1-顾客 2-员工 3-系统任务 4-平台回调 5-骑手回传）',
  `operator_id` bigint DEFAULT NULL COMMENT '触发方ID',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime NOT NULL COMMENT '发生时间',
  PRIMARY KEY (`id`),
  KEY `idx_osl_order` (`order_id`,`create_time`),
  KEY `idx_osl_event` (`event`,`create_time`)
) ENGINE=InnoDB AUTO_INCREMENT=17 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单状态流转日志';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `oms_order_substitute`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `oms_order_substitute` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `sub_no` varchar(32) NOT NULL COMMENT '替换单号',
  `task_no` varchar(32) NOT NULL COMMENT '拣货任务号（逻辑外键 oms_pick_task.task_no）',
  `order_id` bigint NOT NULL COMMENT '订单ID（逻辑外键 oms_order.id）',
  `order_item_id` bigint NOT NULL COMMENT '订单明细行ID（逻辑外键 oms_order_item.id，替换幂等键）',
  `original_sku_id` bigint NOT NULL COMMENT '原SKU ID',
  `replace_sku_id` bigint NOT NULL COMMENT '替换后SKU ID（等价品）',
  `weigh_type` tinyint NOT NULL DEFAULT '1' COMMENT '计量方式快照（枚举：1-散称按重 2-计件）',
  `qty` decimal(10,3) NOT NULL COMMENT '替换数量：散称为kg，计件为件数',
  `original_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '原行成交金额（替换前）',
  `replace_unit_price` decimal(10,2) NOT NULL COMMENT '替换SKU成交单价（散称为元/500g）',
  `replace_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '替换后行金额',
  `diff_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '差额＝替换后金额−原金额（正为补收，负为退款）',
  `settle_type` tinyint NOT NULL DEFAULT '0' COMMENT '差额结算方式（枚举：0-无差额 1-差额退款 2-差额补收）',
  `settle_status` tinyint NOT NULL DEFAULT '0' COMMENT '结算状态（枚举：0-待处理 1-成功 2-失败待补偿）',
  `settle_ref_no` varchar(64) DEFAULT NULL COMMENT '结算凭证：退款单号 / 补收支付流水号',
  `authorize_type` tinyint NOT NULL DEFAULT '1' COMMENT '顾客授权方式（枚举：1-线上授权 2-当面授权 3-客服代授权）',
  `authorize_ref` varchar(64) DEFAULT NULL COMMENT '授权凭证：授权记录号 / 工单号 / 通话流水',
  `operator_emp_id` bigint DEFAULT NULL COMMENT '经办员工ID',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sub_no` (`sub_no`),
  UNIQUE KEY `uk_sub_order_item` (`order_item_id`),
  KEY `idx_sub_task` (`task_no`),
  KEY `idx_sub_order` (`order_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='缺货等价替换记录';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `oms_pick_task`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `oms_pick_task` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `task_no` varchar(32) NOT NULL COMMENT '拣货任务号',
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `store_id` bigint NOT NULL COMMENT '门店ID',
  `picker_emp_id` bigint DEFAULT NULL COMMENT '拣货员',
  `checker_emp_id` bigint DEFAULT NULL COMMENT '复核员',
  `wave_no` varchar(32) DEFAULT NULL COMMENT '波次号，多单合拣',
  `pick_route` varchar(500) DEFAULT NULL COMMENT '按陈列位生成的拣货路径',
  `shortage_flag` tinyint NOT NULL DEFAULT '0' COMMENT '是否缺货',
  `shortage_json` json DEFAULT NULL COMMENT '缺货明细与替换方案',
  `reweigh_diff_amount` decimal(10,2) DEFAULT '0.00' COMMENT '称重补差金额（BR-19）',
  `need_customer_confirm` tinyint NOT NULL DEFAULT '0' COMMENT '超阈值需顾客确认',
  `start_time` datetime DEFAULT NULL COMMENT '开始拣货',
  `finish_time` datetime DEFAULT NULL COMMENT '完成/复核通过',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-待拣 1-拣货中 2-待顾客确认 3-已复核 4-缺货挂起）',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pick_task_task_no` (`task_no`),
  KEY `idx_pick_store_status` (`store_id`,`status`,`create_time`),
  KEY `idx_pick_order` (`order_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='拣货与复核任务';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `oms_refund_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `oms_refund_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `refund_no` varchar(32) NOT NULL COMMENT '退款单号',
  `ticket_id` bigint DEFAULT NULL COMMENT '来源售后工单',
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `pay_id` bigint NOT NULL COMMENT '原支付流水ID',
  `member_id` bigint NOT NULL COMMENT '会员ID',
  `refund_amount` decimal(10,2) NOT NULL COMMENT '退款金额',
  `refund_channel` tinyint NOT NULL COMMENT '退款渠道（枚举：1-原路退回 2-现金 3-余额 4-转补偿券）',
  `idempotent_key` varchar(64) NOT NULL COMMENT '幂等键（订单+行+序号哈希）',
  `platform_refund_no` varchar(64) DEFAULT NULL COMMENT '平台退款流水号',
  `coupon_returned` tinyint NOT NULL DEFAULT '0' COMMENT '是否退券（BR-22）',
  `points_deducted` int DEFAULT '0' COMMENT '同步扣回积分（BR-31）',
  `refund_status` tinyint NOT NULL DEFAULT '0' COMMENT '状态（枚举：0-已发起 1-退款成功 2-退款失败 3-已退回处理 4-部分退款）',
  `apply_time` datetime NOT NULL COMMENT '发起时间',
  `finish_time` datetime DEFAULT NULL COMMENT '到账时间',
  `fail_reason` varchar(255) DEFAULT NULL COMMENT '失败原因',
  `create_time` datetime NOT NULL COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_refund_record_refund_no` (`refund_no`),
  UNIQUE KEY `uk_refund_record_idempotent_key` (`idempotent_key`),
  KEY `idx_refund_order` (`order_id`),
  KEY `idx_refund_status` (`refund_status`,`apply_time`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='退款流水';
/*!40101 SET character_set_client = @saved_cs_client */;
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
DROP TABLE IF EXISTS `t_trade_event_consume`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_trade_event_consume` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ä¸»é”®',
  `event_id` varchar(64) NOT NULL COMMENT 'äº‹ä»¶IDï¼ˆä¸Ž t_trade_outbox.event_id ä¸€è‡´ï¼‰',
  `consumer` varchar(64) NOT NULL COMMENT 'æ¶ˆè´¹è€…æ ‡è¯†ï¼ˆå¦‚ stk.order-paid / crm.order-paid / omp.order-paid / stk.order-cancelled / crm.order-cancelledï¼‰',
  `event_type` varchar(32) NOT NULL COMMENT 'äº‹ä»¶ç±»åž‹ï¼ˆæžšä¸¾ï¼šORDER_PAID / ORDER_CANCELLEDï¼‰',
  `order_no` varchar(22) NOT NULL COMMENT 'è®¢å•å·ï¼ˆå†—ä½™ï¼Œä¾¿äºŽæŽ’æŸ¥ï¼‰',
  `consume_status` tinyint NOT NULL DEFAULT '0' COMMENT 'æ¶ˆè´¹çŠ¶æ€ï¼ˆæžšä¸¾ï¼š0-å¤„ç†ä¸­ 1-æˆåŠŸ 2-å¤±è´¥ï¼‰',
  `retry_count` int NOT NULL DEFAULT '0' COMMENT 'æ¶ˆè´¹é‡è¯•æ¬¡æ•°ï¼ˆè¾¾ 3 æ¬¡è¿› dlq.fci.tradeï¼‰',
  `error_msg` varchar(500) DEFAULT NULL COMMENT 'æ¶ˆè´¹å¤±è´¥åŽŸå› ',
  `consume_time` datetime DEFAULT NULL COMMENT 'æ¶ˆè´¹å®Œæˆæ—¶é—´',
  `create_time` datetime NOT NULL COMMENT 'åˆ›å»ºæ—¶é—´ï¼ˆæŠ¢å å¹‚ç­‰é”®æ—¶åˆ»ï¼‰',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'æ›´æ–°æ—¶é—´',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_trade_event_consume_event_consumer` (`event_id`,`consumer`),
  KEY `idx_trade_event_consume_status` (`consume_status`,`create_time`),
  KEY `idx_trade_event_consume_order` (`order_no`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='交易事件消费幂等表（event_id+consumer 唯一去重）';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `t_trade_outbox`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `t_trade_outbox` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ä¸»é”®',
  `event_id` varchar(64) NOT NULL COMMENT 'äº‹ä»¶IDï¼orderNo:äº‹ä»¶ç±»åž‹ï¼ˆå¦‚ SO20261218001:PAIDï¼‰ï¼Œå…¨å±€å”¯ä¸€',
  `idempotency_key` varchar(128) NOT NULL COMMENT 'å‘ä»¶ç®±å¹‚ç­‰é”®ï¼Œç”Ÿäº§ç«¯é˜²é‡å¤å…¥ç®±ï¼ˆåŒä¸€ä¸šåŠ¡äº‹ä»¶ä»…ä¸€æ¡ï¼‰',
  `event_type` varchar(32) NOT NULL COMMENT 'äº‹ä»¶ç±»åž‹ï¼ˆæžšä¸¾ï¼šORDER_PAID å¯¹åº” order.paid / ORDER_CANCELLED å¯¹åº” order.cancelledï¼‰',
  `routing_key` varchar(64) NOT NULL COMMENT 'RabbitMQ è·¯ç”±é”®ï¼šorder.paid / order.cancelled',
  `exchange_name` varchar(64) NOT NULL DEFAULT 'fci.trade' COMMENT 'ç›®æ ‡äº¤æ¢æœº',
  `order_no` varchar(22) NOT NULL COMMENT 'è®¢å•å·ï¼ˆå†—ä½™ï¼Œä¾¿äºŽæ£€ç´¢ä¸Žå¤ç®—ï¼‰',
  `payload` json NOT NULL COMMENT 'TradeEvent äº‹ä»¶ä½“ JSON å¿«ç…§ï¼Œè¡¥å¿é‡å‘æ—¶æŒ‰åŽŸæ–‡å‘é€',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT 'å‘é€çŠ¶æ€ï¼ˆæžšä¸¾ï¼š0-å¾…å‘é€ 1-å·²å‘é€ 2-å‘é€å¤±è´¥å¾…é‡è¯• 3-å·²è¿›æ­»ä¿¡ï¼‰',
  `retry_count` int NOT NULL DEFAULT '0' COMMENT 'å·²é‡è¯•å‘é€æ¬¡æ•°',
  `next_retry_time` datetime DEFAULT NULL COMMENT 'ä¸‹æ¬¡è¡¥å¿é‡å‘æ—¶åˆ»ï¼ˆå®šæ—¶ä»»åŠ¡æ‰«æï¼Œå»ºè®®æŒ‡æ•°é€€é¿ï¼‰',
  `last_error` varchar(500) DEFAULT NULL COMMENT 'æœ€è¿‘ä¸€æ¬¡å‘é€å¤±è´¥åŽŸå› ',
  `sent_time` datetime DEFAULT NULL COMMENT 'å‘é€æˆåŠŸæ—¶é—´',
  `create_time` datetime NOT NULL COMMENT 'åˆ›å»ºæ—¶é—´ï¼ˆéšè®¢å•æœ¬åœ°äº‹åŠ¡å†™å…¥ï¼‰',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'æ›´æ–°æ—¶é—´',
  `is_deleted` tinyint NOT NULL DEFAULT '0' COMMENT 'è½¯åˆ é™¤æ ‡è®°ï¼š0-æ­£å¸¸ 1-å·²åˆ é™¤',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_trade_outbox_event_id` (`event_id`),
  UNIQUE KEY `uk_trade_outbox_idempotency_key` (`idempotency_key`),
  KEY `idx_trade_outbox_status_retry` (`status`,`next_retry_time`),
  KEY `idx_trade_outbox_order` (`order_no`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='交易事件发件箱（OMS 本地事务写，事务提交后发送 MQ，失败定时补偿）';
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
