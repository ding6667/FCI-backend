fci-stk（储鲜与损耗管控域，M03）
负责人：王师远

一、本模块对外提供的 Feign 接口
1. lockBatch  POST /inner/stk/batches/lock  返回 ApiResult<List<LockResult>>；消费方：fci-oms（下单锁库）
2. deductInventory  POST /inner/stk/inventory/deduct  返回 ApiResult<Void>；消费方：fci-oms（支付后扣减库存）
3. releaseByOrder  POST /inner/stk/inventory/release  返回 ApiResult<Integer>；消费方：fci-oms（取消/超时释放库存）
4. createBatch  POST /inner/stk/batch/create  返回 ApiResult<BatchSummaryVO>；消费方：fci-pur（验收合格行生成批次）
5. stockIn  POST /inner/stk/batch/stock-in  返回 ApiResult<Void>；消费方：fci-pur（批次入库写库存流水）
6. getInventory  GET /inner/stk/inventory  返回 ApiResult<Map<String,Object>>；消费方：已提供，当前未见其他模块直接调用
7. listByStore  GET /inner/stk/inventory/by-store  返回 ApiResult<List<InventoryItem>>；消费方：fci-pur（补货建议按门店取库存）
8. replenishFactors  GET /inner/stk/replenish-factors  返回 ApiResult<List<ReplenishFactor>>；消费方：fci-pur（补货建议因子）

二、其他模块为本模块提供的 Feign 接口
1. 来源 fci-art；接口类 RemoteArtService；使用 getSku(skuId)、getNearExpiryDays(categoryId)；用途：批次创建/库存操作校验 SKU 与临期阈值
2. 来源 fci-employee；接口类 RemoteEmployeeService；使用 checkApproved(approvalNo)、getApprovalByNo(approvalNo)；用途：报废、调拨、盘点等审批校验与审批单解析
3. 来源 fci-fin；接口类 RemoteFinService；使用 latestCost(skuId, storeId)、upsertBatchWaste(cmd)；用途：批次成本取值、损耗宽表上报
4. 来源 fci-omp；接口类 RemoteOmpService；使用 offShelf(skuId, storeId)、channelRatio(skuId, storeId, channel)；用途：批次检疫不合格停售联动、渠道占比计算
5. 来源 fci-pur；接口类 RemotePurchaseService；使用 getSupplier、getReceipt、getPurchaseOrder；用途：批次追溯供应商/验收单/采购单
6. 来源 fci-store；接口类 RemoteStoreService；使用 brief(storeId)；用途：调拨等业务的门店校验

三、说明
- 对外接口类：com.fci.stk.api.RemoteInventoryService、com.fci.stk.api.RemoteStkBatchService（Feign 服务名 fci-stk）。
- pom 另声明 fci-pur-api、fci-omp-api、fci-fin-api、fci-art-api、fci-store-api、fci-employee-api 依赖。
