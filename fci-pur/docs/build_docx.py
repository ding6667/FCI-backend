# -*- coding: utf-8 -*-
"""生成 fci-pur（M02 进货与供应商域）《模块设计.docx》。

约束：严格依据 fci-pur-core 现有代码；图仅画真实分支/状态；全部文字黑色/灰色，无蓝色。
"""
import os
import sys

sys.path.insert(0, r"E:/AAAmy/system-design/tools")
from module_doc_template import ModuleDoc

BASE = r"E:/AAAmy/system-design/项目文件夹/fci-backend/fci-pur"
IMG = os.path.join(BASE, "docs", "图")
OUT = os.path.join(BASE, "模块设计.docx")


def fig(name):
    return os.path.join(IMG, name)


md = ModuleDoc(
    "智慧零售全链路BI系统 · 模块设计说明书",
    "模块 M02 ｜ 进货与供应商域 fci-pur（指导书口径 SCM）",
    [
        "服务名：fci-pur ｜ 端口：9301 ｜ 代码基线：fci-pur-core",
        "文档口径：以现有代码实现为准 ｜ 需求映射：REQ-SCM-001~008 ｜ 错误码：PUR_001~007",
        "生成日期：2026-12-23",
    ],
)

# ============================================================
# 1 模块概述与范围
# ============================================================
md.h1("1  模块概述与范围")
md.para("fci-pur（进货与供应商域，模块代号 M02）是果链智联全渠道水果零售系统的供应链采购业务中台，负责把门店与中心仓的补货需求转化为对供应商的采购、验收、退供、结算的完整闭环，是生鲜货源与质量责任的入口。模块以 Spring Cloud 微服务形态交付，采用 fci-pur-api / fci-pur-core 的 Maven 多模块拆分：fci-pur-api 对外发布 Feign 契约（RemotePurchaseService）与跨域传输对象，fci-pur-core 承载控制器、服务实现、实体、仓储与安全装配。服务名 fci-pur，注册于 Nacos（命名空间 fci-dev），服务端口 9301，直连 Swagger 为 http://localhost:9301/swagger-ui.html。", indent=True)
md.para("技术栈：JDK 17、Spring Boot 3.x（spring-boot-starter-web / validation / data-jpa / security / data-redis / actuator）、Spring Data JPA（ddl-auto=none，实体只读映射既有表）、MySQL（统一库 fci_retail，单库多域、不分库分表）、Nacos 服务发现与配置、Spring Cloud OpenFeign（跨域同步调用）、springdoc-openapi（在线契约）、Hutool（字符串与工具）、Lombok。认证采用“网关注入 X-User-* 请求头 + HeaderAuthenticationFilter 转 Spring Security 认证”的无状态模型，接口权限由方法级 @PreAuthorize（如 pur:po:manage、pur:receipt:manage）判定，SecurityFilterChain 全放行后由方法注解收口。", indent=True)
md.para("数据规模：本模块独占 12 张 pur_ 前缀表，全部继承公共审计基类 AuditEntity（createTime、updateTime、isDeleted 逻辑删除）。关键表包括供应商档案 pur_supplier、供应商证照 pur_supplier_certificate、采购订单主表与明细 pur_purchase_order / pur_purchase_order_item、到货验收单与定级明细 pur_goods_receipt / pur_receipt_item、退供索赔 pur_return_claim、供应商对账单与付款 pur_supplier_statement / pur_supplier_payment、询价单与报价 pur_inquiry / pur_inquiry_quote、到货预约 pur_delivery_appointment。实体之间以 Long 标量逻辑外键关联，跨域列（skuId、storeId、batchId、operatorEmpId 等）按契约仅建索引、不建物理外键。", indent=True)
md.para("业务范围（本模块实现）：一、供应商档案与证照：档案建档与修改（编码唯一）、证照台账、证照到期预警、资质校验（BR-09 索证完整性）；二、采购订单：补货建议生成、采购单创建（含供应商资质前置与超额审批校验）、下达、关闭、作废、分页与详情；三、到货验收：索证校验→过磅定级扣重→合格行跨域生成 STK 批次并入库→回写采购单到货进度（BR-02/08/09/12）；四、退供索赔：不合格批次退供单创建与确认，并按金额扣减供应商合作评分；五、供应商对账与付款：期间实收减索赔生成应付、账期到期日推算、账期付款登记与结清；六、询价比价：单 SKU 询价、多供应商报价、价格/账期/时效加权评分定标；七、交付预约：到货时间窗与卸货库位预约及状态流转。", indent=True)
md.para("不在本模块范围（与需求规格说明书一致）：电子秤/打印机等硬件终端驱动，第三方支付渠道清结算，自建物流配送调度，供应链金融与税务申报，门店装修与设备采购，考勤与社保申报等；这些能力由其他子系统或外部服务提供，本模块只做业务编排与降级。同时，本模块不承担库存台账与批次主数据（属 fci-stk）、商品档案与分级标准（属 fci-art）、门店档案（属 fci-store）、员工审批与身份（属 fci-employee）的持久化职责，均以跨域 Feign 调用协作。", indent=True)
md.para("跨域依赖：对外发布 Feign 契约 RemotePurchaseService，提供 getSupplier（供应商摘要，供 fci-stk 批次绑定供应商 BR-12）、checkSupplierQualification（资质校验，当前仅内部自用未见外部直调）、getPurchaseOrder（采购单摘要，供批次追溯 po_id 反查）、getReceipt（验收单摘要含定级明细，供批次追溯 receipt_id 反查）；对内消费 fci-art 的 getSku / listGradeStandards（采购与验收入库时的 SKU 校验、按品类取分级标准）、fci-employee 的 checkApproved（采购单超额审批结论）、fci-stk 的 createBatch / stockIn / listByStore / replenishFactors（验收合格生成批次入库、补货建议取库存与补货因子）、fci-store 的 brief（收货门店存在性校验）。以上跨域调用除门店存在性为硬校验外，其余均采用“不可达即告警降级、不阻断主流程”的策略，容错口径在后续章节标注。", indent=True)

