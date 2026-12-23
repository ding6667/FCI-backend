# -*- coding: utf-8 -*-
"""生成 fci-fin（M08 账务与经营分析域）《模块设计.docx》。

严格依据 fci-fin-core 现有代码绘制与叙述，正文目标 >= 6000 字。
使用统一模板 tools/module_doc_template.py（正文宋体、标题微软雅黑、全黑/灰，禁蓝色）。
"""
import os
import sys

BASE = r"E:/AAAmy/system-design/项目文件夹/fci-backend/fci-fin"
TOOLS = r"E:/AAAmy/system-design/tools"
IMG = os.path.join(BASE, "docs", "图")
OUT = os.path.join(BASE, "模块设计.docx")

sys.path.insert(0, TOOLS)
from module_doc_template import ModuleDoc  # noqa: E402
from docx import Document  # noqa: E402


def p(name):
    return os.path.join(IMG, name)


doc = ModuleDoc(
    "fci-fin 账务与经营分析域模块设计说明书",
    "模块代号 M08 ｜ 服务名 fci-fin ｜ 端口 9102 ｜ 子系统 FIN",
    [
        "代码基线：fci-fin-core（com.fci.fin）｜ 文档口径：以代码为准",
        "数据表：fin_ 前缀 9 张 ｜ 数据库 fci_fin",
        "生成日期：2026-12-23",
    ],
)

# ============================================================
# 1 模块概述与范围
# ============================================================
doc.h1("1  模块概述与范围")

doc.para(
    "fci-fin（账务与经营分析域，模块代号 M08）是智慧零售全链路 BI 系统的资金事实与经营指标中台，"
    "服务名 fci-fin，监听端口 9102，注册于 Nacos，业务库为 fci_fin。工程按 fci-fin-api 与 fci-fin-core "
    "两模块拆分：fci-fin-api 承载对外 Feign 契约（RemoteFinService）、内部签名配置（FinFeignInnerConfig）"
    "与传输对象（PaymentDtos/ReconDtos/InvoiceDtos/CostDtos/BiDtos）；fci-fin-core 承载控制器、服务实现、"
    "MyBatis-Plus 实体与 Mapper，是本章所有设计图的代码基线。启动类为 com.fci.fin.FinApplication，"
    "以 @SpringBootApplication(scanBasePackages=\"com.fci.fin\") 与 @MapperScan(\"com.fci.fin.mapper\") 装配，"
    "fci-common 与 fci-security 的组件通过 AutoConfiguration.imports 引入。",
    indent=True,
)

doc.para(
    "技术栈以 fci-fin-core/pom.xml 为准：Java 17、Spring Boot 3.x、Spring MVC（spring-boot-starter-web）、"
    "Spring Security（@PreAuthorize 方法级鉴权 + HeaderAuthenticationFilter 解析网关注入的 X-User-* 头）、"
    "数据访问采用 MyBatis-Plus 3.5.7（mybatis-plus-spring-boot3-starter，Mapper + LambdaQueryWrapper 条件构造器，"
    "单库 MySQL 分页插件 PaginationInnerInterceptor + MetaObjectHandler 审计字段填充），"
    "数据库为 MySQL（mysql-connector-j），服务发现与配置用 Nacos，远程调用用 Spring Cloud OpenFeign，"
    "接口文档用 springdoc-openapi（http://localhost:9102/swagger-ui.html），另引入 spring-boot-starter-data-redis "
    "以满足 fci-security 的 InnerAuthFilter 签名/nonce 校验依赖。需要特别说明：本模块数据访问并非 JPA/Spring Data，"
    "而是 MyBatis-Plus，实体仅作 @TableName 映射、无 JPA 关联注解；此处以代码为准。",
    indent=True,
)

doc.para(
    "数据模型：以 fin_ 为前缀共 9 张表，分别是 fin_payment（支付流水，资金事实只增不改，无 update_time/is_deleted）、"
    "fin_refund_log（FIN 侧退款动作台账，仅承载退款幂等键与动作留痕，售后明细以订单域为准）、"
    "fin_invoice（电子发票，含开票状态机）、fin_reconciliation（渠道对账流水，一行对应平台一笔入账）、"
    "fin_sku_cost（SKU 成本，批次成本与调价历史）、fin_bi_metric（BI 指标字典，指标口径唯一声明处）、"
    "fin_rpt_daily_sales（日销售宽表，唯一键 stat_date+store_id+sku_id+channel）、"
    "fin_rpt_batch_waste（批次损耗宽表，唯一键 stat_date+batch_id）、fin_cost_allocation（费用分摊明细，"
    "券让利/配送补贴/佣金按金额/数量/均摊分摊到订单/门店/SKU）。",
    indent=True,
)

doc.para(
    "业务范围（严格对应代码已实现能力）：① 支付收款——发起支付（同订单同渠道同金额幂等、离线渠道即时成功）、"
    "支付平台回调（验签占位 + 幂等键 + 金额一致性 + 状态迁移 + 回执 OMS）、原路退款（部分/多次、幂等键兜底）、"
    "按订单/流水号查询、按门店+营业日+渠道汇总实收（已扣退款）；② 发票——申请（企业抬头校验税号）、"
    "开具结果回填、红冲、作废的状态机与留痕；③ 渠道对账——平台账单导入（行级幂等）、单笔三要素匹配、"
    "批量自动匹配与差异汇总、差异处置补账（幂等补记）、渠道挂账额度（近 7 日未到账累计）；"
    "④ SKU 成本——成本登记/调价、变动分页、最新成本取值；⑤ BI 与经营分析——指标字典与取值/下钻、日销售汇总、"
    "批次损耗排行、经营看板、日销售/批次损耗宽表 ETL 幂等 upsert、宽表重算（refreshEtl）、费用分摊、"
    "销量趋势预测（移动平均）、库存与流失预警。",
    indent=True,
)

