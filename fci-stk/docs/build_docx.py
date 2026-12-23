# -*- coding: utf-8 -*-
"""生成 fci-stk（M03 储鲜与损耗管控域）《模块设计.docx》。

严格依据 fci-stk-core 现有代码绘制与叙述，正文目标 >= 6000 字。
使用统一模板 tools/module_doc_template.py（正文宋体、标题微软雅黑、全黑/灰，禁蓝色）。
"""
import os
import sys

BASE = r"E:/AAAmy/system-design/项目文件夹/fci-backend/fci-stk"
TOOLS = r"E:/AAAmy/system-design/tools"
IMG = os.path.join(BASE, "docs", "图")
OUT = os.path.join(BASE, "模块设计.docx")

sys.path.insert(0, TOOLS)
from module_doc_template import ModuleDoc  # noqa: E402
from docx import Document  # noqa: E402


def p(name):
    return os.path.join(IMG, name)


doc = ModuleDoc(
    "fci-stk 储鲜与损耗管控域模块设计说明书",
    "模块代号 M03 ｜ 服务名 fci-stk ｜ 端口 9200 ｜ 子系统 STK",
    [
        "代码基线：fci-stk-core（com.fci.stk）｜ 文档口径：以代码为准",
        "数据表：stk_ 前缀 12 张 ＋ 技术表 t_trade_event_consume",
        "生成日期：2026-12-23",
    ],
)

# ============================================================
# 1 模块概述与范围
# ============================================================
doc.h1("1  模块概述与范围")

doc.para(
    "fci-stk（储鲜与损耗管控域，模块代号 M03）是果链智联全渠道水果零售系统的库存与效期中台，"
    "服务名 fci-stk，监听端口 9200，注册于 Nacos（命名空间 fci-dev），统一使用业务库 fci-retail。"
    "工程按 fci-stk-api 与 fci-stk-core 两模块拆分：fci-stk-api 承载对外 Feign 契约与传输对象，"
    "fci-stk-core 承载控制器、服务实现、JPA 实体与仓储，是本章所有设计图的代码基线。"
    "启动类为 com.fci.stk.StkApplication，@EnableFeignClients 扫描 com.fci 与 com.fci.employee.api，"
    "@EntityScan 限定 com.fci.stk.entity。",
    indent=True,
)

doc.para(
    "技术栈与 fci-backend 其它微服务一致：Java 17、Spring Boot 3.x、Spring MVC（spring-boot-starter-web）、"
    "Spring Data JPA ＋ MySQL（mysql-connector-j）、Spring Security（@PreAuthorize 方法级鉴权）、"
    "Spring Cloud OpenFeign ＋ Nacos（服务发现与配置）、Spring AMQP（RabbitMQ 交易事件消费）、"
    "Redis、springdoc-openapi（Swagger UI）、Hutool 工具库与 Lombok。数据访问以实体只读/写消费，"
    "物理表由 docs/ddl 下的 DDL 维护，实体通过 @Table 映射到 stk_ 前缀表。",
    indent=True,
)

doc.para(
    "数据模型：以 stk_ 为前缀共 12 张业务表，分别是 stk_batch（库存批次，效期与追溯主键）、"
    "stk_inventory（SKU×门店库存汇总）、stk_inventory_lock（库存锁定与释放记录）、"
    "stk_inventory_log（库存变动流水，审计与 BI 数据源）、stk_transfer_order（调拨单头）、"
    "stk_transfer_item（调拨明细）、stk_stocktake（盘点单头）、stk_stocktake_item（盘点明细）、"
    "stk_waste_record（报损与转制果切记录）、stk_cold_chain_record（冷链温湿度采集记录）、"
    "stk_recall（批次召回任务）、stk_batch_freeze（批次冻结记录）。另有一张技术表 "
    "t_trade_event_consume 承载交易事件消费幂等（event_id＋consumer 唯一），不计入 12 张业务表。",
    indent=True,
)

doc.para(
    "业务范围（严格对应代码已实现能力）：① 批次生命周期管理——批次台账 CRUD、验收合格行生成批次、"
    "批次入库、剩余效期刷新、临期扫描、批次停售、正反向追溯、受影响订单清单；"
    "② 库存锁定/扣减/释放——按剩余效期升序逐批分摊锁定、支付成功扣减、取消/超时整单释放，"
    "并联动 SKU×门店库存汇总；③ 调拨 ship/receive 双阶段——申请、审批、出库、收货、差异处置；"
    "④ 盘点——盘点单与明细录入、逐条差异量与差异金额核算；⑤ 报损与转制果切入账；"
    "⑥ 冷链温湿度采集与越限告警；⑦ 库存变动流水；⑧ 批次隔离与召回；⑨ 渠道可售量计算与补货建议因子。",
    indent=True,
)

doc.para(
    "不在本模块范围（严格隔离，不设计非本模块业务）：商品主数据与定价（ART）、采购单与供应商与验收"
    "（PUR）、门店档案与陈列位（STORE）、线上渠道分配与下架同步（OMP）、订单与履约（OMS）、"
    "支付与对账结算（FIN）、员工与审批中心（employee/SYS）。上述能力本模块只做编排、远程调用与降级，"
    "不持有其数据、不直写其它域数据表。",
    indent=True,
)

doc.para(
    "跨域依赖（Feign 出站）：fci-art 提供 getSku（锁定前校验 SKU 存在且在售，status==3 视为已下架）"
    "与 getNearExpiryDays（临期品类阈值）；fci-employee 提供 checkApproved（按审批主键核验）与 "
    "getApprovalByNo（按审批单号取 ApprovalBrief）；fci-fin 提供 latestCost（报损成本补齐）与 "
    "upsertBatchWaste（批次损耗 BI 宽表上报）；fci-omp 提供 offShelf（停售/召回后渠道下架）与 "
    "channelRatio（渠道分配比例）；fci-pur 提供 getSupplier/getReceipt/getPurchaseOrder（追溯）；"
    "fci-store 提供 brief（调拨门店存在性校验）。所有出站调用均由 StkFeignInnerConfig 挂载内部签名拦截器。",
    indent=True,
)

