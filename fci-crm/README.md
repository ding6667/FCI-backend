# fci-crm（会员经营与促销域，M07）

负责人：韩德沛

## 一、本模块对外提供的 Feign 接口

| 方法 | HTTP 路径 | 返回 | 消费方与用途 |
|---|---|---|---|
| snapshot | GET /inner/crm/members/{id}/snapshot | ApiResult<MemberSnapshotVO> | fci-oms（会员资产快照） |
| snapshotByPhone | GET /inner/crm/members/by-phone/snapshot | ApiResult<MemberSnapshotVO> | fci-store（收银扫码识别会员） |
| addPoints | POST /inner/crm/members/{id}/points | ApiResult<PointsRecordVO> | fci-oms（订单生效/退款积分记账） |
| issueCoupon | POST /inner/crm/coupons/issue | ApiResult<MemberCouponVO> | 已提供（营销批量发券） |
| verifyCoupon | POST /inner/crm/coupons/verify | ApiResult<CouponVerifyVO> | fci-oms（券码核销校验） |
| verifyCouponByInstance | POST /inner/crm/coupons/verify-by-instance | ApiResult<CouponVerifyVO> | fci-oms（按券实例核销校验） |
| confirmCoupon | POST /inner/crm/coupons/confirm | ApiResult<MemberCouponVO> | 已提供（券码核销确认） |
| confirmCouponByInstance | POST /inner/crm/coupons/confirm-by-instance | ApiResult<MemberCouponVO> | fci-oms（支付成功后按券实例确认） |
| rollbackCoupon | POST /inner/crm/coupons/rollback | ApiResult<MemberCouponVO> | fci-oms（整单退款退券） |

Feign 服务名：`fci-crm`；默认端口：9101。

## 二、其他模块为本模块提供的 Feign 接口

| 来源模块 | 接口类 | 使用的方法 | 本模块用途 |
|---|---|---|---|
| fci-employee | RemoteApprovalService（本地声明） | submitApproval(dto) → POST /approvals | 大额积分调整/批量发券/触达预算审批（声明未启用） |
| fci-oms | RemoteOrderService（本地声明） | countUnfinishedOrders、memberOrderStat → /inner/order/** | 会员注销前未完成订单校验、RFM 统计（声明未启用） |

## 三、说明

- 对外接口类：com.fci.crm.api.RemoteCrmService（Feign 服务名 fci-crm）。
- crm-core 的 pom 仅依赖 fci-crm-api；对 employee/oms 的 Feign 客户端为 core 内本地声明，尚未接入实际调用。