doc.para(
    "不在本模块范围（严格隔离，不设计非本模块业务）：商品主数据与定价（ART）、库存与批次成本来源（STK）、"
    "采购与供应商（PUR）、门店档案（STORE）、订单与履约（OMS）、会员与积分/券（CRM）、渠道分配与同步（OMP）、"
    "员工与审批中心（employee/SYS）。上述能力本模块只做编排、远程调用与降级，不持有其数据、不直写其它域数据表；"
    "成本涨幅审批、退款扣积分/退券、开票对接税控平台等跨域动作在代码中均为 TODO 占位，本设计不臆造其实现。",
    indent=True,
)

doc.para(
    "跨域依赖（Feign 出站）：fci-oms 提供 payInfo(orderId)（支付前校验订单应收金额）与 "
    "notifyPaid(orderId,payNo,amount)（支付成功回执推进订单），经 RemoteOrderServiceClient 封装并挂载 OMS 内部签名；"
    "fci-employee 的 RemoteApprovalService（本地声明 POST /approvals）用于成本涨幅超阈值/大额退款的审批，"
    "当前仅声明、未启用。对外 Feign 契约由 RemoteFinService（服务名 fci-fin）声明九个方法，"
    "均由 InnerFinController 在 /inner/fin/** 提供一一对应实现，出站/入站分别由 FinFeignInnerConfig 与 "
    "fci-security 的 InnerAuthFilter 保障内部签名。",
    indent=True,
)

doc.para(
    "权限点（以控制器 @PreAuthorize 为准）：fin:payment:manage/view（支付收发与查询）、fin:recon:manage/view"
    "（对账导入/匹配/差异处置与查询）、fin:invoice:manage/view（发票申请开具与查询）、fin:cost:manage/view"
    "（成本登记与查询）、fin:bi:view（BI 指标、看板、费用分摊、预测预警、ETL 刷新）。回调与 /inner/fin/** "
    "不挂业务权限，回调用支付平台签名占位校验、/inner 走内部签名与 nonce 校验。安全链为无状态（STATELESS），"
    "csrf 关闭，HeaderAuthenticationFilter 将 X-User-Id/X-User-Name/X-Store-Id/X-Perms 转为 Spring Security 认证，"
    "OperatorContext 在当前请求线程读取操作员/门店身份。",
    indent=True,
)

# ============================================================
# 2 主要业务清单表
# ============================================================
doc.h1("2  主要业务清单")
doc.para(
    "下表汇总本模块主要业务、入口 Controller 与路径、核心 Service 方法、涉及的核心数据表与主要错误码，"
    "作为第 3 章设计图的索引。错误码均为代码中实际抛出的字符串码（FinErrors 的 PAY_/REC_/INV_ 及本地 "
    "FIN_COST_001/FIN_BI_001/ART_003）；斜杠分隔同一业务的多个分支。",
    indent=True,
)

biz_rows = [
    ["支付发起", "PaymentController POST /payments；InnerFinController POST /inner/fin/payments",
     "PaymentServiceImpl.createPayment（幂等判重+OMS 金额校验）", "fin_payment", "PAY_001"],
    ["支付回调", "PaymentController POST /payments/callback；InnerFinController POST /inner/fin/payments/callback",
     "PaymentServiceImpl.handleCallback（验签占位+幂等键+金额+状态迁移）", "fin_payment", "PAY_001/PAY_003/PAY_006"],
    ["原路退款", "PaymentController POST /payments/refund；InnerFinController POST /inner/fin/refunds",
     "PaymentServiceImpl.refund（幂等键+可退余额+累加 refund_amount）", "fin_payment/fin_refund_log", "PAY_004/PAY_005/PAY_006"],
    ["支付查询", "PaymentController GET /payments/{payNo}、GET /payments；InnerFinController GET /inner/fin/payments/{payNo}",
     "PaymentServiceImpl.getByPayNo/getByOrder", "fin_payment", "PAY_006"],
    ["日结实收", "PaymentController GET /payments/received；InnerFinController GET /inner/fin/payments/received",
     "PaymentServiceImpl.sumReceived（SUM 实收-退款）", "fin_payment", "—"],
    ["发票管理", "InvoiceController(/invoices)：POST、GET、GET /{id}、/{id}/issue、/{id}/red-flush、/{id}/void",
     "InvoiceServiceImpl.apply/issue/redFlush/voidInvoice/page/getById", "fin_invoice", "INV_001/INV_002"],
    ["账单导入", "ReconciliationController POST /reconciliations/import",
     "ReconciliationServiceImpl.importPlatformBill（行级幂等）", "fin_reconciliation", "—(重复行跳过)"],
    ["对账匹配", "ReconciliationController POST /reconciliations/{id}/match、POST /reconciliations/auto-match",
     "ReconciliationServiceImpl.matchOne/autoMatch（三要素匹配）", "fin_reconciliation/fin_payment", "REC_002"],
    ["差异处置", "ReconciliationController POST /reconciliations/{id}/mark-diff",
     "ReconciliationServiceImpl.markDiff/postAdjustment（幂等补账）", "fin_reconciliation/fin_payment/fin_refund_log", "REC_002"],
    ["挂账额度", "ReconciliationController GET /reconciliations/credit-used；InnerFinController GET /inner/fin/reconciliations/credit-used",
     "ReconciliationServiceImpl.creditLimitUsed（近 7 日未到账）", "fin_reconciliation", "—"],
    ["SKU 成本", "CostController(/sku-costs)：POST、GET、GET /latest；InnerFinController GET /inner/fin/sku-costs/latest",
     "SkuCostServiceImpl.recordCost/page/latestCost", "fin_sku_cost", "FIN_COST_001"],
    ["BI 指标", "BiController：/bi/metrics、/bi/metrics/active、/bi/sales、/bi/wastage、/bi/dashboard、/reports/metrics/{code}、/{code}:drill",
     "BiServiceImpl.pageMetrics/listMetrics/salesSummary/wastage/dashboard/queryMetric/drillDown",
     "fin_bi_metric/fin_rpt_daily_sales/fin_rpt_batch_waste", "ART_003"],
    ["宽表重算", "BiController POST /reports/refresh-etl", "BiServiceImpl.refreshEtl（重算 grossProfit/lossRatio，幂等）",
     "fin_rpt_daily_sales/fin_rpt_batch_waste", "—"],
    ["费用分摊", "BiController：POST/GET /bi/cost-allocations、GET /bi/cost-allocations/summary",
     "BiServiceImpl.allocateCost/pageCostAllocations/costAllocationSummary", "fin_cost_allocation", "FIN_BI_001"],
    ["预测预警", "BiController GET /bi/forecast、GET /bi/alerts", "BiServiceImpl.forecast/alerts",
     "fin_rpt_daily_sales/fin_rpt_batch_waste", "—"],
    ["宽表上报", "InnerFinController POST /inner/fin/reports/daily-sales、POST /inner/fin/reports/batch-waste",
     "BiServiceImpl.upsertDailySales/upsertBatchWaste（幂等 upsert）", "fin_rpt_daily_sales/fin_rpt_batch_waste", "—"],
]
doc.table(
    ["业务", "入口 Controller（路径）", "核心 Service 方法", "核心表", "主要错误码"],
    biz_rows,
    widths=[0.8, 2.25, 2.15, 1.5, 1.35],
    font_size=7.5,
)

