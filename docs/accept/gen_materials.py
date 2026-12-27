# -*- coding: utf-8 -*-
"""生成个人贡献评判材料 01/02/04/05/06/07 文档。"""
import json
import os
import re

BASE = r"E:\AAAmy\system-design\项目文件夹\第XX组_提交材料"
BACKEND = r"E:\AAAmy\system-design\项目文件夹\fci-backend"
REQS = json.load(open(os.path.join(BACKEND, "docs", ".reqs.json"), encoding="utf-8"))

COVER = """# 智慧零售系统后台开发

## 个人贡献评判材料 · {title}

| 项目 | 内容 |
|---|---|
| 团队名称 | ______________________________（待填） |
| 组号 | ______________________________（待填） |
| {person_label} | 丁宇轩 |
| 学号 | ______________________________（待填） |
| 课程 | 软件设计开发 |
| 日期 | 2026-12-25 |

---

"""

ORDER = ["REQ-PROD", "REQ-SCM", "REQ-INV", "REQ-STORE", "REQ-ORDER", "REQ-MEMBER", "REQ-MKT", "REQ-BEHAV", "REQ-BI"]
MODULE_NAME = {
    "REQ-PROD": "商品与定价", "REQ-SCM": "进货与供应商", "REQ-INV": "储鲜与损耗管控",
    "REQ-STORE": "门店运营与员工", "REQ-ORDER": "线上商城与订单履约", "REQ-MEMBER": "会员经营",
    "REQ-MKT": "营销活动", "REQ-BEHAV": "行为采集", "REQ-BI": "账务与经营分析",
}
CORE = set()
for p in ("REQ-ORDER",):
    CORE.update(c for c, _, _ in REQS if c.startswith(p))
CORE.update(c for c, _, _ in REQS if c.startswith("REQ-INV"))
CORE.update({c for c in ("REQ-STORE-002", "REQ-STORE-005", "REQ-STORE-007", "REQ-MEMBER-005")})

DING_MODULES = {"REQ-PROD", "REQ-STORE", "REQ-ORDER", "REQ-MKT"}
# 丁宇轩明确负责：ART 全部、STORE 全部、OMP 的 ORDER-001~004/MKT-005、SYS 的 STORE-007/008
DING_REQS = set()
DING_REQS.update(c for c, _, _ in REQS if c.startswith("REQ-PROD"))
DING_REQS.update(c for c, _, _ in REQS if c.startswith("REQ-STORE"))
DING_REQS.update({c for c in ("REQ-ORDER-001", "REQ-ORDER-002", "REQ-ORDER-003", "REQ-ORDER-004", "REQ-MKT-005")})

KIND_KEYWORDS_B = ("查询", "列表", "详情", "看板", "报表", "台账", "档案", "追溯", "监控", "复盘", "预测", "对账", "统计", "建议")
KIND_KEYWORDS_C = ("规则", "计算", "判定", "状态", "流转", "锁定", "核销", "处置", "召回", "校验", "等级",
                   "分佣", "促销", "可售量", "称重", "结算", "收银", "券", "积分", "储值", "盘点", "调拨", "画像", "分群", "授权")
KIND_KEYWORDS_A = ("维护", "新增", "修改", "录入", "登记", "创建", "设定", "标定", "配置", "上下架", "发放",
                   "报损", "入库", "收货", "支付", "下单", "退款", "开团", "参团", "采购", "退货", "拣货",
                   "配送", "处置", "出库", "申请", "提交", "评估", "询价", "预约", "验收", "调拨", "盘点", "清算")


def req_kind(code, name):
    if any(k in name for k in KIND_KEYWORDS_A):
        return "A 写操作"
    if any(k in name for k in KIND_KEYWORDS_B):
        return "B 查询操作"
    if any(k in name for k in KIND_KEYWORDS_C):
        return "C 规则与状态"
    return "A 写操作"


def ordered_reqs():
    out = []
    for prefix in ORDER:
        out.extend([r for r in REQS if r[0].startswith(prefix)])
    return out


