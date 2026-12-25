# -*- coding: utf-8 -*-
import os
from docx import Document
from docx.shared import Pt, Inches, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.oxml.ns import qn

BASE = r"E:/AAAmy/system-design/项目文件夹/fci-backend/fci-omp"
IMG = os.path.join(BASE, "docs", "图")
OUT = os.path.join(BASE, "模块设计.docx")

IMGS = {
    "usecase": "OMP线上商城_系统用例图.png",
    "seq_mapping": "时序图_平台SKU映射与来单解析.png",
    "act_sync": "活动图_渠道可售量重算下发与锁定.png",
    "state_alloc": "状态图_渠道分配同步状态机.png",
    "seq_mq": "时序图_order-paid事件消费.png",
    "act_catalog": "活动图_线上可售目录聚合.png",
    "act_delivery": "活动图_配送范围校验与维护.png",
    "act_review": "活动图_购买评价流程.png",
    "swim": "泳道图_平台接入与渠道同步编排.png",
    "class": "类图_OMP域类结构.png",
}

CN_FONT = "微软雅黑"

doc = Document()


def set_cn(style, font=CN_FONT):
    style.font.name = font
    rpr = style.element.get_or_add_rPr()
    rfonts = rpr.get_or_add_rFonts()
    rfonts.set(qn("w:eastAsia"), font)


def set_run_cn(run, font=CN_FONT, size=None, bold=None, color=None):
    run.font.name = font
    rpr = run._element.get_or_add_rPr()
    rfonts = rpr.get_or_add_rFonts()
    rfonts.set(qn("w:eastAsia"), font)
    if size:
        run.font.size = Pt(size)
    if bold is not None:
        run.font.bold = bold
    if color:
        run.font.color.rgb = RGBColor(*color)


for sname in ["Normal", "Title", "Heading 1", "Heading 2", "Heading 3"]:
    try:
        set_cn(doc.styles[sname])
    except KeyError:
        pass
doc.styles["Normal"].font.size = Pt(10.5)


def h1(text):
    p = doc.add_heading(level=1)
    r = p.add_run(text)
    set_run_cn(r, size=16, bold=True, color=(0x1F, 0x3A, 0x5F))
    return p


def h2(text):
    p = doc.add_heading(level=2)
    r = p.add_run(text)
    set_run_cn(r, size=13, bold=True, color=(0x2F, 0x55, 0x97))
    return p


def para(text, size=10.5, bold=False, align=None, color=None, space_after=6):
    p = doc.add_paragraph()
    if align == "center":
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run(text)
    set_run_cn(r, size=size, bold=bold, color=color)
    p.paragraph_format.space_after = Pt(space_after)
    p.paragraph_format.line_spacing = 1.25
    return p


def bullet(text, size=10.5):
    p = doc.add_paragraph(style="List Bullet")
    r = p.add_run(text)
    set_run_cn(r, size=size)
    p.paragraph_format.space_after = Pt(2)
    p.paragraph_format.line_spacing = 1.2
    return p


def picture(key, caption, width=6.1):
    path = os.path.join(IMG, IMGS[key])
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run()
    run.add_picture(path, width=Inches(width))
    cp = doc.add_paragraph()
    cp.alignment = WD_ALIGN_PARAGRAPH.CENTER
    cr = cp.add_run(caption)
    set_run_cn(cr, size=9, color=(0x55, 0x55, 0x55))
    cp.paragraph_format.space_after = Pt(10)


def add_table(headers, rows, widths=None, font_size=9):
    t = doc.add_table(rows=1, cols=len(headers))
    t.style = "Table Grid"
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    hdr = t.rows[0].cells
    for i, h in enumerate(headers):
        hdr[i].text = ""
        r = hdr[i].paragraphs[0].add_run(h)
        set_run_cn(r, size=font_size, bold=True)
        hdr[i].paragraphs[0].alignment = WD_ALIGN_PARAGRAPH.CENTER
    for row in rows:
        cells = t.add_row().cells
        for i, val in enumerate(row):
            cells[i].text = ""
            for j, line in enumerate(str(val).split("\n")):
                pp = cells[i].paragraphs[0] if j == 0 else cells[i].add_paragraph()
                r = pp.add_run(line)
                set_run_cn(r, size=font_size)
    if widths:
        for row in t.rows:
            for i, w in enumerate(widths):
                row.cells[i].width = Inches(w)
    doc.add_paragraph().paragraph_format.space_after = Pt(4)
    return t


