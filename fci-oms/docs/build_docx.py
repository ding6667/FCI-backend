# -*- coding: utf-8 -*-
"""生成 fci-oms（M06）《模块设计.docx》。

严格依据 fci-oms-core 现有 Java 实现，禁止臆测；不改动任何 Java 源码。
统一使用 tools/module_doc_template.py 的 ModuleDoc（微软雅黑标题/宋体正文/深灰表头白字，无蓝色）。
"""
import os
import sys

sys.path.insert(0, r"E:/AAAmy/system-design/tools")
from module_doc_template import ModuleDoc

BASE = r"E:/AAAmy/system-design/项目文件夹/fci-backend/fci-oms"
IMG = os.path.join(BASE, "docs", "图")
OUT = os.path.join(BASE, "模块设计.docx")


def fig(name):
    return os.path.join(IMG, name)


doc = ModuleDoc(
    "智慧零售全链路 BI 系统 · 模块设计",
    "M06 备货交付与售后域（fci-oms）",
    [
        "模块代号：M06",
        "服务名：fci-oms   |   默认端口：9600",
        "代码基线：fci-oms-core（包 com.fci.oms）",
        "数据表：oms_ 前缀业务表 10 张 + t_trade_outbox 事件发件箱",
        "生成日期：2026-12-23",
    ],
)

# ============================================================
# 第 1 章
# ============================================================
doc.h1("1 模块概述与范围")

doc.h2("1.1 服务定位与基本信息")
doc.para(
    "fci-oms（备货交付与售后域，模块代号 M06）是智慧零售全链路 BI 系统中连接“交易达成”与“履约完成”的订单中枢。"
    "它承接下单、支付推进、拣货复核、配送签收、售后工单、退款与赔付补偿等履约全链路，并在内部向支付域（fci-fin）、"
    "会员域（fci-crm）、门店端（fci-store）暴露服务间接口。服务名 fci-oms，注册于 Nacos 命名空间 fci-dev，"
    "直接 HTTP 端口 9600，直连 Swagger 文档地址为 http://localhost:9600/swagger-ui.html。",
    indent=True,
)
doc.para(
    "技术栈：Spring Boot 3.x（JDK 17）、Spring Data JPA + MySQL 单库 fci_retail、Nacos 注册中心与配置中心、"
    "OpenFeign 跨域调用、RabbitMQ 交易事件（发件箱模式）、Redis 幂等占位与缓存、Hutool 工具库、springdoc-openapi。"
    "工程为 Maven 多模块：fci-oms-api 承载对外 Feign 契约（com.fci.oms.api.RemoteOrderService），"
    "fci-oms-core 承载全部实现（controller / service / service.impl / remote / entity / repository / dto / constant / security / mq），"
    "打包 finalName=fci-oms。",
    indent=True,
)
doc.para(
    "代码组织约定：跨域调用统一封装在 remote 包下的 *RemoteClient，并由 RemoteCallSupport.unwrap 统一解包 ApiResult；"
    "状态与业务规则编码集中在 constant.OmsConstants（订单八态、支付/拣货/配送/售后子状态、错误码 OMS_001~OMS_012）；"
    "金额一律 BigDecimal 并按 BR-01 舍入到分；订单主单与明细、折扣、状态日志在同一本地事务内落库。",
    indent=True,
)

doc.para(
    "安全与身份：请求经网关注入 X-User-Id，security 包 HeaderAuthenticationFilter 将其解析为 OperatorUser 并写入 OperatorContext，"
    "业务方法统一以 OperatorContext.currentEmpId() 取操作人；Controller 方法以 @PreAuthorize 声明权限码（如 oms:order:manage、"
    "oms:after-sale:view、oms:pick:manage、oms:delivery:manage），未授权返回 403，保证写操作可审计。",
    indent=True,
)

doc.h2("1.2 数据表概览")
doc.para(
    "本模块以 oms_ 为前缀的 10 张业务表承载领域数据，另有一张跨前缀的 t_trade_outbox 事件发件箱用于交易事件可靠投递。"
    "全部实体的表名、列名与 docs/sql 建表脚本一致，JSON 列（spec_json_snap、shortage_json、evidence_json）以 String 映射，"
    "oms_order.version 映射为 JPA @Version 乐观锁，oms_order_status_log 无软删字段。",
    indent=True,
)
doc.table(
    ["表名", "实体类", "职责"],
    [
        ["oms_order", "TOrder", "订单主单：状态、支付状态、金额、收货/自提信息、幂等键、版本"],
        ["oms_order_item", "TOrderItem", "订单明细行：成交快照、计量方式、复秤重量、退量、替换 SKU"],
        ["oms_order_discount", "TOrderDiscount", "订单优惠明细：折扣类型、基准额、优惠额、优先级"],
        ["oms_order_status_log", "TOrderStatusLog", "订单状态流转日志：from/to、event、操作人、备注"],
        ["oms_pick_task", "TPickTask", "拣货任务：拣货/复核员、缺货标记、复秤差额、顾客确认标记"],
        ["oms_delivery_order", "TDeliveryOrder", "配送单：骑手、距离、承诺送达、签收、超时分钟数"],
        ["oms_after_sale_ticket", "TAfterSaleTicket", "售后工单：类型、占比、快赔、信用分快照、定责、状态"],
        ["oms_refund_record", "TRefundRecord", "退款流水：退款额/渠道、幂等键、退款状态、退券扣分标记"],
        ["oms_compensation", "TCompensation", "赔付补偿：方式、金额、标准额、偏差、审批号、发放状态"],
        ["oms_order_substitute", "TOrderSubstitute", "缺货等价替换：原/替换 SKU、重算金额、差额结算结果"],
        ["t_trade_outbox", "TradeOutbox", "交易事件发件箱：order.paid / order.cancelled 可靠投递与重试"],
    ],
    widths=[1.5, 1.4, 3.5],
)

doc.para(
    "表间关系：oms_order 为主单，oms_order_item / oms_order_discount / oms_order_status_log / oms_pick_task / oms_delivery_order / "
    "oms_after_sale_ticket 均以 order_id 归属订单；oms_compensation 与 oms_refund_record 以 ticket_id 归属售后工单；"
    "oms_order_substitute 以 order_item_id 唯一约束实现“一行最多替换一次”的幂等键。全部表以 is_deleted（0/1）软删，"
    "create_time/update_time 统一为 Instant，金额列精度 (10,2)、重量列精度 (10,3)。",
    indent=True,
)

