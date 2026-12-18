# P0 交易主链路跨域接口 —— 可执行工单

> feature: p0-trade-mainline｜project root: `项目文件夹/fci-backend`
> 契约见 `design.md` §2.2（C-STK-INV@1 / C-FIN-PAY@1 / C-OMP-CHANNEL@1 / C-OMS-PAYBACK@1 / C-ART-PRICE@1 / C-CRM-COUPON@1 / C-MQ-TRADE@1 / C-OMS-ORCH@1）。
> 约束：内部 Feign 用方法级完整路径 + 各域 `XxxFeignInnerConfig`；Byte→Integer；时间用 `LocalDateTime`；实现阶段不编译。

## T1: fci-common 新增交易事件 DTO 与常量

- **Objective**: 在 `fci-common` 提供跨域共享的 `TradeEvent` 消息体与事件常量，供 MQ 生产/消费方复用。
- **Requirements**: R2,R3,R5
- **Write set**: `fci-common/src/main/java/com/fci/common/trade/TradeEvent.java`、`TradeEventLine.java`、`TradeEventType.java`
- **Provides**: C-MQ-TRADE@1（DTO 部分）
- **Consumes**: -
- **Blocked by**: none
- **Deliverable**: `com.fci.common.trade.TradeEvent`(eventId,orderNo,storeId,memberId,memberCouponCode,lines,payNo,amount,reason,occurredAt:LocalDateTime)、`TradeEventLine`(skuId,qty)、`TradeEventType`(ORDER_PAID="order.paid",ORDER_CANCELLED="order.cancelled") 三个类。

## T2: fci-stk 补齐库存锁定/扣减/释放对外契约

- **Objective**: 在 `fci-stk-api` 声明 lockBatch/deductInventory/releaseByOrder 契约（方法级完整路径对齐已存在的 `InnerStkController` 端点），必要时统一 DTO。
- **Requirements**: R1,R2,R3
- **Write set**: `fci-stk/fci-stk-api/**`（新增 `RemoteInventoryService` + `StkLockCmd/StkDeductCmd/StkReleaseCmd/LockResult` DTO）；`fci-stk/fci-stk-core/.../controller/InnerStkController.java`（如需入参适配新 DTO，保持路径 `/inner/stk/batches/lock`、`/inner/stk/inventory/deduct`、`/inner/stk/inventory/release`）
- **Provides**: C-STK-INV@1
- **Consumes**: -
- **Blocked by**: none
- **Deliverable**: `com.fci.stk.api.RemoteInventoryService`（3 方法，挂 `StkFeignInnerConfig`），对应 DTO；Inner 端点路径与签名与契约一致。

## T3: fci-fin 补齐支付发起/回调/退款对外契约与内部端点

- **Objective**: `fci-fin-api` 扩展 `RemoteFinService` 增加 createPayment/handleCallback/refund；`fci-fin-core` 的 `InnerFinController` 新增 `/inner/fin/payments`、`/inner/fin/payments/callback`、`/inner/fin/refunds` 三个内部端点委托现有 `PaymentService`。
- **Requirements**: R2
- **Write set**: `fci-fin/fci-fin-api/**`（RemoteFinService + `PayCallbackDTO/FinRefundCmd` 及必要 DTO）；`fci-fin/fci-fin-core/.../controller/InnerFinController.java`
- **Provides**: C-FIN-PAY@1
- **Consumes**: C-OMS-PAYBACK@1（回调成功后调用 OMS.notifyPaid；本轮该调用由 T7 落地，T3 仅暴露方法）
- **Blocked by**: none
- **Deliverable**: remote 3 方法声明 + InnerFinController 3 个新内部端点（委托 PaymentService.createPayment/handleCallback/refund）。

## T4: fci-omp 补齐平台映射/可售对外契约与内部端点

- **Objective**: `fci-omp-api` 增加 resolve/publishSellable；`fci-omp-core` 的 `InnerOmpController` 新增 `/inner/omp/resolve`、`/inner/omp/publish-sellable`。
- **Requirements**: R1,R2
- **Write set**: `fci-omp/fci-omp-api/**`（RemoteOmpService 扩展 + `PlatformResolveCmd` 等 DTO）；`fci-omp/fci-omp-core/.../controller/InnerOmpController.java`
- **Provides**: C-OMP-CHANNEL@1
- **Consumes**: -
- **Blocked by**: none
- **Deliverable**: resolve/publishSellable 契约方法 + 两个内部端点（委托 PlatformMappingService.resolve / ChannelSyncService.publishSellable）。

## T5: fci-oms-api 补齐支付要素/回执契约（供 FIN 反向调用）

- **Objective**: 扩展 `fci-oms-api` 的 `RemoteOrderService`，声明 `payInfo`、`notifyPaid`（路径对齐已存在的 `InnerOrderController` `/inner/order/pay-info`、`/inner/order/paid`）。
- **Requirements**: R2
- **Write set**: `fci-oms/fci-oms-api/src/main/java/com/fci/oms/api/RemoteOrderService.java`（+ 复用已有 `OrderPayInfoVO`）
- **Provides**: C-OMS-PAYBACK@1
- **Consumes**: -
- **Blocked by**: none
- **Deliverable**: `RemoteOrderService.payInfo(orderId)`、`notifyPaid(orderId,payNo,amount)` 两个方法与现有端点一一对应。

## T6: fci-oms-core 接入各域 Feign 并实现下单/支付/超时编排与补偿

