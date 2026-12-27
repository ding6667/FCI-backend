-- =============================================================================
-- 17_mall_ddl.sql · 顾客端（fci-mall）数据库变更
-- 内容：新表 crm_member_address / omp_mall_sku_meta；stk_batch 增 sugar_degree / pesticide_result
-- 用法：mysql --host=127.0.0.1 --port=3306 --user=root --password=123456 --default-character-set=utf8mb4 < 17_mall_ddl.sql
-- 可重复执行（幂等）
-- =============================================================================

USE fci_retail;

CREATE TABLE IF NOT EXISTS `crm_member_address` (
  `id`             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id`      BIGINT       NOT NULL COMMENT '会员ID（逻辑外键 crm_member.id）',
  `tag`            VARCHAR(10)  NOT NULL DEFAULT '家' COMMENT '标签：家/公司/学校…',
  `receiver_name`  VARCHAR(50)  NOT NULL COMMENT '收货人',
  `receiver_phone` VARCHAR(20)  NOT NULL COMMENT '收货手机号',
  `detail`         VARCHAR(255) NOT NULL COMMENT '详细地址',
  `is_default`     TINYINT      NOT NULL DEFAULT 0 COMMENT '是否默认：0-否 1-是',
  `create_time`    DATETIME     NOT NULL COMMENT '创建时间',
  `update_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted`     TINYINT      NOT NULL DEFAULT 0 COMMENT '软删除：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_member_addr` (`member_id`, `is_deleted`, `is_default`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员收货地址簿（顾客端）';

CREATE TABLE IF NOT EXISTS `omp_mall_sku_meta` (
  `sku_id`      BIGINT       NOT NULL COMMENT 'SKU ID（逻辑外键 art_sku.id）',
  `en_name`     VARCHAR(50)  DEFAULT NULL COMMENT '英文名（详情图副标）',
  `icon_key`    VARCHAR(20)  DEFAULT NULL COMMENT '水果插画键：strawberry/cherry/mango/apple/orange/grape/watermelon/blueberry/cut/durian/pear/tomato/gift',
  `badge_text`  VARCHAR(20)  DEFAULT NULL COMMENT '角标文案：空运 / 礼盒 / 头茬…',
  `badge_type`  VARCHAR(10)  DEFAULT NULL COMMENT '角标类型：member / soft / pickup / expiry',
  `spec_text`   VARCHAR(100) DEFAULT NULL COMMENT '规格展示文案，如「500g/盒 · 头茬」',
  `story`       VARCHAR(255) DEFAULT NULL COMMENT '详情卖点',
  `hero_desc`   VARCHAR(255) DEFAULT NULL COMMENT '头茬 hero 描述',
  `hero_stamp`  VARCHAR(20)  DEFAULT NULL COMMENT '头茬 hero 印章文案（如 12°）',
  `vc_mg`       DECIMAL(6,1) DEFAULT NULL COMMENT '每 100g 维 C 毫克',
  `ai_tag`      VARCHAR(20)  DEFAULT NULL COMMENT '问果标签',
  `ai_why`      VARCHAR(100) DEFAULT NULL COMMENT '问果推荐理由',
  `arrive_time` VARCHAR(10)  DEFAULT NULL COMMENT '今晨到仓时间，如 06:10',
  `season_flag` TINYINT      NOT NULL DEFAULT 0 COMMENT '当季榜：0/1',
  `fresh_flag`  TINYINT      NOT NULL DEFAULT 0 COMMENT '今晨到仓：0/1',
  `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`sku_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='顾客端商品展示元数据（角标/图标/卖点/问果/当季与到仓标记）';

-- stk_batch 增两列（MySQL 不支持 ADD COLUMN IF NOT EXISTS，用 information_schema 判断保证幂等）
SET @c1 := (SELECT COUNT(*) FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = 'fci_retail' AND TABLE_NAME = 'stk_batch' AND COLUMN_NAME = 'sugar_degree');
SET @s1 := IF(@c1 = 0,
  'ALTER TABLE `stk_batch` ADD COLUMN `sugar_degree` DECIMAL(4,1) NULL COMMENT ''检测糖度（°），验收录入，顾客端溯源展示'' AFTER `discount_rate`',
  'SELECT 1');
PREPARE stmt FROM @s1; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @c2 := (SELECT COUNT(*) FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = 'fci_retail' AND TABLE_NAME = 'stk_batch' AND COLUMN_NAME = 'pesticide_result');
SET @s2 := IF(@c2 = 0,
  'ALTER TABLE `stk_batch` ADD COLUMN `pesticide_result` VARCHAR(16) NULL COMMENT ''农残快检结果（合格/不合格），验收录入'' AFTER `sugar_degree`',
  'SELECT 1');
PREPARE stmt FROM @s2; EXECUTE stmt; DEALLOCATE PREPARE stmt;