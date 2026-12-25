# OMP 线上商城 · 设计-实现差异报告

> 对照基线：《需求规格说明书》第 4 章 REQ-ORDER-001~004、第 8 章 REQ-MKT-005、《系统设计说明书》4.2.5 / 5.1（M05）、《测试报告》M05 6 条用例、《可行性分析报告》MOD-06
> 代码基线：`fci-backend/fci-omp`（fci-omp-core / fci-omp-api）
> 数据基线：`fci_retail` 中 `omp_*` 5 张表（30 行测试数据）
> 生成日期：2026-12-25

---

## 1. 结论摘要

OMP 设计 5 张表全部落地且字段数完全一致（78 字段），是「数据模型零漂移」的第二个模块。5 条承载 REQ 中 3 条完整、2 条部分：**商品浏览与下单缺少后端购物车与下单入口**（仅目录查询，下单由 OMS 承接）、**渠道投放仅做到渠道可售量分配，无首页位/专题/活动商品投放**。平台接入、配送范围、评价均已实现。

| 指标 | 设计（M05） | 实际 |
|---|---|---|
| 表数 | 5 | 5（完全一致） |
| 字段数 | 78 | 78（完全一致） |
| Controller | — | 8 个 / 35 个端点（30 外部 + 5 内部） |
| ServiceImpl | ChannelSyncService、PlatformMappingService 2 个 | 7 个 |
| REQ 完成度 | — | 3 ✅ / 2 ⚠️ |

---

## 2. 需求规格完成度

| 需求编号 | 需求名称 | 状态 | 实现证据 | 差距说明 |
|---|---|---|---|---|
| REQ-ORDER-001 | 商品浏览与下单（SKU/规格、可售量与效期校验） | ⚠️ | `CatalogController#catalog` 提供线上商品目录；`InnerOmpController#sellable` 取可售量；下单由 `fci-oms/OrderController#create` | **无购物车实体/接口**（购物车在前端本地维护）；无「按门店浏览」独立接口，目录依赖商品域 |
| REQ-ORDER-002 | 在线支付（第三方渠道、组合支付、回调补偿） | ✅ | 由 `fci-fin/PaymentController`（create/callback/refund）承接；OMP 只做渠道侧订单与状态回传 | 真实渠道预下单/验签为 TODO（FIN 侧） |
| REQ-ORDER-003 | 履约方式选择（即时配送/预约时段/到店自提、范围校验） | ✅ | `DeliveryAreaController`（/delivery-areas:check 配送围栏）；OMS `DeliveryController`（create/dispatch/pickup/arrive）；STORE `ReservationController`（自提） | 时段容量校验未建模 |
| REQ-ORDER-004 | 第三方平台订单接入（拉单、SKU 映射、接单回传） | ✅ | `PlatformController`（平台档案）、`PlatformSkuMappingController`（映射/`platform-orders:resolve`/价差巡检）、`ChannelSyncController`（publish/locks/retry-failed）；`omp_platform*`/`omp_channel_alloc` | 平台真实 API 对接为适配层（设计亦声明一期挂起队列） |
| REQ-MKT-005 | 渠道投放（首页位、专题、活动商品、库存份额） | ⚠️ | `ChannelAllocController`（渠道可售量分配 CRUD/sync） | **无首页位/专题/活动商品投放模型与接口**；仅有库存份额分配 |

---

## 3. 系统设计差异

### 3.1 数据模型

| 设计表 | 实际表 | 字段数 | 差异 |
|---|---|---|---|
| t_platform_sku_mapping | omp_platform_sku_mapping | 14 / 14 | 一致 |
| t_channel_alloc | omp_channel_alloc | 16 / 16 | 一致 |
| t_delivery_area | omp_delivery_area | 16 / 16 | 一致 |
| t_platform | omp_platform | 13 / 13 | 一致 |
| t_review | omp_review | 19 / 19 | 一致 |

### 3.2 接口差异

