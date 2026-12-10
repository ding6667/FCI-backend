# fci-oms 备货交付与售后域 · 接口契约与协作说明

> 模块：fci-oms（备货交付与售后，指导书口径 ORDER）
> 端口：9600 ｜ 单库：`fci_retail` ｜ 服务名：`fci-oms`（Nacos 命名空间 fci-dev）
> 需求映射：REQ-ORDER-005~014 ｜ 错误码：OMS_001~012 ｜ 直连 Swagger：`http://localhost:9600/swagger-ui.html`
> 建表脚本：仓库根 `docs/sql/07_OMS_备货交付与售后.sql`（按原样使用，见 §4）

## 1. 模块能力概览

| 能力 | 接口前缀 | 说明 |
|---|---|---|
| 订单受理 | `/orders` | 创建（快照落库、BR-16 支付超时=+10min）、支付推进、取消、自提核销（UC-STORE-002）、状态日志 |
| 拣货复核 | `/pick-tasks` | 开始/提交（BR-19 复秤补差超 5% 转顾客确认、BR-29 缺货挂起）/顾客确认 |
| 配送签收 | `/deliveries` | 创建/派单/取货/送达（BR-21 超时分钟数→自动赔付建议、订单→已完成） |
| 售后工单 | `/after-sales` | 创建（BR-23 时限、BR-24 坏果占比核算、BR-25 快赔免凭证）、六态流转、定责 |
| 退款 | `/refunds` | 幂等键去重（BR-26）、订单支付状态/明细退量回写（BR-17）、退券扣积分（BR-22/31 TODO） |
| 赔付补偿 | `/compensations` | 标准应赔额核算（BR-21/24/25）、超标审批拦截（OMS_010）、发放状态机 |
| 内部接口 | `/inner/order/**`、`/inner/oms/**` | FIN 支付要素/支付回调、CRM 未完成订单数/RFM 统计、渠道端订单摘要 |

## 2. 我需要其他模块提供的接口（TODO 占位清单）

以下跨域数据当前以 **TODO 注释占位**（代码内搜索 `TODO(ART` / `TODO(STK` / `TODO(CRM` / `TODO(FIN` / `TODO(OMP` / `TODO(STORE` / `TODO(employee` / `TODO(PUR`），接口就绪后按本节 DTO 对接，建议走 `@FeignClient` 直连，参考 fci-oms-api 的 `RemoteOrderService` 写法。

### 2.1 ART 商品与定价域（本仓库 fci-art，端口 9500）
| 用途 | 需要的接口（建议形态） | DTO 关键参数 | 传递方式 |
|---|---|---|---|
| 下单/支付计价复核 | `GET /inner/art/price/calc?storeId=&skuId=&qty=&memberId=` → `PriceCalcResultVO` | storeId、skuId、qty、memberId；返回：unitPrice、originPrice、discountType、pricePlanId、sellable | Feign：`RemoteArtService.calcPrice(...)` |
| 缺货等价替换（BR-11） | `GET /inner/art/skus/{skuId}` → `SkuInfoVO`（扩展：sameGradeReplacements） | skuId、gradeRequired；返回：等价 SKU 列表 | Feign：`RemoteArtService.getSku(Long)` |
| 明细快照校验 | 同 `SkuInfoVO`（productName/skuCode/spec） | skuId | 同上 |

### 2.2 STK 库存域（队友负责）
| 用途 | 需要的接口（建议形态） | DTO 关键参数 | 传递方式 |
|---|---|---|---|
| 支付成功锁批次 | `POST /inner/stk/batches/lock`（散称行，回填 batch_id） | orderId、skuId、qty、storeId；返回：batchId | Feign：`RemoteStkBatchService`（fci-stk-api 已有契约，按需扩展） |
| 支付成功扣可售 | `POST /inner/stk/inventory/deduct` | skuId、storeId、qty、bizNo | 同上（fci-stk 已实现 `/contract/inventory/deduct`，内部化后复用） |
| 取消/退款释放 | `POST /inner/stk/inventory/release` | skuId、storeId、qty、bizNo | 同上 |
| 售后定责批次反查 | `GET /inner/stk/batches/{batchId}` → 批次摘要 | batchId；返回：supplierId、poId、receiptId | Feign：`RemoteStkBatchService` |

### 2.3 CRM 会员域（队友负责）
| 用途 | 需要的接口（建议形态） | DTO 关键参数 | 传递方式 |
|---|---|---|---|
| 下单验券 | `GET /inner/crm/coupons/verify` → 券面值/门槛 | memberCouponId、orderAmount | Feign：fci-crm 已有 `/inner/crm/coupons/verify` |
| 支付成功核销券 | `POST /inner/crm/coupons/confirm` | memberCouponId、orderNo | fci-crm 已有 `/inner/crm/coupons/confirm` |
| 取消/退款退券（BR-22） | `POST /inner/crm/coupons/rollback` | memberCouponId、reason | fci-crm 已有 `/inner/crm/coupons/rollback` |
| 积分发放/扣回（BR-31） | `POST /inner/crm/points/grant|deduct` | memberId、points、bizNo | fci-crm 已有 `/inner/crm/points`，按需扩展 grant/deduct |
| 快赔信用分快照（BR-25） | `GET /inner/crm/members/{memberId}/snapshot` → creditScore | memberId | fci-crm 已有 `/inner/crm/members/{id}/snapshot` |
| 赔付发券 | `POST /inner/crm/coupons/grant` | memberId、couponTemplateId、reason | 按需扩展 |

