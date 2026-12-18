# FCI 后端「实验四接口契约」实现 Gap 清单

> **对照基准（金标准）**：`信息系统设计/实验/实验四产物/接口契约/`（`90_接口清单总表.md`、`91_错误码字典.md`、`92_REST接口一览.md`、`93_签名级契约.md` 及 14 个服务完整契约）＋`架构/模块划分与依赖矩阵.md`、`架构/子系统依赖与接口调用图.puml`。
> **代码基准**：`项目文件夹/fci-backend` 各模块现状（`-api`/`-core`）。
> **生成日期**：2026-12-18。**范围**：跨模块接口（22 服务 / 21 条业务依赖 / 8 条跨服务调用链）＋ 各模块内功能（107 个契约方法 / 82 个 REST 端点）。
> **状态图例**：✅已实现（方法体含真实读写/状态机/校验）｜⚠️部分实现（方法存在但关键规则缺失/简化）｜🕳️空壳TODO（方法存在但方法体为 TODO/固定值占位）｜❌缺失（无该方法或无对应端点，或跨模块调用未落地）。

> **命名口径差异（代码侧命名与契约不完全同名，按功能映射判定，非缺口）**：
> - `PricingService` → 代码为 `PricePlanService`（无独立 PricingService）；
> - `PurchaseService` → 代码拆为 `PurchaseOrderService` + `SupplierService` + `GoodsReceiptService`；
> - `FulfillmentService` → 代码未建类，职责散落为 `PickTaskService` + `DeliveryService`；
> - STK 三服务契约方法 → 实际落在 `service/contract/StockContractService*`、`BatchLifecycleService*`、`TransferWorkflowService*`（同名 `InventoryService`/`BatchService` 仅是 CRUD 台账）。

---

## 0. 执行摘要（结论先行）

**一句话结论**：这是一套「设计完整、实现大面积缺位」的系统。当前"每个模块对外 Feign 接口只有几个"，**不是解耦程度高，而是跨域集成没做完**——支撑域之间的"取主数据"调用已部分打通，但契约规划的**核心交易主链（下单→计价→锁库存→验券→支付→扣库存→发积分→发布可售→退款退券→审批留痕）整体停留在 `// TODO(XX域)` 注释，没有任何真实 RPC 调用**。

**关键量化（全部基于逐方法/逐端点实读代码核对）**：
- 契约规模：**22 个服务、约 107 个方法（母本标注 108）**、**82 个对外 REST**。
- 服务方法实现度：**✅ 27（25%）／⚠️ 61（57%）／🕳️ 2（2%）／❌ 17（16%）**。
- REST 端点实现度：**✅ 54（66%）／⚠️ 16（20%）／❌ 12（15%）**。
- **跨模块业务依赖（21 条）：仅 1 条真实落地（STK→PUR 批次追溯），其余 20 条缺失或仅 TODO 占位。**
- **SYS 底座依赖（8 条）：仅 1 条部分（STORE→SYS 取员工姓名），其余 7 条未落地（审批/鉴权未真正跨域调用）。**
- **8 条关键跨服务调用链：7 条完全断链（❌），1 条（库存调拨）本地状态机部分具备但审批/差异处置断链。**

**性质判断**：单域内部的状态机、CAS 乐观锁、幂等键等"本地正确性"设计其实到得比较齐（订单八态、券 0→1→2、审批幂等），说明团队具备做一致性的能力；缺的是**把跨域调用真正串起来这一层**。因此更准确的定性是"**设计识别了协作点、实现未落地**"，介于"高解耦"与"设计不到位"之间，落点在**集成完成度不足**。

> 各模块的逐方法、逐端点、逐调用点证据见下文 §3；跨模块接口的落地矩阵与断链清单见 §2。

---

## 1. 总览统计

| 模块组 | 契约服务（个） | 契约方法 | 方法 ✅ | 方法 ⚠️ | 方法 🕳️ | 方法 ❌ | REST | REST ✅ | REST ⚠️ | REST ❌ |
|---|---|---|---|---|---|---|---|---|---|---|
| ART + PUR | 3 | 16 | 2 | 9 | 0 | 5 | 16 | 8 | 4 | 4 |
| STK | 3 | 19 | 4 | 13 | 1 | 1 | 14 | 13 | 1 | 0 |
| OMS | 3 | 16 | 0 | 12 | 0 | 4 | 14 | 6 | 4 | 4 |
| STORE + OMP | 5 | 19 | 3 | 15 | 1 | 0 | 16 | 14 | 1 | 1 |
| CRM + FIN + SYS | 8 | 37 | 18 | 12 | 0 | 7 | 22 | 13 | 6 | 3 |
| **合计** | **22** | **107** | **27** | **61** | **2** | **17** | **82** | **54** | **16** | **12** |

**读法**：REST 端点"✅多"是因为各模块 REST 多数把"方法名对应到端点"，端点存在≠业务完整；真正决定业务能否闭环的是**服务方法是否含完整规则（⚠️占 57%）**与**跨模块调用是否落地（见 §2，几乎为零）**。

---

## 2. 跨模块接口 Gap（重点）

### 2.1 业务依赖边落地矩阵（契约 21 条 ＋ SYS 底座 8 条）

> 行＝调用方，列＝被依赖方；✔真实调用 / ⚠仅部分（取数但缺业务动作）/ ✘未落地（无 Feign 或无调用，仅 TODO 注释）/ ·无此依赖。

| 调用方＼被依赖 | ART | PUR | STK | STORE | OMP | OMS | CRM | FIN | SYS(审批/鉴权) |
|---|---|---|---|---|---|---|---|---|---|
| ART | · | · | · | · | · | · | · | · | ✘ |
| PUR | ✘ | · | ✔ | · | · | · | · | · | ✘ |
| STK | ✘ | ✔ | · | · | ✔* | · | · | · | ✘ |
| STORE | ✘ | · | ✘ | · | · | ✘ | ✘ | · | ⚠ |
| OMP | ✘ | · | ✘ | ⚠* | · | ✘ | ✘ | · | ✘ |
| OMS | ✘ | · | ✘ | · | ✘ | · | ✘ | ✘ | ✘ |
| CRM | ✘ | · | · | · | · | ✘ | · | · | ✘ |
| FIN | ✘ | ✘ | ✘ | ✘ | ✘ | ✘ | ✘ | · | ✘ |

> \*为"契约 21 条业务依赖之外"的实现额外耦合：STK→OMP（`calcSellable` 取渠道比例、`markStopSale` 调下架）为真实调用；OMP→STORE（取门店但 `checkGeometry` 结果未用）为 ⚠。它们恰好证明：**当前打通的都是"支撑性取数"，不是业务主链编排**。

**结论**：
- **契约 21 条业务依赖：仅 `STK→PUR`（批次追溯 `traceBatch`）1 条真实落地 ✔；其余 20 条全部 ✘。**
- **SYS 底座 8 条：仅 `STORE→SYS`（取员工姓名）⚠；其余 7 条 ✘（报损/调拨/改价/退款/日结等审批校验均未真正调用 `ApprovalService`）。**

### 2.2 实际已打通的跨域调用（并标注与契约方向的偏差）

