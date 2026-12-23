# fci-pur（进货与供应商域，M02）

负责人：杨智超

## 一、本模块对外提供的 Feign 接口

| 方法 | HTTP 路径 | 返回 | 消费方与用途 |
|---|---|---|---|
| getSupplier | GET /inner/purchase/supplier/{supplierId} | ApiResult<SupplierSummaryVO> | fci-stk（批次追溯绑定供应商） |
| checkSupplierQualification | GET /inner/purchase/suppliers/{supplierId}/qualification | ApiResult<SupplierQualificationVO> | 已提供，当前未见其他模块直接调用 |
| getPurchaseOrder | GET /inner/purchase/purchase-orders/{poId} | ApiResult<PurchaseOrderSummaryVO> | fci-stk（批次追溯反查采购单） |
| getReceipt | GET /inner/purchase/receipts/{receiptId} | ApiResult<ReceiptSummaryVO> | fci-stk（批次追溯反查验收单） |

Feign 服务名：`fci-pur`；默认端口：9301。

## 二、其他模块为本模块提供的 Feign 接口

| 来源模块 | 接口类 | 使用的方法 | 本模块用途 |
|---|---|---|---|
| fci-art | RemoteArtService | getSku(skuId)、listGradeStandards(categoryId) | 采购单 SKU 校验、验收入库按品类取分级标准 |
| fci-employee | RemoteEmployeeService | checkApproved(approvalNo) | 采购单超额/敏感操作审批校验 |
| fci-stk | RemoteStkBatchService | createBatch、stockIn、listByStore、replenishFactors | 验收入库生成批次/入库、补货建议取门店库存与补货因子 |
| fci-store | RemoteStoreService | brief(id) | 采购单门店存在性校验 |

## 三、说明

- 对外接口类：com.fci.pur.api.RemotePurchaseService（Feign 服务名 fci-pur）。
