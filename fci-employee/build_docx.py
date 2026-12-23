# -*- coding: utf-8 -*-
"""生成 fci-employee 模块《模块设计.docx》"""
import os
from docx import Document
from docx.shared import Pt, Cm, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.oxml.ns import qn
from docx.oxml import OxmlElement

BASE = r"E:/AAAmy/system-design/项目文件夹/fci-backend/fci-employee"
FIG = os.path.join(BASE, "docs", "图")
OUT = os.path.join(BASE, "模块设计.docx")

doc = Document()

# ---- 基础样式：中文字体 ----
style = doc.styles["Normal"]
style.font.name = "宋体"
style.font.size = Pt(10.5)
style.element.rPr.rFonts.set(qn("w:eastAsia"), "宋体")

# 页面 A4 + 页边距
sec = doc.sections[0]
sec.page_height = Cm(29.7)
sec.page_width = Cm(21.0)
sec.left_margin = Cm(2.2)
sec.right_margin = Cm(2.2)
sec.top_margin = Cm(2.2)
sec.bottom_margin = Cm(2.0)


def set_run_font(run, name="宋体", size=10.5, bold=False, color=None):
    run.font.name = name
    run.font.size = Pt(size)
    run.font.bold = bold
    run._element.rPr.rFonts.set(qn("w:eastAsia"), name)
    if color:
        run.font.color.rgb = color


def heading(text, level=1):
    p = doc.add_paragraph()
    p.style = doc.styles["Heading %d" % level]
    run = p.add_run(text)
    zh = "黑体"
    set_run_font(run, zh, {1: 15, 2: 13, 3: 11.5}.get(level, 11), bold=True,
                 color=RGBColor(0, 0, 0))
    return p


def para(text, size=10.5, bold=False, align=None, space_after=4):
    p = doc.add_paragraph()
    run = p.add_run(text)
    set_run_font(run, "宋体", size, bold)
    if align is not None:
        p.alignment = align
    p.paragraph_format.space_after = Pt(space_after)
    p.paragraph_format.line_spacing = 1.25
    return p


def bullet(text):
    p = doc.add_paragraph(style="List Bullet")
    run = p.add_run(text)
    set_run_font(run, "宋体", 10.5)
    p.paragraph_format.space_after = Pt(2)
    p.paragraph_format.line_spacing = 1.2
    return p


def add_figure(fname, caption, width_cm=15.5):
    path = os.path.join(FIG, fname)
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run()
    run.add_picture(path, width=Cm(width_cm))
    cap = doc.add_paragraph()
    cap.alignment = WD_ALIGN_PARAGRAPH.CENTER
    cr = cap.add_run(caption)
    set_run_font(cr, "楷体", 9.5, bold=True, color=RGBColor(0x40, 0x40, 0x40))
    cap.paragraph_format.space_after = Pt(8)


def set_cell_text(cell, text, bold=False, size=9.5, white=False):
    cell.text = ""
    p = cell.paragraphs[0]
    run = p.add_run(text)
    color = RGBColor(0xFF, 0xFF, 0xFF) if white else RGBColor(0, 0, 0)
    set_run_font(run, "宋体", size, bold, color)
    p.paragraph_format.space_after = Pt(0)
    p.paragraph_format.line_spacing = 1.05


def shade_cell(cell, hexcolor):
    tcPr = cell._tc.get_or_add_tcPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:val"), "clear")
    shd.set(qn("w:color"), "auto")
    shd.set(qn("w:fill"), hexcolor)
    tcPr.append(shd)


def make_table(headers, rows, widths=None, header_fill="404040"):
    t = doc.add_table(rows=1, cols=len(headers))
    t.style = "Table Grid"
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    hdr = t.rows[0].cells
    for i, h in enumerate(headers):
        set_cell_text(hdr[i], h, bold=True, size=9.5, white=True)
        shade_cell(hdr[i], header_fill)
    for row in rows:
        cells = t.add_row().cells
        for i, val in enumerate(row):
            set_cell_text(cells[i], str(val), size=9.0)
    if widths:
        for r in t.rows:
            for i, w in enumerate(widths):
                r.cells[i].width = Cm(w)
    doc.add_paragraph().paragraph_format.space_after = Pt(2)
    return t


# =========================================================
# 封面
# =========================================================
for _ in range(3):
    doc.add_paragraph()