### 2.4 FIN 支付域（队友负责）
| 用途 | 需要的接口（建议形态） | DTO 关键参数 | 传递方式 |
|---|---|---|---|
| 创建支付 | `POST /inner/fin/payments` → payNo | orderId、amount、channel | Feign：fci-fin `RemoteOrderService` 反向契约 |
| 退款原路退回 | `POST /inner/fin/refunds` → platformRefundNo | payId、refundAmount、refundNo | fci-fin 已实现 `/inner/fin/payments/{payNo}`，按需扩展退款端点 |
| 订单支付要素查询 | 由 FIN 调 OMS：`GET /inner/order/pay-info`（§3.2） | — | FIN→OMS Feign |

### 2.5 OMP 运营域 / STORE 门店域 / PUR 采购域 / employee 员工域
| 用途 | 需要的接口（建议形态） | DTO 关键参数 | 传递方式 |
|---|---|---|---|
| 运力择优与派单（BR-20） | `GET /inner/omp/delivery/estimate?storeId=&distanceKm=` → 运力报价 | storeId、distanceKm；返回：platformId、price、eta | Feign：`RemoteOmpService`（待建） |
| 支付后发布可售 | `POST /inner/omp/sellable/publish` | skuId、storeId | Feign：待建 |
| 门店营业校验 | `GET /inner/store/stores/{storeId}/brief` | storeId；返回：status | fci-store 已有 `/inner/store/brief` |
| 批次/供应商定责 | `GET /inner/purchase/receipt/{receiptId}` → 验收摘要 | receiptId（经 STK batchId 反查） | fci-pur-api `RemotePurchaseService.getReceipt` |
| 超额赔付审批（OMS_010） | `POST /approvals/submit` → approvalId | bizType=COMPENSATION、amount、standardAmount | Feign：`RemoteApprovalService.submit(...)`，OMS 侧透传 `oms_compensation.approval_id` |
| 操作人身份 | 网关头 `X-User-Id`（已实现，OperatorContext.currentEmpId()） | — | HTTP Header，网关注入 |

## 3. 我能为其他模块提供的预留接口

### 3.1 Feign 契约（fci-oms-api，`RemoteOrderService`，url 占位 `${fci.oms.base-url:http://localhost:9600}`）
| 方法 | 说明 | 消费方 |
|---|---|---|
| `getOrderBrief(orderId)` → `OrderBriefVO` | 订单摘要（orderId/orderAmount/status），对应 `GET /inner/oms/order/{orderId}` | STORE 门店端、OMP |

### 3.2 REST 内部接口（`/inner/order/**`，需内部签名头）
| 端点 | 返回 | 说明 |
|---|---|---|
| `GET /inner/order/pay-info?orderId=` | `ApiResult<OrderPayInfoVO>` | 订单支付要素（orderId/orderNo/status/receivableAmount/storeId/memberId），FIN 支付前校验 |
| `POST /inner/order/paid?orderId=&payNo=&amount=` | `ApiResult<Void>` | 支付成功回调：金额校验（OMS_004）→CAS 0→待拣货/待自提→自动建拣货任务 |
| `GET /inner/order/members/{memberId}/unfinished-count` | `ApiResult<Long>` | 会员未完成订单数（0/1/2/3/4/5/8 状态），CRM 注销前校验 |
| `GET /inner/order/members/{memberId}/stat` | `ApiResult<MemberOrderStatVO>` | 近 90 天 RFM（recencyDays/frequency/monetary） |

> ⚠️ 兼容说明：FIN/CRM 既有 Feign 客户端声明 `name="fci-order"`（本模块注册名为 `fci-oms`），且 CRM 的两个方法存在「路径含 {memberId} 但仅 @RequestParam」的签名瑕疵。本模块已实现兼容兜底（同时支持 path 变量与 query 参数），但 **上游需在其自身模块内做两处一行修改**：① `name` 改为 `fci-oms`；② CRM 方法签名补 `@PathVariable("memberId") Long memberId`。按任务约定我未改动非本模块文件，此两行请对应队友自行调整。

### 3.3 业务 REST（POS/小程序/管理后台直连或经网关 `/api/oms/**`）
见直连 Swagger，全部接口带 `@Operation` 说明与示例。

## 4. 数据库定义调整（相对 docs/sql/07_OMS）

**无调整，按原 DDL 落地。** 原脚本未包含任何外键，JSON 列（spec_json_snap/shortage_json/evidence_json）在实体层以 String 映射；`oms_order.version` 映射为 JPA `@Version` 乐观锁（配合 `casPay` 原子推进）；`oms_order_status_log` 无 is_deleted，实体未映射软删字段。统一单库 `fci_retail`，建库与建表见 `infra/sql/fci_retail_schema.sql`。

## 5. 分表策略声明（当前不分表）

- 当前统一单库（`fci_retail`），表按 docs/sql 原样落地；
- 预留分表声明：`oms_order`/`oms_order_item`/`oms_order_status_log` 为最高频单据，若单表超 1000 万行，按 `create_time` 月份水平分表（`oms_order_yyyyMM` 等），以 `order_no`（含日期段）为全局路由键；`oms_refund_record` 按 `idempotent_key` 哈希 16 分表。现阶段不实现。