# ============================================================
# 3 各业务设计图与说明
# ============================================================
doc.h1("3  各业务设计图与说明")
doc.para(
    "本章给出 10 张设计图，覆盖用例图 1、时序图 3、活动图 2、泳道图 1、状态图 2、类图 1，每张图严格依据 "
    "fci-fin-core 现有代码绘制，图后说明关键流程、分支、状态迁移与边界条件，并引用真实类名.方法名。"
    "凡代码未实现或仅为 TODO 占位的分支，均在图中与文字标注为“未实现/占位/降级”，不做臆测性设计。",
    indent=True,
)

doc.h2("3.1  账务与经营分析域用例图")
doc.figure(
    p("01_用例图.png"), "图 3-1  fci-fin 账务与经营分析域用例图",
    [
        "按控制器路由与 @PreAuthorize 权限梳理四类业务参与者与四类系统参与者：收银/门店财务岗（发起支付、原路退款、"
        "支付流水查询、日结实收）、财务主管/对账岗（发票、账单导入、对账匹配、差异处置、挂账额度、SKU 成本）、"
        "经营分析/运营岗（BI 指标查询与下钻、经营看板、费用分摊、预测与预警）、支付平台（回调）、"
        "订单域 fci-oms（发起支付、回调、退款、日结实收，经 /inner 或 Feign）、库存域 fci-stk（成本取值、损耗宽表上报）、"
        "门店域 fci-store（日结实收）、员工域 fci-employee（成本涨幅审批，声明未启用，虚线标注）。"
        "用例边界、路径与错误码在第 6 章逐条列出。",
    ],
)

doc.h2("3.2  支付发起时序图")
doc.figure(
    p("02_支付发起时序图.png"), "图 3-2  支付发起时序图（PaymentServiceImpl.createPayment）",
    [
        "入口 PaymentController.create（POST /payments）与 InnerFinController.createPayment（POST /inner/fin/payments）"
        "均转调 PaymentServiceImpl.createPayment。方法首先解析收款门店 storeId = cmd.storeId ?: OperatorContext.currentStoreId()，"
        "两者皆空抛 PAY_001“收款门店不能为空”。",
        "随后 verifyOrderBeforePay 调 RemoteOrderServiceClient.payInfo(orderId) 校验应收金额：远程异常或返回 null 时告警降级、"
        "仅本地校验不阻断收款；仅当拿到订单且 receivableAmount 与 payAmount 不一致时抛 PAY_001“支付金额不符”（BR-01）。"
        "接着以 (order_id, pay_channel, pay_amount) 且状态∈{0 待支付,1 支付中,2 支付成功} 判重，命中则直接返回已有 payNo（幂等）。",
        "新建流水：payNo=P+时间戳；payChannel∈{现金1,会员余额6,离线POS7} 视为离线即时，直接置 payStatus=2 成功并 callbackTime=now；"
        "其余平台渠道（微信2/支付宝3/银联4/平台代收5）置 payStatus=1 支付中，平台预下单调用为 TODO，仅返回演示串 platformParams。"
        "边界：代码不校验订单状态（仅校验金额），与契约“前置订单待支付”存在差异，详见第 4 章。",
    ],
)

doc.h2("3.3  支付回调处理时序图")
doc.figure(
    p("03_支付回调处理时序图.png"), "图 3-3  支付回调处理时序图（PaymentServiceImpl.handleCallback）",
    [
        "入口为 PaymentController.callback 与 InnerFinController.handleCallback。方法先校验 sign 非空，为空抛 PAY_003"
        "“签名校验失败”；真实渠道验签为 TODO 占位，故当前仅做空值校验。随后以 idempotentKey = channel:platformTradeNo "
        "查询，命中则直接 return true（幂等，不重复记账）。",
        "按 outTradeNo（即 payNo）查支付流水，无记录抛 PAY_006。若 amount 与 pay_amount 不一致，先落 callbackJson/platformTradeNo "
        "并标记 recon_status=2（差异），再抛 PAY_001；注意该 update 与后续 throw 同处 @Transactional，异常会使报文更新回滚，"
        "实际不留痕，属“先落报文再处理”契约的落地偏差（详见第 4 章）。",
        "tradeStatus≠SUCCESS 时对 WAIT/PAYING 条件更新为 3 失败并落报文，返回 true；SUCCESS 时对 status∈{0,1,2} 条件更新为 2 成功、"
        "net_amount=pay_amount-fee、写 idempotentKey、recon_status=0，更新行数>0 才调 notifyOrderPaid 回执 OMS。"
        "notifyPaid 失败仅记 recon_status=2 差异、不回滚本地支付成功（跨域尽力而为）。",
    ],
)

