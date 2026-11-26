-- fci_employee 初始化脚本（design.md §9）。由 mysql 容器 /docker-entrypoint-initdb.d 首次启动时执行。
-- 8 张 t_* 表逐字取自旧项目 fci-employee/src/main/resources/db/schema.sql，
-- 并合并 migration/V1_1__employee_last_login.sql 追加的 t_employee.last_login_time 列；
-- 种子取自旧 seed.sql（门店 3 / 角色 5 / 权限 19 / 员工 5 / 授权绑定 42 行），
-- 权限码按 design.md §8 替换为新码，pwd_hash 复用既有已验证 bcrypt 值（对应 123456）。
-- 建表顺序由外键依赖决定：t_store → t_employee → t_role → t_permission → t_employee_role
--                        → t_role_permission → t_approval_record → t_operation_log
USE `fci_employee`;
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- [STORE] t_store | 门店档案（本模块只读依赖）
CREATE TABLE IF NOT EXISTS `t_store` (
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
  `manager_emp_id` BIGINT COMMENT '店长员工ID（逻辑外键，避免与 t_employee.store_id 互指成环）',
  `supports_delivery` TINYINT NOT NULL DEFAULT 1 COMMENT '是否支持配送',
  `supports_pickup` TINYINT NOT NULL DEFAULT 1 COMMENT '是否支持自提',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-停业 1-营业 2-筹备中）',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_store_store_code` (`store_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='门店档案';

-- [SYS] t_employee | 员工与账号
CREATE TABLE IF NOT EXISTS `t_employee` (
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
  `entry_date` DATE COMMENT '入职日期',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态（枚举：0-离职 1-在职 2-冻结）',
  `last_login_time` DATETIME NULL COMMENT '最近登录时间',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_employee_emp_no` (`emp_no`),
  UNIQUE KEY `uk_employee_phone` (`phone`),
  UNIQUE KEY `uk_employee_login_name` (`login_name`),
  CONSTRAINT `fk_employee_store_id` FOREIGN KEY (`store_id`) REFERENCES `t_store` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='员工与账号';

-- [SYS] t_role | 角色
CREATE TABLE IF NOT EXISTS `t_role` (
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

-- [SYS] t_permission | 权限点
CREATE TABLE IF NOT EXISTS `t_permission` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `perm_code` VARCHAR(80) NOT NULL COMMENT '权限编码，如 employee:list',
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

-- [SYS] t_employee_role | 员工-角色关联（M:N 中间表）
CREATE TABLE IF NOT EXISTS `t_employee_role` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `employee_id` BIGINT NOT NULL COMMENT '员工ID',
  `role_id` BIGINT NOT NULL COMMENT '角色ID',
  `grant_by` BIGINT COMMENT '授权人员工ID',
  `grant_time` DATETIME NOT NULL COMMENT '授权时间',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_employee_role` (`employee_id`, `role_id`),
  CONSTRAINT `fk_employee_role_employee_id` FOREIGN KEY (`employee_id`) REFERENCES `t_employee` (`id`),
  CONSTRAINT `fk_employee_role_role_id` FOREIGN KEY (`role_id`) REFERENCES `t_role` (`id`),
  CONSTRAINT `fk_employee_role_grant_by` FOREIGN KEY (`grant_by`) REFERENCES `t_employee` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='员工-角色关联（M:N 中间表）';

-- [SYS] t_role_permission | 角色-权限关联（M:N 中间表）
CREATE TABLE IF NOT EXISTS `t_role_permission` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `role_id` BIGINT NOT NULL COMMENT '角色ID',
  `perm_id` BIGINT NOT NULL COMMENT '权限ID',
  `create_time` DATETIME NOT NULL COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记：0-正常 1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_perm` (`role_id`, `perm_id`),
  CONSTRAINT `fk_role_permission_role_id` FOREIGN KEY (`role_id`) REFERENCES `t_role` (`id`),
  CONSTRAINT `fk_role_permission_perm_id` FOREIGN KEY (`perm_id`) REFERENCES `t_permission` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色-权限关联（M:N 中间表）';

-- [SYS] t_approval_record | 敏感操作审批留痕
CREATE TABLE IF NOT EXISTS `t_approval_record` (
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
  KEY `idx_approval_approver` (`approver_emp_id`, `approve_result`),
  CONSTRAINT `fk_approval_record_apply_emp_id` FOREIGN KEY (`apply_emp_id`) REFERENCES `t_employee` (`id`),
  CONSTRAINT `fk_approval_record_approver_emp_id` FOREIGN KEY (`approver_emp_id`) REFERENCES `t_employee` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='敏感操作审批留痕';

-- [SYS] t_operation_log | 操作审计日志（流水表：无 update_time / is_deleted）
CREATE TABLE IF NOT EXISTS `t_operation_log` (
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

SET FOREIGN_KEY_CHECKS = 1;

-- ============================== 种子数据 ==============================

-- 门店（3）
INSERT INTO `t_store` (`id`, `store_code`, `store_name`, `region`, `address`, `longitude`, `latitude`, `contact_phone`,
                       `store_type`, `area_m2`, `business_hours`, `open_date`, `manager_emp_id`, `supports_delivery`,
                       `supports_pickup`, `status`, `create_time`, `update_time`, `is_deleted`)
VALUES (1, 'S001', '望江路店', '西南区', '成都市武侯区望江路 1 号', 104.083100, 30.630100, '028-85550001', 1, 320.00,
        '07:30-22:00', '2024-03-01', 1, 1, 1, 1, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (2, 'S002', '玉林路店', '西南区', '成都市武侯区玉林路 18 号', 104.064200, 30.628500, '028-85550002', 1, 260.00,
        '07:30-22:30', '2024-05-18', 4, 1, 1, 1, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (3, 'S003', '春熙路店', '西南区', '成都市锦江区春熙路 66 号', 104.081000, 30.657000, '028-85550003', 1, 410.00,
        '08:00-23:00', '2024-09-01', NULL, 1, 1, 1, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0);

-- 角色（5，均为内置角色）
INSERT INTO `t_role` (`id`, `role_code`, `role_name`, `data_scope`, `is_builtin`, `remark`, `status`, `create_time`,
                      `update_time`, `is_deleted`)
VALUES (1, 'ADMIN', '系统管理员', 'ALL', 1, '总部管理员，拥有全部权限点', 1, '2026-01-01 00:00:00',
        '2026-01-01 00:00:00', 0),
       (2, 'STORE_MANAGER', '店长', 'STORE', 1, '本店员工与额度管理、审批', 1, '2026-01-01 00:00:00',
        '2026-01-01 00:00:00', 0),
       (3, 'DUTY_MANAGER', '值班经理', 'STORE', 1, '本店审批与改价、报损', 1, '2026-01-01 00:00:00',
        '2026-01-01 00:00:00', 0),
       (4, 'CASHIER', '收银员', 'STORE', 1, '仅可发起审批', 1, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (5, 'WAREHOUSE', '仓管', 'STORE', 1, '审批发起与报损登记', 1, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0);

-- 权限点（19，权限码按 design.md §8 映射；均 perm_type=3 接口权限，parent_id=0）
INSERT INTO `t_permission` (`id`, `perm_code`, `perm_name`, `perm_type`, `parent_id`, `api_path`, `sort_order`,
                            `create_time`, `update_time`, `is_deleted`)
VALUES (1, 'employee:list', '员工列表', 3, 0, '/employees/page', 1, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (2, 'employee:add', '员工入职', 3, 0, '/employees', 2, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (3, 'employee:edit', '员工编辑', 3, 0, '/employees/{empId}', 3, '2026-01-01 00:00:00',
        '2026-01-01 00:00:00', 0),
       (4, 'employee:leave', '员工离职停用', 3, 0, '/employees/{empId}:disable-on-leave', 4,
        '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (5, 'employee:reset', '重置员工密码', 3, 0, '/employees/{empId}/password', 5, '2026-01-01 00:00:00',
        '2026-01-01 00:00:00', 0),
       (6, 'employee:grant', '员工授权', 3, 0, '/employees/{empId}/roles', 6, '2026-01-01 00:00:00',
        '2026-01-01 00:00:00', 0),
       (7, 'employee:quota', '额度调整', 3, 0, '/employees/{empId}/approval-limit', 7, '2026-01-01 00:00:00',
        '2026-01-01 00:00:00', 0),
       (8, 'role:list', '角色列表', 3, 0, '/roles/page', 8, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (9, 'role:add', '角色新增', 3, 0, '/roles', 9, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (10, 'role:edit', '角色编辑', 3, 0, '/roles/{roleId}', 10, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (11, 'role:del', '角色删除', 3, 0, '/roles/{roleId}', 11, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (12, 'role:grant', '角色授权', 3, 0, '/roles/{roleId}/permissions', 12, '2026-01-01 00:00:00',
        '2026-01-01 00:00:00', 0),
       (13, 'perm:list', '权限树', 3, 0, '/permissions/tree', 13, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (14, 'approval:list', '审批待办列表', 3, 0, '/approvals/page', 14, '2026-01-01 00:00:00',
        '2026-01-01 00:00:00', 0),
       (15, 'approval:submit', '提交审批', 3, 0, '/approvals', 15, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (16, 'approval:decide', '审批裁决', 3, 0, '/approvals/{approvalNo}:decide', 16, '2026-01-01 00:00:00',
        '2026-01-01 00:00:00', 0),
       (17, 'audit:read', '审计日志查询', 3, 0, '/operation-logs/page', 17, '2026-01-01 00:00:00',
        '2026-01-01 00:00:00', 0),
       (18, 'art:price:change', '改价', 3, 0, NULL, 18, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (19, 'stk:waste:record', '报损登记', 3, 0, NULL, 19, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0);

-- 角色-权限绑定
-- ADMIN：全部 19 个权限点
INSERT INTO `t_role_permission` (`id`, `role_id`, `perm_id`, `create_time`, `update_time`, `is_deleted`)
VALUES (1, 1, 1, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (2, 1, 2, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (3, 1, 3, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (4, 1, 4, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (5, 1, 5, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (6, 1, 6, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (7, 1, 7, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (8, 1, 8, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (9, 1, 9, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (10, 1, 10, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (11, 1, 11, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (12, 1, 12, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (13, 1, 13, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (14, 1, 14, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (15, 1, 15, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (16, 1, 16, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (17, 1, 17, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (18, 1, 18, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (19, 1, 19, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0);
-- STORE_MANAGER：employee:* + 额度 + 角色/权限查询 + 审批 + 日志 + 改价 + 报损
INSERT INTO `t_role_permission` (`id`, `role_id`, `perm_id`, `create_time`, `update_time`, `is_deleted`)
VALUES (20, 2, 1, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (21, 2, 2, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (22, 2, 3, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (23, 2, 4, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (24, 2, 5, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (25, 2, 6, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (26, 2, 7, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (27, 2, 8, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (28, 2, 13, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (29, 2, 14, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (30, 2, 15, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (31, 2, 16, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (32, 2, 17, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (33, 2, 18, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (34, 2, 19, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0);
-- DUTY_MANAGER：审批 list/submit/decide + 改价 + 报损
INSERT INTO `t_role_permission` (`id`, `role_id`, `perm_id`, `create_time`, `update_time`, `is_deleted`)
VALUES (35, 3, 14, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (36, 3, 15, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (37, 3, 16, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (38, 3, 18, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (39, 3, 19, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0);
-- CASHIER：审批提交
INSERT INTO `t_role_permission` (`id`, `role_id`, `perm_id`, `create_time`, `update_time`, `is_deleted`)
VALUES (40, 4, 15, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0);
-- WAREHOUSE：审批提交 + 报损
INSERT INTO `t_role_permission` (`id`, `role_id`, `perm_id`, `create_time`, `update_time`, `is_deleted`)
VALUES (41, 5, 15, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (42, 5, 19, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0);

-- 员工（5，口令统一 123456）
INSERT INTO `t_employee` (`id`, `emp_no`, `emp_name`, `phone`, `store_id`, `login_name`, `pwd_hash`, `job_title`,
                          `approval_limit`, `health_cert_no`, `health_cert_expire`, `entry_date`, `status`,
                          `create_time`, `update_time`, `is_deleted`)
VALUES (1, '1001', '陈店长', '13800000001', 1, 'manager',
        '{bcrypt}$2a$10$6jq.0vWyZl.aW/cbWyehSe5MNgnTdaZuTmYPymjyYYh6ornYWVBua', '店长', 5000.00, NULL, NULL,
        '2026-01-01', 1, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (2, '1002', '李收银', '13800000002', 1, 'cashier',
        '{bcrypt}$2a$10$6jq.0vWyZl.aW/cbWyehSe5MNgnTdaZuTmYPymjyYYh6ornYWVBua', '收银员', 0.00, NULL, NULL,
        '2026-01-01', 1, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (3, '1003', '王值班', '13800000003', 1, 'duty',
        '{bcrypt}$2a$10$6jq.0vWyZl.aW/cbWyehSe5MNgnTdaZuTmYPymjyYYh6ornYWVBua', '值班经理', 2000.00, NULL, NULL,
        '2026-01-01', 1, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (4, '1004', '赵仓管', '13800000004', 2, 'warehouse',
        '{bcrypt}$2a$10$6jq.0vWyZl.aW/cbWyehSe5MNgnTdaZuTmYPymjyYYh6ornYWVBua', '仓管', 0.00, NULL, NULL,
        '2026-01-01', 1, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (5, '1005', '系统管理员', '13800000005', NULL, 'admin',
        '{bcrypt}$2a$10$6jq.0vWyZl.aW/cbWyehSe5MNgnTdaZuTmYPymjyYYh6ornYWVBua', '系统管理员', 100000.00, NULL, NULL,
        '2026-01-01', 1, '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0);

-- 员工-角色绑定（授权人为 admin，员工 id=5）
INSERT INTO `t_employee_role` (`id`, `employee_id`, `role_id`, `grant_by`, `grant_time`, `create_time`, `update_time`,
                               `is_deleted`)
VALUES (1, 1, 2, 5, '2026-01-01 00:00:00', '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (2, 2, 4, 5, '2026-01-01 00:00:00', '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (3, 3, 3, 5, '2026-01-01 00:00:00', '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (4, 4, 5, 5, '2026-01-01 00:00:00', '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0),
       (5, 5, 1, 5, '2026-01-01 00:00:00', '2026-01-01 00:00:00', '2026-01-01 00:00:00', 0);