| 已打通调用 | 方式 | 说明 |
|---|---|---|
| PUR→STK（验收入库） | 真实 Feign `RemoteStkBatchService.createBatch/stockIn` | 采购收货建批入库，唯一较完整的正向链路 |
| PUR→STORE（门店校验） | 真实 Feign `RemoteStoreService` | 下单/补货取门店 |
| STK→PUR（批次追溯） | 真实 Feign `RemotePurchaseService` | `traceBatch` 反查供应商/验收/采购单 |
| STK→OMP（可售比例/下架） | 真实 Feign `RemoteOmpService` | `calcSellable`、`markStopSale` |
| STK→STORE（调拨校验） | 真实 Feign `RemoteStoreService` | `applyTransfer` 校验门店 |
| STORE→SYS（取员工姓名） | 真实 Feign `RemoteEmployeeService.briefs` | 仅 `currentCashier` 用；排班资质校验未用 |
| OMP→STORE（配送取门店） | 真实 Feign `RemoteStoreService.delivery` | 取到门店但围栏/经纬度判定未使用（🕳️） |
| SYS(employee)→STORE（取门店名） | 真实 Feign `RemoteStoreService.brief/briefs` | **反向耦合**，与"SYS 只被依赖不调业务域"的设计口径不符 |

**偏差洞察**：真实打通的边，绝大多数方向是"下游去上游取主数据/基础信息"（取门店、取供应商、取渠道比例）；而契约真正要求的是"上游业务动作驱动下游状态变更"（OMS 下单驱动 STK 锁库、FIN 回调驱动 OMS 推进、各域敏感操作驱动 SYS 审批）。**后者基本为零。**

### 2.3 八条关键跨服务调用链落地情况

| # | 契约调用链（★＝需补偿回滚的点） | 落地情况 | 断点证据 |
|---|---|---|---|
| 1 | 线上下单：`resolve`(OMP)→`createOrder`→★`calcPrice`(ART)→★`lockBatch`(STK)→★`verifyCoupon`(CRM)→`createPayment`(FIN) | ❌完全断链 | OMS 无任何下游 Feign；`OrderServiceImpl#create` 仅本地落库，4 行 `// TODO(域)` 占位 |
| 2 | 支付成功：`handleCallback`(FIN)→`payOrder`(OMS)→`deductInventory`(STK)→`confirmCouponUsage`(CRM)→`addPoints`(CRM)→`publishSellable`(OMP) | ❌完全断链 | FIN `handleCallback` 不驱动 OMS；OMS `notifyPaid` 扣库/核券/积分/下发全 TODO |
| 3 | 支付超时：`closeTimeoutOrders`(OMS)→`releaseByOrder`(STK)→`rollbackCoupon`(CRM)→`publishSellable`(OMP) | ❌完全断链 | `timeoutClose` 仅本地改状态，无释放/退券/下发 |
| 4 | 拣货补差：`createPickTask`→`reweigh`→（超阈值）`manualReweigh`(STORE)→`refund`(FIN) | ❌完全断链 | 复秤本地部分实现；未调 STORE 称重/改重、未调 FIN 退款、未回写订单应收 |
| 5 | 售后赔付：`accept`→`assess`→（超标）`Approval`(SYS)→`refund`(FIN)/`issueCoupon`(CRM)→`deductPoints`(CRM)→`closeTicket` | ❌完全断链 | `assess` 缺失、`compensate.issue` 纯状态空壳、资金/券/积分全 TODO |
| 6 | 门店日结：`dailySettle`(STORE)→（\|Δ\|>5）`Approval`(SYS)→`creditLimitUsed`(FIN) | ❌断链 | `dailySettle` 以交接班金额近似，未取 OMS/PAY 流水、不平账不生成审批单 |
| 7 | 库存调拨：`applyTransfer`→`Approval`(SYS)→`ship`→`receive`→（差异）`handleDiff`→`recordWaste`(STK) | ⚠部分 | 本地状态机 apply/approve/ship/receive 具备；审批额度校验、`handleDiff` 处置全 TODO/空壳 |
| 8 | 批次召回：`traceBatch`(STK)→`listAffectedOrders`→`listTicketsByBatch`(OMS) | ⚠部分 | `traceBatch` 部分（缺销售/售后再去向）、`listAffectedOrders` 缺并集、`listTicketsByBatch` 缺失 |

**结论：8 条调用链 6 条完全断链（#1-6），2 条部分（#7、#8）。交易主链、逆向赔付链、日结链全部无法闭环。**

### 2.4 跨模块 Gap 断点类型归纳

1. **Feign 客户端缺失（根因）**：`fci-oms` 全模块无任何指向 ART/STK/CRM/FIN/OMP/SYS 的 `@FeignClient`；`fci-fin` 仅声明 `RemoteOrderService`+`RemoteApprovalService` 但从不调用；`fci-crm` 的 `remote/*` 同为未启用的 TODO 契约。
2. **pom 依赖缺失**：ART/PUR/STORE/OMP/FIN 等 core 模块未依赖被调域的 `-api`（如 STORE 无 `fci-art-api`/`fci-omp-api`、OMP 无 `fci-stk-api`、PUR 无 `fci-art-api`），即使想调也无类型可用。
3. **契约声明了消费方但消费方未接入**：`oms-api` 的 `RemoteOrderService` 注释"供 fci-store/omp 消费"，但 store/omp 的 pom 未依赖 `fci-oms-api`。
4. **审批链断裂（横切）**：`ApprovalService.checkApproved` 在所有业务域几乎零调用；报损、调拨、改价、手工改重、退款、日结不平账等 BR-07 敏感操作普遍只做"approvalId 非空"假校验或直接 TODO。

---

## 3. 各模块逐条明细

### 3.1 ART 商品与定价 ＋ PUR 进货与供应商

> ART：11 个契约方法（ProductService 6 ＋ PricingService 5）；PUR：5 个（PurchaseService）。ART 无独立 PricingService（实为 PricePlanService）；PUR 拆为 PurchaseOrderService/SupplierService/GoodsReceiptService。证据路径相对 `fci-backend/`。

#### ART 服务方法级对照