# ============================================================
# 2 主要业务清单
# ============================================================
md.h1("2  主要业务清单")
md.para("下表汇总本模块主要业务、入口控制器与路径、核心服务方法、核心数据表与主要错误码，作为第 3 章设计图与第 6 章接口对照的索引。入口均为 @RestController，路径为控制器 @RequestMapping 与实际方法映射拼接；错误码以 PurConstants 与 ErrorCode 常量为准。", indent=True)
md.table(
    ["业务", "入口 Controller（路径）", "核心 Service 方法", "核心表", "主要错误码"],
    [
        ["供应商档案管理", "SupplierController /suppliers", "SupplierService.save / getById / list", "pur_supplier", "COMMON_404 / COMMON_409"],
        ["供应商证照与预警", "SupplierController /suppliers/certificates、/{id}/certificates、/certificates/expiring", "SupplierService.saveCertificate / listCertificates / listExpiring", "pur_supplier_certificate", "COMMON_404"],
        ["资质校验（BR-09）", "SupplierController /suppliers/{id}/qualification", "SupplierService.checkQualification", "pur_supplier_certificate / pur_supplier", "COMMON_404（返回 VO 不抛业务码）"],
        ["采购单创建/下达/关闭/作废", "PurchaseOrderController /purchase-orders", "PurchaseOrderService.create / release / close / voidPo", "pur_purchase_order / pur_purchase_order_item", "PUR_001 / PUR_002 / PUR_004 / PUR_006 / COMMON_409"],
        ["补货建议", "PurchaseOrderController /purchase-orders/replenish-suggest", "PurchaseOrderService.suggestReplenish", "跨域 fci-stk（只读，不落库）", "COMMON_400"],
        ["到货验收与跨域入库", "GoodsReceiptController /goods-receipts/receive", "GoodsReceiptService.receiveGoods", "pur_goods_receipt / pur_receipt_item", "PUR_004 / PUR_005 / COMMON_400 / COMMON_409"],
        ["询价比价定标", "InquiryController /inquiries", "InquiryService.create / addQuote / award", "pur_inquiry / pur_inquiry_quote", "COMMON_400 / COMMON_404 / COMMON_409"],
        ["退供索赔与评分回写", "ReturnClaimController /return-claims", "ReturnClaimService.create / confirm", "pur_return_claim / pur_supplier", "COMMON_404 / COMMON_409"],
        ["供应商对账", "SupplierStatementController /supplier-statements", "SupplierStatementService.generate / list", "pur_supplier_statement", "COMMON_400 / COMMON_404"],
        ["账期付款", "SupplierStatementController /supplier-statements/{no}:pay", "SupplierStatementService.pay", "pur_supplier_payment / pur_supplier_statement", "COMMON_400 / COMMON_404 / COMMON_409"],
        ["到货预约", "DeliveryAppointmentController /delivery-appointments", "DeliveryAppointmentService.create / confirm / cancel", "pur_delivery_appointment", "COMMON_404 / COMMON_409"],
        ["内部接口（Feign）", "InnerPurchaseController /inner/purchase/*", "SupplierService.checkQualification + 仓储直读摘要", "pur_supplier/purchase_order/goods_receipt/receipt_item", "未命中返回 null，不抛错"],
    ],
    widths=[1.0, 1.85, 1.9, 1.35, 1.35],
)

# ============================================================
# 3 各业务设计图与说明
# ============================================================
md.h1("3  各业务设计图与说明")
md.para("本章按业务逐一给出设计图，共 10 张，涵盖用例图 1 张、时序图 3 张、活动图 3 张、泳道图 1 张、状态机 1 张、类图 1 张（类图见第 5 章）。所有图均依据 fci-pur-core 现有代码绘制，只呈现代码中真实存在的分支、调用与状态迁移；图后文字说明关键流程、分支、状态、边界，并引用真实的类名.方法名。", indent=True)

