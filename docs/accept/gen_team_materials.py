# -*- coding: utf-8 -*-
"""按团队分工生成 04/05/06/07 材料并更新 02 负责人。"""
import os
import re

BASE = r"E:\AAAmy\system-design\项目文件夹\第XX组_提交材料"
BACKEND = r"E:\AAAmy\system-design\项目文件夹\fci-backend"

TEAM = [
    ("丁宇轩", ["fci-store", "fci-omp", "fci-employee", "fci-auth", "fci-gateway", "fci-common", "fci-bom", "fci-security"]),
    ("王师远", ["fci-stk", "fci-oms"]),
    ("韩德沛", ["fci-crm", "fci-fin"]),
    ("杨智超", ["fci-art", "fci-pur"]),
]

MODULE_META = {
    "fci-store": ("M04", "REQ-STORE-001~006"),
    "fci-omp": ("M05", "REQ-ORDER-001~004、REQ-MKT-005"),
    "fci-employee": ("M09", "REQ-STORE-007~008"),
    "fci-stk": ("M03", "REQ-INV-001~009"),
    "fci-oms": ("M06", "REQ-ORDER-005~014"),
    "fci-crm": ("M07", "REQ-MEMBER-001~007、REQ-MKT-001~004/006~007、REQ-BEHAV-001~005"),
    "fci-fin": ("M08", "REQ-BI-001~008"),
    "fci-art": ("M01", "REQ-PROD-001~008"),
    "fci-pur": ("M02", "REQ-SCM-001~008"),
    "fci-auth": ("公共基础", "认证与令牌（不直接对应 REQ）"),
    "fci-gateway": ("公共基础", "网关鉴权与路由（不直接对应 REQ）"),
    "fci-common": ("公共基础", "统一响应/异常/链路（不直接对应 REQ）"),
    "fci-bom": ("公共基础", "依赖版本管理（不直接对应 REQ）"),
    "fci-security": ("公共基础", "安全与内部调用（不直接对应 REQ）"),
}

MODULE_NAMES = {
    "fci-store": "fci-store 门店运营与收银（M04）",
    "fci-omp": "fci-omp 线上商城（M05）",
    "fci-employee": "fci-employee 员工管理（M09）",
    "fci-stk": "fci-stk 储鲜与损耗管控（M03）",
    "fci-oms": "fci-oms 备货交付与售后（M06）",
    "fci-crm": "fci-crm 会员经营与促销（M07）",
    "fci-fin": "fci-fin 账务与经营分析（M08）",
    "fci-art": "fci-art 商品与定价（M01）",
    "fci-pur": "fci-pur 进货与供应商（M02）",
    "fci-auth": "fci-auth 认证服务（公共基础）",
    "fci-gateway": "fci-gateway 网关服务（公共基础）",
    "fci-common": "fci-common 公共组件（公共基础）",
    "fci-bom": "fci-bom 依赖管理（公共基础）",
    "fci-security": "fci-security 安全组件（公共基础）",
}

REQS = {
    "丁宇轩": "REQ-STORE-001~008、REQ-ORDER-001~004、REQ-MKT-005",
    "王师远": "REQ-INV-001~009、REQ-ORDER-005~014",
    "韩德沛": "REQ-MEMBER-001~007、REQ-MKT-001~004/006~007、REQ-BEHAV-001~005、REQ-BI-001~008",
    "杨智超": "REQ-PROD-001~008、REQ-SCM-001~008",
}

DIFFICULTY = {
    "丁宇轩": [
        "统一单库下的跨域协作：门店、线上商城、员工域与订单/库存/支付域之间无物理外键，通过逻辑外键、Feign 契约与状态校验保证一致性。",
        "收银与称重主链：称重扣皮、金额舍入、订单/支付跨域编排与日结汇总核对。",
        "认证与权限：JWT RS256、网关验签与身份头防伪造、员工角色与接口权限点校验。",
    ],
    "王师远": [
        "批次效期与库存一致性：FEFO 近效期优先锁定、库存 CAS 乐观锁、锁定/扣减/释放全流程。",
        "交易事件可靠处理：订单支付/取消事件消费的幂等、outbox 补偿与死信处理。",
        "订单履约与售后：订单八态状态机、拣货称重补差、配送/自提与退货复检编排。",
    ],
    "韩德沛": [
        "会员资产一致性：券状态机、储值余额 CAS 与流水、积分累积/扣回。",
        "会员画像与营销：RFM 标签、人群圈选、触达任务与团购佣金。",
        "账务与分析：支付/退款账务、对账三要素匹配、成本毛利与经营宽表。",
    ],
    "杨智超": [
        "商品价格体系：多类型价格优先级、成本保护、临期折价与会员价计算。",
        "商品结构：多级分类、果品分级标准、加工配方与组合装拆价。",
        "采购链路：询价比价、到货验收定级、批次入库联动与供应商评分限单。",
    ],
}