| 服务 | 契约方法 | 关键前后置/规则 | 代码现状与证据 | 状态 |
|---|---|---|---|---|
| ProductService | `saveProduct(ProductSaveCmd)` | 分类启用；编码唯一；写 t_product＋t_operation_log；BR-28/09 | `fci-art/.../service/impl/ProductServiceImpl.java save`：校验分类启用、编码唯一、状态合法落库；**未写 t_operation_log**、无 operatorEmpId。 | ⚠️ |
| ProductService | `getSku(Long skuId)` | SKU 存在，只读 | `SkuServiceImpl.getById` 返回 SkuVO。 | ✅ |
| ProductService | `listSellable(storeId,categoryId)` | 门店营业；仅 status=2 且 online 可售 | 无 `listSellable(storeId,categoryId)`；`SkuServiceImpl.listByProduct(productId)` 不按门店/分类、不返 PageResult。 | ❌ |
| ProductService | `onShelf(skuId,operatorEmpId)` | food_cert_flag=1；1→2；写日志；触发渠道同步；ART_004/005 | `ProductServiceImpl/SkuServiceImpl.onShelf`：仅状态机；**缺食安校验、日志、渠道同步、operatorEmpId**。 | ⚠️ |
| ProductService | `offShelf(skuId,reason,operatorEmpId)` | 2→3；额度审批；渠道下架；置空货位 | `offShelf(id,reason)`：仅状态校验；**reason 未落库、无审批、无日志、无渠道同步、无货位置空**。 | ⚠️ |
| ProductService | `checkCodeUnique(barcode,skuCode)` | 只读预检唯一 | 无独立方法；唯一性内联在 `SkuServiceImpl.save`。 | ❌ |
| PricingService | `calcPrice(PricingContext ctx)` | 取价优先级＋会员/临期/券互斥＋BR-01/02/14 | `PricePlanServiceImpl.calcPrice(skuId,storeId,qty,memberId)`：有基础取价链；**缺 PricingContext(weighType/netWeight/batchId/at)、会员折扣/临期/券互斥/成本保护/roundAmount 全 TODO**。 | ⚠️ |
| PricingService | `listEffectivePrice(skuId,storeId,at)` | 按 store+时点过滤，priority 升序 | 无该方法；`listBySku(skuId)` 不按 store/时点过滤、不排序。 | ⚠️ |
| PricingService | `applyNearExpiryDiscount(batchId,rate,approvalId)` | 批次∈{0,1}；审批通过；写折价＋联动批次状态 | 无该方法；`save` 仅能写 priceType=4，**无 rate 入口、无批次联动、无成本/审批校验**，TODO(STK/employee)。 | ❌ |
| PricingService | `checkCostProtection(skuId,price)` | 只读是否低于成本保护线 | 无独立方法；成本校验内联在 save。 | ❌ |
| PricingService | `roundAmount(raw,weighType)` | 全系统单点舍入 | 无该方法，亦无统一舍入出口。 | ❌ |
| PurchaseService | `suggestReplenish(storeId)` | 按安全库存算建议量＋整箱取整 | `PurchaseOrderServiceImpl.suggestReplenish`：真实调 `RemoteStkBatchService.listByStore`；**缺日均销量/季节因子、取整、返回 List<String> 非 VO**。 | ⚠️ |
| PurchaseService | `createPurchaseOrder(PoCreateCmd)` | 供应商合作且资质有效；超额度审批；写主单明细；status=2 | `PurchaseOrderServiceImpl.create`：校验供应商/资质/门店、落主单明细；**额度审批仅透传未拦截(PUR_002)、SKU 在售校验 TODO、幂等未实现、状态写 PO_DRAFT（应 status=2）**。 | ⚠️ |
| PurchaseService | `checkSupplier(supplierId,certTypes)` | 只读缺证/过期清单；BR-09 | `SupplierServiceImpl.checkQualification`：查证照判缺失/过期，返回 VO。 | ✅ |
| PurchaseService | `receiveGoods(ReceiptCmd)` | po∈{2,3}；索证通过；建批入库；回写到货；PUR_004/005/007 | `GoodsReceiptServiceImpl.receiveGoods`：索证、状态前置、拒收计算、调 `RemoteStkBatchService.createBatch/stockIn`、回写 PO；**缺 PUR_007 超量拦截、receipt_no 幂等、t_sku_cost 成本、定级/温区**。 | ⚠️ |
| PurchaseService | `closePurchaseOrder(poNo,reason)` | status∈{1,2,3}；无待验收；→5；PUR_006 | `PurchaseOrderServiceImpl.close`：校验无 pending 验收、置 CLOSED；**未校验当前 status 前置集合**。 | ⚠️ |

#### ART REST 端点对照（#1-11）

| # | 契约REST | 代码端点 | 状态 | 证据 |
|---|---|---|---|---|
| 1 | `POST /products` | `ProductController.save` | ✅ | 功能对应 |
| 2 | `PUT /products/{id}` | 无 PUT，仅 POST 复用 save | ⚠️ | 无 PUT 映射 |
| 3 | `GET /skus/{skuId}` | `SkuController.getById` | ✅ | |
| 4 | `GET /skus?storeId,categoryId,page` | `GET /skus?productId`(listByProduct) | ⚠️ | 参数/返回语义不符 |
| 5 | `POST /skus/{id}:on-shelf` | `POST /skus/{id}/on-shelf` | ✅ | 分隔符差异 |
| 6 | `POST /skus/{id}:off-shelf` | `POST /skus/{id}/off-shelf`（无 reason） | ⚠️ | 缺 reason |
| 7 | `GET /skus:check-code` | 无 | ❌ | |
| 8 | `GET /prices:calc` | `GET /price-plans/calc` | ✅ | |
| 9 | `GET /prices/effective` | 无 | ❌ | |
| 10 | `POST /prices/near-expiry-discount` | 无 | ❌ | |
| 11 | `GET /promotions:active` | 无（仅 `PromotionController.list(status)` 分页） | ❌ | |

#### PUR REST 端点对照（#12-16）

| # | 契约REST | 代码端点 | 状态 | 证据 |
|---|---|---|---|---|
| 12 | `GET /suppliers:replenish-suggest` | `GET /purchase-orders/replenish-suggestions`(List<String>) | ⚠️ | 路径与出参不符 |
| 13 | `POST /purchase-orders` | `PurchaseOrderController.create` | ✅ | |
| 14 | `GET /suppliers/{id}:qualification` | `GET /suppliers/{id}/qualification` | ✅ | |
| 15 | `POST /goods-receipts` | `POST /goods-receipts/receive` | ✅ | 出参为 VO |
| 16 | `POST /purchase-orders/{poNo}:close` | `POST /purchase-orders/{poNo}/close` | ✅ | |

#### ART/PUR 作为调用方的跨模块缺口

| 契约调用 | 应调→被调 | 现状 | 状态 | 证据 |
|---|---|---|---|---|
| 下架额度审批 | ART→`ApprovalService`/`hasPermission` | ART core 无任何 Feign 客户端 | ❌ | `ProductServiceImpl/SkuServiceImpl` 无 approval 调用 |
| 上下架渠道同步 | ART→`ChannelSyncService.publishSellable` | 无 | ❌ | |
| 计价取批次/改价审批 | `calcPrice`→`BatchService`；`applyNearExpiryDiscount`→`Approval` | 仅 TODO 注释 | ❌ | `PricePlanServiceImpl` L31/70/71/144 |
| PUR→ART 商品校验/分级 | →`RemoteArtService` | pom 未依赖 art-api，仅 TODO | ❌ | `fci-pur-core/pom.xml` 仅 stk-api/store-api |
| PUR 下单额度审批(SYS) | →`ApprovalService` | 仅注释，无 employee-api 依赖 | ❌ | `PurchaseOrderServiceImpl` L97-98 |
| PUR→STK 验收入库 | →`RemoteStkBatchService` | 真实 Feign | ✅ | `GoodsReceiptServiceImpl` L224/238 |
| PUR→STORE 门店校验 | →`RemoteStoreService` | 真实 Feign | ✅ | `PurchaseOrderServiceImpl` L100/230 |

**ART/PUR 小结**：方法 16 → ✅2/⚠️9/🕳️0/❌5；REST 16 → ✅8/⚠️4/❌4。核心缺口：①定价服务结构性缺失（无 roundAmount/checkCostProtection/applyNearExpiryDiscount/listEffectivePrice，会员/临期/券互斥全 TODO）；②可售目录与编码预检缺失；③上下架副作用（食安校验/日志/渠道同步）未落地；④对 ART/SYS/ChannelSync 全部零调用。

### 3.2 STK 储鲜与损耗管控

> 19 个契约方法（Inventory 8 ＋ Batch 6 ＋ Transfer 5）。实际实现在 `service/contract/` 的 `StockContractService*`/`BatchLifecycleService*`/`TransferWorkflowService*`；同名 `InventoryService`/`BatchService` 仅 CRUD。路径相对 `fci-stk-core/.../com/fci/stk`。

#### STK 服务方法级对照

