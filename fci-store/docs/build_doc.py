# -*- coding: utf-8 -*-
import os
from docx import Document
from docx.shared import Pt, Inches, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.oxml.ns import qn
from PIL import Image

BASE = r"E:/AAAmy/system-design/项目文件夹/fci-backend/fci-store"
IMG = os.path.join(BASE, "docs", "图")
OUT = os.path.join(BASE, "模块设计.docx")

SONG = "宋体"
HEI = "微软雅黑"

doc = Document()

# 默认样式
normal = doc.styles["Normal"]
normal.font.name = SONG
normal.font.size = Pt(10.5)
normal._element.rPr.rFonts.set(qn("w:eastAsia"), SONG)


def set_run(run, name=SONG, size=10.5, bold=False, color=None):
    run.font.name = name
    run.font.size = Pt(size)
    run.font.bold = bold
    run._element.rPr.rFonts.set(qn("w:eastAsia"), name)
    if color:
        run.font.color.rgb = RGBColor(*color)


def h1(text):
    p = doc.add_paragraph()
    p.space_before = Pt(10)
    r = p.add_run(text)
    set_run(r, HEI, 16, True, (0x1F, 0x3B, 0x73))
    p.paragraph_format.space_before = Pt(14)
    p.paragraph_format.space_after = Pt(6)
    return p


def h2(text):
    p = doc.add_paragraph()
    r = p.add_run(text)
    set_run(r, HEI, 13, True, (0x2F, 0x55, 0x97))
    p.paragraph_format.space_before = Pt(10)
    p.paragraph_format.space_after = Pt(3)
    return p


def para(text, size=10.5, bold=False, indent=False):
    p = doc.add_paragraph()
    r = p.add_run(text)
    set_run(r, SONG, size, bold)
    if indent:
        p.paragraph_format.first_line_indent = Pt(21)
    p.paragraph_format.space_after = Pt(3)
    return p


def bullet(text):
    p = doc.add_paragraph(style="List Bullet")
    r = p.add_run(text)
    set_run(r, SONG, 10.5)
    p.paragraph_format.space_after = Pt(2)
    return p


def add_picture_smart(path, caption, explain, maxw=6.4, maxh=8.6):
    with Image.open(path) as im:
        w, h = im.size
    ratio = min(maxw / (w / 300.0), maxh / (h / 300.0))
    width_in = (w / 300.0) * ratio
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run().add_picture(path, width=Inches(width_in))
    cap = doc.add_paragraph()
    cap.alignment = WD_ALIGN_PARAGRAPH.CENTER
    rc = cap.add_run(caption)
    set_run(rc, HEI, 9.5, True, (0x55, 0x55, 0x55))
    cap.paragraph_format.space_after = Pt(2)
    if explain:
        for line in explain:
            para(line, size=10)


def make_table(headers, rows, widths=None):
    t = doc.add_table(rows=1, cols=len(headers))
    t.style = "Table Grid"
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    hdr = t.rows[0].cells
    for i, h in enumerate(headers):
        hdr[i].text = ""
        r = hdr[i].paragraphs[0].add_run(h)
        set_run(r, HEI, 9, True, (0xFF, 0xFF, 0xFF))
        hdr[i].paragraphs[0].alignment = WD_ALIGN_PARAGRAPH.CENTER
        # 背景色
        tcPr = hdr[i]._tc.get_or_add_tcPr()
        shd = tcPr.makeelement(qn("w:shd"), {qn("w:val"): "clear", qn("w:color"): "auto", qn("w:fill"): "2F5597"})
        tcPr.append(shd)
    for row in rows:
        cells = t.add_row().cells
        for i, val in enumerate(row):
            cells[i].text = ""
            r = cells[i].paragraphs[0].add_run(str(val))
            set_run(r, SONG, 8.5)
    if widths:
        for i, wd in enumerate(widths):
            for row in t.rows:
                row.cells[i].width = Inches(wd)
    doc.add_paragraph().paragraph_format.space_after = Pt(2)
    return t


