# P0 交易主链路跨域接口 —— 设计

> feature: p0-trade-mainline｜代码根: `项目文件夹/fci-backend`
> 依据：`信息系统设计/实验/实验四产物/接口契约/`（`90_接口清单总表.md` §3 八条调用链、各服务契约）＋ 本项目 gap 清单。
> 目标：打通契约 §3 的链 #1（线上下单）、#2（支付成功）、#3（支付超时）三条主链，使"下单→计价→锁库存→验券→建支付→支付回调→扣库存/核券/积分/发布可售→超时释放"可闭环。
> 原则沿用契约约定：**事务只在 ServiceImpl；跨服务采用"本地事务 + 补偿"，禁止分布式事务**；同步强一致动作走 Feign，可异步副作用与超时补偿走 RabbitMQ（可靠事件 + 消费者幂等）。

# 1. Requirements

## 1.1 Requirement Areas

### R1: 线上下单编排（同步强一致）
- When 客户/收银发起下单（`POST /orders`），the OrderService shall 依次：校验门店营业(STORE.brief)、按 ART.calcPrice 复核行金额、按效期 `STK.lockBatch` 锁批/预占、`CRM.verifyCoupon` 验券(0→1)、落单(status=0)并写 `t_order_discount`、`FIN.createPayment` 建支付单。
- If 任一前置校验或锁定失败, the OrderService shall 按逆序补偿已完成的副作用（已验的券 `rollbackCoupon`、已锁的库存 `releaseByOrder`）并抛对应错误码（ORD_001/002/003/ART_007/MKT_xxx/INV_001）。
- The system shall 以 `idempotencyKey`（请求头 Idempotency-Key）对下单幂等：重复请求返回首次订单号（ORD_008）。

### R2: 支付成功驱动订单推进
- When 支付通道路由 `FIN.handleCallback` 成功（验签通过、幂等未处理过），the PaymentService shall 更新 `t_payment` 成功并调用 `OMS.payOrder(orderNo, PayResultDTO)`（经 `OMS.RemoteOrderService.notifyPaid`）。
- When 订单收到支付成功, the OrderService shall status 0→1，并发布 `order.paid` 事件；消费方异步执行 `STK.deductInventory`（扣锁定库存）、`CRM.confirmCouponUsage`（券 1→2）、`CRM.addPoints`（发积分）、`OMP.publishSellable`（刷新可售），各消费者以 `orderNo` 幂等。

### R3: 支付超时 / 取消资源回收
- While 待支付订单超过 `expire_pay_time`, the OrderService（`closeTimeoutOrders` 定时任务）shall 关单(status→7) 并发布 `order.cancelled` 事件；消费方异步执行 `STK.releaseByOrder`、`CRM.rollbackCoupon`，均按 `orderNo` 幂等。
- When 用户主动取消待支付订单, the OrderService shall 同步校验状态后置 7 并发布 `order.cancelled` 事件（链路同 R3）。

### R4: provider 对外契约补齐
- The system shall 为 OMS 所需的跨域能力，在对应 `-api` 模块声明 Feign 契约方法，并确保 `-core` 的 Inner 控制器提供同路径端点（已存在者复用，缺失者新增）。
- The system shall 保持既有网关/内部签名机制：`@FeignClient` 声明 `name` + 方法级完整路径；内部调用挂载各域 `XxxFeignInnerConfig`（`InnerSignature`，serviceId 为该域）；不转发用户上下文头。

### R5: 可观测与幂等
- The system shall 对每个跨域写操作声明幂等策略（唯一键/条件更新/幂等表），并记录 `t_operation_log` 审计（下单、支付、扣库存、退券）。

## 1.2 范围内 / 范围外
- 范围内：链 #1/#2/#3、R2 的异步副作用、R3 超时/取消释放、provider 补契约、RabbitMQ 事件基础设施、OMS 编排与补偿、幂等。
- 范围外：链 #4 拣货补差、#5 售后赔付、#6 日结、#7 调拨、#8 召回（列入后续 P1 批次）；前端改造；分布式事务（禁止）。

# 2. Technical design（摘要）

## 2.1 架构与实现边界
- **同步强一致（Feign）**：下单前的门店校验、计价复核、锁库存、验券、建支付，必须即时结果，走 Feign 同步调用；失败按逆序补偿。
- **异步副作用与补偿（RabbitMQ）**：`order.paid`、`order.cancelled` 两类交易事件由 OMS 在本地事务提交后发布；STK/CRM/OMP 订阅，各自执行副作用（扣库存、核券、积分、发布可售、释放、退券），消费者按 `eventId=orderNo:eventType` 幂等；失败重试（有限次）后进死信并告警，不阻塞主流程。
- **事务边界**：每个 Service 方法一个本地事务；跨服务不共享事务；下单以 OMS 本地事务为准，其内先完成远程"锁/验"再落单，落单失败逆序远程补偿。
- **RabbitMQ 拓扑**：topic exchange `fci.trade`；routing key `order.paid`、`order.cancelled`；每消费域一个队列（`q.stk.order-paid`、`q.crm.order-paid`、`q.omp.order-paid`、`q.stk.order-cancelled`、`q.crm.order-cancelled`），死信队列 `dlq.fci.trade`。
- **幂等**：下单 `t_order.idempotency_key` 唯一；支付回调 `t_payment.callback_key` 唯一；事件消费 `t_trade_event_consume(event_id+consumer)` 唯一表去重；库存/券已有条件更新与状态机（复用）。
- **配置**：各服务 `spring.rabbitmq` 连本机 `localhost:5672`（admin/admin123，可环境变量覆盖）。