doc.para(
    "入站事件（RabbitMQ，C-MQ-TRADE@1）：OrderTradeListener 订阅 order.paid（→ deductInventory 扣减）"
    "与 order.cancelled（→ releaseByOrder 整单释放），按 (event_id, consumer) 幂等，失败重试 3 次后转死信。"
    "对外 Feign 契约有二：RemoteInventoryService（lockBatch/deductInventory/releaseByOrder）与 "
    "RemoteStkBatchService（createBatch/stockIn/getInventory/listByStore/replenishFactors），"
    "对应 /inner/stk/** 内部端点。",
    indent=True,
)

doc.para(
    "权限点：控制器以 @PreAuthorize 声明 stk:batch:manage/view、stk:inventory:manage/view、"
    "stk:waste:manage/view、stk:transfer:manage/view、stk:stocktake:manage/view 五组权限；"
    "/inner/stk/** 走内部签名校验，不做业务权限拦截。技术栈与权限口径均以代码为准。",
    indent=True,
)

# ============================================================
# 2 主要业务清单表
# ============================================================
doc.h1("2  主要业务清单")
doc.para(
    "下表汇总本模块主要业务、入口 Controller 与路径、核心 Service 方法、涉及的核心数据表与主要错误码，"
    "作为第 3 章设计图的索引。错误码均为代码中实际抛出的字符串码或 ErrorCode 枚举；表中以斜杠分隔同一"
    "业务的多个分支。",
    indent=True,
)

biz_rows = [
    ["批次台账管理", "BatchController(/batches)：POST、GET /{id}、GET", "BatchServiceImpl.create/getById/listByStore/listBySkuAndStore", "stk_batch", "COMMON_400(批次号已存在)/COMMON_404"],
    ["库存汇总查询", "InventoryController(/inventories)：POST、GET /{id}、GET、GET /detail", "InventoryServiceImpl.create/getById/getBySkuAndStore/listByStore", "stk_inventory", "COMMON_400/COMMON_404"],
    ["库存汇总详情", "GET /inventories/detail", "InventoryServiceImpl.getBySkuAndStore", "stk_inventory", "—"],
    ["锁定/扣减/释放", "StockContractController(/contract)＋InnerStkController(/inner/stk/**)", "StockContractServiceImpl.lockInventory/deductInventory/releaseByOrder", "stk_batch/stk_inventory_lock/stk_inventory_log/stk_inventory", "COMMON_400/INV_001/INV_002/INV_003"],
    ["领域锁定 CRUD", "InventoryLockController(/inventory-locks)", "InventoryLockServiceImpl.create/getById/listByBatch/listByStoreAndStatus", "stk_inventory_lock/stk_batch", "COMMON_400/COMMON_404"],
    ["渠道可售量", "GET /contract/inventory/sellable", "StockContractServiceImpl.calcSellable", "stk_inventory(＋OMP channelRatio)", "—"],
    ["报损与转制", "StockContractController /waste；WasteRecordController(/waste-records)", "StockContractServiceImpl.recordWaste；WasteRecordServiceImpl.create", "stk_waste_record/stk_batch/stk_inventory_log", "STK_001/STK_002/INV_006/COMMON_400/COMMON_404"],
    ["临期扫描/效期刷新", "GET /contract/batches/near-expiry、POST /contract/batches/refresh-remaining-days", "BatchLifecycleServiceImpl.scanNearExpiry/refreshRemainingDays", "stk_batch", "—"],
    ["批次追溯/停售", "GET /contract/batches/{batchNo}/trace、POST /contract/batches/{batchNo}/stop-sale", "BatchLifecycleServiceImpl.traceBatch/listAffectedOrders/markStopSale", "stk_batch/stk_inventory_lock", "BAT_001/BAT_002"],
    ["调拨工作流", "StockContractController /contract/transfers、/{transferNo}/approve|ship|receive|diff", "TransferWorkflowServiceImpl.applyTransfer/approve/ship/receive/handleDiff", "stk_transfer_order/stk_transfer_item/stk_batch/stk_waste_record", "TRF_001~TRF_006/COMMON_401/COMMON_404/COMMON_409"],
    ["调拨单 CRUD", "TransferOrderController(/transfer-orders)", "TransferOrderServiceImpl.create/getById/listByFromStore/listByStatus", "stk_transfer_order/stk_transfer_item", "COMMON_400/COMMON_404"],
    ["盘点单", "StocktakeController(/stocktakes)：POST、GET /{id}、GET、GET /by-status", "StocktakeServiceImpl.create/getById/listByStore/listByStatus", "stk_stocktake/stk_stocktake_item/stk_batch", "COMMON_400/COMMON_404"],
    ["批次召回", "RecallController(/recalls)：POST、GET、GET /{recallNo}、POST /{recallNo}/status", "RecallServiceImpl.create/list/getByNo/advance", "stk_recall/stk_batch_freeze/stk_batch", "COMMON_400/COMMON_404/COMMON_409"],
    ["冷链监控", "ColdChainController(/cold-chain-records、/cold-chain-alerts)", "ColdChainServiceImpl.createRecord/listRecords/listAlerts", "stk_cold_chain_record", "—"],
    ["库存流水", "InventoryLogController(/inventory-logs)：POST、GET、GET /by-sku", "InventoryLogServiceImpl.create/listBySku/listByStore", "stk_inventory_log/stk_batch", "COMMON_404"],
    ["内部契约", "InnerStkController(/inner/stk/**)", "StockContractServiceImpl/BatchLifecycleServiceImpl：createBatchForReceipt/stockInFromReceipt/buildReplenishFactors", "stk_batch/stk_inventory/stk_inventory_log", "COMMON_404/COMMON_400"],
]
doc.table(
    ["业务", "入口 Controller（路径）", "核心 Service 方法", "核心表", "主要错误码"],
    biz_rows,
    widths=[0.95, 2.0, 2.2, 1.5, 1.55],
    font_size=8,
)