doc.h2("1.3 业务范围")
doc.bullet("订单受理：创建订单（计价复核、锁库、验券、落单、建支付）、支付推进、取消、支付超时关单、自提核销、状态日志。")
doc.bullet("拣货复核：开始拣货、提交拣货结果（散称复秤补差、多退少不补）、顾客确认补差、缺货上报、缺货等价替换。")
doc.bullet("配送签收：创建配送单、派单、骑手取货、送达签收（超时分钟数判定）、取消配送。")
doc.bullet("售后工单：创建工单（时限、坏果占比核算、快赔免凭证）、六态流转、责任与赔付标准核定、工单闭环定责回写、按批次查工单。")
doc.bullet("退款：发起退款（幂等去重）、退款结果回写、订单支付状态与明细退量回写。")
doc.bullet("赔付补偿：创建赔付单（标准应赔核算、超标审批拦截）、执行发放（现金/积分真实副作用，券/补发降级）。")
doc.bullet("内部接口：支付要素 payInfo、支付回调 notifyPaid、会员未完成订单数/RFM、订单摘要 getOrderBrief、按批次查工单。")

doc.para(
    "业务协同主线：交易达成（POS/小程序/平台来单）→ 订单受理与支付推进 → 拣货复核（含复秤补差、缺货替换）→ 配送签收（或自提核销）→ 售后与退款赔付。"
    "各环节以订单状态为核心线索，通过 oms_order_status_log 串联，并以 ORDER_PAID / ORDER_CANCELLED 交易事件向 BI 与下游域广播，支撑全链路经营分析。",
    indent=True,
)

doc.h2("1.4 明确不在本模块实现的范围")
doc.para(
    "本模块是编排中枢，不亲自维护商品价格、库存数量、券与积分、支付流水、运力调度与审批结论，均通过对应限界上下文完成：",
    indent=True,
)
doc.bullet("商品定价：由 fci-art（PricingService）计算，本模块仅复核成交快照单价是否一致。")
doc.bullet("库存/批次：由 fci-stk 锁批、扣减、按单释放；本模块只发起调用并处理降级。")
doc.bullet("券核销/退券/积分：由 fci-crm 处理；本模块仅按订单券实例号发起验券、确认与积分变动。")
doc.bullet("支付与退款执行：由 fci-fin 创建支付流水与原路退款；本模块只登记退款单与回写状态。")
doc.bullet("运力择优/派单策略、平台来单映射：依赖 fci-omp，当前为 TODO/降级；审批结论依赖 fci-employee 审批中心。")

doc.h2("1.5 跨域依赖")
doc.para(
    "本模块对外通过 Feign 声明依赖下列域，调用封装见 remote 包；所有跨域写操作遵循“本地事务 + 异常补偿/降级”，不开分布式事务。",
    indent=True,
)
doc.table(
    ["来源域", "契约类 / 客户端", "本模块使用的方法", "用途"],
    [
        ["fci-store", "StoreRemoteClient(RemoteStoreService)", "brief(storeId)", "下单前门店校验（营业状态）"],
        ["fci-art", "ArtRemoteClient(RemoteArtService)", "calcPrice(skuId,storeId,qty,memberId)", "逐行计价复核"],
        ["fci-stk", "StkRemoteClient(RemoteInventoryService)", "lockBatch / deductInventory / releaseByOrder", "锁批、扣减、按单释放"],
        ["fci-crm", "CrmRemoteClient(RemoteCrmService)", "snapshot / verifyCouponByInstance / confirmCouponByInstance / rollbackCoupon / addPoints", "会员快照、验券、券确认/退券、积分"],
        ["fci-fin", "FinRemoteClient(RemoteFinService)", "createPayment / getPayment / creditUsed / refund", "建支付、查流水、渠道挂账、原路退款"],
        ["fci-omp", "OmpRemoteClient(RemoteOmpService)", "resolve(cmd)", "平台来单映射（降级）"],
        ["fci-employee", "RemoteEmployeeService", "checkApproved(approvalNo)", "超标赔付审批校验"],
    ],
    widths=[1.0, 2.0, 2.3, 1.6],
    font_size=8.0,
)

# ============================================================
# 第 2 章
# ============================================================
doc.para(
    "跨域调用容错语义：所有写域调用以 try-catch 包裹并按“不阻断主链”处理——门店校验为硬前置（失败即拒单），而会员折扣复核、"
    "渠道挂账、平台映射、验券、券确认、退款等均降级为日志告警；下单主链一旦在锁库后失败，由 compensate 逆序执行 rollbackCoupon 与 "
    "releaseByOrder 补偿，补偿自身失败同样只记录 error 不抛出，避免“补偿失败比下单失败更严重”的资源悬挂。RemoteCallSupport.unwrap "
    "统一把下游非成功码转换为 BizException，将跨域失败纳入同一错误可观测体系。",
    indent=True,
)
doc.page_break()
doc.h1("2 主要业务清单表")
doc.para(
    "下表按“业务—入口—核心方法—核心表—主要错误码”给出本模块 7 类业务的可追溯映射，"
    "入口 Controller 与路径、核心 Service 方法均取源代码真实签名，错误码同时给出常量码（OMS_0xx）与代码中直接书写的字符串码。",
    indent=True,
)
doc.table(
    ["业务", "入口 Controller / 路径", "核心 Service 方法", "核心表", "主要错误码"],
    [
        ["订单受理", "OrderController  /orders、/orders/{orderNo}、/orders/{orderNo}/cancel、/orders/{orderNo}/pickup-verify、/orders/{orderNo}/status-log",
         "OrderServiceImpl.create / getByOrderNo / list / cancel / verifyPickup / statusLog / timeoutClose",
         "oms_order、oms_order_item、oms_order_discount、oms_order_status_log", "OMS_001 OMS_002 OMS_004 OMS_007；ORD_001 ART_007"],
        ["拣货复核", "PickTaskController  /pick-tasks、/{taskNo}/start、/submit、/confirm-diff、/shortage、/shortage/substitute、/substitutes",
         "PickTaskServiceImpl.start / submit / confirmDiff / reportShortage / substitute",
         "oms_pick_task、oms_order_substitute", "OMS_005"],
        ["配送签收", "DeliveryController  /deliveries、/{deliveryNo}/dispatch、/pickup、/arrive、/cancel",
         "DeliveryServiceImpl.create / dispatch / pickup / arrive / cancel",
         "oms_delivery_order", "OMS_011 OMS_001 OMS_002"],
        ["售后工单", "AfterSaleController  /after-sales、/{ticketNo}、/{ticketNo}/handle、/{ticketId}/assess、/{ticketId}/close",
         "AfterSaleServiceImpl.create / handle / assess / closeTicket / listTicketsByBatch",
         "oms_after_sale_ticket、oms_order_status_log", "OMS_008 AFT_001 AFT_002 AFT_003"],
        ["退款", "AfterSaleController  /refunds、/refunds/{refundNo}、/refunds/order/{orderId}、/{refundNo}/finish",
         "RefundServiceImpl.apply / finish / getByRefundNo / listByOrder",
         "oms_refund_record、oms_order_item", "OMS_008 OMS_009"],
        ["赔付补偿", "AfterSaleController  /compensations、/{compNo}、/{compNo}/issue",
         "CompensationServiceImpl.create / issue / standardAmount / refundCash / changePoints / checkApproval",
         "oms_compensation、oms_after_sale_ticket", "COMMON_404 OMS_001 OMS_002"],
        ["内部接口", "InnerOrderController  /inner/order/pay-info、/paid、/members/{memberId}/unfinished-count、/stat、/inner/oms/order/{orderId}、/inner/order/tickets/by-batch",
         "OrderServiceImpl.payInfo+notifyPaid+requireOrder / AfterSaleServiceImpl.listTicketsByBatch",
         "oms_order、oms_after_sale_ticket", "OMS_001 OMS_002 OMS_004"],
    ],
    widths=[0.75, 1.9, 1.65, 1.35, 0.95],
    font_size=7.8,
)