doc.h2("3.4  渠道对账匹配时序图")
doc.figure(
    p("04_渠道对账匹配时序图.png"), "图 3-4  渠道对账匹配时序图（ReconciliationServiceImpl）",
    [
        "importPlatformBill：逐行按 reconNo=RE+日期+渠道+行号 计算后 selectCount，已存在则 continue 跳过（幂等），"
        "否则插入 match_status=0 待匹配、platform_amount 取账单值、system_amount=0，返回实际导入行数。注意：重复导入不抛 REC_001，"
        "而是静默跳过，与契约“整批跳过返回已存在条数/抛 REC_001”存在差异。",
        "autoMatch：查该日该渠道 match_status=0 的待匹配行，逐条调 matchOne 并 try/catch BizException（单条失败不影响整批），"
        "最后汇总 total/matched/platformOnly/systemOnly/amountDiff/pendingPoolCount。matchOne 通过 findPayment 优先按 "
        "platform_trade_no 精确匹配，退化用 orderNo 作为 payNo 匹配；系统无流水置 PLATFORM_ONLY(2)，金额(±0.01)或时间窗(±30 分钟)"
        "不满足置 AMOUNT_DIFF(4) 或 PLATFORM_ONLY(2)，三要素命中置 MATCHED(1) 并回写 systemAmount、method=ORDER_NO_AMOUNT_TIME、window=30，"
        "同步把 payment.recon_status 置 1 已平。",
        "markDiff：差异行（状态∈{2,3,4,5}）经 postAdjustment 按 diffType 补记流水（幂等键 RECON:reconNo:PAY/REFUND），"
        "再置 match_status=diffType、idempotentFlag=1、resolveTime、handlerEmpId、remark。重要边界：autoMatch 只遍历平台 PENDING 行，"
        "从不补建“系统单边(3)”新行，systemOnly 统计恒为 0，也无“超 3 日转人工告警”，与契约 BR-27 存在差异。",
    ],
)

doc.h2("3.5  支付回调分支活动图")
doc.figure(
    p("05_支付回调分支活动图.png"), "图 3-5  支付回调分支活动图（决策流程视图）",
    [
        "本图以活动图形式呈现 handleCallback 的完整决策链，突出分支与终止点：sign 为空→PAY_003 终止；idempotentKey 命中→直接返回 true；"
        "按 payNo 查无记录→PAY_006 终止；amount≠pay_amount→落报文标记差异并抛 PAY_001；tradeStatus≠SUCCESS→置失败并返回；"
        "SUCCESS→条件更新成功、写幂等键、recon=待对账，更新行数>0 才回执 OMS，OMS 失败仅标记差异。",
        "边界：成功分支的幂等性由“条件更新 status∈{0,1,2}+idempotentKey 唯一”双重保证，重复回调因幂等键命中在更早分支直接返回，"
        "不会重复记账；失败/金额不符分支的报文落库同事务回滚问题见第 4 章。",
    ],
)

doc.h2("3.6  对账差异补账活动图")
doc.figure(
    p("06_对账差异补账活动图.png"), "图 3-6  对账差异补账活动图（markDiff → postAdjustment）",
    [
        "markDiff 先校验对账明细存在（不存在抛 REC_002“无法匹配转人工”），再校验状态∈{2,3,4,5}（否则抛 REC_002“仅单边/金额不符/挂账可处置”）。"
        "随后按 diffType 分派补账：diffType=2 平台单边且 platformAmount>0 → supplementPayment（补记 fin_payment 收款，"
        "幂等键 RECON:reconNo:PAY，platformTradeNo 已被占用则跳过）；diffType=3 系统单边 → supplementRefund（补记 fin_refund_log，"
        "幂等键 RECON:reconNo:REFUND）；diffType=4 金额不符 → diff>0 补收、diff<0 补退；diffType=5 挂账仅置处理标记不补记流水。",
        "补账均以“来源 reconNo 派生幂等键”保证重复执行不重复记账。最终更新 match_status=diffType、idempotentFlag=1、resolveTime、"
        "handlerEmpId、remark 并返回 ReconVO。差异原因必填由 MarkDiffCmd 的 @NotBlank 在控制层校验（抛 Bean Validation 异常），"
        "而非 service 层抛 REC_003，见第 4 章。",
    ],
)

doc.h2("3.7  日结与 BI 取数泳道图")
doc.figure(
    p("07_日结与BI取数泳道图.png"), "图 3-7  日结与 BI 取数泳道图",
    [
        "以收银日结岗、FIN 支付服务、ETL 数据来源、BI 分析岗四条泳道呈现数据流：收银日结岗发起 GET /inner/fin/payments/received，"
        "PaymentServiceImpl.sumReceived 以 SUM(pay_amount-refund_amount)、pay_status∈{2 成功,4 部分退款}、create_time 范围过滤，"
        "返回已扣退款的门店+营业日+渠道实收合计。",
        "ETL 数据来源（订单/库存域）经 POST /inner/fin/reports/daily-sales 与 /batch-waste 推送宽表，"
        "BiServiceImpl.upsertDailySales（幂等键 日期+门店+SKU+渠道）与 upsertBatchWaste（幂等键 日期+批次）做幂等 upsert；"
        "BI 分析岗经 /bi/dashboard 看板、/reports/metrics/{code} 与企业 :drill 下钻取值，POST /reports/refresh-etl 重算宽表 "
        "grossProfit 与 lossRatio（幂等）。边界：宽表数据本身由外部域推送，refreshEtl 仅做重算不做跨域抽取。",
    ],
)

