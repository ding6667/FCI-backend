fci-pur（进货与供应商域，M02）
负责人：杨智超

一、本模块对外提供的 Feign 接口
1. getSupplier  GET /inner/purchase/supplier/{supplierId}  返回 ApiResult<SupplierSummaryVO>；消费方：fci-stk（批次追溯绑定供应商）
2. checkSupplierQualification  GET /inner/purchase/suppliers/{supplierId}/qualification  返回 ApiResult<SupplierQualificationVO>；消费方：已提供，当前未见其他模块直接调用
3. getPurchaseOrder  GET /inner/purchase/purchase-orders/{poId}  返回 ApiResult<PurchaseOrderSummaryVO>；消费方：fci-stk（批次追溯反查采购单）
4. getReceipt  GET /inner/purchase/receipts/{receiptId}  返回 ApiResult<ReceiptSummaryVO>；消费方：fci-stk（批次追溯反查验收单）

二、其他模块为本模块提供的 Feign 接口
1. 来源 fci-art；接口类 RemoteArtService；使用 getSku(skuId)、listGradeStandards(categoryId)；用途：采购单 SKU 校验、验收入库按品类取分级标准
2. 来源 fci-employee；接口类 RemoteEmployeeService；使用 checkApproved(approvalNo)；用途：采购单超额/敏感操作审批校验
3. 来源 fci-stk；接口类 RemoteStkBatchService；使用 createBatch、stockIn、listByStore、replenishFactors；用途：验收入库生成批次/入库、补货建议取门店库存与补货因子
4. 来源 fci-store；接口类 RemoteStoreService；使用 brief(id)；用途：采购单门店存在性校验

三、说明
- 对外接口类：com.fci.pur.api.RemotePurchaseService（Feign 服务名 fci-pur）。