NOT_PARTICIPATED = {
    "丁宇轩": "未参与 fci-art、fci-pur、fci-stk、fci-crm、fci-fin、fci-oms 六个模块的核心业务代码编写；未单独承担前端页面、测试与部署工作。",
    "王师远": "未参与 fci-art、fci-pur、fci-store、fci-omp、fci-employee、fci-crm、fci-fin 及认证/网关/公共组件模块的核心业务代码编写；未单独承担前端页面、测试与部署工作。",
    "韩德沛": "未参与 fci-art、fci-pur、fci-stk、fci-oms、fci-store、fci-omp、fci-employee 及认证/网关/公共组件模块的核心业务代码编写；未单独承担前端页面、测试与部署工作。",
    "杨智超": "未参与 fci-stk、fci-oms、fci-crm、fci-fin、fci-store、fci-omp、fci-employee 及认证/网关/公共组件模块的核心业务代码编写；未单独承担前端页面、测试与部署工作。",
}

COVER = """# 智慧零售系统后台开发

## 个人贡献评判材料 · {title}

| 项目 | 内容 |
|---|---|
| 团队名称 | ______________________________（待填） |
| 组号 | ______________________________（待填） |
| 成员姓名 | {name} |
| 学号 | ______________________________（待填） |
| 课程 | 软件设计开发 |
| 日期 | 2026-12-25 |

---

"""


def controller_rows(module):
    rows = []
    base = os.path.join(BACKEND, module)
    for root, dirs, files in os.walk(base):
        rp = root.replace(os.sep, '/')
        if '/src/main/java' not in rp or '/controller' not in rp:
            continue
        for fn in sorted(files):
            if not fn.endswith('Controller.java'):
                continue
            txt = open(os.path.join(root, fn), encoding='utf-8', errors='ignore').read()
            methods = list(dict.fromkeys(x for x in re.findall(r'public\s+[^\n{;]*?\s(\w+)\s*\(', txt)
                                         if x not in ('equals', 'hashCode', 'toString')))
            if not methods:
                continue
            rel = rp[rp.find('/src/main/java/') + len('/src/main/java/'):]
            pkg = rel.replace('/', '.')
            rows.append((pkg + '.' + fn[:-5], methods))
    return rows


def infra_rows(module):
    """公共基础模块的关键类与方法。"""
    rows = []
    base = os.path.join(BACKEND, module)
    for root, dirs, files in os.walk(base):
        rp = root.replace(os.sep, '/')
        if '/src/main/java' not in rp:
            continue
        for fn in sorted(files):
            if not fn.endswith('.java'):
                continue
            txt = open(os.path.join(root, fn), encoding='utf-8', errors='ignore').read()
            cls = re.search(r'public\s+(?:final\s+|abstract\s+)?(?:class|interface|enum|record)\s+(\w+)', txt)
            if not cls:
                continue
            name = fn[:-5]
            if not any(k in name for k in ('Controller', 'Filter', 'Config', 'Handler', 'Interceptor',
                                           'Token', 'Jwt', 'ApiResult', 'PageResult', 'ErrorCode',
                                           'BizException', 'AuthService', 'LoginAttemptService',
                                           'FciSecurityAutoConfiguration')):
                continue
            methods = list(dict.fromkeys(x for x in re.findall(r'public\s+[^\n{;]*?\s(\w+)\s*\(', txt)
                                         if x not in ('equals', 'hashCode', 'toString')))
            rel = rp[rp.find('/src/main/java/') + len('/src/main/java/'):]
            pkg = rel.replace('/', '.')
            rows.append((pkg + '.' + name, methods))
    return rows


