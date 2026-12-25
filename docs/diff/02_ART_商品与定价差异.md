# ART 商品与定价 · 设计-实现差异报告

> 对照基线：《需求规格说明书》第 3 章 REQ-PROD-001~008、《系统设计说明书》4.2.1 / 5.1（M01）、《测试报告》M01 8 条用例、《可行性分析报告》MOD-01/03
> 代码基线：`fci-backend/fci-art`（fci-art-core / fci-art-api）
> 数据基线：`fci_retail` 中 `art_*` 12 张表（72 行测试数据）
> 生成日期：2026-12-25

---

## 1. 结论摘要

ART 是全链路商品唯一数据源，设计的 7 张表全部落地且字段数完全一致（113 字段），并扩展 5 张表（变更追溯、组合装 2、果切配方 2）补齐 REQ-PROD-007/008。8 条 REQ 中 6 条完整、2 条部分：**果品分级标准未独立建表/建维护接口**（仅由 SKU 聚合出只读 VO）、**改价审批链未打通**（PricePlan 中 3 处 TODO）。接口 55 个（设计 11 个，5 倍）。

| 指标 | 设计（M01） | 实际 |
|---|---|---|
| 表数 | 7 | 12（+5） |
| 字段数 | 113 | 164（设计表 113，新增表 51） |
| Controller | — | 12 个 / 55 个端点（50 外部 + 5 内部） |
| ServiceImpl | ProductService、PricingService 2 个 | 11 个 |
| REQ 完成度 | — | 6 ✅ / 2 ⚠️ |

---

## 2. 需求规格完成度

| 需求编号 | 需求名称 | 状态 | 实现证据 | 差距说明 |
|---|---|---|---|---|
| REQ-PROD-001 | 维护商品档案（名称/品类/产地/品牌/条码/计量/图文） | ✅ | `ProductController`（save/detail/page/on-stock/on-shelf/off-shelf）；`art_product` 18 字段含 `main_image_url`、`description`、`pinyin_code`、`food_cert_flag`；`art_sku` 22 字段含条码双唯一 | 图文仅单主图，无图册/详情图多图管理 |
| REQ-PROD-002 | 维护分类目录（多级、属性模板） | ✅ | `CategoryController`（save/tree/search/disable）；`art_category` parent_id 自关联、`near_expiry_days` 属性 | 分类属性模板未独立表，仅内嵌字段 |
| REQ-PROD-003 | 设定果品分级标准（果径/单果重/外观合格率/糖度区间与等级价格） | ⚠️ | `InnerArtController#listGradeStandards` 从 SKU 的 `default_grade`/规格聚合出 `GradeStandardVO` 只读列表 | **无分级标准表、无维护接口、无指标区间与价格档**；标准不可配置 |
| REQ-PROD-004 | 标定散称计量规则（计量单位/皮重/单果均重区间） | ✅ | `art_sku` 含计量类型、单位、皮重、均重区间；`SkuController` | 单果均重区间以 SKU 字段承载，无品类级默认值 |
| REQ-PROD-005 | 维护价格体系（进价/售价/会员价/渠道价、生效时间、审批留痕） | ⚠️ | `PricePlanController` + `PricingController`（calc/effective/near-expiry-discount/cost-protection/round）；`art_price_plan` 18 字段四类价格 | 改价审批为 TODO（`PricePlanServiceImpl:77-78`）；会员等级折扣实时折算 TODO（`:160`）；临期折价批次有效性 TODO；`approvalId` 仅存字段未真实提交审批 |
| REQ-PROD-006 | 商品上下架（按门店/渠道、下架原因、在途订单处理） | ✅ | `ProductController` on/off-shelf + `SkuController` on/off-shelf；`art_promotion` start/stop | 按门店/渠道维度的可售状态未独立表（仅商品/SKU 状态 + OMP 渠道分配） |
| REQ-PROD-007 | 维护加工品与组合装（果切配方、礼盒组合与拆价） | ✅ | `ProcessedGoodsController`（recipes CRUD/disable）+ `ComboController`（save/detail/page/split-price）；`art_recipe`/`art_recipe_item`/`art_combo`/`art_combo_item` | — |
| REQ-PROD-008 | 档案变更追溯（字段级前后值、审批链） | ✅ | `ChangeLogController`（/change-logs 查询）；`art_change_log` 14 字段 | 无审批链字段关联，仅字段级流水 |

---

## 3. 系统设计差异

### 3.1 数据模型

| 设计表 | 实际表 | 字段数 | 差异 |
|---|---|---|---|
| t_price_plan | art_price_plan | 18 / 18 | 一致 |
| t_product | art_product | 18 / 18 | 一致 |
| t_sku | art_sku | 22 / 22 | 一致 |
| t_brand | art_brand | 10 / 10 | 一致 |
| t_category | art_category | 13 / 13 | 一致 |
| t_promotion | art_promotion | 17 / 17 | 一致 |
| t_shelf_position | art_shelf_position | 15 / 15 | 一致 |
| — | art_change_log | — / 14 | 新增：字段级变更追溯 |
| — | art_combo / art_combo_item | — / 10 / 8 | 新增：礼盒组合与拆价 |
| — | art_recipe / art_recipe_item | — / 10 / 9 | 新增：果切加工配方与原料明细 |

