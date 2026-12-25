# STORE 门店运营与收银 · 设计-实现差异报告

> 对照基线：《需求规格说明书》第 6 章 REQ-STORE-001~006、《系统设计说明书》4.2.4 / 5.1（M04）、《测试报告》M04 8 条用例、《可行性分析报告》MOD-04
> 代码基线：`fci-backend/fci-store`（fci-store-core / fci-store-api）
> 数据基线：`fci_retail` 中 `store_*` 10 张表（60 行测试数据）
> 生成日期：2026-12-25

---

## 1. 结论摘要

STORE 是**数据模型与设计 100% 一致**的模块：10 张表、162 个字段全部对齐，设计表无一缺漏。但业务职责与设计发生重组：**收银结算（购物单、支付明细、小票）不在 STORE 域实现**，由 OMS 订单 + FIN 支付承接；STORE 只做称重、日结、交接班。6 条 REQ 中 3 条完整、3 条部分（收银结算/店内退换货/离线收银）。

| 指标 | 设计（M04） | 实际 |
|---|---|---|
| 表数 | 10 | 10（完全一致） |
| 字段数 | 162 | 162（完全一致） |
| Controller | — | 13 个 / 51 个端点（48 外部 + 3 内部） |
| ServiceImpl | StoreService、ShiftService、SettlementService 3 个 | 12 个 |
| REQ 完成度 | — | 3 ✅ / 3 ⚠️ |

---

## 2. 需求规格完成度

| 需求编号 | 需求名称 | 状态 | 实现证据 | 差距说明 |
|---|---|---|---|---|
| REQ-STORE-001 | 称重计价（电子秤读数、扣皮重、价格档、标签） | ✅ | `SettlementController`（POST /weighings、/weighings/{id}:manual-reweigh）；`WeighingRecordController`；`store_weighing_record` 20 字段（毛/皮/净） | 电子秤硬件对接为接口入参，无设备驱动（需求亦排除驱动） |
| REQ-STORE-002 | 收银结算（购物单、会员识别、优惠、组合支付、小票） | ⚠️ | 收银主链由 OMS `OrderController` + FIN `PaymentController` + CRM 会员/券实现；STORE 域无购物单/交易流水/支付明细实体与接口 | **设计 6.4 要求的「购物单与交易流水、支付明细」未在 STORE 落表**；小票打印无接口；STORE 无 checkout 端 |
| REQ-STORE-003 | 店内退换货受理 | ⚠️ | `fci-oms/AfterSaleController` 提供售后受理（createTicket/handle/assess/close） | STORE 无店内受理入口，退换货统一归 OMS；门店角色经网关调用 OMS |
| REQ-STORE-004 | 预订与自提（收定金、到货通知、取货核销） | ✅ | `ReservationController`（create/verify/cancel/page）；`store_reservation` 17 字段；OMS `/orders/{no}/pickup-verify` | — |
| REQ-STORE-005 | 交班日结（当班汇总、支付方式、长短款、交接班记录） | ✅ | `CounterShiftController`（收银台班次/收银员班次）、`DailySettlementController`（create/review/page）、`SettlementController`（/settlements:daily、handle-diff）、`ShiftHandoverController`；4 张表 | 日结汇总取 FIN 实收（`InnerFin /payments/received`） |
| REQ-STORE-006 | 门店证照与食安台账 | ✅ | `StoreAdminController`、`StoreLicenseController`（到期预警）、`FoodSafetyLedgerController`；3 张表 | 食安台账为 JSON 记录，无模板校验 |

---

## 3. 系统设计差异

### 3.1 数据模型

| 设计表 | 实际表 | 字段数 | 差异 |
|---|---|---|---|
| t_cashier_shift_detail | store_cashier_shift_detail | 12 / 12 | 一致（BCNF 分解表 2） |
| t_counter_shift | store_counter_shift | 11 / 11 | 一致（BCNF 分解表 1） |
| t_daily_settlement | store_daily_settlement | 23 / 23 | 一致（diff_level 三档） |
| t_weighing_record | store_weighing_record | 20 / 20 | 一致 |
| t_counter | store_counter | 13 / 13 | 一致 |
| t_food_safety_ledger | store_food_safety_ledger | 14 / 14 | 一致 |
| t_reservation | store_reservation | 17 / 17 | 一致 |
| t_shift_handover | store_shift_handover | 18 / 18 | 一致 |
| t_store | store_store | 19 / 19 | 一致 |
| t_store_license | store_store_license | 15 / 15 | 一致 |

### 3.2 接口差异