| 服务 | 契约方法 | 代码现状与证据 | 状态 |
|---|---|---|---|
| Inventory | `lockInventory` | 跨批选批、写 lock(status=0,+10min)+log(type=3)；**未更新 t_inventory.frozen_qty、无幂等、无 version 乐观锁** | ⚠️ |
| Inventory | `deductInventory` | 扣 batch/inventory、log、lock→1；**按订单整体(非单SKU+qty)，无幂等（重调抛 INV_003）** | ⚠️ |
| Inventory | `releaseInventory` | **service 无单 SKU 释放方法**（仅整单 releaseByOrder） | ❌ |
| Inventory | `getInventory` | `InventoryServiceImpl.getBySkuAndStore` 返回四要素 | ✅ |
| Inventory | `lockBatch` | 按效期逐批锁、batch locked+/available-、缺口 INV_001；**未回填 order_item.batch_id、未联动汇总** | ✅（附带缺陷） |
| Inventory | `releaseByOrder` | 整单释放、batch/inventory/log 全做，返回行数 | ✅ |
| Inventory | `calcSellable` | `(shelf−frozen−safety)×remoteOmpService.channelRatio`，真实取 OMP | ✅ |
| Inventory | `recordWaste` | 校验 approvalId 非空（**审批 TODO**）、wasteQty≤available、写 waste、扣 batch/log；**未扣 t_inventory、无 t_sku_cost、无 operation_log** | ⚠️ |
| Batch | `listByExpiry` | 按 expireDate 取、过滤停售；**缺 needQty 截断、无同效期 FIFO 二级排序** | ⚠️ |
| Batch | `scanNearExpiry` | 按固定 3 天过滤；**品类阈值取 ART 为 TODO** | ⚠️ |
| Batch | `refreshRemainingDays` | 刷新 remaining/near_expiry；**未把过期批次置 status=3、无 operation_log** | ⚠️ |
| Batch | `traceBatch` | 本地批次＋`remotePurchaseService` 真实反查供应商/验收/采购单；**缺销售去向/售后/损耗** | ⚠️ |
| Batch | `listAffectedOrders` | 仅 `lockRepository.findByBatchId`；**缺 order_item.batch_id 并集** | ⚠️ |
| Batch | `markStopSale` | 状态校验、置 3、`remoteOmpService.offShelf`；**未先释放锁定、未解绑陈列位、无流水** | ⚠️ |
| Transfer | `applyTransfer` | 校验可调量/效期、写 order/item(status=1)；**approvalId=null 未生成审批单、无幂等** | ⚠️ |
| Transfer | `approve` | 状态校验、pass?2:7；**额度校验 TODO、未锁定批次、未回写驳回意见** | ⚠️ |
| Transfer | `ship` | 状态校验、扣 batch、log(type=6)、→3；**无行级 lines、未更新 inventory.shelf_qty/in_transit_qty** | ⚠️ |
| Transfer | `receive` | 状态校验、入账、log(type=5)、4/5 状态机、TRF_005；**无行级 lines、diffQty 恒 0、未更新 shelf_qty** | ⚠️ |
| Transfer | `handleDiff` | 仅校验 status=5 后**固定置 6**；报损/索赔/审批全 TODO | 🕳️ |

#### STK REST 端点对照（#17-30）

> 14/14 均有功能对应端点（代码路径前缀 `/api/v1` 由网关注入，`:action` 改为 `/action`）。唯 #21 报损默认走简化 `create`（无审批/未扣库存）判 ⚠️，其余 ✅。

| # | 契约REST | 代码端点 | 状态 |
|---|---|---|---|
| 17 | `GET /inventory` | `GET /inventories/detail` | ✅ |
| 18 | `POST /inventory/locks` | `POST /contract/inventory/lock` | ✅ |
| 19 | `POST /inventory/locks:release` | `POST /contract/inventory/release` | ✅ |
| 20 | `GET /inventory/sellable` | `GET /contract/inventory/sellable` | ✅ |
| 21 | `POST /waste-records` | `POST /waste-records`(简化 create) | ⚠️ |
| 22 | `GET /batches:by-expiry` | `GET /contract/batches` | ✅ |
| 23 | `GET /batches:near-expiry` | `GET /contract/batches/near-expiry` | ✅ |
| 24 | `GET /batches/{no}:trace` | `GET /contract/batches/{no}/trace` | ✅ |
| 25 | `POST /batches/{no}:stop-sale` | `POST /contract/batches/{no}/stop-sale` | ✅ |
| 26 | `POST /transfers` | `POST /contract/transfers` | ✅ |
| 27 | `POST /transfers/{no}:ship` | `POST /contract/transfers/{no}/ship` | ✅ |
| 28 | `POST /transfers/{no}:receive` | `POST /contract/transfers/{no}/receive` | ✅ |
| 29 | `POST /transfers/{no}:diff` | `POST /contract/transfers/{no}/diff`(空壳) | ✅ |
| 30 | `GET /stocktakes` | `GET /stocktakes` | ✅ |

#### STK 作为调用方的跨模块缺口

| 契约调用 | 应调→被调 | 现状 | 状态 |
|---|---|---|---|
| STK→ART | 临期阈值(品类)、锁/报损校验 SKU | 无 ART Feign，阈值写死 3 天 TODO | ❌ |
| STK→PUR | `traceBatch` 反查采购/验收/供应商 | 真实调用 `RemotePurchaseService` | ✅ |
| STK→SYS | 报损/调拨/差异审批校验额度 | 全部 TODO 占位，未注入审批 | ❌ |
| （附带）STK→OMP / STK→STORE | `channelRatio`/`offShelf`；调拨门店校验 | 真实调用 | ✅ |

**STK 小结**：方法 19 → ✅4/⚠️13/🕳️1/❌1；REST 14 → ✅13/⚠️1。核心缺口：①库存汇总联动（lock 未更新 frozen_qty、ship/receive 未更新 shelf/in_transit、recordWaste 未扣 inventory）；②幂等与 version 乐观锁缺失；③审批链断裂；④状态机不完整（过期不停售、停售不先释放、handleDiff 空壳）；⑤追溯缺销售/售后再去向。

### 3.3 OMS 备货交付与售后（交易主链路核心）

> 16 个契约方法（OrderService 6 ＋ FulfillmentService 5 ＋ AfterSaleService 5）。代码拆为 OrderService/PickTaskService/DeliveryService/AfterSaleService/CompensationService/RefundService；FulfillmentService 未建类。**首要结构性结论：`fci-oms` 全模块无任何指向 ART/STK/CRM/FIN/OMP/SYS 的 Feign 客户端，六条调用链全部停在 `// TODO(域)` 注释。**

#### OMS 服务方法级对照