### 3.2 接口差异

- 设计 M01 11 个核心接口 → 实际 50 个外部端点，覆盖品牌、分类、变更日志、组合装、价格方案、计价、加工品、促销、陈列位、商品、SKU 共 11 类资源。
- 设计示例 `/prices:calc`、`/skus/{id}:on-shelf` 与实际 `GET /prices/calc`、`POST /skus/{id}/on-shelf` 风格不同（`:` 与 `/` 混用），但功能等价。
- 内部契约 `InnerArtController` 5 个：取 SKU、分类临期阈值、分级标准、计价、可售 SKU 列表，供 OMS/PUR/STK 调用。

### 3.3 服务与规则

- 11 个 ServiceImpl：Product/Category/Brand/Sku/PricePlan/Pricing/Promotion/ProcessedGoods/Combo/ChangeLog/ShelfPosition。
- 计价规则已实现：四类价格取一、成本保护线、金额舍入、临期折价接口、会员价查询；**但价格优先级（BR-04）中「会员等级折扣实时折算」「券叠加」依赖 CRM，仍为 TODO**。
- 促销活动仅 `start/stop` 状态管理，无满减/折扣/秒杀的规则引擎（REQ-MKT-004 部分）。
- 商品与供应商/门店的唯一性/归属校验：品牌 `supplierId`、陈列位 `storeId` 为 TODO 注释，未真实远程校验。

### 3.4 架构差异（模块级）

- 设计 M01 只含商品与定价；实际把「促销活动」也放入 ART（`art_promotion`），而需求规格第 8 章把营销活动归 MKT（CRM+OMP），造成**促销配置跨域分裂**：ART 有活动主表，CRM 有券与触达，OMP 有渠道投放，三者无统一活动聚合。
- 设计「商品图片与详情管理」要求对象存储 + 渠道尺寸；实际只有 `main_image_url` 单字段，无上传/对象存储接口。
- 与下游的契约：`InnerArtController` 已提供 `calcPrice`、`sellable`，OMS 下单真实调用 ART 计价（`OrderServiceImpl:165`），符合设计「商品与价格以 ART 为唯一数据源」。

---

## 4. 差异分级与整改建议

| 编号 | 差异 | 级别 | 影响 | 建议 |
|---|---|---|---|---|
| ART-D01 ✅ | 果品分级标准无独立表/维护接口 | P1 | REQ-PROD-003 无法配置，验收定级缺少标准来源 | 新增 `art_grade_standard`（品类/指标区间/等级/价格档）与维护接口，PUR 验收引用 |
| ART-D02 ✅ | 改价审批链未打通（3 处 TODO） | P1 | REQ-PROD-005 审批留痕不完整，BR-14 成本保护仅接口查询 | 接 `fci-employee` `/approvals`，改价提交审批并回填 `approvalId` |
| ART-D03 ✅ | 会员等级折扣/券叠加未实现 | P1 | BR-04 价格优先级不完整 | 经 Feign 调 CRM 会员等级与券规则，接入 `PricingService` |
| ART-D04 ❌ | 促销活动配置分散 ART/CRM/OMP | P1 | 营销活动无单一事实源 | 明确活动主数据归属（建议 CRM 或独立营销域），ART 仅保留商品侧活动标记 |
| ART-D05 ✅ | 商品图册/详情管理缺失 | P2 | REQ-PROD-001 图文部分不完整 | 补 `art_product_image` 表与对象存储上传接口 |
| ART-D06 ✅ | 表 7→12、接口 11→50 | P2 | 文档滞后 | 反向更新模块接口文档与 DDL 说明 |
---

## 实现状态（2026-12-25 补齐）

> 图例：✅ 已补齐（含简化/mock 实现）；❌ 按「架构改造直接抛弃」要求不实现。

### 本模块落地内容
- 新增 `art_grade_standard`、`art_product_image` 表与 `ArtExtController`：分级标准 CRUD、商品图册 CRUD。
- `PricePlanServiceImpl` 改价超 20% 强制校验 `approvalId` 并调用员工域 `checkApproved`。
- 新增 `GET /prices/member-calc` 会员等级折扣计算（读取 `crm_member_level_config.discount_rate`）。
- ART-D04（促销配置分散重构）按架构改造要求放弃。

### 前端入口
- 统一入口：`/app/ext-tools`「扩展能力中心」（SYS/ART/PUR/STK/STORE/OMP/OMS/CRM/FIN 九个页签，覆盖本模块全部扩展接口，含查询与写操作表单）。

### 数据库与验证
- 新增表已执行落库（本机 MySQL `fci_retail`），建表语句已追加至 `docs/sql` 对应模块 DDL 与 `fci_retail_schema.sql`。
- 扩展测试数据见 `docs/sql/15_ext_mock_data.sql`。
- 外部依赖（支付渠道/电子发票/第三方平台/天气）均为随机 mock，不接真实外部系统。
