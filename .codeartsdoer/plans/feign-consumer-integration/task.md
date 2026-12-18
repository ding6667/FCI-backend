# Feign 消费方接入 —— 执行工单（无人值守批次）

> project root: `项目文件夹/fci-backend`。目标：让所有已实现（Inner 端点就绪）的 Feign 契约方法在**消费方真正接入调用**，闭合"提供方↔消费方"。
> 约束：**本批不新增/不修改 provider 契约方法**（仅允许给 `fci-omp-api` 的 @FeignClient 补 `url` 默认值以便被 OMS 调用）；所有新增跨域调用必须**容错降级**（try-catch，失败记日志、不阻断主流程），延续既有 remote 调用风格；时间用 LocalDateTime；Byte 请求字段用 Integer。
> 验收：`mvn -DskipTests install` 全量编译通过；每个下方“接入项”在对应 core 有真实调用点。

## 计划总览（本会话所有待办）与本轮处理
- ✅ P0 交易主链（T1–T11）：已完成并推送。
- ✅ 本批（消费方接入）：T1–T5，下方。
- ⏭ 明确不在本批（需改契约/表结构/大功能重写，列入偏差清单）：T6 三缺口（oms_order.idempotency_key、CRM 按实例验券、StoreBrief 营业状态）、P1 五条链路（#4 拣货补差/#5 售后赔付/#6 日结/#7 调拨/#8 召回）、P2/P3 功能整改（定价4法/BI三法/线上目录等）。

## T1: fci-stk-core 接入 ART 与 FIN（容错降级）
- Write set: `fci-stk/fci-stk-core/pom.xml`、`.../StkApplication.java`、`service/contract/StockContractServiceImpl.java`、`service/contract/BatchLifecycleServiceImpl.java`、报损相关 service（recordWaste 所在）。
- 接入项：
  1. `lockBatch` 前调 `com.fci.art.api.RemoteArtService.getSku(skuId)` 校验 SKU 存在/在售（失败/缺失→抛 INV_002 或降级记录）。
  2. `BatchService.scanNearExpiry(storeId)` 用 `RemoteArtService.getNearExpiryDays(categoryId)` 取品类临期阈值（替代硬编码 3 天；拿不到回退 3 天）。
  3. `recordWaste` 用 `RemoteFinService.latestCost(skuId, storeId)` 补成本、`RemoteFinService.upsertBatchWaste(cmd)` 上报 BI（失败仅告警）。
- pom：加 `fci-art-api`、`fci-fin-api`(version=${project.version})；Application：`@EnableFeignClients(basePackages={"com.fci","com.fci.art.api","com.fci.fin.api"})`（若已 com.fci 则包含）。
- Deliverable: stk-core 注入并真实调用 RemoteArtService.getSku/getNearExpiryDays、RemoteFinService.latestCost/upsertBatchWaste。

## T2: fci-pur-core 接入 ART（容错降级）
- Write set: `fci-pur/fci-pur-core/pom.xml`、`.../PurApplication.java`、`service/impl/GoodsReceiptServiceImpl.java`、`service/impl/PurchaseOrderServiceImpl.java`。
- 接入项：`receiveGoods` 定级用 `RemoteArtService.listGradeStandards(categoryId)`；下单/收货校验 SKU 用 `RemoteArtService.getSku(skuId)`。失败降级。
- pom 加 `fci-art-api`；Application Enable 加 `com.fci.art.api`。
- Deliverable: pur-core 真实调用 RemoteArtService.listGradeStandards/getSku。

## T3: fci-oms-core 接入 CRM/FIN 与 OMP.resolve + 修正冗余依赖
- Write set: `fci-oms/fci-oms-core/pom.xml`、`.../OmsApplication.java`、`service/impl/OrderServiceImpl.java`、`remote/**`、`fci-omp/fci-omp-api/src/main/java/com/fci/omp/api/service/RemoteOmpService.java`(补 url 默认)。
- 接入项（create/cancel/notifyPaid 内，均容错）：
  1. `create`：`RemoteCrmService.snapshot(memberId)` 取等级折扣率参与计价复核；`RemoteFinService.creditLimitUsed?→creditUsed(channel)` 校验信用额度；`RemoteOmpService.resolve(cmd)` 平台来单映射（OMP 不在线则跳过）。
  2. `cancel/timeoutClose` 退款：`RemoteFinService.refund(cmd)`（有支付单时）。
  3. `get`/订单详情：`RemoteFinService.getPayment(orderNo)` 聚合支付信息。
- `fci-omp-api` RemoteOmpService @FeignClient 补 `url="${fci.omp.base-url:http://localhost:9400}"`；OMS Application Enable 加 `com.fci.omp.api`；pom 保留 omp-api（已加）。
- 冗余依赖：`fci-employee-api` 若确无调用则从 pom 移除（本次不引入 employee 调用）。
- Deliverable: oms create/cancel/get 真实调用 CRM.snapshot、FIN.creditUsed/refund/getPayment、OMP.resolve（容错）。

## T4: fci-store-core 接入 CRM 与 OMS（容错降级）
- Write set: `fci-store/fci-store-core/pom.xml`、`.../StoreApplication.java`、`service/impl/SettlementServiceImpl.java`、`service/impl/ShiftServiceImpl.java`（或收银识别处）。
- 接入项：
  1. 收银按会员手机识别：`RemoteCrmService.snapshotByPhone(phone)`（如收银/结算流程有会员入口；无则加一个识别方法并在结算前置）。
  2. 称重/结算取订单：`RemoteOrderService.getOrderBrief(orderId)`（recordWeighing 依据订单行校验）。
  - 失败降级（无会员/无订单则按散客/跳过）。
- pom 加 `fci-crm-api`、`fci-oms-api`；Application Enable 加 `com.fci.crm.api`、`com.fci.oms.api`。
- Deliverable: store-core 真实调用 RemoteCrmService.snapshotByPhone、RemoteOrderService.getOrderBrief。

## T5: fci-fin-core 接入 OMS.payInfo（容错降级）
- Write set: `fci-fin/fci-fin-core/src/main/java/com/fci/fin/service/impl/PaymentServiceImpl.java`、`.../remote/RemoteOrderServiceClient.java`。
- 接入项：`createPayment` 时调 `RemoteOrderService.payInfo(orderId)` 校验订单存在/金额一致（失败降级为仅本地校验）。
- OMS.payInfo 已在 RemoteOrderService（已 Enable oms.api）。
- Deliverable: PaymentServiceImpl.createPayment 真实调用 RemoteOrderService.payInfo。

## 并行与写集
T1–T5 写集互不重叠（分属 stk/pur/oms/store/fin 各自 core；仅 T3 兼改 omp-api 一处），可并行。完成后 Phase E 统一 `mvn -DskipTests install`，修编译错误后提交推送。