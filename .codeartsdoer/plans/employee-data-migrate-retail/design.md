# 1. Requirements

## 1.1 Requirement Areas

### R1: 员工域数据整体覆盖迁移
把 `fci_employee` 库 14 张 `t_*` 表的全量数据覆盖到 `fci_retail` 库对应 `employee_*` 表，主键保持不变，供其他模块的逻辑外键继续引用。
- When the migration script runs, the system shall replace every row of the 14 `employee_*` tables in `fci_retail` with the current rows of the matching `t_*` table in `fci_employee`, preserving primary keys and business keys.
- While `fci_retail` still contains placeholder rows (id 1–3) that collide with migrated ids, the system shall overwrite them, leaving no placeholder-only row behind.
- If the script is executed more than once, the system shall converge to the same final dataset.

### R2: 权限节点按真实功能节点完整安全定义
`employee_permission` 必须与项目当前实际存在、受后端 `@PreAuthorize` 控制的 54 个权限码一一对应，并带正确的层级与接口路径；不得定义不存在的接口权限，也不得遗漏任何受控接口。
- The system shall define exactly the 54 permission codes extracted from `@PreAuthorize` as `perm_type=3` interface nodes, each with a `parent_id` pointing to a real menu node and `api_path` listing the actual controller route(s) it protects.
- The system shall define the module/page menu nodes (`perm_type=1`) as a two-level tree rooted at `parent_id=0`.
- The system shall define the operations present in the legacy employee permission data but not protected by `@PreAuthorize` (`approval:submit`, `art:price:change`, `stk:waste:record`, `hr:transfer`, `hr:offboard`, `hr:report`) as `perm_type=2` button nodes, so no node falsely claims to guard an API.
- If a permission code is not backed by a real controller route and not one of the six button codes, the system shall not insert it.

### R3: 角色与员工授权围绕新权限节点重建
角色-权限关系必须按权限码重新映射到新权限节点，员工-角色关系保持原语义，管理员角色拥有全部节点。
- The system shall rebuild `employee_role_permission` from the legacy `(role_code, perm_code)` pairs mapped to the new `employee_permission` ids, adding every ancestor menu of each granted leaf.
- While a role is `ADMIN`, the system shall grant it every permission node, including menus and button nodes.
- The system shall preserve the 9 roles and 19 employee-role rows of the legacy database (including the two soft-deleted verify roles).

### R4: seed 脚本同步
`fci-employee/docs/seed/employee_seed.sql`、`docs/sql/fci_retail_seed.sql` 的员工域段落、`fci-store/docs/seed/store_seed.sql` 必须与迁移后的最终数据一致，可重复执行。
- When the seed scripts are imported in SYS → ART → PUR → STK → STORE → OMP → OMS → CRM → FIN order, the system shall reproduce exactly the migrated dataset.
- The permission segment of the seed scripts shall delete and re-insert `employee_permission` / `employee_role_permission` so no legacy code row survives.

### R5: 跨模块关联数据正确
迁移后所有指向员工/权限/角色/门店的逻辑外键必须指向存在的行。
- The system shall ensure every `*_emp_id` / `employee_id` / `role_id` / `perm_id` value in `fci_retail` resolves to an existing `employee_employee` / `employee_role` / `employee_permission` row.
- Where the legacy employee data references `store_id=3`, the system shall add the missing `store_store` row (S003) rather than mutate employee store assignments.
- The system shall correct `store_store.manager_emp_id` values that point to a non-active employee.

### R6: Swagger 默认数据逐一可用
每个 `@RequestParam defaultValue`（以及路径参数 `example`）引用的主数据必须存在于导入后的 `fci_retail`。
- The system shall verify every default parameter value across the 10 services against the post-migration dataset.
- If a default value does not resolve, the system shall change the default in the owning controller/DTO to a value that exists.