| 服务 | 契约方法 | 代码现状与证据 | 状态 |
|---|---|---|---|
| Order | `createOrder` | `OrderServiceImpl#create`：仅按入参金额汇总落 t_order+item+日志；**未校验门店/SKU/验券/锁批、无 calcPrice/order_discount/Payment、无幂等(ORD_008)** | ⚠️ |
| Order | `payOrder` | `notifyPaid`：金额校验+casPay+生成拣货任务/自提码；**扣库存/核券/发积分/发布可售全 TODO**；签名非契约 `payOrder(orderNo,PayResultDTO)` | ⚠️ |
| Order | `cancelOrder` | `cancel`：仅待支付可取消、置 7；**释放库存/退券/退款/扣积分全 TODO、无 ORD_006** | ⚠️ |
| Order | `closeTimeoutOrders` | `timeoutClose`(60s)：仅本地改状态返回条数；**无释放/退券/下发、无分片 LIMIT、无 CAS 互斥** | ⚠️ |
| Order | `getOrder` | `getByOrderNo/#getById` 返回 OrderVO，仅聚合 order+item；**未聚合支付/配送/售后、无掩码、复用 OMS_001** | ⚠️ |
| Order | `calcReceivable` | 接口无此方法、无实现、无试算内核 | ❌ |
| Fulfillment | `createPickTask` | 无独立方法与端点；任务由 `notifyPaid` 私有 `createPickTask` 生成（pick_route 空、TODO 陈列位）、FUL_001 未校验 | ⚠️ |
| Fulfillment | `reweigh` | `PickTaskServiceImpl#submit`：算 `weightDiff×2×unitPrice` 仅改 item.payAmount；**未回写订单应收、无 order_discount、未调 STORE 称重、未实现"多退少不补"** | ⚠️ |
| Fulfillment | `replaceOnShortage` | 无方法；缺货仅置 shortage 挂起，TODO 推荐替换；无替换/关闭端点、无授权/重锁/重算 | ❌ |
| Fulfillment | `dispatch` | `DeliveryServiceImpl#create`+`#dispatch`：建单+派单两步；**无运力择优、无履约前置、无承诺时长、无 FUL_004** | ⚠️ |
| Fulfillment | `confirmSign` | `#arrive`：算 overtime+订单→6+拒收转售后；**超时仅写日志未生成赔付建议单、无 FUL_005** | ⚠️ |
| AfterSale | `accept` | `#create`：写 ticket+order→8；**deadline 只算不校验(AFT_001 未实现)、无信用分快照、无同单判重** | ⚠️ |
| AfterSale | `assess` | 无独立方法；`#handle` action=2 由操作员手工传 approvedAmount；**无占比核算/AFT_002/AFT_003/定责/快赔** | ❌ |
| AfterSale | `compensate` | `CompensationServiceImpl#create/#issue`：超标准抛 OMS_010 未走审批；`#issue` 退款/发券/送分**全空壳 TODO**、工单不推进 | ⚠️ |
| AfterSale | `closeTicket` | `#handle` action=3：置完结+写责任；**batch/supplier 未反查、无供应商评分、无订单 8→6 回退、无 AFT_005** | ⚠️ |
| AfterSale | `listTicketsByBatch` | 接口无此方法、无按 batchNo 查询、无端点 | ❌ |

#### OMS REST 端点对照（#47-60）

| # | 契约REST | 代码端点 | 状态 |
|---|---|---|---|
| 47 | `POST /orders` | `OrderController#create` | ✅ |
| 48 | `GET /orders/{orderNo}` | `OrderController#get` | ✅ |
| 49 | `POST /orders/{orderNo}:pay` | 无对外端点，改由 FIN 内部回调 `/inner/order/paid` | ❌ |
| 50 | `POST /orders/{orderNo}:cancel` | `POST /orders/{orderNo}/cancel` | ✅ |
| 51 | `POST /orders:calc-receivable` | 无 | ❌ |
| 52 | `POST /pick-tasks` | 无（任务内部自动生成） | ❌ |
| 53 | `POST /pick-tasks/{taskNo}:reweigh` | `POST /pick-tasks/{taskNo}/submit` | ✅ |
| 54 | `POST /pick-tasks/{taskNo}:replace` | 无 | ❌ |
| 55 | `POST /deliveries:dispatch` | `POST /deliveries`+`/deliveries/{no}/dispatch`(两步) | ⚠️ |
| 56 | `POST /deliveries/{no}:sign` | `POST /deliveries/{no}/arrive` | ✅ |
| 57 | `POST /after-sales` | `AfterSaleController#createTicket` | ✅ |
| 58 | `POST /after-sales/{id}:assess` | 通用 `/handle` action=2 代偿 | ⚠️ |
| 59 | `POST /after-sales/{id}:compensate` | `/compensations` + `/{compNo}/issue`(两步) | ⚠️ |
| 60 | `POST /after-sales/{id}:close` | 通用 `/handle` action=3 代偿 | ⚠️ |

#### OMS 作为调用方的跨模块缺口（19 个调用点，0 真实调用，全 ❌）

| 调用链步骤 | 应调→被调 | 代码现状 | 状态 |
|---|---|---|---|
| 下单·平台映射 | →`PlatformMappingService.resolve`(OMP) | create 开头仅 TODO 注释 | ❌ |
| 下单·计价 | →`PricingService.calcPrice`(ART) | TODO(ART)，金额取入参 | ❌ |
| 下单·锁库存 | →`InventoryService.lockBatch`(STK) | `// TODO(STK)` | ❌ |
| 下单·验券 | →`CouponService.verifyCoupon`(CRM) | `// TODO(CRM)` | ❌ |
| 下单·建支付单 | →`PaymentService.createPayment`(FIN) | 无 | ❌ |
| 支付·扣库存 | →`InventoryService.deductInventory`(STK) | `// TODO(STK)` | ❌ |
| 支付·核券+积分 | →`confirmCouponUsage`+`addPoints`(CRM) | `// TODO(CRM)` | ❌ |
| 支付·发布可售 | →`ChannelSyncService.publishSellable`(OMP) | `// TODO(OMP)` | ❌ |
| 超时·释放库存 | →`releaseByOrder`(STK) | 仅本地改状态 | ❌ |
| 超时·退券+发布 | →`rollbackCoupon`(CRM)+`publishSellable`(OMP) | 无 | ❌ |
| 取消·回收资源 | →release+rollback+`refund`(FIN)+`deductPoints`(CRM) | TODO(STK)/TODO(CRM)，无退款/扣分 | ❌ |
| 拣货·陈列位/替换 | →ART | TODO(ART) | ❌ |
| 拣货补差·称重/改重/退款 | →`recordWeighing`/`manualReweigh`(STORE)+`refund`(FIN) | 未调 | ❌ |
| 派单·运力/配送区 | →OMP 运力/配送区 | TODO(OMP) | ❌ |
| 签收·超时赔付建议单 | →`AfterSaleService` | 仅写 TODO 日志 | ❌ |
| 售后·信用分/定责反查 | →`MemberService`(CRM)、`BatchService`/PUR | TODO(CRM/STK/PUR) | ❌ |
| 赔付·资金/发券/送分 | →`refund`/`issueCoupon`/`addPoints`(FIN/CRM) | issue 全空壳 | ❌ |
| 超标·审批 | →`ApprovalService.submit/decide`(SYS) | TODO(employee) | ❌ |
| 退款·原路/退券/扣分 | →`refund`/`rollbackCoupon`/`deductPoints`(FIN/CRM) | TODO | ❌ |

**OMS 小结**：方法 16 → ✅0/⚠️12/🕳️0/❌4；REST 14 → ✅6/⚠️4/❌4；**跨模块 19 点 0 真实调用**。订单/拣货/配送/售后/退款的状态机与本地表写入相对完整（可复用骨架），但作为编排中枢的核心能力（计价/锁扣库存/验券积分/支付退款/映射可售/审批）整体缺失，**交易主链路无法闭环（下单不锁库会超卖、支付不扣库不发积分、超时不释放、赔付不真金白银）**。

### 3.4 STORE 门店运营与收银 ＋ OMP 线上商城

> STORE：13 个契约方法（Store 4 ＋ Shift 4 ＋ Settlement 5）；OMP：6 个（ChannelSync 3 ＋ PlatformMapping 3）。

#### STORE 服务方法级对照