# ============ 封面标题 ============
title = doc.add_paragraph()
title.alignment = WD_ALIGN_PARAGRAPH.CENTER
rt = title.add_run("fci-store 门店域模块设计说明书")
set_run(rt, HEI, 22, True, (0x1F, 0x3B, 0x73))
sub = doc.add_paragraph()
sub.alignment = WD_ALIGN_PARAGRAPH.CENTER
rs = sub.add_run("模块 M04 ｜ 门店运营与收银 ｜ 子系统 STORE\n——基于现有代码、与权威设计文档一致性核对后修订")
set_run(rs, SONG, 12, False, (0x44, 0x44, 0x44))
doc.add_paragraph()
meta = doc.add_paragraph()
meta.alignment = WD_ALIGN_PARAGRAPH.CENTER
rm = meta.add_run("代码基线：fci-store-core / com.fci.store ｜ 文档口径：以代码为准\n生成日期：2026-12-19")
set_run(rm, SONG, 10, False, (0x66, 0x66, 0x66))

# ============ 1 模块概述与范围 ============
h1("1  模块概述与范围")
para("fci-store（门店运营与收银域，模块代号 M04）是果链智联全渠道水果零售系统的门店侧业务中台。模块以 Spring Cloud 微服务形态交付，采用 fci-bom / api 多模块拆分，核心实现位于 fci-store-core，对外暴露 REST 动作端点与内部 Feign 契约 RemoteStoreService（brief / briefs / delivery）。数据层以 JPA 实体只读消费 10 张 store_* 表，库为 fci_retail，服务端口 9300。", indent=True)
para("本模块覆盖的业务：门店档案与营业/停业状态、门店证照与食安台账、收银台与设备、收银台班次排班与收银员开班/离岗、交接班、称重计价与手工复秤、日结与长短款分级处理、店内预订与核销。", indent=True)
para("不在本模块范围（与需求规格说明书一致）：电子秤/打印机等硬件驱动、第三方支付清结算、自建物流配送调度、供应链金融与税务申报等；这些能力以标准接口/其他微服务提供，本模块只做业务编排与降级。", indent=True)
para("跨域依赖：员工域 fci-employee（RemoteEmployeeService：排班取员工、审批校验）、账务域 fci-fin（FinSettlementClient：日结分渠道实收取数）；CRM / OMS 会员与订单摘要为降级型依赖（不可达时跳过校验、不阻断主流程）。", indent=True)
para("说明：本文所有设计图严格依据 fci-store-core 现有代码绘制；凡与《系统设计说明书》《UML 模型集》《接口契约》《类图》等权威文档不一致之处，均在第 4 章一致性核对表中列明，并统一以代码为准。", indent=True)

# ============ 2 主要业务清单 ============
h1("2  主要业务清单")
para("下表汇总本模块主要业务、入口、核心服务方法、涉及数据表与主要错误码，作为第 3 章设计图的索引。", indent=True)
biz_rows = [
    ["门店档案管理", "StoreAdminController(/stores)", "StoreAdminService.create/update/delete/page; StoreService.getStore", "store_store", "STORE_001/STORE_011/STR_001"],
    ["门店营业/停业", "StoreActionController(/stores/{id}:status)", "StoreService.updateBusinessStatus", "store_store", "STR_001"],
    ["附近门店查询", "StoreActionController(/stores:nearby)", "StoreService.listOpenStores", "store_store", "—"],
    ["证照管理/到期预警", "StoreLicenseController(/store-licenses)、StoreActionController(:license-check)", "StoreLicenseService.*; StoreService.checkLicenses", "store_store_license", "STR_001/STORE_011"],
    ["食安台账", "FoodSafetyLedgerController(/food-safety-ledgers)", "FoodSafetyLedgerService.create/page", "store_food_safety_ledger", "—"],
    ["收银台/设备", "CounterController(/counters)", "CounterService.create/update/delete/page", "store_counter", "STORE_011"],
    ["班次排班/开班", "ShiftController(/shifts:schedule)、CounterShiftController(/counter-shifts,/cashier-shifts)", "ShiftService.schedule; CounterShiftService.createShift/openCashierShift/closeCashierShift", "store_counter_shift / store_cashier_shift_detail", "STR_007/COMMON_409/STORE_002/STORE_003"],
    ["临时换班", "ShiftController(/shifts/{id}:change)", "ShiftService.changeShift", "store_counter_shift", "STR_003/COMMON_404"],
    ["交接班", "ShiftController(/shifts:handover)、ShiftHandoverController(/shift-handovers)", "ShiftService.handover; ShiftHandoverService.create/confirm", "store_shift_handover", "STR_004/STORE_009/STORE_011"],
    ["称重计价", "SettlementController(/weighings)、WeighingRecordController(/weighing-records)", "SettlementService.recordWeighing; WeighingRecordService.save", "store_weighing_record", "STR_002/COMMON_409"],
    ["手工复秤", "SettlementController(/weighings/{id}:manual-reweigh)", "SettlementService.manualReweigh", "store_weighing_record", "STR_003/COMMON_400"],
    ["日结与长短款", "SettlementController(/settlements:daily,/settlements/{id}:handle-diff)、DailySettlementController(/daily-settlements)", "SettlementService.dailySettle/handleDiff; DailySettlementService.submit/review", "store_daily_settlement", "STR_004/STR_005/COMMON_400"],
    ["离线收银准入", "SettlementController(/settlements:offline-allowed)", "SettlementService.offlineSettleAllowed", "store_store", "STR_006"],
    ["店内预订核销", "ReservationController(/reservations)", "ReservationService.create/verify/cancel/page", "store_reservation", "STORE_005/STORE_006/STORE_008/STORE_011"],
    ["门店简报/配送(内部)", "InnerStoreController(/inner/store/*)", "StoreService.findBrief/findBriefs/findDelivery", "store_store", "—（未命中返回 null 不报错）"],
]
make_table(["业务", "入口 Controller（路径）", "核心服务方法", "核心表", "主要错误码"], biz_rows,
           widths=[1.05, 1.7, 2.35, 1.35, 1.35])

