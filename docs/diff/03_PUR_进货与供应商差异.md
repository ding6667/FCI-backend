# PUR 进货与供应商 · 设计-实现差异报告

> 对照基线：《需求规格说明书》第 7 章 REQ-SCM-001~008、《系统设计说明书》4.2.2 / 5.1（M02）、《测试报告》M02 7 条用例、《可行性分析报告》MOD-01
> 代码基线：`fci-backend/fci-pur`（fci-pur-core / fci-pur-api）
> 数据基线：`fci_retail` 中 `pur_*` 12 张表（75 行测试数据）
> 生成日期：2026-12-25

---

## 1. 结论摘要

PUR 域设计 6 张表全部落地且字段数完全一致（103 字段），并扩展 6 张表（到货预约、询价 2、退供索赔、供应商付款、供应商对账）补齐 REQ-SCM-002/004/007/008。8 条 REQ 中 7 条完整、1 条部分：**供应商周期评分与限单（REQ-SCM-006）未实现**，只有档案与证照。采购下单已真实接审批中心校验。

| 指标 | 设计（M02） | 实际 |
|---|---|---|
| 表数 | 6 | 12（+6） |
| 字段数 | 103 | 193（设计表 103，新增表 90） |
| Controller | — | 8 个 / 39 个端点（35 外部 + 4 内部） |
| ServiceImpl | PurchaseService 1 个（职责合并） | 7 个 |
| REQ 完成度 | — | 7 ✅ / 1 ⚠️ |

---

## 2. 需求规格完成度

| 需求编号 | 需求名称 | 状态 | 实现证据 | 差距说明 |
|---|---|---|---|---|
| REQ-SCM-001 | 补货建议（销量/在库/效期/天气/活动因子） | ✅ | `PurchaseOrderController#suggestReplenish`（GET /purchase-orders/replenish-suggestions）；STK `InnerStkController#replenishFactors` 提供库存因子 | 天气/活动系数未真实接入（STK 因子接口按现有字段计算），属简化 |
| REQ-SCM-002 | 询价与比价（多供应商评分择优） | ✅ | `InquiryController`（create/detail/page/addQuote/award）；`pur_inquiry`/`pur_inquiry_quote` | 评分模型以报价字段承载，未做加权评分算法 |
| REQ-SCM-003 | 采购订单（创建/下达/变更/取消） | ✅ | `PurchaseOrderController`（create/release/close/void/page/detail）；`PurConstants` 7 态；下单超额度调用 `RemoteEmployeeService.checkApproved` | 变更接口未单列，`update` 由 create 覆盖 |
| REQ-SCM-004 | 到货预约（供应商报时、排卸货窗口） | ✅ | `DeliveryAppointmentController`（create/confirm/cancel/page）；`pur_delivery_appointment` | 卸货窗口容量/库位排程未建模 |
| REQ-SCM-005 | 到货验收与定级（过磅/抽检/定等/扣重/拒收） | ✅ | `GoodsReceiptController#receiveGoods`；`pur_goods_receipt`/`pur_receipt_item`；验收合格经 `RemoteStkBatchService.createBatch/stockIn` 生成批次 | 抽样规则未配置化，定级依赖 `GradeStandard`（ART 侧缺失） |
| REQ-SCM-006 | 供应商档案与评估（证照/联系人/周期评分/限单） | ⚠️ | `SupplierController`（档案/资质校验/证照新增/到期预警）；`pur_supplier`/`pur_supplier_certificate` | **无周期评分、无到货合格率/时效/索赔次数统计、无限单控制** |
| REQ-SCM-007 | 退供与索赔（不合格批次退供、扣款、联动评分） | ✅ | `ReturnClaimController`（create/detail/page/confirm）；`pur_return_claim` | 索赔结果未回写供应商评分（评分体系缺失） |
| REQ-SCM-008 | 供应商对账（按实收与索赔生成应付、账期付款） | ✅ | `SupplierStatementController`（generate/detail/page/pay）；`pur_supplier_statement`/`pur_supplier_payment` | — |

---

## 3. 系统设计差异

### 3.1 数据模型

