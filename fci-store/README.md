# fci-store（门店运营与收银域，M04）

负责人：丁宇轩

## 一、本模块对外提供的 Feign 接口

| 方法 | HTTP 路径 | 返回 | 消费方与用途 |
|---|---|---|---|
| brief | GET /inner/store/brief | ApiResult<StoreBrief> | fci-employee（门店名称回填）、fci-oms（门店校验）、fci-pur（采购单门店校验）、fci-stk（调拨门店校验） |
| briefs | GET /inner/store/briefs | ApiResult<List<StoreBrief>> | fci-employee（批量门店名称回填） |
| delivery | GET /inner/store/delivery | ApiResult<StoreDelivery> | fci-omp（配送范围校验） |

Feign 服务名：`fci-store`；默认端口：9300。

## 二、其他模块为本模块提供的 Feign 接口

| 来源模块 | 接口类 | 使用的方法 | 本模块用途 |
|---|---|---|---|
| fci-crm | RemoteCrmService | snapshotByPhone(phone) | 收银识别会员并取等级折扣/积分倍率 |
| fci-employee | RemoteEmployeeService | briefs(ids)、checkApproved(approvalNo) | 排班/收银员姓名回填、手工复秤与换班审批校验 |
| fci-fin | FinSettlementClient（@FeignClient fci-fin） | sumReceived(storeId, bizDate, channel) | 日结按渠道汇总实收 |
| fci-oms | RemoteOrderService | getOrderBrief(orderId) | 称重计价前校验订单摘要 |

## 三、说明

- 对外接口类：com.fci.store.api.service.RemoteStoreService（Feign 服务名 fci-store）。
- pom 另声明 fci-crm-api、fci-oms-api、fci-fin-api、fci-employee-api 依赖。