| 服务 | 契约方法 | 代码现状与证据 | 状态 |
|---|---|---|---|
| Store | `getStore` | `StoreServiceImpl.getStore` 按 ID 查、status≠1 抛 STR_001 | ✅ |
| Store | `listOpenStores` | 全表过滤 status=1+haversine 截半径；**未按距离/配送能力排序、全表扫描** | ⚠️ |
| Store | `updateBusinessStatus` | 仅 setStatus+save；**未校验未完结订单、未联动 OMP 下架（无 omp-api 依赖）、未写日志、reason/operator 未用** | ⚠️ |
| Store | `checkLicenses` | 读 license 算过期/预警；**未查 t_food_safety_ledger（缺日判定缺失）** | ⚠️ |
| Shift | `schedule` | 校验收银台/查重/双表落库；**未校验员工在职与 cashier 角色** | ⚠️ |
| Shift | `handover` | 以"存在 status=0 交接单"近似"未日结"校验错位；写钱箱/差异/签收，仅单方 signTime | ⚠️ |
| Shift | `currentCashier` | 查排班+`remoteEmployeeService.briefs` 回填姓名 | ✅ |
| Shift | `changeShift` | 仅 setCashierEmpId+status=2；**approvalId/reason 未用、未加明细行、未生成审批单、无日志** | ⚠️ |
| Settlement | `recordWeighing` | 校验收皮重、写称重行；**未校验散称/单价(ART TODO)、未回写 order_item、金额 `net×2×unitPrice` 与 BR-01 不符** | ⚠️ |
| Settlement | `manualReweigh` | approvalId null 即抛 STR_003（未按阈值）、追加 weigh_source=4 行；**未调审批校验、未回写 order_item、无日志** | ⚠️ |
| Settlement | `dailySettle` | 前置交接 status=1、判定树真实、覆盖写幂等；**应收/实收仅交接班金额求和、counterId/cashier/orderCount/各渠道金额恒 0、未转对账池、未生成审批单** | ⚠️ |
| Settlement | `handleDiff` | reason 空抛 STR_005、写 diff_reason/checker；**未校验 diff_level 前置、无 sign_time、未生成审批单** | ⚠️ |
| Settlement | `offlineSettleAllowed` | 仅查门店存在，**关键判定 TODO、直接 return true** | 🕳️ |

#### STORE REST 端点对照（#31-40）

> #31-40 全部端点存在（✅）。服务层短板见上表。附：`/settlements:daily` 等把 storeId/bizDate 设默认值 `1`/`2026-12-01`（调试残留）。

| # | 契约REST | 代码端点 | 状态 |
|---|---|---|---|
| 31 | `GET /stores/{id}` | `StoreAdminController.detail` | ✅ |
| 32 | `GET /stores:nearby` | `StoreActionController.nearby` | ✅ |
| 33 | `POST /weighings` | `SettlementController.recordWeighing` | ✅ |
| 34 | `POST /weighings/{id}:manual-reweigh` | `SettlementController.manualReweigh` | ✅ |
| 35 | `POST /shifts:schedule` | `ShiftController.schedule` | ✅ |
| 36 | `POST /shifts:handover` | `ShiftController.handover` | ✅ |
| 37 | `GET /shifts:current-cashier` | `ShiftController.currentCashier` | ✅ |
| 38 | `POST /settlements:daily` | `SettlementController.dailySettle` | ✅ |
| 39 | `POST /settlements/{id}:handle-diff` | `SettlementController.handleDiff` | ✅ |
| 40 | `GET /settlements:offline-allowed` | `SettlementController.offlineSettleAllowed` | ✅ |

#### OMP 服务方法级对照

| 服务 | 契约方法 | 代码现状与证据 | 状态 |
|---|---|---|---|
| ChannelSync | `publishSellable` | 查分配行回写 sellable/状态/时间；**无外部平台下发、无版本幂等、失败不落 fail_reason/conservative_flag** | ⚠️ |
| ChannelSync | `onChannelLock` | 累加 locked_qty、超量 OMP_002；**未触发 STK 真实锁定（无 stk-api 依赖）** | ⚠️ |
| ChannelSync | `retryFailedSync` | 查 sync_status=2 重算、成功清标记；**未按 sync_time 升序** | ✅ |
| PlatformMapping | `mapSku` | 写映射行、唯一冲突转 COMMON_409；**本地 SKU 存在/online_flag 校验 TODO（仅 skuId<=0 假校验）** | ⚠️ |
| PlatformMapping | `resolve` | 精确命中、价差超限置挂起抛 OMP_005；**localPrice 恒 null（TODO ART），价差比的是上次同步价、未命中直接抛未落挂起** | ⚠️ |
| PlatformMapping | `patrolPriceDiff` | 仅查挂起行、localPrice/diffAmount 恒 null；**未覆盖全部映射、未算价差** | ⚠️ |

#### OMP REST 端点对照（#41-46）

| # | 契约REST | 代码端点 | 状态 |
|---|---|---|---|
| 41 | `GET /catalog` | 无（全仓库 grep 零命中） | ❌ |
| 42 | `POST /channels/publish` | `ChannelSyncController.publish` | ✅ |
| 43 | `POST /channels/locks` | `ChannelSyncController.lock` | ✅ |
| 44 | `POST /platform-sku-mappings` | `PlatformSkuMappingController.mapSku` | ✅ |
| 45 | `POST /platform-orders:resolve` | `PlatformSkuMappingController.resolve` | ✅ |
| 46 | `GET /delivery-areas:check` | `DeliveryAreaController.check` 仅 storeId+areaCode | ⚠️ |

#### STORE/OMP 作为调用方的跨模块缺口

| 契约调用 | 应调→被调 | 现状 | 状态 |
|---|---|---|---|
| 称重单价/散称 | STORE→ART `calcPrice`/`getSku` | 仅 TODO，单价取入参 | 🕳️ |
| 称重/改重回写订单行 | STORE→OMS `order_item.net_weight` | 未调用 | ❌ |
| 手工改重审批 | STORE→SYS `checkApproved("WEIGHT")` | 仅判 approvalId 非空 | 🕳️ |
| 日结支付流水 | STORE→FIN `sumReceived` | 以交接班金额近似 | 🕳️ |
| 日结不平账审批 | STORE→SYS `ApprovalService.submit` | 未调用 | ❌ |
| 离线券/价格有效期 | STORE→CRM `listUsable`+ART 价格 | 直接 return true | 🕳️ |
| 门店停业联动下架 | STORE→OMP `ChannelSync` | 无 omp-api 依赖 | ❌ |
| 排班员工资质 | STORE→SYS `hasPermission` | Feign 已注入但未用于校验 | ⚠️ |
| 交接班员工姓名 | STORE→SYS `briefs` | 真实调用 | ✅ |
| 渠道可售量基准 | OMP→STK `calcSellable` | 用 alloc−locked 自算，未调 STK | ⚠️ |
| 渠道成交触发锁定 | OMP→STK `lockBatch` | 仅改本地 locked_qty，真实库存不受控 | ❌ |
| 映射/巡检读本地 SKU/标价 | OMP→ART `getSku`/`listEffectivePrice` | localPrice 恒 null TODO | 🕳️ |
| 配送范围几何校验 | OMP→STORE `RemoteStoreService.delivery` | 真实调用但结果未使用 | 🕳️ |
| 评价转售后工单 | OMP→OMS `/inner/oms/ticket` | 未接入 | 🕳️ |