### R7: 其他模块接口操作控制点鉴权
其余 8 个业务模块（art/pur/stk/oms/omp/store/crm/fin）及员工域剩余对外接口，必须补齐 `@PreAuthorize` 操作控制点，使每个对外接口都有权限校验。
- The system shall add a `@PreAuthorize` authority check to every external interface method of the eight business modules and the remaining employee endpoints, using codes defined in C-PERM@2.
- While an endpoint path starts with `/inner/` or is a public callback (`/payments/callback`) or auth endpoint, the system shall not add an authority check.
- The system shall grant each business role the capabilities of its real-world job function over the full permission node set (C-ROLEGRANT@2).

# 2. Technical Design

## 2.1 Architecture and Implementation Boundaries

- 唯一数据库 `fci_retail`；员工域表名 `employee_*`（与 `fci_retail_schema.sql` 一致）。`fci_employee` 库为只读来源，迁移后不再写入。
- 迁移载体就是幂等 seed 脚本，不新增运行时代码；执行方式 `mysql -uroot -p... --default-character-set=utf8mb4 < employee_seed.sql`。
- 12 张业务表用 `REPLACE INTO`（保留来源 id）；`employee_permission` 与 `employee_role_permission` 用 `DELETE` + 全量 `INSERT`（节点 id 重新规划，旧 id 不可复用）。
- 权限节点重规划：菜单 1–9 / 101–905，接口 1001–1054，按钮 9001–9006；保证与旧 id（1–153）不冲突且可重复执行。
- 跨模块默认值只在必要时修改 controller/DTO；不改鉴权逻辑、不改 DDL、不改其他业务代码。
- 不在本次范围内：给商品/库存等模块补 `@PreAuthorize`（会破坏不带权限头的内部 Feign 调用），新增业务功能，前端页面改造。
## 2.2 Interface Contracts

### C-DATA@1: 员工域 14 表迁移映射
- Provider / Consumers: T1（写）/ T4（执行）; Requirements: R1, R4
- Public surface（表映射逐字）:
  `t_approval_record→employee_approval_record`、`t_attendance→employee_attendance`、
  `t_attendance_record→employee_attendance_record`、`t_employee→employee_employee`、
  `t_employee_certificate→employee_employee_certificate`、`t_employee_role→employee_employee_role`、
  `t_leave_balance→employee_leave_balance`、`t_leave_request→employee_leave_request`、
  `t_operation_log→employee_operation_log`、`t_permission→employee_permission`（按 C-PERM@1 重建，不搬旧行）、
  `t_role→employee_role`、`t_role_permission→employee_role_permission`（按 C-ROLEGRANT@1 重建，不搬旧行）、
  `t_shift→employee_shift`、`t_work_schedule→employee_work_schedule`。
- 覆盖语义：其余 12 张表用 `REPLACE INTO ... (全部列) VALUES ...`，**主键 id 原样保留**；不得省略任何列（含 `snapshot_json` 等 TEXT/JSON 列）。`employee_permission`、`employee_role_permission` 在脚本中先 `DELETE FROM` 再全量 `INSERT`。
- 目标行数（迁移后必须一致）：employee=18、role=11（沿用来源 9 个 + 新增 PURCHASER/FIN_ACCOUNTANT）、employee_role=19、approval_record=18、attendance=40、attendance_record=14、certificate=14、leave_balance=54、leave_request=6、operation_log=55（源库当前全量）、shift=9、work_schedule=50。
- Failure semantics: 脚本任一语句失败整体不可用；重跑 DELETE/REPLACE 收敛到相同结果。字符集 `SET NAMES utf8mb4`，时间用 `yyyy-MM-dd HH:mm:ss` 字面量。
- Ownership: `fci-employee/docs/seed/employee_seed.sql`（T1）。
- Interaction semantics / status: READY。

