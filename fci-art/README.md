# fci-art（商品与定价域，M01）

负责人：杨智超

## 一、本模块对外提供的 Feign 接口

| 方法 | HTTP 路径 | 返回 | 消费方与用途 |
|---|---|---|---|
| getSku | GET /inner/art/sku/{skuId} | ApiResult<SkuInfoVO> | fci-pur（采购单/验收取 SKU）、fci-stk（批次与库存操作取 SKU） |
| getNearExpiryDays | GET /inner/art/categories/{categoryId}/near-expiry-days | ApiResult<Integer> | fci-stk（批次临期阈值） |
| listGradeStandards | GET /inner/art/grade-standards | ApiResult<List<GradeStandardVO>> | fci-pur（验收入库分级标准） |
| calcPrice | GET /inner/art/price/calc | ApiResult<PriceCalcResultVO> | fci-oms（下单计价） |
| listSellable | GET /inner/art/skus/sellable | ApiResult<List<SkuInfoVO>> | fci-omp（线上可售目录聚合） |

Feign 服务名：`fci-art`；默认端口：9500。

## 二、其他模块为本模块提供的 Feign 接口

| 来源模块 | 接口类 | 使用的方法 | 本模块用途 |
|---|---|---|---|
| fci-employee | RemoteEmployeeService | checkApproved(approvalNo)、getApprovalByNo(approvalNo) | 调价等敏感操作的审批通过性校验/审批单解析 |

## 三、说明

- 对外接口类：com.fci.art.api.RemoteArtService（Feign 服务名 fci-art）。
- fci-art-core 的 pom 仅声明 fci-employee-api 依赖；代码中对 fci-pur / fci-stk / fci-store 的调用仅为 TODO 注释，未启用 Feign。
