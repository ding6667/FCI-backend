# fci-fin（账务与经营分析域，M08）

负责人：韩德沛

## 一、本模块对外提供的 Feign 接口

| 方法 | HTTP 路径 | 返回 | 消费方与用途 |
|---|---|---|---|
| getPayment | GET /inner/fin/payments/{payNo} | ApiResult<PaymentVO> | fci-oms（查询支付流水） |
| latestCost | GET /inner/fin/sku-costs/latest | ApiResult<SkuCostVO> | fci-stk（批次成本取值） |
| creditUsed | GET /inner/fin/reconciliations/credit-used | ApiResult<CreditUsedVO> | fci-oms（渠道挂账额度） |
| upsertDailySales | POST /inner/fin/reports/daily-sales | ApiResult<Void> | 已提供（日销售宽表 ETL） |
| upsertBatchWaste | POST /inner/fin/reports/batch-waste | ApiResult<Void> | fci-stk（批次损耗宽表上报） |
| createPayment | POST /inner/fin/payments | ApiResult<PaymentVO> | fci-oms（下单建支付单） |
| handleCallback | POST /inner/fin/payments/callback | ApiResult<Boolean> | 支付平台回调（非 Feign 消费方） |
| refund | POST /inner/fin/refunds | ApiResult<String> | fci-oms（原路退款） |
| sumReceived | GET /inner/fin/payments/received | ApiResult<BigDecimal> | fci-store（日结按渠道汇总实收） |

Feign 服务名：`fci-fin`；默认端口：9102。

## 二、其他模块为本模块提供的 Feign 接口

| 来源模块 | 接口类 | 使用的方法 | 本模块用途 |
|---|---|---|---|
| fci-oms | com.fci.oms.api.RemoteOrderService | payInfo(orderId)、notifyPaid(orderId, payNo, amount) | 支付前校验订单要素、支付成功回执 |
| fci-employee | RemoteApprovalService（本地声明） | submitApproval(dto) → POST /approvals | 大额退款/账务调整审批（声明未启用） |

## 三、说明

- 对外接口类：com.fci.fin.api.RemoteFinService（Feign 服务名 fci-fin）。