**STORE/OMP 小结**：方法 19 → ✅3/⚠️15/🕳️1/❌0；REST 16 → ✅14/⚠️1/❌1。核心缺口：①STORE 计价链断裂（`net×2×unitPrice` 疑似金额翻倍、改重不回写订单行）；②日结是交接班汇总近似品（分渠道金额/订单数恒 0、不生成审批）；③审批形同虚设（approvalId 仅判非空）；④门店停业不联动 OMP；⑤OMP 无真实外部/库存闭环（双渠道超卖防线不存在）、本地价格缺席、缺 `/catalog`。

### 3.5 CRM 会员经营与促销 ＋ FIN 账务与经营分析 ＋ SYS 员工管理

> CRM：16 个契约方法（Member 7 ＋ Coupon 5 ＋ Marketing 4）；FIN：13 个（Payment 5 ＋ Reconciliation 5 ＋ BiQuery 3）；SYS：8 个（Employee 4 ＋ Approval 4）。证据路径省略 `src/main/java/com/fci/`。

#### CRM/FIN/SYS 服务方法级对照

| 模块 | 服务.方法 | 代码现状与证据 | 状态 |
|---|---|---|---|
| CRM | Member.addPoints | `MemberServiceImpl#changePoints`：查重幂等、before/after 成对、余额 CAS、按成长值升级 | ✅ |
| CRM | Member.getMemberLevel | 无同名方法，仅 `#snapshot` 间接返回折扣率 | ⚠️ |
| CRM | Member.validateMember | 接口无此方法 | ❌ |
| CRM | Member.register | `#register` 手机号查重、M+后8位、默认等级 | ✅ |
| CRM | Member.deductPoints | 由 `#changePoints` 负向分支覆盖（不足抛 MBR_003） | ✅ |
| CRM | Member.cancelAccount | `#cancelMember` 校验积分/券、置 2、脱敏；**未完成订单校验 TODO** | ⚠️ |
| CRM | Member.getAsset | `#snapshot` 无 usableCoupons/pointsExpiring | ⚠️ |
| CRM | Coupon.verifyCoupon | `#verify` 过期/门槛/渠道/互斥校验、条件更新占用 | ✅ |
| CRM | Coupon.confirmCouponUsage | `#confirmUse` 幂等、used_num+1 | ✅ |
| CRM | Coupon.rollbackCoupon | `#rollback` 仅支持 USED（**不支持使用中 1**）、整单退靠入参布尔 | ⚠️ |
| CRM | Coupon.issueCoupon | `#issue` 限领/库存校验；**无任务级幂等、库存非原子** | ⚠️ |
| CRM | Coupon.listUsable | 无此方法（仅分页会员券） | ❌ |
| CRM | Marketing.buildCrowd | 无，仅 `#previewCrowd` 计数 | ❌ |
| CRM | Marketing.executeTask | `#startTask` 近似；**预算审批缺失、发券异常被吞** | ⚠️ |
| CRM | Marketing.recordReceipt | `#reportReceipt` 落时间、转化归因 | ✅ |
| CRM | Marketing.refreshTags | 无（仅手工 assignTags） | ❌ |
| FIN | Payment.createPayment | `#createPayment` 幂等写流水；**未校验订单状态/应收(TODO)、平台参数 demo** | ⚠️ |
| FIN | Payment.handleCallback | `#handleCallback` 幂等去重、金额核对；**验签 TODO、未驱动 OMS payOrder/积分** | ⚠️ |
| FIN | Payment.refund | `#refund` 幂等、可退余额、写流水；**未扣积分/退券、平台退款 TODO** | ⚠️ |
| FIN | Payment.getByOrder | `#getByOrder` 返回流水，无记录 PAY_006 | ✅ |
| FIN | Payment.sumReceived | `#sumReceived` 按 store/channel/时间 SUM | ✅ |
| FIN | Reconciliation.importPlatformBill | `#importPlatformBill` recon_no 行级去重 | ✅ |
| FIN | Reconciliation.matchOne | `#matchOne` 三要素匹配、容差、时间窗、回填 | ✅ |
| FIN | Reconciliation.autoMatch | `#autoMatch` 遍历 matchOne；**未补建系统单边、未超3日转人工** | ⚠️ |
| FIN | Reconciliation.markDiff | `#markDiff` 校验状态写处理人；**补账 TODO、diffType 直写状态** | ⚠️ |
| FIN | Reconciliation.creditLimitUsed | `#creditLimitUsed` 近 7 日未到账求和 | ✅ |
| FIN | BiQuery.queryMetric | 无 `queryMetric`（仅字典/聚合） | ❌ |
| FIN | BiQuery.drillDown | 无 drillDown | ❌ |
| FIN | BiQuery.refreshEtl | 无 refreshEtl（仅被动 upsert 宽表） | ❌ |
| SYS | Employee.login | `#login` Redis 失败计数/锁定、bcrypt、回写登录时间 | ✅ |
| SYS | Employee.hasPermission | `#hasPermission` 在职+角色权限+ADMIN 放行 | ✅ |
| SYS | Employee.disableOnLeave | `#disableOnLeave` 校验审批、置离职、软删角色、审计 | ✅ |
| SYS | Employee.setApprovalLimit | `#setApprovalLimit` 校验非负/自身额度、写审计 | ✅ |
| SYS | Approval.submit | `#submit` 幂等、withinLimit 自动通过、指派审批人 | ✅ |
| SYS | Approval.decide | `#decide` 校验意见/越权/额度、条件更新幂等 | ✅ |
| SYS | Approval.checkApproved | `#checkApproved` existsBy...=PASS | ✅ |
| SYS | Approval.listPending | 无专用方法，`#pageApprovals` 代偿 | ⚠️ |

#### CRM/FIN/SYS REST 端点对照（#61-82）

| # | 契约REST | 代码端点 | 状态 |
|---|---|---|---|
| 61 | `POST /members` | `MemberController#register` | ✅ |
| 62 | `GET /members/{id}:asset` | `GET /members/{id}/snapshot`(缺可用券/临期积分) | ⚠️ |
| 63 | `POST /members/{id}:cancel` | `POST /members/{id}/cancel`(缺未完成订单校验) | ⚠️ |
| 64 | `POST /coupons:verify` | `CouponController#verify` | ✅ |
| 65 | `POST /coupons:issue` | `POST /coupons/{id}/issue` | ✅ |
| 66 | `GET /coupons:usable` | 无 | ❌ |
| 67 | `GET /members/{id}/points` | `MemberController#points` | ✅ |
| 68 | `POST /outreach-tasks:execute` | `POST /outreach-tasks/{id}/start`(预算审批缺) | ⚠️ |
| 69 | `POST /payments` | `PaymentController#create` | ✅ |
| 70 | `POST /payments/callback/{channel}` | `POST /payments/callback`(缺 {channel} 路径变量) | ⚠️ |
| 71 | `POST /payments/{payNo}:refund` | `POST /payments/refund`(payNo 在 body) | ⚠️ |
| 72 | `POST /reconciliations:import` | `POST /reconciliations/import` | ✅ |
| 73 | `POST /reconciliations:auto-match` | `POST /reconciliations/auto-match` | ✅ |
| 74 | `GET /reconciliations:credit-limit` | `GET /reconciliations/credit-used` | ✅ |
| 75 | `GET /reports/metrics/{metricCode}` | 无按码取值端点 | ❌ |
| 76 | `GET /reports/metrics/{metricCode}:drill` | 无 | ❌ |
| 77 | `POST /invoices` | `InvoiceController#apply`(平台对接 TODO) | ⚠️ |
| 78 | `POST /auth/login` | fci-auth `AuthController#login` | ✅ |
| 79 | `GET /employees/{id}:permissions` | `AuthQueryController#permissions` | ✅ |
| 80 | `POST /approvals` | `ApprovalController#submit` | ✅ |
| 81 | `POST /approvals/{no}:decide` | `ApprovalController#decide` | ✅ |
| 82 | `GET /approvals:check` | `ApprovalController#check` | ✅ |