# ============================ 封面 ============================
tp = doc.add_paragraph()
tp.alignment = WD_ALIGN_PARAGRAPH.CENTER
tr = tp.add_run("fci-omp 线上运营域 模块设计")
set_run_cn(tr, size=26, bold=True, color=(0x1F, 0x3A, 0x5F))
tp.paragraph_format.space_before = Pt(120)

sp = doc.add_paragraph()
sp.alignment = WD_ALIGN_PARAGRAPH.CENTER
sr = sp.add_run("《模块设计》")
set_run_cn(sr, size=16, color=(0x2F, 0x55, 0x97))

doc.add_paragraph()
info = [
    ("模块名称", "fci-omp（线上运营域 / 线上商城）"),
    ("服务坐标", "fci-omp-core，端口 9400，库 fci_retail"),
    ("代码范围", "com.fci.omp.controller / service(.impl) / entity / mq / remote / config"),
    ("依据文档", "需求规格说明书、系统设计说明书、架构图和接口设计、UML 模型集、实验二/三/四/五产物、接口契约(91/92/93)"),
    ("编制口径", "以现有代码为准，反向核对并修正设计文档中的用例图/时序图/活动图/状态图/泳道图/类图"),
    ("日期", "2026-12-19"),
]
t = doc.add_table(rows=0, cols=2)
t.alignment = WD_TABLE_ALIGNMENT.CENTER
for k, v in info:
    cells = t.add_row().cells
    cells[0].text = ""
    r0 = cells[0].paragraphs[0].add_run(k)
    set_run_cn(r0, size=10.5, bold=True)
    cells[1].text = ""
    r1 = cells[1].paragraphs[0].add_run(v)
    set_run_cn(r1, size=10.5)
    cells[0].width = Inches(1.3)
    cells[1].width = Inches(4.8)

doc.add_page_break()

# ============================ 1 模块概述 ============================
h1("1  模块概述与范围")

h2("1.1 模块定位")
para("fci-omp 为「线上线下水果零售」体系的线上运营域（线上商城），负责把本地商品与库存能力对接到自营小程序及第三方外卖/到店平台，"
     "是线上线下共用同一商品、价格、可售量口径的枢纽。模块以 REST 动作端点对外提供运营管理能力，以内部 Feign 契约（/inner/omp/**）"
     "向 STK、OMS 等模块提供渠道可售量查询与刷新，并作为 order.paid 交易事件的订阅方驱动渠道可售量收敛。")

h2("1.2 功能范围（本模块实际代码覆盖）")
for b in [
    "平台接入管理：第三方平台档案的增删改查与同步状态维护（omp_platform）。",
    "平台商品映射：平台 SKU 与本地 SKU 的映射建立、平台来单解析与价差巡检（omp_platform_sku_mapping）。",
    "渠道可售量分配：按 SKU+门店+渠道维护分配比例、分配量、锁定量与同步状态（omp_channel_alloc）。",
    "渠道同步：可售量重算下发、成交锁定回写、同步失败重试。",
    "配送范围与时效：配送区域 CRUD、覆盖校验、经 Feign 取门店配送资料（omp_delivery_area）。",
    "线上可售目录：聚合 ART 可售 SKU 与本地渠道可售量，ART 不可达时降级。",
    "购买评价：评价提交、门店回复、查询与删除（omp_review）。",
    "订单支付事件消费：订阅 order.paid，按幂等表去重后逐行刷新渠道可售量，失败重试进死信。",
]:
    bullet(b)

h2("1.3 边界说明")
para("本模块不直接操作数据库以外的其他服务库，跨域数据一律经 Feign 获取；ART/STK/OMS/CRM 等外部契约在当前代码中以 TODO 占位或降级处理，"
     "相关能力以代码实况为准（详见第 4 章一致性核对）。不在范围：第三方支付清结算、配送调度、OMS 售后工单主体逻辑。")