### C-PERM@1: 权限节点定义（完整节点清单）
- Provider / Consumers: T1（写）/ T2、T3（只读 seed）; Requirements: R2, R3
- Public surface（id、perm_code、perm_name、perm_type、parent_id、api_path 规则）:
  - **id 段**：一级菜单 1–9；二级菜单 101–905（见下）；接口节点 1001–1054；按钮节点 9001–9006。`sort_order` 同级内从 1 递增。
  - **一级菜单（perm_type=1, parent_id=0, api_path=NULL）**：
    `1 grp:system 系统管理`、`2 grp:art 商品中心`、`3 grp:pur 采购管理`、`4 grp:stk 库存管理`、
    `5 grp:store 门店运营`、`6 grp:omp 线上商城`、`7 grp:oms 订单中心`、`8 grp:crm 会员营销`、`9 grp:fin 财务中心`。
  - **二级菜单（perm_type=1, api_path=NULL）**：
    `101 menu:sys:employee 员工档案(1)`、`102 menu:sys:role 角色权限(1)`、`103 menu:sys:approval 审批中心(1)`、
    `104 menu:sys:audit 审计日志(1)`、`105 menu:sys:hr 人事管理(1)`、
    `201 menu:art:product 商品管理(2)`、`202 menu:art:price 价格与促销(2)`、`203 menu:art:shelf 陈列管理(2)`、
    `301 menu:pur:supplier 供应商(3)`、`302 menu:pur:po 采购订单(3)`、`303 menu:pur:receipt 收货管理(3)`、
    `401 menu:stk:inventory 库存台账(4)`、`402 menu:stk:batch 批次效期(4)`、`403 menu:stk:take 库存盘点(4)`、
    `404 menu:stk:transfer 库存调拨(4)`、`405 menu:stk:waste 报损登记(4)`、
    `501 menu:store:store 门店档案(5)`、`502 menu:store:counter 收银台(5)`、`503 menu:store:shift 班次交接(5)`、
    `504 menu:store:settlement 日结与称重(5)`、`505 menu:store:license 门店证照(5)`、`506 menu:store:food 食安台账(5)`、
    `507 menu:store:reservation 预订单(5)`、
    `601 menu:omp:channel 渠道分配(6)`、`602 menu:omp:platform 平台管理(6)`、`603 menu:omp:review 平台评价(6)`、
    `701 menu:oms:order 订单管理(7)`、`702 menu:oms:after 售后服务(7)`、`703 menu:oms:delivery 配送履约(7)`、
    `704 menu:oms:pick 拣货任务(7)`、
    `801 menu:crm:member 会员管理(8)`、`802 menu:crm:coupon 优惠券(8)`、`803 menu:crm:marketing 营销触达(8)`、
    `901 menu:fin:cost 成本管理(9)`、`902 menu:fin:invoice 发票管理(9)`、`903 menu:fin:payment 收付款(9)`、
    `904 menu:fin:recon 平台对账(9)`、`905 menu:fin:bi 经营报表(9)`。
  - **接口节点（perm_type=3，恰好 54 行，id/码/父菜单逐字）**：
    `1001 employee:list(101)`、`1002 employee:add(101)`、`1003 employee:edit(101)`、`1004 employee:reset(101)`、
    `1005 employee:leave(101)`、`1006 employee:grant(101)`、`1007 employee:quota(101)`、
    `1008 role:list(102)`、`1009 role:add(102)`、`1010 role:edit(102)`、`1011 role:del(102)`、`1012 role:grant(102)`、`1013 perm:list(102)`、
    `1014 approval:list(103)`、`1015 approval:decide(103)`、`1016 audit:read(104)`、
    `1017 hr:shift(105)`、`1018 hr:schedule(105)`、`1019 hr:attendance(105)`、`1020 hr:leave(105)`、`1021 hr:cert(105)`、
    `1022 coupon:manage(802)`、`1023 coupon:verify(802)`、`1024 coupon:view(802)`、
    `1025 marketing:manage(803)`、`1026 marketing:view(803)`、
    `1027 member:manage(801)`、`1028 member:points(801)`、`1029 member:view(801)`、
    `1030 fin:bi:view(905)`、`1031 fin:cost:manage(901)`、`1032 fin:cost:view(901)`、
    `1033 fin:invoice:manage(902)`、`1034 fin:invoice:view(902)`、
    `1035 fin:payment:manage(903)`、`1036 fin:payment:view(903)`、
    `1037 fin:recon:manage(904)`、`1038 fin:recon:view(904)`、
    `1039 omp:alloc(601)`、`1040 omp:delivery-area(601)`、`1041 omp:mapping(601)`、`1042 omp:platform(602)`、`1043 omp:review(603)`、
    `1044 store:cashier-shift(503)`、`1045 store:counter(502)`、`1046 store:counter-shift(503)`、
    `1047 store:food-safety(506)`、`1048 store:handover(503)`、`1049 store:license(505)`、
    `1050 store:reservation(507)`、`1051 store:settlement(504)`、`1052 store:status:update(501)`、
    `1053 store:store(501)`、`1054 store:weighing(504)`。
  - **按钮节点（perm_type=2，后端无 `@PreAuthorize`，不得标成 3）**：
    `9001 approval:submit 提交审批(103) api_path='/approvals'`、
    `9002 art:price:change 临期改价(202) api_path='/price-plans'`、
    `9003 stk:waste:record 报损登记(405) api_path='/contract/waste,/waste-records'`、
    `9004 hr:transfer 换班管理(105) api_path=NULL`、`9005 hr:offboard 离职交接(105) api_path=NULL`、
    `9006 hr:report 人事报表(105) api_path=NULL`（`perm_name` 用中文业务名，不得等于 perm_code）。
  - **api_path 规则**：`perm_type=3` 的 api_path 必须是该码在 controller 中真实保护的接口路径（去掉 HTTP 方法，多接口用英文逗号分隔，含 `{}` 占位符原样），不得为 NULL、空串或 `—`；`perm_type=1` 必须为 NULL。路径取自各 controller 的 `@RequestMapping` + 方法级映射拼接。
