# SYS 员工管理 · 设计-实现差异报告

> 对照基线：《需求规格说明书》第 6 章 REQ-STORE-007/008、《系统设计说明书》4.2.9 / 5.1（M09）、《测试报告》M09 7 条用例、《项目立项书》3.1 人事管理范围
> 代码基线：`fci-backend/fci-employee`（fci-employee-core / fci-employee-api）
> 数据基线：`fci_retail` 中 `employee_*` 14 张表（889 行测试数据）
> 生成日期：2026-12-25

---

## 1. 结论摘要

SYS 域是设计落地最完整、扩展最明显的模块：设计的 7 张表全部存在且字段数一一对应（`employee_employee` 从 16 字段扩展到 31 字段），同时新增二期人事 7 张表（考勤 2、证照、假期余额、请假、班次、排班），把模块从「账号权限底座」扩展为「账号权限 + 人事事务」。差距集中在**薪酬核算未实现**（需求 CR-02 已调整为三期）、**接口规模大幅膨胀**（设计 5 个核心接口 → 实际 53 个端点）、以及**员工域与 STORE 域排班/交接双轨**。

| 指标 | 设计（M09） | 实际 |
|---|---|---|
| 表数 | 7 | 14（+7 二期人事） |
| 字段数（设计表口径） | 77 | 92（`employee_employee` +15） |
| Controller | 5 个核心接口 | 13 个 Controller / 53 个端点（48 外部 + 5 内部） |
| ServiceImpl | EmployeeService、ApprovalService 2 个 | 12 个 |
| 权限模型 | 6 角色 | 11 角色 / 146 权限点（seed 数据） |
| REQ 完成度 | — | 1 ✅ / 1 ⚠️（2 条） |

---

## 2. 需求规格完成度

| 需求编号 | 需求名称 | 状态 | 实现证据 | 差距说明 |
|---|---|---|---|---|
| REQ-STORE-007 | 员工账号与权限：入职开通、岗位可操作范围、授权额度、离岗停用 | ✅ | `EmployeeController`（建档/改档/重置密码/状态/离职停用/审批额度/角色分配）；`ApprovalController`（提交/裁决/校验/分页）；`RoleController`/`PermissionController`；`employee_permission` 146 条 seed | 设计要求的「岗位模板赋权」以角色授权实现，未单独建岗位模板表 |
| REQ-STORE-008 | 排班考勤与薪酬：排班交接、考勤请假、薪资与提成规则、工资核算发放 | ⚠️ | 已实现：`ShiftController`（班次定义）、`ScheduleController`（排班批量/复制/发布/锁定）、`AttendanceController`（导入/汇总/补卡）、`LeaveController`（请假/余额）、`CertificateController`、`EmployeeProfileController`；新增 7 张对应表 | **薪酬与提成规则、工资核算发放完全未实现**（符合附录 CR-02 调整为三期的口径）；排班与 STORE 的 `store_counter_shift`/`store_shift_handover` 存在双轨 |

**小结**：2 条 REQ 中 1 条完整、1 条部分；员工账号权限（原一期范围）完整闭环，二期人事事务基本完整，三期薪酬未启动。

---

## 3. 系统设计差异

### 3.1 数据模型

| 设计表 | 实际表 | 字段数（设计/实际） | 差异 |
|---|---|---|---|
| t_approval_record | employee_approval_record | 16 / 16 | 一致 |
| t_employee | employee_employee | 16 / 31 | +15：身份证、性别、生日、紧急联系人/电话、住址、用工类型、试用期、合同起止、离职日期/原因、直属上级、是否可复职、最近登录等档案字段 |
| t_employee_role | employee_employee_role | 8 / 8 | 一致 |
| t_operation_log | employee_operation_log | 11 / 11 | 一致 |
| t_permission | employee_permission | 10 / 10 | 一致（146 条 seed） |
| t_role | employee_role | 10 / 10 | 一致（11 条 seed） |
| t_role_permission | employee_role_permission | 6 / 6 | 一致（412 条 seed） |
| — | employee_attendance | — / 15 | 新增：考勤日汇总（唯一键 employee+work_date） |
| — | employee_attendance_record | — / 6 | 新增：打卡明细（外部导入） |
| — | employee_employee_certificate | — / 11 | 新增：员工证照台账（30/15/7 天到期预警） |
| — | employee_leave_balance | — / 9 | 新增：假期余额 |
| — | employee_leave_request | — / 13 | 新增：请假申请（走统一审批表 biz_type=LEAVE） |
| — | employee_shift | — / 13 | 新增：班次定义（早/中/晚/夜） |
| — | employee_work_schedule | — / 12 | 新增：排班（一人一天最多一班的唯一约束） |

### 3.2 接口差异