# ============================ 2 主要业务清单 ============================
h1("2  主要业务清单")
para("下表按代码入口梳理本模块承载的主要业务与关键规则；错误码来源见第 6 章。")
biz_rows = [
    ["B1", "平台档案管理", "PlatformController /platforms", "PlatformService", "平台编码唯一，默认 syncStatus=1/status=1"],
    ["B2", "平台SKU映射", "POST /platform-sku-mappings", "PlatformMappingService.mapSku", "写 mapping_status=1，重复报 COMMON_409"],
    ["B3", "平台来单解析", "POST /platform-orders:resolve", "PlatformMappingService.resolve", "精确命中，禁模糊；缺失 OMP_004、价差 OMP_005"],
    ["B4", "价差巡检", "GET /platform-sku-mappings:price-diff", "PlatformMappingService.patrolPriceDiff", "只读列 mapping_status=2 条目"],
    ["B5", "渠道分配维护", "ChannelAllocController /channel-allocs", "ChannelAllocService", "比例 0~1；sellable=alloc-locked 重算；超量 OMP_002"],
    ["B6", "渠道可售量重算下发", "POST /channels/publish", "ChannelSyncService.publishSellable", "逐渠道重算并置已同步"],
    ["B7", "渠道成交锁定", "POST /channels/locks", "ChannelSyncService.onChannelLock", "锁定量累加，超量 OMP_002"],
    ["B8", "失败同步重试", "POST /channels/retry-failed", "ChannelSyncService.retryFailedSync", "重算合格即恢复"],
    ["B9", "配送范围维护与校验", "/delivery-areas 与 /delivery-areas:check", "DeliveryAreaService", "区域唯一；未覆盖 OMP_006"],
    ["B10", "线上可售目录", "GET /catalog", "CatalogService.listCatalog", "ART 可售 + 本地可售叠加，ART 降级空"],
    ["B11", "购买评价", "/reviews 系列", "ReviewService", "评分 1~5；差评转工单(TODO)"],
    ["B12", "订单支付事件消费", "MQ q.omp.order-paid", "OrderPaidConsumeService", "幂等去重，重试3次进死信"],
    ["B13", "内部可售量查询", "/inner/omp/sellable 等", "ChannelAllocService/PlatformMappingService", "未配置返回 null，不中断跨域降级"],
]
add_table(["编号", "业务", "入口 (REST/MQ)", "服务方法", "关键规则"], biz_rows,
          widths=[0.5, 1.2, 1.9, 2.0, 2.6])

# ============================ 3 各业务设计图 ============================
h1("3  各业务设计图")

h2("3.1 平台接入与渠道同步总览（泳道图）")
para("泳道图按代码真实链路串联：平台运营维护平台档案与 SKU 映射→配置渠道分配→平台来单 resolve 精确解析→触发 publishSellable 重算下发。"
     "图中同时标注了当前代码的桩点：STK 可用量、第三方下发接口均未接入（分别按 total_available=0、按成功处理），与代码一致。")
picture("swim", "图 3-1 平台接入与渠道同步编排泳道图")

h2("3.2 平台 SKU 映射与来单解析（时序图）")
para("mapSku 校验三参→（ART 校验为 TODO）→ skuId<=0 抛 OMP_003 → 取 OperatorContext 门店上下文（空抛 COMMON_400）→ 落库 mapping_status=1、"
     "priceDiffLimit=2.00，重复映射因唯一键冲突转 COMMON_409。resolve 严格按「平台+平台SKU+门店」精确命中：未命中抛 OMP_004；"
     "价差超 priceDiffLimit 置 mapping_status=2、hang_reason=价差超限并抛 OMP_005。localPrice 因 ART 未接入为 null。")
picture("seq_mapping", "图 3-2 平台 SKU 映射与平台来单解析时序图")

