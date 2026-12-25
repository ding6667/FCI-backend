# OMS 备货交付与售后 · 设计-实现差异报告

> 对照基线：《需求规格说明书》第 4 章 REQ-ORDER-005~014、《系统设计说明书》4.2.6 / 5.2 / 5.3（M06）、《测试报告》M06 10 条用例、《可行性分析报告》MOD-07/08
> 代码基线：`fci-backend/fci-oms`（fci-oms-core / fci-oms-api）
> 数据基线：`fci_retail` 中 `oms_*` 10 张表（95 行测试数据）+ `t_trade_outbox`（MQ）
> 生成日期：2026-12-25

---

## 1. 结论摘要

OMS 是核心交易编排模块，也是实现体量最大的模块：设计 9 张表全部落地（字段 193→194，`oms_order` 增加 `idempotency_key`），扩展 1 张缺货替换表；订单八态、状态日志、拣货补差、自提核销、退款、赔付均已实现并真实编排 ART/STK/CRM/FIN/OMP/STORE。10 条 REQ 中 8 条完整、2 条部分：**退货后的实物回收/复检**与**客诉责任判定联动供应商追责**不完整。另新增 outbox 交易事件基础设施，属设计外增强。

| 指标 | 设计（M06） | 实际 |
|---|---|---|
| 表数 | 9 | 10（+1 缺货替换）+ MQ outbox |
| 字段数 | 193 | 217（设计表 194，新增表 23） |
| Controller | — | 5 个 / 41 个端点（35 外部 + 6 内部） |
| ServiceImpl | OrderService、FulfillmentService、AfterSaleService 3 个 | 6 个（Order/PickTask/Delivery/Refund/AfterSale/Compensation） |
| REQ 完成度 | — | 8 ✅ / 2 ⚠️ |

---

## 2. 需求规格完成度

| 需求编号 | 需求名称 | 状态 | 实现证据 | 差距说明 |
|---|---|---|---|---|
| REQ-ORDER-005 | 订单受理与分派（全渠道统一、按规则分派门店/仓） | ✅ | `OrderController#create`（914 行 OrderServiceImpl 编排：门店校验→ART 计价→STK 锁批→CRM 验券→FIN 建支付→落单）；按门店/渠道分派 | 分派规则硬编码为下单门店，无中心仓路由策略 |
| REQ-ORDER-006 | 库存锁定与释放（近效期批次、超时释放） | ✅ | `OrderServiceImpl` 调 `stkRemoteClient.lockBatch`；取消/超时调 `releaseByOrder`；`@Scheduled` 60 秒扫描超时关单 | — |
| REQ-ORDER-007 | 拣货与称重补差（实重、重算金额、差额阈值） | ✅ | `PickTaskController`（start/submit/confirm-diff/shortage/substitute）；`oms_pick_task` 18 字段 | 差额阈值配置化程度低 |
| REQ-ORDER-008 | 配送调度与签收（派单/轨迹/签收凭证） | ✅ | `DeliveryController`（create/list/detail/dispatch/pickup/arrive/cancel）；`oms_delivery_order` 24 字段 | 第三方运力真实对接为适配层 |
| REQ-ORDER-009 | 自提核销（取货码、防冒领、扣库存） | ✅ | `OrderController#verifyPickup`（/orders/{no}/pickup-verify） | — |
| REQ-ORDER-010 | 缺货替换（等价替换或退款） | ✅ | `PickTaskController` shortage/substitute/list-substitutes；`oms_order_substitute` 23 字段 | — |
| REQ-ORDER-011 | 退货退款与商品回收（原路退款、复检回库/报损） | ⚠️ | `AfterSaleController`（受理/处理/核定/关闭）、`RefundController` 类退款接口、`RefundServiceImpl` 调 FIN 退款；`oms_refund_record` | **实物回收/复检/回库/转报损动作无单据与接口**；退款后库存回补未编排 |
| REQ-ORDER-012 | 坏果与缺重赔付（比例退款/退差/补发/发券、快赔） | ✅ | `CompensationController`（create/detail/issue）；`CompensationServiceImpl` 接 employee 审批 `checkApproved`；`oms_compensation` 20 字段 | 快赔信用分阈值硬编码，未配置化 |
| REQ-ORDER-013 | 客诉工单与责任判定（工单流转、限时、责任归属、供应商追责） | ⚠️ | `AfterSaleController` 工单状态机；`oms_after_sale_ticket` 27 字段含 `liable`、`deadline`；`InnerOrderController#listTicketsByBatch` 供 STK/供应商追溯 | **责任判定仅字段留痕，无判定规则、无供应商追责工单联动** |
| REQ-ORDER-014 | 订单评价（评分、差评回访、SKU/批次聚合） | ✅ | `fci-omp/ReviewController`（create/list/reply/delete）；`omp_review` 19 字段；差评触发回访未自动建单 | 评价聚合到 SKU/批次的分析未实现 |

---

## 3. 系统设计差异

### 3.1 数据模型

