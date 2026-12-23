fci-crm（会员经营与促销域，M07）
负责人：韩德沛

一、本模块对外提供的 Feign 接口
1. snapshot  GET /inner/crm/members/{id}/snapshot  返回 ApiResult<MemberSnapshotVO>；消费方：fci-oms（会员资产快照）
2. snapshotByPhone  GET /inner/crm/members/by-phone/snapshot  返回 ApiResult<MemberSnapshotVO>；消费方：fci-store（收银扫码识别会员）
3. addPoints  POST /inner/crm/members/{id}/points  返回 ApiResult<PointsRecordVO>；消费方：fci-oms（订单生效/退款积分记账）
4. issueCoupon  POST /inner/crm/coupons/issue  返回 ApiResult<MemberCouponVO>；消费方：已提供（营销批量发券）
5. verifyCoupon  POST /inner/crm/coupons/verify  返回 ApiResult<CouponVerifyVO>；消费方：fci-oms（券码核销校验）
6. verifyCouponByInstance  POST /inner/crm/coupons/verify-by-instance  返回 ApiResult<CouponVerifyVO>；消费方：fci-oms（按券实例核销校验）
7. confirmCoupon  POST /inner/crm/coupons/confirm  返回 ApiResult<MemberCouponVO>；消费方：已提供（券码核销确认）
8. confirmCouponByInstance  POST /inner/crm/coupons/confirm-by-instance  返回 ApiResult<MemberCouponVO>；消费方：fci-oms（支付成功后按券实例确认）
9. rollbackCoupon  POST /inner/crm/coupons/rollback  返回 ApiResult<MemberCouponVO>；消费方：fci-oms（整单退款退券）

二、其他模块为本模块提供的 Feign 接口
1. 来源 fci-employee；接口类 RemoteApprovalService（本地声明）；使用 submitApproval(dto) → POST /approvals；用途：大额积分调整/批量发券/触达预算审批（声明未启用）
2. 来源 fci-oms；接口类 RemoteOrderService（本地声明）；使用 countUnfinishedOrders、memberOrderStat → /inner/order/**；用途：会员注销前未完成订单校验、RFM 统计（声明未启用）

三、说明
- 对外接口类：com.fci.crm.api.RemoteCrmService（Feign 服务名 fci-crm）。
- crm-core 的 pom 仅依赖 fci-crm-api；对 employee/oms 的 Feign 客户端为 core 内本地声明，尚未接入实际调用。