def write(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    open(path, "w", encoding="utf-8", newline="\n").write(text)
    print("written", path)


def make_requirement_doc():
    lines = [COVER.format(title="01 需求文档", person_label="整理人")]
    lines.append("# 一、系统概述\n")
    lines.append("本系统为智慧零售门店一体化后台系统，覆盖商品与定价、进货与供应商、储鲜与损耗、门店运营、"
                 "线上商城、订单履约、会员经营、营销活动、账务分析与员工管理九个业务域。系统采用 Spring Boot "
                 "微服务架构，统一单库 fci_retail 落库，通过 Feign 完成同步调用、RabbitMQ 完成交易事件异步处理。\n")
    lines.append("## 1.1 业务目标\n")
    lines.append("- 统一商品、价格、库存、订单主数据，支撑线上线下一体化经营；\n"
                 "- 建立从采购、收货、批次、效期、盘点、报损到销售、售后的全链路追溯；\n"
                 "- 支撑会员、券、储值、积分与精准营销；\n"
                 "- 提供对账、成本、毛利、经营看板与预警分析。\n")
    lines.append("# 二、角色说明\n")
    lines.append("| 角色 | 主要职责 | 所属模块 |\n|---|---|---|\n"
                 "| 系统管理员 | 账号、角色、权限点、审批与审计 | SYS 员工管理 |\n"
                 "| 店长 / 值班经理 | 门店运营、日结、排班、证照、食安 | STORE / SYS |\n"
                 "| 采购员 | 供应商、询价、采购单、到货预约、验收、对账 | PUR |\n"
                 "| 库管员 | 批次、效期、盘点、调拨、报损、召回、冷链 | STK |\n"
                 "| 收银员 | 称重、收银、交接班、退换货受理 | STORE / OMS |\n"
                 "| 会员运营 | 会员、积分、储值、券、人群、触达、团购 | CRM |\n"
                 "| 财务人员 | 支付、退款、对账、发票、成本、BI 报表 | FIN |\n"
                 "| 线上运营 | 平台接入、渠道分配、投放位、评价 | OMP |\n"
                 "| 顾客 / 会员 | 线上浏览、下单、支付、自提、评价、售后 | OMP / OMS |\n")
    lines.append("# 三、功能需求\n")
    lines.append("> 编号规则：FR 编号为本次评判使用的需求编号；原需求编号保留用于追溯。权重：核心需求 2.0，辅助需求 1.0。\n")
    idx = 0
    current = ""
    for code, name, _ in ordered_reqs():
        prefix = "-".join(code.split("-")[:2])
        if prefix != current:
            current = prefix
            lines.append(f"\n## 3.{ORDER.index(prefix) + 1} {MODULE_NAME[prefix]}\n")
            lines.append("| FR 编号 | 原需求编号 | 需求名称 | 类型 | 权重 | 验收要点 |\n|---|---|---|---|---|---|\n")
        idx += 1
        fr = f"FR-{idx:03d}"
        kind = req_kind(code, name)
        weight = "2.0" if code in CORE else "1.0"
        lines.append(f"| {fr} | {code} | {name} | {kind} | {weight} | 见需求名称所述核心能力；控制层端点、业务层规则、数据访问三层可核对 |\n")
    lines.append("\n# 四、数据要求\n")
    lines.append("- 统一单库 `fci_retail`，字符集 utf8mb4；按业务域前缀分表（art_/pur_/stk_/store_/omp_/oms_/crm_/fin_/employee_）；\n"
                 "- 所有业务表包含主键、创建/更新时间、逻辑删除标识；金额使用 DECIMAL，数量使用 DECIMAL(10,3)；\n"
                 "- 不建物理外键，跨域引用使用逻辑外键与索引；\n"
                 "- 库存、支付、订单状态等关键数据需保留变更流水；\n"
                 "- 交易事件通过 `t_trade_outbox` 与 `t_trade_event_consume` 保证至少一次投递与消费幂等。\n")
    lines.append("# 五、非功能要求（背景说明，不参与个人贡献评判）\n")
    lines.append("- 核心交易接口 P95 ≤ 300ms、峰值 500 TPS（目标值）；\n"
                 "- 统一 JWT RS256 鉴权、接口级权限点校验、敏感信息脱敏；\n"
                 "- 关键操作审计留痕，交易事件可追溯；\n"
                 "- 系统可用性目标 99.5%。\n")
    write(os.path.join(BASE, "01_需求文档", "智慧零售系统需求文档.md"), "".join(lines))

    # 02 功能需求清单
    rows = []
    idx = 0
    for code, name, _ in ordered_reqs():
        idx += 1
        fr = f"FR-{idx:03d}"
        kind = req_kind(code, name)
        weight = "2.0" if code in CORE else "1.0"
        owner = "丁宇轩（学号：________）" if code in DING_REQS else "________（待填）"
        rows.append((fr, code, name, kind, weight, owner))
    lines = [COVER.format(title="02 功能需求清单", person_label="整理人")]
    lines.append("# 功能需求清单\n")
    lines.append("| FR 编号 | 原需求编号 | 需求描述 | 类型 | 权重 | 负责成员学号 |\n|---|---|---|---|---|---|\n")
    for r in rows:
        lines.append("| " + " | ".join(r) + " |\n")
    lines.append("\n> 负责成员学号中，丁宇轩所负责条目的学号与其余成员信息待填。\n")
    write(os.path.join(BASE, "02_功能需求清单", "功能需求清单.md"), "".join(lines))
    csv = ["FR编号,原需求编号,需求描述,类型,权重,负责成员学号"]
    for r in rows:
        csv.append(",".join('"' + x.replace('"', '""') + '"' for x in r))
    write(os.path.join(BASE, "02_功能需求清单", "功能需求清单.csv"), "\n".join(csv) + "\n")

    # 04 模块责任分工
    return rows


def controller_table(module, package_prefix, req_note):
    rows = []
    base = os.path.join(BACKEND, module)
    for root, dirs, files in os.walk(base):
        rp = root.replace(os.sep, "/")
        if "/src/main/java" not in rp or "/controller" not in rp:
            continue
        for fn in sorted(files):
            if not fn.endswith("Controller.java"):
                continue
            txt = open(os.path.join(root, fn), encoding="utf-8", errors="ignore").read()
            methods = re.findall(r'public\s+[^\n{;]*?\s(\w+)\s*\(', txt)
            methods = list(dict.fromkeys(x for x in methods if x not in ("equals", "hashCode", "toString")))
            if not methods:
                continue
            cls = fn[:-5]
            rows.append((f"{package_prefix}.{cls}", "、".join(methods), req_note))
    return rows


def make_duty_doc():
    lines = [COVER.format(title="04 模块责任分工", person_label="成员姓名")]
    lines.append("# 模块责任分工表\n")
    lines.append("| 项目 | 内容 |\n|---|---|\n| 姓名 | 丁宇轩 |\n| 学号 | ________________（待填） |\n"
                 "| 组号 | ________________（待填） |\n| 负责模块 | fci-art、fci-store、fci-omp、fci-employee |\n")
    lines.append("\n> 说明：以下按后端模块列出本人负责的 Controller 类全限定名与本人负责的方法，对应需求编号见末列。\n")
    sections = [
        ("fci-art 商品与定价", "fci-art", "com.fci.art.controller", "REQ-PROD-001~008"),
        ("fci-store 门店运营与收银", "fci-store", "com.fci.store.controller", "REQ-STORE-001~006"),
        ("fci-omp 线上商城", "fci-omp", "com.fci.omp.controller", "REQ-ORDER-001~004、REQ-MKT-005"),
        ("fci-employee 员工管理", "fci-employee", "com.fci.employee.controller", "REQ-STORE-007~008"),
    ]
    for title, module, pkg, req in sections:
        lines.append(f"\n## {title}\n")
        lines.append("| 类全限定名 | 本人负责的方法 | 对应需求编号 |\n|---|---|---|\n")
        for cls, methods, note in controller_table(module, pkg, req):
            lines.append(f"| `{cls}` | {methods} | {note} |\n")
    lines.append("\n> 未参与部分：见《个人贡献声明》；其他成员的分工表由各成员按同一模板自行填写。\n")
    write(os.path.join(BASE, "04_模块责任分工", "丁宇轩_模块责任分工.md"), "".join(lines))


def make_statement():
    lines = [COVER.format(title="05 个人贡献声明", person_label="成员姓名")]
    lines.append("# 个人贡献声明\n")
    lines.append("## 一、负责范围\n")
    lines.append("本人丁宇轩，负责 fci-art（商品与定价）、fci-store（门店运营与收银）、fci-omp（线上商城）、"
                 "fci-employee（员工管理）四个后端模块的接口设计、业务实现与联调，主要类与方法见《模块责任分工表》。\n")
    lines.append("## 二、实现的需求编号\n")
    lines.append("- REQ-PROD-001 ~ REQ-PROD-008（商品档案、分类、分级标准、散称计量、价格体系、上下架、加工组合、变更追溯）；\n"
                 "- REQ-STORE-001 ~ REQ-STORE-008（称重计价、收银结算、退换货、预订自提、交班日结、证照食安、员工账号权限、排班考勤）；\n"
                 "- REQ-ORDER-001 ~ REQ-ORDER-004（商品浏览下单、在线支付、履约方式、平台订单接入）；\n"
                 "- REQ-MKT-005（渠道投放与库存份额）。\n")
    lines.append("## 三、最难的技术问题\n")
    lines.append("1. **统一单库下的跨域协作**：各业务域独立服务、独立数据访问层，不能使用跨域物理外键，需要通过逻辑外键、"
                 "Feign 契约与状态校验保证数据一致性；完成了 ART/STORE/OMP/employee 与订单、库存、支付等域的接口对接。\n"
                 "2. **交易主链跨域编排与幂等**：下单需要串联计价、锁库、验券、支付多个域，采用本地事务 + outbox 事件 + "
                 "消费幂等表处理失败补偿与重复消费。\n"
                 "3. **库存锁定与多渠道可售量一致性**：通过库存 CAS 乐观锁、批次效期优先锁定、渠道比例与安全余量计算，"
                 "保证线上线下不超卖。\n")
    lines.append("## 四、未参与的部分\n")
    lines.append("本人未参与 fci-crm（会员经营）、fci-fin（账务分析）、fci-pur（进货与供应商）、fci-stk（储鲜与损耗）"
                 "四个模块的核心业务代码编写；未参与前端页面开发。（如与实际不符，请本人在提交前修改本段。）\n")
    lines.append("## 五、签名\n")
    lines.append("本人承诺以上内容真实、可核对。\n\n签名：____________________    日期：____________________\n")
    write(os.path.join(BASE, "05_个人贡献声明", "丁宇轩_个人贡献声明.md"), "".join(lines))


def make_peer_template():
    lines = [COVER.format(title="06 团队互评", person_label="评价人")]
    lines.append("# 团队互评表（模板 · 每位被评人一份）\n")
    lines.append("> 使用说明：每人对团队其他成员各填写一份；文件名使用被评人姓名，**文件名与正文均不得出现评价人姓名、学号**。"
                 "说明栏必须写具体事实（做了什么类/方法、参与了哪次联调/修复），不得写“人很好”“配合度高”等评价。\n")
    lines.append("| 项目 | 内容 |\n|---|---|\n"
                 "| 被评人姓名 | ________________（待填） |\n"
                 "| 被评人学号 | ________________（待填） |\n"
                 "| 负责模块 | ________________（待填） |\n"
                 "| 贡献占比 | ________%（待填，团队合计应为100%） |\n"
                 "| 投入程度 | ________________（待填：高/中/低） |\n"
                 "| 协作配合 | ________________（待填：主动/配合/较少） |\n"
                 "| 具体事实说明 | ________________________________________________（待填，写具体类/方法/事项） |\n")
    lines.append("\n> 本模板需复制 N 份（N = 团队人数 - 1），逐份填写被评人信息。\n")
    write(os.path.join(BASE, "06_团队互评", "互评表_模板_被评人姓名待填.md"), "".join(lines))


def make_submit_note():
    lines = [COVER.format(title="07 提交说明", person_label="整理人")]
    lines.append("# 提交说明\n")
    lines.append("## 一、团队信息\n")
    lines.append("| 项目 | 内容 |\n|---|---|\n| 团队名称 | ______________________________（待填） |\n"
                 "| 组号 | ______________________________（待填） |\n| 组长 | ______________________________（待填） |\n"
                 "| 提交日期 | 2026-12-25 |\n")
    lines.append("\n## 二、成员名单\n")
    lines.append("| 序号 | 姓名 | 学号 | 负责模块 | 备注 |\n|---|---|---|---|---|\n"
                 "| 1 | 丁宇轩 | ________________（待填） | fci-art / fci-store / fci-omp / fci-employee |  |\n"
                 "| 2 | ________ | ________ | ________ |  |\n| 3 | ________ | ________ | ________ |  |\n"
                 "| 4 | ________ | ________ | ________ |  |\n| 5 | ________ | ________ | ________ |  |\n")
    lines.append("\n## 三、分工概述\n")
    lines.append("- 丁宇轩：fci-art 商品与定价、fci-store 门店运营与收银、fci-omp 线上商城、fci-employee 员工管理；\n"
                 "- 成员2：________________（待填）；\n- 成员3：________________（待填）；\n"
                 "- 成员4：________________（待填）；\n- 成员5：________________（待填）。\n")
    lines.append("\n## 四、特殊情况说明\n")
    lines.append("________________________________________________________________________________（待填；无则写“无”）\n")
    lines.append("\n## 五、材料清单\n")
    lines.append("| 目录 | 内容 | 状态 |\n|---|---|---|\n"
                 "| 01_需求文档 | 智慧零售系统需求文档（含 FR 编号） | 已准备 |\n"
                 "| 02_功能需求清单 | 功能需求清单（md + csv） | 已准备 |\n"
                 "| 03_源代码 | fci-backend 完整 Maven 工程（已脱敏） | 已准备 |\n"
                 "| 04_模块责任分工 | 丁宇轩个人分工表；其他成员待补 | 部分待补 |\n"
                 "| 05_个人贡献声明 | 丁宇轩个人声明；其他成员待补 | 部分待补 |\n"
                 "| 06_团队互评 | 空白模板；按被评人逐份填写 | 待填 |\n"
                 "| 07_提交说明 | 本文件；成员名单待补 | 部分待补 |\n")
    write(os.path.join(BASE, "07_提交说明", "提交说明.md"), "".join(lines))


if __name__ == "__main__":
    os.makedirs(BASE, exist_ok=True)
    make_requirement_doc()
    make_duty_doc()
    make_statement()
    make_peer_template()
    make_submit_note()
    print("docs done")