# ============ 3 各业务设计图 ============
h1("3  各业务设计图与说明")
para("本章按业务逐一给出设计图，每张图均依据现有代码绘制，图后文字说明关键流程、状态与边界。", indent=True)

h2("3.1  门店域用例图")
add_picture_smart(os.path.join(IMG, "01_门店域用例图.png"), "图 3-1  门店域系统用例图",
    ["按代码中的控制器与服务方法梳理出四类参与者（收银员、门店店长/值班经理、区域经理/总部、其他微服务）及其用例。收银员聚焦称重、复秤、交接、预订、食安；店长/值班经理覆盖档案、营业状态、证照、收银台、排班换班、日结与差异处置；区域经理负责档案、营业状态、证照与附近门店查询；其他微服务经 /inner/store/* 内部 Feign 取门店简报与配送信息。"])

h2("3.2  门店营业/停业状态")
add_picture_smart(os.path.join(IMG, "02_门店营业状态机.png"), "图 3-2  门店营业状态机",
    ["门店以 status=1 表示营业/有效，非 1 视同“不存在或已停业”。getStore、checkLicenses、listOpenStores 均以 status==1 作为门槛判定（否则抛 STR_001）。updateBusinessStatus(storeId,status,reason,operatorEmpId) 仅校验门店存在即直接写 status，权限为 store:status:update。以代码为准：未强制“停门前无未完结订单”，也未联动 ChannelSync 关闭线上可售（属跨域降级，未实现）。"])

h2("3.3  收银台班次排班与开班")
add_picture_smart(os.path.join(IMG, "03_排班与开班时序图.png"), "图 3-3  排班与开班时序图",
    ["ShiftService.schedule 先校验收银台存在且 status=1（否则 STR_007），再按“收银台+日期+班次”判重（重复抛 COMMON_409），随后调用 CounterShiftService 同时写入 store_counter_shift（status=0）与 store_cashier_shift_detail（remark=排班生成、shiftStart=now、startCash=0）。收银员开班/离岗为独立端点：POST /cashier-shifts、PUT /cashier-shifts/{id}/close（shiftEnd=now）。CounterShift.status：0-已排班、2-换班。"])

h2("3.4  交接班流程（泳道图）")
add_picture_smart(os.path.join(IMG, "04_交接班泳道图.png"), "图 3-4  交接班泳道图",
    ["ShiftService.handover 一次调用即完成 create + confirm：先校验同店同收银台同日期是否存在 status=0 的交接班（存在则 STR_004“存在未日结班次”），再创建 ShiftHandover(status=0)，随后 confirm 计算 diffAmount：diff==0 置 status=1（平账），否则 status=2（有差异待值班经理复核），并写 checkerEmpId、signTime。也可用 POST /shift-handovers 与 PUT /shift-handovers/{id}/confirm 分步执行；confirm 时若原 status≠0 抛 STORE_009。"])