| 设计表 | 实际表 | 字段数 | 差异 |
|---|---|---|---|
| t_goods_receipt | pur_goods_receipt | 20 / 20 | 一致 |
| t_purchase_order | pur_purchase_order | 20 / 20 | 一致 |
| t_supplier_certificate | pur_supplier_certificate | 14 / 14 | 一致 |
| t_purchase_order_item | pur_purchase_order_item | 14 / 14 | 一致 |
| t_receipt_item | pur_receipt_item | 17 / 17 | 一致 |
| t_supplier | pur_supplier | 18 / 18 | 一致 |
| — | pur_delivery_appointment | — / 14 | 新增：到货预约 |
| — | pur_inquiry / pur_inquiry_quote | — / 13 / 16 | 新增：询价与报价 |
| — | pur_return_claim | — / 19 | 新增：退供索赔 |
| — | pur_supplier_payment | — / 12 | 新增：供应商账期付款 |
| — | pur_supplier_statement | — / 16 | 新增：供应商对账单 |

### 3.2 接口差异

- 设计 M02 5 个核心接口 → 实际 35 个外部端点，覆盖供应商/证照/采购单/补货建议/询价/预约/验收/退供/对账 8 类资源。
- 内部契约 4 个（取供应商、资质校验、采购单、验收单），供 STK 批次追溯使用；`STK→PUR` 是设计 21 条依赖中唯一在早期就已落地的链路。
- 实际路径与设计示例的 `/purchase-orders`、`/goods-receipts` 一致。

### 3.3 服务与规则

- 设计 1 个 PurchaseService → 实际 7 个 ServiceImpl（PurchaseOrder/Supplier/GoodsReceipt/Inquiry/DeliveryAppointment/ReturnClaim/SupplierStatement），服务粒度细化。
- 已实现规则：供应商证照缺失/过期在验收前硬校验（BR-09）；采购单状态机 7 态；验收定级与批次生成；退供索赔；供应商对账账期付款。
- 未实现：供应商周期评分（合格率/时效/索赔次数）、评分阈值限单、补货建议的天气/活动系数。

### 3.4 架构差异（模块级）

- 设计把「采购计划/补货建议」归 M02，实际补货建议接口落在 `PurchaseOrderController`，因子取自 STK；调用链 PUR→STK 真实存在。
- 设计「验收合格行即生成批次」——实际通过 `PUR→STK` Feign 建批入库真实落地，是全项目跨域正向链路最完整的一条。
- 设计「供应商评估/限单」属于供应商生命周期，实际完全没有对应表与接口，是 PUR 最大功能缺口。

---

## 4. 差异分级与整改建议

| 编号 | 差异 | 级别 | 影响 | 建议 |
|---|---|---|---|---|
| PUR-D01 ✅ | 供应商周期评分与限单未实现 | P1 | REQ-SCM-006 不支持择优与风险控制 | 新增 `pur_supplier_score`（周期/合格率/时效/索赔数/评分）与限单校验；退供/验收回写 |
| PUR-D02 ✅ | 补货建议天气/活动系数简化 | P2 | REQ-SCM-001 建议精度不足 | 接入天气服务/营销日历因子（可配置表） |
| PUR-D03 ✅ | 到货预约无窗口容量/库位排程 | P2 | REQ-SCM-004 仅登记预约 | 增加卸货窗口容量与冲突校验 |
| PUR-D04 ✅ | 表 6→12、接口 5→35 | P2 | 文档滞后 | 更新模块接口文档与 DDL |
---

## 实现状态（2026-12-25 补齐）

> 图例：✅ 已补齐（含简化/mock 实现）；❌ 按「架构改造直接抛弃」要求不实现。

### 本模块落地内容
- 新增 `pur_supplier_score` 表与 `PurExtController`：评分查询、`POST /supplier-scores:refresh` 按验收/退供自动计算评级与限单。
- 新增 `GET /replenish-suggestions/ext`（天气/活动因子随机 mock）与 `GET /delivery-appointments:window-check`（同窗口容量 3 单）。

### 前端入口
- 统一入口：`/app/ext-tools`「扩展能力中心」（SYS/ART/PUR/STK/STORE/OMP/OMS/CRM/FIN 九个页签，覆盖本模块全部扩展接口，含查询与写操作表单）。

### 数据库与验证
- 新增表已执行落库（本机 MySQL `fci_retail`），建表语句已追加至 `docs/sql` 对应模块 DDL 与 `fci_retail_schema.sql`。
- 扩展测试数据见 `docs/sql/15_ext_mock_data.sql`。
- 外部依赖（支付渠道/电子发票/第三方平台/天气）均为随机 mock，不接真实外部系统。