doc.h2("3.8  发票状态机")
doc.figure(
    p("08_发票状态机.png"), "图 3-8  发票状态机（fin_invoice.issue_status）",
    [
        "状态取值以 FinConstants 为准：0 申请中、1 已开具、2 开具失败、3 已红冲、4 已作废。初始态由 apply 落 0 申请中"
        "（企业抬头缺税号或价税合计≤0 抛 INV_001）；issue 仅对 0 申请中可回填，回填值只能是 1 已开具或 2 开具失败（否则 INV_001），"
        "状态不符抛 INV_002；redFlush 仅对 1 已开具可红冲并转 3；voidInvoice 仅对 0/2 可作废并转 4，否则 INV_002。",
        "边界：真实对接税控/电子发票平台（生成 tax_invoice_no、pdf_url）在 issue 中仅回填外部结果，平台调用为 TODO；"
        "状态机本身无集中状态机类，迁移分散在 InvoiceServiceImpl 各方法内，以代码为准。",
    ],
)

doc.h2("3.9  支付流水状态机")
doc.figure(
    p("09_支付流水状态机.png"), "图 3-9  支付流水状态机（fin_payment.pay_status）",
    [
        "状态取值：0 待支付、1 支付中、2 支付成功、3 支付失败、4 部分退款、5 全额退款。初始写入态只有 1（平台渠道发起）或 2"
        "（现金/余额/离线 POS 即时成功），代码不写入 0；0 仅作为幂等判重与回调状态机的 Where 条件出现。"
        "1→2 由回调成功且金额一致触发；1→3 由回调 tradeStatus≠SUCCESS 触发；2→4 由 refund 累计<pay_amount 触发；"
        "2→5 或 4→5 由 refund 累计=pay_amount 触发；4→4 表示多次部分退款。",
        "重要边界：资金流水只增不改，退款只累加 refund_amount 并转 4/5 态，绝不新增负数流水，否则会打乱对账与报表；"
        "状态迁移一律走条件更新（.eq(pay_status,...)），更新行数为 0 时抛 PAY_005，避免并发下非法迁移。",
    ],
)

doc.h2("3.10  领域类图")
doc.figure(
    p("10_领域类图.png"), "图 3-10  fci-fin 领域类图",
    [
        "上半部分为 9 个 MyBatis-Plus 实体（fin_* 表），标注关键字段：Payment 为支付流水聚合根，RefundLog 以 payId 关联支付；"
        "Reconciliation 以 reconNo/platformTradeNo 关联支付；Invoice、SkuCost、BiMetric、RptDailySales、RptBatchWaste、"
        "CostAllocation 各自独立。下半部分为五个服务契约接口（PaymentService/ReconciliationService/InvoiceService/"
        "SkuCostService/BiService）及对应 Impl，虚线依赖标注各 Impl 操作的实体。字段类型、表名与代码实体逐一对应。",
    ],
)

# ============================================================
# 4 一致性核对
# ============================================================
doc.h1("4  「设计文档 vs 代码」一致性核对")
doc.para(
    "下表逐条比对权威设计文档（需求规格说明书账务/经营分析章节、系统设计说明书、接口契约 PaymentService/ReconciliationService、"
    "90_接口清单总表、91_错误码字典、92_REST 接口一览、93_签名级契约）与 fci-fin-core 现有代码，标注是否一致，"
    "并给出以代码为准的修正说明。重点覆盖支付回调验签与幂等、退款、对账自动匹配、BI 指标/ETL 是否实现、错误码与 REST 路径。",
    indent=True,
)