h2("3.3 渠道可售量重算、锁定与重试（活动图）")
para("publishSellable 对 sku+store 下所有渠道逐条重算 sellable_qty=alloc_qty-locked_qty，置 sync_status=1、conservative_flag=0 后 saveAll，"
     "异常抛 OMP_001；onChannelLock 累加 locked_qty，计算可售<0 抛 OMP_002；retryFailedSync 扫描 sync_status=2 记录，重算合格即恢复并计数。"
     "图中以三条泳道表达三个入口的实际分支。")
picture("act_sync", "图 3-3 渠道可售量重算、锁定与重试活动图")

h2("3.4 渠道分配同步状态机（状态图）")
para("依据 ChannelAllocServiceImpl 与 ChannelSyncServiceImpl 的状态写入，渠道分配同步状态在「待同步(0)/已同步(1)/同步失败(2)」间流转，"
     "并配合 conservative_flag 表达保守下发；offShelf 将整店该 SKU 分配置回待同步并置保守标志。状态口径严格来自代码而非文档假设。")
picture("state_alloc", "图 3-4 渠道可售量分配同步状态机")

h2("3.5 订单支付事件消费（时序图）")
para("OrderTradeListener 订阅 q.omp.order-paid，先经 OrderPaidConsumeService.beginAttempt 以幂等表 (event_id, consumer=omp.order-paid) 抢占去重；"
     "已成功则直接 ack，否则 execute 校验门店/明细后逐行 publishSellable，成功 markSuccess 后 ack；异常时 markFailure 并按 attempt<3 决定 requeue，"
     "达到上限进入死信 dlq.fci.trade。该链路是代码已落地的能力，较设计文档更完整。")
picture("seq_mq", "图 3-5 order.paid 交易事件消费时序图")

h2("3.6 线上可售目录聚合（活动图）")
para("CatalogController 调 CatalogService.listCatalog，经 RemoteArtCatalogGateway 取 ART 可售 SKU；ART 不可达/返回失败降级空列表并 log.warn，"
     "列表为空直接返回。随后 loadStoreSellable 按门店汇总本地渠道 sellable_qty 叠加到每个 SKU，查询异常降级为空 Map、缺省可售量按 0。")
picture("act_catalog", "图 3-6 线上可售目录聚合活动图（含 ART 降级）")

h2("3.7 配送范围校验与维护（活动图）")
para("checkCoverage 按 store_id+area_code 精确查询，未命中抛 OMP_006；新增/变更前先校验区域唯一（重复 COMMON_409），"
     "并调用 checkGeometry 经 Feign RemoteStoreService.delivery 取门店配送资料——该方法当前为空桩：取到/取不到数据均直接返回、不做几何计算，"
     "外部不可用时静默降级、不阻断保存。apply 时填充 deliveryFee=0、promiseMinutes=45、status=1 等默认值。")
picture("act_delivery", "图 3-7 配送范围校验与维护活动图")

h2("3.8 购买评价（活动图）")
para("提交评价校验三项评分均在 1~5（越界抛 OMP_005），issueType 缺省 NONE、visibleFlag=1；当 issueType!=NONE 时预留 OMS 自动转售后工单（未接入，ticket_id 置空）。"
     "门店可回复（写 reply_content/reply_time）、分页查询与软删除；删除/加载不存在时当前代码复用 OMP_006 表达「评价不存在」（码义错配，见第 4 章）。")
picture("act_review", "图 3-8 购买评价流程活动图")

h2("3.9 系统用例（用例图）")
para("按 8 个 Controller 暴露的端点归纳参与者与用例，覆盖平台档案、映射/来单解析、渠道分配与同步、内部可售量、配送范围、线上目录、评价与 order.paid 消费。"
     "参与者权限码与代码 @PreAuthorize 保持一致。")
picture("usecase", "图 3-9 OMP 线上商城系统用例图")

h2("3.10 OMP 域类图")
para("以现有代码为准绘制的控制类-服务-仓储-实体结构：8 个 Controller、8 个 Service（含 OrderPaidConsumeService 编排类）、6 个 Repository、"
     "6 个实体，以及 MQ/远程门面（OrderTradeListener、RemoteArtCatalogGateway、RemoteStoreService/RemoteArtService Feign）。")
picture("class", "图 3-10 OMP 线上商城域类图", width=6.3)