# ============================================================
# 第 3 章
# ============================================================
doc.para(
    "说明：订单受理是唯一同时写 order/item/discount/status_log 四表并跨五域编排的业务；拣货与替换共用 oms_pick_task 与 "
    "oms_order_substitute；售后、退款、赔付围绕 oms_after_sale_ticket 展开。错误码列的 OMS_0xx 取自 OmsConstants 常量，"
    "ORD_001/ART_007/AFT_00x 为代码内直接书写的字符串码，二者在迁移期并存。",
    indent=True,
)
doc.page_break()
doc.h1("3 各业务设计图与说明")
doc.para(
    "本章共 10 张设计图，覆盖用例 1、时序 3、活动 3、泳道 1、状态 1、类图 1。"
    "所有图仅绘制代码中真实存在的分支与状态，跨域 TODO 一律标注为“降级/待接入”，不画成已实现。",
    indent=True,
)

doc.para(
    "图与代码对应原则：每张图的消息/动作均可在源代码定位——时序图参与者即 Spring Bean 类名，消息即方法调用；活动图判定框即 if/switch 分支；"
    "状态图节点即 OmsConstants 的 ORDER_* 常量、边即 setStatus/casPay/casStatus 的调用点。凡代码中以 TODO 注释标记的跨域动作，"
    "均在图注中写为“降级/待接入/契约缺口”，不以已实现呈现，确保图文与代码一致可追溯。",
    indent=True,
)

doc.h2("3.1 用例视图（图 01）")
doc.figure(fig("01_用例图.png"), "图 01  fci-oms 用例图",
           ["参与者：顾客（会员）、门店店员、拣货员、配送骑手、售后客服，以及其他限界上下文（STK/CRM/FIN/ART/OMP/EMP）。",
            "用例按 Controller 真实端点分为订单受理、拣货复核、配送签收、售后工单、退款、赔付补偿、内部接口七个包；"
            "例如订单受理对应 OrderController.create/cancel/verifyPickup，内部接口对应 InnerOrderController.payInfo/notifyPaid。",
            "边界：内部接口（/inner/**）仅供服务间调用，不面向终端用户；创建配送单/派单由系统/门店触发，故关联到其他限界上下文与门店角色。"])

doc.h2("3.2 下单编排时序图（图 02）")
doc.figure(fig("02_下单编排时序图.png"), "图 02  下单编排时序图",
           ["入口 OrderController.create 调用 OrderServiceImpl.create。流程为：幂等判重 → StoreRemoteClient.brief 校验门店营业 → 逐行 ArtRemoteClient.calcPrice 复核计价 → 会员折扣/渠道挂账/平台映射三次降级调用 → persistOrder 落单 → 逐行 StkRemoteClient.lockBatch 锁批 → verifyCouponByInstance 验券（降级）→ FinRemoteClient.createPayment 建支付单。",
            "分支：命中幂等键直接返回原 orderNo；门店为空或 status≠1 抛 ORD_001；SKU 不可售或计价不一致抛 ART_007；任一 RuntimeException 走 compensate，先 crm.rollbackCoupon 退券再 stk.releaseByOrder 释放库存，最后删除 redis 幂等键并抛出原异常触发本地事务回滚。",
            "边界与设计差异：代码为“先落单再锁库”（persistOrder 在 lockBatch 之前，以便锁批回填 orderId），与契约文档“先锁库后落单”的顺序不同；会员折扣复核、渠道挂账、平台映射、验券四处均为 try-catch 降级，失败不阻断下单。"])

doc.h2("3.3 支付回调与状态推进时序图（图 03）")
doc.figure(fig("03_支付回调状态推进时序图.png"), "图 03  支付回调与状态推进时序图",
           ["入口 InnerOrderController.payInfo 走 OrderServiceImpl.requireOrder 返回支付要素；InnerOrderController.notifyPaid 调用 OrderServiceImpl.notifyPaid。",
            "分支：当前状态非 0-待支付时，若已是 2-待拣货或 5-待自提则幂等返回，否则抛 OMS_002；支付金额与 receivableAmount 不等抛 OMS_004；casPay（UPDATE ... WHERE status=0）返回 0 抛 OMS_002。",
            "推进：自提单置 5-待自提并生成 pickupCode，配送单置 2-待拣货并 createPickTask；写 PAY_SUCCESS 日志；经 TradeEventPublisher 写 t_trade_outbox 并发布 ORDER_PAID；confirmCouponByInstance 确认券（降级）。",
            "边界：notifyPaid 不直接调用库存扣减与积分发放——真实扣库/送分由下游消费 ORDER_PAID 事件完成，这与契约文档“payOrder 内联 deductInventory/addPoints”不同。"])