chk_rows = [
    ["表前缀命名", "契约用 t_payment/t_reconciliation/t_refund_record/t_invoice/t_sku_cost 等",
     "实体 @TableName 统一为 fin_payment/fin_refund_log/fin_invoice/fin_reconciliation/fin_sku_cost/fin_bi_metric/"
     "fin_rpt_daily_sales/fin_rpt_batch_waste/fin_cost_allocation", "否", "以代码为准统一 fin_ 前缀，共 9 张表；分库后 FIN 不跨库写订单域"],
    ["数据访问技术", "设计说明书偏 Spring Data JPA 实体/仓储口径",
     "core pom 引入 mybatis-plus-spring-boot3-starter 3.5.7，Mapper + LambdaQueryWrapper，无 JPA 依赖", "否",
     "以代码为准：数据访问为 MyBatis-Plus；实体仅 @TableName 映射，无 JPA 关联注解"],
    ["回调验签", "契约：验签通过才处理，验签失败抛 PAY_003",
     "handleCallback 仅校验 sign 非空，为空抛 PAY_003；真实渠道 SDK 验签注释为 TODO", "否",
     "验签为占位实现，当前只挡空签名，未做真实验签；上线前须补齐渠道验签"],
    ["回调幂等", "契约：idempotent_key 唯一，命中返回首次结果并抛/返回 PAY_002",
     "命中 idempotentKey 直接 return true，不抛 PAY_002；PAY_002 常量定义未使用", "部分一致",
     "幂等语义正确（不重复记账），但未按契约返回/使用 PAY_002 码"],
    ["回调先落报文再处理", "契约：先落 raw 报文再动业务，失败整笔回滚让平台重试",
     "SUCCESS/失败分支先 update callbackJson 再更新状态，同事务提交；但金额不符分支 update 后抛 PAY_001，同事务回滚使报文未落库", "部分一致",
     "成功/失败分支可留痕；金额不符分支的“落报文”因异常回滚实际不生效"],
    ["退款台账表", "契约：写 t_refund_record（refund_status=0 发起/1 成功）",
     "写 fin_refund_log，注释明确仅承担“退款幂等键+动作留痕”，售后明细归订单域", "否",
     "表名与职责以代码为准：FIN 只留退款动作台账，不写售后明细"],
    ["退款跨域动作", "契约：退款同步扣回积分、整单退款退券（由售后域触发）",
     "refund 内 TODO：扣积分（fci-crm）、退券（rollbackCoupon）由售后域编排，本模块未实现", "否",
     "跨域积分/券回滚未落地，仅原路退款与台账在本模块完成"],
    ["对账导入重复", "契约：同 (reconDate,channel) 重复导入抛 REC_001 或整批跳过返回已存在条数",
     "importPlatformBill 逐行按 reconNo 判已存在则 continue，返回实际导入行数；不抛 REC_001", "否",
     "以代码为准：行级幂等跳过，REC_001 常量定义未使用"],
    ["对账自动匹配系统单边", "契约：autoMatch 对系统侧存在、平台无记录的行补建明细并置 3-系统单边，超 3 日转人工告警",
     "autoMatch 只遍历平台 PENDING 行调 matchOne，从不补建系统单边行，MATCH_SYSTEM_ONLY(3) 无写入点，systemOnly 恒为 0，无超期转人工", "否",
     "系统单边补建与超期告警未实现；autoMatch 仅对平台行做三要素匹配与差异汇总"],
    ["对账匹配要素", "契约：订单号+金额+时间窗三要素同时成立才匹配",
     "findPayment 优先 platform_trade_no 精确匹配、退化 orderNo 作 payNo；金额容差 0.01、时间窗 ±30 分钟", "基本一致",
     "匹配键以平台流水号优先而非订单号，其余要素口径一致"],
    ["差异原因必填错误码", "契约：markDiff 缺原因抛 REC_003 差异原因必填",
     "MarkDiffCmd.remark 用 @NotBlank 在控制层校验（抛 Bean Validation 异常），service 不判空；REC_003 常量未使用", "否",
     "校验前置到 DTO，未以 REC_003 业务码返回"],
    ["挂账额度返回", "92_REST 一览：GET /reconciliations:credit-limit 返回 BigDecimal，错误码 REC_004",
     "GET /reconciliations/credit-used 返回 CreditUsedVO(channel,usedAmount,windowDays)；REC_004 未使用", "否",
     "返回结构为 VO、路径为 credit-used；统计口径 近 7 日 match_status∈{2,5} 且 resolve_time 为空"],
    ["REST 路径", "92_REST 一览：/payments/callback/{channel}、/payments/{payNo}:refund、/reconciliations:import、/reconciliations:auto-match、/reconciliations:credit-limit",
     "代码：/payments/callback、/payments/refund(body RefundCmd)、/reconciliations/import、/reconciliations/auto-match、/reconciliations/credit-used",
     "否", "以代码为准：回调不带 channel 路径段、退款为独立资源、动作统一用斜杠子路径而非冒号"],
    ["BI 指标/ETL 范围", "93 签名级契约：BiQueryService 仅 queryMetric/drillDown/refreshEtl 三方法",
     "BiService 扩展为 15 个方法：指标字典/日销/损耗/看板/queryMetric/drillDown/refreshEtl/cost-allocation/forecast/alerts/宽表 upsert",
     "扩展", "代码在契约外扩展看板、费用分摊、预测、预警、宽表上报，属能力扩展，不冲突"],
    ["ETL 是否真实抽取", "契约/常识：refreshEtl 从订单/库存域抽取重算日销售宽表",
     "refreshEtl 仅对该日 fin_rpt_daily_sales 重算 grossProfit=sale-cost、对 fin_rpt_batch_waste 重算 lossRatio，不做跨域抽取",
     "部分一致", "宽表数据由外部域经 /inner/fin/reports/** 推送；refreshEtl 只做本地重算"],
    ["成本涨幅审批", "契约/BR-14：涨幅超 20% 需提交员工域审批，回填 approvalId",
     "recordCost 计算 needApproval（|Δ|>prev×20%）但仅置 approvalId=null，不阻断、不调审批（TODO）", "否",
     "审批为占位，超阈值调价仍直接落库并留 prev_cost_price"],
    ["发票开票平台", "契约：对接电子发票平台（InvoiceTaxClient）生成税务发票",
     "InvoiceServiceImpl 仅维护申请→回填→红冲/作废状态机与留痕，真实开票/税控调用为 TODO", "否",
     "开票平台对接未实现，tax_invoice_no/pdf_url 靠 issue 外部回填"],
    ["支付前订单校验", "契约：前置 t_order.status=0-待支付且 payAmount 与应收一致",
     "verifyOrderBeforePay 仅校验应收金额一致；OMS 不可用/返回 null 降级放行，不校验订单状态", "部分一致",
     "只校验金额、不校验订单状态，且跨域失败降级为仅本地校验"],
]
doc.table(
    ["设计点", "设计文档口径", "代码实际", "是否一致", "以代码为准的修正说明"],
    chk_rows,
    widths=[1.0, 1.75, 1.95, 0.55, 1.75],
    font_size=7,
)
doc.para(
    "核对结论：本模块“支付发起与回调状态机、原路退款与可退余额控制、渠道对账三要素匹配与差异补账、"
    "SKU 成本登记、日结实收、发票状态机、BI 指标取值/下钻/看板/费用分摊/预测预警、宽表幂等 upsert 与重算”"
    "等核心能力均有代码落地；主要偏差点集中在五类——（1）命名与存储口径（t_ 前缀→fin_ 前缀、JPA→MyBatis-Plus、"
    "t_refund_record→fin_refund_log）；（2）安全与跨域占位（回调验签仅挡空签名、退款扣积分/退券、开票、成本审批均为 TODO）；"
    "（3）对账只覆盖平台侧（系统单边补建与超期告警未实现）；（4）错误码落地不全（PAY_002/PAY_007/REC_001/REC_003/REC_004 "
    "常量定义但未真实抛出）；（5）REST 路径与契约冒号子路径、channel 路径段不同。上述偏差均已在图中按代码真实行为体现，"
    "未做超出代码的臆测设计。",
    indent=True,
)