p = doc.add_paragraph(); p.alignment = WD_ALIGN_PARAGRAPH.CENTER
r = p.add_run("fci-employee 员工/人事与账号权限域（SYS）")
set_run_font(r, "黑体", 22, bold=True, color=RGBColor(0, 0, 0))
p = doc.add_paragraph(); p.alignment = WD_ALIGN_PARAGRAPH.CENTER
r = p.add_run("模 块 设 计 说 明 书")
set_run_font(r, "黑体", 22, bold=True, color=RGBColor(0, 0, 0))
for _ in range(2):
    doc.add_paragraph()
meta = [
    ("模块名称", "fci-employee（员工/人事与账号权限域）"),
    ("所属子系统", "SYS（员工管理与账号权限）＋ HR 人事（二期）"),
    ("代码范围", "fci-employee-core / com.fci.employee.*"),
    ("文档口径", "以现有代码为准，对权威设计/UML 文档做一致性核对与修正"),
    ("服务名", "fci-employee（Spring Boot + JPA + Redis）"),
]
for k, v in meta:
    p = doc.add_paragraph(); p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run(k + "：" + v)
    set_run_font(r, "宋体", 11)
doc.add_page_break()

# =========================================================
# 目录（静态）
# =========================================================
heading("目录", 1)
toc = [
    "1  模块概述与范围",
    "2  主要业务清单",
    "3  各业务设计图（图 + 文字说明）",
    "4  「设计文档 vs 代码」一致性核对表",
    "5  类图与数据模型",
    "6  接口与错误码对照",
]
for item in toc:
    para(item, size=11, space_after=3)
doc.add_page_break()

# =========================================================
# 1 模块概述与范围
# =========================================================
heading("1  模块概述与范围", 1)
para("fci-employee 是果链智联（果品零售）系统中承担「员工/人事与账号权限」能力的微服务模块，"
     "对外以服务名 fci-employee 提供 REST 与 Feign 内部接口。模块核心职责是把「员工是谁、属于哪家门店、"
     "当前能否工作、拥有哪些角色与数据范围、可审批多大额度」沉淀为登录、鉴权、审批、排班、考勤、请假、"
     "证照与审计的共同锚点，并实现「入职即开通账号、离岗当日停用」的账号全生命周期管理。")
heading("1.1 功能范围", 2)
for b in [
    "员工档案与账号：入职开通、查询、编辑、扩展档案（合同/紧急联系人/上级/用工类型等）、冻结解冻、重置口令、离职停用、授权额度调整。",
    "角色与权限：角色维护（增删改查、内置角色保护）、权限点树、角色授权（全量替换）、员工角色绑定（全量替换）。",
    "敏感操作审批：审批提交（额度内自动通过 / 超额定位审批人）、审批裁决、审批通过性校验、审批分页查询。",
    "HR 二期人事：班次定义、周排班（批量/复制/发布/锁定）、考勤（打卡导入/日汇总/修正/补卡）、请假与假期余额、员工证照台账。",
    "跨域支撑：按账号装载登录用户（供 fci-auth）、批量员工简要（供 fci-store/oms）、操作审计记录与查询、数据范围（ALL/STORE/SELF）计算、权限码缓存。",
]:
    bullet(b)
heading("1.2 边界说明", 2)
for b in [
    "登录口令校验、令牌签发与会话由 fci-auth 承担；本模块只通过 /inner/employee/load-user 提供身份、状态、角色与权限快照。",
    "门店主数据由 fci-store 维护，本模块经 RemoteStoreService.brief/briefs 只读取门店名称，失败降级不阻断主流程。",
    "薪酬、换班、调岗、离职交接、人事报表不在本轮实现范围（权限种子中的相关权限码不代表功能已交付）。",
    "审批为「额度内自动通过 / 超额单级定位审批人」两态模型，非多级审批链；具体业务单据的写入由各业务域在通过性校验后自行执行。",
]:
    bullet(b)
heading("1.3 技术栈与数据", 2)
para("Spring Boot + Spring Data JPA + Spring Security（方法级 @PreAuthorize） + Redis（登录失败计数、审批序列、权限码缓存）"
     "+ OpenFeign（调用 fci-store）。共 15 张业务表，单库单数据源，统一 employee_ 前缀；全部继承审计基类记录创建/更新时间。")