#### CRM/FIN/SYS 作为调用方的跨模块缺口

| 契约调用 | 应调→被调 | 现状 | 状态 |
|---|---|---|---|
| CRM 触达/积分/发券审批 | CRM→SYS `POST /approvals` | `RemoteApprovalService` 仅声明无调用，预算审批 TODO | ❌ |
| CRM 注销校验未完成订单 | CRM→OMS `/inner/order` | `RemoteOrderService` 仅声明，TODO 未调用 | ❌ |
| CRM 券依赖会员/定价/审批 | Coupon→Member/Pricing/SYS | 全本地判，未编排 | ⚠️ |
| FIN 支付发起/回调驱动订单 | FIN→OMS `payInfo/notifyPaid` | `RemoteOrderService` 仅声明，TODO 未调用 | ❌ |
| FIN 退款/回调同步积分退券 | FIN→CRM `addPoints/rollbackCoupon` | 无 Feign 声明，TODO | ❌ |
| FIN 调价审批 | FIN→SYS `POST /approvals` | `RemoteApprovalService` 仅声明未调用 | ❌ |
| FIN 对账补账 | Reconciliation→PaymentService | 同模块 TODO 未走补记 | ⚠️ |
| FIN→ART/PUR/STK/STORE/OMP | 契约列明依赖 | 未见任何 Feign 声明/调用 | ❌ |
| SYS→STORE（反向） | employee→`RemoteStoreService.brief` | 真实调用取门店名，与"SYS 只被依赖"口径不符 | ⚠️ |

**CRM/FIN/SYS 小结**：方法 37 → ✅18/⚠️12/🕳️0/❌7；REST 22 → ✅13/⚠️6/❌3。核心缺口：①CRM 促销域结构性缺失（listUsable/buildCrowd/refreshTags、validateMember/getMemberLevel）；②券状态机与发券幂等弱化；③FIN 跨模块编排基本为空（支付↔订单、退款↔券/积分全 TODO，BI queryMetric/drillDown/refreshEtl 全缺）；④对账补账与自动匹配不完整；⑤SYS 最完整（8 方法 7✅），但实际反向调用 store。

---

## 4. 模块内功能 Gap 汇总（按缺失性质分类）

### 4.1 结构性缺失（方法/服务/端点根本不存在，❌17 项）
- **ART/PUR**：`ProductService.listSellable/checkCodeUnique`、`PricingService.applyNearExpiryDiscount/checkCostProtection/roundAmount`；REST `/skus:check-code`、`/prices/effective`、`/prices/near-expiry-discount`、`/promotions:active`。
- **STK**：`InventoryService.releaseInventory`（仅整单释放）。
- **OMS**：`OrderService.calcReceivable`、`FulfillmentService.replaceOnShortage`、`AfterSaleService.assess/listTicketsByBatch`；REST `/orders/{no}:pay`（对外）、`/orders:calc-receivable`、`POST /pick-tasks`、`:replace`。
- **OMP**：REST `/catalog`。
- **CRM**：`MemberService.validateMember`、`CouponService.listUsable`、`MarketingService.buildCrowd/refreshTags`；REST `/coupons:usable`。
- **FIN**：`BiQueryService.queryMetric/drillDown/refreshEtl`；REST `/reports/metrics/{code}`、`:drill`。

### 4.2 半实现（方法存在但缺关键规则，⚠️61 项·共性短板）
- **幂等/乐观锁缺失**：库存 lock/deduct、调拨申请、券 issue、收货 receipt_no、下单 idempotencyKey、支付/退款部分。
- **状态机不完整**：过期批次不停售、停售不先释放锁定、handleDiff 空壳、售后工单不推进、订单 8→6 无回退。
- **审批链断裂（横切 BR-07）**：报损/调拨/改价/手工改重/退款/日结/触达预算，普遍仅"approvalId 非空"假校验或 TODO。
- **汇总联动缺失**：STK `t_inventory` 与批次对不上；STORE 日结不取 OMS/PAY 流水；称重/改重不回写订单行。
- **计价/金额规则**：`roundAmount` 单点缺失；STORE `net×2×unitPrice` 与 BR-01 不符；临期/会员/券互斥未实现。
- **幂等与外部对接**：支付回调验签、平台退款、电子发票平台均 TODO/demo。

### 4.3 命名与路径偏差（非业务缺口，但影响契约一致性）
- `PricingService→PricePlanService`、`PurchaseService→三服务`、`FulfillmentService→PickTask+Delivery`、STK 契约方法落 `service/contract/*`。
- REST 风格 `:action` → `/action`；`/payments/callback/{channel}`、`/payments/{payNo}:refund`、`:asset/:cancel`、`/deliveries:dispatch` 等与服务契约路径不同（功能大体对应）。
- 调试残留：`/stores:nearby`、`/settlements:daily` 把 `storeId/bizDate/radiusKm` 设为默认值（会静默落到样例门店/日期）。

---

## 5. 结论与整改优先级建议

**定性**：本项目当前是「各模块可独立运行、单域状态机与本地正确性较扎实、支撑域取数部分打通、但核心交易闭环与跨域编排整体缺失」的状态。**"对外 Feign 接口少"的根本原因不是解耦优秀，而是核心域之间的服务间协作没实现**。契约设计其实"想到了"（代码里 `// TODO(XX域)` 精确标注了每步该调谁），差在"没做出来"。

**整改优先级（按业务价值/风险）**：

- **P0｜交易主链路闭环（最高价值，风险最高）**：为 `fci-oms` 补齐对 ART(calcPrice)/STK(lockBatch、deductInventory、releaseByOrder)/CRM(verifyCoupon、confirmCouponUsage、addPoints、rollbackCoupon)/FIN(createPayment/回调→payOrder)/OMP(resolve、publishSellable)/SYS(approval) 的 Feign 客户端并串起 §2.3 的链 #1/#2/#3；补 `calcReceivable`、`idempotencyKey`、失败补偿。否则下单不锁库即超卖。
- **P1｜逆向与一致性（资金/库存正确性）**：售后 `assess`/`compensate` 真实资金/券/积分；退款原路退回+退券+扣积分；STK 库存汇总联动（frozen/shelf/in_transit）与 version 乐观锁；审批链（ApprovalService.checkApproved/submit）在各域真正接入。
- **P2｜主数据与查询完善**：ART 可售目录 `listSellable`、定价 `roundAmount/checkCostProtection/临期折价`；FIN BI `queryMetric/drillDown/refreshEtl`；OMP `/catalog`；CRM `listUsable/buildCrowd/refreshTags`；STORE 日结取 OMS/PAY 流水。
- **P3｜一致性收尾**：REST 路径与契约对齐（`/payments/callback/{channel}` 等）、清理调试默认值、补 DTO/VO 差异（如 ReplenishSuggestVO、MemberAssetVO）。

> 说明：本文档为"设计 vs 实现"的静态盘点，方法级结论均来自逐文件实读 service/impl、controller、Feign 接口与 pom 依赖；§1 统计为逐条计数（母本标注 108 个方法、本次覆盖约 107，差 1 属母本口径，不影响结论）。如需，可据此清单逐项拆工单。