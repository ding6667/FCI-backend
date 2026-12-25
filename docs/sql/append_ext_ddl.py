# -*- coding: utf-8 -*-
"""将扩展表 DDL 追加到各模块 DDL 与全库汇总（幂等：已存在则跳过）。"""
import os
import re

BASE = os.path.dirname(os.path.abspath(__file__))
src = open(os.path.join(BASE, "_ext_ddl_exec.sql"), encoding="utf-8").read()

blocks = {}
for m in re.finditer(r"CREATE TABLE IF NOT EXISTS `(\w+)` \([\s\S]*?\) ENGINE=InnoDB[^;]*;", src):
    blocks[m.group(1)] = m.group(0)

groups = {
    "01_SYS_员工管理.sql": ["employee_payroll"],
    "02_ART_商品与定价.sql": ["art_grade_standard", "art_product_image"],
    "03_PUR_进货与供应商.sql": ["pur_supplier_score"],
    "05_STORE_门店运营与收银.sql": ["store_offline_trade"],
    "06_OMP_线上商城.sql": ["omp_cart", "omp_cart_item", "omp_campaign_slot"],
    "07_OMS_备货交付与售后.sql": ["oms_return_receipt", "oms_fulfillment_policy"],
    "08_CRM_会员经营与促销.sql": ["crm_growth_record", "crm_group_buy", "crm_group_member", "crm_commission"],
}

marker = "-- ============================================================\n-- 扩展功能建表（2026-12-25，已同步落库 fci_retail）\n-- ============================================================\n"

for fname, tables in groups.items():
    path = os.path.join(BASE, fname)
    text = open(path, encoding="utf-8").read()
    if "扩展功能建表（2026-12-25" in text:
        print("skip", fname)
        continue
    body = "\n\n" + marker + "\n\n".join(blocks[t] for t in tables) + "\n"
    open(path, "a", encoding="utf-8", newline="\n").write(body)
    print("append", fname, len(tables), "tables")

all_blocks = "\n\n".join(blocks[t] for t in sorted(blocks))
for path in [os.path.join(BASE, "fci_retail_schema.sql"),
             os.path.normpath(os.path.join(BASE, "..", "..", "infra", "sql", "fci_retail_schema.sql"))]:
    text = open(path, encoding="utf-8").read()
    if "扩展功能建表（2026-12-25" in text:
        print("skip", path)
        continue
    open(path, "a", encoding="utf-8", newline="\n").write("\n\n" + marker + all_blocks + "\n")
    print("append", path)