doc.h2("3.4 售后核定与赔付时序图（图 04）")
doc.figure(fig("04_售后核定与赔付时序图.png"), "图 04  售后核定与赔付时序图",
           ["AfterSaleServiceImpl.assess 先校验状态（非 0/1 抛 OMS_008）与 deadline（超时抛 AFT_001），经 CrmRemoteClient.snapshot 取信用分快照（降级为 null 视为非快赔），computeStandard 以占比×基准核算；standard>receivedAmount 抛 AFT_003，非快赔且无凭证抛 AFT_002，随后回写 approvedAmount 与 status=1。",
            "CompensationServiceImpl.create 以 (ticketId, compType) 幂等判重，standardAmount(reasonCode) 计算标准应赔；diff>0 且带 approvalId 时经 RemoteEmployeeService.checkApproved 校验，未通过仅告警保持待审批、不可达降级待人工；写 oms_compensation(status=0-待发放)。",
            "issue 按 compensType 分派：现金走 FinRemoteClient.getPayment+refund 真实退款，积分走 CrmRemoteClient.addPoints 真实变动；券（无 issueCoupon）与补发（无内部端点）降级仅记录；成功则 status=1 并回写工单 finalAmount→待顾客确认。",
            "边界：超赔审批校验为真实跨域调用，但本模块不发起审批单提交（approvalId 由外部传入），与契约文档“ApprovalService.submit/decide”链路存在差异。"])

doc.h2("3.5 拣货复秤与缺货替换活动图（图 05）")
doc.figure(fig("05_拣货复秤与缺货替换活动图.png"), "图 05  拣货复秤与缺货替换活动图",
           ["PickTaskServiceImpl.submit 校验任务必须为 1-拣货中，逐行计算复秤差额（散称金额=净重×2×单价，BR-01 舍入）；存在缺货行则置 4-缺货挂起并写 shortageJson。",
            "分支：最大偏差>10% 且无 approvalId 时 degradeManualReweigh 降级记录并转 2-待顾客确认；有审批则 applyReweigh 后 finishPick；偏差>5% 转 2-待顾客确认；否则 applyReweigh 后 finishPick（订单→4-配送中或 5-待自提）。",
            "多退少不补：refundTotal>0 时调用 FinRemoteClient.refund 原路退差额（失败降级记录待补偿），少收不追加；confirmDiff/reportShortage/substitute 分别覆盖 2→3、1/4→4、4→差额结算的分支。",
            "边界：缺货替换 substitute 中 diff>0 补收仅在本地登记 SUBCHARGE 凭证（在线补差收款无 FIN 端点，属契约缺口），diff<0 走 FIN 退款（降级），全部缺货行替换完成才 finishPick。"])

doc.h2("3.6 售后工单处理活动图（图 06）")
doc.figure(fig("06_售后工单处理活动图.png"), "图 06  售后工单处理活动图",
           ["AfterSaleServiceImpl.create 排除 0-待支付/7-已取消订单（否则抛 OMS_002），按 issueRatio 预填 approvedAmount，到店/外呼且期望额≤50 元置 fastTrackFlag=1，deadline 按线上签收+24h 或线下次日，落工单 status=0 并将订单转 8-售后中。",
            "handle 按 action 分支：1 受理（0→1）、2 提交结果（1→2）、3 完结（2/1→3，finalAmount>approvedAmount 时记录 approvalId）、4 驳回（非 3/5→4）、5 关闭（→5）；其他抛 COMMON_400。",
            "closeTicket 要求 responsibility 非空（否则抛 OMS_008），工单→3-已完结；当该订单无其他未完结工单时订单 8-售后中→6-已完成。",
            "边界：完结分支的审批回传与批次/供应商定责为 TODO（employee 审批中心、STK/PUR 域），图中以“记录 approvalId / TODO”标注，不画成已实现。"])

doc.h2("3.7 退款处理活动图（图 07）")
doc.figure(fig("07_退款处理活动图.png"), "图 07  退款处理活动图",
           ["RefundServiceImpl.apply 先校验工单非 4-已驳回/5-已关闭（否则 OMS_008），以 sha256(orderId:lineSeq|ALL:ticketId) 生成幂等键，命中已存在退款单抛 OMS_009，否则写 oms_refund_record(status=0-已发起)。",
            "回写：累计退款≥实收置 payStatus=4-已全额退款，否则 3-部分退款；lineSeq 非空时回写明细行 returnQty/returnAmount/subStatus=2。",
            "边界：原路退回（FIN）、转补偿券/退券（BR-22）、扣回积分（BR-31）在代码中均为 TODO 注释，未真实执行，图中明确标注。",
            "finish 子流程：退款单已成功再回写抛 OMS_009；否则写 refundStatus/platformRefundNo/failReason，退款成功时记 finishTime。"])

doc.para(
    "配送单与订单状态解耦而联动：订单到 4-配送中后方可创建配送单，配送单自身走 0-待派单→1-已派单→3-配送中→4-已送达，送达签收把订单推到 "
    "6-已完成、拒收推到 8-售后中；配送单的 promise_arrive_time 在创建时锁定，作为 BR-21 超时判定的唯一基准，超时分钟数只用于生成待接入的赔付建议，"
    "不直接触发资金动作。",
    indent=True,
)
doc.h2("3.8 配送签收泳道图（图 08）")
doc.figure(fig("08_配送签收泳道图.png"), "图 08  配送签收泳道图",
           ["泳道：门店/派单员、OMS DeliveryService、骑手、订单域。DeliveryServiceImpl.create 要求订单为 4-配送中（否则 OMS_002），写 oms_delivery_order(status=0-待派单)，运力择优为 TODO(OMP)。",
            "派单 0→1、取货 1→3-配送中（注意 2-取货中常量 DELIVERY_PICKING_UP 存在但未使用，pickup 直接 1→3）、送达 3→4-已送达并计算 overtimeMinutes；签收则订单→6-已完成，拒收则订单→8-售后中。",
            "取消分支：状态为 5-已完成或 6-已取消时抛 OMS_011，否则置 6-已取消。超时赔付仅记 OVERTIME_COMP_PENDING 待接入日志。",
            "边界：创建配送单只能对配送中订单，意味着订单必须先由拣货 finishPick 推进到 4-配送中，链路顺序在状态图中体现。"])

