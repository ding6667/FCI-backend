fci-store（门店运营与收银域，M04）
负责人：丁宇轩

一、本模块对外提供的 Feign 接口
1. brief  GET /inner/store/brief  返回 ApiResult<StoreBrief>；消费方：fci-employee（门店名称回填）、fci-oms（门店校验）、fci-pur（采购单门店校验）、fci-stk（调拨门店校验）
2. briefs  GET /inner/store/briefs  返回 ApiResult<List<StoreBrief>>；消费方：fci-employee（批量门店名称回填）
3. delivery  GET /inner/store/delivery  返回 ApiResult<StoreDelivery>；消费方：fci-omp（配送范围校验）

二、其他模块为本模块提供的 Feign 接口
1. 来源 fci-crm；接口类 RemoteCrmService；使用 snapshotByPhone(phone)；用途：收银识别会员并取等级折扣/积分倍率
2. 来源 fci-employee；接口类 RemoteEmployeeService；使用 briefs(ids)、checkApproved(approvalNo)；用途：排班/收银员姓名回填、手工复秤与换班审批校验
3. 来源 fci-fin；接口类 FinSettlementClient（@FeignClient fci-fin）；使用 sumReceived(storeId, bizDate, channel)；用途：日结按渠道汇总实收
4. 来源 fci-oms；接口类 RemoteOrderService；使用 getOrderBrief(orderId)；用途：称重计价前校验订单摘要

三、说明
- 对外接口类：com.fci.store.api.service.RemoteStoreService（Feign 服务名 fci-store）。
- pom 另声明 fci-crm-api、fci-oms-api、fci-fin-api、fci-employee-api 依赖。