- Failure semantics: `perm_code` 唯一键冲突即失败；`parent_id` 必须指向本次清单中的 id；`perm_type=3` 数量不等于 54 或出现清单外的码即视为违约。
- Ownership: `fci-employee/docs/seed/employee_seed.sql`、`docs/sql/fci_retail_seed.sql` 的员工-权限段（T1）。
- Interaction semantics / status: READY。

### C-ROLEGRANT@1: 角色授权重算
- Provider / Consumers: T1（写）/ T4（校验）; Requirements: R3
- Public surface:
  - `employee_role` 直接保留来源 9 行（id 1–9，role_code: ADMIN、STORE_MANAGER、DUTY_MANAGER、CASHIER、WAREHOUSE、HR_SPECIALIST、REGION_SUPERVISOR、VERIFY_ROLE_01、VERIFY_ROLE_02），再新增 `(10,'PURCHASER','采购专员','STORE',1,'采购与供应商管理',1,...)`、`(11,'FIN_ACCOUNTANT','财务专员','ALL',1,'财务核算与对账',1,...)`。
  - `employee_employee_role` 直接保留来源 19 行（id 1–19）。
  - `employee_role_permission`：先 `DELETE FROM`；对每个 `(role_code, perm_code)` 旧关系按 `perm_code→id` 映射写入一行，并为每个被授权节点的全部祖先菜单（一级/二级）补一行；`ADMIN` 拥有 C-PERM@2 与 C-PERM@1 的全部菜单、接口、按钮节点。其余角色按 C-ROLEGRANT@2 的能力表授予。
  - 旧码 `grp:employee` 映射为 `101`；旧码 `approval:submit/art:price:change/stk:waste:record/hr:transfer/hr:offboard/hr:report` 映射为按钮节点 9001–9006 或对应新 manage 码（`art:price:change→art:price:manage`、`stk:waste:record→stk:waste:manage`）。其余旧码按同码映射；映射不到任何新码的旧关系直接丢弃。
  - 行 id 用 1 起连续整数；`create_time/update_time` 取 `2026-12-01 10:00:00`，`is_deleted=0`。
- Failure semantics: 同一 `(role_id, perm_id)` 只能一行（唯一键 `uk_role_permission` 存在则失败）；重复执行结果相同。
- Ownership: 同上两个 seed 文件（T1）。
- Interaction semantics / status: READY。