md.h2("3.1  采购域用例图")
md.figure(fig("01_采购域用例图.png"), "图 3-1  fci-pur 采购域系统用例图", notes=[
    "按控制器与服务方法梳理出四类参与者：采购专员（持有 pur:po:manage / pur:supplier:manage / pur:inquiry:manage / pur:appointment:manage）、验收员/仓管（pur:receipt:manage）、财务/对账员（pur:claim:manage / pur:statement:manage / pur:statement:view）以及其他微服务（经 /inner/purchase/** 内部 Feign 消费）。用例覆盖供应商档案与证照、资质校验、采购单创建（BR-09 资质 + BR-07 审批）、下达/关闭/作废、补货建议、到货验收与跨域建批入库、询价定标、退供索赔与评分回写、对账付款、到货预约及内部摘要接口。参与者的权限点直接对应各控制器方法上的 @PreAuthorize 表达式，未画出代码中不存在的审批流或外部角色。",
])

md.h2("3.2  采购单创建与审批（时序图）")
md.figure(fig("02_采购单创建与审批时序图.png"), "图 3-2  采购单创建与超额审批时序图", notes=[
    "入口 PurchaseOrderController.create 调用 PurchaseOrderServiceImpl.create(PoCreateCmd)。方法先经 SupplierRepository.findBySupplierCode 取供应商，当 coopStatus≠合作中(1) 或 auditStatus≠通过(1) 或主体资质 qualificationExpireDate 早于当日时抛 PUR_001；随后逐明细调用 RemoteArtService.getSku 校验 SKU（异常或非在售仅告警降级，不阻断），累加含税金额 totalAmount 与税额 taxAmount；当入参携带 approvalId 时调用 RemoteEmployeeService.checkApproved，返回 FALSE 抛 PUR_002，返回 null 或调用异常均降级继续；再经 RemoteStoreService.brief 校验收货门店存在，门店为空借用 \"PUR_004\" 抛出；最后通过 OperatorContext.currentEmpId() 取创建人（为空抛 COMMON_401），落库 TPurchaseOrder 与明细。以代码为准：create() 落库状态为 0-草稿，需另调 release() 才转 2-已下达，且创建接口无 Idempotency-Key 入参、未做营业日与行指纹判重，这与契约描述的“创建即已下达 + 幂等判重”存在差异（详见第 4 章）。",
])

md.h2("3.3  到货验收与跨域入库（时序图）")
md.figure(fig("03_到货验收与跨域入库时序图.png"), "图 3-3  到货验收与跨域生成批次入库时序图", notes=[
    "入口 GoodsReceiptController.receiveGoods 调用 GoodsReceiptServiceImpl.receiveGoods(ReceiptCmd)。先取验收人 operatorEmpId（空抛 COMMON_401），再调用 SupplierService.checkQualification(supplierId, null) 做 BR-09 索证校验，!qualified 抛 PUR_004 硬阻断；当 poId 非空时校验采购单状态必须为 2-已下达或 3-部分到货，否则 COMMON_409。逐明细调用 RemoteArtService.getSku / listGradeStandards（异常降级不阻断），按净重=毛重−皮重、合格量=净重−扣重−拒收 计算，若合格量<0 抛 COMMON_400，合格量>0 则组装 BatchCreateCmd。整单合格行数为 0 时置 status=3 整批拒收并落库后抛 PUR_005；否则置 status=1 合格入库或 2 部分拒收，逐合格行调用 RemoteStkBatchService.createBatch 建批次、stockIn（changeType=1，refType=RECEIPT）入库并回填 batchId，最后 writeBackPurchaseOrder 累加 arrivedQty/rejectedQty，按是否全部到齐将采购单置 4-已完成或 3-部分到货。跨域入库失败即整体回滚，保证“无有单无批”的断链。",
])

md.h2("3.4  供应商对账与付款（时序图）")
md.figure(fig("04_供应商对账付款时序图.png"), "图 3-4  供应商对账生成与账期付款时序图", notes=[
    "生成对账 generate：SupplierStatementGenerateCmd 若 periodStart 晚于 periodEnd 抛 COMMON_400；按“供应商+期间起+期间止”查已有对账单则幂等返回；供应商不存在抛 COMMON_404。随后以 GoodsReceiptRepository.findBySupplierIdAndArriveTimeBetween 取期间验收单，仅统计 status∈{1 合格入库,2 部分拒收} 的 totalAmount 汇总为 receiptAmount；以 ReturnClaimRepository 取 status=1 已确认退供合计为 claimAmount；应付 payable=max(receiptAmount−claimAmount,0)，到期日 dueDate=期间止+供应商账期天数，落库 status=0 待付款。付款 pay：对账单不存在抛 COMMON_404、已结清(status=2) 抛 COMMON_409、付款金额超过应付余额抛 COMMON_400，否则写 TSupplierPayment(status=1 成功) 并累加 paidAmount，按 paid≥payable 置 2 已结清否则 1 部分付款。生成与付款均以 idempotency_key 幂等。",
])