## 2.2 接口契约（冻结前须全部 READY）

### C-STK-INV@1: STK 库存锁定/扣减/释放契约
- Provider: `fci-stk-api`（`RemoteStkBatchService` 扩展或新增 `RemoteInventoryService`）；Consumers: `fci-oms-core`。Requirements: R1,R2,R3。
- Surface：
  - `@FeignClient(contextId="remoteStkInventory", name="fci-stk", url="${fci.stk.base-url:http://localhost:9500}", configuration=StkFeignInnerConfig.class)`
  - `ApiResult<List<LockResult>> lockBatch(@RequestBody StkLockCmd cmd)` → `POST /inner/stk/batches/lock`（已存在端点，补声明；cmd 含 skuId, storeId, qty, orderNo）
  - `ApiResult<Void> deductInventory(@RequestBody StkDeductCmd cmd)` → `POST /inner/stk/inventory/deduct`（cmd 含 skuId, qty, orderNo）
  - `ApiResult<Integer> releaseByOrder(@RequestBody StkReleaseCmd cmd)` → `POST /inner/stk/inventory/release`（cmd 含 orderNo, reason）
- Ownership：provider 写 `fci-stk/fci-stk-api/**`（接口+DTO）；consumer 写 `fci-oms/fci-oms-core/**`（仅调用）。
- Failure：库存不足 INV_001/INV_005；SKU 不存在 INV_002；重复释放 INV_004。DTO 字段与服务端现有 `LockResult`/`Map` 结果对齐（如不一致由 provider 规范化）。
- Status: READY。

### C-FIN-PAY@1: FIN 支付发起/回调/退款契约
- Provider: `fci-fin-api`（`RemoteFinService` 扩展）＋ `fci-fin-core`（InnerFinController 新增内部端点）；Consumers: `fci-oms-core`（createPayment）、支付通道（callback 入站）、AfterSale（refund，本期仅声明）。
- Surface：
  - `ApiResult<PaymentVO> createPayment(@RequestBody PayCreateCmd cmd)` → `POST /inner/fin/payments`（**新增内部端点**，委托 `PaymentService.createPayment`；cmd 含 orderNo, channel, amount, memberId）
  - `ApiResult<Boolean> handleCallback(@RequestBody PayCallbackDTO dto)` → `POST /inner/fin/payments/callback`（**新增内部端点**，委托 `PaymentService.handleCallback`）
  - `ApiResult<String> refund(@RequestBody FinRefundCmd cmd)` → `POST /inner/fin/refunds`（**新增内部端点**，委托 `PaymentService.refund`；cmd 含 payNo, amount, idempotentKey）
- Ownership：provider 写 `fci-fin/fci-fin-api/**`、`fci-fin/fci-fin-core/.../controller/InnerFinController.java`；consumer 写 `fci-oms/fci-oms-core/**`。
- Failure：PAY_001 金额不符；PAY_002 重复回调幂等成功；PAY_003 验签失败；PAY_004 可退不足。回调成功后由 FIN 调 `OMS.notifyPaid`（见 C-OMS-PAYBACK@1）。
- Status: READY。

### C-OMP-CHANNEL@1: OMP 平台映射/可售契约
- Provider: `fci-omp-api`（扩展）＋ `fci-omp-core`（InnerOmpController 新增端点）；Consumers: `fci-oms-core`。
- Surface：
  - `ApiResult<MappingResult> resolve(@RequestBody PlatformResolveCmd cmd)` → `POST /inner/omp/resolve`（**新增内部端点**，委托 PlatformMappingService.resolve）
  - `ApiResult<Void> publishSellable(@RequestParam Long skuId, @RequestParam Long storeId)` → `POST /inner/omp/publish-sellable`（**新增内部端点**，委托 ChannelSyncService.publishSellable）
- Ownership：provider 写 `fci-omp/fci-omp-api/**`、`fci-omp/fci-omp-core/.../controller/InnerOmpController.java`；consumer 写 `fci-oms/fci-oms-core/**`（resolve 同步；publishSellable 经 MQ 事件由 omp 消费者调用或 OMS 直接调）。
- Failure：OMP_004 映射缺失；OMP_005 价差超限；OMP_001 同步失败。
- Status: READY。