# =========================================================
# 2 主要业务清单
# =========================================================
heading("2  主要业务清单", 1)
para("下表汇总本模块实现的全部主要业务及其对应控制器、服务与核心实体，作为第 3 章设计图与第 4 章一致性核对的范围依据。")
biz_rows = [
    ["1", "按账号登录取用户", "InnerEmployeeController、AuthQueryController", "EmployeeService.getLoginResult、PermissionCacheService", "Employee/Role/Permission/EmployeeRole/RolePermission"],
    ["2", "员工入职开通账号", "EmployeeController", "EmployeeService.createEmployee", "Employee/EmployeeRole"],
    ["3", "员工档案与扩展档案", "EmployeeController、EmployeeProfileController", "EmployeeService.updateEmployee、EmployeeProfileService", "Employee/EmployeeCertificate"],
    ["4", "账号状态（冻结/解冻/离职停用/重置口令）", "EmployeeController", "EmployeeService.changeStatus/disableOnLeave/resetPassword", "Employee/EmployeeRole/ApprovalRecord"],
    ["5", "角色维护与角色授权", "RoleController、PermissionController", "RoleService、PermissionService、PermissionCacheService", "Role/Permission/RolePermission"],
    ["6", "员工授权（分配角色）与额度", "EmployeeController", "EmployeeService.assignRoles/setApprovalLimit", "Employee/EmployeeRole/Role"],
    ["7", "敏感操作审批", "ApprovalController、InnerEmployeeController", "ApprovalService.submit/decide/checkApproved/checkApprovedByNo", "ApprovalRecord/Employee"],
    ["8", "班次与周排班", "ShiftController、ScheduleController", "ShiftService、ScheduleService", "Shift/WorkSchedule/EmployeeCertificate/Employee"],
    ["9", "考勤管理与补卡修正", "AttendanceController", "AttendanceService.importPunches/recalcDay/fix/patch", "Attendance/AttendanceRecord/WorkSchedule/Shift/LeaveRequest"],
    ["10", "请假与假期余额", "LeaveController、LeaveApprovalSyncJob", "LeaveService.submit/cancel/syncApproval、ApprovalService", "LeaveRequest/LeaveBalance/WorkSchedule"],
    ["11", "员工证照台账", "CertificateController", "CertificateService", "EmployeeCertificate/Employee"],
    ["12", "操作审计", "OperationLogController（横切各 Service）", "OperationLogService.record/pageLogs", "OperationLog"],
]
make_table(["序号", "主要业务", "主要控制器", "主要服务/方法", "涉及实体"], biz_rows,
           widths=[1.1, 3.4, 3.9, 4.6, 4.2])

# =========================================================
# 3 各业务设计图
# =========================================================
heading("3  各业务设计图（图 + 文字说明）", 1)
para("本章按业务逐一给出设计图。图的形态按业务特性选取：整体能力用用例图，状态流转用状态图，"
     "带交互协作的用时序图，含分支/条件的流程用活动图。所有图均严格依据 fci-employee-core 现有代码绘制。")

heading("3.1 系统用例总览（用例图）", 2)
para("下图给出本模块的参与者、主要用例及其包含关系，覆盖账号权限域与 HR 人事域的两类能力。")
add_figure("01_系统用例图.png", "图 3-1  fci-employee 系统用例图", 16.0)
for b in [
    "参与者：系统管理员、门店管理者（店长）、人事/HR 专员、普通员工、审批人；外部调用方 fci-auth（登录取用户）、fci-store（取门店）。",
    "包含关系（以代码为准）：「离职停用」需校验无未完结审批单（EMP_003）；「周排班」保存/发布时复用健康证有效性校验；「请假」提交后走通用审批服务。",
]:
    bullet(b)

heading("3.2 员工账号与排班单状态机（状态图）", 2)
para("员工状态仅 0-离职、1-在职、2-冻结；changeStatus 只允许在职与冻结互转，离职为终态且只能经离职停用进入。"
     "排班单状态为 0-草稿、1-已发布、2-已锁定，单向流转。")
add_figure("02_员工账号状态图.png", "图 3-2  员工账号与排班单状态机", 15.0)
for b in [
    "在职→冻结→在职：changeStatus(2/1)，成功后清理该员工权限缓存 fci:emp:perms。",
    "任意非离职→离职：disableOnLeave 先统计本人待审审批单（存在则 EMP_003 阻断），通过后置 status=0、软删员工角色、清缓存、写 EMP_LEAVE 审计。",
    "排班：草稿→已发布仅可 publish（发布前重校验规则）；已发布→已锁定仅可 lock。",
]:
    bullet(b)

heading("3.3 按账号装载登录用户（时序图）", 2)
para("fci-auth 登录时不直接调用 EmployeeService.login，而是经 /inner/employee/load-user 按账号（登录名/工号/手机号）装载身份，"
     "在 auth 侧完成 BCrypt 口令校验与在职判断。本图反映代码真实链路。")
