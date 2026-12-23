# fci-oms（备货交付与售后域，M06）

负责人：王师远

## 一、本模块对外提供的 Feign 接口

| 方法 | HTTP 路径 | 返回 | 消费方与用途 |
|---|---|---|---|
| getOrderBrief | GET /inner/oms/order/{orderId} | ApiResult<OrderBriefVO> | fci-store（称重计价前订单摘要校验） |
| payInfo | GET /inner/order/pay-info | ApiResult<OrderPayInfoVO> | fci-fin（支付前校验订单要素） |
| notifyPaid | POST /inner/order/paid | ApiResult<Void> | fci-fin（支付成功回执推进订单） |

Feign 服务名：`fci-oms`；默认端口：9600。

## 二、其他模块为本模块提供的 Feign 接口

| 来源模块 | 接口类 | 使用的方法 | 本模块用途 |
|---|---|---|---|
| fci-art | RemoteArtService | calcPrice(skuId, storeId, qty, memberId) | 下单计价 |
| fci-crm | RemoteCrmService | snapshot、addPoints、verifyCoupon、verifyCouponByInstance、confirmCouponByInstance、rollbackCoupon | 会员快照、积分、券核销/确认/退券 |
| fci-employee | RemoteEmployeeService | checkApproved(approvalNo) | 售后赔付审批校验 |
| fci-fin | RemoteFinService | createPayment、getPayment、creditUsed、refund | 建支付单、查询支付流水、渠道挂账额度、原路退款 |
| fci-omp | RemoteOmpService | resolve(cmd) | 平台订单映射解析 |
| fci-stk | RemoteInventoryService | lockBatch、deductInventory、releaseByOrder | 锁库、扣减、释放 |
| fci-store | RemoteStoreService | brief(storeId) | 下单前门店校验 |

## 三、说明

- 对外接口类：com.fci.oms.api.RemoteOrderService（Feign 服务名 fci-oms）。
- fci-crm 另有本地自定义 RemoteOrderService（path=/inner/order，用于会员未完成订单统计/RFM），当前无实际调用。
