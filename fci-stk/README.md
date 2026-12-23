# fci-stk（储鲜与损耗管控域，M03）

负责人：王师远

## 一、本模块对外提供的 Feign 接口

| 方法 | HTTP 路径 | 返回 | 消费方与用途 |
|---|---|---|---|
| lockBatch | POST /inner/stk/batches/lock | ApiResult<List<LockResult>> | fci-oms（下单锁库） |
| deductInventory | POST /inner/stk/inventory/deduct | ApiResult<Void> | fci-oms（支付后扣减库存） |
| releaseByOrder | POST /inner/stk/inventory/release | ApiResult<Integer> | fci-oms（取消/超时释放库存） |
| createBatch | POST /inner/stk/batch/create | ApiResult<BatchSummaryVO> | fci-pur（验收合格行生成批次） |
| stockIn | POST /inner/stk/batch/stock-in | ApiResult<Void> | fci-pur（批次入库写库存流水） |
| getInventory | GET /inner/stk/inventory | ApiResult<Map<String,Object>> | 已提供，当前未见其他模块直接调用 |
| listByStore | GET /inner/stk/inventory/by-store | ApiResult<List<InventoryItem>> | fci-pur（补货建议按门店取库存） |
| replenishFactors | GET /inner/stk/replenish-factors | ApiResult<List<ReplenishFactor>> | fci-pur（补货建议因子） |

Feign 服务名：`fci-stk`；默认端口：9200。

## 二、其他模块为本模块提供的 Feign 接口

| 来源模块 | 接口类 | 使用的方法 | 本模块用途 |
|---|---|---|---|
| fci-art | RemoteArtService | getSku(skuId)、getNearExpiryDays(categoryId) | 批次创建/库存操作校验 SKU 与临期阈值 |
| fci-employee | RemoteEmployeeService | checkApproved(approvalNo)、getApprovalByNo(approvalNo) | 报废、调拨、盘点等审批校验与审批单解析 |
| fci-fin | RemoteFinService | latestCost(skuId, storeId)、upsertBatchWaste(cmd) | 批次成本取值、损耗宽表上报 |
| fci-omp | RemoteOmpService | offShelf(skuId, storeId)、channelRatio(skuId, storeId, channel) | 批次检疫不合格停售联动、渠道占比计算 |
| fci-pur | RemotePurchaseService | getSupplier、getReceipt、getPurchaseOrder | 批次追溯供应商/验收单/采购单 |
| fci-store | RemoteStoreService | brief(storeId) | 调拨等业务的门店校验 |

## 三、说明

- 对外接口类：com.fci.stk.api.RemoteInventoryService、com.fci.stk.api.RemoteStkBatchService（Feign 服务名 fci-stk）。
- pom 另声明 fci-pur-api、fci-omp-api、fci-fin-api、fci-art-api、fci-store-api、fci-employee-api 依赖。