h2("3.5  称重计价与手工复秤")
add_picture_smart(os.path.join(IMG, "05_称重计价与手工复秤活动图.png"), "图 3-5  称重计价与手工复秤活动图",
    ["电子秤称重：tare>gross 抛 STR_002；net=gross−tare，散称金额=net×2×unitPrice 按 0.01 HALF_UP 舍入（元/500g 换算，系数 2 为单位换算非翻倍）。称重前 verifyOrderBrief 校验订单摘要，OMS 不可达降级跳过。称重流水以 weighSource=1 只插入、不更新。手工复秤：approvalId 为空直接 STR_003；向 employee 域校验审批，FALSE 拒绝、null（跨域不可达）降级放行并告警；随后追加新行 weighSource=4，diff=原金额−新金额，|diff|>阈值（默认 5.00）置 diffFlag=1，原记录永不 UPDATE。以代码为准：每次改重均要求审批单，阈值仅用于差异标记，未按“2%”区分。"])

h2("3.6  日结与长短款差异处理")
add_picture_smart(os.path.join(IMG, "06_日结与长短款差异处理活动图.png"), "图 3-6  日结与长短款差异处理活动图",
    ["日结前置：当日交接班必须全部 status==1，否则 STR_004。应收 receivable=各交接班 saleAmount 之和；实收 received=按支付渠道向 FIN 汇总（单渠道不可达计 0 降级）；diff=received−receivable，按判定树分级：|Δ|≤0.50→1 平账、≤5.00→2、>5.00→3。以 (门店,收银台,bizDate,收银员) 幂等键覆盖写日结单；dailySettle 固定 counter=0、cashier=0。diffLevel≥2 时审批中心不可达仅记录“待人工复核”（approvalId=null），status=diffLevel==1?1:0。handleDiff 要求 reason 非空（STR_005），diffLevel==3→status=3 挂账待核、否则→2 复核已平；review 仅允许 status∈{0,3}→2。"])

h2("3.7  交接班与日结单状态机")
add_picture_smart(os.path.join(IMG, "07_交接班与日结状态机.png"), "图 3-7  交接班与日结单状态机",
    ["上图两个状态机的取值均以代码为准。交接班 ShiftHandover.status：0 待确认 →（confirm 且 diff==0）1 平账 /（diff≠0）2 有差异；非 0 再 confirm 抛 STORE_009。日结单 DailySettlement.status：submit/dailySettle 生成 0 待结（diffLevel≥2）或 1 平账（diffLevel==1）；handleDiff 在 diffLevel==3 时置 3 挂账待核、否则置 2；review 将 0 或 3 推进到 2 复核已平。"])

h2("3.8  店内预订与核销状态机")
add_picture_smart(os.path.join(IMG, "08_预约核销状态机.png"), "图 3-8  店内预订状态机",
    ["ReservationService.create：定金不得超预估总额（STORE_005）、自提截止须晚于当前（STORE_006），生成预订号与 6 位取货码，默认 status=0（可由入参指定），balanceAmount=total−deposit。verify 仅在 status==2 时允许，置 3 已核销并回写 orderId；cancel 仅在 status∈{1,2} 且已过 pickupDeadline 时置 4 超时取消，否则统一抛 STORE_008。状态语义（0 已创建、1 待取货、2 待核销、3 已核销、4 已取消）依据代码约束推断，0/1 的推进由上游业务维护。"])

h2("3.9  食安台账（说明）")
para("食安台账 FoodSafetyLedgerService 为典型 CRUD：create 按 storeId、ledgerType、bizDate、skuId、batchId、recordJson、operatorEmpId、checkerEmpId、checkResult、attachmentUrl 落库；page 支持按门店、台账类型、营业日期区间（bizDateFrom/To）分页查询。该业务无独立流程分支，已纳入图 3-1 用例图与图 3-10 类图，此处不再单列流程图。以代码为准：checkLicenses 的“齐证检查”目前只查证照表，未联动食安台账缺日判定。", indent=True)

h2("3.10  证照到期预警与齐证检查")
add_picture_smart(os.path.join(IMG, "09_证照到期预警与齐证检查活动图.png"), "图 3-9  证照到期预警与齐证检查活动图",
    ["checkLicenses(storeId,bizDate)：先校验门店存在且 status=1（否则 STR_001），today 取 bizDate 或当前日期，按 validTo 升序取门店证照，逐条计算 daysToExpire、expired（validTo<today）、warning（未过期且 validTo≤today+warnDays，默认 60），汇总 total/expired/warning 计数返回。expiryWarnings(warnDays) 全局扫描全部证照并过滤出到期或临期清单。证照 CRUD 支持 create/update/软删；listByStore 对已过期证照将 verifyStatus 置 2。"])

