-- ============================================================
-- fci_retail 测试数据总脚本（9 个业务域）
-- 生成时间：2026-12-10
-- 导入方式（必须指定 utf8mb4，否则中文会双重编码）：
--   mysql -uroot -p123456 -h127.0.0.1 --default-character-set=utf8mb4 \
--     < docs/sql/fci_retail_seed.sql
-- 幂等：全部 REPLACE INTO，按主键覆盖，可重复执行。
-- 顺序：SYS -> ART -> PUR -> STK -> STORE -> OMP -> OMS -> CRM -> FIN
-- ============================================================
CREATE DATABASE IF NOT EXISTS fci_retail DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE fci_retail;
SET NAMES utf8mb4;

-- ===== 来源：fci-employee/docs/seed/employee_seed.sql =====
-- 员工域（SYS）测试数据，表名按 C-PREFIX@1 命名，固定主键供跨模块引用。
-- 可重复执行：统一使用 REPLACE，保证契约固定行（id=1）取值为准。

-- 员工：id=1 张三 / id=2 李四（口令统一 123456）
REPLACE INTO `employee_employee` (`id`, `emp_no`, `emp_name`, `phone`, `store_id`, `login_name`, `pwd_hash`,
                                  `job_title`, `approval_limit`, `health_cert_no`, `health_cert_expire`, `entry_date`, `status`,
                                  `create_time`, `update_time`, `is_deleted`)