add_figure("03_时序图_登录装载用户.png", "图 3-3  按账号装载登录用户时序图", 16.0)
for b in [
    "账号未命中返回 data=null，由 auth 统一转换为 AUTH_001，避免账号枚举；口令哈希 pwdHash 一并返回给 auth 校验。",
    "getLoginResult 聚合：启用角色 roleCode、角色对应权限码（经缓存回源）、门店名称（Feign，降级 null）、岗位、授权额度。",
    "注意：走 load-user 链路不会回写 last_login_time；登录回写仅存在于 EmployeeService.login（当前 auth 未走该路径），与团队分工文档「现状缺口」一致。",
]:
    bullet(b)

heading("3.4 员工入职开通账号（时序图）", 2)
para("入职即在同一事务内完成「唯一性校验 → 创建在职账号（口令散列）→ 绑定初始角色 → 写审计」。")
add_figure("04_时序图_员工入职开通.png", "图 3-4  员工入职开通账号时序图", 16.0)
for b in [
    "工号/手机号/登录名任一重复返回 EMP_001；口令为空 COMMON_400；角色无效或停用 EMP_004。",
    "角色绑定采用唯一键 (employee_id, role_id) 幂等写入；工号与登录名创建后不通过普通编辑修改。",
]:
    bullet(b)

heading("3.5 角色维护与角色授权（时序图）", 2)
para("角色授权为全量替换语义：本次提交集合即最终集合，空集合表示清空；仅接受接口权限点（perm_type=3），业务域分组节点不可直接授权。")
add_figure("05_时序图_角色权限授权.png", "图 3-5  角色维护与角色授权时序图", 16.0)
for b in [
    "旧绑定物理删除（避免逻辑删除占用唯一键），再逐条幂等写入；成功后按角色反查持有员工，清理 fci:emp:perms 缓存。",
    "内置角色禁删且编码不可修改；仍被员工持有的自定义角色必须先换绑再删除。",
]:
    bullet(b)

heading("3.6 敏感操作审批提交与裁决（时序图）", 2)
para("通用审批服务以「额度内自动通过 / 超额进入待审并定位审批人」为模型，供改价、报损、退款、调拨、请假等业务域调用。")
add_figure("06_时序图_审批提交与裁决.png", "图 3-6  审批提交与裁决时序图", 16.0)
for b in [
    "幂等：相同 bizType+bizId（或跨模块 bizType+bizNo）已存在待审单时返回原单号；并发双写由唯一键兜底。",
    "额度判定统一走 EmployeeService.withinLimit（含在职校验）；超额度审批人 = 同店在职、具 approval:decide、额度足够的最低者，否则 ADMIN 角色额度足够者，仍无则 APR_001。",
    "裁决：审批人必须为指定 approverEmpId（APR_002）、且在职且额度≥申请额；用条件 UPDATE（decideIfPending）保证仅待审可改，已终态幂等返回。",
    "审批单号 AP+yyyyMMdd+6位当日序列，序列取自 Redis 自增键（TTL 48h）。",
]:
    bullet(b)

heading("3.7 请假申请与审批回写（活动图）", 2)
para("请假为独立闭环：提交时校验类型/时长/年假余额/排班冲突并生成待审单，再调用通用审批；LeaveApprovalSyncJob 每 5 分钟扫描待审单按审批终态回写。")
add_figure("07_活动图_请假申请与审批回写.png", "图 3-7  请假申请与审批回写活动图", 14.5)
for b in [
    "时长口径：同日按自然小时、跨天按每日班次窗口累加，统一向上取 0.5 小时；年假校验余额（HR_004），与已发布/已锁定排班冲突（HR_005）。",
    "回写：审批通过 → 待审转通过(1) 并扣减已有余额档案（无档案不建账）；驳回 → 转驳回(2)。该任务不主动重算考勤，已批准请假在后续考勤重算时参与旷工判定。",
    "撤销仅待审可撤销，非待审返回 COMMON_409。",
]:
    bullet(b)

heading("3.8 周排班批量保存与发布（活动图）", 2)
para("批量保存逐条校验、单条失败不阻断整批；发布与锁定为单向状态流转，发布前再次校验。")
add_figure("08_活动图_排班批量保存与发布.png", "图 3-8  周排班批量保存与发布活动图", 14.5)
for b in [
    "排班校验：班次属于目标门店且启用（HR_002）、员工在职（HR_002）、当日唯一（HR_001）、连续工作不超上限（HR_002）、周工时不超上限（HR_002）、排班日有有效健康证（HR_003）。",
    "连续上限与周工时上限取自 HrProperties 配置（默认 6 天 / 44 小时），非硬编码。",
    "写操作受数据范围约束：非 ALL 范围仅可操作本店（COMMON_403）。唯一键 (employee_id, work_date) 兜底并发重复。",
]:
    bullet(b)

