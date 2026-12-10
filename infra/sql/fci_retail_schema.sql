-- fci-backend 单库建库脚本（fci_retail）
-- 由 docs/sql/01~09 各域建表语句拼接而成，表结构逐字保留，仅统一为 IF NOT EXISTS 形式，可重复执行。
CREATE DATABASE IF NOT EXISTS fci_retail DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE fci_retail;

-- ═══════════ SYS 员工管理（指导书口径：SYS）═══════════
-- [SYS 员工管理] employee_employee | 员工与账号
--   存储：D2 ｜ 业务规则：BR-07 ｜ 系统用例：UC-SUP-09/10
CREATE TABLE IF NOT EXISTS `employee_employee` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `emp_no` VARCHAR(20) NOT NULL COMMENT '员工编号',
  `emp_name` VARCHAR(50) NOT NULL COMMENT '姓名',
  `phone` VARCHAR(20) NOT NULL COMMENT '手机号',
  `store_id` BIGINT COMMENT '所属门店ID',
  `login_name` VARCHAR(50) NOT NULL COMMENT '登录名',
  `pwd_hash` VARCHAR(128) NOT NULL COMMENT '口令散列（bcrypt，不存明文）',
  `job_title` VARCHAR(50) COMMENT '岗位：店长/值班经理/收银员/仓管/采购',
  `approval_limit` DECIMAL(10,2) DEFAULT 0.00 COMMENT '可自批额度（BR-07 额度制）',
  `health_cert_no` VARCHAR(50) COMMENT '健康证编号（食安从业要求）',
  `health_cert_expire` DATE COMMENT '健康证到期日',
  `id_card` VARCHAR(30) NULL COMMENT '身份证号（脱敏展示）',
  `gender` TINYINT NULL COMMENT '性别（枚举：1-男 2-女）',
  `birth_date` DATE NULL COMMENT '出生日期',
  `emergency_contact` VARCHAR(50) NULL COMMENT '紧急联系人',
  `emergency_phone` VARCHAR(20) NULL COMMENT '紧急联系电话',
  `address` VARCHAR(255) NULL COMMENT '住址',
  `employment_type` TINYINT NOT NULL DEFAULT 1 COMMENT '用工类型（枚举：1-全职 2-兼职 3-小时工）',
  `probation_end` DATE NULL COMMENT '试用期结束日',
  `contract_start` DATE NULL COMMENT '合同起始日',
  `contract_end` DATE NULL COMMENT '合同到期日',
  `leave_date` DATE NULL COMMENT '离职日期',
  `leave_reason` VARCHAR(255) NULL COMMENT '离职原因',
  `supervisor_id` BIGINT NULL COMMENT '直属上级员工ID（逻辑外键）',
  `rehire_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '是否可复职（枚举：0-否 1-是）',
  `last_login_time` DATETIME NULL COMMENT '最近登录时间',
  `entry_date` DATE COMMENT '入职日期',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-离职 1-在职 2-冻结）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_employee_emp_no` (`emp_no`),
  UNIQUE KEY `uk_employee_phone` (`phone`),
  UNIQUE KEY `uk_employee_login_name` (`login_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='员工与账号';

-- [SYS 员工管理] employee_role | 角色
--   系统用例：UC-SUP-09
CREATE TABLE IF NOT EXISTS `employee_role` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `role_code` VARCHAR(50) NOT NULL COMMENT '角色编码',
  `role_name` VARCHAR(50) NOT NULL COMMENT '角色名称',
  `data_scope` VARCHAR(20) NOT NULL DEFAULT 'STORE' COMMENT '数据范围（枚举：ALL-总部 REGION-区域 STORE-本店 SELF-本人）',
  `is_builtin` TINYINT NOT NULL DEFAULT 0 COMMENT '是否内置角色（不可删）',
  `remark` VARCHAR(255) COMMENT '备注',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-停用 1-启用）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_role_code` (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色';

-- [SYS 员工管理] employee_permission | 权限点
--   系统用例：UC-SUP-09
CREATE TABLE IF NOT EXISTS `employee_permission` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `perm_code` VARCHAR(80) NOT NULL COMMENT '权限编码，如 art:price:change',
  `perm_name` VARCHAR(50) NOT NULL COMMENT '权限名称',
  `perm_type` TINYINT NOT NULL DEFAULT 1 COMMENT '类型（枚举：1-菜单 2-按钮 3-接口）',
  `parent_id` BIGINT DEFAULT 0 COMMENT '父权限ID（自关联，0为根）',
  `api_path` VARCHAR(255) COMMENT '受控接口路径',
  `sort_order` INT DEFAULT 0 COMMENT '排序',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_permission_perm_code` (`perm_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='权限点';

-- [SYS 员工管理] employee_employee_role | 员工-角色关联（M:N 中间表）
--   系统用例：UC-SUP-09
CREATE TABLE IF NOT EXISTS `employee_employee_role` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `employee_id` BIGINT NOT NULL COMMENT '员工ID',
  `role_id` BIGINT NOT NULL COMMENT '角色ID',
  `grant_by` BIGINT COMMENT '授权人员工ID',
  `grant_time` DATETIME NOT NULL COMMENT '授权时间',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_employee_role` (`employee_id`, `role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='员工-角色关联（M:N 中间表）';

-- [SYS 员工管理] employee_role_permission | 角色-权限关联（M:N 中间表）
--   系统用例：UC-SUP-09
CREATE TABLE IF NOT EXISTS `employee_role_permission` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `role_id` BIGINT NOT NULL COMMENT '角色ID',
  `perm_id` BIGINT NOT NULL COMMENT '权限ID',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_perm` (`role_id`, `perm_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色-权限关联（M:N 中间表）';

-- [SYS 员工管理] employee_approval_record | 敏感操作审批留痕
--   业务规则：BR-07 BR-14 ｜ 系统用例：UC-ART-011 UC-STK-012 UC-PUR-008
CREATE TABLE IF NOT EXISTS `employee_approval_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `approval_no` VARCHAR(32) NOT NULL COMMENT '审批单号',
  `biz_type` VARCHAR(30) NOT NULL COMMENT '业务类型（枚举：PRICE-改价 WASTE-报损 REFUND-退款 RETURN-退货 WEIGHT-手工改重 TRANSFER-调拨 PURCHASE-采购 EXPIRY-临期折价 INVOICE-开票）',
  `biz_id` BIGINT NOT NULL COMMENT '被审批业务主键',
  `biz_no` VARCHAR(32) COMMENT '被审批业务单据号（冗余便于检索）',
  `apply_emp_id` BIGINT NOT NULL COMMENT '申请人员工ID',
  `apply_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '申请涉及金额',
  `need_level` TINYINT NOT NULL DEFAULT 1 COMMENT '所需审批层级',
  `approver_emp_id` BIGINT COMMENT '审批人员工ID',
  `approve_result` TINYINT NOT NULL DEFAULT 0 COMMENT '审批结果（枚举：0-待审 1-通过 2-驳回 3-撤回）',
  `approve_time` DATETIME COMMENT '审批时间',
  `approve_remark` VARCHAR(255) COMMENT '审批意见（驳回必填）',
  `snapshot_json` JSON COMMENT '申请时业务快照，防止事后被改',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_approval_record_approval_no` (`approval_no`),
  KEY `idx_approval_biz` (`biz_type`, `biz_id`),
  KEY `idx_approval_approver` (`approver_emp_id`, `approve_result`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='敏感操作审批留痕';

-- [SYS 员工管理] employee_operation_log | 操作审计日志
--   系统用例：UC-SUP-10
CREATE TABLE IF NOT EXISTS `employee_operation_log` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `operator_emp_id` BIGINT COMMENT '操作人（顾客侧动作为空）',
  `operator_type` TINYINT NOT NULL DEFAULT 1 COMMENT '操作人类型（枚举：1-员工 2-顾客 3-系统任务 4-第三方平台回调）',
  `module` VARCHAR(30) NOT NULL COMMENT '模块：ART/PUR/STK/STORE/OMP/OMS/CRM/FIN',
  `action` VARCHAR(50) NOT NULL COMMENT '动作，如 PRICE_CHANGE',
  `target_type` VARCHAR(30) COMMENT '对象类型',
  `target_id` BIGINT COMMENT '对象主键',
  `before_json` JSON COMMENT '变更前内容',
  `after_json` JSON COMMENT '变更后内容',
  `client_ip` VARCHAR(50) COMMENT '来源IP',
  `create_time` DATETIME NOT NULL COMMENT '操作时间',
  PRIMARY KEY (`id`),
  KEY `idx_oplog_module_time` (`module`, `create_time`),
  KEY `idx_oplog_target` (`target_type`, `target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作审计日志';

-- ═══════════ ART 商品与定价（指导书口径：PROD）═══════════
-- [ART 商品与定价] art_category | 商品分类（自关联多级）
--   存储：D1 ｜ 数据结构：DS-01 ｜ 业务规则：BR-13 BR-05 ｜ 系统用例：UC-ART-001
CREATE TABLE IF NOT EXISTS `art_category` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `parent_id` BIGINT NOT NULL DEFAULT 0 COMMENT '父分类ID，0为顶级（自关联）',
  `category_name` VARCHAR(100) NOT NULL COMMENT '分类名称',
  `category_code` VARCHAR(20) NOT NULL COMMENT '分类编码，参与 SKU 编码生成',
  `level_no` TINYINT NOT NULL DEFAULT 1 COMMENT '层级，从1开始',
  `path` VARCHAR(255) COMMENT '物化路径，如 /1/12/128/，加速子树查询',
  `near_expiry_days` INT NOT NULL DEFAULT 3 COMMENT '临期预警阈值天数（BR-13 按品类差异化）',
  `storage_type` VARCHAR(20) COMMENT '储存条件（枚举：常温 冷藏 冷冻 避光）',
  `sort_order` INT DEFAULT 0 COMMENT '排序',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-停用 1-启用）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_category_category_code` (`category_code`),
  KEY `idx_category_parent` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品分类（自关联多级）';

-- [ART 商品与定价] art_brand | 商品品牌
--   存储：D1 ｜ 数据结构：DS-01 ｜ 系统用例：UC-ART-001
CREATE TABLE IF NOT EXISTS `art_brand` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `brand_name` VARCHAR(100) NOT NULL COMMENT '品牌名称',
  `logo_url` VARCHAR(255) COMMENT '品牌Logo',
  `supplier_id` BIGINT COMMENT '主供货供应商ID',
  `is_own` TINYINT NOT NULL DEFAULT 0 COMMENT '是否自有品牌（果切/礼盒）',
  `sort_order` INT DEFAULT 0 COMMENT '排序',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-停用 1-启用）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_brand_brand_name` (`brand_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品品牌';

-- [ART 商品与定价] art_product | 商品基本信息（SPU）
--   存储：D1 ｜ 数据结构：DS-01 ｜ 数据项：DI-02 ｜ 业务规则：BR-09 BR-28 ｜ 系统用例：UC-ART-001 UC-ART-009
CREATE TABLE IF NOT EXISTS `art_product` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `category_id` BIGINT NOT NULL COMMENT '分类ID',
  `brand_id` BIGINT NOT NULL DEFAULT 0 COMMENT '品牌ID，0为无品牌（散装农产品）',
  `product_code` VARCHAR(50) NOT NULL COMMENT '商品编码（SKU 父级）',
  `product_name` VARCHAR(200) NOT NULL COMMENT '商品名称',
  `pinyin_code` VARCHAR(50) COMMENT '拼音助记码，收银检索用',
  `origin` VARCHAR(100) COMMENT '产地（智利/广西/云南…），水果核心属性',
  `storage_condition` VARCHAR(50) COMMENT '储存条件：常温/0-4℃冷藏/-18℃冷冻',
  `default_grade` VARCHAR(10) COMMENT '默认等级（枚举：A B C 等外）',
  `is_fresh` TINYINT NOT NULL DEFAULT 1 COMMENT '是否生鲜（决定走批次效期管理）',
  `shelf_life_days` INT COMMENT '标准保质期天数，入库生成批次时的默认值',
  `food_cert_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '食安必填项是否齐备（BR-09）',
  `description` TEXT COMMENT '商品描述',
  `main_image_url` VARCHAR(255) COMMENT '主图',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-草稿 1-在库 2-销售中 3-已下架）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_product_product_code` (`product_code`),
  KEY `idx_product_category` (`category_id`),
  KEY `idx_product_status` (`status`),
  KEY `idx_product_name` (`product_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品基本信息（SPU）';

-- [ART 商品与定价] art_sku | 商品SKU（规格·价格·计量）
--   存储：D1 ｜ 数据结构：DS-01 ｜ 数据项：DI-02 DI-05 DI-07 ｜ 业务规则：BR-02 BR-14 BR-28 ｜ 系统用例：UC-ART-001 UC-ART-003 UC-ART-008
CREATE TABLE IF NOT EXISTS `art_sku` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `product_id` BIGINT NOT NULL COMMENT '商品ID',
  `sku_code` VARCHAR(50) NOT NULL COMMENT 'SKU编码（FRUIT+品类码+规格码）',
  `barcode` VARCHAR(50) COMMENT '商品条码（店内自打码也落此字段）',
  `spec_json` JSON COMMENT '规格JSON，如{"净重":"550ml","包装":"利乐包"}',
  `weigh_type` TINYINT NOT NULL DEFAULT 1 COMMENT '计量方式（枚举：1-散称按重 2-计件）',
  `sale_unit` VARCHAR(10) NOT NULL DEFAULT "500g" COMMENT '计价单位：500g/个/盒/箱',
  `tare_weight` DECIMAL(10,3) DEFAULT 0.000 COMMENT '单件皮重kg（BR-02 净重=毛重-皮重）',
  `pkg_weight` DECIMAL(10,3) COMMENT '整箱毛重kg，采购换算用',
  `grade` VARCHAR(10) COMMENT '等级：A/B/C，定级上架的分级维度（BR-08）',
  `shelf_life_days` INT COMMENT '本SKU保质期天数，覆盖商品默认值',
  `price` DECIMAL(10,2) NOT NULL COMMENT '标准售价（门店标价兜底）',
  `cost_price` DECIMAL(10,2) DEFAULT 0.00 COMMENT '最新成本价（BR-14 成本保护线基准）',
  `member_price` DECIMAL(10,2) COMMENT '会员价，为空则按等级折扣实时计算',
  `safety_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '安全余量（BR-03 可用量扣减项）',
  `stock_threshold` INT DEFAULT 10 COMMENT '库存预警阈值，低于触发补货建议',
  `min_order_qty` DECIMAL(10,3) COMMENT '线上最小购买量',
  `online_flag` TINYINT NOT NULL DEFAULT 1 COMMENT '是否上架线上渠道',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-草稿 1-在库 2-销售中 3-已下架）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sku_sku_code` (`sku_code`),
  UNIQUE KEY `uk_sku_barcode` (`barcode`),
  KEY `idx_sku_product` (`product_id`),
  KEY `idx_sku_online` (`online_flag`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品SKU（规格·价格·计量）';

-- [ART 商品与定价] art_price_plan | 价格方案（标价/会员价/活动价/临期折价）
--   存储：D4 ｜ 数据结构：DS-01 ｜ 数据项：DI-07 DI-11 ｜ 业务规则：BR-04 BR-05 BR-06 BR-07 BR-14 ｜ 系统用例：UC-ART-004 UC-STK-005
CREATE TABLE IF NOT EXISTS `art_price_plan` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `store_id` BIGINT NOT NULL DEFAULT 0 COMMENT '门店ID，0为全部门店',
  `batch_id` BIGINT COMMENT '批次ID，临期折价按批次生效',
  `promo_id` BIGINT COMMENT '关联促销活动',
  `price_type` TINYINT NOT NULL COMMENT '价格类型（枚举：1-门店标价 2-会员价 3-活动价 4-临期折价）',
  `price` DECIMAL(10,2) NOT NULL COMMENT '到手价',
  `discount_rate` DECIMAL(5,4) COMMENT '折扣率，如0.7000表示七折（BR-05 阶梯档）',
  `effect_start` DATETIME NOT NULL COMMENT '生效开始',
  `effect_end` DATETIME NOT NULL COMMENT '生效结束',
  `stackable` TINYINT NOT NULL DEFAULT 0 COMMENT '是否可与券叠加（BR-06）',
  `priority` TINYINT NOT NULL DEFAULT 1 COMMENT '取用优先级，数值小者先',
  `approval_id` BIGINT COMMENT '改价审批单',
  `operator_emp_id` BIGINT NOT NULL COMMENT '维护人',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-停用 1-生效 2-待生效 3-已过期）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_price_lookup` (`sku_id`, `store_id`, `effect_start`, `effect_end`),
  KEY `idx_price_batch` (`batch_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='价格方案（标价/会员价/活动价/临期折价）';

-- [ART 商品与定价] art_promotion | 促销活动
--   存储：D4 ｜ 业务规则：BR-04 BR-06 ｜ 系统用例：UC-CRM-013
CREATE TABLE IF NOT EXISTS `art_promotion` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `promo_no` VARCHAR(32) NOT NULL COMMENT '活动编号',
  `promo_name` VARCHAR(100) NOT NULL COMMENT '活动名称',
  `promo_type` TINYINT NOT NULL COMMENT '活动类型（枚举：1-满减 2-满折 3-第二件半价 4-会员日 5-临期专区）',
  `rule_json` JSON NOT NULL COMMENT '规则明细，如{"满":99,"减":10,"scope":["category:12"]}',
  `stack_rule` VARCHAR(50) COMMENT '叠加互斥声明（BR-06）（枚举：EXCLUSIVE 互斥 / WITH_COUPON 可叠券 / WITH_MEMBER 可叠会员价）',
  `scope_type` TINYINT NOT NULL DEFAULT 1 COMMENT '适用范围（枚举：1-全场 2-分类 3-SKU 4-门店）',
  `scope_json` JSON COMMENT '范围明细ID列表',
  `start_time` DATETIME NOT NULL COMMENT '活动开始',
  `end_time` DATETIME NOT NULL COMMENT '活动结束',
  `budget_amount` DECIMAL(10,2) COMMENT '预算补贴上限',
  `used_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '已补贴金额（回写）',
  `approval_id` BIGINT COMMENT '活动审批单',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-草稿 1-待开始 2-进行中 3-已结束 4-已终止）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_promotion_promo_no` (`promo_no`),
  KEY `idx_promo_time_status` (`status`, `start_time`, `end_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='促销活动';

-- [ART 商品与定价] art_shelf_position | 陈列位（区/架/层/列）
--   存储：D3 ｜ 业务规则：BR-11 ｜ 系统用例：UC-ART-005 UC-STK-003
CREATE TABLE IF NOT EXISTS `art_shelf_position` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `sku_id` BIGINT COMMENT '绑定SKU，空为空位',
  `position_code` VARCHAR(30) NOT NULL COMMENT '陈列位编码，如 A01-2-3',
  `area_code` VARCHAR(20) NOT NULL COMMENT '库区/卖区',
  `shelf_no` VARCHAR(20) NOT NULL COMMENT '货架号',
  `layer_no` INT NOT NULL DEFAULT 1 COMMENT '层号',
  `column_no` INT NOT NULL DEFAULT 1 COMMENT '列号',
  `temp_zone` VARCHAR(20) COMMENT '温区：常温/风幕柜/冷柜',
  `capacity` DECIMAL(10,3) COMMENT '标准陈列量kg',
  `bind_time` DATETIME COMMENT '最近绑定时间',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-停用 1-已绑定 2-空位）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_shelf_position_position_code` (`position_code`),
  KEY `idx_position_store` (`store_id`, `status`),
  KEY `idx_position_sku` (`sku_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='陈列位（区/架/层/列）';

-- ═══════════ PUR 进货与供应商（指导书口径：SCM）═══════════
-- [PUR 进货与供应商] pur_supplier | 供应商档案
--   存储：D2 ｜ 数据项：DI-09 ｜ 业务规则：BR-09 BR-08 ｜ 系统用例：UC-PUR-001 UC-PUR-007
CREATE TABLE IF NOT EXISTS `pur_supplier` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `supplier_code` VARCHAR(20) NOT NULL COMMENT '供应商编码',
  `supplier_name` VARCHAR(100) NOT NULL COMMENT '供应商名称',
  `supplier_type` TINYINT NOT NULL DEFAULT 1 COMMENT '类型（枚举：1-产地合作社 2-一批商 3-二批商 4-品牌直供）',
  `contact_person` VARCHAR(50) COMMENT '联系人',
  `contact_phone` VARCHAR(20) COMMENT '联系电话',
  `tax_no` VARCHAR(30) COMMENT '纳税人识别号',
  `main_origin` VARCHAR(100) COMMENT '主营产地',
  `credit_days` INT NOT NULL DEFAULT 0 COMMENT '账期天数（D2 资质与结算口径）',
  `quote_discount` DECIMAL(5,4) COMMENT '报价折扣率',
  `qualification_expire_date` DATE COMMENT '主体资质到期日（BR-09 兜底校验）',
  `cooperation_score` DECIMAL(5,2) COMMENT '合作评分：到货及时率/合格率加权',
  `coop_status` TINYINT NOT NULL DEFAULT 1 COMMENT '合作状态（枚举：0-暂停 1-合作中 2-黑名单）',
  `audit_status` TINYINT NOT NULL DEFAULT 0 COMMENT '审核状态（枚举：0-待审 1-通过 2-驳回）',
  `remark` VARCHAR(255) COMMENT '备注',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_supplier_supplier_code` (`supplier_code`),
  KEY `idx_supplier_status` (`coop_status`, `audit_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='供应商档案';

-- [PUR 进货与供应商] pur_supplier_certificate | 供应商证照与索证记录
--   业务规则：BR-09 ｜ 系统用例：UC-PUR-007
CREATE TABLE IF NOT EXISTS `pur_supplier_certificate` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `supplier_id` BIGINT NOT NULL COMMENT '供应商ID',
  `cert_type` VARCHAR(30) NOT NULL COMMENT '证照类型（枚举：BUSINESS_LICENSE 营业执照 / FOOD_LICENSE 食品经营许可 / QUARANTINE 检验检疫证明 / NUCLEAR 核酸检测 / IMPORT 报关单 / ORIGIN 产地证明）',
  `cert_no` VARCHAR(80) NOT NULL COMMENT '证照编号',
  `issue_org` VARCHAR(100) COMMENT '签发机构',
  `valid_from` DATE COMMENT '生效日',
  `valid_to` DATE NOT NULL COMMENT '到期日',
  `file_url` VARCHAR(255) NOT NULL COMMENT '扫描件地址',
  `verify_status` TINYINT NOT NULL DEFAULT 0 COMMENT '校验状态（枚举：0-待验 1-有效 2-过期 3-缺失）',
  `warn_days` INT NOT NULL DEFAULT 30 COMMENT '到期前预警天数',
  `last_check_date` DATE COMMENT '最近核查日期',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_cert_supplier_type` (`supplier_id`, `cert_type`),
  KEY `idx_cert_valid_to` (`valid_to`, `verify_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='供应商证照与索证记录';

-- [PUR 进货与供应商] pur_purchase_order | 采购订单
--   存储：D2 ｜ 数据结构：DS-06 ｜ 数据项：DI-09 ｜ 业务规则：BR-07 BR-08 BR-12 ｜ 系统用例：UC-PUR-003 UC-PUR-008
CREATE TABLE IF NOT EXISTS `pur_purchase_order` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `po_no` VARCHAR(32) NOT NULL COMMENT '采购单号',
  `supplier_id` BIGINT NOT NULL COMMENT '供应商ID',
  `store_id` BIGINT NOT NULL COMMENT '收货门店/仓ID',
  `order_type` TINYINT NOT NULL DEFAULT 1 COMMENT '采购类型（枚举：1-中心仓集采 2-门店直采 3-临期补采 4-果切转制领料）',
  `suggest_source` VARCHAR(50) COMMENT '补货建议依据：安全库存/季节销量/缺货回补',
  `expect_arrive_date` DATE NOT NULL COMMENT '要求到货日期',
  `arrive_window` VARCHAR(30) COMMENT '到货时间窗，如 05:00-07:00',
  `total_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '含税总额',
  `tax_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '税额',
  `freight_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '运费',
  `arrived_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '已到货金额（回写）',
  `credit_days` INT COMMENT '本单账期，快照自供应商',
  `approval_id` BIGINT COMMENT '超额审批单（BR-07/BR-08）',
  `creator_emp_id` BIGINT NOT NULL COMMENT '创建人',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-草稿 1-待审批 2-已下达 3-部分到货 4-已完成 5-已关闭 6-已作废）',
  `cancel_reason` VARCHAR(255) COMMENT '关闭/作废原因',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_purchase_order_po_no` (`po_no`),
  KEY `idx_po_supplier` (`supplier_id`, `status`),
  KEY `idx_po_store_date` (`store_id`, `expect_arrive_date`),
  KEY `idx_po_status_time` (`status`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购订单';

-- [PUR 进货与供应商] pur_purchase_order_item | 采购订单明细
--   存储：D2 ｜ 数据结构：DS-06 ｜ 业务规则：BR-08 ｜ 系统用例：UC-PUR-003
CREATE TABLE IF NOT EXISTS `pur_purchase_order_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `po_id` BIGINT NOT NULL COMMENT '采购单ID',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `grade_required` VARCHAR(10) COMMENT '要求等级：A/B/C',
  `purchase_qty` DECIMAL(10,3) NOT NULL COMMENT '采购数量kg/件',
  `tax_price` DECIMAL(10,2) NOT NULL COMMENT '含税单价',
  `no_tax_price` DECIMAL(10,2) COMMENT '不含税单价',
  `amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '行金额',
  `arrived_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '已到货量（验收回写）',
  `rejected_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '拒收量',
  `last_arrive_time` DATETIME COMMENT '最近到货时间',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_po_item` (`po_id`, `sku_id`, `grade_required`),
  KEY `idx_poi_sku` (`sku_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购订单明细';

-- [PUR 进货与供应商] pur_goods_receipt | 到货验收单
--   存储：D2 D3 ｜ 数据结构：DS-06 ｜ 数据项：DI-05 DI-06 ｜ 业务规则：BR-02 BR-08 BR-09 BR-12 ｜ 系统用例：UC-PUR-005
CREATE TABLE IF NOT EXISTS `pur_goods_receipt` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `receipt_no` VARCHAR(32) NOT NULL COMMENT '验收单号',
  `po_id` BIGINT COMMENT '关联采购单，无单收货为空',
  `store_id` BIGINT NOT NULL COMMENT '收货门店/仓',
  `supplier_id` BIGINT NOT NULL COMMENT '供应商',
  `arrive_time` DATETIME NOT NULL COMMENT '到货时间',
  `vehicle_no` VARCHAR(20) COMMENT '车牌号，冷链追溯',
  `cold_chain_temp` DECIMAL(5,2) COMMENT '到货实测温度℃（冷链果品）',
  `total_gross_weight` DECIMAL(10,3) COMMENT '总毛重kg',
  `total_tare_weight` DECIMAL(10,3) COMMENT '总皮重kg（BR-02）',
  `total_net_weight` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '总净重kg',
  `total_amount` DECIMAL(10,2) COMMENT '验收合格金额',
  `cert_check_status` TINYINT NOT NULL DEFAULT 0 COMMENT '索证校验结果（BR-09）（枚举：0-未校验 1-齐全 2-缺失）',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-待验收 1-合格入库 2-部分拒收 3-整批拒收）',
  `reject_reason` VARCHAR(255) COMMENT '拒收原因',
  `operator_emp_id` BIGINT NOT NULL COMMENT '验收人',
  `approver_emp_id` BIGINT COMMENT '超标扣重审批人（BR-07）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_goods_receipt_receipt_no` (`receipt_no`),
  KEY `idx_receipt_po` (`po_id`),
  KEY `idx_receipt_store_time` (`store_id`, `arrive_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='到货验收单';

-- [PUR 进货与供应商] pur_receipt_item | 验收定级明细
--   存储：D3 ｜ 数据项：DI-05 DI-06 DI-12 ｜ 业务规则：BR-02 BR-08 BR-12 ｜ 系统用例：UC-PUR-005
CREATE TABLE IF NOT EXISTS `pur_receipt_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `receipt_id` BIGINT NOT NULL COMMENT '验收单ID',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `grade` VARCHAR(10) NOT NULL COMMENT '实测定级（BR-08）（枚举：A B C 等外）',
  `gross_weight` DECIMAL(10,3) NOT NULL COMMENT '毛重kg',
  `tare_weight` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '皮重kg',
  `net_weight` DECIMAL(10,3) NOT NULL COMMENT '净重kg＝毛-皮（BR-02）',
  `deduction_weight` DECIMAL(10,3) DEFAULT 0.000 COMMENT '扣重kg（水分/破损/超标）',
  `qualified_ratio` DECIMAL(5,4) COMMENT '合格率，如0.9200',
  `unit_price` DECIMAL(10,2) COMMENT '实结单价（扣重后）',
  `amount` DECIMAL(10,2) COMMENT '实结金额',
  `batch_id` BIGINT COMMENT '验收生成的批次',
  `reject_weight` DECIMAL(10,3) DEFAULT 0.000 COMMENT '拒收量kg',
  `issue_type` VARCHAR(30) COMMENT '问题类型：腐烂/冻伤/规格不符/农残超标',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_ri_receipt` (`receipt_id`),
  KEY `idx_ri_sku_grade` (`sku_id`, `grade`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='验收定级明细';

-- ═══════════ STK 储鲜与损耗管控（指导书口径：INV）═══════════
-- [STK 储鲜与损耗管控] stk_batch | 库存批次（效期与追溯主键）
--   存储：D3 ｜ 数据结构：DS-02 ｜ 数据项：DI-03 DI-04 DI-06 DI-12 ｜ 业务规则：BR-05 BR-11 BR-12 BR-13 BR-14 ｜ 系统用例：UC-STK-001 UC-STK-004 UC-STK-005
CREATE TABLE IF NOT EXISTS `stk_batch` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `batch_no` VARCHAR(18) NOT NULL COMMENT '批次号＝SKU+入库日期+供应商码+序号',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `store_id` BIGINT NOT NULL COMMENT '所在门店/仓',
  `shelf_position_id` BIGINT COMMENT '当前陈列位',
  `receipt_id` BIGINT COMMENT '来源验收单',
  `po_id` BIGINT COMMENT '来源采购单（追溯用）',
  `supplier_id` BIGINT NOT NULL COMMENT '供应商（BR-12 批次绑定）',
  `grade` VARCHAR(10) COMMENT '等级快照',
  `in_qty` DECIMAL(10,3) NOT NULL COMMENT '入库量',
  `available_qty` DECIMAL(10,3) NOT NULL COMMENT '可售量',
  `locked_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '锁定量',
  `sold_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '已售量（累计）',
  `waste_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '损耗量',
  `production_date` DATE COMMENT '生产日期/采摘日期',
  `expire_date` DATE NOT NULL COMMENT '到期日',
  `remaining_days` INT NOT NULL DEFAULT 0 COMMENT '剩余效期天数（DI-04，日终刷新）',
  `near_expiry_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '是否已触发临期（BR-13）',
  `discount_rate` DECIMAL(5,4) COMMENT '当前折价率（BR-05 阶梯档）',
  `cost_price` DECIMAL(10,2) COMMENT '批次成本，毛利与赔付计算依据',
  `check_time` DATETIME COMMENT '最近盘点时间',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-在库 1-临期 2-折价中 3-停售 4-已清 5-已报损）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_batch_batch_no` (`batch_no`),
  KEY `idx_batch_pick` (`sku_id`, `store_id`, `remaining_days`),
  KEY `idx_batch_expiry` (`status`, `expire_date`),
  KEY `idx_batch_supplier` (`supplier_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存批次（效期与追溯主键）';

-- [STK 储鲜与损耗管控] stk_inventory | 库存汇总（SKU×门店）
--   存储：D3 ｜ 数据结构：DS-02 ｜ 数据项：DI-06 ｜ 业务规则：BR-03 BR-10 BR-18 ｜ 系统用例：UC-STK-002 UC-STK-014
CREATE TABLE IF NOT EXISTS `stk_inventory` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `warehouse_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '后仓库存（未上架）',
  `shelf_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '在架库存（可销售）',
  `frozen_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '冻结库存（已锁定待发货）',
  `available_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '可用库存〔计算字段：shelf_qty - frozen_qty〕',
  `in_transit_qty` DECIMAL(10,3) DEFAULT 0.000 COMMENT '在途量（调拨未入库）',
  `safety_qty` DECIMAL(10,3) DEFAULT 0.000 COMMENT '安全余量快照（BR-03）',
  `warn_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '是否低于补货阈值',
  `last_check_time` DATETIME COMMENT '最近盘点时间',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号，防超卖',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_inventory_sku_store` (`sku_id`, `store_id`),
  KEY `idx_inventory_store` (`store_id`, `warn_flag`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存汇总（SKU×门店）';

-- [STK 储鲜与损耗管控] stk_inventory_lock | 库存锁定与释放记录
--   存储：D3 ｜ 数据项：DI-06 ｜ 业务规则：BR-03 BR-11 BR-16 ｜ 系统用例：UC-OMS-002
CREATE TABLE IF NOT EXISTS `stk_inventory_lock` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `lock_no` VARCHAR(32) NOT NULL COMMENT '锁定流水号',
  `order_id` BIGINT NOT NULL COMMENT '订单ID（逻辑外键，高写入表不建物理约束）',
  `order_no` VARCHAR(22) NOT NULL COMMENT '订单号冗余，便于对账',
  `batch_id` BIGINT NOT NULL COMMENT '锁定批次',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `lock_qty` DECIMAL(10,3) NOT NULL COMMENT '锁定量',
  `released_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '已释放量',
  `deducted_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '已扣减量',
  `lock_time` DATETIME NOT NULL COMMENT '锁定时间',
  `release_time` DATETIME NOT NULL COMMENT '计划释放时间（T+10min，BR-16）',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-锁定中 1-已扣减 2-已释放 3-部分扣减）',
  `release_reason` VARCHAR(50) COMMENT '释放原因（枚举：超时未支付 顾客取消 缺货关闭）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_inventory_lock_lock_no` (`lock_no`),
  KEY `idx_lock_order` (`order_id`),
  KEY `idx_lock_timeout` (`status`, `release_time`),
  KEY `idx_lock_batch` (`batch_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存锁定与释放记录';

-- [STK 储鲜与损耗管控] stk_inventory_log | 库存变动流水（审计与BI数据源）
--   存储：D3 ｜ 数据项：DI-06 DI-12 ｜ 业务规则：BR-12 ｜ 系统用例：UC-STK-016
CREATE TABLE IF NOT EXISTS `stk_inventory_log` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `batch_id` BIGINT COMMENT '批次ID，散称/批次变动必填',
  `change_type` TINYINT NOT NULL COMMENT '变动类型（枚举：1-采购入库 2-销售扣减 3-锁定 4-释放 5-调拨入 6-调拨出 7-报损 8-转制果切 9-盘盈 10-盘亏 11-退货回库）',
  `before_qty` DECIMAL(10,3) NOT NULL COMMENT '变动前数量',
  `change_qty` DECIMAL(10,3) NOT NULL COMMENT '变动数量（带符号）',
  `after_qty` DECIMAL(10,3) NOT NULL COMMENT '变动后数量',
  `ref_type` VARCHAR(20) COMMENT '来源单据类型：ORDER/TRANSFER/RECEIPT/WASTE/STOCKTAKE',
  `ref_no` VARCHAR(32) COMMENT '来源单据号',
  `operator_emp_id` BIGINT COMMENT '操作人，系统任务为空',
  `remark` VARCHAR(255) COMMENT '备注',
  `create_time` DATETIME NOT NULL COMMENT '发生时间',
  PRIMARY KEY (`id`),
  KEY `idx_log_sku_time` (`sku_id`, `create_time`),
  KEY `idx_log_ref` (`ref_type`, `ref_no`),
  KEY `idx_log_store_time` (`store_id`, `change_type`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存变动流水（审计与BI数据源）';

-- [STK 储鲜与损耗管控] stk_transfer_order | 库存调拨单
--   存储：D3 ｜ 业务规则：BR-07 BR-10 BR-11 BR-12 ｜ 系统用例：UC-STK-008 UC-STK-013
CREATE TABLE IF NOT EXISTS `stk_transfer_order` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `transfer_no` VARCHAR(32) NOT NULL COMMENT '调拨单号',
  `from_store_id` BIGINT NOT NULL COMMENT '调出门店',
  `to_store_id` BIGINT NOT NULL COMMENT '调入门店',
  `transfer_type` TINYINT NOT NULL DEFAULT 1 COMMENT '类型（枚举：1-店间调拨 2-仓到店 3-退仓 4-果切转制领用）',
  `apply_reason` VARCHAR(255) COMMENT '申请原因：缺货/临期消化/陈列调整',
  `apply_emp_id` BIGINT NOT NULL COMMENT '申请人',
  `approval_id` BIGINT COMMENT '审批单（BR-07 额度制）',
  `total_apply_qty` DECIMAL(10,3) DEFAULT 0.000 COMMENT '申请总量',
  `total_out_qty` DECIMAL(10,3) DEFAULT 0.000 COMMENT '实发量',
  `total_in_qty` DECIMAL(10,3) DEFAULT 0.000 COMMENT '实收量',
  `diff_qty` DECIMAL(10,3) DEFAULT 0.000 COMMENT '差异量（运损短少）',
  `carrier` VARCHAR(50) COMMENT '承运方式/自提',
  `out_time` DATETIME COMMENT '出库时间',
  `in_time` DATETIME COMMENT '入库时间',
  `deadline` DATETIME COMMENT '效期约束：调入后须在到期前售完',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-草稿 1-审批中 2-待出库 3-在途 4-已入库 5-差异处理中 6-已关闭 7-已驳回）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_transfer_order_transfer_no` (`transfer_no`),
  KEY `idx_transfer_from` (`from_store_id`, `status`),
  KEY `idx_transfer_to` (`to_store_id`, `status`),
  KEY `idx_transfer_status` (`status`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存调拨单';

-- [STK 储鲜与损耗管控] stk_transfer_item | 调拨明细（按批次）
--   存储：D3 ｜ 数据项：DI-06 ｜ 业务规则：BR-11 BR-12 ｜ 系统用例：UC-STK-008
CREATE TABLE IF NOT EXISTS `stk_transfer_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `transfer_id` BIGINT NOT NULL COMMENT '调拨单ID',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `batch_id` BIGINT NOT NULL COMMENT '批次ID，调拨以批次为最小单位',
  `apply_qty` DECIMAL(10,3) NOT NULL COMMENT '申请量',
  `out_qty` DECIMAL(10,3) DEFAULT 0.000 COMMENT '实发量',
  `in_qty` DECIMAL(10,3) DEFAULT 0.000 COMMENT '实收量',
  `diff_qty` DECIMAL(10,3) DEFAULT 0.000 COMMENT '差异量',
  `cost_price` DECIMAL(10,2) COMMENT '批次成本，决定调拨结算价',
  `diff_reason` VARCHAR(255) COMMENT '差异原因：运损/失水/短装',
  `handle_type` TINYINT COMMENT '差异处置（枚举：1-报损 2-向承运索赔 3-调整入库 4-追查）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_transfer_batch` (`transfer_id`, `batch_id`),
  KEY `idx_ti_sku` (`sku_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='调拨明细（按批次）';

-- [STK 储鲜与损耗管控] stk_stocktake | 盘点单
--   存储：D3 ｜ 业务规则：BR-07 ｜ 系统用例：UC-STK-006
CREATE TABLE IF NOT EXISTS `stk_stocktake` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `stocktake_no` VARCHAR(32) NOT NULL COMMENT '盘点单号',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `stocktake_type` TINYINT NOT NULL DEFAULT 1 COMMENT '类型（枚举：1-全盘 2-循环盘 3-临期抽盘 4-交接班盘）',
  `scope_json` JSON COMMENT '盘点范围：分类/SKU/库区清单',
  `plan_date` DATE NOT NULL COMMENT '计划盘点日期',
  `start_time` DATETIME COMMENT '开始时间',
  `end_time` DATETIME COMMENT '结束时间',
  `diff_count` INT DEFAULT 0 COMMENT '差异行数',
  `diff_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '差异金额',
  `operator_emp_id` BIGINT NOT NULL COMMENT '盘点人',
  `checker_emp_id` BIGINT COMMENT '复盘/监盘人',
  `approval_id` BIGINT COMMENT '差异调整审批（BR-07）',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-待盘 1-盘点中 2-差异待审 3-已完成 4-已作废）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_stocktake_stocktake_no` (`stocktake_no`),
  KEY `idx_stocktake_store` (`store_id`, `plan_date`),
  KEY `idx_stocktake_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='盘点单';

-- [STK 储鲜与损耗管控] stk_stocktake_item | 盘点明细
--   存储：D3 ｜ 数据项：DI-06 DI-12 ｜ 业务规则：BR-12 ｜ 系统用例：UC-STK-006
CREATE TABLE IF NOT EXISTS `stk_stocktake_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `stocktake_id` BIGINT NOT NULL COMMENT '盘点单ID',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `batch_id` BIGINT NOT NULL COMMENT '批次ID',
  `shelf_position_id` BIGINT COMMENT '陈列位',
  `book_qty` DECIMAL(10,3) NOT NULL COMMENT '账面数量',
  `real_qty` DECIMAL(10,3) NOT NULL COMMENT '实盘数量',
  `diff_qty` DECIMAL(10,3) NOT NULL COMMENT '差异＝实盘-账面',
  `unit_cost` DECIMAL(10,2) COMMENT '单位成本',
  `diff_amount` DECIMAL(10,2) COMMENT '差异金额',
  `reason` VARCHAR(255) COMMENT '差异原因：失水/偷盗/漏扫/错绑陈列位',
  `handle_type` TINYINT COMMENT '处置（枚举：1-盘盈调整 2-盘亏调整 3-转报损 4-追查中）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_stocktake_batch` (`stocktake_id`, `batch_id`),
  KEY `idx_stki_sku` (`sku_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='盘点明细';

-- [STK 储鲜与损耗管控] stk_waste_record | 报损与转制果切记录
--   存储：D3 ｜ 数据项：DI-12 ｜ 业务规则：BR-05 BR-07 BR-12 BR-14 ｜ 系统用例：UC-STK-007 UC-STK-012
CREATE TABLE IF NOT EXISTS `stk_waste_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `waste_no` VARCHAR(32) NOT NULL COMMENT '报损/转制单号',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `sku_id` BIGINT NOT NULL COMMENT '原SKU',
  `batch_id` BIGINT NOT NULL COMMENT '批次ID',
  `target_sku_id` BIGINT COMMENT '转制产出的果切SKU（转制时必填）',
  `waste_type` TINYINT NOT NULL COMMENT '类型（枚举：1-报损 2-折价转制果切 3-过期下架 4-运损 5-盘点损失 6-试吃）',
  `waste_qty` DECIMAL(10,3) NOT NULL COMMENT '损耗数量',
  `net_weight` DECIMAL(10,3) COMMENT '损耗净重kg',
  `unit_cost` DECIMAL(10,2) COMMENT '批次成本',
  `waste_amount` DECIMAL(10,2) NOT NULL COMMENT '损耗金额（进入BI损耗率分子）',
  `reason_code` VARCHAR(30) COMMENT '原因码：ROT/CRUSH/EXPIRED/MISMATCH',
  `evidence_url` VARCHAR(255) COMMENT '照片凭证（超额报损必须留证）',
  `approval_id` BIGINT NOT NULL COMMENT '审批单（BR-07/BR-14）',
  `operator_emp_id` BIGINT NOT NULL COMMENT '经办人',
  `occur_time` DATETIME NOT NULL COMMENT '发生时间',
  `handle_status` TINYINT NOT NULL DEFAULT 0 COMMENT '处置状态（枚举：0-待处理 1-已下账 2-已转制 3-已索赔）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_waste_record_waste_no` (`waste_no`),
  KEY `idx_waste_store_time` (`store_id`, `occur_time`),
  KEY `idx_waste_batch` (`batch_id`),
  KEY `idx_waste_type` (`waste_type`, `waste_amount`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='报损与转制果切记录';

-- ═══════════ STORE 门店运营与收银（指导书口径：STORE）═══════════
-- ★ 权威源声明：本文件中的 `store_store` 是门店档案的唯一权威源，落库于 `fci-store` 库；
--   `fci_employee` 库不再建 store_store 表，其 `employee_employee.store_id` 仅是指向本表的逻辑外键（不建外键约束）。
-- [STORE 门店运营与收银] store_store | 门店档案
--   存储：D5 ｜ 业务规则：BR-15 ｜ 系统用例：UC-STORE-001 UC-SUP-08
CREATE TABLE IF NOT EXISTS `store_store` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_code` VARCHAR(50) NOT NULL COMMENT '门店编码',
  `store_name` VARCHAR(100) NOT NULL COMMENT '门店名称',
  `region` VARCHAR(50) NOT NULL COMMENT '所属区域，BI 下钻维度',
  `address` VARCHAR(255) NOT NULL COMMENT '地址',
  `longitude` DECIMAL(10,6) COMMENT '经度，配送范围计算用',
  `latitude` DECIMAL(10,6) COMMENT '纬度',
  `contact_phone` VARCHAR(20) COMMENT '联系电话',
  `store_type` TINYINT NOT NULL DEFAULT 1 COMMENT '类型（枚举：1-直营 2-加盟 3-前置仓）',
  `area_m2` DECIMAL(10,2) COMMENT '营业面积㎡',
  `business_hours` VARCHAR(50) COMMENT '营业时段，如 07:30-22:00',
  `open_date` DATE COMMENT '开业日期',
  `manager_emp_id` BIGINT COMMENT '店长员工ID（逻辑外键，避免与 employee_employee.store_id 互指成环）',
  `supports_delivery` TINYINT NOT NULL DEFAULT 1 COMMENT '是否支持配送',
  `supports_pickup` TINYINT NOT NULL DEFAULT 1 COMMENT '是否支持自提',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-停业 1-营业 2-筹备中）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_store_store_code` (`store_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='门店档案';

-- [STORE 门店运营与收银] store_store_license | 门店证照
--   业务规则：BR-09 ｜ 系统用例：UC-STORE-007 ｜ ★本次补入（实验一遗留缺口）
CREATE TABLE IF NOT EXISTS `store_store_license` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `license_type` VARCHAR(30) NOT NULL COMMENT '证照类型（枚举：BUSINESS 营业执照 / FOOD 食品经营许可证 / METER 计量器具检定证书 / FIRE 消防验收 / HEALTH 从业人员健康证汇总）',
  `license_no` VARCHAR(80) NOT NULL COMMENT '证照编号',
  `issue_org` VARCHAR(100) COMMENT '发证机关',
  `valid_from` DATE COMMENT '生效日',
  `valid_to` DATE NOT NULL COMMENT '到期日',
  `file_url` VARCHAR(255) NOT NULL COMMENT '扫描件地址',
  `verify_status` TINYINT NOT NULL DEFAULT 1 COMMENT '校验状态（枚举：0-待验 1-有效 2-过期 3-缺失）',
  `last_check_date` DATE COMMENT '门店最近自查日期',
  `regulator_check_date` DATE COMMENT '监管部门最近检查日期',
  `warn_days` INT NOT NULL DEFAULT 60 COMMENT '到期预警天数',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_license_store` (`store_id`, `license_type`),
  KEY `idx_license_expire` (`valid_to`, `verify_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='门店证照';

-- [STORE 门店运营与收银] store_food_safety_ledger | 食安台账
--   业务规则：BR-09 BR-12 ｜ 系统用例：UC-STORE-007 ｜ ★本次补入（实验一遗留缺口）
CREATE TABLE IF NOT EXISTS `store_food_safety_ledger` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `ledger_type` VARCHAR(30) NOT NULL COMMENT '台账类型（枚举：INBOUND 进货查验 / MORNING 每日晨检 / TEMP 温控记录 / DISINFECT 消毒记录 / UNQUALIFIED 不合格品处置 / RETURN 退货销毁）',
  `biz_date` DATE NOT NULL COMMENT '业务日期',
  `sku_id` BIGINT COMMENT '涉及SKU',
  `batch_id` BIGINT COMMENT '涉及批次（逻辑外键）',
  `record_json` JSON COMMENT '台账内容：温度曲线/人员/处置方式等',
  `operator_emp_id` BIGINT NOT NULL COMMENT '记录人',
  `checker_emp_id` BIGINT COMMENT '复核人',
  `check_result` TINYINT COMMENT '监管核查结论（枚举：1-通过 2-限期整改 3-不合格）',
  `attachment_url` VARCHAR(255) COMMENT '凭证附件',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_ledger_store_date` (`store_id`, `biz_date`, `ledger_type`),
  KEY `idx_ledger_batch` (`batch_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='食安台账';

-- [STORE 门店运营与收银] store_counter | 收银台与设备
--   系统用例：UC-STORE-001 ｜ ★本次补入（实验一遗留缺口）
CREATE TABLE IF NOT EXISTS `store_counter` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `counter_code` VARCHAR(10) NOT NULL COMMENT '收银台编号，如 A01',
  `counter_name` VARCHAR(50) COMMENT '收银台名称',
  `counter_type` TINYINT NOT NULL DEFAULT 1 COMMENT '类型（枚举：1-人工 2-自助 3-移动POS）',
  `device_no` VARCHAR(50) COMMENT 'POS 终端号',
  `scale_no` VARCHAR(50) COMMENT '电子秤编号（计量检定关联）',
  `printer_no` VARCHAR(50) COMMENT '小票打印机编号',
  `offline_capable` TINYINT NOT NULL DEFAULT 0 COMMENT '是否支持离线收银',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-停用 1-可用 2-故障）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_counter_counter_code` (`counter_code`),
  KEY `idx_counter_store` (`store_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收银台与设备';

-- [STORE 门店运营与收银] store_counter_shift | 收银台班次岗位表（BCNF 分解表1）
--   业务规则：BR-07 ｜ 系统用例：UC-STORE-008 ｜ ★本次补入（实验一遗留缺口）
CREATE TABLE IF NOT EXISTS `store_counter_shift` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `counter_id` BIGINT NOT NULL COMMENT '收银台ID',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `shift_date` DATE NOT NULL COMMENT '班次日期',
  `shift_time` VARCHAR(10) NOT NULL COMMENT '班次时段（枚举：早班 中班 晚班）',
  `cashier_emp_id` BIGINT NOT NULL COMMENT '本班次唯一负责人',
  `scheduled_by` BIGINT NOT NULL COMMENT '排班人',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-排定 1-出勤 2-换班 3-缺勤）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_counter_shift` (`counter_id`, `shift_date`, `shift_time`),
  KEY `idx_shift_store_date` (`store_id`, `shift_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收银台班次岗位表（BCNF 分解表1）';

-- [STORE 门店运营与收银] store_cashier_shift_detail | 收银员排班明细表（BCNF 分解表2）
--   系统用例：UC-STORE-008 ｜ ★本次补入（实验一遗留缺口）
CREATE TABLE IF NOT EXISTS `store_cashier_shift_detail` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `cashier_emp_id` BIGINT NOT NULL COMMENT '收银员',
  `counter_id` BIGINT NOT NULL COMMENT '收银台ID',
  `shift_date` DATE NOT NULL COMMENT '班次日期',
  `shift_time` VARCHAR(10) NOT NULL COMMENT '班次时段（枚举：早班 中班 晚班）',
  `shift_start` DATETIME COMMENT '实际上岗时间',
  `shift_end` DATETIME COMMENT '实际离岗时间',
  `start_cash` DECIMAL(10,2) DEFAULT 0.00 COMMENT '开班钱箱备用金',
  `remark` VARCHAR(255) COMMENT '备注：顶班/换班说明',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cashier_shift` (`cashier_emp_id`, `counter_id`, `shift_date`, `shift_time`),
  KEY `idx_csd_emp` (`cashier_emp_id`, `shift_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收银员排班明细表（BCNF 分解表2）';

-- [STORE 门店运营与收银] store_shift_handover | 交接班记录
--   业务规则：BR-01 BR-07 ｜ 系统用例：UC-STORE-008 ｜ ★本次补入（实验一遗留缺口）
CREATE TABLE IF NOT EXISTS `store_shift_handover` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `counter_id` BIGINT NOT NULL COMMENT '收银台',
  `shift_date` DATE NOT NULL COMMENT '班次日期',
  `shift_time` VARCHAR(10) NOT NULL COMMENT '班次时段',
  `from_emp_id` BIGINT NOT NULL COMMENT '交班人',
  `to_emp_id` BIGINT NOT NULL COMMENT '接班人',
  `handover_cash` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '交接时钱箱现金',
  `sale_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '本班销售额',
  `cash_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '本班现金收款',
  `diff_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '本班长短款差异',
  `ticket_no_list` VARCHAR(255) COMMENT '未完结小票/退货单号',
  `checker_emp_id` BIGINT COMMENT '监交人（值班经理）',
  `sign_time` DATETIME COMMENT '双方签字时间',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-待交接 1-已交接 2-差异待核）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_handover` (`counter_id`, `shift_date`, `shift_time`),
  KEY `idx_handover_store` (`store_id`, `shift_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='交接班记录';

-- [STORE 门店运营与收银] store_weighing_record | 称重与复秤记录
--   存储：D5 ｜ 数据项：DI-05 DI-07 DI-08 ｜ 业务规则：BR-01 BR-02 BR-07 BR-19 BR-24 ｜ 系统用例：UC-STORE-001 UC-OMS-005 ｜ ★本次补入（实验一遗留缺口）
CREATE TABLE IF NOT EXISTS `store_weighing_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `weigh_no` VARCHAR(32) NOT NULL COMMENT '称重流水号',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `counter_id` BIGINT COMMENT '收银台',
  `order_id` BIGINT COMMENT '关联订单（逻辑外键）',
  `order_item_id` BIGINT COMMENT '关联订单行（逻辑外键）',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `batch_id` BIGINT COMMENT '批次（果切/预包装可空）',
  `weigh_source` TINYINT NOT NULL DEFAULT 1 COMMENT '称重来源（枚举：1-店内电子秤 2-拣货复秤 3-顾客争议复秤 4-手工改重）',
  `gross_weight` DECIMAL(10,3) NOT NULL COMMENT '毛重kg（DI-05）',
  `tare_weight` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '皮重kg',
  `net_weight` DECIMAL(10,3) NOT NULL COMMENT '净重kg＝毛-皮（BR-02）',
  `unit_price` DECIMAL(10,2) NOT NULL COMMENT '计价单价 元/500g（DI-07）',
  `calc_amount` DECIMAL(10,2) NOT NULL COMMENT '计价金额（BR-01 舍入后）',
  `diff_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '补差金额（BR-19）',
  `diff_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '是否超出补差阈值需顾客确认',
  `scale_no` VARCHAR(50) COMMENT '设备号，计量检定追溯',
  `operator_emp_id` BIGINT NOT NULL COMMENT '操作员',
  `approval_id` BIGINT COMMENT '手工改重审批（BR-07）',
  `create_time` DATETIME NOT NULL COMMENT '称重时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_weighing_record_weigh_no` (`weigh_no`),
  KEY `idx_weigh_order` (`order_id`),
  KEY `idx_weigh_sku_time` (`sku_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='称重与复秤记录';

-- [STORE 门店运营与收银] store_daily_settlement | 日结单与长短款核对
--   存储：D8 ｜ 数据结构：DS-08 ｜ 数据项：DI-08 ｜ 业务规则：BR-01 BR-26 BR-27 ｜ 系统用例：UC-STORE-006 UC-SUP-01
CREATE TABLE IF NOT EXISTS `store_daily_settlement` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `counter_id` BIGINT NOT NULL DEFAULT 0 COMMENT '收银台，0为全店汇总',
  `biz_date` DATE NOT NULL COMMENT '营业日期',
  `order_count` INT NOT NULL DEFAULT 0 COMMENT '订单笔数',
  `receivable_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '应收合计',
  `received_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '实收合计',
  `cash_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '现金',
  `wechat_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '微信',
  `alipay_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '支付宝',
  `platform_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '三方平台代收',
  `refund_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '当日退款',
  `diff_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '差异＝实收-应收',
  `diff_level` TINYINT COMMENT '差异分级（判定树）（枚举：1-平账 |Δ|≤0.50 2-复核平账 0.50<|Δ|≤5.00 3-挂账上报 |Δ|>5.00）',
  `diff_reason` VARCHAR(255) COMMENT '差异原因',
  `cashier_emp_id` BIGINT NOT NULL COMMENT '当班收银员',
  `checker_emp_id` BIGINT COMMENT '值班经理复核',
  `approval_id` BIGINT COMMENT '挂账上报审批',
  `sign_url` VARCHAR(255) COMMENT '签字版日结单',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-待结 1-已平账 2-复核已平 3-挂账待核）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_settlement` (`store_id`, `counter_id`, `biz_date`, `cashier_emp_id`),
  KEY `idx_settlement_date` (`biz_date`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='日结单与长短款核对';

-- [STORE 门店运营与收银] store_reservation | 店内预订与定金锁货
--   业务规则：BR-03 BR-16 ｜ 系统用例：UC-STORE-005
CREATE TABLE IF NOT EXISTS `store_reservation` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `book_no` VARCHAR(32) NOT NULL COMMENT '预订单号',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `member_id` BIGINT NOT NULL COMMENT '会员ID',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `batch_id` BIGINT COMMENT '锁定的批次（定金即锁货）',
  `reserve_qty` DECIMAL(10,3) NOT NULL COMMENT '预订数量',
  `total_amount` DECIMAL(10,2) NOT NULL COMMENT '预估总额',
  `deposit_amount` DECIMAL(10,2) NOT NULL COMMENT '已收定金',
  `balance_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '待收尾款',
  `pickup_deadline` DATETIME NOT NULL COMMENT '自提截止时间',
  `pickup_code` VARCHAR(10) COMMENT '自提核销码',
  `order_id` BIGINT COMMENT '转正后的正式订单',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-待付定金 1-已锁货 2-待自提 3-已核销 4-超时取消 5-违约没收）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_reservation_book_no` (`book_no`),
  KEY `idx_reservation_member` (`member_id`, `status`),
  KEY `idx_reservation_deadline` (`status`, `pickup_deadline`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='店内预订与定金锁货';

-- ═══════════ OMP 线上商城（指导书口径：ORDER）═══════════
-- [OMP 线上商城] omp_platform | 第三方平台档案
--   存储：D5 ｜ 业务规则：BR-29 ｜ 系统用例：UC-OMP-06
CREATE TABLE IF NOT EXISTS `omp_platform` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `platform_code` VARCHAR(20) NOT NULL COMMENT '平台编码',
  `platform_name` VARCHAR(50) NOT NULL COMMENT '平台名称：自营小程序/美团/饿了么/抖音',
  `api_type` VARCHAR(30) COMMENT '对接方式（枚举：OPEN_API PUSH 推送 PULL 拉单）',
  `app_id` VARCHAR(80) COMMENT '应用ID（密钥不落库，走配置中心引用）',
  `commission_rate` DECIMAL(5,4) COMMENT '平台佣金率',
  `auto_accept` TINYINT NOT NULL DEFAULT 0 COMMENT '是否自动接单（映射齐全才允许）',
  `sync_status` TINYINT NOT NULL DEFAULT 1 COMMENT '同步状态（枚举：0-中断 1-正常 2-降级）',
  `last_sync_time` DATETIME COMMENT '最近同步时间',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-停用 1-启用）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_platform_platform_code` (`platform_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='第三方平台档案';

-- [OMP 线上商城] omp_platform_sku_mapping | 平台商品与本地SKU映射
--   存储：D1 D5 ｜ 业务规则：BR-29 ｜ 系统用例：UC-OMP-07 ｜ ★本次补入（实验一遗留缺口）
CREATE TABLE IF NOT EXISTS `omp_platform_sku_mapping` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `platform_id` BIGINT NOT NULL COMMENT '平台ID',
  `platform_sku_id` VARCHAR(80) NOT NULL COMMENT '平台侧商品/SKU标识',
  `platform_shop_id` VARCHAR(80) COMMENT '平台侧门店标识',
  `sku_id` BIGINT NOT NULL COMMENT '本地SKU ID',
  `store_id` BIGINT NOT NULL COMMENT '本地门店ID',
  `platform_price` DECIMAL(10,2) COMMENT '平台标价，用于价格校验',
  `price_diff_limit` DECIMAL(10,2) DEFAULT 2.00 COMMENT '允许价差，超出则挂起',
  `mapping_status` TINYINT NOT NULL DEFAULT 0 COMMENT '映射状态（枚举：0-待映射 1-已映射 2-挂起（BR-29） 3-已停用）',
  `last_sync_time` DATETIME COMMENT '最近同步时间',
  `hang_reason` VARCHAR(255) COMMENT '挂起原因：映射缺失/价差超限/平台改价',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_platform_sku` (`platform_id`, `platform_sku_id`, `store_id`),
  KEY `idx_psm_local_sku` (`sku_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='平台商品与本地SKU映射';

-- [OMP 线上商城] omp_channel_alloc | 渠道可售量分配与同步
--   存储：D3 ｜ 数据项：DI-06 ｜ 业务规则：BR-03 BR-10 BR-18 ｜ 系统用例：UC-STK-014 UC-OMP-03
CREATE TABLE IF NOT EXISTS `omp_channel_alloc` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `channel` VARCHAR(20) NOT NULL COMMENT '渠道：POS/SELF_MP/MEITUAN/ELEME/DOUYIN',
  `alloc_ratio` DECIMAL(5,4) NOT NULL DEFAULT 0.5000 COMMENT '线上分配比例（BR-10）',
  `total_available` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '可用量快照',
  `alloc_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '分配给本渠道的量',
  `locked_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '本渠道已锁量',
  `sellable_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '对外可售量＝分配-已锁〔计算字段：alloc_qty - locked_qty〕',
  `conservative_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '是否按保守值下发（BR-18）',
  `sync_status` TINYINT NOT NULL DEFAULT 0 COMMENT '同步状态（枚举：0-待同步 1-已同步 2-同步失败）',
  `sync_time` DATETIME COMMENT '最近同步时间',
  `fail_reason` VARCHAR(255) COMMENT '失败原因，失败期间保守下发',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_channel_alloc` (`sku_id`, `store_id`, `channel`),
  KEY `idx_alloc_sync` (`sync_status`, `sync_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='渠道可售量分配与同步';

-- [OMP 线上商城] omp_delivery_area | 配送范围与时效承诺
--   存储：D5 ｜ 业务规则：BR-15 BR-20 BR-21 ｜ 系统用例：UC-OMP-01
CREATE TABLE IF NOT EXISTS `omp_delivery_area` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `area_code` VARCHAR(30) NOT NULL COMMENT '区域编码（街道/网格级）',
  `area_name` VARCHAR(100) NOT NULL COMMENT '区域名称',
  `polygon_json` JSON COMMENT '电子围栏坐标串',
  `radius_km` DECIMAL(5,2) COMMENT '直线半径兜底',
  `delivery_fee` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '配送费',
  `free_threshold` DECIMAL(10,2) COMMENT '免配送费门槛',
  `promise_minutes` INT NOT NULL DEFAULT 45 COMMENT '承诺时长分钟（BR-15）',
  `peak_promise_minutes` INT COMMENT '高峰时段承诺时长',
  `rider_strategy` VARCHAR(20) COMMENT '运力策略（BR-20）（枚举：SELF_FIRST 自营优先 COMPARE 比价择优 THIRD_ONLY 仅第三方）',
  `time_slots` VARCHAR(255) COMMENT '可约时段',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-关闭 1-开放）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_delivery_area` (`store_id`, `area_code`),
  KEY `idx_area_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='配送范围与时效承诺';

-- [OMP 线上商城] omp_review | 购买评价
--   业务规则：BR-21 BR-24 ｜ 系统用例：UC-OMP-05 ｜ ★本次补入（实验一遗留缺口）
CREATE TABLE IF NOT EXISTS `omp_review` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` BIGINT NOT NULL COMMENT '订单ID（逻辑外键）',
  `order_item_id` BIGINT COMMENT '订单行',
  `member_id` BIGINT NOT NULL COMMENT '会员ID',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `score_quality` TINYINT NOT NULL DEFAULT 5 COMMENT '品质评分1-5',
  `score_delivery` TINYINT COMMENT '配送评分1-5',
  `score_service` TINYINT COMMENT '服务评分1-5',
  `content` VARCHAR(1000) COMMENT '评价内容',
  `image_json` JSON COMMENT '图片地址列表',
  `issue_type` VARCHAR(20) COMMENT '识别到的问题类型（枚举：BAD_FRUIT 坏果 SHORT_WEIGHT 缺重 DAMAGE 破损 NONE 无）',
  `ticket_id` BIGINT COMMENT '自动转生成的售后工单',
  `reply_content` VARCHAR(500) COMMENT '门店回复',
  `reply_time` DATETIME COMMENT '回复时间',
  `visible_flag` TINYINT NOT NULL DEFAULT 1 COMMENT '是否展示',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_review_sku_time` (`sku_id`, `create_time`),
  KEY `idx_review_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='购买评价';

-- ═══════════ OMS 备货交付与售后（指导书口径：ORDER）═══════════
-- [OMS 备货交付与售后] oms_order | 订单主表
--   存储：D5 ｜ 数据结构：DS-03 ｜ 数据项：DI-09 DI-10 ｜ 业务规则：BR-01 BR-03 BR-15 BR-16 BR-29 BR-31 ｜ 系统用例：UC-OMS-001 UC-OMP-02 UC-STORE-002
CREATE TABLE IF NOT EXISTS `oms_order` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_no` VARCHAR(22) NOT NULL COMMENT '订单号＝渠道码+yyyyMMddHHmmss+4位序号',
  `member_id` BIGINT NOT NULL DEFAULT 0 COMMENT '会员ID，0为散客',
  `store_id` BIGINT NOT NULL COMMENT '履约/成交门店',
  `platform_id` BIGINT NOT NULL DEFAULT 0 COMMENT '来源平台，自营为0',
  `channel` TINYINT NOT NULL COMMENT '下单渠道（枚举：1-门店POS 2-自营小程序 3-美团 4-饿了么 5-抖音）',
  `order_type` TINYINT NOT NULL DEFAULT 1 COMMENT '订单类型（枚举：1-即时配送 2-到店自提 3-店内消费）',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '订单状态（DI-10）（枚举：0-待支付 1-已支付 2-待拣货 3-拣货中 4-配送中 5-待自提 6-已完成 7-已取消 8-售后中）',
  `pay_status` TINYINT NOT NULL DEFAULT 0 COMMENT '支付状态（枚举：0-未支付 1-支付中 2-已支付 3-部分退款 4-已全额退款）',
  `goods_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '商品金额',
  `discount_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '优惠合计',
  `freight_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '配送费',
  `pack_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '包装/果切加工费',
  `receivable_amount` DECIMAL(10,2) NOT NULL COMMENT '应收金额',
  `received_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '实收金额',
  `member_coupon_id` BIGINT COMMENT '使用的会员券实例',
  `points_used` INT DEFAULT 0 COMMENT '本单使用积分数',
  `points_gained` INT DEFAULT 0 COMMENT '本单获得积分（BR-31）',
  `promise_arrive_time` DATETIME COMMENT '承诺送达/自提时点（BR-15）',
  `arrive_time` DATETIME COMMENT '实际送达/签收时间',
  `finish_time` DATETIME COMMENT '完成时间',
  `expire_pay_time` DATETIME COMMENT '支付超时时刻（BR-16，创建即 +10min）',
  `cancel_reason` VARCHAR(255) COMMENT '取消/关单原因',
  `receiver_name` VARCHAR(50) COMMENT '收货人',
  `receiver_phone` VARCHAR(20) COMMENT '收货电话（脱敏存储）',
  `receiver_address` VARCHAR(255) COMMENT '收货地址',
  `delivery_distance_km` DECIMAL(5,2) COMMENT '配送距离，运力择优依据（BR-20）',
  `pickup_code` VARCHAR(10) COMMENT '自提核销码',
  `invoice_status` TINYINT NOT NULL DEFAULT 0 COMMENT '开票状态（枚举：0-未开 1-已申请 2-已开具 3-已红冲）',
  `remark` VARCHAR(255) COMMENT '顾客备注，如"不要塑料袋"',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_order_no` (`order_no`),
  KEY `idx_order_member` (`member_id`, `create_time`),
  KEY `idx_order_store_status` (`store_id`, `status`, `create_time`),
  KEY `idx_order_timeout` (`status`, `expire_pay_time`),
  KEY `idx_order_channel_date` (`channel`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单主表';

-- [OMS 备货交付与售后] oms_order_item | 订单明细行
--   存储：D5 ｜ 数据结构：DS-04 ｜ 数据项：DI-05 DI-08 DI-11 ｜ 业务规则：BR-01 BR-02 BR-04 BR-12 BR-19 ｜ 系统用例：UC-OMS-001 UC-OMS-005
CREATE TABLE IF NOT EXISTS `oms_order_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` BIGINT NOT NULL COMMENT '订单ID',
  `line_no` INT NOT NULL DEFAULT 1 COMMENT '行号',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `batch_id` BIGINT COMMENT '出库批次（散称锁批次后回填）',
  `product_name_snap` VARCHAR(200) NOT NULL COMMENT '成交时商品名快照',
  `sku_code_snap` VARCHAR(50) NOT NULL COMMENT '成交时SKU编码快照',
  `spec_json_snap` JSON COMMENT '成交时规格快照',
  `weigh_type` TINYINT NOT NULL DEFAULT 1 COMMENT '计量方式快照（枚举：1-散称按重 2-计件）',
  `qty` DECIMAL(10,3) NOT NULL COMMENT '数量：散称为kg，计件为件数',
  `est_net_weight` DECIMAL(10,3) COMMENT '预估净重（下单时）',
  `net_weight` DECIMAL(10,3) COMMENT '实际净重（拣货复秤，BR-02/BR-19）',
  `tare_weight` DECIMAL(10,3) COMMENT '皮重',
  `unit_price` DECIMAL(10,2) NOT NULL COMMENT '成交单价（散称为元/500g）',
  `origin_price` DECIMAL(10,2) COMMENT '原价，用于展示优惠力度',
  `discount_type` TINYINT COMMENT '优惠类型（DI-11）（枚举：0-无 1-会员价 2-活动价 3-券 4-满减 5-临期折价）',
  `discount_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '行优惠',
  `pay_amount` DECIMAL(10,2) NOT NULL COMMENT '行成交金额（DI-08）',
  `cost_amount` DECIMAL(10,2) COMMENT '行成本，毛利分析用',
  `return_qty` DECIMAL(10,3) DEFAULT 0.000 COMMENT '已退数量',
  `return_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '已退金额',
  `sub_status` TINYINT NOT NULL DEFAULT 0 COMMENT '行状态（枚举：0-正常 1-缺货替换 2-已退 3-部分退 4-赔付）',
  `replace_sku_id` BIGINT COMMENT '等价替换后的SKU（BR-11 授权替换）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_line` (`order_id`, `line_no`),
  KEY `idx_oi_sku` (`sku_id`),
  KEY `idx_oi_batch` (`batch_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单明细行';

-- [OMS 备货交付与售后] oms_order_discount | 优惠与计价快照
--   存储：D4 D5 ｜ 数据项：DI-08 DI-11 ｜ 业务规则：BR-04 BR-06 ｜ 系统用例：UC-STORE-002 UC-CRM-008
CREATE TABLE IF NOT EXISTS `oms_order_discount` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` BIGINT NOT NULL COMMENT '订单ID',
  `discount_seq` INT NOT NULL DEFAULT 1 COMMENT '优惠计算顺序号',
  `discount_type` TINYINT NOT NULL COMMENT '类型（DI-11）（枚举：1-会员价 2-活动价 3-券抵扣 4-满减 5-临期折价 6-积分抵扣）',
  `ref_no` VARCHAR(32) COMMENT '来源单号：券码/活动号/积分流水',
  `base_amount` DECIMAL(10,2) NOT NULL COMMENT '计算基数',
  `discount_amount` DECIMAL(10,2) NOT NULL COMMENT '本条优惠金额',
  `priority` TINYINT NOT NULL COMMENT '取用优先级',
  `stack_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '是否叠加（BR-06）',
  `rule_snapshot_json` JSON COMMENT '命中的规则原文快照，供争议复盘',
  `rejected_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '曾候选但被互斥规则排除',
  `reject_reason` VARCHAR(255) COMMENT '排除原因',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_discount_seq` (`order_id`, `discount_seq`),
  KEY `idx_discount_ref` (`ref_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='优惠与计价快照';

-- [OMS 备货交付与售后] oms_order_status_log | 订单状态流转日志
--   存储：D5 ｜ 数据项：DI-10 ｜ 业务规则：BR-16 BR-17 ｜ 系统用例：UC-OMS-001
CREATE TABLE IF NOT EXISTS `oms_order_status_log` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id` BIGINT NOT NULL COMMENT '订单ID（逻辑外键）',
  `order_no` VARCHAR(22) NOT NULL COMMENT '订单号冗余',
  `from_status` TINYINT COMMENT '原状态',
  `to_status` TINYINT NOT NULL COMMENT '新状态',
  `event` VARCHAR(40) NOT NULL COMMENT '触发事件，如 PAY_SUCCESS / TIMEOUT_CLOSE',
  `operator_type` TINYINT NOT NULL DEFAULT 1 COMMENT '触发方（枚举：1-顾客 2-员工 3-系统任务 4-平台回调 5-骑手回传）',
  `operator_id` BIGINT COMMENT '触发方ID',
  `remark` VARCHAR(255) COMMENT '备注',
  `create_time` DATETIME NOT NULL COMMENT '发生时间',
  PRIMARY KEY (`id`),
  KEY `idx_osl_order` (`order_id`, `create_time`),
  KEY `idx_osl_event` (`event`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单状态流转日志';

-- [OMS 备货交付与售后] oms_pick_task | 拣货与复核任务
--   存储：D5 ｜ 数据项：DI-05 ｜ 业务规则：BR-11 BR-19 BR-29 ｜ 系统用例：UC-OMS-005
CREATE TABLE IF NOT EXISTS `oms_pick_task` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `task_no` VARCHAR(32) NOT NULL COMMENT '拣货任务号',
  `order_id` BIGINT NOT NULL COMMENT '订单ID',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `picker_emp_id` BIGINT COMMENT '拣货员',
  `checker_emp_id` BIGINT COMMENT '复核员',
  `wave_no` VARCHAR(32) COMMENT '波次号，多单合拣',
  `pick_route` VARCHAR(500) COMMENT '按陈列位生成的拣货路径',
  `shortage_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '是否缺货',
  `shortage_json` JSON COMMENT '缺货明细与替换方案',
  `reweigh_diff_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '称重补差金额（BR-19）',
  `need_customer_confirm` TINYINT NOT NULL DEFAULT 0 COMMENT '超阈值需顾客确认',
  `start_time` DATETIME COMMENT '开始拣货',
  `finish_time` DATETIME COMMENT '完成/复核通过',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-待拣 1-拣货中 2-待顾客确认 3-已复核 4-缺货挂起）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pick_task_task_no` (`task_no`),
  KEY `idx_pick_store_status` (`store_id`, `status`, `create_time`),
  KEY `idx_pick_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='拣货与复核任务';

-- [OMS 备货交付与售后] oms_delivery_order | 配送与签收
--   存储：D5 ｜ 数据项：DI-10 ｜ 业务规则：BR-15 BR-20 BR-21 ｜ 系统用例：UC-OMS-007
CREATE TABLE IF NOT EXISTS `oms_delivery_order` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `delivery_no` VARCHAR(32) NOT NULL COMMENT '配送单号',
  `order_id` BIGINT NOT NULL COMMENT '订单ID',
  `store_id` BIGINT NOT NULL COMMENT '发货门店',
  `platform_id` BIGINT COMMENT '运力平台，自营运力为空',
  `area_id` BIGINT COMMENT '配送区域',
  `delivery_type` TINYINT NOT NULL DEFAULT 1 COMMENT '运力类型（枚举：1-自营骑手 2-第三方平台 3-顾客自提）',
  `rider_name` VARCHAR(50) COMMENT '骑手姓名',
  `rider_phone` VARCHAR(20) COMMENT '骑手电话（脱敏）',
  `rider_emp_id` BIGINT COMMENT '自营骑手员工ID',
  `package_no` VARCHAR(50) COMMENT '包裹号（DF-20）',
  `distance_km` DECIMAL(5,2) COMMENT '实际配送距离',
  `promise_arrive_time` DATETIME COMMENT '承诺送达时间',
  `dispatch_time` DATETIME COMMENT '派车时间',
  `pickup_time` DATETIME COMMENT '骑手取货时间',
  `arrive_time` DATETIME COMMENT '送达时间',
  `sign_status` TINYINT NOT NULL DEFAULT 0 COMMENT '签收状态（枚举：0-未签收 1-已签收 2-拒收 3-超时未签）',
  `overtime_minutes` INT DEFAULT 0 COMMENT '超时分钟数（BR-21 赔付依据）',
  `delivery_fee` DECIMAL(10,2) DEFAULT 0.00 COMMENT '运力成本',
  `abnormal_reason` VARCHAR(255) COMMENT '异常原因：联系不上/地址错误/交通管控',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-待派单 1-已派单 2-取货中 3-配送中 4-已送达 5-已完成 6-已取消）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_delivery_order_delivery_no` (`delivery_no`),
  KEY `idx_delivery_order` (`order_id`),
  KEY `idx_delivery_overtime` (`sign_status`, `promise_arrive_time`),
  KEY `idx_delivery_rider` (`rider_emp_id`, `dispatch_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='配送与签收';

-- [OMS 备货交付与售后] oms_after_sale_ticket | 售后工单
--   存储：D7 ｜ 数据结构：DS-07 ｜ 业务规则：BR-17 BR-21 BR-22 BR-23 BR-24 BR-25 ｜ 系统用例：UC-OMS-009 UC-OMS-010
CREATE TABLE IF NOT EXISTS `oms_after_sale_ticket` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `ticket_no` VARCHAR(32) NOT NULL COMMENT '工单号',
  `order_id` BIGINT NOT NULL COMMENT '订单ID',
  `order_item_id` BIGINT COMMENT '订单行，整单售后为空',
  `member_id` BIGINT NOT NULL COMMENT '会员ID',
  `store_id` BIGINT NOT NULL COMMENT '受理门店',
  `batch_id` BIGINT COMMENT '责任批次（追溯定责）',
  `supplier_id` BIGINT COMMENT '责任供应商',
  `type` TINYINT NOT NULL COMMENT '工单类型（枚举：1-退货退款 2-仅退款 3-坏果赔付 4-缺重退差 5-补发 6-补偿券 7-投诉）',
  `source_channel` TINYINT NOT NULL DEFAULT 1 COMMENT '发起渠道（BR-23）（枚举：1-线上申请 2-到店当面 3-客服外呼 4-评价自动转）',
  `apply_reason` VARCHAR(255) NOT NULL COMMENT '顾客描述',
  `issue_ratio` DECIMAL(5,4) COMMENT '问题占比，如0.3000 表示三成坏果（BR-24）',
  `evidence_json` JSON COMMENT '凭证图片/复秤记录',
  `expect_amount` DECIMAL(10,2) COMMENT '顾客期望赔付额',
  `approved_amount` DECIMAL(10,2) COMMENT '审核核定金额',
  `final_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '实际赔付金额',
  `fast_track_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '是否走快赔免凭证（BR-25）',
  `member_credit_score` INT COMMENT '受理时会员信用分快照（快赔判据）',
  `deadline` DATETIME COMMENT '处理时限（签收后24h／线下当日）',
  `handler_emp_id` BIGINT COMMENT '处理人',
  `approval_id` BIGINT COMMENT '超额赔付审批',
  `visit_result` VARCHAR(255) COMMENT '回访结论',
  `responsibility` VARCHAR(30) COMMENT '定责结论（枚举：SUPPLIER 供应商 / STORE 门店 / LOGISTICS 物流 / CUSTOMER 顾客 / FORCE 不可抗力）',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-待受理 1-处理中 2-待顾客确认 3-已完结 4-已驳回 5-已关闭）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_after_sale_ticket_ticket_no` (`ticket_no`),
  KEY `idx_ticket_order` (`order_id`),
  KEY `idx_ticket_batch` (`batch_id`),
  KEY `idx_ticket_deadline` (`status`, `deadline`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='售后工单';

-- [OMS 备货交付与售后] oms_refund_record | 退款流水
--   存储：D8 ｜ 数据项：DI-08 DI-14 ｜ 业务规则：BR-17 BR-22 BR-26 BR-31 ｜ 系统用例：UC-OMS-009
CREATE TABLE IF NOT EXISTS `oms_refund_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `refund_no` VARCHAR(32) NOT NULL COMMENT '退款单号',
  `ticket_id` BIGINT COMMENT '来源售后工单',
  `order_id` BIGINT NOT NULL COMMENT '订单ID',
  `pay_id` BIGINT NOT NULL COMMENT '原支付流水ID',
  `member_id` BIGINT NOT NULL COMMENT '会员ID',
  `refund_amount` DECIMAL(10,2) NOT NULL COMMENT '退款金额',
  `refund_channel` TINYINT NOT NULL COMMENT '退款渠道（枚举：1-原路退回 2-现金 3-余额 4-转补偿券）',
  `idempotent_key` VARCHAR(64) NOT NULL COMMENT '幂等键（订单+行+序号哈希）',
  `platform_refund_no` VARCHAR(64) COMMENT '平台退款流水号',
  `coupon_returned` TINYINT NOT NULL DEFAULT 0 COMMENT '是否退券（BR-22）',
  `points_deducted` INT DEFAULT 0 COMMENT '同步扣回积分（BR-31）',
  `refund_status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-已发起 1-退款成功 2-退款失败 3-已退回处理 4-部分退款）',
  `apply_time` DATETIME NOT NULL COMMENT '发起时间',
  `finish_time` DATETIME COMMENT '到账时间',
  `fail_reason` VARCHAR(255) COMMENT '失败原因',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_refund_record_refund_no` (`refund_no`),
  UNIQUE KEY `uk_refund_record_idempotent_key` (`idempotent_key`),
  KEY `idx_refund_order` (`order_id`),
  KEY `idx_refund_status` (`refund_status`, `apply_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='退款流水';

-- [OMS 备货交付与售后] oms_compensation | 赔付与补偿发放
--   存储：D7 ｜ 数据项：DI-08 ｜ 业务规则：BR-21 BR-24 BR-25 ｜ 系统用例：UC-OMS-010
CREATE TABLE IF NOT EXISTS `oms_compensation` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `comp_no` VARCHAR(32) NOT NULL COMMENT '赔付单号',
  `ticket_id` BIGINT NOT NULL COMMENT '售后工单ID',
  `order_id` BIGINT NOT NULL COMMENT '订单ID',
  `member_id` BIGINT NOT NULL COMMENT '会员ID',
  `comp_type` TINYINT NOT NULL COMMENT '补偿方式（枚举：1-现金/原路退 2-发放优惠券 3-补发商品 4-赠送积分）',
  `comp_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '现金补偿金额',
  `coupon_id` BIGINT COMMENT '发放的券模板',
  `member_coupon_id` BIGINT COMMENT '发放的会员券实例',
  `points` INT DEFAULT 0 COMMENT '补偿积分数',
  `reason_code` VARCHAR(30) COMMENT '原因码：TIMEOUT/BAD_FRUIT/SHORT_WEIGHT/DAMAGE',
  `standard_amount` DECIMAL(10,2) COMMENT '按 BR-21 标准算出的应赔额',
  `diff_from_standard` DECIMAL(10,2) COMMENT '与标准的偏离额（超标准须审批）',
  `approval_id` BIGINT COMMENT '超标审批',
  `operator_emp_id` BIGINT NOT NULL COMMENT '经办人',
  `occur_time` DATETIME NOT NULL COMMENT '发放时间',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-待发放 1-已发放 2-发放失败 3-已撤回）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_compensation_comp_no` (`comp_no`),
  KEY `idx_comp_member` (`member_id`, `occur_time`),
  KEY `idx_comp_reason` (`reason_code`, `comp_amount`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='赔付与补偿发放';

-- ═══════════ CRM 会员经营与促销（指导书口径：MEMBER + MKT）═══════════
-- [CRM 会员经营与促销] crm_member | 会员档案
--   存储：D6 ｜ 数据结构：DS-05 ｜ 数据项：DI-01 ｜ 业务规则：BR-25 BR-28 BR-30 BR-31 ｜ 系统用例：UC-CRM-001 UC-CRM-003 UC-CRM-015
CREATE TABLE IF NOT EXISTS `crm_member` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_no` VARCHAR(12) NOT NULL COMMENT '会员编号＝M+手机号后8位（DI-01）',
  `phone` VARCHAR(20) NOT NULL COMMENT '手机号，全局唯一（BR-28）',
  `nickname` VARCHAR(50) COMMENT '昵称',
  `real_name` VARCHAR(50) COMMENT '姓名，开票/配送用',
  `gender` TINYINT DEFAULT 0 COMMENT '性别（枚举：0-未知 1-男 2-女）',
  `birthday` DATE COMMENT '生日（会员日权益与快赔信用输入）',
  `open_id` VARCHAR(80) COMMENT '小程序 openid',
  `union_id` VARCHAR(80) COMMENT '开放平台 unionid',
  `level_code` VARCHAR(20) NOT NULL DEFAULT "NORMAL" COMMENT '等级编码',
  `points_balance` INT NOT NULL DEFAULT 0 COMMENT '积分余额',
  `points_total` INT NOT NULL DEFAULT 0 COMMENT '累计获得积分',
  `growth_value` INT NOT NULL DEFAULT 0 COMMENT '成长值，等级判定依据',
  `register_channel` VARCHAR(20) COMMENT '注册渠道（枚举：STORE 门店 POS / MP 小程序 / PLATFORM 平台导流）',
  `register_store_id` BIGINT COMMENT '注册门店',
  `register_time` DATETIME NOT NULL COMMENT '注册日期（DS-05）',
  `last_order_time` DATETIME COMMENT '最近消费时间，RFM 标签输入',
  `order_count` INT DEFAULT 0 COMMENT '累计订单数（冗余统计）',
  `total_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '累计消费金额（冗余统计）',
  `credit_score` INT NOT NULL DEFAULT 60 COMMENT '会员信用分（BR-25 快赔判据）',
  `cancel_time` DATETIME COMMENT '注销时间（BR-30）',
  `anonymized_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '是否已匿名化（BR-30）',
  `legal_retain_until` DATE COMMENT '法定留存截止日',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-冻结 1-正常 2-已注销）',
  `remark` VARCHAR(255) COMMENT '备注',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_member_member_no` (`member_no`),
  UNIQUE KEY `uk_member_phone` (`phone`),
  UNIQUE KEY `uk_member_open_id` (`open_id`),
  KEY `idx_member_level` (`level_code`, `points_balance`),
  KEY `idx_member_last_order` (`last_order_time`),
  KEY `idx_member_status` (`status`, `register_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员档案';

-- [CRM 会员经营与促销] crm_member_level_config | 会员等级配置
--   业务规则：BR-04 BR-31 ｜ 系统用例：UC-CRM-003
CREATE TABLE IF NOT EXISTS `crm_member_level_config` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `level_code` VARCHAR(20) NOT NULL COMMENT '等级编码',
  `level_name` VARCHAR(30) NOT NULL COMMENT '等级名称：普通/银卡/金卡/铂金',
  `discount_rate` DECIMAL(5,4) NOT NULL DEFAULT 1.0000 COMMENT '会员价折扣率，0.9000＝九折',
  `threshold_growth` INT NOT NULL DEFAULT 0 COMMENT '升级所需成长值',
  `points_rate` DECIMAL(5,4) NOT NULL DEFAULT 1.0000 COMMENT '积分倍率（BR-31）',
  `birthday_bonus_json` JSON COMMENT '生日权益配置',
  `free_freight_threshold` DECIMAL(10,2) COMMENT '免运费门槛',
  `valid_from` DATE COMMENT '本配置生效日，历史等级变更留痕',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-停用 1-启用）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_member_level_config_level_code` (`level_code`),
  KEY `idx_level_threshold` (`threshold_growth`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员等级配置';

-- [CRM 会员经营与促销] crm_points_record | 积分流水
--   存储：D6 ｜ 数据项：DI-08 ｜ 业务规则：BR-31 ｜ 系统用例：UC-CRM-003
CREATE TABLE IF NOT EXISTS `crm_points_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` BIGINT NOT NULL COMMENT '会员ID',
  `change_type` TINYINT NOT NULL COMMENT '变动类型（枚举：1-消费获积 2-退款扣回 3-积分兑换 4-过期清零 5-人工调整 6-赔付赠送）',
  `points_change` INT NOT NULL COMMENT '变动积分（带符号）',
  `before_balance` INT NOT NULL COMMENT '变动前余额',
  `after_balance` INT NOT NULL COMMENT '变动后余额',
  `source` VARCHAR(20) NOT NULL COMMENT '来源（枚举：ORDER PROMOTION REFUND EXPIRE MANUAL COMPENSATION）',
  `ref_no` VARCHAR(32) COMMENT '关联单号：订单号/退款单号',
  `amount_base` DECIMAL(10,2) COMMENT '计算基数实付金额（每1元1分）',
  `expire_date` DATE COMMENT '本笔积分过期日（BR-31 过期周期）',
  `operator_emp_id` BIGINT COMMENT '人工调整经办人',
  `approval_id` BIGINT COMMENT '人工调整审批',
  `remark` VARCHAR(255) COMMENT '备注',
  `create_time` DATETIME NOT NULL COMMENT '发生时间',
  PRIMARY KEY (`id`),
  KEY `idx_points_member_time` (`member_id`, `create_time`),
  KEY `idx_points_expire` (`expire_date`, `change_type`),
  KEY `idx_points_ref` (`ref_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='积分流水';

-- [CRM 会员经营与促销] crm_coupon | 优惠券模板（券种）
--   存储：D4 ｜ 数据结构：DS-05 ｜ 数据项：DI-11 ｜ 业务规则：BR-04 BR-06 BR-22 ｜ 系统用例：UC-CRM-008
CREATE TABLE IF NOT EXISTS `crm_coupon` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `coupon_no` VARCHAR(32) NOT NULL COMMENT '券模板编号',
  `coupon_name` VARCHAR(100) NOT NULL COMMENT '券名称',
  `coupon_type` TINYINT NOT NULL COMMENT '券类型（枚举：1-满减券 2-折扣券 3-无门槛券 4-运费券 5-果切体验券）',
  `discount_amount` DECIMAL(10,2) COMMENT '面额（满减/无门槛券）',
  `discount_rate` DECIMAL(5,4) COMMENT '折扣率（折扣券）',
  `threshold_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '使用门槛（MKT_003 判定依据）',
  `scope_type` TINYINT NOT NULL DEFAULT 1 COMMENT '适用范围（枚举：1-全场 2-分类 3-SKU 4-门店）',
  `scope_json` JSON COMMENT '范围明细ID列表',
  `valid_type` TINYINT NOT NULL DEFAULT 1 COMMENT '有效期方式（枚举：1-固定起止 2-领取后N天）',
  `valid_from` DATETIME COMMENT '固定生效开始',
  `valid_to` DATETIME COMMENT '固定生效结束',
  `valid_days` INT COMMENT '领取后有效天数',
  `total_num` INT NOT NULL DEFAULT 0 COMMENT '发行总量',
  `issued_num` INT NOT NULL DEFAULT 0 COMMENT '已发放量',
  `used_num` INT NOT NULL DEFAULT 0 COMMENT '已核销量',
  `per_member_limit` INT NOT NULL DEFAULT 1 COMMENT '每人限领张数',
  `stackable` TINYINT NOT NULL DEFAULT 0 COMMENT '是否可与活动叠加（BR-06）',
  `channel_limit` VARCHAR(50) COMMENT '渠道限制，如仅线上/仅门店',
  `promo_id` BIGINT COMMENT '归属促销活动',
  `cost_bearer` VARCHAR(20) COMMENT '成本归属：总部/门店/平台',
  `approval_id` BIGINT COMMENT '发行审批',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-草稿 1-发放中 2-已停发 3-已结束）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_coupon_coupon_no` (`coupon_no`),
  KEY `idx_coupon_status_time` (`status`, `valid_to`),
  KEY `idx_coupon_promo` (`promo_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='优惠券模板（券种）';

-- [CRM 会员经营与促销] crm_member_coupon | 会员持券实例
--   存储：D6 ｜ 数据项：DI-11 ｜ 业务规则：BR-06 BR-22 ｜ 系统用例：UC-CRM-008 UC-CRM-016
CREATE TABLE IF NOT EXISTS `crm_member_coupon` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` BIGINT NOT NULL COMMENT '会员ID',
  `coupon_id` BIGINT NOT NULL COMMENT '券模板ID',
  `coupon_code` VARCHAR(32) NOT NULL COMMENT '券码，核销凭据',
  `receive_time` DATETIME NOT NULL COMMENT '领取时间',
  `receive_channel` VARCHAR(20) COMMENT '领取渠道（枚举：MP 小程序领券中心 / STORE 门店发券 / TASK 触达直塞 / ORDER 下单返券）',
  `valid_from` DATETIME NOT NULL COMMENT '本张券生效开始（快照自模板规则）',
  `valid_to` DATETIME NOT NULL COMMENT '本张券失效时间',
  `use_time` DATETIME COMMENT '核销时间',
  `order_id` BIGINT COMMENT '核销所在订单',
  `verify_store_id` BIGINT COMMENT '核销门店',
  `verify_emp_id` BIGINT COMMENT '核销操作员（离线POS核销）',
  `discount_amount` DECIMAL(10,2) COMMENT '本张券实际抵扣金额',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-未使用 1-使用中 2-已使用 3-已过期 4-已退回）',
  `rollback_reason` VARCHAR(255) COMMENT '退回原因（BR-22 整单全额退且未过期）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_member_coupon_coupon_code` (`coupon_code`),
  KEY `idx_mc_member_status` (`member_id`, `status`, `valid_to`),
  KEY `idx_mc_order` (`order_id`),
  KEY `idx_mc_expire` (`status`, `valid_to`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员持券实例';

-- [CRM 会员经营与促销] crm_tag | 画像标签定义
--   存储：D6 ｜ 系统用例：UC-CRM-005
CREATE TABLE IF NOT EXISTS `crm_tag` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tag_code` VARCHAR(30) NOT NULL COMMENT '标签编码',
  `tag_name` VARCHAR(50) NOT NULL COMMENT '标签名称，如"浆果偏好""周末采购"',
  `tag_type` TINYINT NOT NULL DEFAULT 1 COMMENT '类型（枚举：1-人口属性 2-消费行为 3-RFM 4-品类偏好 5-价格敏感）',
  `calc_rule_json` JSON COMMENT '计算规则/口径',
  `refresh_freq` VARCHAR(20) COMMENT '刷新频率（枚举：DAILY WEEKLY MONTHLY REALTIME）',
  `source` VARCHAR(30) COMMENT '数据来源：订单/评价/浏览',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-停用 1-启用）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tag_tag_code` (`tag_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='画像标签定义';

-- [CRM 会员经营与促销] crm_member_tag | 会员-标签关联（M:N 中间表）
--   存储：D6 ｜ 系统用例：UC-CRM-005
CREATE TABLE IF NOT EXISTS `crm_member_tag` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `member_id` BIGINT NOT NULL COMMENT '会员ID',
  `tag_id` BIGINT NOT NULL COMMENT '标签ID',
  `tag_value` VARCHAR(50) COMMENT '标签取值，如RFM分层结果',
  `score` DECIMAL(5,4) COMMENT '命中强度0~1',
  `calc_date` DATE NOT NULL COMMENT '计算批次日期',
  `source` VARCHAR(20) COMMENT '来源：规则计算/人工标注/模型预测',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_member_tag` (`member_id`, `tag_id`, `calc_date`),
  KEY `idx_mt_tag` (`tag_id`, `tag_value`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员-标签关联（M:N 中间表）';

-- [CRM 会员经营与促销] crm_outreach_task | 触达任务
--   存储：D6 ｜ 业务规则：BR-30 ｜ 系统用例：UC-CRM-006
CREATE TABLE IF NOT EXISTS `crm_outreach_task` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `task_no` VARCHAR(32) NOT NULL COMMENT '任务编号',
  `task_name` VARCHAR(100) NOT NULL COMMENT '任务名称',
  `crowd_type` TINYINT NOT NULL DEFAULT 1 COMMENT '人群来源（枚举：1-标签圈选 2-手工名单 3-RFM分层 4-沉睡唤醒）',
  `tag_id` BIGINT COMMENT '圈选标签',
  `crowd_json` JSON COMMENT '圈选条件快照',
  `member_count` INT DEFAULT 0 COMMENT '命中人数',
  `channel` VARCHAR(20) NOT NULL COMMENT '触达渠道（枚举：SMS 短信 / MP_MSG 小程序订阅消息 / WECOM 企业微信 / COUPON 券直塞）',
  `coupon_id` BIGINT COMMENT '随任务发放的券模板',
  `template_content` VARCHAR(500) COMMENT '内容模板',
  `plan_time` DATETIME NOT NULL COMMENT '计划执行时间',
  `budget_amount` DECIMAL(10,2) COMMENT '任务预算',
  `approval_id` BIGINT COMMENT '预算与内容审批（防骚扰合规）',
  `operator_emp_id` BIGINT NOT NULL COMMENT '发起人',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-待执行 1-执行中 2-已完成 3-已终止）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_outreach_task_task_no` (`task_no`),
  KEY `idx_outreach_plan` (`status`, `plan_time`),
  KEY `idx_outreach_tag` (`tag_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='触达任务';

-- [CRM 会员经营与促销] crm_outreach_receipt | 触达回执与转化
--   存储：D6 ｜ 系统用例：UC-CRM-007
CREATE TABLE IF NOT EXISTS `crm_outreach_receipt` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `task_id` BIGINT NOT NULL COMMENT '任务ID',
  `member_id` BIGINT NOT NULL COMMENT '会员ID',
  `send_time` DATETIME NOT NULL COMMENT '发送时间',
  `send_status` TINYINT NOT NULL DEFAULT 0 COMMENT '发送状态（枚举：0-待发送 1-成功 2-失败 3-退订）',
  `fail_reason` VARCHAR(255) COMMENT '失败原因：无手机号/频控命中/模板审核未过',
  `arrive_time` DATETIME COMMENT '送达时间',
  `click_time` DATETIME COMMENT '点击时间',
  `coupon_received_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '是否领券',
  `convert_order_no` VARCHAR(22) COMMENT '转化订单号',
  `convert_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '转化金额',
  `cost` DECIMAL(10,2) DEFAULT 0.00 COMMENT '本条触达成本',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_receipt_task` (`task_id`, `send_status`),
  KEY `idx_receipt_convert` (`convert_order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='触达回执与转化';

-- ═══════════ FIN 账务与经营分析（指导书口径：BEHAV + BI）═══════════
-- [FIN 账务与经营分析] fin_payment | 支付与收款流水
--   存储：D8 ｜ 数据结构：DS-08 ｜ 数据项：DI-08 DI-14 ｜ 业务规则：BR-01 BR-17 BR-26 BR-27 ｜ 系统用例：UC-STORE-002 UC-SUP-01
CREATE TABLE IF NOT EXISTS `fin_payment` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `pay_no` VARCHAR(32) NOT NULL COMMENT '系统支付流水号',
  `order_id` BIGINT NOT NULL COMMENT '订单ID',
  `store_id` BIGINT NOT NULL COMMENT '收款门店',
  `counter_id` BIGINT COMMENT '收银台',
  `member_id` BIGINT NOT NULL DEFAULT 0 COMMENT '会员ID，散客为0',
  `platform_trade_no` VARCHAR(64) COMMENT '平台支付流水号（DI-14）',
  `pay_channel` TINYINT NOT NULL COMMENT '支付渠道（枚举：1-现金 2-微信 3-支付宝 4-银联 5-平台代收 6-会员余额 7-离线POS挂账）',
  `pay_amount` DECIMAL(10,2) NOT NULL COMMENT '收款金额',
  `fee_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '手续费（D8）',
  `net_amount` DECIMAL(10,2) COMMENT '到账净额＝金额-手续费〔计算字段：pay_amount - fee_amount〕',
  `refund_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '累计已退金额',
  `pay_status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态（枚举：0-待支付 1-支付中 2-支付成功 3-支付失败 4-部分退款 5-全额退款）',
  `idempotent_key` VARCHAR(64) COMMENT '回调幂等键',
  `request_time` DATETIME COMMENT '发起时间',
  `callback_time` DATETIME COMMENT '回执时间',
  `callback_json` JSON COMMENT '平台原始回执，争议复盘依据',
  `recon_status` TINYINT NOT NULL DEFAULT 0 COMMENT '对账状态（枚举：0-待对账 1-已平 2-差异 3-挂账）',
  `operator_emp_id` BIGINT COMMENT '经手收银员',
  `create_time` DATETIME NOT NULL COMMENT '记账时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_payment_pay_no` (`pay_no`),
  UNIQUE KEY `uk_payment_platform_trade_no` (`platform_trade_no`),
  UNIQUE KEY `uk_payment_idempotent_key` (`idempotent_key`),
  KEY `idx_payment_order` (`order_id`),
  KEY `idx_payment_recon` (`recon_status`, `create_time`),
  KEY `idx_payment_channel_date` (`pay_channel`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付与收款流水';

-- [FIN 账务与经营分析] fin_invoice | 发票开具记录
--   业务规则：BR-01 ｜ 系统用例：UC-SUP-11 ｜ ★本次补入（实验一遗留缺口）
CREATE TABLE IF NOT EXISTS `fin_invoice` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `invoice_no` VARCHAR(32) NOT NULL COMMENT '系统发票申请号',
  `tax_invoice_no` VARCHAR(50) COMMENT '税务发票号码（开票平台回填）',
  `order_id` BIGINT NOT NULL COMMENT '订单ID',
  `member_id` BIGINT NOT NULL DEFAULT 0 COMMENT '会员ID，非会员开票为0',
  `title_type` TINYINT NOT NULL DEFAULT 1 COMMENT '抬头类型（枚举：1-个人 2-企业）',
  `buyer_name` VARCHAR(100) NOT NULL COMMENT '购方名称',
  `buyer_tax_no` VARCHAR(30) COMMENT '购方税号，企业抬头必填',
  `buyer_phone` VARCHAR(20) COMMENT '购方手机',
  `buyer_email` VARCHAR(100) COMMENT '接收邮箱',
  `invoice_type` TINYINT NOT NULL DEFAULT 1 COMMENT '发票种类（枚举：1-电子普票 2-纸质专票 3-电子专票）',
  `amount_with_tax` DECIMAL(10,2) NOT NULL COMMENT '价税合计',
  `tax_rate` DECIMAL(5,4) COMMENT '税率，鲜活农产品多为免税0.0000',
  `tax_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '税额',
  `item_json` JSON COMMENT '开票行明细（商品名称/规格/数量/金额）',
  `apply_time` DATETIME NOT NULL COMMENT '申请时间',
  `issue_time` DATETIME COMMENT '开具时间',
  `issue_status` TINYINT NOT NULL DEFAULT 0 COMMENT '开票状态（枚举：0-申请中 1-已开具 2-开具失败 3-已红冲 4-已作废）',
  `red_invoice_no` VARCHAR(50) COMMENT '红冲对应原发票号',
  `pdf_url` VARCHAR(255) COMMENT '发票文件地址',
  `operator_emp_id` BIGINT COMMENT '经办人',
  `remark` VARCHAR(255) COMMENT '备注',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_invoice_invoice_no` (`invoice_no`),
  KEY `idx_invoice_order` (`order_id`),
  KEY `idx_invoice_status` (`issue_status`, `apply_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='发票开具记录';

-- [FIN 账务与经营分析] fin_reconciliation | 渠道对账记录
--   存储：D8 ｜ 数据结构：DS-08 ｜ 数据项：DI-08 DI-14 ｜ 业务规则：BR-26 BR-27 ｜ 系统用例：UC-SUP-01
CREATE TABLE IF NOT EXISTS `fin_reconciliation` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `recon_no` VARCHAR(32) NOT NULL COMMENT '对账批次明细号',
  `recon_date` DATE NOT NULL COMMENT '对账日期（T+1）',
  `channel` VARCHAR(20) NOT NULL COMMENT '对账渠道：WECHAT/ALIPAY/MEITUAN/ELEME/DOUYIN/CASH',
  `platform_id` BIGINT COMMENT '平台ID',
  `store_id` BIGINT NOT NULL DEFAULT 0 COMMENT '门店，平台级对账为0',
  `order_id` BIGINT COMMENT '匹配到的系统订单（逻辑外键）',
  `order_no` VARCHAR(22) COMMENT '匹配用订单号',
  `platform_trade_no` VARCHAR(64) COMMENT '平台支付流水号（DI-14）',
  `trade_time` DATETIME COMMENT '平台交易时间',
  `platform_amount` DECIMAL(10,2) NOT NULL COMMENT '平台侧金额',
  `system_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '系统侧金额',
  `platform_fee` DECIMAL(10,2) DEFAULT 0.00 COMMENT '平台手续费',
  `diff_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '差异金额',
  `match_status` TINYINT NOT NULL DEFAULT 0 COMMENT '匹配结果（枚举：0-待匹配 1-已匹配 2-平台单边 3-系统单边 4-金额不符 5-挂账）',
  `match_method` VARCHAR(30) COMMENT '匹配方式（BR-27）（枚举：ORDER_NO_AMOUNT_TIME 订单号+金额+时间窗 / FUZZY 模糊 / MANUAL 人工）',
  `time_window_minutes` INT COMMENT '匹配时间窗分钟数',
  `idempotent_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '是否已幂等补账',
  `pool_enter_time` DATETIME COMMENT '进入待对账池时间（超3日转人工）',
  `resolve_time` DATETIME COMMENT '处理完成时间',
  `handler_emp_id` BIGINT COMMENT '处理人',
  `credit_limit_hit` TINYINT NOT NULL DEFAULT 0 COMMENT '是否触发 BR-26 挂账上限、限制继续发货',
  `remark` VARCHAR(255) COMMENT '备注',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_reconciliation_recon_no` (`recon_no`),
  KEY `idx_recon_date_channel` (`recon_date`, `channel`, `match_status`),
  KEY `idx_recon_order` (`order_id`),
  KEY `idx_recon_pool` (`match_status`, `pool_enter_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='渠道对账记录';

-- [FIN 账务与经营分析] fin_sku_cost | SKU 成本变动记录
--   存储：D8 ｜ 数据项：DI-08 ｜ 业务规则：BR-05 BR-14 ｜ 系统用例：UC-FIN-003
CREATE TABLE IF NOT EXISTS `fin_sku_cost` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `store_id` BIGINT NOT NULL DEFAULT 0 COMMENT '门店，0为全店口径',
  `batch_id` BIGINT COMMENT '批次实际成本快照',
  `cost_type` TINYINT NOT NULL COMMENT '成本口径（枚举：1-采购到货成本 2-移动加权成本 3-转制分摊成本 4-调拨入账成本）',
  `cost_price` DECIMAL(10,2) NOT NULL COMMENT '本次成本',
  `prev_cost_price` DECIMAL(10,2) COMMENT '上次成本',
  `change_reason` VARCHAR(255) COMMENT '变动原因：涨价/定级扣重/果切分摊',
  `ref_no` VARCHAR(32) COMMENT '来源单号：验收单/调拨单',
  `effective_date` DATE NOT NULL COMMENT '生效日',
  `approval_id` BIGINT COMMENT '成本调整审批（BR-14）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  KEY `idx_cost_sku_date` (`sku_id`, `store_id`, `effective_date`),
  KEY `idx_cost_batch` (`batch_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='SKU 成本变动记录';

-- [FIN 账务与经营分析] fin_bi_metric | BI 指标口径定义
--   存储：D5 D7 D8 ｜ 数据项：DI-13 ｜ 业务规则：BR-27 ｜ 系统用例：UC-FIN-005
CREATE TABLE IF NOT EXISTS `fin_bi_metric` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `metric_code` VARCHAR(10) NOT NULL COMMENT '指标编码 BI+3位序号（DI-13）',
  `metric_name` VARCHAR(50) NOT NULL COMMENT '指标名称：销售额/损耗率/周转天数/缺货率/会员复购率',
  `metric_type` VARCHAR(20) NOT NULL COMMENT '指标类别（枚举：SALES 销售 STOCK 库存周转 WASTE 损耗 STOCKOUT 缺货 MEMBER 会员经营 PROFIT 毛利）',
  `calc_formula` VARCHAR(500) NOT NULL COMMENT '口径公式，如 损耗金额/进货金额',
  `unit` VARCHAR(20) COMMENT '单位：元/kg/天/次/%',
  `dim_json` JSON COMMENT '支持下钻维度：门店/区域/品类/SKU/批次/渠道/时段',
  `source_tables` VARCHAR(255) COMMENT '取数来源表清单',
  `refresh_freq` VARCHAR(20) NOT NULL DEFAULT "DAILY" COMMENT '刷新频率（枚举：REALTIME HOURLY DAILY WEEKLY）',
  `owner_dept` VARCHAR(50) COMMENT '口径归口部门',
  `version` INT NOT NULL DEFAULT 1 COMMENT '口径版本号，变更留痕',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-停用 1-启用）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_bi_metric_metric_code` (`metric_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='BI 指标口径定义';

-- [FIN 账务与经营分析] fin_rpt_daily_sales | 销售日汇总（反范式宽表）
--   存储：D5 ｜ 数据项：DI-08 DI-13 ｜ 业务规则：BR-27 ｜ 系统用例：UC-FIN-005
CREATE TABLE IF NOT EXISTS `fin_rpt_daily_sales` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `stat_date` DATE NOT NULL COMMENT '统计日期',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `region` VARCHAR(50) NOT NULL COMMENT '区域（冗余，免 JOIN 出区域报表）',
  `channel` TINYINT NOT NULL COMMENT '渠道（冗余自 oms_order）（枚举：1-门店POS 2-自营小程序 3-美团 4-饿了么 5-抖音）',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
  `category_id` BIGINT NOT NULL COMMENT '分类ID（冗余）',
  `brand_id` BIGINT NOT NULL DEFAULT 0 COMMENT '品牌ID（冗余）',
  `sale_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '销量',
  `net_weight` DECIMAL(10,3) DEFAULT 0.000 COMMENT '销售净重kg',
  `sale_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '销售额',
  `discount_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '优惠额',
  `cost_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '成本额',
  `gross_profit` DECIMAL(10,2) DEFAULT 0.00 COMMENT '毛利',
  `order_count` INT NOT NULL DEFAULT 0 COMMENT '订单笔数',
  `member_count` INT DEFAULT 0 COMMENT '会员购买人数',
  `new_member_count` INT DEFAULT 0 COMMENT '新会员数',
  `waste_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '当日损耗额（同一行内并列便于算损耗率）',
  `etl_time` DATETIME NOT NULL COMMENT 'ETL 写入时间',
  `metric_version` INT NOT NULL DEFAULT 1 COMMENT '取数时的指标口径版本',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_rpt_sales` (`stat_date`, `store_id`, `sku_id`, `channel`),
  KEY `idx_rpt_sales_region` (`stat_date`, `region`),
  KEY `idx_rpt_sales_category` (`stat_date`, `category_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='销售日汇总（反范式宽表）';

-- [FIN 账务与经营分析] fin_rpt_batch_waste | 批次损耗与周转汇总（反范式宽表）
--   存储：D3 D7 ｜ 数据项：DI-12 DI-13 ｜ 业务规则：BR-12 ｜ 系统用例：UC-FIN-004
CREATE TABLE IF NOT EXISTS `fin_rpt_batch_waste` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `stat_date` DATE NOT NULL COMMENT '统计日期',
  `store_id` BIGINT NOT NULL COMMENT '门店ID',
  `batch_id` BIGINT NOT NULL COMMENT '批次ID',
  `sku_id` BIGINT NOT NULL COMMENT 'SKU ID（冗余）',
  `supplier_id` BIGINT NOT NULL COMMENT '供应商ID（冗余，责任归集）',
  `in_qty` DECIMAL(10,3) NOT NULL COMMENT '入库量',
  `sold_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '已售量',
  `waste_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '损耗量',
  `stock_qty` DECIMAL(10,3) NOT NULL DEFAULT 0.000 COMMENT '在库量',
  `waste_amount` DECIMAL(10,2) DEFAULT 0.00 COMMENT '损耗金额',
  `loss_ratio` DECIMAL(5,4) COMMENT '损耗率＝损耗量/入库量',
  `stock_age_days` INT DEFAULT 0 COMMENT '库龄天数',
  `turnover_days` DECIMAL(10,2) COMMENT '周转天数',
  `remaining_days` INT COMMENT '剩余效期',
  `expire_qty` DECIMAL(10,3) DEFAULT 0.000 COMMENT '到期未售量',
  `etl_time` DATETIME NOT NULL COMMENT 'ETL 写入时间',
  `metric_version` INT NOT NULL DEFAULT 1 COMMENT '指标口径版本',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_rpt_waste` (`stat_date`, `batch_id`),
  KEY `idx_rpt_waste_supplier` (`stat_date`, `supplier_id`),
  KEY `idx_rpt_waste_store` (`stat_date`, `store_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='批次损耗与周转汇总（反范式宽表）';

-- [FIN 账务与经营分析] fin_refund_log | 退款动作与幂等台账（FIN 侧）
--   来源：fci-fin/docs/ddl/fci_fin.sql（退款幂等台账，与 oms_refund_record 分离）
CREATE TABLE IF NOT EXISTS `fin_refund_log` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `pay_id` BIGINT NOT NULL COMMENT '原支付流水ID（fin_payment.id，逻辑外键）',
  `pay_no` VARCHAR(32) NOT NULL COMMENT '原支付流水号，便于对账检索',
  `refund_no` VARCHAR(32) NOT NULL COMMENT '退款单号',
  `refund_amount` DECIMAL(10,2) NOT NULL COMMENT '本次退款金额',
  `idempotent_key` VARCHAR(64) NOT NULL COMMENT '退款幂等键（订单+行+序号）',
  `reason` VARCHAR(255) COMMENT '退款原因',
  `refund_status` TINYINT NOT NULL DEFAULT 0 COMMENT '退款状态（枚举：0-已发起 1-成功 2-失败）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_refund_log_idempotent_key` (`idempotent_key`),
  KEY `idx_refund_log_pay` (`pay_id`),
  KEY `idx_refund_log_no` (`refund_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='退款动作与幂等台账（FIN 侧）';

-- ===== SYS 人事/排班补充表（原 fci_employee 存量表，统一并入 fci_retail）=====
CREATE TABLE IF NOT EXISTS `employee_attendance` (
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
  `locked_flag` tinyint NOT NULL DEFAULT '0' COMMENT '用于算薪后锁定',
  `source` tinyint NOT NULL DEFAULT '1' COMMENT '1导入 2手工 3补卡',
  `create_time` datetime NOT NULL,
  `update_time` datetime NOT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_attendance_emp_date` (`employee_id`,`work_date`),
  KEY `idx_attendance_store_date` (`store_id`,`work_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='考勤日汇总';
CREATE TABLE IF NOT EXISTS `employee_attendance_record` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `employee_id` bigint NOT NULL,
  `punch_time` datetime NOT NULL,
  `device_id` varchar(50) DEFAULT NULL,
  `source` tinyint NOT NULL DEFAULT '1' COMMENT '1打卡机 2手工补卡',
  `create_time` datetime NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_punch_emp_time` (`employee_id`,`punch_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='打卡明细（外部导入）';
CREATE TABLE IF NOT EXISTS `employee_employee_certificate` (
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='员工证照台账';
CREATE TABLE IF NOT EXISTS `employee_leave_balance` (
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='假期余额';
CREATE TABLE IF NOT EXISTS `employee_leave_request` (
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='请假单';
CREATE TABLE IF NOT EXISTS `employee_shift` (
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='班次定义';
CREATE TABLE IF NOT EXISTS `employee_work_schedule` (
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='排班（一人一天最多一班）';

SET FOREIGN_KEY_CHECKS = 1;
