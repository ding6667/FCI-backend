# 交易 MQ 拓扑说明（P0 交易主链）

> 契约来源：`.codeartsdoer/plans/p0-trade-mainline/design.md` §2.1 与 §2.2 `C-MQ-TRADE@1`。
> 建表脚本：`docs/sql/10_mq_trade.sql`（`t_trade_outbox`、`t_trade_event_consume`）。
> 事件模型：`order.paid`、`order.cancelled` 两类交易事件，由 OMS 在本地事务提交后发布，STK/CRM/OMP 各自订阅执行异步副作用。

## 1. 交换机（Exchange）

| 名称 | 类型 | 持久化 | 用途 |
|---|---|---|---|
| `fci.trade` | topic | durable | 交易事件主交换机，routing key 为 `order.paid` / `order.cancelled` |
| `fci.trade.dlx` | direct | durable | 死信交换机，业务队列消费失败/过期后转发至此 |

## 2. 路由键与事件体

| routing key | 事件类型 | event_id 规则 |
|---|---|---|
| `order.paid` | 订单支付成功 | `orderNo:PAID` |
| `order.cancelled` | 订单取消/超时关单 | `orderNo:CANCELLED` |

事件体为共享 DTO `TradeEvent`（单一所有权：`fci-common`），JSON 序列化后既用于发送也落 `t_trade_outbox.payload`。字段：

| 字段 | 类型 | 说明 |
|---|---|---|
| `eventId` | String | 幂等标识，`orderNo:PAID` / `orderNo:CANCELLED` |
| `orderNo` | String | 订单号 |
| `storeId` | Long | 门店ID |
| `memberId` | Long | 会员ID，散客为 0 |
| `memberCouponCode` | String（可空） | 本单使用券码 |
| `lines` | Array | 订单行 `[{ "skuId": Long, "qty": Decimal }]` |
| `payNo` | String | 支付流水号（`order.paid` 携带） |
| `amount` | Decimal | 支付金额（`order.paid` 携带） |
| `reason` | String | 取消原因（`order.cancelled` 携带） |
| `occurredAt` | LocalDateTime | 事件发生时间 |

## 3. 队列与绑定

| 队列 | 订阅 routing key | 消费域 | 触发的副作用 |
|---|---|---|---|
| `q.stk.order-paid` | `order.paid` | fci-stk-core | 按行 `deductInventory`（扣减库存） |
| `q.crm.order-paid` | `order.paid` | fci-crm-core | `confirmCouponUsage` + `addPoints`（核券、加积分） |
| `q.omp.order-paid` | `order.paid` | fci-omp-core | 对订单涉及 sku/store `publishSellable`（刷新渠道可售） |
| `q.stk.order-cancelled` | `order.cancelled` | fci-stk-core | `releaseByOrder`（释放锁定库存） |
| `q.crm.order-cancelled` | `order.cancelled` | fci-crm-core | `rollbackCoupon`（退券） |
| `dlq.fci.trade` | `dlq.trade`（经 `fci.trade.dlx`） | 运维/告警 | 存储重试耗尽或无法处理的消息 |

绑定关系：

```
fci.trade (topic)
  ├─ order.paid       ──► q.stk.order-paid
  ├─ order.paid       ──► q.crm.order-paid
  ├─ order.paid       ──► q.omp.order-paid
  ├─ order.cancelled  ──► q.stk.order-cancelled
  └─ order.cancelled  ──► q.crm.order-cancelled

fci.trade.dlx (direct)
  └─ dlq.trade        ──► dlq.fci.trade
```

## 4. 死信与重试

- 5 个业务队列均声明参数：
  - `x-dead-letter-exchange = fci.trade.dlx`
  - `x-dead-letter-routing-key = dlq.trade`
- 消费失败处理：消费者捕获异常后，`t_trade_event_consume.retry_count` 递增；未达上限（3 次）时重新入队重试，达 3 次后 `reject(requeue=false)`，消息经 `fci.trade.dlx` 落入 `dlq.fci.trade` 并触发告警。
- 死信消息不被主流程阻塞；由运维或补偿任务人工/自动重放。
- 队列建议配置：`durable=true`，`x-queue-type=classic`（或按部署统一），消费端 `publisher-confirm` + `publisher-return` 开启以感知投递失败。

## 5. 幂等

- **生产端**：`t_trade_outbox` 本地事务写入，`event_id` 与 `idempotency_key` 均为唯一键，保证同一业务事件只入箱一次；事务提交后发送，发送失败由定时任务扫描 `status=2` 且 `next_retry_time<=now` 的记录补偿重发。
- **消费端**：`t_trade_event_consume(event_id, consumer)` 唯一键去重。消费者在本地事务内先插入该行（抢占幂等键），插入冲突即视为已消费直接 ack；业务副作用与状态回写同事务提交，失败回滚后交由 MQ 重试。
- 库存/券另有条件更新与状态机兜底，重复消费安全（`releaseByOrder`、`rollbackCoupon` 幂等）。

## 6. 生产者 / 消费者职责

| 角色 | 服务 | 行为 |
|---|---|---|
| 生产者 | `fci-oms-core` | `notifyPaid`：订单 CAS 0→1 后写 outbox(`order.paid`) 并发送；`cancel`/`timeoutClose`：CAS→7 后写 outbox(`order.cancelled`) 并发送 |
| 消费者 | `fci-stk-core` | `order.paid`→扣减；`order.cancelled`→释放 |
| 消费者 | `fci-crm-core` | `order.paid`→核券+加积分；`order.cancelled`→退券 |
| 消费者 | `fci-omp-core` | `order.paid`→发布可售 |

## 7. 连接与配置

各服务 `application.yml` 统一使用本机 RabbitMQ（可用环境变量覆盖）：

```yaml
spring:
  rabbitmq:
    host: ${RABBITMQ_HOST:localhost}
    port: ${RABBITMQ_PORT:5672}
    username: ${RABBITMQ_USERNAME:admin}
    password: ${RABBITMQ_PASSWORD:admin123}
    publisher-confirm-type: correlated
    publisher-returns: true
    listener:
      simple:
        acknowledge-mode: manual
        default-requeue-rejected: false
```

> 队列/绑定既可在各消费者服务启动时通过 Spring AMQP `Declarables` 声明，也可由运维用 `rabbitmqadmin` 预建；拓扑以本文件为准。