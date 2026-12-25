-- ============================================================================
-- 模块：OMS 备货交付与售后
-- 来源：本机 MySQL 9.3 实例 fci_retail 库实际落库结构（2026-12-25 导出）
-- 统计：10 张表，测试数据 95 行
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
