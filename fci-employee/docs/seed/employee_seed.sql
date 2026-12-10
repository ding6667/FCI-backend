-- 员工域（SYS）测试数据，表名按 C-PREFIX@1 命名，固定主键供跨模块引用。
-- 可重复执行：统一使用 REPLACE，保证契约固定行（id=1）取值为准。
USE fci_retail;
SET NAMES utf8mb4;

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