| 设计表 | 实际表 | 字段数 | 差异 |
|---|---|---|---|
| t_after_sale_ticket | oms_after_sale_ticket | 27 / 27 | 一致 |
| t_order | oms_order | 34 / 35 | +1 `idempotency_key`（下单幂等，唯一键） |
| t_order_discount | oms_order_discount | 15 / 15 | 一致 |
| t_order_item | oms_order_item | 26 / 26 | 一致 |
| t_compensation | oms_compensation | 20 / 20 | 一致 |
| t_delivery_order | oms_delivery_order | 24 / 24 | 一致 |
| t_order_status_log | oms_order_status_log | 10 / 10 | 一致 |
| t_pick_task | oms_pick_task | 18 / 18 | 一致 |
| t_refund_record | oms_refund_record | 19 / 19 | 一致 |
| — | oms_order_substitute | — / 23 | 新增：缺货等价替换记录 |
| — | t_trade_outbox | — / 16 | 新增（MQ）：交易事件发件箱 |

### 3.2 接口差异

- 设计 M06 14 个核心接口 → 实际 35 个外部端点 + 6 个内部端点。
- 实际接口覆盖订单、拣货任务、配送、售后、退款、赔付 6 类资源，售后动作最细（13 个端点）。
- 设计示例 `/orders`、`/pick-tasks`、`/after-sales` 与实际一致；退款单独 `/refunds`、赔付单独 `/compensations`，比设计更细。
- 内部契约 6 个：支付要素、支付成功通知、会员未完成订单数、会员消费统计、订单简报、按批次查售后工单。

### 3.3 服务与规则

- 设计 3 个服务 → 实际 6 个 ServiceImpl；`FulfillmentService` 未建类，职责拆为 `PickTaskService` + `DeliveryService`（与旧 Gap 清单的命名差异一致）。
- 订单八态完整实现（`OmsConstants` 0~8），状态 CAS + `oms_order_status_log`；下单幂等键唯一索引；超时关单定时任务。
- 跨域编排完整：下单 → ART `calcPrice`、STK `lockBatch`、CRM `verifyCouponByInstance`、FIN `createPayment`、STORE `brief`；支付回调 → 状态推进 + MQ `order.paid`；取消 → STK 释放 + CRM 退券。
- 未实现规则：退货实物回收/复检；责任判定规则与供应商追责联动；评价聚合分析。

### 3.4 架构差异（模块级）

- **交易主链收敛到 OMS**：设计 M06 是订单模块，实际 OMS 成为跨域编排中心（依赖 ART/STK/CRM/FIN/OMP/STORE/employee 7 个域），符合微服务下「编排服务」角色，但设计未明确该定位。
- **MQ 交易事件基础设施**：设计文档未定义 outbox/consume 两张表与 6 个队列；实际以 `order.paid`/`order.cancelled` 驱动 STK/CRM/OMP 异步副作用，属于实现级增强（已单独整理为 `docs/sql/10_mq_trade.sql`）。
- **评价跨域**：REQ-ORDER-014 由 OMP 实现；OMS 不持有评价数据。
- 设计 5.2 的 `createOrder` 六步编排与 `payOrder` 四步编排，实际在 `OrderServiceImpl` 中有对应实现（含失败补偿与幂等）。

---

## 4. 差异分级与整改建议

| 编号 | 差异 | 级别 | 影响 | 建议 |
|---|---|---|---|---|
| OMS-D01 ✅ | 退货实物回收/复检/回库/报损未实现 | P1 | REQ-ORDER-011 售后闭环断在「退款后」 | 增加退货收货单与复检结论，联动 STK 回库/报损 |
| OMS-D02 ✅ | 客诉责任判定与供应商追责无规则 | P1 | REQ-ORDER-013 只有字段留痕 | 定义责任判定规则（批次/仓储/配送/顾客），联动 PUR 索赔 |
| OMS-D03 ✅ | 评价聚合到 SKU/批次未实现 | P2 | 品质信号无法回流采购 | 增加评价聚合任务与 SKU 品质分 |
| OMS-D04 ✅ | 订单分派无中心仓路由 | P2 | REQ-ORDER-005 分派规则简化 | 增加门店/仓路由策略表 |
| OMS-D05 ✅ | 表 9→10、接口 14→41 | P2 | 文档滞后 | 更新模块接口文档与 DDL |
---

## 实现状态（2026-12-25 补齐）

> 图例：✅ 已补齐（含简化/mock 实现）；❌ 按「架构改造直接抛弃」要求不实现。

### 本模块落地内容
- 新增 `oms_return_receipt`、`oms_fulfillment_policy` 表与 `OmsExtController`：退货收货/复检、客诉责任判定、履约路由策略与订单路由。
- 新增 `GET /reviews/stats` 评价聚合（SKU/门店评分与差评数）。

### 前端入口
- 统一入口：`/app/ext-tools`「扩展能力中心」（SYS/ART/PUR/STK/STORE/OMP/OMS/CRM/FIN 九个页签，覆盖本模块全部扩展接口，含查询与写操作表单）。

### 数据库与验证
- 新增表已执行落库（本机 MySQL `fci_retail`），建表语句已追加至 `docs/sql` 对应模块 DDL 与 `fci_retail_schema.sql`。
- 扩展测试数据见 `docs/sql/15_ext_mock_data.sql`。
- 外部依赖（支付渠道/电子发票/第三方平台/天气）均为随机 mock，不接真实外部系统。