# ============================ 4 一致性核对 ============================
h1("4  「设计文档 vs 代码」一致性核对表")
para("以代码为准逐项核对需求/设计/契约文档中的设计点与 UML 图，结论如下。凡标「不一致/部分一致」的，均给出以代码为准的修正说明。")
chk_rows = [
    ["平台档案 CRUD\n(92 §2.5 / 类图02、09)", "PlatformController /platforms；PlatformServiceImpl；omp_platform",
     "部分一致", "行为一致；表名文档类图写作 t_platform，代码/DDL 为 omp_platform，以 omp_ 前缀为准"],
    ["mapSku「建立或更新」\n(93 / omp-interface §3.2)", "PlatformMappingServiceImpl.mapSku",
     "不一致", "代码仅「新建」：重复映射因唯一键冲突抛 COMMON_409，无更新分支；priceDiffLimit 固定 2.00，storeId 取自 OperatorContext"],
    ["resolve 映射缺失挂起\n(93 BR-29 / §3.4)", "PlatformMappingServiceImpl.resolve",
     "不一致", "代码未命中直接抛 OMP_004，不写 mapping_status=2/hang_reason；挂起态仅由价差超限触发"],
    ["价差超限挂起 OMP_005\n(93 / §3.4)", "PlatformMappingServiceImpl.resolve",
     "一致", "diff=|platformPrice-mapping.platformPrice|>priceDiffLimit 时置 2 并写 hang_reason=价差超限、抛 OMP_005"],
    ["publishSellable 失败保守下发\n(93 / omp-interface §3.1)", "ChannelSyncServiceImpl.publishSellable",
     "不一致", "代码无第三方下发接口，一律置 sync_status=1/conservative_flag=0；无 min(计算值,上次成功值) 逻辑；仅 saveAll 异常抛 OMP_001（成功桩）"],
    ["onChannelLock 锁定超量\n(93 BR-10)", "ChannelSyncServiceImpl.onChannelLock",
     "一致", "取 OperatorContext.storeId 空抛 COMMON_400，locked 累加，可售<0 抛 OMP_002"],
    ["retryFailedSync 按 sync_time 升序重试\n(omp-interface §3.1)", "ChannelSyncServiceImpl.retryFailedSync",
     "部分一致", "代码扫 sync_status=2 后重算合格即恢复，未按 sync_time 排序，以代码顺序为准"],
    ["可售量口径\n(BR-10 / v_channel_sellable)", "ChannelAllocServiceImpl / ChannelSyncServiceImpl",
     "一致", "sellable_qty=alloc_qty-locked_qty≥0；apply 写前重算不信任入参，负值抛 OMP_002"],
    ["GET /catalog 目录接口\n(92 #41)", "CatalogController /catalog；CatalogServiceImpl",
     "不一致", "文档参数 storeId,keyword,page、依赖 ProductService；代码为 storeId,categoryId,pageNo,pageSize，数据源 ART(RemoteArtCatalogGateway)+本地渠道分配"],
    ["/delivery-areas:check\n(92 #46)", "DeliveryAreaServiceImpl.checkCoverage",
     "不一致", "文档 params 含 address/lng/lat；代码仅 storeId+areaCode 精确匹配，未实现经纬度/电子围栏判定，仅 OMP_006"],
    ["配送区域几何校验\n(BR / 门店配范围)", "DeliveryAreaServiceImpl.checkGeometry",
     "部分一致", "代码经 Feign RemoteStoreService.delivery 取门店资料，但 checkGeometry 为空桩（不做几何计算），异常降级跳过"],
    ["购买评价与差评转工单\n(REQ-ORDER-014)", "ReviewController；ReviewServiceImpl",
     "部分一致", "提交/回复/查询/删除已实现；issueType!=NONE 的 OMS 工单为 TODO（ticketId=null）；错误码复用错配：评价不存在用 OMP_006、评分越界用 OMP_005"],
    ["order.paid 刷新渠道可售\n(活动图02/04、系统设计§)", "OrderTradeListener；OrderPaidConsumeService；RabbitTradeConfig",
     "一致", "代码完整落地：订阅 q.omp.order-paid(topic fci.trade, ORDER_PAID)、幂等表(event_id,consumer)去重、逐行 publishSellable、重试3次进死信 dlq.fci.trade"],
    ["表名前缀\n(类图02/09)", "entity/*；docs/sql/06_OMP_线上商城.sql",
     "不一致", "文档类图用 t_channel_alloc / t_platform_sku_mapping / t_delivery_area / t_platform；代码与权威 DDL 用 omp_ 前缀，以 omp_ 为准"],
    ["内部 Feign 契约 sellable\n(C-OMP-API@1)", "InnerOmpController /inner/omp/sellable",
     "一致", "返回 ApiResult<ChannelSellable>，未配置「SKU+门店+渠道」返回 ok(null)；另落地 ratio/off-shelf/resolve/publish-sellable 共5个内部端点"],
    ["渠道同步接口权限码\n(omp-interface §7.2)", "ChannelSyncController；CatalogController",
     "不一致", "文档 §7.2 标 omp:alloc；代码为 @PreAuthorize('omp:channel:sync')；CatalogController 无权限注解，以代码为准"],
]
add_table(["设计点 / 图来源", "代码位置", "是否一致", "以代码为准的修正说明"], chk_rows,
          widths=[1.8, 2.0, 0.7, 3.7], font_size=8.5)

