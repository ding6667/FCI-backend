# -*- coding: utf-8 -*-
"""复制并修订概要设计/详细设计文档，使其贴合 fci-backend 实际实现。"""
import os
import re
import shutil
import docx

SRC_DIR = r"E:\AAAmy\system-design\信息系统设计\2611378-5整改"
DST_DIR = r"E:\AAAmy\system-design\项目文件夹\第XX组_提交材料\01_需求文档"
SRC_BRIEF = os.path.join(SRC_DIR, "2611378-5系统设计说明书.docx")
SRC_DETAIL = os.path.join(SRC_DIR, "2611378-5架构图和接口设计.docx")
DST_BRIEF = os.path.join(DST_DIR, "智慧零售系统概要设计说明书.docx")
DST_DETAIL = os.path.join(DST_DIR, "智慧零售系统详细设计说明书.docx")

# 旧设计表名 -> 实际表名（含人工消歧）
TABLE_MAP = {
    "t_after_sale_ticket": "oms_after_sale_ticket", "t_approval_record": "employee_approval_record",
    "t_batch": "stk_batch", "t_bi_metric": "fin_bi_metric", "t_brand": "art_brand",
    "t_cashier_shift_detail": "store_cashier_shift_detail", "t_category": "art_category",
    "t_channel_alloc": "omp_channel_alloc", "t_compensation": "oms_compensation",
    "t_counter": "store_counter", "t_counter_shift": "store_counter_shift",
    "t_coupon": "crm_coupon", "t_daily_settlement": "store_daily_settlement",
    "t_delivery_area": "omp_delivery_area", "t_delivery_order": "oms_delivery_order",
    "t_employee": "employee_employee", "t_employee_role": "employee_employee_role",
    "t_food_safety_ledger": "store_food_safety_ledger", "t_goods_receipt": "pur_goods_receipt",
    "t_inventory": "stk_inventory", "t_inventory_lock": "stk_inventory_lock",
    "t_inventory_log": "stk_inventory_log", "t_invoice": "fin_invoice",
    "t_member": "crm_member", "t_member_coupon": "crm_member_coupon",
    "t_member_level_config": "crm_member_level_config", "t_member_tag": "crm_member_tag",
    "t_operation_log": "employee_operation_log", "t_order": "oms_order",
    "t_order_discount": "oms_order_discount", "t_order_item": "oms_order_item",
    "t_order_status_log": "oms_order_status_log", "t_outreach_receipt": "crm_outreach_receipt",
    "t_outreach_task": "crm_outreach_task", "t_payment": "fin_payment",
    "t_permission": "employee_permission", "t_pick_task": "oms_pick_task",
    "t_platform": "omp_platform", "t_platform_sku_mapping": "omp_platform_sku_mapping",
    "t_points_record": "crm_points_record", "t_price_plan": "art_price_plan",
    "t_product": "art_product", "t_promotion": "art_promotion",
    "t_purchase_order": "pur_purchase_order", "t_purchase_order_item": "pur_purchase_order_item",
    "t_receipt_item": "pur_receipt_item", "t_reconciliation": "fin_reconciliation",
    "t_refund_record": "oms_refund_record", "t_reservation": "store_reservation",
    "t_review": "omp_review", "t_role": "employee_role", "t_role_permission": "employee_role_permission",
    "t_rpt_batch_waste": "fin_rpt_batch_waste", "t_rpt_daily_sales": "fin_rpt_daily_sales",
    "t_shelf_position": "art_shelf_position", "t_shift_handover": "store_shift_handover",
    "t_sku": "art_sku", "t_sku_cost": "fin_sku_cost", "t_stocktake": "stk_stocktake",
    "t_stocktake_item": "stk_stocktake_item", "t_store": "store_store", "t_store_license": "store_store_license",
    "t_supplier": "pur_supplier", "t_supplier_certificate": "pur_supplier_certificate",
    "t_tag": "crm_tag", "t_transfer_item": "stk_transfer_item", "t_transfer_order": "stk_transfer_order",
    "t_waste_record": "stk_waste_record", "t_weighing_record": "store_weighing_record",
}