# ============ 4 一致性核对表 ============
h1("4  「设计文档 vs 代码」一致性核对")
para("下表逐条列出权威设计文档（需求/设计说明书、UML 模型集、接口契约、类图、泳道图）中的设计点，与 fci-store-core 现有代码比对，标注是否一致，并给出以代码为准的修正说明。", indent=True)
chk_rows = [
    ["表命名前缀", "类图08 用 t_store/t_counter…", "实体 @Table 为 store_store/store_counter…（docs/sql/05_STORE_门店运营与收银.sql 10 张）", "否(命名口径)", "统一为 store_ 前缀：store_store、store_store_license、store_food_safety_ledger、store_counter、store_counter_shift、store_cashier_shift_detail、store_shift_handover、store_weighing_record、store_daily_settlement、store_reservation"],
    ["营业状态变更updateBusinessStatus", "契约含停业前置订单校验+联动ChannelSync+权限", "StoreServiceImpl 仅 findById 后 setStatus", "部分", "代码仅落 status；跨域渠道联动与订单前置校验降级未实现，权限点 store:status:update"],
    ["齐证检查checkLicenses", "契约“证照与食安台账齐证检查”", "仅查 store_store_license 统计过期/临期", "部分", "未联动食安台账缺日判定；参数 bizDate 由 Date 收敛为 LocalDate"],
    ["称重回写订单", "契约 recordWeighing 回写 t_order_item.net_weight/pay_amount", "代码显式降级跳过（跨域无写契约）", "否", "以代码为准：不跨域直写 OMS 表，保留 TODO 待 OMS 提供回写契约"],
    ["称重计价口径", "net=gross−tare；0.01 舍入；皮重>毛重 STR_002", "与代码一致（net×2×unitPrice, HALF_UP）", "是", "—"],
    ["手工复秤审批", "契约：|新-原|超 2% 阈值才必须审批", "代码：approvalId 空即 STR_003；阈值仅用于 diffFlag(默认5.00)", "否", "代码更严格：每次改重均需审批单，差异超阈值仅打标记，不阻断"],
    ["日结应收口径", "契约：应收取订单汇总、单边差异转对账池、diff≥2 生成审批单", "代码：应收=Σ交接班saleAmount；实收=FIN分渠道；orderCount=0；无对账池；审批中心不可达仅记待人工", "否", "以代码为准：应收取交接班销售额，审批/对账降级为人工"],
    ["日结差异分级", "0.50 / 5.00 判定树", "classifyDiff 阈值一致", "是", "—"],
    ["日结幂等", "uk(门店,收银台,日期,收银员) 覆盖", "findBy… and 覆盖写；dailySettle 固定 counter=0/cashier=0", "是", "—"],
    ["差异处置handleDiff", "契约前置 status∈{0,3}", "代码未校验当前 status，diffLevel==3→3 否则→2", "否", "代码无状态前置校验，直接按 diffLevel 推进"],
    ["离线收银offlineSettleAllowed", "契约：离线≤2h 且券/价未过期", "仅校验门店 status=1 返回 true（时长校验 TODO）", "否", "未实现离线时长与券价有效期校验，仅做门店可营业判定"],
    ["排班schedule", "STR_007/SYS_002；一表一班次一负责人", "counter不存在或≠1→STR_007；重复→COMMON_409；同时建班次+明细", "基本一致", "错误码细化为 STR_007/COMMON_409；schedule 同步生成收银员排班明细"],
    ["交接班handover前置", "契约：前置本班日结完成（查日结单）", "代码：校验同店同收银台同日期存在 ShiftHandover.status=0 则 STR_004", "语义差异", "以代码为准：前置为“无未确认交接”；日结前置另在 dailySettle 校验 handover.status=1"],
    ["换班changeShift", "契约：status→2、新增明细行、写审批单", "代码：审批(可降级)通过后仅改 cashierEmpId+status=2", "否", "代码不新增明细、不写审批单；审批不可达时告警放行"],
    ["预订状态机", "类图/契约未定义 Reservation.status 语义", "create默认0；verify仅2→3；cancel仅1/2且超时→4", "补充", "新增图 3-8 明确 0/1/2/3/4 状态与迁移"],
    ["证照/食安实体字段", "类图08 StoreLicense 缺 warnDays/regulatorCheckDate；FoodSafetyLedger 缺 attachmentUrl/ledgerType", "实体均含上述字段", "补充", "以代码实体为准补全字段"],
    ["REST 接口范围", "92_REST一览仅核心 10 条(31~40)", "实现含 10 类资源管理端 CRUD + 13 条动作端点 + /inner/store/*", "扩展", "实现超出文档一览属能力扩展，不冲突；动作端点见第 6 章"],
]
make_table(["设计点 / 图", "设计文档口径", "代码实际", "是否一致", "以代码为准的修正说明"], chk_rows,
           widths=[1.3, 1.7, 1.75, 0.7, 2.35])