doc.h2("3.9 订单状态机状态图（图 09）")
doc.figure(fig("09_订单状态机状态图.png"), "图 09  订单状态机状态图",
           ["真实转移：0-待支付 →（notifyPaid 支付成功）配送单转 2-待拣货、自提单转 5-待自提；0 →（cancel 或 timeoutClose）7-已取消；2 →（pickTask.start）3-拣货中；3 →（submit/finishPick）4-配送中或 5-待自提；4 →（delivery.arrive）签收去 6-已完成、拒收去 8-售后中；5 →（verifyPickup）6-已完成；6 →（afterSale.create）8-售后中；8 →（closeTicket 无未完结）6-已完成。",
            "重要事实：常量 1-已支付（ORDER_PAID=1）虽在 OmsConstants 定义，但 notifyPaid 以 casPay 直接 0→2/5，1-已支付并不作为真实停留态，图中已注明。",
            "边界：拣货任务状态机独立（0-待拣→1-拣货中→2-待顾客确认→3-已复核，分支 4-缺货挂起），与订单状态并行推进，附注标出。"])

doc.h2("3.10 领域类图（图 10）")
doc.figure(fig("10_领域类图.png"), "图 10  fci-oms 领域类图",
           ["分层：controller（OrderController/PickTaskController/DeliveryController/AfterSaleController/InnerOrderController）→ service.impl（6 个实现）→ remote 客户端与 entity 实体、repository。",
            "依赖：OrderServiceImpl 依赖 Store/Art/Stk/Crm/Fin/Omp 六个 RemoteClient 与 TradeOutbox；CompensationServiceImpl 额外依赖 RemoteEmployeeService；各 ServiceImpl 通过 repository 操作 TOrder 及从属实体。",
            "关联：TOrder 一对多 TOrderItem/TOrderDiscount/TOrderStatusLog/TPickTask/TDeliveryOrder/TAfterSaleTicket；TAfterSaleTicket 一对多 TCompensation/TRefundRecord；TOrderItem 至多一条 TOrderSubstitute（order_item_id 唯一即幂等）。",
            "边界：类图仅列领域关键类与关联，未展开 DTO 与 repository 方法签名，DTO/VO 见 dto 包。"])

# ============================================================
# 第 4 章
# ============================================================
doc.para(
    "覆盖小结：上述 10 图完整覆盖了本模块七类业务的关键路径与分支——下单编排的降级补偿、支付回调的 CAS 与事件驱动、售后核定的快赔与审批、"
    "拣货复秤的多退少不补与缺货替换、退款的幂等登记、配送签收的超时判定，以及订单八态、十张业务表及其领域类关系，"
    "为第 4 章的一致性核对与第 6 章的错误码追溯提供图形依据。",
    indent=True,
)
doc.page_break()
doc.h1("4 「设计文档 vs 代码」一致性核对表")
doc.para(
    "以《2611378-5 系统设计说明书》与《接口契约/OrderService.md、AfterSaleService.md、FulfillmentService.md、"
    "91_错误码字典.md、92_REST接口一览.md》为设计口径，与 fci-oms-core 现有实现逐项核对。结论栏“一致 / 差异 / 未实现”指代码相对设计文档的落地情况。",
    indent=True,
)
doc.table(
    ["#", "核对项", "设计文档口径", "代码实现事实（类.方法）", "结论"],
    [
        ["1", "订单状态机", "0→1-已支付→2-待拣货→3-拣货中→4-配送中/5-待自提→6-已完成，7-取消/8-售后",
         "OrderServiceImpl.notifyPaid 用 casPay 从 0 直接到 2/5，跳过 1-已支付；1 常量存在但不作停留态", "差异"],
        ["2", "下单编排顺序", "calcPrice→lockBatch→verifyCoupon→落单→createPayment（先计锁后落单）",
         "OrderServiceImpl.create：persistOrder 先落单，再 lockBatch，再 verifyCouponByInstance（降级），再 createPayment", "差异"],
        ["3", "支付后扣库与送分", "payOrder 内联 deductInventory、confirmCouponUsage、addPoints",
         "notifyPaid 仅 CAS 状态+建拣货/自提码+写 outbox 发 ORDER_PAID+confirmCoupon（降级），不直调扣库/送分", "差异（改事件驱动）"],
        ["4", "券核销链路", "verifyCoupon(couponCode) / confirmCouponUsage(couponCode)",
         "订单仅持 memberCouponId，使用 verifyCouponByInstance / confirmCouponByInstance，且验券为降级不阻断", "差异"],
        ["5", "售后赔付审批", "ApprovalService.submit/decide，AFT_004 超标准未审批",
         "CompensationServiceImpl.checkApproval 调 RemoteEmployeeService.checkApproved(approvalNo)，未通过阻断/不可达降级，不提交审批单", "差异"],
        ["6", "退款资金动作", "apply→PaymentService.refund + rollbackCoupon + deductPoints",
         "RefundServiceImpl.apply 仅本地登记+订单 payStatus+明细退量回写；FIN 退款/退券/扣积分为 TODO 未执行", "未实现"],
        ["7", "错误码体系", "ORD_/FUL_/AFT_ 前缀（91_错误码字典）",
         "主用 OMS_001~OMS_012，并少量直写 ORD_001/ART_007/AFT_001~003 字符串", "差异"],
        ["8", "REST 路径形态", "/api/v1 前缀 + 冒号动作（/orders/{orderNo}:pay、/after-sales/{ticketId}:assess）",
         "无 /api/v1 前缀，用子路径（/{orderNo}/cancel、/after-sales/{ticketId}/assess），复秤用 /pick-tasks/{taskNo}/submit", "差异"],
        ["9", "拣货复秤阈值", "|差异|≤预算 3% 且≤2.00 元内多退少不补",
         "OmsConstants.REWEIGH_CONFIRM_PERCENT=5（%），另有手工改重阈值 10%", "差异"],
        ["10", "售后受理前置", "订单 status ∈ {6-已完成, 8-售后中}",
         "AfterSaleServiceImpl.create 仅排除 0-待支付/7-已取消，其余状态均可受理", "差异（放宽）"],
        ["11", "快赔阈值", "assess 判定 credit_score≥80 且标准额≤15.00 元",
         "create 用 FAST_TRACK_MAX_AMOUNT=50（渠道+期望额）置 fastTrackFlag；assess 用 80分/15元，两处阈值口径不一", "差异（内部不一致）"],
        ["12", "配送 2-取货中", "配送状态 2-取货中应作为停留态",
         "DeliveryServiceImpl.pickup 从 1-已派单直接置 3-配送中，DELIVERY_PICKING_UP=2 未使用", "差异（未用）"],
        ["13", "缺货补收", "在线补差走 PaymentService 收款",
         "PickTaskServiceImpl.substitute 中 diff>0 仅登记 SUBCHARGE 本地凭证（无 FIN 补收端点，契约缺口）", "未实现"],
        ["14", "支付金额容差", "payAmount 与 receivable 差异 ≤ 0.01 元视为一致",
         "notifyPaid 要求 amount.compareTo(receivableAmount)==0 完全相等，否则 OMS_004", "差异（更严格）"],
    ],
    widths=[0.32, 1.05, 1.75, 2.55, 0.73],
    font_size=7.8,
)
doc.para(
    "补充说明：第 5、6 项反映本模块“资金动作下放、编排上收”的实现取向——售后审批仅做校验不发起、退款仅登记不回退，"
    "均以 TODO 注释标记、未真实执行；第 1、3 项反映状态推进与事件驱动对契约的偏离，需在联调时以本表为准。",
    indent=True,
)