para("核对结论要点：", bold=True, space_after=2)
for b in [
    "① 业务主干（渠道可售量口径、锁定超量、价差挂起、order.paid 消费）与代码高度一致，且 order.paid 幂等/重试/死信为代码超前的落地能力。",
    "② 主要偏差集中在三类：桩实现（publishSellable 无真实下发、配送几何校验为空、ART/STK 未接入）、语义弱化（resolve 缺失未置挂起、mapSku 无更新）、契约参数/权限码与文档不符（catalog、delivery check、channels 权限码）。",
    "③ 表名统一为 omp_ 前缀（与权威 DDL 一致），类图中的 t_ 前缀应视为历史口径，以代码为准修正。",
    "④ 评价模块存在错误码语义错配（OMP_006/OMP_005 被复用），建议后续整改但当前以代码行为记录。",
]:
    bullet(b, size=10)

# ============================ 5 数据模型 ============================
h1("5  类图与数据模型")
para("类结构见 3.10；本节给出实体与物理表的映射及关键字段口径（源自 entity 类注解与 docs/sql/06_OMP_线上商城.sql）。另 note：TradeEventConsume 映射共享表 t_trade_event_consume。", space_after=4)
dm_rows = [
    ["Platform", "omp_platform", "id(PK)、platform_code(UK)、platform_name、api_type、app_id、commission_rate、auto_accept、sync_status、last_sync_time、status"],
    ["PlatformSkuMapping", "omp_platform_sku_mapping", "id(PK)、platform_id、platform_sku_id、platform_shop_id、sku_id、store_id、platform_price、price_diff_limit、mapping_status、last_sync_time、hang_reason；UK(platform_id,platform_sku_id,store_id)"],
    ["ChannelAlloc", "omp_channel_alloc", "id(PK)、sku_id、store_id、channel、alloc_ratio、total_available、alloc_qty、locked_qty、sellable_qty、conservative_flag、sync_status、sync_time、fail_reason；UK(sku_id,store_id,channel)"],
    ["DeliveryArea", "omp_delivery_area", "id(PK)、store_id、area_code、area_name、polygon_json、radius_km、delivery_fee、free_threshold、promise_minutes、peak_promise_minutes、rider_strategy、time_slots、status；UK(store_id,area_code)"],
    ["Review", "omp_review", "id(PK)、order_id、order_item_id、member_id、sku_id、store_id、score_quality/delivery/service、content、image_json、issue_type、ticket_id、reply_content、reply_time、visible_flag"],
    ["TradeEventConsume", "t_trade_event_consume", "id(PK)、event_id、consumer、event_type、order_no、consume_status、retry_count、error_msg、consume_time；幂等键(event_id,consumer)"],
]
add_table(["实体类", "物理表", "关键字段与约束"], dm_rows, widths=[1.3, 1.8, 5.3], font_size=8.5)
para("共性约定：实体均继承 AuditEntity（create_time/update_time/is_deleted），@SQLRestriction(\"is_deleted = 0\") 实现软删；主键 @GeneratedValue(IDENTITY)；"
     "JSON 列 polygon_json/image_json 用 @JdbcTypeCode(SqlTypes.JSON)。状态枚举：mapping_status(1已映射/2挂起)、sync_status(0待同步/1已同步/2同步失败)。", size=9)