md.h2("3.5  询价比价定标（活动图）")
md.figure(fig("05_询价比价定标活动图.png"), "图 3-5  询价比价定标活动图（InquiryServiceImpl）", notes=[
    "create 保存 TInquiry（status=0 询价中），带 Idempotency-Key 命中即返回既有单。addQuote 仅允许 status=0 时登记，状态非 0 抛 COMMON_409；按 (inquiryId,supplierId) 查报价，存在则覆盖更新、否则新建，selected=0。award 校验 status 必须为 0（否则 COMMON_409）、且必须有报价（否则 COMMON_400），随后求最低价 minPrice、最大账期 maxCredit、最短时效 minLead，对每条报价按 priceScore=minPrice/本价×100、creditScore=本账期/maxCredit×100、leadScore=minLead/本时效×100 归一化，综合 score=0.60·price+0.25·credit+0.15·lead；取最高分者为中标，置 selected=1，询价单 status=1 已定标并回填 selectedSupplierId。评分权重为常量（W_PRICE/W_CREDIT/W_LEAD），代码未提供按采购策略动态调整的入口。",
])

md.h2("3.6  到货验收判定（活动图）")
md.figure(fig("06_到货验收判定活动图.png"), "图 3-6  到货验收净重/扣重/拒收判定活动图", notes=[
    "该图聚焦验收单行级与整单级判定，与图 3-3 的跨域时序互补。单行：净重 net=grossWeight−tareWeight（三位小数），合格量 qualified=net−deductionWeight−rejectWeight，若 qualified<0 抛 COMMON_400；reject>0 或 qualified==0 计为拒收行，否则计为合格行，qualified>0 时组装待建批次。整单：合格行数为 0 则 status=3 整批拒收并抛 PUR_005；存在拒收行则 2 部分拒收，否则 1 合格入库。跨域：合格行逐行 createBatch+stockIn，回填 batchId 并回写采购单到货量，全部到齐置 4 已完成否则 3 部分到货。以代码为准：验收按“合格量>0”生成批次，未强制校验 qualifiedRatio 达标阈值；也未做 arrived_qty>purchase_qty 的超量拦截（PUR_007 未实现）。",
])

md.h2("3.7  补货建议计算（活动图）")
md.figure(fig("07_补货建议计算活动图.png"), "图 3-7  补货建议计算活动图（suggestReplenish）", notes=[
    "入口 GET /purchase-orders/replenish-suggest，storeId 为空抛 COMMON_400。优先调用 RemoteStkBatchService.replenishFactors(storeId) 取补货因子（调用异常 catch 后置 factors=null 降级）。因子可用时逐条计算：日均销量 dailyAvg=近 7 日销量/7，目标库存 target=安全库存+dailyAvg×覆盖天数（常量 REPLENISH_COVER_DAYS=3），有效可用 effectiveAvail=可用量−近效期量，建议量 suggest=target−effectiveAvail，suggest>0 生成含依据的文本。因子为空时降级 fallbackSuggest：调用 listByStore 取门店库存，gap=安全库存−可用量>0 生成“安全库存缺口”文本。最终返回 List<String>。以代码为准：返回为文本串（非结构化 VO），公式未叠加天气/活动系数（需求 REQ-SCM-001 提到的系数在代码中标注“暂缺”）。",
])

md.h2("3.8  退供索赔与评分回写（泳道图）")
md.figure(fig("08_退供索赔与评分回写泳道图.png"), "图 3-8  退供索赔与供应商评分回写泳道图", notes=[
    "create 带 Idempotency-Key 命中即返回既有退供单；校验供应商存在（不存在抛 COMMON-404），totalAmount=扣款金额+索赔金额，落库 status=0 待确认。confirm 按 returnNo 查退供单，状态非 0 抛 COMMON_409；计算 scoreDelta=min(10.00, totalAmount/100)，读取供应商当前评分（缺省 100），更新 updated=clamp(base−scoreDelta,0,100) 写回 pur_supplier.cooperation_score，回写退供单 scoreDelta 与 status=1 已确认。以代码为准：评分回写只在退供确认时按金额做一次性扣减（简单累计口径），需求所描述的“日终按合格率/时效/索赔次数汇总、低于阈值限制下单”未在本模块实现；常量 MAX_PENALTY=10.00、FULL_SCORE=100。",
])