heading("3.9 考勤导入与日汇总重算（时序图）", 2)
para("打卡导入按工号匹配、重复流水跳过，每条被接收流水触发其归属日的日考勤重算；修正与补卡复用同一重算逻辑。")
add_figure("09_时序图_考勤导入与日汇总.png", "图 3-9  考勤导入与日汇总重算时序图", 16.0)
for b in [
    "重算口径：应出勤 = 班次时长 − 休息；实际 = 首末打卡差 − 休息；迟到/早退/加班按班次窗口计算；旷工 = 有排班 + 无打卡 + 当日无已批准请假。",
    "已锁定（lockedFlag=1，如已算薪）的汇总不再被重算覆盖；修正对已锁定记录返回 HR_006，条件更新仅对未锁定生效。",
    "单次导入上限 5000 条；无员工编号/时间、员工不存在等进入失败明细。",
]:
    bullet(b)

heading("3.10 员工证照管理与到期预警（时序图）", 2)
para("证照按员工登记，临期查询按 validTo 计算剩余天数；健康证有效性被排班校验复用。")
add_figure("10_时序图_证照管理与到期预警.png", "图 3-10  员工证照管理与到期预警时序图", 16.0)
for b in [
    "证照不存在/过期返回 HR_007；到期预警按门店员工集合过滤，按 validTo 升序返回。",
    "健康证有效性有两处实现：CertificateServiceImpl 优先查 HEALTH 台账、无命中即回退员工表；ScheduleServiceImpl 在「存在 HEALTH 台账但均不覆盖排班日」时判定为无效（不回退）。排班实际以 ScheduleServiceImpl 为准。",
]:
    bullet(b)

heading("3.11 操作审计记录与查询（时序图）", 2)
para("审计为横切能力：各写操作成功后统一调用 OperationLogService.record；查询需 audit:read 权限。")
add_figure("12_时序图_操作日志记录与查询.png", "图 3-11  操作审计记录与查询时序图", 16.0)
for b in [
    "账号权限域写 module=SYS（员工/角色/审批），HR 二期写 module=HR（排班/考勤/请假/证照/档案）。",
    "审计降级：写入失败仅记 error 日志，不影响主业务；clientIp 缺省时从 X-Forwarded-For 等请求头解析。",
]:
    bullet(b)

heading("3.12 请假申请与审批同步（泳道图）", 2)
para("本图按跨角色泳道展示请假的完整链路：员工提交 → 请假服务校验并落待审单 → 审批服务按额度自动通过或由指定审批人裁决 → 定时任务 syncApproval 回写请假状态并扣减余额。严格对应 LeaveServiceImpl.submit、ApprovalServiceImpl.decide、LeaveServiceImpl.syncApproval 三个代码入口。")
add_figure("13_泳道图_请假申请与审批同步.png", "图 3-12  请假申请与审批同步泳道图", 16.0)
for b in [
    "提交校验：员工存在（COMMON_404）、请假类型合法（COMMON_400）、起止时间合法且时长>0（COMMON_400）、年假余额充足（HR_004）、与已发布/锁定排班不冲突（HR_005）。",
    "审批：申请金额在额度内由 ApprovalServiceImpl.submit 直接置通过；超额时按指定审批人裁决，驳回必须填写意见（APR_002/APR_003），条件 UPDATE 保证幂等。",
    "回写：LeaveApprovalSyncJob 每 5 分钟执行 syncApproval（每批 200 条）；通过则 status 0→1 并扣减假期余额，驳回则 0→2；待审请假单可撤销为 3。",
]:
    bullet(b)

doc.add_page_break()

# =========================================================
# 4 一致性核对表
# =========================================================
heading("4  「设计文档 vs 代码」一致性核对表", 1)
para("本章逐项核对权威设计/UML/契约文档与本模块现有代码的差异。核对原则：以代码为准，"
     "不一致处在「修正说明」列给出落地口径；文档未覆盖而代码已实现的，标注为「代码补充」。")
