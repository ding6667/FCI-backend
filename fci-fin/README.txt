fci-fin（账务与经营分析域，M08）
负责人：韩德沛

一、本模块对外提供的 Feign 接口
1. getPayment  GET /inner/fin/payments/{payNo}  返回 ApiResult<PaymentVO>；消费方：fci-oms（查询支付流水）
2. latestCost  GET /inner/fin/sku-costs/latest  返回 ApiResult<SkuCostVO>；消费方：fci-stk（批次成本取值）
3. creditUsed  GET /inner/fin/reconciliations/credit-used  返回 ApiResult<CreditUsedVO>；消费方：fci-oms（渠道挂账额度）
4. upsertDailySales  POST /inner/fin/reports/daily-sales  返回 ApiResult<Void>；消费方：已提供（日销售宽表 ETL）
5. upsertBatchWaste  POST /inner/fin/reports/batch-waste  返回 ApiResult<Void>；消费方：fci-stk（批次损耗宽表上报）
6. createPayment  POST /inner/fin/payments  返回 ApiResult<PaymentVO>；消费方：fci-oms（下单建支付单）
7. handleCallback  POST /inner/fin/payments/callback  返回 ApiResult<Boolean>；消费方：支付平台回调（非 Feign 消费方）
8. refund  POST /inner/fin/refunds  返回 ApiResult<String>；消费方：fci-oms（原路退款）
9. sumReceived  GET /inner/fin/payments/received  返回 ApiResult<BigDecimal>；消费方：fci-store（日结按渠道汇总实收）

二、其他模块为本模块提供的 Feign 接口
1. 来源 fci-oms；接口类 com.fci.oms.api.RemoteOrderService；使用 payInfo(orderId)、notifyPaid(orderId, payNo, amount)；用途：支付前校验订单要素、支付成功回执
2. 来源 fci-employee；接口类 RemoteApprovalService（本地声明）；使用 submitApproval(dto) → POST /approvals；用途：大额退款/账务调整审批（声明未启用）

三、说明
- 对外接口类：com.fci.fin.api.RemoteFinService（Feign 服务名 fci-fin）。