md.h2("3.9  采购单与验收单状态机")
md.figure(fig("09_采购单与验收单状态机.png"), "图 3-9  采购单与验收单状态机（以 PurConstants 为准）", notes=[
    "采购单 TPurchaseOrder.status 取值 0 草稿/1 待审批/2 已下达/3 部分到货/4 已完成/5 已关闭/6 已作废。create() 落 0 草稿；release() 仅允许 0 或 1 迁移到 2（否则 COMMON_409）；voidPo() 仅允许 0 或 1 迁移到 6；验收回写按到齐情况置 3 或 4；close() 代码未校验当前状态，仅当存在 status=0 未完结验收单时抛 PUR_006 拒绝。验收单 TGoodsReceipt.status 取值 0 待验收/1 合格入库/2 部分拒收/3 整批拒收，receiveGoods 提交后直接写 1/2/3，未单独暴露置 0 的入口（0 为常量初值）。状态迁移与前置均以代码 if 判断为准，未额外臆造审批状态。",
])

# ============================================================
# 4 一致性核对
# ============================================================
md.h1("4  「设计文档 vs 代码」一致性核对")
md.para("下表逐条列出权威设计文档（需求规格说明书采购章节、UML 模型集、系统设计说明书、PurchaseService 接口契约、90 接口清单总表、91 错误码字典、92 REST 接口一览）中的设计点，与 fci-pur-core 现有代码实现比对，标注是否一致，并给出“以代码为准”的修正说明。核对范围重点覆盖采购单审批、补货建议、验收入库跨域调用、退货索赔、供应商资质校验、错误码与 REST 路径。", indent=True)
md.table(
    ["设计点 / 图", "设计文档口径", "代码实际（fci-pur-core）", "是否一致", "以代码为准的修正说明"],
    [
        ["采购单创建后状态", "契约：createPurchaseOrder 后置写 status=2-已下达", "create() 落库 status=0 草稿，需另调 release() 才置 2", "否", "以代码为准：创建为草稿、下达为独立端点 POST /purchase-orders/{poNo}/release"],
        ["采购单创建幂等", "契约：(supplierId,storeId,营业日,行指纹) 判重", "create 无 Idempotency-Key 入参、无判重逻辑", "否", "未实现幂等判重，重复提交可能重复下单"],
        ["补货建议返回与公式", "契约：List<ReplenishSuggestVO>；REQ-SCM-001 叠加天气/活动系数", "返回 List<String> 文本；公式=安全库存+近7日日均×3−有效可用(含近效期)；系数“暂缺”", "否", "返回文本串，无 supplierId/到货日字段，天气/活动系数未实现"],
        ["到货验收返回", "契约：receiveGoods 返回 List<String> batchNos", "返回 GoodsReceiptVO（含明细与 batchId）", "否", "以 VO 返回，批次号经明细 batchId 体现"],
        ["验收入库跨域", "契约：写 t_batch/t_inventory/t_inventory_log/t_sku_cost", "调用 fci-stk createBatch + stockIn(changeType=1)；成本仅写 batchCmd.costPrice，无 t_sku_cost 回写", "部分", "入库委托 STK 域，成本保护线所需的 t_sku_cost 未回写"],
        ["验收超量拦截", "契约/字典：arrived_qty>purchase_qty→PUR_007", "无 PUR_007 常量与校验逻辑", "否", "未实现超量到货拦截（PUR_007 仅存在于错误码字典）"],
        ["验收索证阻断", "PUR_004 索证不齐不得入库", "checkQualification !qualified→抛 PUR_004", "是", "—"],
        ["验收整批拒收", "契约：PUR_005 整批拒收并生成退供", "acceptedLines==0 抛 PUR_005，但不自动生成退供单", "部分", "退供需另建 ReturnClaim，未联动自动生成"],
        ["验收定级与保质期", "契约：按品类分级标准判定等级；批次效期取 SKU 档案", "checkGradeAgainstStandards 仅告警降级；批次 productionDate=now、expireDate=now+7 天(TODO)", "部分", "定级校验降级不阻断，保质期未取 SKU 档案"],
        ["资质校验 VO 字段", "契约：coopStatus/missingTypes/expiredTypes/nearestExpireDate/qualificationScore", "SupplierQualificationVO：supplierId/qualified/missingCertTypes/expiredCertTypes", "否", "字段命名与集合不同，无 nearestExpireDate/qualificationScore"],
        ["PUR_003 资质缺失", "字典：checkSupplier 抛 PUR_003", "checkQualification 仅返回 VO 不抛；ERR_QUALIFICATION_MISSING 定义未使用", "否", "资质问题以 VO 返回，实际入库由 receiveGoods 抛 PUR_004"],
        ["采购单关闭前置", "契约：status∈{1,2,3} 且无未完结验收", "close() 不校验状态，仅当存在 status=0 未完结验收单时抛 PUR_006", "部分", "缺少状态前置校验"],
        ["供应商评分回写", "契约/需求：日终按合格率/时效/索赔次数汇总，低于阈值限制下单", "退供确认时按 scoreDelta=min(10,total/100) 扣减，clamp[0,100]；无周期汇总、无阈值限单", "否", "简化为退供确认时金额扣减口径"],
        ["对账应付口径", "契约：应付=验收实收−索赔", "receiptAmount(status∈{1,2})−claimAmount(status=1) 的下限 0 归零", "是", "—"],
        ["REST 动作路径", "92一览：/suppliers:replenish-suggest、/suppliers/{id}:qualification、POST /goods-receipts", "实际：/purchase-orders/replenish-suggest、/suppliers/{id}/qualification、/goods-receipts/receive", "否(路径)", "动作端点路径与动词风格不同，语义等价"],
        ["表命名前缀", "类图/文档使用 t_supplier、t_purchase_order 等", "实体 @Table 为 pur_supplier、pur_purchase_order…（pur_ 前缀 12 张）", "否(命名口径)", "统一采用 pur_ 前缀，与库内实际表一致"],
        ["REST 覆盖范围", "92一览仅核心 5 条（12~16）", "实现含供应商/采购单/验收/询价/退供/对账/预约 8 类完整 CRUD + 动作端点 + /inner/purchase/*", "扩展", "超出文档一览属能力扩展、不冲突"],
    ],
    widths=[1.15, 1.55, 1.9, 0.6, 2.3],
)
md.para("核对结论：本模块核心业务规则（BR-09 索证硬阻断、BR-02 净重口径、BR-07 审批校验、BR-08 定级扣重、对账应付口径、询价加权评分）与权威设计文档一致；主要偏差点集中在四处：其一，“创建即下达 + 幂等判重”在代码中拆分为“创建草稿 + release 下达”且无幂等判重；其二，补货建议由结构化 VO 收敛为文本串且天气/活动系数未落地；其三，验收入库通过 fci-stk 跨域同步调用完成，未回写 t_sku_cost、未实现 PUR_007 超量拦截、批次保质期按 7 天默认；其四，供应商评分由“日终汇总 + 阈值限单”简化为“退供确认按金额一次性扣减”。上述偏差均已按代码真实行为在第 3 章各图与本章标注，不做超出代码的臆测设计。", indent=True)