# ============================================================
# 3 各业务设计图与说明
# ============================================================
doc.h1("3  各业务设计图与说明")
doc.para(
    "本章按业务给出 10 张设计图，每张图严格依据 fci-stk-core 现有代码绘制，图后说明关键流程、分支、"
    "状态迁移与边界条件，并引用真实类名.方法名。凡代码未实现的分支，均在图与文字中标注为“未实现/降级”，"
    "不做臆测性设计。",
    indent=True,
)

doc.h2("3.1  储鲜与损耗管控域用例图")
doc.figure(
    p("01_用例图.png"), "图 3-1  fci-stk 储鲜与损耗管控域用例图",
    [
        "按控制器路由与 @PreAuthorize 权限点梳理五类参与者：门店仓管/理货员（查询库存、报损、冷链采集、"
        "流水）、店长/值班经理（批次台账、锁定、报损、追溯、临期、停售、召回、调拨、盘点）、采购/总部运营"
        "（可售量、临期、调拨）、订单域 fci-oms（经 /inner 或 /contract 锁定/扣减/释放、召回）、以及"
        "其它微服务（fci-pur 验收生成批次、fci-store/fci-omp 查可用量、fci-art/fci-fin 批次汇总与损耗）。"
        "用例边界与错误码在第 6 章逐条列出。",
    ],
)

doc.h2("3.2  库存锁定与近效期分摊时序图")
doc.figure(
    p("02_锁库分摊时序图.png"), "图 3-2  库存锁定与近效期分摊时序图",
    [
        "入口为 InnerStkController.lockBatch / StockContractController.lock，均转调 StockContractServiceImpl.lockInventory。"
        "方法先做参数校验（skuId、storeId、quantity>0、orderId 非空），不满足抛 COMMON_400“锁定参数不完整”；"
        "随后 validateSkuOnSale 调 fci-art getSku：SKU 不存在或 status==3（已下架）抛 INV_002，远程异常则告警降级放行。",
        "候选批次由三次查询合并而来——status=0（在库）、1（临期）、2（折价中），均按 remainingDays 升序（BR-11 近效期优先），"
        "体现“锁定即按批次分摊”。对每个批次取 take=min(batch.available, remaining)，将 batch.available 减 take、"
        "batch.locked 加 take，新建 TInventoryLock（status=0 锁定中，releaseTime=now+10min，BR-16），并写库存流水 "
        "changeType=3（锁定）。循环结束若 remaining 仍大于 0，则抛 INV_001“库存不足”整单回滚（BR-03 宁可少卖）。",
        "全部分摊成功后调用 InventoryQtyAdjuster.adjust(skuId,storeId,0,+quantity,0)，把请求量累加到库存汇总 frozen_qty，"
        "available 由 shelf−frozen 重算。边界：本实现“锁定即扣批次可售量”，批次维度可用量当场减少，"
        "与权威契约“锁定只冻结、不扣减”的措辞不同，详见第 4 章核对。",
    ],
)

doc.h2("3.3  扣减与释放时序图（交易事件驱动）")
doc.figure(
    p("03_扣减释放时序图.png"), "图 3-3  扣减与释放时序图（RabbitMQ 消费）",
    [
        "order.paid 由 OrderTradeListener.onOrderPaid 消费，先经 TradeEventConsumeService.beginConsume 以 "
        "(event_id, consumer) 幂等键抢占，已成功消费则直接 ack 跳过。随后按订单号解析 orderId，若无 status=0 的锁定记录"
        "则告警 ack（幂等跳过）；否则调用 StockContractServiceImpl.deductInventory：逐条锁定把 batch.locked 减量、"
        "batch.sold 增量，当 available==0 且 locked==0 时置批次 status=4（已清）；汇总层面 adjust(-qty,-qty,0) 使在架与冻结同减，"
        "写流水 changeType=2（销售扣减），锁定记录置 status=1（已扣减）、deductedQty 回写。",
        "order.cancelled 由 onOrderCancelled 消费，调用 releaseByOrder：逐条 status=0 的锁定把 batch.locked 减量、"
        "batch.available 增量，汇总 adjust(0,-qty,0) 使冻结量回落，写流水 changeType=4（释放），锁定置 status=2（已释放）并记 releaseReason，"
        "返回释放行数。边界：deductInventory 若被直接调用且无锁定记录，抛 INV_003；监听器内已前置判断并跳过以避免误报。"
        "消费失败 markFailure 累计重试，retries<3 用 basicNack(requeue=true) 重投，否则 basicNack(requeue=false) 转死信。",
    ],
)