# ============================================================
# 第 5 章
# ============================================================
doc.para(
    "总体评价：本模块代码在编排职责划分、状态日志完整性、本地幂等（order idempotency_key、refund idempotent_key、(ticketId,compType) 判重）"
    "与异常补偿/降级四方面落地扎实；但在状态机单点化、错误码统一、退款与退券的真实资金执行、审批单发起等方面仍处中间态。"
    "上述差异一律以代码事实为准，联调与验收时需逐条确认，不得以设计文档口径替代代码行为。",
    indent=True,
)
doc.page_break()
doc.h1("5 类图与数据模型")
doc.para(
    "领域类图（图 10）已在第 3.10 节给出，本节补充 10 张业务表的清单与关键字段/约束，作为数据模型的落地依据。"
    "表结构、列名以 entity 包 JPA 映射为准，全部单库 fci_retail。",
    indent=True,
)
doc.table(
    ["#", "表名 / 实体类", "职责", "关键字段 / 约束"],
    [
        ["1", "oms_order / TOrder", "订单主单", "order_no(唯一,22)、member_id、store_id、channel、order_type、status、pay_status、goods/discount/freight/pack/receivable/received_amount、member_coupon_id、points_used/gained、expire_pay_time、pickup_code、idempotency_key、version(@Version)、is_deleted"],
        ["2", "oms_order_item / TOrderItem", "订单明细", "order_id、line_no、sku_id、batch_id、product_name_snap/sku_code_snap/spec_json_snap(快照)、weigh_type、qty、est/net/tare_weight、unit_price、discount_amount、pay_amount、return_qty/amount、sub_status、replace_sku_id"],
        ["3", "oms_order_discount / TOrderDiscount", "订单优惠", "order_id、discount_seq、discount_type、ref_no、base_amount、discount_amount、priority、stack_flag、rejected_flag"],
        ["4", "oms_order_status_log / TOrderStatusLog", "状态日志", "order_id、order_no、from_status、to_status、event、operator_type、operator_id、remark（无 is_deleted）"],
        ["5", "oms_pick_task / TPickTask", "拣货任务", "task_no(唯一)、order_id、store_id、picker/checker_emp_id、shortage_flag、shortage_json、reweigh_diff_amount、need_customer_confirm、status、start/finish_time"],
        ["6", "oms_delivery_order / TDeliveryOrder", "配送单", "delivery_no(唯一)、order_id、store_id、rider_emp_id/name/phone、distance_km、promise_arrive_time、dispatch/pickup/arrive_time、sign_status、overtime_minutes、status"],
        ["7", "oms_after_sale_ticket / TAfterSaleTicket", "售后工单", "ticket_no(唯一)、order_id、order_item_id、member_id、store_id、batch_id、supplier_id、type、source_channel、issue_ratio、approved/final/expect_amount、fast_track_flag、member_credit_score、deadline、approval_id、responsibility、status"],
        ["8", "oms_refund_record / TRefundRecord", "退款流水", "refund_no(唯一)、ticket_id、order_id、pay_id、refund_amount、refund_channel、idempotent_key(唯一)、platform_refund_no、coupon_returned、points_deducted、refund_status、apply/finish_time"],
        ["9", "oms_compensation / TCompensation", "赔付补偿", "comp_no(唯一)、ticket_id、order_id、member_id、comp_type、comp_amount、coupon_id、member_coupon_id、points、reason_code、standard_amount、diff_from_standard、approval_id、status"],
        ["10", "oms_order_substitute / TOrderSubstitute", "缺货替换", "sub_no(唯一)、task_no、order_id、order_item_id(唯一幂等)、original/replace_sku_id、qty、original/replace_amount、diff_amount、settle_type、settle_status、settle_ref_no、authorize_type"],
    ],
    widths=[0.32, 1.5, 0.85, 3.73],
    font_size=7.6,
)
doc.para(
    "事件发件箱 t_trade_outbox（TradeOutbox）非业务表，用于订单支付/取消事件的可靠投递：status（0-待发送 1-已发送 2-失败待重试 3-死信）、"
    "retry_count、next_retry_time、payload(json)；由 TradeEventPublisher 在本地事务内落库，事务提交后发送 MQ，失败按下次重试时间补偿。",
    indent=True,
)

# ============================================================
# 第 6 章
# ============================================================
doc.para(
    "索引与并发：oms_order.order_no、idempotency_key 及各子表业务号（task_no/delivery_no/ticket_no/refund_no/comp_no/sub_no）"
    "在代码中按唯一语义使用；oms_order.version 为 JPA @Version 乐观锁，与 casPay/casStatus 的“UPDATE ... WHERE status=?”条件更新"
    "共同实现无锁并发控制。当前不分表，若单表超千万行再按 create_time 月份水平拆分（详见 docs/api-contract.md 第 5 节）。",
    indent=True,
)
doc.page_break()
doc.h1("6 接口与错误码对照")

doc.para(
    "接口分三类：业务动作端点（动作语义、写操作）、管理端查询端点（分页/详情、只读）、内部端点（/inner/**，服务间调用）。"
    "本节按此三类给出路径与 Controller 方法映射，动作端点的错误码在第 6.4 节逐条追溯。",
    indent=True,
)

