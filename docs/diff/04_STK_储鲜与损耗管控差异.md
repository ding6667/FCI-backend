# STK 储鲜与损耗管控 · 设计-实现差异报告

> 对照基线：《需求规格说明书》第 9 章 REQ-INV-001~009、《系统设计说明书》4.2.3 / 5.1（M03）、《测试报告》M03 8 条用例、《可行性分析报告》MOD-02/03
> 代码基线：`fci-backend/fci-stk`（fci-stk-core / fci-stk-api）
> 数据基线：`fci_retail` 中 `stk_*` 12 张表（80 行测试数据）
> 生成日期：2026-12-25

---

## 1. 结论摘要

STK 是跨域集成最活跃的模块：设计 9 张表全部落地且字段数完全一致（156 字段），扩展 3 张表（批次冻结、冷链采集、召回）。9 条 REQ 中 7 条完整、2 条部分：**临期处置的「转制果切」缺少与 ART 配方的联动**、**盘点差异确认/调账/归责动作缺失**（仅创建盘点单与差异计算）。调拨七态、报损审批、批次追溯均已真实落地。

| 指标 | 设计（M03） | 实际 |
|---|---|---|
| 表数 | 9 | 12（+3） |
| 字段数 | 156 | 200（设计表 156，新增表 44） |
| Controller | — | 11 个 / 60 个端点（48 外部 + 12 内部） |
| ServiceImpl | InventoryService、BatchService、TransferService 3 个 | 12 个（含 contract/workflow 双层） |
| REQ 完成度 | — | 7 ✅ / 2 ⚠️ |

---

## 2. 需求规格完成度

| 需求编号 | 需求名称 | 状态 | 实现证据 | 差距说明 |
|---|---|---|---|---|
| REQ-INV-001 | 批次入库（生产日期/效期/供应商/库位） | ✅ | `BatchController`（create/detail/page）；`InnerStkController` createBatch/stockIn；`stk_batch` 25 字段含效期与供应商/采购单/库位 | — |
| REQ-INV-002 | 效期监控（按品类阈值扫描临期清单） | ✅ | `StockContractController`（/contract/batches/near-expiry、refresh-remaining-days）；`art_category.near_expiry_days` 提供阈值 | 扫描为接口触发，无定时任务 |
| REQ-INV-003 | 临期处置（阶梯折价/转制果切/停售/报损四出口） | ⚠️ | 停售 `/contract/batches/{no}/stop-sale`；报损 `WasteRecordController`；折价在 ART `POST /prices/near-expiry-discount`；转制以报损类型 2 + 库存流水 8 + 调拨类型 4 留痕 | **转制果切未关联 ART 配方扣料**（`art_recipe` 存在但 STK 未调用）；四出口未形成统一处置单据 |
| REQ-INV-004 | 报损登记（原因/数量/金额/凭证、超阈值审批） | ✅ | `WasteRecordController`；`/contract/waste` 入账；`StockContractServiceImpl:359` 调 `RemoteEmployeeService.checkApproved` | 审批校验已接；凭证仅 JSON 字段 |
| REQ-INV-005 | 盘点与差异（周期盘/高值日盘、差异分析、调账审批） | ⚠️ | `StocktakeController`（create 携带明细/详情/分页/按状态查询）自动计算差异量/差异金额；`stk_stocktake`/`stk_stocktake_item` | **无盘点差异确认、调账入账、二次盘点、归责分类动作接口**；`status` 无流转接口 |
| REQ-INV-006 | 库存调拨（申请/审批/出库/在途/收货） | ✅ | `StockContractController`（apply/approve/ship/receive/diff）；`TransferOrderController`；`stk_transfer_order` 20 字段 | 调拨审批已接 `checkApproved`（`TransferWorkflowServiceImpl:189`） |
| REQ-INV-007 | 隔离与召回（批次冻结、追溯流向、召回任务） | ✅ | `RecallController`（create/page/detail/advance）；`stk_batch_freeze`；`/contract/batches/{no}/trace`、`affected-orders` | 冻结接口未单独暴露（由召回/停售驱动） |
| REQ-INV-008 | 可售量计算（渠道比例与安全余量） | ✅ | `/contract/inventory/sellable` 调 OMP 渠道比例；`stk_inventory` 15 字段（在库/锁定/可用/安全余量/version） | — |
| REQ-INV-009 | 冷链监控（温湿度采集、越限告警） | ✅ | `ColdChainController`（create/list/list-alerts）；`stk_cold_chain_record` 19 字段 | 告警为查询判定，无推送 |

---

## 3. 系统设计差异

### 3.1 数据模型

