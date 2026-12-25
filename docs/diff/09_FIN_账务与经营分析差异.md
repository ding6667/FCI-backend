# FIN 账务与经营分析 · 设计-实现差异报告

> 对照基线：《需求规格说明书》第 10 章 REQ-BI-001~008、《系统设计说明书》4.2.8 / 5.1（M08）、《测试报告》M08 8 条用例、《可行性分析报告》MOD-09/11
> 代码基线：`fci-backend/fci-fin`（fci-fin-core / fci-fin-api）
> 数据基线：`fci_retail` 中 `fin_*` 9 张表（54 行测试数据）
> 生成日期：2026-12-25

---

## 1. 结论摘要

FIN 设计 7 张表全部落地（142→144 字段，`fin_reconciliation` +2），扩展 2 张表（费用分摊、退款台账）。8 条 REQ 中 6 条完整、2 条部分：**周期报表导出/推送缺失**、**电子发票仅状态机无真实平台对接**。对账三要素、成本毛利、费用分摊、经营看板、异常下钻、预测预警均已实现。原设计中的 ClickHouse/FastAPI 分析层未落地，BI 改由 Java 查 MySQL 宽表。

| 指标 | 设计（M08） | 实际 |
|---|---|---|
| 表数 | 7 | 9（+2） |
| 字段数 | 142 | 174（设计表 144，新增表 30） |
| Controller | — | 6 个 / 43 个端点（34 外部 + 9 内部） |
| ServiceImpl | PaymentService、ReconciliationService、BiQueryService 3 个 | 5 个（Payment/Reconciliation/Bi/Invoice/SkuCost） |
| REQ 完成度 | — | 6 ✅ / 2 ⚠️ |

---

## 2. 需求规格完成度

| 需求编号 | 需求名称 | 状态 | 实现证据 | 差距说明 |
|---|---|---|---|---|
| REQ-BI-001 | 多渠道对账（门店/小程序/平台逐笔匹配） | ✅ | `ReconciliationController`（import/match/auto-match/mark-diff/credit-used/page）；`fin_reconciliation` 26 字段（三要素匹配、挂账上限触发）；`fin_refund_log` | 银行流水导入格式单一；对账差异补账需人工 |
| REQ-BI-002 | 成本与毛利核算（移动加权/批次成本、SKU/品类/门店毛利） | ✅ | `CostController`（/sku-costs 记录/分页/最新）；`BiController`（/bi/sales、/bi/wastage、/bi/dashboard 含毛利/毛利率；`fin_rpt_daily_sales.gross_profit`） | 成本核算为批次成本录入，移动加权未实现 |
| REQ-BI-003 | 费用分摊（券让利/配送补贴/佣金按规则分摊） | ✅ | `BiController`（/bi/cost-allocations 计算/分页/汇总）；`fin_cost_allocation` 21 字段；支持金额/数量/均摊三种方式 | 分摊规则简化，无供应商共担 |
| REQ-BI-004 | 经营看板（销售/损耗/库存/会员/履约/渠道多维） | ✅ | `BiController#dashboard`（销售额/毛利/损耗/临期/热销）；`/bi/metrics` 指标字典 | 会员/履约维度较弱，以销售/损耗为主 |
| REQ-BI-005 | 异常下钻（指标→SKU/批次/门店/订单/责任环节） | ✅ | `GET /reports/metrics/{code}:drill`；`/bi/alerts` 库存与流失预警 | 下钻到批次/订单需依赖 STK/OMS 数据，跨域下钻有限 |
| REQ-BI-006 | 周期报表（日/周/月生成、导出、推送） | ⚠️ | `POST /reports/refresh-etl` 重算宽表；`fin_rpt_daily_sales`/`fin_rpt_batch_waste` 宽表 | **无报表导出（Excel/PDF）、无定时生成、无推送** |
| REQ-BI-007 | 开具发票（受理申请、电子发票记录） | ⚠️ | `InvoiceController`（apply/page/detail/issue/red-flush/void）；`fin_invoice` 25 字段状态机 | **真实电子发票平台未对接**（`InvoiceServiceImpl` 明确 TODO），仅状态流转与留痕 |
| REQ-BI-008 | 预测与预警（销量趋势、流失预警） | ✅ | `BiController#forecast`（移动平均，品类×门店×日）、`/bi/alerts`（低库存可用天数/会员购买下滑） | 模型为移动平均，精度回评未实现 |

---

## 3. 系统设计差异

### 3.1 数据模型

| 设计表 | 实际表 | 字段数 | 差异 |
|---|---|---|---|
| t_payment | fin_payment | 20 / 20 | 一致（callback_json 原文、幂等键） |
| t_reconciliation | fin_reconciliation | 24 / 26 | +2（挂账上限/信用相关扩展列） |
| t_rpt_daily_sales | fin_rpt_daily_sales | 23 / 23 | 一致 |
| t_bi_metric | fin_bi_metric | 15 / 15 | 一致（6 条指标 seed） |
| t_invoice | fin_invoice | 25 / 25 | 一致 |
| t_rpt_batch_waste | fin_rpt_batch_waste | 21 / 21 | 一致 |
| t_sku_cost | fin_sku_cost | 14 / 14 | 一致 |
| — | fin_cost_allocation | — / 21 | 新增：费用分摊明细 |
| — | fin_refund_log | — / 9 | 新增：退款动作与幂等台账 |