# ============================================================
# 5 类图与数据模型
# ============================================================
doc.h1("5  类图与数据模型")
doc.h2("5.1  领域类图")
doc.para(
    "领域类图见图 3-10。实体层 9 个 MyBatis-Plus 类与 fin_* 表一一对应，服务层为五个契约接口"
    "（PaymentService、ReconciliationService、InvoiceService、SkuCostService、BiService）及其 Impl。"
    "聚合关系：Payment 为支付流水聚合根，RefundLog 以 payId 一对多挂靠；Reconciliation 通过 reconNo/platformTradeNo "
    "与 Payment 关联（对账匹配时回写 recon_status）；Invoice、SkuCost、BiMetric、RptDailySales、RptBatchWaste、"
    "CostAllocation 各自独立聚合。PaymentServiceImpl 操作 Payment 与 RefundLog；ReconciliationServiceImpl 操作 "
    "Reconciliation 并跨表读写 Payment、RefundLog 完成补账；BiServiceImpl 操作 BiMetric 与两张宽表及 CostAllocation。",
    indent=True,
)

doc.h2("5.2  数据表清单（9 张）")
doc.para(
    "库 fci_fin，表前缀 fin_，共 9 张。物理列名依赖 MyBatis-Plus 默认驼峰转下划线策略。审计口径：Payment 与 RefundLog "
    "为只增不改（无 update_time/is_deleted）；其余表含 create_time/update_time/is_deleted（由 MetaObjectHandler 自动填充）。"
    "下列唯一键/索引依据实体注释与 DDL 约定整理。",
    indent=True,
)
ddl_rows = [
    ["1", "fin_payment", "支付流水（资金事实，只增不改）", "pay_no、idempotent_key(channel:platformTradeNo)；按 order_id、platform_trade_no 查询"],
    ["2", "fin_refund_log", "FIN 侧退款动作台账", "refund_no、idempotent_key；pay_id 关联支付"],
    ["3", "fin_invoice", "电子发票与开票状态机", "invoice_no、tax_invoice_no；按 order_id/member_id/issue_status 查询"],
    ["4", "fin_reconciliation", "渠道对账流水", "recon_no(RE+日期+渠道+行号)；platform_trade_no、match_status、create_time"],
    ["5", "fin_sku_cost", "SKU 成本与调价历史", "按 sku_id、store_id、effective_date 顺序取最新"],
    ["6", "fin_bi_metric", "BI 指标字典（口径唯一声明）", "metric_code、metric_type、status"],
    ["7", "fin_rpt_daily_sales", "日销售宽表（ETL 产出）", "唯一键 stat_date+store_id+sku_id+channel"],
    ["8", "fin_rpt_batch_waste", "批次损耗宽表（ETL 产出）", "唯一键 stat_date+batch_id"],
    ["9", "fin_cost_allocation", "费用分摊明细（券/补贴/佣金）", "alloc_no、source_ref+expense_type 幂等；alloc_amount 之和=total_amount"],
]
doc.table(["#", "表名", "中文", "关键唯一键/索引"], ddl_rows, widths=[0.4, 1.75, 2.1, 2.75], font_size=8)

# ============================================================
# 6 接口与错误码对照
# ============================================================
doc.h1("6  接口与错误码对照")

doc.h2("6.1  动作端点（REST，PaymentController / ReconciliationController）")
act_rows = [
    ["1", "POST", "/payments", "PayCreateVO", "PaymentServiceImpl.createPayment", "PAY_001"],
    ["2", "POST", "/payments/callback", "Boolean", "PaymentServiceImpl.handleCallback", "PAY_001/PAY_003/PAY_006"],
    ["3", "POST", "/payments/refund", "String(refundNo)", "PaymentServiceImpl.refund", "PAY_004/PAY_005/PAY_006"],
    ["4", "GET", "/payments/{payNo}", "PaymentVO", "PaymentServiceImpl.getByPayNo", "PAY_006"],
    ["5", "GET", "/payments", "List<PaymentVO>", "PaymentServiceImpl.getByOrder", "PAY_006"],
    ["6", "GET", "/payments/received", "BigDecimal", "PaymentServiceImpl.sumReceived", "—"],
    ["7", "POST", "/reconciliations/import", "Integer", "ReconciliationServiceImpl.importPlatformBill", "—(重复行跳过)"],
    ["8", "POST", "/reconciliations/{id}/match", "MatchResultVO", "ReconciliationServiceImpl.matchOne", "REC_002"],
    ["9", "POST", "/reconciliations/auto-match", "MatchSummaryVO", "ReconciliationServiceImpl.autoMatch", "—(单条失败忽略)"],
    ["10", "POST", "/reconciliations/{id}/mark-diff", "ReconVO", "ReconciliationServiceImpl.markDiff", "REC_002"],
    ["11", "GET", "/reconciliations/credit-used", "CreditUsedVO", "ReconciliationServiceImpl.creditLimitUsed", "—"],
    ["12", "GET", "/reconciliations", "PageResult<ReconVO>", "ReconciliationServiceImpl.page", "—"],
]
doc.table(["#", "方法", "路径", "出参", "服务方法", "主要错误码"], act_rows,
          widths=[0.35, 0.55, 2.2, 1.1, 1.9, 1.7], font_size=7.5)

