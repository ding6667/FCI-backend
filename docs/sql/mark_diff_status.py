# -*- coding: utf-8 -*-
"""给差异文档的 D 项画对号，并追加实现状态汇总。"""
import os
import re

BASE = r"E:\AAAmy\system-design\项目文件夹\fci-backend\docs\diff"

STATUS = {
    "SYS-D01": "✅", "SYS-D02": "✅", "SYS-D03": "✅", "SYS-D04": "✅", "SYS-D05": "✅",
    "ART-D01": "✅", "ART-D02": "✅", "ART-D03": "✅", "ART-D04": "❌", "ART-D05": "✅", "ART-D06": "✅",
    "PUR-D01": "✅", "PUR-D02": "✅", "PUR-D03": "✅", "PUR-D04": "✅",
    "STK-D01": "✅", "STK-D02": "✅", "STK-D03": "✅", "STK-D04": "✅",
    "STORE-D01": "❌", "STORE-D02": "✅", "STORE-D03": "✅", "STORE-D04": "✅", "STORE-D05": "✅",
    "OMP-D01": "✅", "OMP-D02": "✅", "OMP-D03": "✅", "OMP-D04": "✅",
    "OMS-D01": "✅", "OMS-D02": "✅", "OMS-D03": "✅", "OMS-D04": "✅", "OMS-D05": "✅",
    "CRM-D01": "✅", "CRM-D02": "❌", "CRM-D03": "✅", "CRM-D04": "✅", "CRM-D05": "✅", "CRM-D06": "✅",
    "FIN-D01": "✅", "FIN-D02": "✅", "FIN-D03": "✅", "FIN-D04": "✅", "FIN-D05": "❌", "FIN-D06": "✅",
}

SUMMARY = """
---

## 实现状态（2026-12-25 补齐）

> 图例：✅ 已补齐（含简化/mock 实现）；❌ 按「架构改造直接抛弃」要求不实现。

### 本模块落地内容
%s

### 数据库与验证
- 新增表已执行落库（本机 MySQL `fci_retail`），建表语句已追加至 `docs/sql` 对应模块 DDL 与 `fci_retail_schema.sql`。
- 扩展测试数据见 `docs/sql/15_ext_mock_data.sql`。
- 外部依赖（支付渠道/电子发票/第三方平台/天气）均为随机 mock，不接真实外部系统。
"""

DETAIL = {
    "01_SYS_员工管理差异.md": """- 新增 `employee_payroll` 表与 `EmployeeExtController`：`POST /payrolls`、`GET /payrolls`、`POST /payrolls/{id}:pay`（简化算薪：基本工资+加班-扣款+提成）。
- 新增 `GET /inner/employee/schedules/check` 排班冲突校验，供 STORE 收银排班调用。
- 文档口径（表 7→14、字段 16→31、角色 6→11）已在本报告中更新。""",
    "02_ART_商品与定价差异.md": """- 新增 `art_grade_standard`、`art_product_image` 表与 `ArtExtController`：分级标准 CRUD、商品图册 CRUD。
- `PricePlanServiceImpl` 改价超 20% 强制校验 `approvalId` 并调用员工域 `checkApproved`。
- 新增 `GET /prices/member-calc` 会员等级折扣计算（读取 `crm_member_level_config.discount_rate`）。
- ART-D04（促销配置分散重构）按架构改造要求放弃。""",
    "03_PUR_进货与供应商差异.md": """- 新增 `pur_supplier_score` 表与 `PurExtController`：评分查询、`POST /supplier-scores:refresh` 按验收/退供自动计算评级与限单。
- 新增 `GET /replenish-suggestions/ext`（天气/活动因子随机 mock）与 `GET /delivery-appointments:window-check`（同窗口容量 3 单）。""",
    "04_STK_储鲜与损耗管控差异.md": """- `StkExtController` 新增 `POST /stocktakes/{id}:confirm`、`POST /stocktakes/{id}:adjust`（盘盈盘亏写库存流水并调整可售量）。
- 新增 `POST /waste-records:reprocess` 转制果切，按 `art_recipe_item` 用量扣减批次可用量并记流水。
- 新增 `StockAlertJob` 每小时刷新近效期标记与安全库存预警。""",
    "05_STORE_门店运营与收银差异.md": """- 新增 `store_offline_trade` 表与 `StoreExtController`：离线交易登记/补传/查询（幂等键，mock 同步成功）。
- 新增 `POST /after-sales:proxy`（同库写入 OMS 售后工单）、`GET /shifts:schedule-check`、`POST /receipts:print`（mock 小票）。
- STORE-D01（收银实体回迁 STORE）按架构改造要求放弃，维持 OMS+FIN 承接。""",
    "06_OMP_线上商城差异.md": """- 新增 `omp_cart`、`omp_cart_item`、`omp_campaign_slot` 表与 `OmpExtController`：购物车增删改查、投放位 CRUD。
- 新增 `POST /platform-orders:mock-pull` 随机 mock 平台订单。""",
    "07_OMS_备货交付与售后差异.md": """- 新增 `oms_return_receipt`、`oms_fulfillment_policy` 表与 `OmsExtController`：退货收货/复检、客诉责任判定、履约路由策略与订单路由。
- 新增 `GET /reviews/stats` 评价聚合（SKU/门店评分与差评数）。""",
    "08_CRM_会员经营与促销差异.md": """- 新增 `crm_growth_record`、`crm_group_buy`、`crm_group_member`、`crm_commission` 表与 `CrmExtController`：成长值流水/评级、团购开团/参团/成团/佣金、触达预算审批（写员工审批表）。
- `MemberServiceImpl.cancelMember` 已接 OMS `countUnfinishedOrders`，存在未完成订单拒绝注销。
- CRM-D02（营销活动中心重构）按架构改造要求放弃；CRM-D01 为简化版团购分佣。""",
    "09_FIN_账务与经营分析差异.md": """- `FinExtController` 新增 `GET /reports/export` CSV 导出、`POST /invoices/{id}:mock-issue` 电子发票 mock、`POST /payments:mock-prepay` 支付渠道 mock、`GET /sku-costs:approval-check` 成本审批校验。
- FIN-D05（ClickHouse/FastAPI 分析层）按架构改造要求放弃。""",
    "00_总体架构与系统设计差异.md": """- 本轮共补齐 41 项模块差异中的 37 项（含简化/mock）；4 项架构级改造按用户要求放弃：ART-D04、STORE-D01、CRM-D02、FIN-D05。
- 新增 14 张业务表（99→113 表），建表语句已同步 `docs/sql` 与 `fci_retail_schema.sql` 并落库。""",
}


def mark(fname, text):
    def repl(m):
        key = f"{m.group(1)}-D{m.group(2)}"
        if key in STATUS:
            return f"| {key} {STATUS[key]} |"
        return m.group(0)
    return re.sub(r"\| ((?:SYS|ART|PUR|STK|STORE|OMP|OMS|CRM|FIN))-D(\d{2}) \|", repl, text)


for fname, detail in DETAIL.items():
    path = os.path.join(BASE, fname)
    text = open(path, encoding="utf-8").read()
    text = mark(fname, text)
    if "## 实现状态（2026-12-25 补齐）" not in text:
        text += SUMMARY % detail
    open(path, "w", encoding="utf-8", newline="\n").write(text)
    print("updated", fname)