chk_rows = [
    ["员工与权限领域类图（实验五 11 号）", "entity/*.java", "部分一致",
     "原类图仅含 Employee/Role/Permission/ApprovalRecord/OperationLog，并混入 Store/PricePlan/WasteRecord/TransferOrder（属其他域）。本模块实体实为 15 张（Employee/Role/Permission/EmployeeRole/RolePermission/ApprovalRecord/OperationLog + HR 二期 Shift/WorkSchedule/Attendance/AttendanceRecord/LeaveRequest/LeaveBalance/EmployeeCertificate）。已按代码重绘（见第 5 章图 5-1）。"],
    ["数据表命名（分工文档/契约用 t_ 前缀）", "各实体 @Table", "不一致",
     "文档/分工用 t_employee、t_role、t_work_schedule 等；代码实际为 employee_employee、employee_role、employee_work_schedule 等。以代码 employee_ 前缀为准。"],
    ["包名与签名（契约 com.fruitretail.service.sys）", "com.fci.employee.*", "不一致",
     "契约用 com.fruitretail、t_ 表名、Date 类型；代码用 com.fci.employee、employee_ 表、LocalDate。以代码为准。"],
    ["EmployeeService.login 为登录主入口", "EmployeeServiceImpl.login / InnerEmployeeController", "不一致",
     "契约称 AuthController 调 login；实际 auth 经 /inner/employee/load-user 装载身份、在 auth 侧校验口令，EmployeeService.login 存在但非 auth 主链路。已补 3.3 时序图。"],
    ["EmployeeService.disableOnLeave(Date)", "EmployeeServiceImpl.disableOnLeave(LocalDate)", "参数类型差异",
     "签名参数由 Date 改为 LocalDate；语义一致，并实测受「本人待审审批单 EMP_003」阻断。"],
    ["ApprovalService.listPending", "ApprovalServiceImpl.pageApprovals(ApprovalQuery)", "不一致（以代码为准）",
     "契约 listPending 返回 List 并按额度/角色过滤；代码实现为 pageApprovals 支持 bizType/approveResult/approverEmpId/applyEmpId/bizNo 过滤分页，无独立 listPending。"],
    ["ApprovalService.submit 幂等与内部提交", "ApprovalServiceImpl.submit/submitInternal", "代码补充",
     "代码新增：跨模块四字段（bizType/bizNo/amount/reason）内部提交分支（bizId 占位 0、按 bizType+bizNo 幂等）；checkApprovedByNo 兼容按主键 Long 或单号校验。"],
    ["审批层级 needLevel", "ApprovalServiceImpl（LEVEL_WITHIN_QUOTA=1 / LEVEL_OVER_QUOTA=2）", "修正描述",
     "文档/契约隐含「按金额与额度决定层级」且「逐级审批」；代码为两态：1=额度内自动通过、2=超额进入待审并单级定位审批人，无多级链。"],
    ["登录失败锁定策略", "EmployeeServiceImpl.recordLoginFail + EmployeeConstants", "一致",
     "连续失败 5 次（MAX_LOGIN_FAIL_TIMES=5）、锁定 30 分钟（TTL 1800s）、失败计数 TTL 1800s，与契约一致。"],
    ["权限缓存（契约缓存 5 分钟）", "PermissionCacheServiceImpl", "一致（补实现细节）",
     "Redis Set fci:emp:perms:{empId}，TTL 300s；空集合写占位值避免回源；Redis 不可用降级查库。"],
    ["数据范围 ALL/STORE/REGION/SELF", "DataScopeHelper", "一致（含降级）",
     "REGION 当前降级为本店（STORE）；多角色时 ALL 优先，其次本店/本人；无登录上下文返回 SELF/空。"],
    ["排班连续/周工时上限（分工文档 6 天/44h）", "ScheduleServiceImpl + HrProperties", "以代码为准",
     "上限取自 HrProperties 配置（默认 6 天 / 44 小时），非硬编码常量；健康证优先查证照表、按「存在台账但不覆盖即无效」严格判定。"],
    ["请假回写与余额扣减", "LeaveServiceImpl.syncApproval + LeaveApprovalSyncJob", "一致",
     "定时任务 fixedDelay=5min 扫描待审；通过扣减已有余额（无档案不建账）、驳回不扣；不主动重算考勤。"],
    ["考勤旷工判定", "AttendanceServiceImpl.recalcDay", "一致",
     "旷工 = 有排班 + 无打卡 + 当日无已批准请假（status=1）；锁定汇总不覆盖。"],
    ["UC11 用户与权限管理用例", "RoleService/PermissionService/EmployeeService.assignRoles/OperationLogService", "一致（代码更细）",
     "UC11 基本流程（建账号→分角色→配数据范围→启用→审计）均已落地；代码额外覆盖 HR 二期与全量替换语义。"],
    ["错误码（契约 SYS_001~006/SYS_901）", "com.fci.common.exception.ErrorCode", "不一致（以代码为准）",
     "代码按 AUTH_/EMP_/APR_/HR_/COMMON_ 分段（见第 6 章映射表），未使用 SYS_ 前缀。"],
]
make_table(["设计点 / 图", "代码位置", "是否一致", "以代码为准的修正说明"], chk_rows,
           widths=[4.0, 4.2, 2.0, 7.0])