### 3.2 接口差异

- 设计 M08 9 个核心接口 → 实际 34 个外部端点 + 9 个内部端点，覆盖支付、退款、对账、发票、成本、BI、费用分摊、预测、预警 8 类资源。
- 设计示例 `/payments/callback`、`/reconciliations`、`/reports/metrics` 与实际一致；实际 `/reports/metrics/{code}:drill` 保留冒号风格。
- 内部契约 9 个：支付查询/实收汇总/建支付/回调/退款/最新成本/挂账占用/日销售重算/批次损耗重算，供 OMS/STORE/STK 调用。

### 3.3 服务与规则

- 设计 3 个服务 → 实际 5 个 ServiceImpl（Payment/Reconciliation/Bi/Invoice/SkuCost）。
- 已实现规则：支付六态（0~5）、回调幂等（`idempotent_key` 唯一）；对账三要素匹配与自动匹配；费用分摊三种算法；毛利率计算；移动平均预测；成本涨幅超 20% 待审批（TODO 未接审批）。
- 未实现规则：真实微信/支付宝预下单与验签（`PaymentServiceImpl:95/128/235` TODO）；电子发票平台；报表导出/推送；成本涨幅审批。

### 3.4 架构差异（模块级）

- **分析层降级**：设计 L4 为 ClickHouse + FastAPI + ECharts，实际无 ClickHouse/FastAPI，BI 由 `fci-fin` Java 服务直接聚合 MySQL 宽表（`fin_rpt_daily_sales`/`fin_rpt_batch_waste`），ETL 通过 `POST /reports/refresh-etl` 手工/接口触发，无 XXL-Job 定时。
- **支付职责**：FIN 是支付与账务唯一入口；OMS 下单调用 `FinRemoteClient.createPayment`，支付回调由 FIN 处理后再推进 OMS 状态，链路已打通。设计「支付结果驱动订单状态」的耦合方向与实现一致（OMS→FIN→OMS 回调）。
- **发票**：`fin_invoice` 状态机（0 申请中/1 已开具/2 失败/3 已红冲/4 已作废）完整，但对接外部开票平台为 TODO。
- **对账挂账约束发货**：`GET /reconciliations/credit-used` 提供渠道未到账金额，OMS 下单检查（`OrderServiceImpl:576`），实现设计 BR-26。

---

## 4. 差异分级与整改建议

| 编号 | 差异 | 级别 | 影响 | 建议 |
|---|---|---|---|---|
| FIN-D01 ✅ | 报表导出/定时生成/推送缺失 | P1 | REQ-BI-006 只完成「生成宽表」 | 增导出接口（Excel/PDF）、`@Scheduled` 日/周/月报表任务与推送 |
| FIN-D02 ✅ | 电子发票真实平台未接 | P2（原低优先级） | REQ-BI-007 仅状态留痕 | 对接电子发票平台或明确演示边界 |
| FIN-D03 ✅ | 真实支付渠道预下单/验签 TODO | P1 | 支付为演示串，无法真实收款 | 接微信/支付宝 SDK，回调验签与重放防护 |
| FIN-D04 ✅ | 成本涨幅审批未接 employee | P2 | BR-14 成本保护不完整 | `SkuCostServiceImpl` 接 `/approvals` |
| FIN-D05 ❌ | 无 ClickHouse/FastAPI，分析层降级 | P2 | 与系统设计 L4 不符 | 文档改为「MySQL 宽表 + Java BI」，或按可研回退方案说明 |
| FIN-D06 ✅ | 表 7→9、接口 9→43 | P2 | 文档滞后 | 更新模块接口文档与 DDL |
---

## 实现状态（2026-12-25 补齐）

> 图例：✅ 已补齐（含简化/mock 实现）；❌ 按「架构改造直接抛弃」要求不实现。

### 本模块落地内容
- `FinExtController` 新增 `GET /reports/export` CSV 导出、`POST /invoices/{id}:mock-issue` 电子发票 mock、`POST /payments:mock-prepay` 支付渠道 mock、`GET /sku-costs:approval-check` 成本审批校验。
- FIN-D05（ClickHouse/FastAPI 分析层）按架构改造要求放弃。

### 前端入口
- 统一入口：`/app/ext-tools`「扩展能力中心」（SYS/ART/PUR/STK/STORE/OMP/OMS/CRM/FIN 九个页签，覆盖本模块全部扩展接口，含查询与写操作表单）。

### 数据库与验证
- 新增表已执行落库（本机 MySQL `fci_retail`），建表语句已追加至 `docs/sql` 对应模块 DDL 与 `fci_retail_schema.sql`。
- 扩展测试数据见 `docs/sql/15_ext_mock_data.sql`。
- 外部依赖（支付渠道/电子发票/第三方平台/天气）均为随机 mock，不接真实外部系统。