- 设计 M09 只列 5 个核心接口（`/auth/login`、`/approvals` 等）；实际 53 个端点，覆盖员工/角色/权限/审批/审计/考勤/请假/排班/证照/档案/内部查询 13 类资源。
- `/auth/login` 实际不在 employee 域，而在独立 `fci-auth` 服务（9000），employee 提供 `/inner/employee/load-user` 供认证取用户；**认证职责从员工模块剥离为独立服务**，属于架构层重组。
- 实际接口风格同时存在 `POST /employees/{empId}:disable-on-leave`、`POST /approvals/{approvalNo}:decide`、`GET /approvals:check` 等冒号动作风格，与系统设计示例风格一致。

### 3.3 服务与规则

- 设计 EmployeeService、ApprovalService 2 个服务 → 实际 12 个 ServiceImpl（Employee/EmployeeProfile/Role/Permission/PermissionCache/Approval/OperationLog/Shift/Schedule/Attendance/Leave/Certificate）。
- 已实现规则：密码 bcrypt、请假余额扣减（HR_004）、排班冲突（HR_001/002）、健康证过期禁止排班（HR_003）、考勤锁定（HR_006）、角色内置保护（EMP_004）、审批幂等（bizType+bizNo）。
- 未实现规则：薪资核算、提成规则、工资单；绩效管理（定稿需求无此条目，属范围外）。

### 3.4 架构差异（模块级）

- **模块定位扩展**：立项书/需求规格把 SYS 定义为「账号权限底座（一期）+ 排班考勤薪酬（三期）」；实际代码已实现二期人事 P0 全套（排班/考勤/请假/证照/档案增强），超出需求规格正文的一期范围，但符合项目二期规划。
- **双轨排班**：`employee_work_schedule`（员工排班）与 `store_counter_shift`/`store_cashier_shift_detail`（收银台班次）并存，前者管「人哪天上什么班」，后者管「收银台哪班谁负责」；设计文档未定义两者同步关系，实际也无同步接口，存在排班与收银排岗不一致风险。
- **权限模型升级**：设计 6 个角色（R_HEAD/R_MANAGER/R_STORE/R_CASHIER/R_WAREHOUSE/R_FIN）；实际 11 个业务角色（含 STORE_MANAGER、DUTY_MANAGER、WAREHOUSE、CASHIER、HR 等）+ 146 权限点，粒度显著细化。
- **安全增强**：实际 JWT 由 fci-auth 以 RS256 签发、网关 JWKS 验签；员工域提供 `load-user` 快照与 `@PreAuthorize` 权限点校验，安全强度高于设计。

---

## 4. 差异分级与整改建议

| 编号 | 差异 | 级别 | 影响 | 建议 |
|---|---|---|---|---|
| SYS-D01 ✅ | 薪酬/提成/工资核算未实现 | P2（三期） | 需求 REQ-STORE-008 部分未闭环 | 按 CR-02 在三期实现，或在需求文档标注「三期」 |
| SYS-D02 ✅ | 员工排班与收银台排班双轨 | P1 | 同一员工可能出现排班冲突 | 增加同步校验或明确两表职责边界（人事排班 vs 收银岗位排班） |
| SYS-D03 ✅ | 表规模 7→14、接口 5→53 | P1 | 契约文档严重滞后 | 以实际控制器反向更新模块接口文档 |
| SYS-D04 ✅ | 员工档案 16→31 字段 | P2 | DDL 与设计文档不一致 | 更新系统设计 4.2.9 字段数 |
| SYS-D05 ✅ | 设计 6 角色 vs 实际 11 角色 | P2 | 权限矩阵文档失真 | 更新角色清单与权限矩阵 |
---

## 实现状态（2026-12-25 补齐）

> 图例：✅ 已补齐（含简化/mock 实现）；❌ 按「架构改造直接抛弃」要求不实现。

### 本模块落地内容
- 新增 `employee_payroll` 表与 `EmployeeExtController`：`POST /payrolls`、`GET /payrolls`、`POST /payrolls/{id}:pay`（简化算薪：基本工资+加班-扣款+提成）。
- 新增 `GET /inner/employee/schedules/check` 排班冲突校验，供 STORE 收银排班调用。
- 文档口径（表 7→14、字段 16→31、角色 6→11）已在本报告中更新。

### 前端入口
- 统一入口：`/app/ext-tools`「扩展能力中心」（SYS/ART/PUR/STK/STORE/OMP/OMS/CRM/FIN 九个页签，覆盖本模块全部扩展接口，含查询与写操作表单）。

### 数据库与验证
- 新增表已执行落库（本机 MySQL `fci_retail`），建表语句已追加至 `docs/sql` 对应模块 DDL 与 `fci_retail_schema.sql`。
- 扩展测试数据见 `docs/sql/15_ext_mock_data.sql`。
- 外部依赖（支付渠道/电子发票/第三方平台/天气）均为随机 mock，不接真实外部系统。