GENERAL = [
    ("智慧零售全链路BI系统", "智慧零售系统后台开发"),
    ("系统设计说明书", "概要设计说明书"),
    ("架构图与接口设计", "详细设计说明书"),
    ("System Architecture & Interface Design", "Detailed Design Specification"),
    ("69 张表 / 1177 个字段", "113 张表 / 1734 个字段"),
    ("69 张表", "113 张表"),
    ("69 张", "113 张"),
    ("1177 个字段", "1734 个字段"),
    ("69 个实体", "101 个实体"),
    ("22 个服务", "11 个可部署服务（9 个业务域服务 + 网关 + 认证）"),
    ("22 个 Service", "77 个 Service 实现类"),
    ("82 个 REST 接口", "431 个端点（对外 372、内部 59）"),
    ("82 个 HTTP 接口", "431 个 HTTP 端点（对外 372）"),
    ("82 个接口", "431 个端点"),
    ("108 个方法", "77 个 Service 实现类"),
    ("101 个错误码", "按模块维护的错误码字典"),
    ("101 个", "模块化"),
    ("192 条物理外键＋13 条逻辑外键", "0 条物理外键，按逻辑外键与索引维护关系"),
    ("192 条物理外键", "0 条物理外键"),
    ("205 条关系", "实体关系按逻辑外键维护"),
    ("表 t_ 前缀", "表按业务域前缀"),
    ("t_ 前缀", "业务域前缀"),
    ("MySQL 8.0", "MySQL 9.3"),
    ("MySQL 8", "MySQL 9.3"),
    ("Spring Boot 3.2", "Spring Boot 3.3.13"),
    ("Spring Data JPA 3.2", "Spring Data JPA / MyBatis-Plus"),
    ("JDK 11+", "JDK 17"),
    ("XXL-Job", "Spring @Scheduled"),
    ("FastAPI", "Java BI 服务"),
    ("ClickHouse", "MySQL 宽表"),
    ("WebFlux", "Spring MVC（网关使用 Spring Cloud Gateway）"),
    ("React + TypeScript", "Vue 3 + TypeScript"),
    ("React", "Vue 3"),
    ("uni-app / Vue3", "Vue 3"),
    ("uni-app", "Vue 3"),
    ("储值/预付卡因资金合规本期不做", "储值账户已纳入会员体系"),
    ("第三方平台真实对接（一期为适配层＋挂起队列）", "第三方平台以适配层与 mock 拉单接入"),
    ("未实跑 MySQL 建库", "本机 MySQL 9.3 已完成 113 张表落库"),
    ("/api/v1", "/api/{module}"),
    ("ETL 数据同步", "数据供给接口"),
    ("ETL 幂等重刷", "refresh 接口重算"),
    ("宽表 ETL", "宽表刷新"),
    ("ETL 任务", "数据刷新任务"),
    ("ETL", "数据接口"),
    ("T+1", "按需"),
]

# 服务接口名（设计名 -> 实际实现类/接口名）
SERVICE_MAP = {
    "InventoryService": "StockContractService",
    "PurchaseService": "PurchaseOrderService",
    "BatchService": "BatchLifecycleService",
    "TransferService": "TransferWorkflowService",
    "FulfillmentService": "PickTaskService、DeliveryService",
    "BiQueryService": "BiService",
}


def replace_runs(p, mapping):
    changed = False
    for r in p.runs:
        t = r.text
        for old, new in mapping:
            if old and old in t:
                t = t.replace(old, new)
                changed = True
        r.text = t
    if not changed:
        # 跨 run 情况兜底；保持段落样式
        text = p.text
        new_text = text
        for old, new in mapping:
            if old in new_text:
                new_text = new_text.replace(old, new)
        if new_text != text:
            p.text = new_text
            return True
    return changed


def apply_mapping(doc, mapping):
    for p in doc.paragraphs:
        replace_runs(p, mapping)
    for tb in doc.tables:
        for row in tb.rows:
            for cell in row.cells:
                for p in cell.paragraphs:
                    replace_runs(p, mapping)
    for sec in doc.sections:
        for part in (sec.header, sec.footer):
            for p in part.paragraphs:
                replace_runs(p, mapping)


def set_cell(t, r, c, text):
    cell = t.rows[r].cells[c]
    cell.text = text