doc.h2("3.4  调拨工作流时序图")
doc.figure(
    p("04_调拨工作流时序图.png"), "图 3-4  调拨工作流时序图",
    [
        "applyTransfer：申请人口取自 OperatorContext（为空抛 COMMON_401），先经 fci-store brief 校验调出/调入门店存在"
        "（不存在抛 TRF_004“调拨门店不存在”）；逐条明细校验 batch.available<applyQty 抛 TRF_001“可调量不足”，"
        "deadline 早于 batch.expireDate 抛 TRF_002“效期不允许调拨”；建单 status=1（审批中），approvalId 固定置 null。",
        "approve：状态必须为 1（否则 COMMON_409），审批人为空抛 COMMON_400；pass 时向 fci-employee checkApproved(approvalId)，"
        "因申请时 approvalId 恒为空，queryApprovalPassed 返回 null 并降级“仅状态机”，最终 status=pass?2（待出库）:7（已驳回）。",
        "ship：状态必须为 2（否则 TRF_004“状态不允许出库”），逐条把调出批次 available 减 applyQty，汇总调出店 shelf−outQty、"
        "调入店 inTransit＋outQty，写流水 changeType=6（调拨出），单据置 status=3（在途）并累计 totalOutQty。"
        "receive：状态必须为 3（否则 COMMON_409），actual=receivedQty 缺省 totalOutQty，actual>expected 抛 TRF_005"
        "“实收超过实发”；按相同批次号跨店查找或新建 targetBatch 并累加 actual，汇总调入店 shelf＋actual、inTransit−actual，"
        "写流水 changeType=5（调拨入），diff=expected−actual，status=diff>0?5（差异处理中）:4（已入库）。",
        "handleDiff：状态必须为 5（否则 TRF_006），diff>0（短少）时记报损明细 waste_type=4（运损）并冲销在途差额，"
        "diff<0（盘盈）时回补在架库存，最终置 status=6（已关闭）。边界：同一 TRF_004 码既用于“门店不存在”又用于"
        "“状态不允许出库”，属代码复用，见第 4 章。",
    ],
)

doc.h2("3.5  报损入账活动图")
doc.figure(
    p("05_报损入账活动图.png"), "图 3-5  报损入账活动图（StockContractServiceImpl.recordWaste）",
    [
        "审批解析 resolveApprovalId：approvalId 非空时调 checkApproved，结果为 FALSE 抛 INV_006“报损审批未通过”，"
        "null（跨域不可达）降级放行；approvalId 为空时若 approvalNo 非空则 getApprovalByNo，取不到审批单抛 STK_001"
        "“审批单不存在或不可用”，approveResult≠1 抛 INV_006；两者皆空抛 STK_001“报损未经审批”。",
        "随后要求 batchId 非空（否则 COMMON_400“报损必须关联批次”），加载批次（不存在 COMMON_404），"
        "当 batch.available<wasteQty 抛 STK_002“损耗量超过批次在库量”。成本 unitCost 优先取 batch.costPrice，"
        "缺失时降级取 fci-fin latestCost（失败按 null 处理）。写库时 batch.available 减 wasteQty、wasteQty 累加，"
        "当 available==0 且 locked==0 时置 status=5（已报损）；汇总 adjust 使在架减 wasteQty；wasteAmount=wasteQty×unitCost（HALF_UP 两位）；"
        "落 TWasteRecord(handleStatus=0)，写流水 changeType=7，并调用 fci-fin upsertBatchWaste 上报（失败仅告警不阻断），最终返回 record.id。",
        "边界：另有一条独立入口 WasteRecordController → WasteRecordServiceImpl.create，不校验审批、不联动汇总与流水，"
        "仅做批次号去重（COMMON_400）、wasteQty>0 与可用量校验（COMMON_400“批次可用量不足”），返回记录 id。"
        "两条入口语义不同，设计以代码为准并在第 4 章注明。",
    ],
)

doc.h2("3.6  批次隔离与召回活动图")
doc.figure(
    p("06_批次召回活动图.png"), "图 3-6  批次隔离与召回活动图（RecallServiceImpl）",
    [
        "create：resolveBatch 支持按 batchId 优先、否则按 batchNo 定位批次，两者皆空抛 COMMON_400，批次不存在抛 COMMON_404；"
        "再调用 batchLifecycleService.listAffectedOrders(batchNo).size() 统计受影响订单数（异常降级为 0）；新建 TRecall "
        "status=0（待处理）；遍历 findAllByBatchNo 取同批次号跨门店的全部批次，逐一置 status=3（停售）并各写一条 TBatchFreeze"
        "（freeze_status=1 冻结中）。",
        "advance 状态机：0 待处理→1 处理中（仅允许 from=0）→2 已完成（仅允许 from=1）；任意未终结状态（≠3）可→3 已关闭；"
        "其余迁移一律抛 COMMON_409。边界：代码未定义召回“解冻”出口，冻结记录仅登记不回收，设计以代码为准。",
    ],
)

doc.h2("3.7  调拨流转泳道图")
doc.figure(
    p("07_调拨流转泳道图.png"), "图 3-7  调拨流转泳道图",
    [
        "以调出方门店、库存汇总、调入方门店、差异处理、系统单据五条泳道呈现调拨全链路：调出方发起申请（状态=1）"
        "与审批通过（状态=2 待出库）后执行 ship 出库，批次 available 扣减并写流水 type=6；库存汇总泳道体现调出店在架减少、"
        "调入店在途增加；调入方 receive 收货，实收>实发即 TRF_005 拒收，否则同批次号跨店入库、流水 type=5，"
        "汇总调入店在架增加、在途减少；存在短少时进入差异处理并记报损（type=4 运损）冲销在途差额，无差异直接状态=4 已入库，"
        "差异处置后状态=6 已关闭。",
    ],
)

doc.h2("3.8  日终效期刷新与临期扫描活动图")
doc.figure(
    p("08_日终效期刷新与临期扫描活动图.png"), "图 3-8  日终效期刷新与临期扫描活动图",
    [
        "refreshRemainingDays：遍历 findAll 批次，跳过 status=3（停售）；重算 remaining=expireDate−today、"
        "flag=remaining<=3?1:0，当值发生变化时更新 remaining_days 与 near_expiry_flag，若 flag=1 且原 status=0 则置 status=1（临期）；"
        "返回更新条数。注意：阈值固定为 3 天，且代码不会把过期批次自动置停售（与契约“过期转停售”不同）。",
        "scanNearExpiry：遍历门店批次（按到期日升序），仅对 status∈{0,1} 的批次以 resolveNearExpiryDays(skuId) 动态取阈值"
        "（调 fci-art getNearExpiryDays，取不到或≤0 时回退默认 3 天），remaining<=threshold 者加入结果返回 BatchSummaryVO 列表。"
        "边界：动态阈值按 SKU 维度兜底查询（批次未持久化 categoryId），与文档“按品类 t_category.near_expiry_days”口径不同。",
    ],
)