| 设计表 | 实际表 | 字段数 | 差异 |
|---|---|---|---|
| t_batch | stk_batch | 25 / 25 | 一致 |
| t_inventory | stk_inventory | 15 / 15 | 一致 |
| t_inventory_lock | stk_inventory_lock | 17 / 17 | 一致 |
| t_transfer_order | stk_transfer_order | 20 / 20 | 一致 |
| t_waste_record | stk_waste_record | 20 / 20 | 一致 |
| t_inventory_log | stk_inventory_log | 13 / 13 | 一致 |
| t_stocktake | stk_stocktake | 17 / 17 | 一致 |
| t_stocktake_item | stk_stocktake_item | 15 / 15 | 一致 |
| t_transfer_item | stk_transfer_item | 14 / 14 | 一致 |
| — | stk_batch_freeze | — / 11 | 新增：批次冻结记录 |
| — | stk_cold_chain_record | — / 19 | 新增：冷链温湿度采集 |
| — | stk_recall | — / 14 | 新增：批次召回任务 |

### 3.2 接口差异

- 设计 M03 14 个核心接口 → 实际 48 个外部端点 + 12 个内部端点。
- 实际接口分四组：基础台账（`/batches`、`/inventories`、`/inventory-locks`、`/inventory-logs`、`/stocktakes`、`/transfer-orders`、`/waste-records`）、契约动作（`/contract/**` 16 个）、冷链（`/cold-chain-*`）、召回（`/recalls`）。
- `/contract/**` 是设计契约的落地集中区：锁库/扣减/释放/可售/报损/临期/追溯/停售/调拨全在此，与设计「接口契约先行」一致。
- 设计示例 `/inventory/locks`、`/batches:by-expiry`、`/transfers` 与实际 `/inventory-locks`、`/contract/batches/near-expiry`、`/contract/transfers` 路径命名有差异。

### 3.3 服务与规则

- 设计 3 个服务 → 实际 12 个 ServiceImpl，其中 `StockContractServiceImpl`（契约动作）、`BatchLifecycleServiceImpl`（批次生命周期）、`TransferWorkflowServiceImpl`（调拨工作流）为新拆分。
- 已实现规则：FEFO 近效期优先（锁定按效期排序）；库存 CAS 乐观锁；锁定只冻结不扣减、超时释放；报损审批；调拨审批与差异处置；批次正反向追溯（反查 PUR 采购/验收/供应商）。
- 未实现规则：盘点差异调账；转制果切配方扣料；临期处置统一单据与审批。

### 3.4 架构差异（模块级）

- **跨域调用最密集**：STK→PUR（批次追溯）、STK→OMP（可售比例/下架）、STK→ART（SKU/计价）、STK→STORE（门店校验）、STK→FIN（成本/报表推送）、STK→employee（审批）均已接，是实际跨域集成度最高的域。
- **MQ 消费方**：订阅 `order.paid` 扣减库存、`order.cancelled` 释放锁定，消费幂等表 `t_trade_event_consume`。
- 设计「批次五态」以 `stk_batch.status` 承载；设计「调拨七态」以 `stk_transfer_order.status` 0~7 承载，状态机完整。
- 设计要求的「扫描在业务低峰执行、预警触达 ≤10 分钟」未实现调度，仅接口触发扫描。

---

## 4. 差异分级与整改建议

| 编号 | 差异 | 级别 | 影响 | 建议 |
|---|---|---|---|---|
| STK-D01 ✅ | 盘点差异确认/调账/归责缺失 | P1 | REQ-INV-005 闭环断在「盘点后」 | 补 confirm/adjust 接口与审批、盘盈盘亏库存流水 |
| STK-D02 ✅ | 转制果切未联动 ART 配方 | P1 | REQ-INV-003 四出口不完整，原料扣减靠人工 | 转制单调用 ART 配方计算原料并扣批次 |
| STK-D03 ✅ | 临期扫描/冷链告警无定时任务 | P2 | 预警依赖人工触发 | 增 `@Scheduled` 或外部调度，按品类阈值扫描 |
| STK-D04 ✅ | 设计 14→实际 60（含内部 12）端点 | P2 | 契约文档滞后 | 更新模块接口文档 |
---

## 实现状态（2026-12-25 补齐）

> 图例：✅ 已补齐（含简化/mock 实现）；❌ 按「架构改造直接抛弃」要求不实现。

### 本模块落地内容
- `StkExtController` 新增 `POST /stocktakes/{id}:confirm`、`POST /stocktakes/{id}:adjust`（盘盈盘亏写库存流水并调整可售量）。
- 新增 `POST /waste-records:reprocess` 转制果切，按 `art_recipe_item` 用量扣减批次可用量并记流水。
- 新增 `StockAlertJob` 每小时刷新近效期标记与安全库存预警。

### 前端入口
- 统一入口：`/app/ext-tools`「扩展能力中心」（SYS/ART/PUR/STK/STORE/OMP/OMS/CRM/FIN 九个页签，覆盖本模块全部扩展接口，含查询与写操作表单）。

### 数据库与验证
- 新增表已执行落库（本机 MySQL `fci_retail`），建表语句已追加至 `docs/sql` 对应模块 DDL 与 `fci_retail_schema.sql`。
- 扩展测试数据见 `docs/sql/15_ext_mock_data.sql`。
- 外部依赖（支付渠道/电子发票/第三方平台/天气）均为随机 mock，不接真实外部系统。