- **Objective**: 在 `fci-oms-core` 引入对 ART/STK/CRM/FIN/OMP/STORE 的 Feign 调用并在 `OrderServiceImpl` 落地 create/notifyPaid/cancel/timeoutClose/calcReceivable，含幂等、逆序补偿、outbox 事件发布。
- **Requirements**: R1,R2,R3,R5
- **Write set**: `fci-oms/fci-oms-core/pom.xml`（依赖 art-api/crm-api/fin-api/omp-api/stk-api/store-api/employee-api）、`OmsApplication.java`（@EnableFeignClients 扩 basePackages）、`service/impl/OrderServiceImpl.java`、新增 `remote/**`（Feign 客户端封装）、新增 outbox 实体/mapper（写 t_trade_outbox）、`service/OrderService.java`（补 calcReceivable）
- **Provides**: C-OMS-ORCH@1
- **Consumes**: C-STK-INV@1,C-FIN-PAY@1,C-OMP-CHANNEL@1,C-ART-PRICE@1,C-CRM-COUPON@1,C-MQ-TRADE@1
- **Blocked by**: T1,T2,T3,T4（evidence：需 import common.TradeEvent 与各域 api 契约类型才能编译编排代码）
- **Deliverable**: `OrderServiceImpl` 的 create（门店校验→计价复核→锁批→验券→落单→建支付 + 逆序补偿 + idempotencyKey 幂等）、notifyPaid（CAS→发 order.paid）、cancel/timeoutClose（CAS→发 order.cancelled）、calcReceivable；outbox 写入与发送器。

## T7: fci-fin-core 支付回调驱动 OMS 推进

- **Objective**: `PaymentServiceImpl.handleCallback` 验签与幂等成功后，调用 `OMS.RemoteOrderService.notifyPaid` 推进订单。
- **Requirements**: R2
- **Write set**: `fci-fin/fci-fin-core/pom.xml`（依赖 oms-api）、`PaymentServiceImpl.java`、新增 `remote/RemoteOrderServiceClient` 挂 `OmsFeignInnerConfig`
- **Provides**: -
- **Consumes**: C-OMS-PAYBACK@1
- **Blocked by**: T5（evidence：需 oms-api 的 notifyPaid 声明与 FeignInnerConfig 才能编译调用）
- **Deliverable**: 回调成功后按 orderId/payNo/amount 调用 OMS.notifyPaid；失败记录差异不回滚支付成功。

## T8: fci-stk-core 订阅 order.paid/cancelled 异步扣减/释放

- **Objective**: `fci-stk-core` 增加 RabbitMQ 消费者：`order.paid`→deductInventory、`order.cancelled`→releaseByOrder；按 `event_id+consumer` 幂等。
- **Requirements**: R2,R3
- **Write set**: `fci-stk/fci-stk-core/pom.xml`（amqp）、`.../mq/OrderTradeListener.java`、Rabbit 队列/绑定配置、`application.yml`（spring.rabbitmq）、幂等表 mapper（t_trade_event_consume）
- **Provides**: -
- **Consumes**: C-MQ-TRADE@1,C-STK-INV@1（复用自身库存 service）
- **Blocked by**: T1（evidence：需 common.TradeEvent）
- **Deliverable**: 两个监听器调用 StockContract 的 deduct/release，幂等去重、失败重试/死信。

## T9: fci-crm-core 订阅 order.paid/cancelled 异步核券/积分/退券

- **Objective**: `fci-crm-core` 增加消费者：`order.paid`→confirmCouponUsage+addPoints、`order.cancelled`→rollbackCoupon；幂等。
- **Requirements**: R2,R3
- **Write set**: `fci-crm/fci-crm-core/pom.xml`（amqp）、`.../mq/OrderTradeListener.java`、Rabbit 配置、`application.yml`、幂等表 mapper
- **Provides**: -
- **Consumes**: C-MQ-TRADE@1
- **Blocked by**: T1
- **Deliverable**: 监听器调用 CouponService.confirm/rollback、MemberService.addPoints，幂等去重。

## T10: fci-omp-core 订阅 order.paid 刷新渠道可售

- **Objective**: `fci-omp-core` 增加消费者：`order.paid`→publishSellable；幂等。
- **Requirements**: R2
- **Write set**: `fci-omp/fci-omp-core/pom.xml`（amqp）、`.../mq/OrderTradeListener.java`、Rabbit 配置、`application.yml`、幂等表 mapper
- **Provides**: -
- **Consumes**: C-MQ-TRADE@1
- **Blocked by**: T1
- **Deliverable**: 监听器对订单涉及 sku/store 调用 ChannelSyncService.publishSellable，幂等去重。

## T11: 交易 MQ/幂等表 DDL 与 RabbitMQ 拓扑说明

- **Objective**: 提供 `t_trade_outbox`、`t_trade_event_consume` 建表脚本与 MQ 拓扑（exchange/queue/DLQ）说明。
- **Requirements**: R5
- **Write set**: `docs/sql/10_mq_trade.sql`（或 `infra/sql/`），`docs/develop/p0-trade-mq-topology.md`
- **Provides**: C-MQ-TRADE@1（DDL/拓扑部分）
- **Consumes**: -
- **Blocked by**: none
- **Deliverable**: 两表 DDL（单库 fci_retail、无物理外键、含唯一键 event_id/consumer 与 idempotency_key）与 exchange `fci.trade`、队列、DLQ 绑定说明。

## 依赖与并行说明
- 初始可并行（blocked_by=none）：**T1、T2、T3、T4、T5、T11**（6 个，覆盖 common + 4 个 provider + DDL）。
- 第二批（provider 就绪后）：T6（依赖 T1-T4）、T7（依赖 T5）、T8/T9/T10（依赖 T1）。
- 每个可写文件单一 owner，写集互不重叠；Phase E 统一编译校验（各 coder 只写不编译）。