doc.h2("6.2  管理端 CRUD 与内部 Feign 端点")
doc.para(
    "管理端资源 CRUD（均带 @PreAuthorize）：/invoices（申请/分页/详情/开具回填/红冲/作废）、"
    "/sku-costs（成本登记/分页/最新成本）、/bi/metrics 与 /bi/metrics/active（指标字典与启用清单）、/bi/sales 与 /bi/wastage"
    "（日销汇总/损耗排行）、/bi/dashboard（看板）、/reports/metrics/{code} 与 :drill（指标取值/下钻）、/reports/refresh-etl"
    "（宽表重算）、/bi/cost-allocations（分摊计算/分页/汇总）、/bi/forecast 与 /bi/alerts（预测/预警）。",
    indent=True,
)
doc.para(
    "内部 Feign 端点（/inner/fin/**，实现 RemoteFinService 九个方法，走 fci-security InnerAuthFilter 内部签名+nonce）："
    "GET /inner/fin/payments/{payNo}（getPayment）、GET /inner/fin/payments/received（sumReceived）、"
    "POST /inner/fin/payments（createPayment）、POST /inner/fin/payments/callback（handleCallback）、"
    "POST /inner/fin/refunds（refund）、GET /inner/fin/sku-costs/latest（latestCost）、"
    "GET /inner/fin/reconciliations/credit-used（creditUsed）、POST /inner/fin/reports/daily-sales（upsertDailySales）、"
    "POST /inner/fin/reports/batch-waste（upsertBatchWaste）。返回壳统一 ApiResult。",
    indent=True,
)

doc.h2("6.3  错误码对照（FIN_ / PAY_ / REC_ / INV_ 逐条真实触发点）")
doc.para(
    "下表逐条列出本模块代码实际抛出或定义的错误码、含义与真实触发点。前缀码段依据 91_错误码字典：PAY_ 支付、REC_ 对账、"
    "INV_ 库存（本模块发票域沿用 INV_001/INV_002 语义）；FIN_ 为本地约定码、ART_003 沿用商品域参数校验语义。",
    indent=True,
)
err_rows = [
    ["PAY_001", "支付金额不符", "createPayment：storeId 为空“收款门店不能为空”；verifyOrderBeforePay 应收≠实付；handleCallback amount≠pay_amount"],
    ["PAY_002", "重复回调", "FinErrors 定义，代码未抛出：handleCallback 幂等命中直接 return true，未使用该码"],
    ["PAY_003", "签名校验失败", "handleCallback：sign 为空（真实渠道验签 TODO）"],
    ["PAY_004", "可退余额不足", "refund：amount 为空/≤0/大于 pay_amount−refund_amount"],
    ["PAY_005", "原支付流水未成功", "refund：pay_status 非 2/4；或条件更新 rows=0"],
    ["PAY_006", "无支付记录", "getByPayNo/getByOrder/handleCallback/refund：查不到支付流水"],
    ["PAY_007", "支付渠道不可用", "FinErrors 定义，代码未抛出（渠道降级未实现）"],
    ["REC_001", "账单重复导入", "FinErrors 定义，代码未抛出：importPlatformBill 重复行 continue 跳过"],
    ["REC_002", "无法匹配转人工", "matchOne/markDiff：对账明细不存在；markDiff 状态不属{2,3,4,5}"],
    ["REC_003", "差异原因必填", "FinErrors 定义，代码未抛出：remark 由 MarkDiffCmd @NotBlank 控制层校验"],
    ["REC_004", "挂账超上限", "FinErrors 定义，代码未抛出（发货限制未实现）"],
    ["INV_001", "开票参数不合法/记录不存在", "InvoiceServiceImpl.apply：企业抬头缺税号、价税合计≤0；issue 回填值非 1/2；require 发票不存在"],
    ["INV_002", "开票状态不允许该操作", "issue/redFlush/voidInvoice：当前 issue_status 不满足前置状态"],
    ["FIN_COST_001", "SKU 无成本记录", "SkuCostServiceImpl.latestCost：findLatest 为空"],
    ["FIN_BI_001", "BI 参数不合法", "BiServiceImpl.allocateCost：cmd.lines 为空“分摊目标不能为空”"],
    ["ART_003", "指标不存在或已停用", "BiServiceImpl.requireMetric：queryMetric/drillDown 取不到 status=1 的指标"],
]
doc.table(["错误码", "含义", "真实触发点（类.方法：条件）"], err_rows, widths=[1.1, 1.9, 4.9], font_size=7.5)

doc.h2("6.4  跨域依赖与降级")
cross_rows = [
    ["fci-oms", "payInfo(orderId) / notifyPaid(orderId,payNo,amount)", "支付前校验应收金额 / 支付成功回执推进订单",
     "payInfo 异常或返回 null 降级为仅本地校验；notifyPaid 失败仅标 recon=2 差异，不回滚本地成功"],
    ["fci-employee", "submitApproval(ApprovalSubmitDTO)（RemoteApprovalService 本地声明，未启用）", "成本涨幅超 20% 审批（BR-14）",
     "approvalId 恒置 null，不阻断落库，未启用"],
    ["fci-crm", "退款扣积分 / rollbackCoupon（TODO）", "售后退款联动", "未实现，由售后域编排"],
]
doc.table(["外部模块", "方法与返回", "用途", "降级规则"], cross_rows, widths=[1.0, 2.5, 1.9, 2.5], font_size=8)
doc.para(
    "说明：本章接口路径、出参与错误码均以 fci-fin-core 控制器与服务实现为准；契约文档中的 t_ 表名、/payments/callback/{channel} "
    "与 /payments/{payNo}:refund 等冒号子路径、BiQueryService 三方法签名与本工程实际实现（fin_ 表名、/payments/refund 独立资源、"
    "BiService 扩展方法）存在差异，已在第 4 章统一说明，不在此重复。",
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