doc.h2("6.1 业务动作端点（REST）")
doc.table(
    ["方法", "路径", "Controller.方法", "说明"],
    [
        ["POST", "/orders", "OrderController.create", "创建订单（幂等，BR-16 支付超时+10min）"],
        ["GET", "/orders/{orderNo}", "OrderController.get", "订单详情（聚合支付信息，降级）"],
        ["GET", "/orders", "OrderController.list", "订单分页（memberId/storeId/status 过滤）"],
        ["POST", "/orders/{orderNo}/cancel", "OrderController.cancel", "取消订单（仅待支付）"],
        ["GET", "/orders/{orderNo}/status-log", "OrderController.statusLog", "状态流转日志"],
        ["POST", "/orders/{orderNo}/pickup-verify", "OrderController.verifyPickup", "自提核销（5→6）"],
        ["POST", "/pick-tasks/{taskNo}/start", "PickTaskController.start", "开始拣货（0→1，订单→3）"],
        ["POST", "/pick-tasks/{taskNo}/submit", "PickTaskController.submit", "提交拣货结果（复秤补差/缺货挂起）"],
        ["POST", "/pick-tasks/{taskNo}/confirm-diff", "PickTaskController.confirmDiff", "顾客确认补差（2→3）"],
        ["POST", "/pick-tasks/{taskNo}/shortage", "PickTaskController.reportShortage", "缺货上报（→4）"],
        ["POST", "/pick-tasks/{taskNo}/shortage/substitute", "PickTaskController.substitute", "缺货等价替换（差额结算）"],
        ["GET", "/pick-tasks/{taskNo}/substitutes", "PickTaskController.listSubstitutes", "替换记录"],
        ["POST", "/deliveries", "DeliveryController.create", "创建配送单（订单须 4-配送中）"],
        ["POST", "/deliveries/{deliveryNo}/dispatch", "DeliveryController.dispatch", "派单（0→1）"],
        ["POST", "/deliveries/{deliveryNo}/pickup", "DeliveryController.pickup", "取货（1→3）"],
        ["POST", "/deliveries/{deliveryNo}/arrive", "DeliveryController.arrive", "送达签收（超时判定→订单6/8）"],
        ["POST", "/deliveries/{deliveryNo}/cancel", "DeliveryController.cancel", "取消配送（→6）"],
        ["POST", "/after-sales", "AfterSaleController.createTicket", "创建售后工单（BR-23/24/25）"],
        ["POST", "/after-sales/{ticketNo}/handle", "AfterSaleController.handleTicket", "处理工单（受理/提交/完结/驳回/关闭）"],
        ["POST", "/after-sales/{ticketId}/assess", "AfterSaleController.assessTicket", "核定责任与赔付标准额"],
        ["POST", "/after-sales/{ticketId}/close", "AfterSaleController.closeTicket", "工单闭环与定责回写"],
        ["POST", "/refunds", "AfterSaleController.applyRefund", "发起退款（幂等去重）"],
        ["POST", "/refunds/{refundNo}/finish", "AfterSaleController.finishRefund", "退款结果回写"],
        ["POST", "/compensations", "AfterSaleController.createCompensation", "创建赔付单（超标审批拦截）"],
        ["POST", "/compensations/{compNo}/issue", "AfterSaleController.issueCompensation", "执行发放（0→1）"],
    ],
    widths=[0.6, 1.9, 2.0, 1.9],
    font_size=7.6,
)

doc.para(
    "管理端查询按域划分权限：订单查询用 oms:order:view、售后与退款赔付用 oms:after-sale:view、拣货用 oms:pick:view、配送用 "
    "oms:delivery:view；分页入参统一 page/size，底层以 PageRequest 按 create_time 倒序，支持 memberId/storeId/status 任意组合过滤，"
    "返回 PageResult 封装 content/total/page/size，避免前端二次拼装。",
    indent=True,
)

doc.h2("6.2 管理端查询/CRUD 端点")
doc.para(
    "本模块的“管理端 CRUD”以查询与分页为主，写操作集中在动作端点。查询端点均带 @PreAuthorize 权限注解与分页参数（page/size），"
    "列表返回 PageResult，详情返回 VO，不直接返回实体。",
    indent=True,
)
doc.table(
    ["方法", "路径", "Controller.方法", "权限 / 说明"],
    [
        ["GET", "/orders/{orderNo}", "OrderController.get", "oms:order:view 订单详情"],
        ["GET", "/orders", "OrderController.list", "oms:order:view 订单分页"],
        ["GET", "/after-sales", "AfterSaleController.listTickets", "oms:after-sale:view 售后工单分页"],
        ["GET", "/after-sales/{ticketNo}", "AfterSaleController.getTicket", "oms:after-sale:view 工单详情"],
        ["GET", "/refunds/{refundNo}", "AfterSaleController.getRefund", "oms:after-sale:view 退款详情"],
        ["GET", "/refunds/order/{orderId}", "AfterSaleController.listRefunds", "oms:after-sale:view 订单退款流水"],
        ["GET", "/compensations/{compNo}", "AfterSaleController.getCompensation", "oms:after-sale:view 赔付详情"],
        ["GET", "/deliveries", "DeliveryController.list", "oms:delivery:view 配送分页"],
        ["GET", "/deliveries/{deliveryNo}", "DeliveryController.get", "oms:delivery:view 配送详情"],
        ["GET", "/pick-tasks", "PickTaskController.list", "oms:pick:view 拣货分页"],
        ["GET", "/pick-tasks/{taskNo}", "PickTaskController.get", "oms:pick:view 任务详情"],
        ["GET", "/pick-tasks/order/{orderId}", "PickTaskController.listByOrder", "oms:pick:view 订单拣货任务"],
    ],
    widths=[0.6, 1.9, 2.0, 1.9],
    font_size=7.5,
)

doc.h2("6.3 内部 Feign / REST 端点")
doc.table(
    ["方法", "路径", "Controller.方法", "消费方 / 说明"],
    [
        ["GET", "/inner/oms/order/{orderId}", "InnerOrderController.getOrderBrief", "fci-store/OMP：订单摘要（RemoteOrderService.getOrderBrief）"],
        ["GET", "/inner/order/pay-info", "InnerOrderController.payInfo", "fci-fin：支付要素（RemoteOrderService.payInfo）"],
        ["POST", "/inner/order/paid", "InnerOrderController.notifyPaid", "fci-fin：支付成功回执（RemoteOrderService.notifyPaid）"],
        ["GET", "/inner/order/members/{memberId}/unfinished-count", "InnerOrderController.countUnfinishedOrders", "fci-crm：会员未完成订单数（兼容 path/query）"],
        ["GET", "/inner/order/members/{memberId}/stat", "InnerOrderController.memberOrderStat", "fci-crm：近90天 RFM 统计"],
        ["GET", "/inner/order/tickets/by-batch", "InnerOrderController.listTicketsByBatch", "批次召回：按批次查售后工单"],
    ],
    widths=[0.6, 2.4, 2.1, 1.3],
    font_size=7.5,
)