doc.h2("3.9  批次状态机")
doc.figure(
    p("09_批次状态机.png"), "图 3-9  批次状态机（stk_batch.status）",
    [
        "状态取值以代码为准：0 在库、1 临期、2 折价中、3 停售、4 已清、5 已报损。初始态：验收生成批次（createBatchForReceipt / "
        "BatchServiceImpl.create）落 status=0。0→1 由 refreshRemainingDays 在 flag=1 且原 status=0 时触发；"
        "0/1/2→3 由 markStopSale 或召回（RecallServiceImpl）触发；0/1/2→4 由 deductInventory 在 available=0 且 locked=0 时置位；"
        "0/1→5 由 recordWaste 在 available=0 且 locked=0 时置位。",
        "重要边界：状态 2（折价中）在本域无写入点，仅由 ART/Pricing 外部驱动，lockInventory 分摊时把 status=2 作为可售候选；"
        "状态 3（停售）代码中无自动流转出口，属终态式冻结，已锁定未扣减量需经 releaseByOrder 逐单释放；"
        "代码未实现集中式 BatchStateMachine，状态迁移分散在各 Service 内，见第 4 章核对。",
    ],
)

doc.h2("3.10  领域类图")
doc.figure(
    p("10_领域类图.png"), "图 3-10  fci-stk 领域类图",
    [
        "上半部分为 12 个 JPA 实体（stk_* 表），标注关键字段：TBatch 聚合 TInventoryLock、TInventoryLog、TTransferItem、"
        "TStocktakeItem、TWasteRecord（一对多）；TTransferOrder 聚合 TTransferItem、TStocktake 聚合 TStocktakeItem、"
        "TRecall 聚合 TBatchFreeze（一对多）；TInventory、TColdChainRecord 为独立聚合。下半部分为契约服务接口与实现："
        "StockContractService/Impl、BatchLifecycleService/Impl、TransferWorkflowService/Impl，以及 InventoryQtyAdjuster（汇总增量调整器）、"
        "OrderTradeListener（交易事件消费）、RecallServiceImpl、StocktakeServiceImpl。字段类型、表名与代码实体逐一对应。",
    ],
)

# ============================================================
# 4 一致性核对
# ============================================================
doc.h1("4  「设计文档 vs 代码」一致性核对")
doc.para(
    "下表逐条比对权威设计文档（需求规格说明书、系统设计说明书、接口契约 InventoryService/BatchService/TransferService、"
    "91_错误码字典、92_REST 接口一览）与 fci-stk-core 现有代码，标注是否一致，并给出以代码为准的修正说明。"
    "重点覆盖批次状态机、锁库/扣减/释放、调拨双阶段、盘点差异、报损审批、临期预警、错误码与 REST 路径。",
    indent=True,
)