### C-FK@1: 跨模块引用完整性
- Provider / Consumers: T1（写 store seed）/ T4（执行校验）; Requirements: R5
- Public surface:
  - `store_store` 新增 `id=3`：`store_code='S003'`、`store_name='城北店'`、`region='成都'`、`address='成都市成华区城北大道 88 号'`、`store_type=1`、`supports_delivery=1`、`supports_pickup=1`、`status=1`、`manager_emp_id=7`、`create_time='2026-01-01 00:00:00'`、`update_time='2026-01-01 00:00:00'`、`is_deleted=0`。
  - `store_store.id=2` 的 `manager_emp_id` 由 `2`（离职）改为 `6`（周敏，store_id=2，在职）。
  - 校验列（必须全部可解析）：`employee_employee.store_id→store_store.id`、`employee_employee.supervisor_id→employee_employee.id`、`employee_*_role.employee_id/role_id`、`employee_role_permission.role_id/perm_id`、`employee_approval_record.apply_emp_id/approver_emp_id`、`employee_operation_log.operator_emp_id`、`employee_leave_request/employee_attendance/employee_attendance_record/employee_employee_certificate/employee_leave_balance/employee_work_schedule.employee_id`、`employee_work_schedule.shift_id→employee_shift.id`、`store_store.manager_emp_id`、`store_*`/`oms_*`/`pur_*`/`stk_*`/`fin_*`/`crm_*`/`art_price_plan` 中的 `*_emp_id`。
- Failure semantics: 任一引用悬空则迁移失败并报告 `表.列=值` 明细。
- Ownership: `fci-store/docs/seed/store_seed.sql`、`docs/sql/fci_retail_seed.sql` STORE 段（T1）。
- Interaction semantics / status: READY。

### C-SEED@1: seed 脚本同步
- Provider / Consumers: T1（写）/ T4（执行）; Requirements: R4
- Public surface:
  - `fci-employee/docs/seed/employee_seed.sql`：文件头 `USE fci_retail; SET NAMES utf8mb4;`；内容 = C-DATA@1 的 12 表 REPLACE + C-PERM@1 全量权限 + C-ROLEGRANT@1 全量角色权限；无 `t_*` 表名出现。
  - `docs/sql/fci_retail_seed.sql`：第 `-- ===== 来源：fci-employee/docs/seed/employee_seed.sql =====` 到 `-- ===== 来源：fci-art/docs/seed/art_seed.sql =====` 之前整段替换为与 `employee_seed.sql` 相同的语句（不含 `USE`），并补入 STORE 段 S003 行与 manager_emp_id 修正。
  - `fci-store/docs/seed/store_seed.sql`：补 S003 行、修正 id=2 的 manager_emp_id（文件内门店段若使用其他表名写法，按store模块现有风格同步）。
- Failure semantics: 两份员工 seed 除文件头 `USE`/注释外逐语句一致；导入后 14 表行数与 C-DATA@1 一致。
- Ownership: 上述 3 个文件（T1）。
- Interaction semantics / status: READY。

### C-SWAGGER@1: 默认参数可解析口径
- Provider / Consumers: T2（employee/auth）、T3（其余 8 模块）、T4（实测）; Requirements: R6
- Public surface（必须可解析的默认值，值为迁移后库中真实存在的键）:
  - employee：`employeeId=1`、`storeId=1`、`shiftId=1`、`year=2026`、`bizType=PRICE`+`bizId=1`、路径 `empId=1`/`roleId=1`/`id=1`/`approvalNo=AP20261201000101`（若这些参数是 required 且无默认值，则只要求 example 指向存在键）。
  - art：`categoryId=1`、`productId=1`、`skuId=1`、`storeId=1`、`memberId=1`、`brandId/status` 枚举、`page=0`、`size=10`。
  - crm：`memberId=1`、`phone=13800000001`、`current=1`、`size=10`。
  - fin：`skuId=1`、`storeId=0`（0 表示全部门店，允许）、`storeId=1`、`orderId=1`、`channel=WECHAT`、`metricType=SALES`。
  - omp：`storeId=1`、`skuId=1`、`platformId=1`、`areaCode=AREA001`、`channel=MEITUAN`、`syncStatus=1`。
  - oms：`storeId=1`、`memberId=1`、`orderId=1`、`orderNo=O20261201001`、`riderEmpId=1`、`pickerEmpId=1`、`pickupCode=654321`、`platformRefundNo=PAYRF20261201001`。
  - pur：`storeId=1`、`supplierId=1`、`poId=1`、`status` 枚举、`page=0`、`size=10`。
  - stk：`skuId=1`、`storeId=1`、`orderId=1`、`orderNo=O20261201001`、`batchId=1`、`status` 枚举。
  - store：`storeId=1`、`counterId=1`、`slot='早班'`、`radiusKm=5`、`warnDays=60`。
