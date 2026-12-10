# fci-art 商品与定价域 · 接口契约与协作说明

> 模块：fci-art（商品与定价，指导书口径 ART）
> 端口：9500 ｜ 统一库：`fci_retail`（单库多域，表名按模块前缀命名，本域为 `art_*`，不再分库）｜ 服务名：`fci-art`（Nacos 命名空间 fci-dev）
> 需求映射：REQ-PROD-001~008 ｜ 错误码：ART_001~010 ｜ 直连 Swagger：`http://localhost:9500/swagger-ui.html`
> 建表脚本：仓库根 `docs/sql/fci_retail_schema.sql`（单库统一脚本，含 `02_ART` 全部表，见 §4）

## 1. 模块能力概览

| 能力 | 接口前缀 | 说明 |
|---|---|---|
| 品类管理 | `/categories` | 多级树（物化路径，≤4 级）、停用保护、临期阈值（near-expiry-days） |
| 品牌管理 | `/brands` | 档案 CRUD（供应商绑定 TODO(PUR)） |
| 商品 SPU 四态 | `/products` | 0草稿→1在库→2销售中→3已下架 状态机 |
| SKU 与条码 | `/skus` | 编码规则 FRUIT+品类码+商品ID+序号、BR-14 售价≥成本保护线、上下架 |
| 价格计划 | `/price-plans` | 4 类价（门店标价/会员价/活动价/临期折价）、优先级取价（BR-04/05/06/14）、`/calc` 一键询价 |
| 促销活动 | `/promotions` | 草稿→进行中→已终止 状态机 |
| 陈列位 | `/shelf-positions` | 绑定/解绑 SKU、停用保护 |
| 内部接口 | `/inner/art/**` | 供 OMS 计价、STK 临期阈值、PUR 定级标准消费 |

## 2. 我需要其他模块提供的接口（TODO 占位清单）

以下跨域数据当前以 **TODO 注释占位**（代码内搜索 `TODO(STK` / `TODO(CRM` / `TODO(PUR` / `TODO(employee`），接口就绪后按本节 DTO 对接，建议走 `@FeignClient` 直连，参考 fci-art-api 的 `RemoteArtService` 写法。

### 2.1 STK 库存域（队友负责）
| 用途 | 需要的接口（建议形态） | DTO 关键参数 | 传递方式 |
|---|---|---|---|
| 活动价/临期价取价时校验批次余量与效期 | `GET /inner/stk/batches/summary?skuId=&storeId=` → 批次余量摘要 | skuId、storeId；返回：可用量、最早到期日 | Feign：`RemoteStkBatchService`（fci-stk-api 已有契约，补充该方法） |
| 下架前校验无在途锁定 | `GET /inner/stk/sku/{skuId}/locked-qty` → Long | skuId；返回锁定数量 | 同上 |

### 2.2 CRM 会员域（队友负责）
| 用途 | 需要的接口（建议形态） | DTO 关键参数 | 传递方式 |
|---|---|---|---|
| 会员等级折扣叠加（BR-05 会员价） | `GET /inner/crm/members/{memberId}/snapshot` → 等级、折扣率 | memberId；返回：level、discountRate | Feign：`RemoteCrmService`（fci-crm 已有 `/inner/crm/members/{id}/snapshot`） |

### 2.3 PUR 采购域（队友负责）
| 用途 | 需要的接口（建议形态） | DTO 关键参数 | 传递方式 |
|---|---|---|---|
| 品牌供应商绑定校验 | `GET /inner/purchase/supplier/{supplierId}` → 供应商摘要 | supplierId；返回：supplierName、coopStatus | Feign：`RemotePurchaseService.getSupplier(Long)`（fci-pur-api 已有） |

### 2.4 employee 员工域（队友负责）
| 用途 | 需要的接口（建议形态） | DTO 关键参数 | 传递方式 |
|---|---|---|---|
| 促销活动超预算审批 | 复用审批中心：`POST /approvals/submit` → approvalId | bizType=PROMOTION、budgetAmount、applicantEmpId | Feign `RemoteApprovalService.submit(...)`；ART 侧透传保存 `art_promotion.approval_id` |
| 操作人身份 | 网关头 `X-User-Id`（已实现，OperatorContext.currentEmpId()） | — | HTTP Header，网关注入 |

## 3. 我能为其他模块提供的预留接口

### 3.1 Feign 契约（fci-art-api，`RemoteArtService`，url 占位 `${fci.art.base-url:http://localhost:9500}`）

返回体统一为 `ApiResult<T>` 响应壳（成功 `code="0"`），消费方取 `data`；未命中返回 `data=null`，不抛 4xx。

| 方法 | 说明 | 消费方 |
|---|---|---|
| `getSku(skuId)` → `ApiResult<SkuInfoVO>` | SKU 摘要（名称/单价/规格/状态/计量方式/保质期/温区） | STORE 门店端、OMP、PUR 采购明细校验 |
| `getNearExpiryDays(categoryId)` → `ApiResult<Integer>` | 品类临期阈值天数（BR-13） | STK 库存预警 |
| `listGradeStandards(categoryId)` → `ApiResult<List<GradeStandardVO>>` | 分级标准（等级/果径/糖度区间） | PUR 验收定级 |
| `calcPrice(skuId, storeId, qty, memberId)` → `ApiResult<PriceCalcResultVO>` | 按优先级取价（BR-04/05/06），含原价/优惠类型/价格计划 | OMS 订单计价复核、STORE POS 询价 |

### 3.2 REST 内部接口（`/inner/art/**`，需内部签名头）
`GET /inner/art/sku/{skuId}`（兼容别名 `/inner/art/skus/{skuId}`）、`GET /inner/art/categories/{categoryId}/near-expiry-days`、`GET /inner/art/grade-standards?categoryId=`、`GET /inner/art/price/calc?storeId=&skuId=&qty=&memberId=`。调用方须携带 `X-Inner-Service/Ts/Nonce/Sig`（fci-security 统一签名，secret=`fci.inner.secret`）。

### 3.3 业务 REST（管理后台/POS 直连或经网关 `/api/art/**`）
见直连 Swagger，全部接口带 `@Operation` 说明与示例。

## 4. 数据库定义调整（相对 docs/sql/02_ART）

**无调整，按原 DDL 落地。** 原脚本未包含任何外键，JSON 列（spec_json/rule_json/scope_json）在实体层以 String 映射、由应用层负责序列化，Hibernate `ddl-auto=none`。表结构原样并入统一建库脚本 `infra/sql/fci_retail_schema.sql`（`CREATE DATABASE IF NOT EXISTS fci_retail DEFAULT CHARACTER SET utf8mb4`），实体不再声明 `schema`，SQL 直接落在 `fci_retail`。

## 5. 分表策略声明（当前不分表）

- 取消分库：所有表统一落 `fci_retail`，表名采用模块前缀（本域 `art_*`），ART 表与其它域不重名；
- 预留分表声明：`art_sku`、`art_price_plan` 随 SKU 数增长较快，若单表超 1000 万行，按 `category_id` 哈希 16 分表（`art_sku_0~15`），以 `sku_code` 前缀品类码为路由键；`art_price_plan` 按 `sku_id` 哈希同数分表。现阶段不实现。