doc.para(
    "内部契约兼容：fci-oms-api 的 RemoteOrderService 以 name=\"fci-oms\" 注册，url 默认 ${fci.oms.base-url:http://localhost:9600}；"
    "另有 /inner/order 兼容路径供 fci-fin、fci-crm 既有 Feign 客户端调用，InnerOrderController 同时兼容 path 变量与 query 参数两种 memberId 传法，"
    "以降低上游改动成本。",
    indent=True,
)

doc.h2("6.4 OMS_ 错误码逐条真实触发点")
doc.para(
    "下表列出 OmsConstants 定义的 OMS_001~OMS_012，并给出代码中真实抛出的类.方法与是否被使用；"
    "另附代码中直接书写的字符串错误码（ORD_001/ART_007/AFT_00x）与通用错误码。",
    indent=True,
)
doc.table(
    ["错误码", "含义", "真实触发点（类.方法 / 场景）", "是否抛出"],
    [
        ["OMS_001", "订单不存在", "OrderServiceImpl.requireOrder/requirePo；AfterSale/Delivery/Compensation 各 create 查订单或工单落空", "是"],
        ["OMS_002", "订单状态不允许", "notifyPaid(非待支付)、cancel(非待支付)、verifyPickup(非待自提)、AfterSale.create(0/7)、Delivery.create(非配送中)", "是"],
        ["OMS_003", "订单已过期", "常量定义，timeoutClose 用 casStatus 关单但不抛此码", "否（未用）"],
        ["OMS_004", "支付金额不符", "OrderServiceImpl.notifyPaid 中 amount≠receivableAmount", "是"],
        ["OMS_005", "拣货状态不允许", "PickTaskServiceImpl.start/submit/confirmDiff/reportShortage/substitute", "是"],
        ["OMS_006", "复秤需顾客确认", "常量定义，复秤超阈值以状态推进表达，未抛此码", "否（未用）"],
        ["OMS_007", "自提核销码错误", "OrderServiceImpl.verifyPickup 核销码为空或不匹配", "是"],
        ["OMS_008", "工单状态不允许", "AfterSaleServiceImpl.handle/assess/closeTicket；RefundServiceImpl.apply", "是"],
        ["OMS_009", "重复退款", "RefundServiceImpl.apply（幂等命中）、finish（已成功再回写）", "是"],
        ["OMS_010", "赔付超标准未审批", "常量定义，CompensationServiceImpl.checkApproval 以阻断/降级表达，未抛此码", "否（未用）"],
        ["OMS_011", "配送状态不允许", "DeliveryServiceImpl.dispatch/pickup/arrive/cancel", "是"],
        ["OMS_012", "订单存在售后", "常量定义，代码未见抛出", "否（未用）"],
        ["ORD_001", "门店不可用（直写）", "OrderServiceImpl.create 门店为空或 status≠1", "是（字符串）"],
        ["ART_007", "SKU 不可售/计价不一致（直写）", "OrderServiceImpl.create 逐行复核", "是（字符串）"],
        ["AFT_001/002/003", "超时限/凭证不足/超实付（直写）", "AfterSaleServiceImpl.assess", "是（字符串）"],
        ["COMMON_400/404/409/500", "参数/不存在/冲突/下游无响应", "各 ServiceImpl 空参校验、查不到、幂等冲突、RemoteCallSupport.unwrap", "是（通用码）"],
    ],
    widths=[1.05, 1.55, 3.05, 0.75],
    font_size=7.6,
)
doc.para(
    "一致性提示：OMS_003/OMS_006/OMS_010/OMS_012 四条在 OmsConstants 中已定义但当前未被抛出，落地时若需严格对齐契约语义应补足；"
    "ORD_001/ART_007/AFT_00x 为契约前缀码在代码中的直写使用，与 OMS_ 常量并存，属错误码体系迁移中间态。",
    indent=True,
)

# ============================================================
# 附录
# ============================================================
doc.para(
    "响应约定：写操作返回业务号（orderNo/refundNo/compNo）或 Void，查询返回 VO，分页统一 PageResult；参数与规则拒绝返回 200+业务码，"
    "鉴权失败 401/403，幂等重复返回首次结果。RemoteCallSupport.unwrap 在下游返回失败码时保留下游错误码转 BizException，"
    "下游无响应转 COMMON_500，保证跨域调用的错误可观测。",
    indent=True,
)
doc.page_break()
doc.h1("附录 生成说明与图清单")
doc.para(
    "本文档由 docs/build_docx.py 调用 tools/module_doc_template.py 的 ModuleDoc 自动生成；全部图形由 docs/图 下同名 .puml "
    "经 tools/puml2png.py（PlantUML + Microsoft YaHei，dpi 约 140-150）渲染为 .png。正文、表格、图注均为黑色/深灰色，无蓝色文字，符合项目模板约束。",
    indent=True,
)
doc.bullet("图 01 01_用例图.png —— 用例图")
doc.bullet("图 02 02_下单编排时序图.png —— 时序图")
doc.bullet("图 03 03_支付回调状态推进时序图.png —— 时序图")
doc.bullet("图 04 04_售后核定与赔付时序图.png —— 时序图")
doc.bullet("图 05 05_拣货复秤与缺货替换活动图.png —— 活动图")
doc.bullet("图 06 06_售后工单处理活动图.png —— 活动图")
doc.bullet("图 07 07_退款处理活动图.png —— 活动图")
doc.bullet("图 08 08_配送签收泳道图.png —— 泳道图")
doc.bullet("图 09 09_订单状态机状态图.png —— 状态图")
doc.bullet("图 10 10_领域类图.png —— 类图")
doc.para(
    "声明：本文档严格依据 fci-oms-core 现有 Java 源码与实验四接口契约核对编写，未臆测未实现功能，未改动任何 Java 源码，"
    "未执行 mvn 构建/启动/测试；跨域 TODO 一律标注为降级/待接入。",
    indent=True,
)

doc.save(OUT)
print("图目录：", IMG)
print("输出：", OUT)