def build_duty(name, modules):
    lines = [COVER.format(title="04 模块责任分工", name=name)]
    lines.append("# 模块责任分工表\n")
    lines.append(f"| 项目 | 内容 |\n|---|---|\n| 姓名 | {name} |\n| 学号 | ________________（待填） |\n"
                 f"| 组号 | ________________（待填） |\n| 负责模块 | " + "、".join(modules) + " |\n")
    lines.append("\n> 以下按模块列出本人负责的 Controller 类全限定名与本人负责的方法；公共基础模块列为关键类。\n")
    for module in modules:
        code, req = MODULE_META[module]
        lines.append(f"\n## {MODULE_NAMES[module]}\n")
        lines.append("| 类全限定名 | 本人负责的方法 | 对应需求编号 |\n|---|---|---|\n")
        rows = controller_rows(module) if module not in ('fci-auth', 'fci-gateway', 'fci-common', 'fci-bom', 'fci-security') else infra_rows(module)
        if module == 'fci-bom' or not rows:
            lines.append(f"| （依赖版本管理，无 Java 类） | pom 依赖与版本统一 | {req} |\n")
        for cls, methods in rows:
            lines.append(f"| `{cls}` | {'、'.join(methods)} | {req} |\n")
    lines.append("\n> 未参与部分见《个人贡献声明》。\n")
    path = os.path.join(BASE, "04_模块责任分工", f"{name}_模块责任分工.md")
    open(path, 'w', encoding='utf-8', newline='\n').write("".join(lines))
    print('04', name, len(modules), 'modules')


def build_statement(name, modules):
    lines = [COVER.format(title="05 个人贡献声明", name=name)]
    lines.append("# 个人贡献声明\n")
    lines.append("## 一、负责范围\n")
    lines.append(f"本人{name}，负责 " + "、".join(MODULE_NAMES[m] for m in modules) + " 的接口设计、业务实现与联调，主要类与方法见《模块责任分工表》。\n")
    lines.append("## 二、实现的需求编号\n")
    lines.append(REQS[name] + "。\n")
    lines.append("## 三、最难的技术问题\n")
    for i, item in enumerate(DIFFICULTY[name], 1):
        lines.append(f"{i}. {item}\n")
    lines.append("## 四、未参与的部分\n")
    lines.append(NOT_PARTICIPATED[name] + "\n")
    lines.append("## 五、签名\n")
    lines.append("本人承诺以上内容真实、可核对。\n\n签名：____________________    日期：____________________\n")
    path = os.path.join(BASE, "05_个人贡献声明", f"{name}_个人贡献声明.md")
    open(path, 'w', encoding='utf-8', newline='\n').write("".join(lines))
    print('05', name)


def build_peer(name, modules):
    lines = [COVER.format(title="06 团队互评", name=name).replace("| 成员姓名 |", "| 被评人 |").replace("| 学号 |", "| 被评人学号 |")]
    lines.append("# 团队互评表\n")
    lines.append("> 本表按被评人建立，由团队其他成员分别匿名填写；不得在文件名或正文中填写评价人姓名、学号。\n")
    lines.append(f"\n| 被评人 | {name} |\n|---|---|\n| 负责模块 | " + "、".join(modules) + " |\n")
    lines.append("\n| 评价编号（匿名） | 贡献占比 | 投入程度 | 协作配合 | 具体事实说明 |\n|---|---|---|---|---|\n")
    for i in (1, 2, 3):
        lines.append(f"| 评价{i} | ______%（待填） | ______（待填） | ______（待填） | ________________________________（待填，写具体类/方法/事项） |\n")
    lines.append("\n> 说明：贡献占比合计以团队 100% 为准；说明栏必须写具体事实，不得写“人很好”“配合度高”等评价。\n")
    path = os.path.join(BASE, "06_团队互评", f"互评表_{name}.md")
    open(path, 'w', encoding='utf-8', newline='\n').write("".join(lines))
    print('06', name)


def update_02():
    path_md = os.path.join(BASE, "02_功能需求清单", "功能需求清单.md")
    lines = open(path_md, encoding='utf-8').read().splitlines()

    def owner(code):
        if code.startswith(('REQ-PROD', 'REQ-SCM')):
            return '杨智超'
        if code.startswith('REQ-INV'):
            return '王师远'
        if code.startswith('REQ-ORDER'):
            n = int(code.split('-')[-1])
            return '丁宇轩' if n <= 4 else '王师远'
        if code.startswith('REQ-STORE'):
            return '丁宇轩'
        if code.startswith('REQ-MKT'):
            n = int(code.split('-')[-1])
            return '丁宇轩' if n == 5 else '韩德沛'
        if code.startswith(('REQ-MEMBER', 'REQ-BEHAV', 'REQ-BI')):
            return '韩德沛'
        return '待填'

    out_md = []
    rows = []
    for line in lines:
        if line.startswith('| REQ-'):
            parts = [x.strip() for x in line.strip().strip('|').split('|')]
            if len(parts) >= 5:
                code = parts[0]
                parts[4] = f"{owner(code)}（学号：________）"
                line = '| ' + ' | '.join(parts) + ' |'
                rows.append(parts)
        out_md.append(line)
    open(path_md, 'w', encoding='utf-8', newline='\n').write("\n".join(out_md) + "\n")
    csv_lines = ["需求编号,需求描述,类型,权重,负责成员学号"]
    for r in rows:
        csv_lines.append(",".join('"' + x.replace('"', '""') + '"' for x in r))
    open(os.path.join(BASE, "02_功能需求清单", "功能需求清单.csv"), 'w', encoding='utf-8', newline='\n').write("\n".join(csv_lines) + "\n")
    print('02 owners updated', len(rows))