chk_rows = [
    ["表前缀命名", "契约用 t_batch/t_inventory/t_inventory_lock/t_inventory_log/t_transfer_order 等", "实体 @Table 统一为 stk_batch/stk_inventory/stk_inventory_lock/stk_inventory_log/stk_transfer_order/stk_transfer_item/stk_stocktake/stk_stocktake_item/stk_waste_record/stk_cold_chain_record/stk_recall/stk_batch_freeze", "否", "以代码为准统一 stk_ 前缀，共 12 张业务表"],
    ["锁定口径", "契约：lockInventory 只 frozen_qty+=qty，available_qty 不变（锁定只冻结不扣减）", "lockInventory：batch.available 减 take、batch.locked 加 take（当场扣批次可售量），汇总 frozen_qty 加请求量", "否", "代码“锁定即扣批次可售量”，批次可用量当场下降；汇总口径仍 shelf−frozen"],
    ["扣减口径", "契约：shelf_qty-=qty、frozen_qty-=qty，批次 sold+=qty、available-=qty", "deductInventory：batch.locked-=qty、sold+=qty；汇总 adjust(-qty,-qty)；available 已在锁定时扣减", "部分一致", "批次维度锁定时已扣 available，故扣减只减 locked、增 sold；汇总在架与冻结同减"],
    ["释放口径", "契约：frozen_qty-=qty，available 回升，锁定 status→2", "releaseByOrder：batch.locked-=qty、available+=qty；汇总 adjust(0,-qty)；流水 type=4", "基本一致", "释放使批次可用量回升、汇总冻结回落"],
    ["调拨审批是否锁库", "契约：approve 通过后锁定调出方批次（写 t_inventory_lock，ref_type='TRANSFER'）", "approve 仅置 status=2 待出库，不写锁定记录；且 approvalId 恒为 null 走降级", "否", "代码审批不锁库，防超卖依赖 ship 时扣 available；审批校验降级为仅状态机"],
    ["调拨 ship/receive 联动", "契约：ship 扣 shelf、增 in_transit；receive 增调入方库存、改批次归属门店", "ship：调出 batch.available-=applyQty，汇总调出 shelf-/调入 inTransit+；receive：同批次号跨店新建/累加 targetBatch，汇总调入 shelf+/inTransit-", "基本一致", "批次归属以“同批次号跨店新建批次行”实现，不直接改 store_id"],
    ["调拨差异记账", "契约：handleDiff 差异转报损或索赔/调整入库，status→6", "handleDiff：diff=应发-实收，>0 记报损 waste_type=4 运损并冲销在途，<0 回补在架，status→6", "部分一致", "代码仅实现报损/盘盈回补，未实现索赔/追查等 handleType 分支的独立记账"],
    ["报损审批", "契约：recordWaste 前置 approvalId 指向 approve_result=1，未审批 STK_001", "recordWaste 支持 approvalId（checkApproved）与 approvalNo（getApprovalByNo）双入口；未审批 STK_001，未通过 INV_006", "部分一致", "代码新增 approvalNo 解析与 INV_006 码；另一入口 /waste-records 完全不校验审批"],
    ["报损返回与错误码", "契约：recordWaste 返回 wasteNo(String)，STK_001/STK_002/ART_009", "recordWaste 返回 record.id(Long)；超在库 STK_002；审批未通过 INV_006（契约未定义该码）；成本失败降级 null", "否", "返回 Long 而非 wasteNo；新增 INV_006，未使用 ART_009"],
    ["批次状态机", "契约：0→1→2→3 停售→4 已清→5 已报损，集中 BatchStateMachine；过期自动停售", "refreshRemainingDays 仅 0→1；不自动停售过期批次；4/5 由 deduct/recordWaste 在 available=0&&locked=0 时置；无集中状态机", "否", "无自动过期停售与集中状态机；status 2 无本域写入点"],
    ["临期阈值来源", "契约：取 t_category.near_expiry_days（品类）", "scanNearExpiry 调 fci-art getNearExpiryDays(skuId) 动态取，失败回退 3 天；refreshRemainingDays 固定 3 天", "部分一致", "以 SKU 维度兜底，未持久化 categoryId；刷新任务用固定阈值"],
    ["lockBatch 错误码", "契约：lockBatch 用 INV_005 批次可用量不足、INV_006 批次已停售", "lockInventory 用 INV_001 库存不足、INV_002 SKU 不存在/已下架；未使用 INV_005/INV_006", "否", "近效期分摊不足以 INV_001 兜底，不区分 INV_005"],
    ["盘点差异回写", "契约/常识：盘点差异可回写库存或转报损", "StocktakeServiceImpl.create 仅核算 diffQty=real−book 与 diffAmount，不回写库存、不写流水，且无提交/复核端点", "否", "盘点为纯核算，库存调整不在本入口实现"],
    ["召回能力", "契约仅 traceBatch/listAffectedOrders，无召回任务表与状态机", "新增 stk_recall/stk_batch_freeze 与 RecallServiceImpl，召回状态机 0→1→2／→3", "扩展", "代码在契约外新增召回闭环，属能力扩展，不冲突"],
    ["REST 路径前缀", "92_REST 一览统一 /api/v1，动作用 :action 冒号子路径", "代码无 /api/v1 前缀，使用 /batches、/contract/...、/inner/stk/... 与 /{no}/approve 等斜杠子路径", "否", "以代码为准：资源路径见第 6 章，未加版本前缀"],
    ["库存汇总写入", "BatchService 契约：本服务不碰库存汇总表，仅 InventoryService 写", "lock/deduct/release/waste/ship/receive 均经 InventoryQtyAdjuster 联动 stk_inventory（行不存在默认跳过）", "否", "代码将汇总联动收口到 InventoryQtyAdjuster，多处业务共享"],
]
doc.table(
    ["设计点", "设计文档口径", "代码实际", "是否一致", "以代码为准的修正说明"],
    chk_rows,
    widths=[1.05, 1.75, 1.85, 0.6, 1.75],
    font_size=7.5,
)
doc.para(
    "核对结论：本模块“锁定分摊、扣减释放、调拨双阶段、报损审批、批次追溯、临期扫描”等核心能力均有代码落地；"
    "主要偏差点集中在四类——（1）命名口径（t_ 前缀→stk_ 前缀）；（2）锁库/扣减语义（锁定即扣批次可售量）；"
    "（3）跨域联动与审批降级（审批不锁库、approvalId 为空降级、报损双入口）；（4）状态机落地（无集中 BatchStateMachine、"
    "无过期自动停售）。上述偏差均已在图中按代码真实行为体现，未做超出代码的臆测设计。",
    indent=True,
)

# ============================================================
# 5 类图与数据模型
# ============================================================
doc.h1("5  类图与数据模型")
doc.h2("5.1  领域类图")
doc.para(
    "领域类图见图 3-10。实体层 12 个 JPA 类与 stk_* 表一一对应，服务层为三个契约接口（StockContractService、"
    "BatchLifecycleService、TransferWorkflowService）及其 Impl，配合 InventoryQtyAdjuster（库存汇总增量调整器）与 "
    "OrderTradeListener（交易事件消费）构成核心。实体间关系：TBatch 为聚合根，锁定、流水、调拨明细、盘点明细、报损记录均"
    "以 batch 外键关联；TTransferOrder/TStocktake/TRecall 分别为调拨、盘点、召回的聚合根。",
    indent=True,
)