VALUES (1, 'E001', '张三', '13800000001', 1, 'zhangsan',
        '{bcrypt}$2a$10$6jq.0vWyZl.aW/cbWyehSe5MNgnTdaZuTmYPymjyYYh6ornYWVBua', '店长', 5000.00, 'HC-E001',
        '2028-12-31', '2026-01-01', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
       (2, 'E002', '李四', '13800000002', 1, 'lisi',
        '{bcrypt}$2a$10$6jq.0vWyZl.aW/cbWyehSe5MNgnTdaZuTmYPymjyYYh6ornYWVBua', '收银员', 0.00, 'HC-E002',
        '2028-12-31', '2026-01-01', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 角色：id=1 系统管理员
REPLACE INTO `employee_role` (`id`, `role_code`, `role_name`, `data_scope`, `is_builtin`, `remark`, `status`,
                              `create_time`, `update_time`, `is_deleted`)
VALUES (1, 'ADMIN', '系统管理员', 'ALL', 1, '系统内置角色，拥有全部权限点', 1, '2026-12-01 10:00:00',
        '2026-12-01 10:00:00', 0),
       (2, 'STORE_MANAGER', '店长', 'STORE', 1, '门店管理角色', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 权限点：id=1..3
REPLACE INTO `employee_permission` (`id`, `perm_code`, `perm_name`, `perm_type`, `parent_id`, `api_path`,
                                    `sort_order`, `create_time`, `update_time`, `is_deleted`)
VALUES (1, 'employee:list', '员工列表', 3, 0, '/employees/page', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
       (2, 'employee:add', '员工入职', 3, 0, '/employees', 2, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
       (3, 'employee:edit', '员工编辑', 3, 0, '/employees/{empId}', 3, '2026-12-01 10:00:00', '2026-12-01 10:00:00',
        0);

-- 员工-角色关联：(员工1, 角色1)
REPLACE INTO `employee_employee_role` (`id`, `employee_id`, `role_id`, `grant_by`, `grant_time`,
                                       `create_time`, `update_time`, `is_deleted`)
VALUES (1, 1, 1, 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
       (2, 2, 2, 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 角色-权限关联：系统管理员拥有全部种子权限点
REPLACE INTO `employee_role_permission` (`id`, `role_id`, `perm_id`, `create_time`, `update_time`, `is_deleted`)
VALUES (1, 1, 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
       (2, 1, 2, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
       (3, 1, 3, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
       (4, 2, 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 审批留痕
REPLACE INTO `employee_approval_record` (`id`, `approval_no`, `biz_type`, `biz_id`, `biz_no`, `apply_emp_id`,
                                         `apply_amount`, `need_level`, `approver_emp_id`, `approve_result`,
                                         `approve_time`, `approve_remark`, `snapshot_json`,
                                         `create_time`, `update_time`, `is_deleted`)
VALUES (1, 'AP20261201000101', 'PRICE', 90001, 'BATCH-20261201-01', 2, 320.00, 1, 1, 0, NULL, NULL,
        '{"batchNo":"BATCH-20261201-01","goodsName":"红富士苹果","oldPrice":9.9,"newPrice":6.9}', '2026-12-01 10:00:00',
        '2026-12-01 10:00:00', 0),
       (2, 'AP20261201000102', 'WASTE', 90002, 'WASTE-20261201-01', 2, 45.50, 1, 1, 1, '2026-12-01 11:00:00',
        '同意报损', '{"batchNo":"B20261201001","qty":5}', '2026-12-01 10:30:00', '2026-12-01 11:00:00', 0);

-- 操作审计
REPLACE INTO `employee_operation_log` (`id`, `operator_emp_id`, `operator_type`, `module`, `action`, `target_type`,
                                       `target_id`, `before_json`, `after_json`, `client_ip`, `create_time`)
VALUES (1, 1, 1, 'SYS', 'APPROVAL_SUBMIT', 'APPROVAL', 90001, NULL, '{"approvalNo":"AP20261201000101"}',
        '127.0.0.1', '2026-12-01 10:00:00'),
       (2, 1, 1, 'SYS', 'EMPLOYEE_UPDATE', 'EMPLOYEE', 2, '{"jobTitle":"收银员"}', '{"jobTitle":"值班经理"}',
        '127.0.0.1', '2026-12-01 10:30:00');

-- 班次：id=1 早班（供排班与接口默认参数引用）
REPLACE INTO `employee_shift` (`id`, `store_id`, `shift_code`, `shift_name`, `start_time`, `end_time`,
                               `break_minutes`, `cross_day`, `status`, `remark`, `create_time`, `update_time`,
                               `is_deleted`)
VALUES (1, 1, 'EARLY', '早班', '08:00:00', '16:00:00', 60, 0, 1, NULL, '2026-12-01 10:00:00', '2026-12-01 10:00:00',
        0),
       (2, 1, 'MID', '中班', '12:00:00', '20:00:00', 60, 0, 1, NULL, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 排班
REPLACE INTO `employee_work_schedule` (`id`, `store_id`, `employee_id`, `work_date`, `shift_id`, `status`,
                                       `published_by`, `published_time`, `remark`, `create_time`, `update_time`,
                                       `is_deleted`)
VALUES (1, 1, 1, '2026-12-01', 1, 1, 1, '2026-12-01 10:00:00', NULL, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
       (2, 1, 2, '2026-12-01', 2, 1, 1, '2026-12-01 10:00:00', NULL, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 考勤日汇总
REPLACE INTO `employee_attendance` (`id`, `employee_id`, `store_id`, `work_date`, `should_minutes`, `actual_minutes`,
                                    `late_minutes`, `early_minutes`, `absent_flag`, `overtime_minutes`,
                                    `locked_flag`, `source`, `create_time`, `update_time`, `is_deleted`)
VALUES (1, 1, 1, '2026-12-01', 420, 420, 0, 0, 0, 0, 0, 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
       (2, 2, 1, '2026-12-01', 420, 400, 10, 10, 0, 0, 0, 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 打卡明细
REPLACE INTO `employee_attendance_record` (`id`, `employee_id`, `punch_time`, `device_id`, `source`, `create_time`)
VALUES (1, 1, '2026-12-01 08:00:00', 'DEV-S001-01', 1, '2026-12-01 10:00:00'),
       (2, 2, '2026-12-01 08:10:00', 'DEV-S001-01', 1, '2026-12-01 10:00:00');

-- 员工证照
REPLACE INTO `employee_employee_certificate` (`id`, `employee_id`, `cert_type`, `cert_no`, `issuer`, `valid_from`,
                                              `valid_to`, `attachment`, `create_time`, `update_time`, `is_deleted`)
VALUES (1, 1, 'HEALTH', 'HC-E001', '成都市市场监督管理局', '2026-01-01', '2028-12-31', NULL,
        '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
       (2, 2, 'ONBOARD', 'OB-E002', '鲜果链人力资源部', '2026-01-01', '2026-12-31', NULL, '2026-12-01 10:00:00',
        '2026-12-01 10:00:00', 0);

-- 假期余额
REPLACE INTO `employee_leave_balance` (`id`, `employee_id`, `leave_type`, `year`, `total_hours`, `used_hours`,
                                       `create_time`, `update_time`, `is_deleted`)
VALUES (1, 1, 'ANNUAL', 2026, 80.00, 16.00, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
       (2, 2, 'ANNUAL', 2026, 80.00, 8.00, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 请假单
REPLACE INTO `employee_leave_request` (`id`, `employee_id`, `leave_type`, `start_time`, `end_time`, `duration_hours`,
                                        `reason`, `attachment`, `approval_no`, `status`, `create_time`, `update_time`,
                                        `is_deleted`)
VALUES (1, 1, 'ANNUAL', '2026-12-02 08:00:00', '2026-12-02 16:00:00', 8.00, '年假调休', NULL, 'AP20261201000101', 0,
        '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
       (2, 2, 'PERSONAL', '2026-12-03 08:00:00', '2026-12-03 12:00:00', 4.00, '家中有事', NULL, NULL, 1,
        '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- ===== 来源：fci-art/docs/seed/art_seed.sql =====
-- ═══════════ ART 商品与定价域测试数据 ═══════════
-- 依赖：无（art_category 为分类树根，art_brand.supplier_id / art_product 引用 id=1 主数据）
-- 幂等：固定主键 + INSERT IGNORE，可重复执行
-- 顺序：SYS → ART → PUR …

-- 商品分类：顶级「水果」+ 子级「浆果类」（物化路径 /1/ 与 /1/2/）
REPLACE INTO `art_category`
(`id`, `parent_id`, `category_name`, `category_code`, `level_no`, `path`, `near_expiry_days`, `storage_type`, `sort_order`, `status`, `create_time`, `update_time`, `is_deleted`) VALUES
(1, 0, '水果',   'FRUIT', 1, '/1/',   3, '常温', 1, 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 1, '浆果类', 'BERRY', 2, '/1/2/', 1, '冷藏', 1, 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 商品品牌
REPLACE INTO `art_brand`
(`id`, `brand_name`, `logo_url`, `supplier_id`, `is_own`, `sort_order`, `status`, `create_time`, `update_time`, `is_deleted`) VALUES
(1, '佳果源',   'https://cdn.example.com/brand/jiaguoyuan.png', 1, 0, 1, 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, '鲜丰果园', 'https://cdn.example.com/brand/xianfeng.png',   1, 1, 2, 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 商品 SPU（id=1 红富士苹果，id=2 智利蓝莓；status=2 销售中，供计价与上下架流转）
REPLACE INTO `art_product`
(`id`, `category_id`, `brand_id`, `product_code`, `product_name`, `pinyin_code`, `origin`, `storage_condition`, `default_grade`, `is_fresh`, `shelf_life_days`, `food_cert_flag`, `description`, `main_image_url`, `status`, `create_time`, `update_time`, `is_deleted`) VALUES
(1, 1, 1, 'PROD-FRUIT-0001', '红富士苹果', 'hfspg', '陕西洛川', '0-4℃冷藏', 'A', 1, 30, 1, '果径80mm 一级果', 'https://cdn.example.com/product/apple.png', 2, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 2, 2, 'PROD-BERRY-0001', '智利蓝莓',   'zllm',  '智利',     '0-4℃冷藏', 'B', 1,  7, 1, 'JJ级 果径14-16mm', 'https://cdn.example.com/product/blueberry.png', 2, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 商品 SKU（id=1 固定主数据 sku_code=FRUIT01001，单价 9.90，成本 6.50，销售中）
REPLACE INTO `art_sku`
(`id`, `product_id`, `sku_code`, `barcode`, `spec_json`, `weigh_type`, `sale_unit`, `tare_weight`, `pkg_weight`, `grade`, `shelf_life_days`, `price`, `cost_price`, `member_price`, `safety_qty`, `stock_threshold`, `min_order_qty`, `online_flag`, `status`, `create_time`, `update_time`, `is_deleted`) VALUES
(1, 1, 'FRUIT01001', '6901234500001', '{"净重":"500g","包装":"盒装"}', 1, '500g', 0.020, 5.500, 'A', 30, 9.90,  6.50,  8.90, 1.000, 10, 0.500, 1, 2, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 2, 'FRUIT01002', '6901234500002', '{"净重":"125g","包装":"盒装"}', 1, '500g', 0.010, 3.000, 'B',  7, 19.90, 13.00, 17.90, 1.000, 10, 0.500, 1, 2, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 价格方案（id=1 门店标价；id=2 全店会员价；生效窗口覆盖 2026-12）
REPLACE INTO `art_price_plan`
(`id`, `sku_id`, `store_id`, `batch_id`, `promo_id`, `price_type`, `price`, `discount_rate`, `effect_start`, `effect_end`, `stackable`, `priority`, `approval_id`, `operator_emp_id`, `status`, `create_time`, `update_time`, `is_deleted`) VALUES
(1, 1, 1, NULL, NULL, 1, 9.90, NULL,   '2026-12-01 00:00:00', '2026-12-31 23:59:59', 0, 1, NULL, 1, 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 1, 0, NULL, 1,    2, 8.90, 0.9000, '2026-12-01 00:00:00', '2026-12-31 23:59:59', 0, 2, NULL, 1, 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 促销活动（id=1 待开始，id=2 进行中）
REPLACE INTO `art_promotion`
(`id`, `promo_no`, `promo_name`, `promo_type`, `rule_json`, `stack_rule`, `scope_type`, `scope_json`, `start_time`, `end_time`, `budget_amount`, `used_amount`, `approval_id`, `status`, `create_time`, `update_time`, `is_deleted`) VALUES
(1, 'PR20261201001', '红富士苹果满50减5', 1, '{"满":50,"减":5}', 'WITH_COUPON', 3, '{"skuIds":[1]}', '2026-12-01 00:00:00', '2026-12-31 23:59:59', 1000.00, 0.00, NULL, 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 'PR20261201002', '会员日全场九折',     4, '{"折":0.9}',        'EXCLUSIVE',   1, '{"all":true}',  '2026-12-01 00:00:00', '2026-12-31 23:59:59',  500.00, 0.00, NULL, 2, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 陈列位（id=1 已绑定 SKU1，id=2 空位）
REPLACE INTO `art_shelf_position`
(`id`, `store_id`, `sku_id`, `position_code`, `area_code`, `shelf_no`, `layer_no`, `column_no`, `temp_zone`, `capacity`, `bind_time`, `status`, `create_time`, `update_time`, `is_deleted`) VALUES
(1, 1, 1,    'A01-1-1', '水果卖区', 'A01', 1, 1, '风幕柜', 20.000, '2026-12-01 10:00:00', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 1, NULL, 'A01-1-2', '水果卖区', 'A01', 1, 2, '风幕柜', 15.000, NULL,                  2, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- ===== 来源：fci-pur/docs/seed/pur_seed.sql =====
-- fci-pur 采购域测试数据（契约 C-SEED@1，按 SYS→ART→PUR 顺序导入）
-- 前提：fci_retail 已按新表名重建；本脚本只写 pur_* 表，跨域引用仅用固定 ID：
--   employee_employee id=1/2（创建人、验收人）、store_store id=1（收货门店）、art_sku id=1（采购 SKU）
-- 幂等：固定主键 + INSERT IGNORE，重复执行不产生主键/唯一键冲突

-- 供应商档案：id=1 为跨域固定主数据（下单与验收默认引用）
REPLACE INTO pur_supplier
(id, supplier_code, supplier_name, supplier_type, contact_person, contact_phone, tax_no, main_origin,
 credit_days, quote_discount, qualification_expire_date, cooperation_score, coop_status, audit_status, remark, create_time)
VALUES
(1, 'SUP-0001', '果源供应商', 1, '王建国', '13800000001', '91510181MA6C1234X5', '四川都江堰',
 15, 0.9500, '2030-06-30', 92.50, 1, 1, '中心仓主供，夏季果品为主', '2026-12-01 10:00:00'),
(2, 'SUP-0002', '都江堰猕猴桃合作社', 1, '李秀兰', '13800000002', '91510181MA6C5678Y6', '四川都江堰',
 30, 0.9200, '2030-12-31', 88.00, 0, 1, '暂停合作，待重新评估', '2026-12-01 10:00:00');

-- 供应商证照：id=1 合格证（检验检疫证明）为固定主数据；三件套齐全以满足 BR-09 索证校验
REPLACE INTO pur_supplier_certificate
(id, supplier_id, cert_type, cert_no, issue_org, valid_from, valid_to, file_url,
 verify_status, warn_days, last_check_date, create_time)
VALUES
(1, 1, 'QUARANTINE', 'JY-510181-2026-001', '都江堰市农业农村局', '2026-01-01', '2030-12-31',
 'oss://cert/quarantine-001.jpg', 1, 30, '2026-11-01', '2026-12-01 10:00:00'),
(2, 1, 'BUSINESS_LICENSE', 'BL-91510181-2026-01', '都江堰市市场监督管理局', '2026-01-01', '2030-06-30',
 'oss://cert/business-license-001.jpg', 1, 30, '2026-11-01', '2026-12-01 10:00:00'),
(3, 1, 'FOOD_LICENSE', 'SP-510181-2026-001', '都江堰市市场监督管理局', '2026-01-01', '2030-06-30',
 'oss://cert/food-license-001.jpg', 1, 30, '2026-11-01', '2026-12-01 10:00:00');

-- 采购订单：id=1 已下达（供验收示例与详情查询），id=2 待审批（供关闭/作废示例）
REPLACE INTO pur_purchase_order
(id, po_no, supplier_id, store_id, order_type, suggest_source, expect_arrive_date, arrive_window,
 total_amount, tax_amount, freight_amount, arrived_amount, credit_days, approval_id, creator_emp_id,
 status, cancel_reason, create_time)
VALUES
(1, 'PO20261208001', 1, 1, 1, '安全库存', '2026-12-09', '05:00-07:00',
 3600.00, 414.00, 0.00, 2340.00, 15, NULL, 1, 2, NULL, '2026-12-01 10:00:00'),
(2, 'PO20261201001', 1, 1, 2, '季节销量', '2026-12-02', '06:00-08:00',
 1000.00, 115.00, 50.00, 0.00, 15, 9001, 2, 1, NULL, '2026-12-01 10:00:00');

-- 采购明细：唯一键 (po_id, sku_id, grade_required)
REPLACE INTO pur_purchase_order_item
(id, po_id, sku_id, grade_required, purchase_qty, tax_price, no_tax_price, amount,
 arrived_qty, rejected_qty, last_arrive_time, create_time)
VALUES
(1, 1, 1, 'A', 300.000, 12.00, 10.62, 3600.00, 200.000, 0.000, '2026-12-09 06:30:00', '2026-12-01 10:00:00'),
(2, 2, 1, 'B', 100.000, 10.00, 8.85, 1000.00, 0.000, 0.000, NULL, '2026-12-01 10:00:00');

-- 到货验收单：id=1 合格入库（详情示例），id=2 待验收
REPLACE INTO pur_goods_receipt
(id, receipt_no, po_id, store_id, supplier_id, arrive_time, vehicle_no, cold_chain_temp,
 total_gross_weight, total_tare_weight, total_net_weight, total_amount, cert_check_status, status,
 reject_reason, operator_emp_id, approver_emp_id, create_time)
VALUES
(1, 'GR20261209001', 1, 1, 1, '2026-12-09 05:30:00', '川A12345', 4.50,
 230.000, 20.000, 200.000, 2340.00, 1, 1, NULL, 1, NULL, '2026-12-01 10:00:00'),
(2, 'GR20261209002', 2, 1, 1, '2026-12-02 06:00:00', '川A12345', 4.80,
 105.000, 5.000, 100.000, 0.00, 1, 0, NULL, 2, NULL, '2026-12-01 10:00:00');

-- 验收定级明细：净重 = 毛重 - 皮重（BR-02），batch_id 为入库批次（STK 域，样例可为空）
REPLACE INTO pur_receipt_item
(id, receipt_id, sku_id, grade, gross_weight, tare_weight, net_weight, deduction_weight,
 qualified_ratio, unit_price, amount, batch_id, reject_weight, issue_type, create_time)
VALUES
(1, 1, 1, 'A', 210.000, 10.000, 200.000, 5.000,
 0.9500, 12.00, 2340.00, NULL, 0.000, '', '2026-12-01 10:00:00'),
(2, 2, 1, 'B', 105.000, 5.000, 100.000, 0.000,
 0.9800, 10.00, 1000.00, NULL, 0.000, '', '2026-12-01 10:00:00');

-- ===== 来源：fci-stk/docs/seed/stk_seed.sql =====
-- ═══════════════════════════════════════════════════════════════
-- fci-stk 库存域测试数据（design C-SEED@1）
-- 执行顺序：SYS→ART→PUR→STK→STORE→OMP→OMS→CRM→FIN，本脚本为 STK 段
-- 固定主数据：stk_batch id=1（batch_no='B20261201001'，sku_id=1，store_id=1，
--   可用量 100.000，status=1）、stk_inventory id=1（sku_id=1，store_id=1，available_qty=100）
-- 幂等：INSERT IGNORE + 固定主键，重复执行不报错；时间统一 2026-12-01 10:00:00
-- ═══════════════════════════════════════════════════════════════

-- 库存批次：id=1 为跨模块固定主数据（PUR/OMS/ART 引用 sku_id=1、store_id=1）
REPLACE INTO stk_batch (id, batch_no, sku_id, store_id, shelf_position_id, receipt_id, po_id,
	supplier_id, grade, in_qty, available_qty, locked_qty, sold_qty, waste_qty, production_date,
	expire_date, remaining_days, near_expiry_flag, discount_rate, cost_price, check_time, status,
	create_time, update_time, is_deleted)
VALUES
	(1, 'B20261201001', 1, 1, 1, 1, 1, 1, 'A', 100.000, 100.000, 0.000, 0.000, 0.000,
	 '2026-11-25', '2026-12-31', 21, 0, NULL, 8.50, '2026-12-01 10:00:00', 1,
	 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
	(2, 'B20261201002', 1, 1, 1, 1, 1, 1, 'B', 50.000, 50.000, 0.000, 0.000, 0.000,
	 '2026-11-28', '2026-12-20', 10, 1, 0.9000, 6.80, NULL, 1,
	 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 库存汇总：id=1 为固定主数据（available_qty=100）
REPLACE INTO stk_inventory (id, sku_id, store_id, warehouse_qty, shelf_qty, frozen_qty,
	available_qty, in_transit_qty, safety_qty, warn_flag, last_check_time, version,
	create_time, update_time, is_deleted)
VALUES
	(1, 1, 1, 50.000, 100.000, 0.000, 100.000, 0.000, 10.000, 0, '2026-12-01 10:00:00', 0,
	 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
	(2, 2, 1, 20.000, 30.000, 0.000, 30.000, 0.000, 5.000, 0, NULL, 0,
	 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 库存锁定：订单号与 OMS 固定主数据 oms_order.order_no='O20261201001' 对齐
REPLACE INTO stk_inventory_lock (id, lock_no, order_id, order_no, batch_id, sku_id, store_id,
	lock_qty, released_qty, deducted_qty, lock_time, release_time, status, release_reason,
	create_time, update_time, is_deleted)
VALUES
	(1, 'LK2026120100001', 1, 'O20261201001', 1, 1, 1, 5.000, 0.000, 0.000,
	 '2026-12-01 10:00:00', '2026-12-01 10:10:00', 0, NULL,
	 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
	(2, 'LK2026120100002', 1, 'O20261201001', 2, 1, 1, 3.000, 3.000, 0.000,
	 '2026-12-01 10:00:00', '2026-12-01 10:10:00', 2, '超时未支付',
	 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 库存变动流水：type=1 采购入库、type=4 释放
REPLACE INTO stk_inventory_log (id, sku_id, store_id, batch_id, change_type, before_qty,
	change_qty, after_qty, ref_type, ref_no, operator_emp_id, remark, create_time)
VALUES
	(1, 1, 1, 1, 1, 0.000, 100.000, 100.000, 'RECEIPT', 'GR20261201001', 1,
	 '验收单 GR20261201001 入库', '2026-12-01 10:00:00'),
	(2, 1, 1, 2, 1, 0.000, 50.000, 50.000, 'RECEIPT', 'GR20261201002', 1,
	 '验收单 GR20261201002 入库', '2026-12-01 10:00:00');

-- 调拨单：id=1 status=1 审批中（可执行 approve 链路），id=2 status=4 已入库
REPLACE INTO stk_transfer_order (id, transfer_no, from_store_id, to_store_id, transfer_type,
	apply_reason, apply_emp_id, approval_id, total_apply_qty, total_out_qty, total_in_qty, diff_qty,
	carrier, out_time, in_time, deadline, status, create_time, update_time, is_deleted)
VALUES
	(1, 'TF20261201001', 1, 2, 1, '临期消化', 1, NULL, 20.000, 0.000, 0.000, 0.000,
	 '店间自提', NULL, NULL, '2026-12-01 10:00:00', 1,
	 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
	(2, 'TF20261201002', 1, 2, 1, '缺货', 1, 1, 10.000, 10.000, 10.000, 0.000,
	 '店间自提', '2026-12-01 10:00:00', '2026-12-01 10:00:00', '2026-12-01 10:00:00', 4,
	 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 调拨明细：按批次
REPLACE INTO stk_transfer_item (id, transfer_id, sku_id, batch_id, apply_qty, out_qty, in_qty,
	diff_qty, cost_price, diff_reason, handle_type, create_time, update_time, is_deleted)
VALUES
	(1, 1, 1, 1, 10.000, 0.000, 0.000, 0.000, 8.50, NULL, NULL,
	 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
	(2, 1, 1, 2, 10.000, 0.000, 0.000, 0.000, 6.80, NULL, NULL,
	 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 盘点单：id=1 待盘，id=2 已完成
REPLACE INTO stk_stocktake (id, stocktake_no, store_id, stocktake_type, scope_json, plan_date,
	start_time, end_time, diff_count, diff_amount, operator_emp_id, checker_emp_id, approval_id,
	status, create_time, update_time, is_deleted)
VALUES
	(1, 'ST20261201001', 1, 1, '{"skus":[1,2]}', '2026-12-01', NULL, NULL, 0, 0.00, 1, NULL, NULL,
	 0, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
	(2, 'ST20261201002', 1, 2, NULL, '2026-12-01', '2026-12-01 10:00:00', '2026-12-01 11:00:00',
	 1, 17.00, 1, 2, NULL, 3, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 盘点明细：id=1 盘亏 2kg 失水
REPLACE INTO stk_stocktake_item (id, stocktake_id, sku_id, batch_id, shelf_position_id,
	book_qty, real_qty, diff_qty, unit_cost, diff_amount, reason, handle_type, create_time,
	update_time, is_deleted)
VALUES
	(1, 1, 1, 1, 1, 100.000, 98.000, -2.000, 8.50, -17.00, '失水', 2,
	 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
	(2, 1, 1, 2, 1, 50.000, 50.000, 0.000, 6.80, 0.00, NULL, NULL,
	 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 报损与转制记录：id=1 报损、id=2 转制果切
REPLACE INTO stk_waste_record (id, waste_no, store_id, sku_id, batch_id, target_sku_id, waste_type,
	waste_qty, net_weight, unit_cost, waste_amount, reason_code, evidence_url, approval_id,
	operator_emp_id, occur_time, handle_status, create_time, update_time, is_deleted)
VALUES
	(1, 'WS20261201001', 1, 1, 1, NULL, 1, 5.000, 2.500, 8.50, 42.50, 'ROT',
	 'waste-20261201-1.jpg', 1, 1, '2026-12-01 10:00:00', 1,
	 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
	(2, 'WS20261201002', 1, 1, 2, 2, 2, 2.000, 1.000, 6.80, 13.60, 'CRUSH',
	 'waste-20261201-2.jpg', 1, 1, '2026-12-01 10:00:00', 2,
	 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- ===== 来源：fci-store/docs/seed/store_seed.sql =====
-- ═══════════ STORE 门店域测试数据（C-SEED@1 store 部分）═══════════
-- 幂等：固定主键 + INSERT IGNORE；固定主数据 store_store.id = 1（store_code='S001'）供跨模块引用。
-- 导入顺序：SYS → ART → PUR → STK → STORE → OMP → OMS → CRM → FIN。

-- 门店档案
REPLACE INTO store_store
(id, store_code, store_name, region, address, longitude, latitude, contact_phone, store_type, area_m2,
 business_hours, open_date, manager_emp_id, supports_delivery, supports_pickup, status,
 create_time, update_time, is_deleted)
VALUES
(1, 'S001', '中心店', '华南', '桂林市中山中路1号', 116.400000, 39.900000, '0773-1234567', 1, 120.00,
 '07:30-22:00', '2026-01-01', 1, 1, 1, 1,
 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 'S002', '城南店', '华南', '桂林市中山南路2号', 116.410000, 39.910000, '0773-7654321', 1, 90.00,
 '08:00-21:30', '2026-02-01', 2, 1, 0, 1,
 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 门店证照
REPLACE INTO store_store_license
(id, store_id, license_type, license_no, issue_org, valid_from, valid_to, file_url, verify_status,
 last_check_date, regulator_check_date, warn_days, create_time, update_time, is_deleted)
VALUES
(1, 1, 'FOOD', 'JY1234567890', '桂林市市场监督管理局', '2026-01-01', '2027-12-31',
 '/files/license/food-1.pdf', 1, '2026-11-01', '2026-10-15', 60,
 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 1, 'BUSINESS', 'BL1234567890', '桂林市市场监督管理局', '2026-01-01', '2028-12-31',
 '/files/license/business-1.pdf', 1, '2026-11-01', '2026-10-15', 60,
 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 食安台账
REPLACE INTO store_food_safety_ledger
(id, store_id, ledger_type, biz_date, sku_id, batch_id, record_json, operator_emp_id, checker_emp_id,
 check_result, attachment_url, create_time, update_time, is_deleted)
VALUES
(1, 1, 'INBOUND', '2026-12-01', 1, 1, '{"supplier":"果源供应商","temperature":4.5}', 1, 2,
 1, '/files/ledger/inbound-1.jpg', '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 1, 'TEMP', '2026-12-02', 1, 1, '{"temperature":3.8,"humidity":65}', 2, 1,
 1, '/files/ledger/temp-1.jpg', '2026-12-02 09:00:00', '2026-12-02 09:00:00', 0);

-- 收银台与设备
REPLACE INTO store_counter
(id, store_id, counter_code, counter_name, counter_type, device_no, scale_no, printer_no,
 offline_capable, status, create_time, update_time, is_deleted)
VALUES
(1, 1, 'A01', '一号收银台', 1, 'POS001', 'SC001', 'PR001', 0, 1,
 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 1, 'A02', '二号收银台', 1, 'POS002', 'SC002', 'PR002', 1, 1,
 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 收银台班次岗位表
REPLACE INTO store_counter_shift
(id, counter_id, store_id, shift_date, shift_time, cashier_emp_id, scheduled_by, status,
 create_time, update_time, is_deleted)
VALUES
(1, 1, 1, '2026-12-01', '早班', 1, 1, 0,
 '2026-12-01 08:00:00', '2026-12-01 08:00:00', 0),
(2, 1, 1, '2026-12-01', '中班', 2, 1, 0,
 '2026-12-01 08:00:00', '2026-12-01 08:00:00', 0);

-- 收银员排班明细表
REPLACE INTO store_cashier_shift_detail
(id, cashier_emp_id, counter_id, shift_date, shift_time, shift_start, shift_end, start_cash, remark,
 create_time, update_time, is_deleted)
VALUES
(1, 1, 1, '2026-12-01', '早班', '2026-12-01 08:00:00', '2026-12-01 14:00:00', 500.00, '正常开班',
 '2026-12-01 08:00:00', '2026-12-01 08:00:00', 0),
(2, 2, 1, '2026-12-01', '中班', '2026-12-01 14:00:00', '2026-12-01 20:00:00', 500.00, '正常开班',
 '2026-12-01 14:00:00', '2026-12-01 14:00:00', 0);

-- 交接班记录
REPLACE INTO store_shift_handover
(id, store_id, counter_id, shift_date, shift_time, from_emp_id, to_emp_id, handover_cash, sale_amount,
 cash_amount, diff_amount, ticket_no_list, checker_emp_id, sign_time, status,
 create_time, update_time, is_deleted)
VALUES
(1, 1, 1, '2026-12-01', '早班', 1, 2, 3000.00, 5000.00, 3000.00, 0.00, '', 2,
 '2026-12-01 14:00:00', 1, '2026-12-01 14:00:00', '2026-12-01 14:00:00', 0),
(2, 1, 1, '2026-12-01', '中班', 2, 1, 3200.00, 4200.00, 3200.00, 0.00, '', 1,
 '2026-12-01 20:00:00', 1, '2026-12-01 20:00:00', '2026-12-01 20:00:00', 0);

-- 称重与复秤记录（只追加，无 update_time / is_deleted）
REPLACE INTO store_weighing_record
(id, weigh_no, store_id, counter_id, order_id, order_item_id, sku_id, batch_id, weigh_source,
 gross_weight, tare_weight, net_weight, unit_price, calc_amount, diff_amount, diff_flag,
 scale_no, operator_emp_id, approval_id, create_time)
VALUES
(1, 'W20261201001', 1, 1, 1, 1, 1, 1, 1, 1.500, 0.200, 1.300, 9.90, 25.74, 0.00, 0,
 'SC001', 1, NULL, '2026-12-01 10:00:00'),
(2, 'W20261201002', 1, 1, 1, 2, 1, 1, 1, 2.000, 0.100, 1.900, 9.90, 37.62, 0.00, 0,
 'SC001', 1, NULL, '2026-12-01 10:05:00');

-- 日结单与长短款核对
REPLACE INTO store_daily_settlement
(id, store_id, counter_id, biz_date, order_count, receivable_amount, received_amount, cash_amount,
 wechat_amount, alipay_amount, platform_amount, refund_amount, diff_amount, diff_level, diff_reason,
 cashier_emp_id, checker_emp_id, approval_id, sign_url, status, create_time, update_time, is_deleted)
VALUES
(1, 1, 1, '2026-12-01', 10, 198.00, 198.00, 98.00, 100.00, 0.00, 0.00, 0.00, 0.00, 1, '平账',
 1, 2, NULL, '/files/settlement/20261201-a01.png', 1,
 '2026-12-01 22:00:00', '2026-12-01 22:00:00', 0),
(2, 1, 0, '2026-12-01', 20, 396.00, 395.50, 196.00, 199.50, 0.00, 0.00, 0.00, -0.50, 1, '找零误差',
 1, 2, NULL, '/files/settlement/20261201-all.png', 1,
 '2026-12-01 22:30:00', '2026-12-01 22:30:00', 0);

-- 店内预订与定金锁货
REPLACE INTO store_reservation
(id, book_no, store_id, member_id, sku_id, batch_id, reserve_qty, total_amount, deposit_amount,
 balance_amount, pickup_deadline, pickup_code, order_id, status, create_time, update_time, is_deleted)
VALUES
(1, 'R20261201001', 1, 1, 1, 1, 2.000, 100.00, 20.00, 80.00, '2026-12-10 18:00:00', 'P001', 1, 1,
 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 'R20261201002', 1, 1, 1, 1, 1.000, 50.00, 10.00, 40.00, '2026-12-11 18:00:00', 'P002', NULL, 2,
 '2026-12-01 11:00:00', '2026-12-01 11:00:00', 0);

-- ===== 来源：fci-omp/docs/seed/omp_seed.sql =====
-- OMP 线上商城域测试数据（C-SEED@1）
-- 幂等：固定主键 + INSERT IGNORE，可重复执行。

-- 1. omp_platform 第三方平台档案
REPLACE INTO omp_platform
(id, platform_code, platform_name, api_type, app_id, commission_rate, auto_accept, sync_status, last_sync_time, status, create_time, update_time, is_deleted)
VALUES
(1, 'MT', '美团', 'OPEN_API', 'app-mt-001', 0.1000, 1, 1, '2026-12-01 10:00:00', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 'ELE', '饿了么', 'OPEN_API', 'app-ele-001', 0.0800, 0, 1, '2026-12-01 10:00:00', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 2. omp_platform_sku_mapping 平台商品与本地 SKU 映射
REPLACE INTO omp_platform_sku_mapping
(id, platform_id, platform_sku_id, platform_shop_id, sku_id, store_id, platform_price, price_diff_limit, mapping_status, last_sync_time, hang_reason, create_time, update_time, is_deleted)
VALUES
(1, 1, 'MT-SKU-001', 'MT-SHOP-01', 1, 1, 8.90, 2.00, 2, '2026-12-01 10:00:00', NULL, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 2, 'ELE-SKU-001', 'ELE-SHOP-01', 1, 1, 9.90, 2.00, 1, '2026-12-01 10:00:00', NULL, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 3. omp_channel_alloc 渠道可售量分配与同步
REPLACE INTO omp_channel_alloc
(id, sku_id, store_id, channel, alloc_ratio, total_available, alloc_qty, locked_qty, sellable_qty, conservative_flag, sync_status, sync_time, fail_reason, create_time, update_time, is_deleted)
VALUES
(1, 1, 1, 'MEITUAN', 0.5000, 100.000, 50.000, 0.000, 50.000, 0, 1, '2026-12-01 10:00:00', NULL, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 1, 1, 'SELF_MP', 0.3000, 100.000, 30.000, 0.000, 30.000, 0, 0, '2026-12-01 10:00:00', NULL, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 4. omp_delivery_area 配送范围与时效承诺
REPLACE INTO omp_delivery_area
(id, store_id, area_code, area_name, polygon_json, radius_km, delivery_fee, free_threshold, promise_minutes, peak_promise_minutes, rider_strategy, time_slots, status, create_time, update_time, is_deleted)
VALUES
(1, 1, 'AREA001', '中心店商圈', '[[116.40,39.90],[116.41,39.90],[116.41,39.91],[116.40,39.91]]', 3.00, 3.00, 39.00, 45, 60, 'SELF_FIRST', '09:00-21:00', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 1, 'AREA002', '中山路商圈', '[[116.41,39.90],[116.42,39.90],[116.42,39.91],[116.41,39.91]]', 2.00, 5.00, 59.00, 60, 75, 'COMPARE', '10:00-20:00', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 5. omp_review 购买评价
REPLACE INTO omp_review
(id, order_id, order_item_id, member_id, sku_id, store_id, score_quality, score_delivery, score_service, content, image_json, issue_type, ticket_id, reply_content, reply_time, visible_flag, create_time, update_time, is_deleted)
VALUES
(1, 1, 1, 1, 1, 1, 5, 5, 5, '水果很新鲜，配送很快', '[]', 'NONE', NULL, '感谢您的评价，我们会持续改进', '2026-12-01 10:00:00', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 1, 1, 2, 1, 1, 3, 4, 4, '有一个苹果轻微磕碰', '[]', 'BAD_FRUIT', NULL, NULL, NULL, 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- ===== 来源：fci-oms/docs/seed/oms_seed.sql =====
-- fci-oms 订单域测试数据（C-SEED@1）
-- 依赖前置模块主数据：store_store.id=1、crm_member.id=1、art_sku.id=1、stk_batch.id=1、pur_supplier.id=1、employee_employee.id=1
-- 幂等：重复执行使用 INSERT IGNORE，固定主键


-- 订单主表：id=1 为跨模块固定主数据（order_no='O20261201001', store_id=1, member_id=1）
REPLACE INTO oms_order
(id, order_no, member_id, store_id, platform_id, channel, order_type, status, pay_status,
 goods_amount, discount_amount, freight_amount, pack_amount, receivable_amount, received_amount,
 member_coupon_id, points_used, points_gained, promise_arrive_time, arrive_time, finish_time, expire_pay_time,
 cancel_reason, receiver_name, receiver_phone, receiver_address, delivery_distance_km, pickup_code,
 invoice_status, remark, version, create_time, update_time, is_deleted)
VALUES
(1, 'O20261201001', 1, 1, 0, 1, 1, 1, 2, 19.80, 0.00, 0.00, 0.00, 19.80, 19.80,
 NULL, 0, 0, '2026-12-01 11:00:00', NULL, NULL, '2026-12-01 10:10:00',
 NULL, '张三', '13800000001', '中心店自提柜', NULL, '123456', 0, '正常订单', 0,
 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 'O20261201002', 1, 1, 0, 1, 2, 5, 2, 19.80, 0.00, 0.00, 0.00, 19.80, 19.80,
 NULL, 0, 0, '2026-12-01 12:00:00', NULL, NULL, '2026-12-01 10:40:00',
 NULL, '李四', '13800000002', '中心店自提柜', NULL, '654321', 0, '待自提订单', 0,
 '2026-12-01 10:30:00', '2026-12-01 10:30:00', 0),
(3, 'O20261201003', 1, 1, 0, 2, 3, 6, 2, 19.80, 0.00, 0.00, 0.00, 19.80, 19.80,
 NULL, 0, 19, NULL, '2026-12-01 09:10:00', '2026-12-01 09:10:00', NULL,
 NULL, '张三', '13800000001', '店内消费', NULL, NULL, 0, '已完成订单', 0,
 '2026-12-01 09:00:00', '2026-12-01 09:10:00', 0);

-- 订单明细：id=1 固定主数据（order_id=1, sku_id=1, qty=2）
REPLACE INTO oms_order_item
(id, order_id, line_no, sku_id, batch_id, product_name_snap, sku_code_snap, spec_json_snap,
 weigh_type, qty, est_net_weight, net_weight, tare_weight, unit_price, origin_price, discount_type,
 discount_amount, pay_amount, cost_amount, return_qty, return_amount, sub_status, replace_sku_id,
 create_time, update_time, is_deleted)
VALUES
(1, 1, 1, 1, 1, '红富士苹果', 'FRUIT01001', '{"规格":"5斤装"}',
 2, 2.000, 2.000, 2.000, 0.020, 9.90, 12.90, 1,
 0.00, 19.80, 12.00, 0.000, 0.00, 0, NULL,
 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 2, 1, 1, 1, '红富士苹果', 'FRUIT01001', '{"规格":"5斤装"}',
 2, 2.000, 2.000, 2.000, 0.020, 9.90, 12.90, 1,
 0.00, 19.80, 12.00, 0.000, 0.00, 0, NULL,
 '2026-12-01 10:30:00', '2026-12-01 10:30:00', 0),
(3, 2, 2, 1, 1, '红富士苹果', 'FRUIT01001', '{"规格":"5斤装"}',
 2, 1.000, 1.000, 1.000, 0.020, 9.90, 12.90, 1,
 0.00, 9.90, 6.00, 0.000, 0.00, 0, NULL,
 '2026-12-01 10:30:00', '2026-12-01 10:30:00', 0);

-- 订单优惠明细
REPLACE INTO oms_order_discount
(id, order_id, discount_seq, discount_type, ref_no, base_amount, discount_amount, priority,
 stack_flag, rule_snapshot_json, rejected_flag, reject_reason, create_time, update_time, is_deleted)
VALUES
(1, 1, 1, 2, 'MEMBER20261201', 19.80, 0.00, 1, 0, '{"rule":"会员价"}', 0, NULL,
 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(2, 1, 2, 3, 'C20261201001', 19.80, 0.00, 2, 1, '{"rule":"满20减0"}', 0, NULL,
 '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
(3, 2, 1, 1, 'MEMBER20261201', 19.80, 0.00, 1, 0, '{"rule":"会员价"}', 0, NULL,
 '2026-12-01 10:30:00', '2026-12-01 10:30:00', 0);

-- 订单状态流转日志
REPLACE INTO oms_order_status_log
(id, order_id, order_no, from_status, to_status, event, operator_type, operator_id, remark, create_time)
VALUES
(1, 1, 'O20261201001', NULL, 0, 'ORDER_CREATED', 3, NULL, '创建订单', '2026-12-01 10:00:00'),
(2, 1, 'O20261201001', 0, 1, 'PAY_SUCCESS', 4, NULL, '支付成功', '2026-12-01 10:02:00'),
(3, 2, 'O20261201002', NULL, 5, 'PICKUP_READY', 3, 1, '待自提', '2026-12-01 10:30:00'),
(4, 3, 'O20261201003', NULL, 6, 'ORDER_FINISHED', 3, 1, '店内消费完成', '2026-12-01 09:10:00');

-- 拣货任务
REPLACE INTO oms_pick_task
(id, task_no, order_id, store_id, picker_emp_id, checker_emp_id, wave_no, pick_route,
 shortage_flag, shortage_json, reweigh_diff_amount, need_customer_confirm, start_time, finish_time,
 status, create_time, update_time, is_deleted)
VALUES
(1, 'PT20261201001', 1, 1, 1, 1, 'W20261201001', 'A1-A2-B1',
 0, NULL, 0.00, 0, '2026-12-01 10:05:00', NULL,
 1, '2026-12-01 10:03:00', '2026-12-01 10:05:00', 0),
(2, 'PT20261201002', 2, 1, NULL, NULL, 'W20261201001', 'A1-B2',
 0, NULL, 0.00, 0, NULL, '2026-12-01 10:40:00',
 3, '2026-12-01 10:35:00', '2026-12-01 10:40:00', 0),
(3, 'PT20261201003', 1, 1, 1, 1, 'W20261201003', 'A1-A2',
 0, NULL, 0.00, 0, NULL, NULL,
 0, '2026-12-01 10:50:00', '2026-12-01 10:50:00', 0);

-- 配送单
REPLACE INTO oms_delivery_order
(id, delivery_no, order_id, store_id, platform_id, area_id, delivery_type, rider_name, rider_phone,
 rider_emp_id, package_no, distance_km, promise_arrive_time, dispatch_time, pickup_time, arrive_time,
 sign_status, overtime_minutes, delivery_fee, abnormal_reason, status, create_time, update_time, is_deleted)
VALUES
(1, 'D20261201001', 1, 1, 1, 1, 1, '王五', '138****0005',
 1, 'DF20261201001', 2.50, '2026-12-01 11:00:00', '2026-12-01 10:05:00', '2026-12-01 10:10:00', NULL,
 0, 0, 5.00, NULL, 3, '2026-12-01 10:00:00', '2026-12-01 10:05:00', 0),
(2, 'D20261201002', 2, 1, 1, 1, 3, NULL, NULL,
 NULL, NULL, NULL, '2026-12-01 12:00:00', NULL, NULL, NULL,
 1, 0, 0.00, NULL, 4, '2026-12-01 10:31:00', '2026-12-01 11:00:00', 0);

-- 售后工单
REPLACE INTO oms_after_sale_ticket
(id, ticket_no, order_id, order_item_id, member_id, store_id, batch_id, supplier_id, type, source_channel,
 apply_reason, issue_ratio, evidence_json, expect_amount, approved_amount, final_amount, fast_track_flag,
 member_credit_score, deadline, handler_emp_id, approval_id, visit_result, responsibility, status,
 create_time, update_time, is_deleted)
VALUES
(1, 'AS20261201001', 1, 1, 1, 1, 1, 1, 3, 1,
 '苹果有压伤', 0.3000, '{"images":[]}', 19.80, 5.00, 5.00, 0,
 80, '2026-12-02 10:00:00', 1, NULL, '顾客接受赔付', 'SUPPLIER', 3,
 '2026-12-01 10:00:00', '2026-12-01 11:00:00', 0),
(2, 'AS20261201002', 2, 3, 1, 1, NULL, NULL, 2, 1,
 '不想要了', NULL, NULL, 19.80, NULL, 0.00, 0,
 90, '2026-12-02 11:00:00', NULL, NULL, NULL, NULL, 0,
 '2026-12-01 10:40:00', '2026-12-01 10:40:00', 0);

-- 退款流水
REPLACE INTO oms_refund_record
(id, refund_no, ticket_id, order_id, pay_id, member_id, refund_amount, refund_channel, idempotent_key,
 platform_refund_no, coupon_returned, points_deducted, refund_status, apply_time, finish_time, fail_reason,
 create_time, update_time, is_deleted)
VALUES
(1, 'RF20261201001', 1, 1, 1, 1, 19.80, 1, 'IDEM-ORDER1-TICKET1-0001',
 'PAYRF20261201001', 0, 0, 2, '2026-12-01 11:00:00', '2026-12-01 11:00:00', '支付平台超时',
 '2026-12-01 11:00:00', '2026-12-01 11:00:00', 0),
(2, 'RF20261201002', 2, 2, 2, 1, 19.80, 1, 'IDEM-ORDER2-TICKET2-0001',
 NULL, 0, 0, 0, '2026-12-01 10:45:00', NULL, NULL,
 '2026-12-01 10:45:00', '2026-12-01 10:45:00', 0);

-- 赔付/补偿单
REPLACE INTO oms_compensation
(id, comp_no, ticket_id, order_id, member_id, comp_type, comp_amount, coupon_id, member_coupon_id,
 points, reason_code, standard_amount, diff_from_standard, approval_id, operator_emp_id, occur_time,
 status, create_time, update_time, is_deleted)
VALUES
(1, 'CP20261201001', 1, 1, 1, 1, 5.00, NULL, NULL,
 0, 'BAD_FRUIT', 5.00, 0.00, NULL, 1, '2026-12-01 11:00:00',
 1, '2026-12-01 11:00:00', '2026-12-01 11:00:00', 0),
(2, 'CP20261201002', 2, 2, 1, 4, 0.00, NULL, NULL,
 100, 'TIMEOUT', 0.00, 0.00, NULL, 1, '2026-12-01 10:50:00',
 0, '2026-12-01 10:50:00', '2026-12-01 10:50:00', 0);

-- ===== 来源：fci-crm/docs/seed/crm_seed.sql =====
-- ============================================================================
-- FCI 智慧零售 · CRM 会员经营与促销测试数据（crm_seed.sql）
-- 统一库 fci_retail，表名按模块前缀 crm_*；固定主键，INSERT IGNORE 幂等，可重复导入。
-- 导入顺序：SYS→ART→PUR→STK→STORE→OMP→OMS→CRM→FIN，本脚本只写 CRM 表。
-- ============================================================================


-- 会员等级配置：id=1 为跨模块引用的基准等级
REPLACE INTO crm_member_level_config
  (id, level_code, level_name, discount_rate, threshold_growth, points_rate, birthday_bonus_json,
   free_freight_threshold, valid_from, status, create_time, update_time, is_deleted) VALUES
  (1, 'NORMAL', '普通会员', 1.0000, 0, 1.0000, '{"coupon":false}', 99.00, '2026-01-01', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
  (2, 'SILVER', '银卡会员', 0.9500, 300, 1.0000, '{"coupon":false}', 88.00, '2026-01-01', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
  (3, 'GOLD', '金卡会员', 0.9000, 800, 1.2000, '{"coupon":true,"discount":0.1000}', 68.00, '2026-01-01', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0),
  (4, 'PLATINUM', '铂金会员', 0.8500, 2000, 1.5000, '{"coupon":true,"discount":0.1500}', 58.00, '2026-01-01', 1, '2026-12-01 10:00:00', '2026-12-01 10:00:00', 0);

-- 会员档案：id=1 为固定主数据（phone=13800000001）
REPLACE INTO crm_member
  (id, member_no, phone, nickname, real_name, gender, birthday, level_code, points_balance, points_total,
   growth_value, register_channel, register_store_id, register_time, last_order_time, order_count, total_amount,
   credit_score, anonymized_flag, status, remark, create_time, update_time, is_deleted) VALUES
  (1, 'M80000001', '13800000001', '测试会员', '张会员', 1, '1995-06-18', 'GOLD', 620, 2380, 980, 'POS', 1,
   '2026-03-01 10:20:30', '2026-12-01 18:05:00', 42, 3650.50, 80, 0, 1, '门店大客户',
   '2026-03-01 10:20:30', '2026-12-01 18:05:00', 0),
  (2, 'M80000002', '13800000002', '李小红', '李小红', 2, '1998-03-12', 'NORMAL', 120, 120, 50, 'STORE', 1,
   '2026-06-01 11:00:00', '2026-11-20 19:30:00', 6, 880.00, 72, 0, 1, NULL,
   '2026-06-01 11:00:00', '2026-11-20 19:30:00', 0),
  (3, 'M80000003', '13800000003', '王小蓝', '王小蓝', 2, '2000-09-09', 'SILVER', 260, 260, 320, 'MP', NULL,
   '2026-07-15 09:10:00', '2026-11-28 12:00:00', 12, 1680.00, 75, 0, 1, NULL,
   '2026-07-15 09:10:00', '2026-11-28 12:00:00', 0);

-- 积分流水：事实表，流水与会员余额缓存保持口径一致
REPLACE INTO crm_points_record
  (id, member_id, change_type, points_change, before_balance, after_balance, source, ref_no, amount_base,
   expire_date, operator_emp_id, approval_id, remark, create_time) VALUES
  (1, 1, 1, 128, 492, 620, 'ORDER', 'O20261201001', 128.00, '2027-12-01', NULL, NULL, '订单消费获积分', '2026-12-01 10:00:00'),
  (2, 2, 5, 100, 20, 120, 'MANUAL', 'MANUAL20261201001', NULL, NULL, 1, NULL, '老会员关怀补赠', '2026-12-01 10:00:00');

-- 优惠券模板：id=2 的券被会员持券行引用，作核销默认示例
REPLACE INTO crm_coupon
  (id, coupon_no, coupon_name, coupon_type, discount_amount, discount_rate, threshold_amount, scope_type,
   scope_json, valid_type, valid_from, valid_to, valid_days, total_num, issued_num, used_num,
   per_member_limit, stackable, channel_limit, promo_id, cost_bearer, approval_id, status,
   create_time, update_time, is_deleted) VALUES
  (1, 'C20261201001', '满99减15券', 1, 15.00, NULL, 99.00, 1, '{"categoryIds":[3,5]}', 2, NULL, NULL, 30,
   1000, 320, 57, 1, 0, 'APP,POS', NULL, 'MERCHANT', NULL, 1, '2026-12-01 09:00:00', '2026-12-01 09:00:00', 0),
  (2, 'C20261201002', '满88减10券', 1, 10.00, NULL, 88.00, 1, NULL, 2, NULL, NULL, 30,
   500, 10, 2, 5, 0, 'APP,POS', NULL, 'MERCHANT', NULL, 1, '2026-12-01 09:00:00', '2026-12-01 09:00:00', 0);

-- 会员持券实例：id=1 券码为核销/确认/退券默认参数
REPLACE INTO crm_member_coupon
  (id, member_id, coupon_id, coupon_code, receive_time, receive_channel, valid_from, valid_to, use_time,
   order_id, verify_store_id, verify_emp_id, discount_amount, status, rollback_reason,
   create_time, update_time, is_deleted) VALUES
  (1, 1, 2, 'MC202612090001', '2026-12-09 10:00:00', 'STORE', '2026-12-09 10:00:00', '2027-01-08 10:00:00', NULL,
   NULL, NULL, NULL, NULL, 0, NULL, '2026-12-09 10:00:00', '2026-12-09 10:00:00', 0),
  (2, 2, 2, 'MC202612090002', '2026-12-09 10:00:00', 'MKT', '2026-12-09 10:00:00', '2027-01-08 10:00:00', NULL,
   NULL, NULL, NULL, NULL, 0, NULL, '2026-12-09 10:00:00', '2026-12-09 10:00:00', 0);

-- 标签定义与会员标签快照：tag_id=1 供人群圈选与打标签默认参数
REPLACE INTO crm_tag
  (id, tag_code, tag_name, tag_type, calc_rule_json, refresh_freq, source, status,
   create_time, update_time, is_deleted) VALUES
  (1, 'RFM_HIGH_VALUE', '高价值客户', 3, '{"rDays":30,"fMin":3,"mMin":500}', 'DAILY', 'ORDER', 1,
   '2026-12-01 09:00:00', '2026-12-01 09:00:00', 0),
  (2, 'CATEGORY_BERRY', '浆果偏好', 4, '{"categoryIds":[3]}', 'WEEKLY', 'ORDER', 1,
   '2026-12-01 09:00:00', '2026-12-01 09:00:00', 0);

REPLACE INTO crm_member_tag
  (id, member_id, tag_id, tag_value, score, calc_date, source, create_time, update_time, is_deleted) VALUES
  (1, 1, 1, 'HIGH', 0.8850, '2026-12-09', 'MANUAL', '2026-12-09 08:00:00', '2026-12-09 08:00:00', 0),
  (2, 2, 1, 'HIGH', 0.8200, '2026-12-09', 'MANUAL', '2026-12-09 08:00:00', '2026-12-09 08:00:00', 0),
  (3, 3, 1, 'MID', 0.6500, '2026-12-09', 'MANUAL', '2026-12-09 08:00:00', '2026-12-09 08:00:00', 0);

-- 触达任务：id=1 为可启动/统计的示例任务
REPLACE INTO crm_outreach_task
  (id, task_no, task_name, crowd_type, tag_id, crowd_json, member_count, channel, coupon_id, template_content,
   plan_time, budget_amount, approval_id, operator_emp_id, status, create_time, update_time, is_deleted) VALUES
  (1, 'OT20261209001', '双十二高价值会员回馈', 1, 1, NULL, 3, 'SMS', 1,
   '尊敬的{nickname}，您有一张满99减15券待领取', '2026-12-12 09:00:00', 500.00, NULL, 1, 0,
   '2026-12-09 09:00:00', '2026-12-09 09:00:00', 0),
  (2, 'OT20261201002', '新客唤醒计划', 2, NULL, '{"memberIds":[1,2]}', 2, 'MP_MSG', NULL,
   '您好{nickname}，新客专享礼包已到账', '2026-12-15 09:00:00', 100.00, NULL, 1, 3,
   '2026-12-01 09:00:00', '2026-12-01 09:00:00', 0);

-- 触达回执：发送/到达/点击/转化示例
REPLACE INTO crm_outreach_receipt
  (id, task_id, member_id, send_time, send_status, fail_reason, arrive_time, click_time, coupon_received_flag,
   convert_order_no, convert_amount, cost, create_time, update_time, is_deleted) VALUES
  (1, 1, 1, '2026-12-12 09:00:05', 1, NULL, '2026-12-12 09:00:06', '2026-12-12 09:12:00', 1,
   'O20261212001', 128.00, 0.05, '2026-12-12 09:00:05', '2026-12-12 09:00:05', 0),
  (2, 1, 2, '2026-12-12 09:00:05', 1, NULL, '2026-12-12 09:00:06', NULL, 0,
   NULL, 0.00, 0.05, '2026-12-12 09:00:05', '2026-12-12 09:00:05', 0),
  (3, 1, 3, '2026-12-12 09:00:05', 2, '短信通道限流', NULL, NULL, 0,
   NULL, 0.00, 0.00, '2026-12-12 09:00:05', '2026-12-12 09:00:05', 0);

-- ===== 来源：fci-fin/docs/seed/fin_seed.sql =====
-- ============================================================================
-- FCI 智慧零售 · FIN 账务域测试数据（库 fci_retail，表名见 C-PREFIX@1）
-- 依赖：infra/sql/fci_retail_schema.sql 已建 fin_payment / fin_invoice /
--       fin_reconciliation / fin_sku_cost / fin_bi_metric / fin_rpt_daily_sales /
--       fin_rpt_batch_waste / fin_refund_log
-- 导入顺序：SYS→ART→PUR→STK→STORE→OMP→OMS→CRM→FIN（本脚本最后执行）
-- 幂等：固定主键 + INSERT IGNORE，可重复执行
-- 固定主数据：fin_payment id=1 pay_no='P20261201001'、order_id=1、amount=19.80；
--             fin_sku_cost id=1；fin_bi_metric id=1..6
-- ============================================================================



REPLACE INTO fin_payment
  (id, pay_no, order_id, store_id, counter_id, member_id, platform_trade_no, pay_channel,
   pay_amount, fee_amount, net_amount, refund_amount, pay_status, idempotent_key,
   request_time, callback_time, callback_json, recon_status, operator_emp_id, create_time)
VALUES
  (1, 'P20261201001', 1, 1, 1, 1, '4200001234202612010001', 2,
   19.80, 0.00, 19.80, 0.00, 2, NULL,
   '2026-12-01 10:00:00', '2026-12-01 10:01:03', '{"trade_state":"SUCCESS"}', 0, 1, '2026-12-01 10:00:00'),
  (2, 'P20261201002', 2, 1, 1, 0, NULL, 1,
   30.00, 0.00, 30.00, 8.00, 4, NULL,
   '2026-12-01 11:00:00', '2026-12-01 11:00:00', NULL, 0, 1, '2026-12-01 11:00:00');

REPLACE INTO fin_invoice
  (id, invoice_no, tax_invoice_no, order_id, member_id, title_type, buyer_name, buyer_tax_no,
   buyer_phone, buyer_email, invoice_type, amount_with_tax, tax_rate, tax_amount, item_json,
   apply_time, issue_time, issue_status, red_invoice_no, pdf_url, operator_emp_id, remark,
   create_time, update_time)
VALUES
  (1, 'INV20261201001', NULL, 1, 1, 1, '张三', NULL, '13800000001', NULL, 1, 19.80, 0.0000, 0.00,
   '[{"name":"红富士苹果","qty":2,"amount":19.80}]',
   '2026-12-01 10:30:00', NULL, 0, NULL, NULL, 1, '电子普票',
   '2026-12-01 10:30:00', '2026-12-01 10:30:00'),
  (2, 'INV20261201002', '044031900011', 2, 0, 2, '果链智联科技有限公司', '91310115MA1K3XYZ9Q',
   '13800138000', 'finance@fci.com', 3, 30.00, 0.0000, 0.00,
   '[{"name":"红富士苹果","qty":2,"amount":30.00}]',
   '2026-12-01 11:00:00', '2026-12-01 11:30:00', 1, NULL,
   'https://fci.com/invoice/20261201/INV20261201002.pdf', 1, '电子专票',
   '2026-12-01 11:00:00', '2026-12-01 11:30:00');

REPLACE INTO fin_reconciliation
  (id, recon_no, recon_date, channel, platform_id, store_id, order_id, order_no,
   platform_trade_no, trade_time, platform_amount, system_amount, platform_fee, diff_amount,
   match_status, match_method, time_window_minutes, idempotent_flag, pool_enter_time, resolve_time,
   handler_emp_id, credit_limit_hit, remark, create_time, update_time)
VALUES
  (1, 'RE20261201WECHAT0009', '2026-12-01', 'WECHAT', 1, 1, 1, 'P20261201001',
   '4200001234202612010001', '2026-12-01 10:00:00', 19.80, 0.00, 0.00, 0.00,
   0, NULL, 30, 0, NULL, NULL, NULL, 0, '待匹配', '2026-12-01 12:00:00', '2026-12-01 12:00:00'),
  (2, 'RE20261201WECHAT0010', '2026-12-01', 'WECHAT', 1, 1, NULL, 'P20261201999',
   NULL, '2026-12-01 13:00:00', 9.90, 0.00, 0.00, 0.00,
   0, NULL, 30, 0, NULL, NULL, NULL, 0, '平台单边待匹配', '2026-12-01 12:30:00', '2026-12-01 12:30:00');

REPLACE INTO fin_sku_cost
  (id, sku_id, store_id, batch_id, cost_type, cost_price, prev_cost_price, change_reason,
   ref_no, effective_date, approval_id, create_time, update_time)
VALUES
  (1, 1, 1, 1, 1, 6.80, NULL, '采购到货', NULL, '2026-12-01', NULL,
   '2026-12-01 09:00:00', '2026-12-01 09:00:00'),
  (2, 1, 1, 2, 2, 7.20, 6.80, '产地涨价', 'GR20261201002', '2026-12-02', NULL,
   '2026-12-02 09:00:00', '2026-12-02 09:00:00');

REPLACE INTO fin_bi_metric
  (id, metric_code, metric_name, metric_type, calc_formula, unit, dim_json, source_tables,
   refresh_freq, owner_dept, version, status, create_time, update_time)
VALUES
  (1, 'BI001', '销售额', 'SALES', 'SUM(oms_order.received_amount) 按营业日/门店/渠道汇总', '元',
   '["store","region","channel","time"]', 'oms_order,oms_order_item,fin_payment', 'DAILY', '财务部', 1, 1,
   '2026-12-01 09:00:00', '2026-12-01 09:00:00'),
  (2, 'BI002', '损耗率', 'WASTE', 'SUM(stk_waste_record.waste_amount)/SUM(批次入库成本)', '%',
   '["store","category","sku","batch"]', 'stk_waste_record,stk_batch,fin_sku_cost', 'DAILY', '运营部', 1, 1,
   '2026-12-01 09:00:00', '2026-12-01 09:00:00'),
  (3, 'BI003', '库存周转天数', 'STOCK', '平均在库金额/日均销售成本', '天',
   '["store","category","sku"]', 'stk_inventory,stk_batch,fin_rpt_daily_sales', 'DAILY', '运营部', 1, 1,
   '2026-12-01 09:00:00', '2026-12-01 09:00:00'),
  (4, 'BI004', '缺货率', 'STOCKOUT', '线上缺货关闭订单数/有效订单数', '%',
   '["store","channel","sku"]', 'oms_order,stk_inventory_lock,omp_channel_alloc', 'HOURLY', '运营部', 1, 1,
   '2026-12-01 09:00:00', '2026-12-01 09:00:00'),
  (5, 'BI005', '会员复购率', 'MEMBER', '90天内下单≥2次会员数/活跃会员数', '%',
   '["store","member"]', 'oms_order,crm_member', 'WEEKLY', '会员部', 1, 1,
   '2026-12-01 09:00:00', '2026-12-01 09:00:00'),
  (6, 'BI006', '坏果赔付率', 'PROFIT', 'SUM(oms_compensation.comp_amount)/SUM(销售额)', '%',
   '["store","supplier","sku"]', 'oms_compensation,oms_after_sale_ticket,oms_order', 'DAILY', '财务部', 1, 1,
   '2026-12-01 09:00:00', '2026-12-01 09:00:00');

REPLACE INTO fin_rpt_daily_sales
  (id, stat_date, store_id, region, channel, sku_id, category_id, brand_id, sale_qty, net_weight,
   sale_amount, discount_amount, cost_amount, gross_profit, order_count, member_count,
   new_member_count, waste_amount, etl_time, metric_version, create_time, update_time)
VALUES
  (1, '2026-12-01', 1, '华东', 1, 1, 1, 1, 2.000, 2.000,
   19.80, 0.00, 12.00, 7.80, 1, 1, 0, 0.00,
   '2026-12-01 23:00:00', 1, '2026-12-01 23:00:00', '2026-12-01 23:00:00'),
  (2, '2026-12-01', 1, '华东', 2, 1, 1, 1, 1.000, 1.000,
   9.90, 0.00, 6.00, 3.90, 1, 0, 1, 0.00,
   '2026-12-01 23:00:00', 1, '2026-12-01 23:00:00', '2026-12-01 23:00:00');

REPLACE INTO fin_rpt_batch_waste
  (id, stat_date, store_id, batch_id, sku_id, supplier_id, in_qty, sold_qty, waste_qty,
   stock_qty, waste_amount, loss_ratio, stock_age_days, turnover_days, remaining_days,
   expire_qty, etl_time, metric_version, create_time, update_time)
VALUES
  (1, '2026-12-01', 1, 1, 1, 1, 100.000, 98.000, 2.000,
   0.000, 12.00, 0.0200, 1, 1.00, 5,
   0.000, '2026-12-01 23:00:00', 1, '2026-12-01 23:00:00', '2026-12-01 23:00:00'),
  (2, '2026-12-02', 1, 2, 1, 1, 50.000, 45.000, 5.000,
   0.000, 25.00, 0.1000, 2, 1.20, 3,
   1.000, '2026-12-02 23:00:00', 1, '2026-12-02 23:00:00', '2026-12-02 23:00:00');

REPLACE INTO fin_refund_log
  (id, pay_id, pay_no, refund_no, refund_amount, idempotent_key, reason, refund_status, create_time)
VALUES
  (1, 2, 'P20261201002', 'R20261201001', 5.00, 'R2-1-1', '部分退货', 1, '2026-12-01 13:00:00'),
  (2, 2, 'P20261201002', 'R20261201002', 3.00, 'R2-1-2', '质量问题', 1, '2026-12-01 14:00:00');