para("核对结论：本模块核心业务（称重计价、差异分级、日结幂等、排班建双表）与设计文档一致；主要偏差点集中在“跨域联动降级”（门店停业渠道同步、称重订单回写、审批中心/对账池、离线时长校验）与“表名/字段命名口径”（t_* → store_*）。上述偏差均已在图中按代码真实行为体现，不做超出代码的臆测设计。", indent=True)

# ============ 5 类图 / 数据模型 ============
h1("5  类图与数据模型")
h2("5.1  领域类图")
add_picture_smart(os.path.join(IMG, "10_门店运营收银领域类图.png"), "图 5-1  门店运营与收银领域类图",
    ["依据 fci-store-core 现有实体与服务接口绘制：10 个实体均标注真实字段，实体间为一对多聚合/关联（Store 聚合证照、食安台账、收银台、班次、交接班、称重、日结、预订）；下层为 11 个 Service 接口及其依赖关系。类图中的字段命名、类型与表名（store_*）与代码实体逐一对应。"])

h2("5.2  数据表清单（10 张）")
para("库 fci_retail，DDL 权威文件 docs/sql/05_STORE_门店运营与收银.sql；实体为只读消费，列名依赖默认物理命名策略。", indent=True)
ddl_rows = [
    ["1", "store_store", "门店档案", "uk_store_store_code(store_code)"],
    ["2", "store_store_license", "门店证照", "idx_license_store / idx_license_expire"],
    ["3", "store_food_safety_ledger", "食安台账", "idx_ledger_store_date / idx_ledger_batch"],
    ["4", "store_counter", "收银台与设备", "uk_counter_counter_code(counter_code)"],
    ["5", "store_counter_shift", "收银台班次岗位表", "uk_counter_shift(counter_id,shift_date,shift_time)"],
    ["6", "store_cashier_shift_detail", "收银员排班明细表", "uk_cashier_shift(cashier_emp_id,counter_id,shift_date,shift_time)"],
    ["7", "store_shift_handover", "交接班记录", "uk_handover(counter_id,shift_date,shift_time)"],
    ["8", "store_weighing_record", "称重与复秤记录", "uk_weighing_record_weigh_no(weigh_no)"],
    ["9", "store_daily_settlement", "日结单与长短款核对", "uk_settlement(store_id,counter_id,biz_date,cashier_emp_id)"],
    ["10", "store_reservation", "店内预订与定金锁货", "uk_reservation_book_no(book_no)"],
]
make_table(["#", "表名", "中文", "关键唯一键"], ddl_rows, widths=[0.4, 2.0, 1.6, 3.4])
para("审计：除 store_weighing_record（CreateOnly，无 update_time/is_deleted，只允许插入）外，其余表软删 is_deleted=1 并由 @SQLRestriction(\"is_deleted = 0\") 过滤。", indent=True)

# ============ 6 接口与错误码对照 ============
h1("6  接口与错误码对照")
h2("6.1  动作端点（REST）")
act_rows = [
    ["1", "GET", "/stores/{storeId}", "StoreVO", "StoreService.getStore", "STR_001"],
    ["2", "GET", "/stores:nearby", "List<StoreVO>", "StoreService.listOpenStores", "—"],
    ["3", "POST", "/stores/{storeId}:status", "Void", "StoreService.updateBusinessStatus", "STR_001"],
    ["4", "GET", "/stores/{storeId}:license-check", "LicenseCheckVO", "StoreService.checkLicenses", "STR_001"],
    ["5", "POST", "/shifts:schedule", "String scheduleNo", "ShiftService.schedule", "STR_007/COMMON_409"],
    ["6", "POST", "/shifts:handover", "Void", "ShiftService.handover", "STR_004"],
    ["7", "GET", "/shifts:current-cashier", "EmployeeVO", "ShiftService.currentCashier", "STR_007"],
    ["8", "POST", "/shifts/{shiftId}:change", "Void", "ShiftService.changeShift", "STR_003/COMMON_404"],
    ["9", "POST", "/weighings", "WeighingVO", "SettlementService.recordWeighing", "STR_002/COMMON_409"],
    ["10", "POST", "/weighings/{weighId}:manual-reweigh", "BigDecimal", "SettlementService.manualReweigh", "STR_003/COMMON_400"],
    ["11", "POST", "/settlements:daily", "DailySettlementVO", "SettlementService.dailySettle", "STR_004"],
    ["12", "POST", "/settlements/{id}:handle-diff", "Void", "SettlementService.handleDiff", "STR_005"],
    ["13", "GET", "/settlements:offline-allowed", "Boolean", "SettlementService.offlineSettleAllowed", "STR_006"],
]
make_table(["#", "方法", "路径", "出参", "服务方法", "主要错误码"], act_rows,
           widths=[0.35, 0.6, 2.4, 1.15, 1.95, 1.35])