# =========================================================
# 5 类图与数据模型
# =========================================================
heading("5  类图与数据模型", 1)
para("下图为以代码实体为准重绘的员工与账号权限域领域类图，包含 13 个持久化实体与 13 个服务接口。"
     "相比实验五原类图，本图补齐 HR 二期 7 张表，并剔除不属于本模块的 Store/PricePlan/WasteRecord/TransferOrder。")
add_figure("11_类图_员工权限领域.png", "图 5-1  员工与账号权限领域类图（代码为准）", 16.5)
heading("5.1 主要实体关系说明", 2)
for b in [
    "员工—角色（Employee × EmployeeRole × Role）：多对多，经 employee_employee_role 关联；grant_by/grant_time 记录授权来源。",
    "角色—权限（Role × RolePermission × Permission）：多对多，经 employee_role_permission 关联；分组节点不可直接授权。",
    "员工—审批（Employee × ApprovalRecord）：申请人与审批人均指向 employee，apply_emp_id/approver_emp_id 双外键语义。",
    "人事域（HR 二期）：WorkSchedule 关联 Employee/Shift；Attendance/AttendanceRecord/LeaveRequest/LeaveBalance/EmployeeCertificate 均以 employee_id 归属员工；LeaveRequest.approvalNo 关联审批单。",
    "审计：OperationLog 为只追加流水，记录 operator/target/前后 JSON/clientIp，与业务实体无物理外键。",
]:
    bullet(b)
heading("5.2 控制器清单", 2)
ctrl_rows = [
    ["EmployeeController", "/employees", "员工档案分页/详情/入职/编辑/重置口令/状态/离职停用/额度/授权"],
    ["EmployeeProfileController", "/employees/{empId}/profile", "扩展档案查询（本人可读）/更新"],
    ["InnerEmployeeController", "/inner/employee", "内部：load-user、brief、approval-limit、approval/check"],
    ["AuthQueryController", "/auth/me、/employees/{empId}:permissions", "当前登录人、员工权限码集合"],
    ["RoleController", "/roles", "角色分页/新增/变更/删除/授权"],
    ["PermissionController", "/permissions/tree", "权限点树"],
    ["ApprovalController", "/approvals", "提交/裁决/通过校验/分页"],
    ["AttendanceController", "/attendance", "打卡导入/分页/汇总/修正/补卡/我的"],
    ["LeaveController", "/leaves", "提交/撤销/分页/余额"],
    ["ScheduleController", "/schedules", "区间查询/批量/复制/发布/锁定/我的"],
    ["ShiftController", "/shifts", "班次列表/新建/更新/删除"],
    ["CertificateController", "/certificates", "按员工查询/新增/更新/到期预警"],
    ["OperationLogController", "/operation-logs/page", "审计日志分页查询"],
]
make_table(["控制器", "基础路径", "职责"], ctrl_rows, widths=[4.6, 5.4, 6.2])

doc.add_page_break()