def edit_summary_doc(doc):
    apply_mapping(doc, GENERAL)
    apply_mapping(doc, sorted(TABLE_MAP.items(), key=lambda x: -len(x[0])))
    apply_mapping(doc, sorted(SERVICE_MAP.items(), key=lambda x: -len(x[0])))

    # 3.1 四层架构 -> 实际架构
    t5 = doc.tables[4]
    rows = [
        ("L1 接入层", "统一网关路由、认证鉴权、限流与身份头处理", "Spring Cloud Gateway + Spring Security", "统一入口与 JWT"),
        ("L2 业务服务层", "9 个业务域、交易编排与审批", "Spring Boot 3.3 + Spring Data JPA/MyBatis-Plus", "9 个业务域服务"),
        ("L3 交互展示层", "管理后台与门店作业台", "Vue 3 + Vite + Ant Design Vue", "前端应用"),
        ("L4 分析层", "经营指标与报表（内嵌 FIN 服务）", "Java + MySQL 宽表", "BI 接口与报表导出"),
    ]
    for i, row in enumerate(rows, 1):
        for j, v in enumerate(row):
            set_cell(t5, i, j, v)

    # 3.2 技术栈
    t6 = doc.tables[5]
    tech = [
        ("JDK", "17", "运行环境", "项目统一基线"),
        ("Spring Boot", "3.3.13", "业务服务", "微服务基础"),
        ("Spring Cloud / Alibaba", "2023.0.6 / 2023.0.3.2", "服务治理", "Nacos 与 OpenFeign"),
        ("Spring Data JPA / MyBatis-Plus", "3.x / 3.5", "实体映射与 CRUD", "按域混用"),
        ("MySQL", "9.3", "主数据库", "单库 fci_retail"),
        ("Redis", "7", "缓存、刷新令牌、幂等", "低延迟"),
        ("RabbitMQ", "3.13", "交易事件", "异步与补偿"),
        ("Vue 3 + Vite", "3.4", "前端", "管理台与门店作业台"),
    ]
    for i, row in enumerate(tech, 1):
        for j, v in enumerate(row):
            set_cell(t6, i, j, v)

    # 3.3 部署
    t7 = doc.tables[6]
    deploy = [
        ("业务服务 ×9", "4C8G", "9 个业务服务 + gateway + auth（本地 java -jar）"),
        ("MySQL 9.3 单实例", "8C16G / SSD", "fci_retail 单库"),
        ("Redis 7", "4G", "缓存、刷新令牌、幂等键"),
        ("RabbitMQ 3.13", "4C8G", "交易事件总线"),
    ]
    for i, row in enumerate(deploy, 1):
        for j, v in enumerate(row):
            set_cell(t7, i, j, v)

    # 3.5 架构决策
    t8 = doc.tables[7]
    for r in range(1, len(t8.rows)):
        cells = t8.rows[r].cells
        if cells[0].text.strip() == "A-01":
            cells[1].text = "按业务域拆分微服务"
            cells[2].text = "9 个业务域服务 + 网关/认证；单库 fci_retail"
        elif cells[0].text.strip() == "A-05":
            cells[2].text = "读密集场景免 JOIN，refresh 接口重算保证一致"
        elif cells[0].text.strip() == "A-06":
            cells[1].text = "高写入表使用逻辑外键"
            cells[2].text = "全库无物理外键，避免锁放大与归档阻塞"
        elif cells[0].text.strip() == "A-07":
            cells[1].text = "前端采用 Vue 3"
            cells[2].text = "管理后台与门店作业台共用组件库"

    # 4.2 各域表数
    section_counts = {
        "4.2.1 商品与定价": "14", "4.2.2 进货与供应商": "13", "4.2.3 储鲜与损耗管控": "12",
        "4.2.4 门店运营与收银": "11", "4.2.5 线上商城": "8", "4.2.6 备货交付与售后": "12",
        "4.2.7 会员经营与促销": "17", "4.2.8 账务与经营分析": "9", "4.2.9 员工管理": "15",
    }
    for p in doc.paragraphs:
        for prefix, count in section_counts.items():
            if p.text.strip().startswith(prefix):
                p.text = f"{prefix}（{count} 张表）"

    # 8.2 接口数
    t30 = doc.tables[29]
    api_counts = ["50", "35", "48", "48", "30", "35", "44", "34", "48"]
    for i, c in enumerate(api_counts, 1):
        set_cell(t30, i, 1, c)

    # 8.5 数据供给（原 ETL）
    t33 = doc.tables[32]
    supply = [
        ("经营报表", "按需", "接口查询 fin_rpt_* 宽表", "秒级"),
        ("经营指标", "按需", "/bi/metrics、/reports 查询", "秒级"),
        ("行为数据", "按需", "行为数据集接口", "秒级"),
        ("临期清单", "按需", "批次查询接口", "秒级"),
    ]
    for i, row in enumerate(supply, 1):
        for j, v in enumerate(row):
            set_cell(t33, i, j, v)

    # 标题
    for p in doc.paragraphs[:12]:
        if p.text.strip() == "智慧零售系统后台开发":
            continue


def edit_detail_doc(doc):
    apply_mapping(doc, GENERAL)
    apply_mapping(doc, sorted(TABLE_MAP.items(), key=lambda x: -len(x[0])))
    apply_mapping(doc, sorted(SERVICE_MAP.items(), key=lambda x: -len(x[0])))

    # T2 服务一览：按实际模块表/实体/服务实现数更新
    t2 = doc.tables[1]
    counts = [
        ("14", "12", "11"), ("13", "12", "7"), ("12", "13", "12"),
        ("11", "10", "12"), ("8", "6", "7"), ("12", "11", "6"),
        ("17", "14", "5"), ("9", "9", "5"), ("15", "14", "12"),
    ]
    for i, (tables, entities, services) in enumerate(counts, 1):
        set_cell(t2, i, 3, tables)
        set_cell(t2, i, 4, entities)
        set_cell(t2, i, 5, services)
    # 合计行
    set_cell(t2, len(t2.rows) - 1, 3, "113（含 MQ 2）")
    set_cell(t2, len(t2.rows) - 1, 4, "101")
    set_cell(t2, len(t2.rows) - 1, 5, "77")


def main():
    os.makedirs(DST_DIR, exist_ok=True)
    shutil.copy2(SRC_BRIEF, DST_BRIEF)
    shutil.copy2(SRC_DETAIL, DST_DETAIL)
    d1 = docx.Document(DST_BRIEF)
    edit_summary_doc(d1)
    d1.save(DST_BRIEF)
    d2 = docx.Document(DST_DETAIL)
    edit_detail_doc(d2)
    d2.save(DST_DETAIL)
    print('saved', DST_BRIEF, os.path.getsize(DST_BRIEF))
    print('saved', DST_DETAIL, os.path.getsize(DST_DETAIL))


if __name__ == '__main__':
    main()