- 裁定规则：默认值可解析 → 不改代码；不可解析 → 只改该 controller/DTO 的 `defaultValue`/`example` 为库中存在的最近似键，禁止为此新增数据。`0`/空串/枚举字符串不作为主数据校验对象。
- Failure semantics: 任一必查默认值悬空则该模块检查不通过；修复后须能通过 `/v3/api-docs` 与一次实际 Execute（T4）。
- Ownership: `fci-employee/**/controller/*.java`、`fci-auth/**`（T2）；其余 8 模块 controller/dto java（T3）。
- Interaction semantics / status: READY。

### C-PERM@2: 全模块接口权限码扩展（在原 54 码基础上补齐其他模块）
- Provider / Consumers: T1（写 seed）/ T5–T12（各模块加注解）; Requirements: R2, R7
- Public surface: 新增下列 `perm_type=3` 接口节点（id 由 T1 在 1100–1299 段按“模块序、资源序、view 在前 manage 在后”连续分配；`perm_code` 与父菜单逐字如下，`api_path` 取该码覆盖的真实路由、逗号分隔）：
  - **ART**（父：201/202/203）：`art:brand:view`(201)、`art:brand:manage`(201)、`art:category:view`(201)、`art:category:manage`(201)、`art:product:view`(201)、`art:product:manage`(201)、`art:sku:view`(201)、`art:sku:manage`(201)、`art:price:view`(202)、`art:price:manage`(202)、`art:promotion:view`(202)、`art:promotion:manage`(202)、`art:shelf:view`(203)、`art:shelf:manage`(203)。
  - **PUR**（父：301/302/303）：`pur:supplier:view`(301)、`pur:supplier:manage`(301)、`pur:po:view`(302)、`pur:po:manage`(302)、`pur:receipt:view`(303)、`pur:receipt:manage`(303)。
  - **STK**（父：401–405）：`stk:inventory:view`(401)、`stk:inventory:manage`(401)、`stk:batch:view`(402)、`stk:batch:manage`(402)、`stk:stocktake:view`(403)、`stk:stocktake:manage`(403)、`stk:transfer:view`(404)、`stk:transfer:manage`(404)、`stk:waste:view`(405)、`stk:waste:manage`(405)。
  - **OMS**（父：701–704）：`oms:order:view`(701)、`oms:order:manage`(701)、`oms:after-sale:view`(702)、`oms:after-sale:manage`(702)、`oms:delivery:view`(703)、`oms:delivery:manage`(703)、`oms:pick:view`(704)、`oms:pick:manage`(704)。
  - **OMP**（父：601）：仅补 `omp:channel:sync`(601)。
  - **STORE**：现有 11 码已覆盖，不新增码。
  - **CRM / FIN**：现有码已覆盖外部接口，不新增码；`/inner/**` 与支付回调不建码。
- 动作映射规则（所有模块统一）：`GET`→该资源 `:view`；`POST/PUT/DELETE/PATCH`→该资源 `:manage`；`/inner/**` 一律不加注解、不建码；`/payments/callback` 公开回调不加注解。旧码 `art:price:change`、`stk:waste:record` 保留为历史按钮别名（9002/9003），但新接口用 `art:price:manage`/`stk:waste:manage` 控制。
- Failure semantics: 每个 `perm_type=3` 码的 `api_path` 必须逐条能在对应 controller 找到；新增码必须全部出现在 `employee_permission` 且被至少一个角色引用（除菜单）。
- Ownership: 两个员工 seed 文件（T1）。
- Interaction semantics / status: READY。