# =========================================================
# 6 接口与错误码对照
# =========================================================
heading("6  接口与错误码对照", 1)
heading("6.1 REST 接口与权限点一览", 2)
para("下表列出本模块控制器实际暴露的 REST 接口、对应服务方法及方法级权限点（@PreAuthorize）。")
api_rows = [
    ["GET", "/employees/page", "employeeService.pageEmployees", "employee:list"],
    ["GET", "/employees/{empId}", "employeeService.getEmployee", "employee:list"],
    ["POST", "/employees", "employeeService.createEmployee", "employee:add"],
    ["PUT", "/employees/{empId}", "employeeService.updateEmployee", "employee:edit"],
    ["PUT", "/employees/{empId}/password", "employeeService.resetPassword", "employee:reset"],
    ["PUT", "/employees/{empId}/status", "employeeService.changeStatus", "employee:edit"],
    ["POST", "/employees/{empId}:disable-on-leave", "employeeService.disableOnLeave", "employee:leave"],
    ["PUT", "/employees/{empId}/approval-limit", "employeeService.setApprovalLimit", "employee:quota"],
    ["PUT", "/employees/{empId}/roles", "employeeService.assignRoles", "employee:grant"],
    ["GET/PUT", "/employees/{empId}/profile", "employeeProfileService.getProfile/updateProfile", "employee:edit 或本人"],
    ["GET", "/auth/me", "employeeService.getLoginResult", "登录态"],
    ["GET", "/employees/{empId}:permissions", "employeeService.getLoginResult", "本人或 employee:list"],
    ["GET", "/roles/page ; POST/PUT/DELETE /roles/**", "roleService.*", "role:list/add/edit/del"],
    ["PUT", "/roles/{roleId}/permissions", "roleService.assignPermissions", "role:grant"],
    ["GET", "/permissions/tree", "permissionService.treePermissions", "perm:list"],
    ["POST", "/approvals", "approvalService.submit", "（登录态）"],
    ["POST", "/approvals/{approvalNo}:decide", "approvalService.decide", "approval:decide"],
    ["GET", "/approvals:check ; /approvals/page", "approvalService.checkApproved/pageApprovals", "approval:list"],
    ["GET", "/attendance/page ; /summary ; /mine ; POST import/fix/patch", "attendanceService.*", "hr:attendance"],
    ["POST /leaves ; /{id}:cancel ; GET /balance", "leaveService.submit/cancel/balance", "本人或 hr:leave"],
    ["GET", "/leaves/page", "leaveService.pageLeaves", "hr:leave"],
    ["GET /schedules ; POST batch/copy/publish/lock ; GET mine", "scheduleService.*", "hr:schedule（mine 登录态）"],
    ["GET/POST/PUT/DELETE /shifts/**", "shiftService.*", "hr:shift"],
    ["GET/POST/PUT /certificates/** ; GET /expiring", "certificateService.*", "hr:cert 或本人"],
    ["GET", "/operation-logs/page", "operationLogService.pageLogs", "audit:read"],
]
make_table(["方法", "路径", "服务方法", "权限点"], api_rows, widths=[1.6, 5.8, 5.4, 3.4])

heading("6.2 内部 Feign 接口", 2)
for b in [
    "GET /inner/employee/load-user?account= —— 按账号装载员工身份与权限（供 fci-auth）。",
    "GET /inner/employee/brief?ids= —— 批量员工简要（供 fci-store / fci-oms）。",
    "GET /inner/employee/{empId}/approval-limit —— 查询员工可自批额度（跨模块审批判断）。",
    "GET /inner/employee/approval/check?approvalNo= —— 校验审批单是否已通过（各业务域横切接入）。",
]:
    bullet(b)

heading("6.3 错误码对照（代码 ↔ 文档 SYS）", 2)
para("代码统一由 com.fci.common.exception.ErrorCode 维护。下表给出代码实际使用的错误码及其与文档《错误码字典》SYS 码段的对应关系，"
     "以代码为准落地。")
err_rows = [
    ["AUTH_001", "账号或口令错误", "SYS_001 账号或口令错误", "登录/load-user"],
    ["AUTH_003", "账号已冻结、离职或锁定", "SYS_003 账号已冻结或离职", "登录/状态校验"],
    ["AUTH_004", "令牌无效或已过期", "（文档未列，码段内新增）", "会话"],
    ["EMP_001", "工号、手机号或登录名已存在", "（代码补充：身份唯一冲突）", "入职"],
    ["EMP_002", "额度设置超过操作人自身额度", "SYS_002 超出授权额度", "额度调整/审批"],
    ["EMP_003", "存在未完结审批单，不得离职", "（代码补充：离职前置）", "离职停用"],
    ["EMP_004", "角色或权限无效、内置角色禁止删除", "SYS_006 无权限（语义细分）", "角色/授权"],
    ["EMP_403", "无权限执行该操作", "SYS_006 无权限", "接口鉴权"],
    ["APR_001", "审批链缺失", "SYS_004 审批链缺失", "审批提交"],
    ["APR_002", "越权裁决或额度不足", "SYS_005 越权审批", "审批裁决"],
    ["APR_003", "审批单不存在或已完结", "（代码补充）", "审批裁决"],
    ["HR_001~HR_009", "排班/考勤/请假/证照/班次规则", "（HR 二期新增码段，文档码段表无 HR_ 前缀）", "HR 业务"],
    ["COMMON_400/401/403/404/409/500", "参数/认证/无权限/不存在/冲突/系统", "各域通用", "全模块"],
]
make_table(["代码错误码", "代码含义", "文档 SYS 映射/说明", "使用场景"], err_rows,
           widths=[2.6, 5.2, 5.2, 3.2])

doc.add_paragraph()
para("—— 本设计文档图与说明均依据 fci-employee-core 现有代码绘制，作为模块设计交付物。", size=9.5, align=WD_ALIGN_PARAGRAPH.RIGHT)

doc.save(OUT)
print("SAVED:", OUT)
print("段落数:", len(doc.paragraphs), " 表格数:", len(doc.tables))