- 设计 M04 10 个核心接口 → 实际 48 个外部端点，覆盖门店/证照/收银台/收银台班次/收银员班次/日结/称重/交接班/预订/食安台账 10 类资源。
- 设计示例 `/weighings`、`/settlements:daily`、`/shifts:handover` 与实际一致（实际另有 `/daily-settlements`、`/shift-handovers` REST 风格并存）。
- 内部接口 3 个：门店简报、批量简报、配送范围，供 employee/oms/pur 调用。

### 3.3 服务与规则

- 设计 3 个服务 → 实际 12 个 ServiceImpl，拆分为 Store/StoreAdmin/StoreLicense/Counter/CounterShift/DailySettlement/Shift/ShiftHandover/Settlement/WeighingRecord/Reservation/FoodSafetyLedger。
- 已实现规则：毛/皮/净三值留证；手工改重只追加（`manual-reweigh` 需审批 `checkApproved`）；日结差异三档（`diff_level`）与处置；日结同键覆盖幂等；收银台-收银员 BCNF 双表。
- 未实现规则：离线收银队列（`SettlementServiceImpl#offlineSettleAllowed` 仅校验门店状态，TODO 明确「离线时长≤2h 与本地券/价格有效期校验待接入」）；小票打印；购物单/支付明细落库。

### 3.4 架构差异（模块级）

- **收银职责外移**：设计把「购物单、支付明细」放 M04 门店运营；实际由 OMS 订单（`oms_order`/`oms_order_item`/`oms_order_discount`）+ FIN 支付（`fin_payment`）承载，STORE 只保留称重与日结。这是**领域边界重划**，不是简单缺失：订单是跨渠道统一实体，放 OMS 合理，但设计文档未同步。
- **排班双轨**：`store_counter_shift`/`store_cashier_shift_detail`（收银台岗位排班）与 `employee_work_schedule`（员工人事排班）分属 STORE/SYS，无同步机制。
- **日结数据来源**：实际 `DailySettlementService` 从 FIN 的 `/inner/fin/payments/received` 取实收汇总，跨域调用已接；设计未定义该依赖。
- **门店主数据权威**：`store_store` 归 STORE 域，employee/oms/pur 均经 Feign `RemoteStoreService` 取门店简报，符合实际架构；设计文档未明确门店主数据归属。

---

## 4. 差异分级与整改建议

| 编号 | 差异 | 级别 | 影响 | 建议 |
|---|---|---|---|---|
| STORE-D01 ❌ | 收银购物单/支付明细不在 STORE 落库 | P1 | 与设计 6.4 数据需求不一致；门店侧无法独立对单 | 在设计文档中明确「交易实体归 OMS/FIN」，或补 `store_sale_bill` 视图/接口 |
| STORE-D02 ✅ | 离线收银未实现（仅准入判定） | P1 | REQ-STORE-002 离线 ≥2h 未达标 | 实现本地 IndexedDB/队列 + 恢复补传 + 幂等键 |
| STORE-D03 ✅ | 店内退换货无 STORE 入口 | P2 | 门店操作路径绕行 OMS | 在 STORE 补受理代理接口或明确前端直调 OMS |
| STORE-D04 ✅ | 排班双轨无同步 | P1 | 人事排班与收银排岗可能冲突 | 定义同步契约（employee 排班 → store 收银台分配）或合并排班表 |
| STORE-D05 ✅ | 小票打印/硬件接口未实现 | P2 | 需求 13.2 硬件接口缺失 | 补打印任务接口或明确由 POS 前端直连 |
---

## 实现状态（2026-12-25 补齐）

> 图例：✅ 已补齐（含简化/mock 实现）；❌ 按「架构改造直接抛弃」要求不实现。

### 本模块落地内容
- 新增 `store_offline_trade` 表与 `StoreExtController`：离线交易登记/补传/查询（幂等键，mock 同步成功）。
- 新增 `POST /after-sales:proxy`（同库写入 OMS 售后工单）、`GET /shifts:schedule-check`、`POST /receipts:print`（mock 小票）。
- STORE-D01（收银实体回迁 STORE）按架构改造要求放弃，维持 OMS+FIN 承接。

### 前端入口
- 统一入口：`/app/ext-tools`「扩展能力中心」（SYS/ART/PUR/STK/STORE/OMP/OMS/CRM/FIN 九个页签，覆盖本模块全部扩展接口，含查询与写操作表单）。

### 数据库与验证
- 新增表已执行落库（本机 MySQL `fci_retail`），建表语句已追加至 `docs/sql` 对应模块 DDL 与 `fci_retail_schema.sql`。
- 扩展测试数据见 `docs/sql/15_ext_mock_data.sql`。
- 外部依赖（支付渠道/电子发票/第三方平台/天气）均为随机 mock，不接真实外部系统。