### C-AUTHZ@1: 各模块接口操作控制点鉴权
- Provider / Consumers: T5–T12（各模块 controller）; Requirements: R7
- Public surface: 在下列 controller 的**每个对外接口方法**上添加 `@PreAuthorize("hasAuthority('<码>')")`，码取自 C-PERM@2（已有注解的方法保持不变或改成统一粒度）：
  - art：`BrandController`→`art:brand:*`；`CategoryController`→`art:category:*`；`ProductController`→`art:product:*`；`SkuController`→`art:sku:*`；`PricePlanController`→`art:price:*`；`PromotionController`→`art:promotion:*`；`ShelfPositionController`→`art:shelf:*`。
  - pur：`SupplierController`→`pur:supplier:*`；`PurchaseOrderController`→`pur:po:*`；`GoodsReceiptController`→`pur:receipt:*`。
  - stk：`BatchController`→`stk:batch:*`；`InventoryController`/`InventoryLockController`/`InventoryLogController`/`StockContractController` 的库存相关→`stk:inventory:*`；`StockContractController` 批次相关→`stk:batch:*`、调拨→`stk:transfer:*`、报损→`stk:waste:*`；`StocktakeController`→`stk:stocktake:*`；`TransferOrderController`→`stk:transfer:*`；`WasteRecordController`→`stk:waste:*`。
  - oms：`OrderController`→`oms:order:*`；`AfterSaleController`→`oms:after-sale:*`；`DeliveryController`→`oms:delivery:*`；`PickTaskController`→`oms:pick:*`。
  - omp：`ChannelSyncController`→`omp:channel:sync`；`DeliveryAreaController`→`omp:delivery-area`；`PlatformController`→`omp:platform`；`PlatformSkuMappingController`→`omp:mapping`；`ReviewController`→`omp:review`；`ChannelAllocController` 保持 `omp:alloc`。
  - store：`SettlementController`/`DailySettlementController`/`WeighingRecordController`/`StoreActionController` 等当前无注解的 3 个对外方法，按 `store:settlement`/`store:weighing`/`store:status:update` 补注解。
  - employee：`ApprovalController` 的 `GET /approvals:check`→`approval:list`、`POST /approvals/{approvalNo}:decide` 保持 `approval:decide`；`EmployeeController` 的 `PUT /{empId}/status`→`employee:edit`；`AttendanceController` 的 `GET /attendance/mine`→`hr:attendance`；`AuthQueryController` 的 `GET /auth/me`、`GET /employees/{empId}:permissions` 不加注解（登录用户自身）。
  - crm / fin：`InnerCrmController`、`InnerFinController`、`PaymentController.callback` 等 `/inner/**` 与回调**不加**；其余对外接口核对后补齐。
- **硬性豁免（不得加注解）**：所有 `/inner/**`（Feign 内部调用不带用户权限头）、`/payments/callback`、`/approvals`（POST，被 CRM/FIN Feign 调用）、`/auth/login|refresh|logout`。
- Failure semantics: 加注解后内部调用不得受影响；若某方法同时服务内部与外部，以“方法级路径是否 `/inner/` 开头”为准区分，不新增双入口。
- Ownership: 见 task.md 各任务 write_set。
- Interaction semantics / status: READY。

