-- ============================================================================
-- 模块：ART 商品与定价
-- 来源：本机 MySQL 9.3 实例 fci_retail 库实际落库结构（2026-12-25 导出）
-- 统计：12 张表，测试数据 72 行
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