# ============================================================
# 5 类图与数据模型
# ============================================================
md.h1("5  类图与数据模型")
md.h2("5.1  领域类图")
md.figure(fig("10_采购域领域类图.png"), "图 5-1  fci-pur 采购域领域类图（12 张表）", notes=[
    "依据 fci-pur-core 现有 JPA 实体绘制，按“供应商档案 / 采购与验收 / 退供·对账·询价·预约”三个包分组，共 12 个实体，每个实体标注真实表名与主键及核心业务字段（编码、状态、金额、重量、账期等）。实体间为一对多逻辑聚合：Supplier 聚合证照/采购单/退供/对账/预约，PurchaseOrder 聚合明细并派生验收单，GoodsReceipt 聚合定级明细，Statement 聚合付款，Inquiry 聚合报价。所有实体继承 AuditEntity（createTime/updateTime/isDeleted），跨域列（skuId/storeId/batchId/empId）为 Long 逻辑外键、无 JPA 关联映射，与代码一致。",
])
md.h2("5.2  数据表清单（12 张）")
md.para("库为统一库 fci_retail，DDL 权威文件见 docs/sql/12_PUR_scm_ext.sql 与 docs/ddl-adjusted.sql；实体只读消费既有表，物理列名遵循默认命名策略。12 张表及关键唯一键/索引如下：", indent=True)
md.table(
    ["#", "表名", "中文含义", "关键唯一键 / 索引"],
    [
        ["1", "pur_supplier", "供应商档案", "uk_supplier_supplier_code(supplier_code) / idx_supplier_status"],
        ["2", "pur_supplier_certificate", "供应商证照与索证记录", "idx_cert_supplier_type / idx_cert_valid_to"],
        ["3", "pur_purchase_order", "采购订单主表", "uk_purchase_order_po_no(po_no) / idx_po_supplier / idx_po_store_date"],
        ["4", "pur_purchase_order_item", "采购订单明细", "uk_po_item(po_id,sku_id,grade_required) / idx_poi_sku"],
        ["5", "pur_goods_receipt", "到货验收单", "uk_goods_receipt_receipt_no / idx_receipt_po / idx_receipt_store_time"],
        ["6", "pur_receipt_item", "验收定级明细", "idx_ri_receipt / idx_ri_sku_grade"],
        ["7", "pur_return_claim", "退供索赔单", "uk_return_no / uk_return_idem / idx_return_supplier_status"],
        ["8", "pur_supplier_statement", "供应商对账单", "uk_statement_no / uk_statement_period(supplier_id,period_start,period_end)"],
        ["9", "pur_supplier_payment", "供应商账期付款记录", "uk_payment_no / uk_payment_idem / idx_payment_statement"],
        ["10", "pur_inquiry", "询价单", "uk_inquiry_no / uk_inquiry_idem / idx_inquiry_store_status"],
        ["11", "pur_inquiry_quote", "询价供应商报价与评分", "uk_quote_idem / idx_quote_inquiry_supplier"],
        ["12", "pur_delivery_appointment", "供应商到货预约", "uk_appointment_no / uk_appointment_idem / idx_appointment_store_date"],
    ],
    widths=[0.4, 2.0, 1.65, 3.15],
)
md.para("审计与软删：全部实体继承 AuditEntity，含 create_time、update_time 与 is_deleted（0 正常/1 已删除）；写操作普遍携带 idempotency_key 幂等键（询价、报价、退供、对账、付款、预约），金额字段统一 DECIMAL 两位小数、重量三位小数。跨域物理外键按契约一律降级为逻辑外键并保留索引。", indent=True)