- 设计 M05 6 个核心接口 → 实际 30 个外部端点，覆盖目录、渠道分配、渠道同步、配送范围、平台、平台 SKU 映射、评价 7 类资源。
- 内部契约 5 个：可售量、渠道比例、下架、平台订单解析、发布可售；其中 `publishSellable` 同时被 MQ `order.paid` 消费触发，是 OMP 的核心集成点。
- 设计示例 `/channels/publish`、`/platform-orders:resolve` 与实际一致。

### 3.3 服务与规则

- 设计 2 个服务 → 实际 7 个 ServiceImpl（Catalog/ChannelAlloc/ChannelSync/DeliveryArea/Platform/PlatformMapping/Review）。
- 已实现规则：渠道可售量 = 可用量 × 渠道比例 - 安全余量（BR-10/18）；映射缺失禁止模糊匹配（BR-29）；配送围栏校验；平台订单接单/回传；评价与回复。
- 未实现规则：渠道投放内容位（首页/专题）；秒杀库存份额隔离（MKT-004 依赖）；平台真实 API 对接与自动拉单。

### 3.4 架构差异（模块级）

- **评价归属**：需求规格把「订单评价」放 REQ-ORDER-014（订单交易子系统），实际评价表与接口在 OMP（`omp_review`）。设计 4.2.5 明确 `t_review` 属 M05，故数据模型一致、需求归属与实现域不一致。
- **购物车缺位**：设计/需求都提到购物车，实际后端无购物车表，前端本地存储；跨门店拆单、7 天保留等规则无后端支撑。
- **MQ 消费方**：订阅 `order.paid` 刷新渠道可售量，消费幂等表 `t_trade_event_consume`，与设计「渠道同步三态」增强。
- **渠道投放与营销**：设计 REQ-MKT-005 要求首页位/专题/活动商品投放，实际只做库存份额分配，营销内容位完全缺失。

---

## 4. 差异分级与整改建议

| 编号 | 差异 | 级别 | 影响 | 建议 |
|---|---|---|---|---|
| OMP-D01 ✅ | 无后端购物车 | P1 | REQ-ORDER-001 购物车规则无落点，跨门店拆单无法校验 | 增加 `omp_cart`/`omp_cart_item` 与购物车接口（或明确前端本地为设计决策） |
| OMP-D02 ✅ | 渠道投放无内容位/专题 | P2 | REQ-MKT-005 仅库存份额 | 新增投放位模型（首页/专题/活动商品）与投放接口 |
| OMP-D03 ✅ | 平台真实对接为适配层 | P2 | 设计已声明一期挂起队列，属计划内 | 保留，补挂起队列与重试监控 |
| OMP-D04 ✅ | 评价归属 OMP vs 需求归 ORDER | P2 | 需求追溯矩阵失真 | 在需求文档中改挂 OMP 或迁移接口 |
---

## 实现状态（2026-12-25 补齐）

> 图例：✅ 已补齐（含简化/mock 实现）；❌ 按「架构改造直接抛弃」要求不实现。

### 本模块落地内容
- 新增 `omp_cart`、`omp_cart_item`、`omp_campaign_slot` 表与 `OmpExtController`：购物车增删改查、投放位 CRUD。
- 新增 `POST /platform-orders:mock-pull` 随机 mock 平台订单。

### 前端入口
- 统一入口：`/app/ext-tools`「扩展能力中心」（SYS/ART/PUR/STK/STORE/OMP/OMS/CRM/FIN 九个页签，覆盖本模块全部扩展接口，含查询与写操作表单）。

### 数据库与验证
- 新增表已执行落库（本机 MySQL `fci_retail`），建表语句已追加至 `docs/sql` 对应模块 DDL 与 `fci_retail_schema.sql`。
- 扩展测试数据见 `docs/sql/15_ext_mock_data.sql`。
- 外部依赖（支付渠道/电子发票/第三方平台/天气）均为随机 mock，不接真实外部系统。