def update_07():
    path = os.path.join(BASE, "07_提交说明", "提交说明.md")
    lines = [COVER.format(title="07 提交说明", name="丁宇轩")]
    lines.append("# 提交说明\n")
    lines.append("## 一、团队信息\n")
    lines.append("| 项目 | 内容 |\n|---|---|\n| 团队名称 | ______________________________（待填） |\n"
                 "| 组号 | ______________________________（待填） |\n| 组长 | ______________________________（待填） |\n"
                 "| 提交日期 | 2026-12-25 |\n")
    lines.append("\n## 二、成员名单\n")
    lines.append("| 序号 | 姓名 | 学号 | 负责模块 |\n|---|---|---|---|\n")
    rows = [
        ("1", "丁宇轩", "fci-store（M04）、fci-omp（M05）、fci-employee（M09），及 fci-auth、fci-gateway、fci-common、fci-bom、fci-security"),
        ("2", "王师远", "fci-stk（M03）、fci-oms（M06）"),
        ("3", "韩德沛", "fci-crm（M07）、fci-fin（M08）"),
        ("4", "杨智超", "fci-art（M01）、fci-pur（M02）"),
    ]
    for no, name, mods in rows:
        lines.append(f"| {no} | {name} | ________________（待填） | {mods} |\n")
    lines.append("\n## 三、分工概述\n")
    lines.append("- 丁宇轩：fci-store 门店运营与收银、fci-omp 线上商城、fci-employee 员工管理，以及服 务认证/网关/公共组件/依赖管理/安全组件；\n"
                 "- 王师远：fci-stk 储鲜与损耗管控、fci-oms 备货交付与售后；\n"
                 "- 韩德沛：fci-crm 会员经营与促销、fci-fin 账务与经营分析；\n"
                 "- 杨智超：fci-art 商品与定价、fci-pur 进货与供应商。\n")
    lines.append("\n## 四、特殊情况说明\n")
    lines.append("________________________________________________________________________________（待填；无则写“无”）\n")
    lines.append("\n## 五、材料清单\n")
    lines.append("| 目录 | 内容 | 状态 |\n|---|---|---|\n"
                 "| 01_需求文档 | 需求规格说明书（原文档改名，封面已补团队/姓名/学号待填项） | 已准备 |\n"
                 "| 02_功能需求清单 | 功能需求清单（沿用 REQ 编号，md + csv，负责人已按分工填写） | 已准备 |\n"
                 "| 03_源代码 | fci-backend 完整 Maven 工程（已脱敏） | 已准备 |\n"
                 "| 04_模块责任分工 | 丁宇轩、王师远、韩德沛、杨智超四份 | 已准备 |\n"
                 "| 05_个人贡献声明 | 四份（签名与日期待本人填写） | 待签名 |\n"
                 "| 06_团队互评 | 四份被评人表（每人 3 个匿名评价位，分数与事实待填） | 待评 |\n"
                 "| 07_提交说明 | 本文件（团队名称/组号/组长/学号待填） | 待填 |\n")
    lines.append("\n## 六、待填数据清单\n")
    lines.append("1. 团队名称、组号、组长姓名。\n"
                 "2. 四位成员的学号（01、02、04、05、06、07 各文件封面同步填写）。\n"
                 "3. 06_团队互评：每位被评人的 3 个匿名评价位，填写贡献占比、投入程度、协作配合、具体事实说明。\n"
                 "4. 05_个人贡献声明：四位成员本人签名与日期。\n"
                 "5. 07_提交说明：特殊情况说明（无则写“无”）。\n")
    open(path, 'w', encoding='utf-8', newline='\n').write("".join(lines))
    print('07 rebuilt')


if __name__ == '__main__':
    for name, modules in TEAM:
        build_duty(name, modules)
        build_statement(name, modules)
        build_peer(name, modules)
    update_02()
    update_07()
    print('done')