doc.h2("5.2  数据表清单（12 张）")
doc.para(
    "库 fci-retail，DDL 权威文件 docs/ddl/ddl-adjusted.sql 与 docs/ddl/fci_stk_inv_ext.sql。"
    "实体物理列名依赖 JPA 默认策略（驼峰转下划线）。审计口径：多数表继承 AuditEntity（含 create_time/update_time/is_deleted），"
    "stk_inventory_log 继承 CreateOnlyEntity（仅插入，无 update_time/is_deleted）。",
    indent=True,
)
ddl_rows = [
    ["1", "stk_batch", "库存批次（效期与追溯主键）", "uk_batch_batch_no(batch_no)；idx_batch_pick(sku_id,store_id,remaining_days)"],
    ["2", "stk_inventory", "库存汇总（SKU×门店）", "uk_inventory_sku_store(sku_id,store_id)；idx_inventory_store(store_id,warn_flag)"],
    ["3", "stk_inventory_lock", "库存锁定与释放记录", "uk_inventory_lock_lock_no(lock_no)；idx_lock_order/idx_lock_timeout/idx_lock_batch"],
    ["4", "stk_inventory_log", "库存变动流水（审计与 BI）", "idx_log_sku_time / idx_log_ref / idx_log_store_time"],
    ["5", "stk_transfer_order", "库存调拨单", "uk_transfer_order_transfer_no(transfer_no)；idx_transfer_from/to/status"],
    ["6", "stk_transfer_item", "调拨明细（按批次）", "uk_transfer_batch(transfer_id,batch_id)；fk_transfer_item_batch_id"],
    ["7", "stk_stocktake", "盘点单", "uk_stocktake_stocktake_no(stocktake_no)；idx_stocktake_store/status"],
    ["8", "stk_stocktake_item", "盘点明细", "uk_stocktake_batch(stocktake_id,batch_id)；fk_stocktake_item_stocktake_id"],
    ["9", "stk_waste_record", "报损与转制果切记录", "uk_waste_record_waste_no(waste_no)；idx_waste_store_time/idx_waste_batch"],
    ["10", "stk_cold_chain_record", "冷链温湿度采集记录", "idx_cold_store_time / idx_cold_alert / idx_cold_batch"],
    ["11", "stk_recall", "批次召回任务", "uk_recall_no(recall_no)；idx_recall_store_status / idx_recall_batch"],
    ["12", "stk_batch_freeze", "批次冻结记录", "idx_freeze_batch / idx_freeze_recall"],
]
doc.table(["#", "表名", "中文", "关键唯一键/索引"], ddl_rows, widths=[0.4, 1.9, 2.0, 2.7], font_size=8)
doc.para(
    "辅助表：t_trade_event_consume（交易事件消费幂等表，字段 event_id/consumer/event_type/order_no/consume_status/"
    "retry_count/error_msg/consume_time，唯一键 (event_id, consumer)）用于 OrderTradeListener 幂等消费，非 stk_ 业务表。",
    indent=True,
)

# ============================================================
# 6 接口与错误码对照
# ============================================================
doc.h1("6  接口与错误码对照")

doc.h2("6.1  动作端点（REST，StockContractController / InnerStkController）")
act_rows = [
    ["1", "POST", "/contract/inventory/lock", "List<LockResult>", "StockContractServiceImpl.lockInventory", "COMMON_400/INV_001/INV_002"],
    ["2", "POST", "/contract/inventory/deduct", "Void", "StockContractServiceImpl.deductInventory", "INV_003"],
    ["3", "POST", "/contract/inventory/release", "Integer", "StockContractServiceImpl.releaseByOrder", "—(幂等返回0)"],
    ["4", "GET", "/contract/inventory/sellable", "BigDecimal", "StockContractServiceImpl.calcSellable", "—"],
    ["5", "POST", "/contract/waste", "Long", "StockContractServiceImpl.recordWaste", "STK_001/STK_002/INV_006/COMMON_400/COMMON_404"],
    ["6", "GET", "/contract/batches", "List<BatchSummaryVO>", "BatchLifecycleServiceImpl.listByExpiry", "—"],
    ["7", "GET", "/contract/batches/near-expiry", "List<BatchSummaryVO>", "BatchLifecycleServiceImpl.scanNearExpiry", "—"],
    ["8", "POST", "/contract/batches/refresh-remaining-days", "Integer", "BatchLifecycleServiceImpl.refreshRemainingDays", "—"],
    ["9", "GET", "/contract/batches/{batchNo}/trace", "BatchTraceVO", "BatchLifecycleServiceImpl.traceBatch", "BAT_001/COMMON_400"],
    ["10", "GET", "/contract/batches/{batchNo}/affected-orders", "List<Long>", "BatchLifecycleServiceImpl.listAffectedOrders", "BAT_001"],
    ["11", "POST", "/contract/batches/{batchNo}/stop-sale", "Void", "BatchLifecycleServiceImpl.markStopSale", "BAT_001/BAT_002"],
    ["12", "POST", "/contract/transfers", "String", "TransferWorkflowServiceImpl.applyTransfer", "TRF_001/TRF_002/TRF_004/COMMON_401/COMMON_404"],
    ["13", "POST", "/contract/transfers/{transferNo}/approve", "Void", "TransferWorkflowServiceImpl.approve", "COMMON_400/COMMON_409/TRF_003"],
    ["14", "POST", "/contract/transfers/{transferNo}/ship", "Void", "TransferWorkflowServiceImpl.ship", "TRF_004"],
    ["15", "POST", "/contract/transfers/{transferNo}/receive", "Void", "TransferWorkflowServiceImpl.receive", "COMMON_409/TRF_005"],
    ["16", "POST", "/contract/transfers/{transferNo}/diff", "Void", "TransferWorkflowServiceImpl.handleDiff", "TRF_006"],
]
doc.table(["#", "方法", "路径", "出参", "服务方法", "主要错误码"], act_rows,
          widths=[0.35, 0.55, 2.25, 1.05, 1.95, 1.65], font_size=7.5)

doc.h2("6.2  管理端 CRUD 与内部 Feign 端点")
doc.para(
    "管理端资源 CRUD（均带 @PreAuthorize）：/batches（新增/详情/按门店或SKU查询）、/inventories（初始化/详情/按门店/按SKU×门店）、"
    "/inventory-locks（创建锁定/详情/按门店与状态/by-batch）、/inventory-logs（记录/按门店类型/按SKU）、"
    "/transfer-orders（创建/详情/按调出门店/by-status）、/stocktakes（创建/详情/按门店/by-status）、"
    "/waste-records（创建/详情/按门店与类型）、/recalls（创建/列表/详情/推进状态）、"
    "/cold-chain-records（采集/查询）、/cold-chain-alerts（告警查询）。",
    indent=True,
)
doc.para(
    "内部 Feign 端点（/inner/stk/**，实现 RemoteStkBatchService 与 RemoteInventoryService）："
    "POST /inner/stk/batch/create（createBatchForReceipt，验收生成批次）、POST /inner/stk/batch/stock-in（stockInFromReceipt，"
    "批次入库写流水 type=1）、GET /inner/stk/inventory（skuId×storeId 汇总 Map）、GET /inner/stk/inventory/by-store、"
    "GET /inner/stk/replenish-factors（buildReplenishFactors 补货因子）、GET /inner/stk/available（可用量）、"
    "GET /inner/stk/batches/summary（listByExpiry 批次汇总）、GET /inner/stk/sku/{skuId}/locked-qty（锁定中汇总）、"
    "GET /inner/stk/batches/{batchId}（批次详情）、POST /inner/stk/batches/lock、POST /inner/stk/inventory/deduct、"
    "POST /inner/stk/inventory/release。返回壳统一 ApiResult（部分查询为裸 JSON）。",
    indent=True,
)