### C-OMS-PAYBACK@1: OMS 支付要素/回执契约（FIN→OMS 反向）
- Provider: `fci-oms-api`（`RemoteOrderService` 扩展）＋ 端点已存在于 `InnerOrderController`；Consumers: `fci-fin-core`。
- Surface：
  - `ApiResult<OrderPayInfoVO> payInfo(@RequestParam Long orderId)` → `GET /inner/order/pay-info`（已存在，补 api 声明）
  - `ApiResult<Void> notifyPaid(@RequestParam Long orderId, @RequestParam String payNo, @RequestParam BigDecimal amount)` → `POST /inner/order/paid`（已存在，补 api 声明）
- Ownership：provider 写 `fci-oms/fci-oms-api/**`；consumer 写 `fci-fin/fci-fin-core/**`（PaymentServiceImpl.handleCallback 成功后调用）。
- Failure：ORD_004 金额不符；ORD_005 状态不允许；幂等：同订单重复回调 CAS 挡。
- Status: READY。

### C-ART-PRICE@1 / C-CRM-COUPON@1: 复用既有 provider（仅消费声明）
- ART：`RemoteArtService.calcPrice`（已存在 `/inner/art/price/calc`）；CRM：`RemoteCrmService.verifyCoupon/confirmCouponUsage/rollbackCoupon/addPoints`（已存在）。消费者 `fci-oms-core` 仅需在 pom 依赖 `fci-art-api`/`fci-crm-api` 并注入调用，provider 不改。Status: READY。

### C-MQ-TRADE@1: 交易事件契约（RabbitMQ）
- Exchange `fci.trade`（topic，durable）。routing key：
  - `order.paid` payload `TradeEvent{eventId:orderNo+":PAID", orderNo, storeId, memberId, memberCouponCode?, lines:[{skuId,qty}], payNo, amount, occurredAt(LocalDateTime)}`
  - `order.cancelled` payload `TradeEvent{eventId:orderNo+":CANCELLED", orderNo, storeId, memberId, memberCouponCode?, lines:[...], reason, occurredAt}`
- 生产者：`fci-oms-core`（本地事务提交后发送，失败落 `t_trade_outbox` 由定时补偿重发）。
- 消费者：`fci-stk-core`（q.stk.*：deduct/release）、`fci-crm-core`（q.crm.*：confirm/rollback/addPoints）、`fci-omp-core`（q.omp.order-paid：publishSellable）。各自 `t_trade_event_consume(event_id,consumer)` 唯一去重；失败重试 3 次后进 `dlq.fci.trade`。
- Ownership：生产者 `fci-oms-core`；消费者各域 core；共享 DTO `TradeEvent` 置于 `fci-common`（单一所有权：`fci-common`）。
- Status: READY。

### C-OMS-ORCH@1: OMS 编排契约
- Provider/Consumers: `fci-oms-core` 内部（OrderServiceImpl）。
- 语义：`create` 顺序=STORE.brief 校验→逐行 ART.calcPrice 复核→STK.lockBatch→CRM.verifyCoupon→落单+写 discount+写 outbox→FIN.createPayment；每一步记录已完成动作栈，异常时逆序补偿（rollbackCoupon→releaseByOrder）。`notifyPaid`：CAS 0→1→写 outbox(order.paid) 事务提交后发送。`cancel`/`timeoutClose`：CAS→7→写 outbox(order.cancelled)。
- 幂等：`t_order.idempotency_key` 唯一；补偿自身幂等（release/rollback 重复安全）。
- Status: READY。

## 2.3 服务交互矩阵

| Caller | Callee | Method | 事务边界 | 锁顺序 | 幂等 |
|---|---|---|---|---|---|
| oms.OrderServiceImpl.create | store | RemoteStoreService.brief | oms 本地事务外只读 | 无 | 只读 |
| oms.create | art | RemoteArtService.calcPrice | 只读 | 无 | 只读 |
| oms.create | stk | lockBatch | 远程独立事务，oms 记账补偿 | order→sku | (orderNo,skuId) |
| oms.create | crm | verifyCoupon | 远程独立（券0→1），失败补偿 rollback | order | 券状态机 |
| oms.create | fin | createPayment | 远程独立 | 无 | (orderNo,channel) |
| fin.PaymentServiceImpl.handleCallback | oms | notifyPaid | 各自本地事务；回调幂等 | 无 | callback_key |
| oms.notifyPaid/cancel（发布） | mq fci.trade | order.paid/cancelled | 本地事务写 outbox 后发送 | 无 | event_id |
| mq 消费者 stk | stk | deduct/release | 消费者本地事务 | sku | event_id+consumer |
| mq 消费者 crm | crm | confirm/rollback/addPoints | 消费者本地事务 | order | event_id+consumer |
| mq 消费者 omp | omp | publishSellable | 消费者本地事务 | sku+store | event_id+consumer |

# 3. 实现任务（见 task.md）