# ============================ 6 接口与错误码 ============================
h1("6  接口与错误码对照")
para("汇总本模块 REST 端点、服务方法、权限码与主要错误码（REST 相对路径，/api/v1 与网关路由由 fci-gateway 决定）。", space_after=4)
api_rows = [
    ["GET/POST/PUT/DELETE /platforms、/{id}、/{id}/sync-status", "PlatformService", "omp:platform", "COMMON_404 / COMMON_409"],
    ["POST /platform-sku-mappings", "PlatformMappingService.mapSku", "omp:mapping", "OMP_003 / COMMON_400 / COMMON_409"],
    ["POST /platform-orders:resolve", "PlatformMappingService.resolve", "omp:mapping", "OMP_004 / OMP_005"],
    ["GET /platform-sku-mappings:price-diff", "PlatformMappingService.patrolPriceDiff", "omp:mapping", "—"],
    ["POST /channels/publish", "ChannelSyncService.publishSellable", "omp:channel:sync", "OMP_001"],
    ["POST /channels/locks", "ChannelSyncService.onChannelLock", "omp:channel:sync", "OMP_002 / COMMON_400"],
    ["POST /channels/retry-failed", "ChannelSyncService.retryFailedSync", "omp:channel:sync", "—"],
    ["GET/POST/PUT/DELETE /channel-allocs、/{id}/sync", "ChannelAllocService", "omp:alloc", "OMP_002 / COMMON_400 / COMMON_409"],
    ["GET/POST/PUT/DELETE /delivery-areas、/delivery-areas:check", "DeliveryAreaService", "omp:delivery-area", "OMP_006 / COMMON_409"],
    ["GET /catalog", "CatalogService.listCatalog", "无（内部/前端直连）", "ART 失败降级空列表"],
    ["GET/POST/DELETE /reviews、/{id}/reply", "ReviewService", "omp:review", "OMP_005 / OMP_006"],
    ["GET /inner/omp/sellable、/channel/ratio；POST /inner/omp/off-shelf、/resolve、/publish-sellable", "ChannelAllocService / PlatformMappingService / ChannelSyncService", "/inner 签名校验", "—"],
]
add_table(["方法 / 路径", "服务方法", "权限码", "主要错误码"], api_rows, widths=[3.0, 2.0, 1.4, 2.0], font_size=8.5)

para("OMP_ 错误码字典（代码实际触发点）：", bold=True, space_after=2)
err_rows = [
    ["OMP_001", "渠道同步失败", "ChannelSyncService.publishSellable(saveAll 异常)"],
    ["OMP_002", "渠道锁定超量", "onChannelLock / ChannelAllocServiceImpl 可售为负"],
    ["OMP_003", "本地 SKU 不存在", "PlatformMappingServiceImpl.mapSku(skuId<=0)；OrderPaidConsumeService 缺明细亦复用"],
    ["OMP_004", "平台商品映射缺失", "PlatformMappingServiceImpl.resolve 未命中"],
    ["OMP_005", "平台价差超限", "PlatformMappingServiceImpl.resolve 价差超限；ReviewServiceImpl 评分越界亦复用"],
    ["OMP_006", "超出配送范围", "DeliveryAreaServiceImpl.checkCoverage；ReviewServiceImpl 评价不存在亦复用"],
]
add_table(["错误码", "含义", "代码实际触发点 / 备注"], err_rows, widths=[1.0, 1.6, 5.8], font_size=8.5)

para("说明：OMP_003/OMP_005/OMP_006 在评价/消费路径存在跨语义复用，属代码现状，已在第 4 章一致性核对中标注，供整改参考。", size=9)

doc.save(OUT)
print("SAVED ->", OUT)