### C-ROLEGRANT@2: 按现实职位分配角色能力
- Provider / Consumers: T1（写 seed）; Requirements: R3
- Public surface（角色 → 应授予的码集合；“模块 all view/manage” 指该模块 C-PERM@2 中所有 `:view` / `:manage` 码）：
  - `ADMIN`：全部菜单 + 全部接口 + 全部按钮。
  - `STORE_MANAGER` 店长：employee 全部、role:list、perm:list、approval 全部、audit:read、hr 全部、art 全部 view+manage、pur 全部 view、stk inventory/batch/stocktake/waste view+manage + transfer view、store 全部 view+manage、oms 全部 view+manage、crm member/coupon/marketing view + coupon:verify、fin bi/cost/recon view、omp 全部 view。
  - `DUTY_MANAGER` 值班经理：employee:list、role:list、approval list/decide、hr attendance/leave/schedule/shift/cert view、art price view+manage、stk inventory/batch/waste view+manage、store cashier-shift/counter/counter-shift/settlement/weighing/handover/reservation view+manage、oms 全部 view+manage、crm member view + coupon view/verify、omp 全部 view。
  - `CASHIER` 收银员：store cashier-shift/counter-shift/settlement/weighing/reservation view+manage、oms order view、crm member view + coupon view/verify、art price view。
  - `WAREHOUSE` 库管：stk 全部 view+manage、pur receipt/supplier/po view+manage、art product/sku view、oms pick view+manage。
  - `HR_SPECIALIST` 人事专员：employee 全部、role:list、perm:list、approval list、audit:read、hr 全部 view+manage、store store view、fin bi view。
  - `REGION_SUPERVISOR` 区域督导：nine 模块全部 `:view` + approval list/decide + audit:read + role:list + perm:list。
  - `PURCHASER` 采购专员（新增）：pur 全部 view+manage、art product/sku/brand/category view、stk inventory/batch view、fin cost view、omp platform view。
  - `FIN_ACCOUNTANT` 财务专员（新增）：fin 全部 view+manage、oms order/after-sale view、store settlement view、crm member view、art price view。
  - `VERIFY_ROLE_01`/`VERIFY_ROLE_02`：保留原 employee:list/add 映射 + 菜单 101。
  - 所有角色均补齐其被授予节点的全部祖先菜单。
- Failure semantics: 每个非删除角色至少 1 个叶子权限；ADMIN 覆盖全部节点；不得引用不存在码。
- Ownership: 两个员工 seed 文件（T1）。
- Interaction semantics / status: READY。

## 2.3 Service Interaction Matrix & Open Decisions

| Caller | Callee | Method | Transaction boundary | Lock order | Idempotency |
| ------ | ------ | ------ | -------------------- | ---------- | ----------- |
| T1 | 文件系统 | 写 3 个 seed 文件 | 无（构建期） | 先 employee_seed.sql，后 fci_retail_seed.sql，最后 store_seed.sql | 覆盖写，同内容 |
| T2 / T3 | seed 文件 | 只读核对默认值 | 无 | 无 | 只读 |
| T4 | MySQL `fci_retail` | 执行 employee_seed.sql → store_seed.sql → fci_retail_seed.sql | 每个脚本一个 autocommit 会话；失败即中止，允许整脚本重跑 | 先删关系表（role_permission）后删主表（permission），再插入 | DELETE+INSERT / REPLACE 全量收敛 |
| T4 | 各服务 `/v3/api-docs` 与业务接口 | HTTP 实测 | 无 | 无 | 只读/幂等查询优先 |
| T5–T12 | 各模块 controller | 加 `@PreAuthorize` 注解 | 无（源码级） | 模块内方法级，无跨表 | 幂等（同码重复） |
| T1 | 两个员工 seed 文件 | 写入全模块权限与角色授权 | 无 | 先 permission 后 role_permission | REPLACE/DELETE+INSERT 收敛 |

开放决策：
- D1（已更新）：除 `/inner/**`、`/payments/callback`、`POST /approvals`、`/auth/login|refresh|logout` 外，其余模块对外接口一律补 `@PreAuthorize`；`approval:submit` 保留为按钮节点（前端按钮/内部提交语义）。
- D2（已定）：权限 id 采用 1–9 / 101–905 / 1001–1054 / 1100–1299（新模块接口）/ 9001–9006（按钮）方案，旧 id 不复用。
- D3（已定）：`store_store` 补 S003，不改员工 store 归属。
- D4（已定）：新增 `PURCHASER`、`FIN_ACCOUNTANT` 两个内置角色以承载采购/财务职责。