# ============================================================
# 6 接口与错误码对照
# ============================================================
md.h1("6  接口与错误码对照")
md.h2("6.1  动作端点（REST，管理端/POS）")
md.para("下表列出本模块全部动作端点（依据控制器实际映射），含 HTTP 方法、路径、主要出参与权限点。路径以 @RequestMapping 与 @PostMapping/@GetMapping 拼接为准。", indent=True)
md.table(
    ["#", "方法", "路径", "服务方法", "权限点"],
    [
        ["1", "POST", "/suppliers", "SupplierService.save", "pur:supplier:manage"],
        ["2", "POST", "/suppliers/certificates", "SupplierService.saveCertificate", "pur:supplier:manage"],
        ["3", "GET", "/suppliers/{id}/qualification", "SupplierService.checkQualification", "pur:supplier:view"],
        ["4", "GET", "/suppliers/{id}/certificates", "SupplierService.listCertificates", "pur:supplier:view"],
        ["5", "GET", "/suppliers/certificates/expiring", "SupplierService.listExpiring", "pur:supplier:view"],
        ["6", "POST", "/purchase-orders", "PurchaseOrderService.create", "pur:po:manage"],
        ["7", "POST", "/purchase-orders/{poNo}/release", "PurchaseOrderService.release", "pur:po:manage"],
        ["8", "POST", "/purchase-orders/{poNo}/close", "PurchaseOrderService.close", "pur:po:manage"],
        ["9", "POST", "/purchase-orders/{poNo}/void", "PurchaseOrderService.voidPo", "pur:po:manage"],
        ["10", "GET", "/purchase-orders/replenish-suggest", "PurchaseOrderService.suggestReplenish", "pur:po:view"],
        ["11", "POST", "/goods-receipts/receive", "GoodsReceiptService.receiveGoods", "pur:receipt:manage"],
        ["12", "GET", "/goods-receipts/{receiptNo}", "GoodsReceiptService.getByReceiptNo", "pur:receipt:view"],
        ["13", "POST", "/inquiries", "InquiryService.create", "pur:inquiry:manage"],
        ["14", "POST", "/inquiries/{inquiryNo}/quotes", "InquiryService.addQuote", "pur:inquiry:manage"],
        ["15", "POST", "/inquiries/{inquiryNo}:award", "InquiryService.award", "pur:inquiry:manage"],
        ["16", "POST", "/return-claims", "ReturnClaimService.create", "pur:claim:manage"],
        ["17", "POST", "/return-claims/{returnNo}:confirm", "ReturnClaimService.confirm", "pur:claim:manage"],
        ["18", "POST", "/supplier-statements:generate", "SupplierStatementService.generate", "pur:statement:manage"],
        ["19", "POST", "/supplier-statements/{no}:pay", "SupplierStatementService.pay", "pur:statement:manage"],
        ["20", "POST", "/delivery-appointments", "DeliveryAppointmentService.create", "pur:appointment:manage"],
        ["21", "POST", "/delivery-appointments/{no}:confirm", "DeliveryAppointmentService.confirm", "pur:appointment:manage"],
        ["22", "POST", "/delivery-appointments/{no}:cancel", "DeliveryAppointmentService.cancel", "pur:appointment:manage"],
    ],
    widths=[0.4, 0.55, 2.55, 2.55, 1.5],
)
md.h2("6.2  管理端 CRUD 与内部 Feign 端点")
md.para("管理端只读/CRUD 端点：/suppliers（新增或修改、详情、按关键词与合作状态列表）、/suppliers/{id}/certificates 与 /certificates/expiring、/purchase-orders（详情、分页）、/goods-receipts（详情、分页）、/inquiries（详情、分页）、/return-claims（详情、分页）、/supplier-statements（详情、分页）、/delivery-appointments（详情、分页）。内部接口：InnerPurchaseController 暴露 GET /inner/purchase/supplier/{supplierId}（供应商摘要 SupplierSummaryVO）、GET /inner/purchase/suppliers/{supplierId}/qualification（资质校验 SupplierQualificationVO）、GET /inner/purchase/purchase-orders/{poId}（采购单摘要 PurchaseOrderSummaryVO）、GET /inner/purchase/receipts/{receiptId}（验收单摘要 ReceiptSummaryVO，含 ReceiptItemSummaryVO 定级明细）。四个内部端点均返回 ApiResult<T>，查询未命中返回 null 而非报错，供 fci-stk 批次追溯反查；对外 Feign 契约见 fci-pur-api 的 RemotePurchaseService（Feign name=fci-pur，url 默认 ${fci.purchase.base-url:http://localhost:9301}）。", indent=True)
md.h2("6.3  PUR_ 错误码逐条真实触发点")
md.table(
    ["错误码", "含义", "代码真实触发点"],
    [
        ["PUR_001", "供应商不可下单", "PurchaseOrderServiceImpl.create：coopStatus≠1 或 auditStatus≠1 或 qualificationExpireDate<today（PurConstants.ERR_SUPPLIER_NOT_ORDERABLE）"],
        ["PUR_002", "采购金额超额度未审批", "PurchaseOrderServiceImpl.create：携带 approvalId 且 RemoteEmployeeService.checkApproved 返回 FALSE（ERR_APPROVAL_REQUIRED）"],
        ["PUR_003", "供应商资质缺失", "仅定义常量 ERR_QUALIFICATION_MISSING，代码中无抛出点；资质问题以 SupplierQualificationVO 返回"],
        ["PUR_004", "索证不齐不得入库（及门店不存在）", "GoodsReceiptServiceImpl.receiveGoods：checkQualification !qualified；另 PurchaseOrderServiceImpl.create 门店 brief 为空时借用 \"PUR_004\""],
        ["PUR_005", "整批拒收", "GoodsReceiptServiceImpl.receiveGoods：acceptedLines==0 时落库 status=3 后抛 ERR_WHOLE_REJECT"],
        ["PUR_006", "存在未完结验收单", "PurchaseOrderServiceImpl.close：存在 status=0 待验收单时抛 ERR_UNFINISHED_RECEIPT"],
        ["PUR_007", "到货量超过采购量", "错误码字典（91）中存在，但代码无该常量与校验，未实现"],
        ["COMMON_400", "参数/业务约束不满足", "suggestReplenish 门店为空；receiveGoods 扣重拒收超净重；award 无报价；对账期间非法/付款超余额"],
        ["COMMON_401", "未登录", "create（采购单）、receiveGoods 取 OperatorContext.currentEmpId() 为空"],
        ["COMMON_404", "记录不存在", "供应商/采购单/验收单/退供单/对账单/报价单等按编码或 ID 未命中"],
        ["COMMON_409", "状态/唯一约束冲突", "release/voidPo 状态非法、验收采购单状态非法、询价已定标、退供非待确认、对账已结清、供应商编码重复"],
    ],
    widths=[1.0, 1.9, 4.15],
)
md.para("说明：PUR_001~PUR_006 由 PurConstants 统一定义（值为字符串 \"PUR_00x\"），经 BizException 抛出后由公共异常处理转换为 ApiResult；COMMON_400/401/404/409 使用 fci-common 的 ErrorCode 枚举。需特别注意 PUR_003 与 PUR_007 虽在错误码字典中存在，但代码未实际抛出——PUR_003 被以 VO 形式返回替代，PUR_007 超量拦截完全未实现，属设计-代码缺口，已在第 4 章记录。", indent=True)
md.h2("6.4  跨域依赖与降级")
md.table(
    ["外部模块", "接口 / 方法", "用途", "降级规则（以代码为准）"],
    [
        ["fci-art", "RemoteArtService.getSku / listGradeStandards", "采购 SKU 校验、验收定级标准", "调用异常或未命中 → 仅告警降级，不阻断下单/验收"],
        ["fci-employee", "RemoteEmployeeService.checkApproved", "采购单超额审批结论", "返回 null / 异常 → 告警降级放行；仅 FALSE 抛 PUR_002"],
        ["fci-store", "RemoteStoreService.brief", "收货门店存在性校验", "硬校验：返回 null 抛 PUR_004"],
        ["fci-stk", "RemoteStkBatchService.createBatch / stockIn", "验收合格生成批次并入库", "同步调用，失败整体回滚（非降级）"],
        ["fci-stk", "RemoteStkBatchService.listByStore / replenishFactors", "补货建议取库存/因子", "不可达 → 降级 fallbackSuggest 或返回空列表"],
        ["fci-stk", "RemotePurchaseService.getSupplier/getPurchaseOrder/getReceipt", "（反方向）供 STK 批次追溯", "本模块作为被调方，未命中返回 null 不报错"],
    ],
    widths=[0.9, 2.15, 1.75, 2.25],
)

md.save(OUT)
print("SAVED:", OUT)
print("exists:", os.path.exists(OUT), "size:", os.path.getsize(OUT))