fci-oms（备货交付与售后域，M06）
负责人：王师远

一、本模块对外提供的 Feign 接口
1. getOrderBrief  GET /inner/oms/order/{orderId}  返回 ApiResult<OrderBriefVO>；消费方：fci-store（称重计价前订单摘要校验）
2. payInfo  GET /inner/order/pay-info  返回 ApiResult<OrderPayInfoVO>；消费方：fci-fin（支付前校验订单要素）
3. notifyPaid  POST /inner/order/paid  返回 ApiResult<Void>；消费方：fci-fin（支付成功回执推进订单）

二、其他模块为本模块提供的 Feign 接口
1. 来源 fci-art；接口类 RemoteArtService；使用 calcPrice(skuId, storeId, qty, memberId)；用途：下单计价
2. 来源 fci-crm；接口类 RemoteCrmService；使用 snapshot、addPoints、verifyCoupon、verifyCouponByInstance、confirmCouponByInstance、rollbackCoupon；用途：会员快照、积分、券核销/确认/退券
3. 来源 fci-employee；接口类 RemoteEmployeeService；使用 checkApproved(approvalNo)；用途：售后赔付审批校验
4. 来源 fci-fin；接口类 RemoteFinService；使用 createPayment、getPayment、creditUsed、refund；用途：建支付单、查询支付流水、渠道挂账额度、原路退款
5. 来源 fci-omp；接口类 RemoteOmpService；使用 resolve(cmd)；用途：平台订单映射解析
6. 来源 fci-stk；接口类 RemoteInventoryService；使用 lockBatch、deductInventory、releaseByOrder；用途：锁库、扣减、释放
7. 来源 fci-store；接口类 RemoteStoreService；使用 brief(storeId)；用途：下单前门店校验

三、说明
- 对外接口类：com.fci.oms.api.RemoteOrderService（Feign 服务名 fci-oms）。
- fci-crm 另有本地自定义 RemoteOrderService（path=/inner/order，用于会员未完成订单统计/RFM），当前无实际调用。
