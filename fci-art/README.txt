fci-art（商品与定价域，M01）
负责人：杨智超

一、本模块对外提供的 Feign 接口
1. getSku  GET /inner/art/sku/{skuId}  返回 ApiResult<SkuInfoVO>；消费方：fci-pur（采购单/验收取 SKU）、fci-stk（批次与库存操作取 SKU）
2. getNearExpiryDays  GET /inner/art/categories/{categoryId}/near-expiry-days  返回 ApiResult<Integer>；消费方：fci-stk（批次临期阈值）
3. listGradeStandards  GET /inner/art/grade-standards  返回 ApiResult<List<GradeStandardVO>>；消费方：fci-pur（验收入库分级标准）
4. calcPrice  GET /inner/art/price/calc  返回 ApiResult<PriceCalcResultVO>；消费方：fci-oms（下单计价）
5. listSellable  GET /inner/art/skus/sellable  返回 ApiResult<List<SkuInfoVO>>；消费方：fci-omp（线上可售目录聚合）

二、其他模块为本模块提供的 Feign 接口
1. 来源 fci-employee；接口类 RemoteEmployeeService；使用 checkApproved(approvalNo)、getApprovalByNo(approvalNo)；用途：调价等敏感操作的审批通过性校验/审批单解析

三、说明
- 对外接口类：com.fci.art.api.RemoteArtService（Feign 服务名 fci-art）。
- fci-art-core 的 pom 仅声明 fci-employee-api 依赖；代码中对 fci-pur / fci-stk / fci-store 的调用仅为 TODO 注释，未启用 Feign。