doc.h2("6.3  错误码对照（STK_ 及本模块相关码段）")
doc.para(
    "下表逐条列出本模块代码实际抛出或使用的错误码、含义与真实触发点。前缀码段依据 91_错误码字典：INV_/BAT_/TRF_/STK_ 为本域，"
    "COMMON_ 为通用。",
    indent=True,
)
err_rows = [
    ["STK_001", "报损未审批", "StockContractServiceImpl.resolveApprovalId：approvalNo 取不到审批单 / approvalId 与 approvalNo 均空"],
    ["STK_002", "损耗量超过在库量", "StockContractServiceImpl.recordWaste：batch.available < wasteQty"],
    ["INV_001", "库存不足", "StockContractServiceImpl.lockInventory：分摊后 remaining>0 整单回滚"],
    ["INV_002", "SKU 不存在或已下架", "StockContractServiceImpl.validateSkuOnSale：getSku 为空或 status==3"],
    ["INV_003", "锁定记录不存在", "StockContractServiceImpl.deductInventory：按 orderId 无 status=0 锁定记录"],
    ["INV_006", "报损审批未通过", "StockContractServiceImpl.resolveApprovalId：checkApproved=FALSE 或 approveResult≠1（契约未定义，代码新增）"],
    ["BAT_001", "批次不存在", "BatchLifecycleServiceImpl.traceBatch/listAffectedOrders/markStopSale：findByBatchNo 未命中"],
    ["BAT_002", "批次状态不允许停售", "BatchLifecycleServiceImpl.markStopSale：status 不属于 {0,1,2}"],
    ["TRF_001", "可调量不足", "TransferWorkflowServiceImpl.applyTransfer：batch.available < applyQty"],
    ["TRF_002", "效期不允许调拨", "TransferWorkflowServiceImpl.applyTransfer：deadline 早于 batch.expireDate"],
    ["TRF_003", "调拨审批未通过", "TransferWorkflowServiceImpl.approve：queryApprovalPassed=FALSE"],
    ["TRF_004", "门店不存在/状态不允许出库", "TransferWorkflowServiceImpl.requireStore(门店不存在) 与 ship(status≠2) 复用"],
    ["TRF_005", "实收超过实发", "TransferWorkflowServiceImpl.receive：actual > expected(totalOutQty)"],
    ["TRF_006", "差异不允许处理", "TransferWorkflowServiceImpl.handleDiff：status≠5"],
    ["COMMON_400", "参数校验失败", "多处：锁定参数不完整/报损必须关联批次/盘点或报损单号已存在/召回目标状态为空等"],
    ["COMMON_401", "未认证", "TransferWorkflowServiceImpl.applyTransfer：OperatorContext 无当前员工"],
    ["COMMON_404", "资源不存在", "多处：批次/调拨单/库存汇总/锁定记录/盘点单/报损记录不存在"],
    ["COMMON_409", "数据冲突/状态不允许", "TransferWorkflowServiceImpl.approve/receive、RecallServiceImpl.advance 状态不满足"],
]
doc.table(["错误码", "含义", "真实触发点（类.方法：条件）"], err_rows, widths=[1.1, 1.7, 5.25], font_size=7.5)

doc.h2("6.4  跨域依赖与降级")
cross_rows = [
    ["fci-art", "getSku / getNearExpiryDays", "锁定前校验在售/临期阈值", "getSku 远程异常降级放行；getNearExpiryDays 失败回退 3 天"],
    ["fci-employee", "checkApproved / getApprovalByNo", "报损、调拨审批核验", "不可达返回 null → 降级（报损遗留原非空判断，调拨仅状态机）"],
    ["fci-fin", "latestCost / upsertBatchWaste", "报损成本补齐 / 批次损耗 BI", "latestCost 失败按 null；upsertBatchWaste 失败仅告警不阻断"],
    ["fci-omp", "channelRatio / offShelf", "可售量比例 / 停售渠道下架", "channelRatio 缺失按 1；offShelf 失败仅记日志"],
    ["fci-pur", "getSupplier/getReceipt/getPurchaseOrder", "批次正反向追溯", "追溯摘要缺失降级为 null"],
    ["fci-store", "brief", "调拨门店存在性校验", "brief 为空抛 TRF_004"],
]
doc.table(["外部模块", "方法与返回", "用途", "降级规则"], cross_rows, widths=[1.1, 2.4, 1.9, 2.65], font_size=8)
doc.para(
    "说明：本章接口路径、出参与错误码均以 fci-stk-core 控制器与服务实现为准；契约文档中的 /api/v1 前缀、WasteCmd/OutLine 等"
    "DTO 名称与本工程实际实现（WasteRecordSaveCmd、路径参数 receivedQty 等）存在差异，已在第 4 章统一说明，不在此重复。",
    indent=True,
)

doc.save(OUT)

# ---------- 统计正文字数（中文为主）----------
try:

    d = Document(OUT)
    total = 0
    for para in d.paragraphs:
        total += len(para.text)
    for tb in d.tables:
        for row in tb.rows:
            for cell in row.cells:
                total += len(cell.text)
    print("CHAR_COUNT(含表格):", total)
except Exception as e:  # noqa: BLE001
    print("count skipped:", e)
print("exists:", os.path.exists(OUT), "size:", os.path.getsize(OUT))