h2("6.2  管理端资源 CRUD 端点与内部接口")
para("管理端 CRUD（T3 起已建，保留原有资源路径）：/stores（新增/变更/软删/详情/分页）、/store-licenses（新增/变更/软删/按门店清单/到期预警）、/food-safety-ledgers（录入/分页）、/counters（增删改查）、/counter-shifts（新增/修改/分页）、/cashier-shifts（开班/离岗/分页）、/shift-handovers（登记/确认/详情/分页）、/weighing-records（新增/分页）、/daily-settlements（提交/复核/分页）、/reservations（创建/核销/取消/分页）。内部只读接口：GET /inner/store/brief、/inner/store/briefs、/inner/store/delivery（经 InnerAuthFilter 验签，只读幂等）。", indent=True)

h2("6.3  错误码对照")
para("STR_ 码段（门店与收银，逐字口径，取代旧 STORE_0xx 业务定义）：", indent=True)
err_rows = [
    ["STR_001", "门店不存在或已停业", "getStore / checkLicenses / updateBusinessStatus / offlineSettleAllowed"],
    ["STR_002", "皮重大于毛重", "SettlementService.recordWeighing"],
    ["STR_003", "手工改重未审批", "SettlementService.manualReweigh / ShiftService.changeShift"],
    ["STR_004", "存在未日结班次", "ShiftService.handover / SettlementService.dailySettle / DailySettlementService.submit"],
    ["STR_005", "差异原因必填", "SettlementService.handleDiff"],
    ["STR_006", "离线收银超时", "SettlementService.offlineSettleAllowed"],
    ["STR_007", "收银台未排班", "ShiftService.schedule / currentCashier"],
    ["COMMON_400", "记录不存在/状态不允许", "manualReweigh/dailySettle/handleDiff/review/changeShift"],
    ["COMMON_409", "唯一键冲突/重复", "schedule 班次重复、称重流水号冲突"],
]
make_table(["错误码", "含义", "触发点"], err_rows, widths=[1.2, 2.4, 4.2])
para("管理端 CRUD 实现另使用 STORE_00x 内部码（与 STR_ 并存）：STORE_001 门店编码已存在、STORE_002 收银台班次已存在、STORE_003 收银员排班明细已存在、STORE_005 定金超过预估总额、STORE_006 自提截止时间非法、STORE_008 预订不存在或状态不允许、STORE_009 交接班状态不允许、STORE_011 记录不存在。", indent=True)

h2("6.4  跨域依赖与降级")
cross_rows = [
    ["employee（SYS）", "RemoteEmployeeService.briefs / checkApproved", "已接入", "审批不可达 → 换班/改重降级放行并告警"],
    ["fin（FIN）", "FinSettlementClient.sumReceived", "已接入", "单渠道不可达 → 该渠道实收计 0，不阻断日结"],
    ["OMS 订单", "RemoteOrderService.getOrderBrief", "降级", "不可达 → 跳过称重订单校验（订单已取消仅告警）"],
    ["CRM 会员", "RemoteCrmService.snapshotByPhone", "降级", "不可达/未识别 → 按散客处理，不阻断结算"],
]
make_table(["外部模块", "方法与返回", "当前状态", "降级规则"], cross_rows, widths=[1.3, 2.6, 0.9, 2.6])

doc.save(OUT)
print("SAVED:", OUT)
print("exists:", os.path.exists(OUT), "size:", os.path.getsize(OUT))