# -*- coding: utf-8 -*-
"""按模块从本机 MySQL fci_retail 导出最终 DDL 与 seed 数据。"""
import os
import re
import subprocess
import sys

MYSQLDUMP = r"E:\MtSql\bin\mysqldump.exe"
MYSQL = r"E:\MtSql\bin\mysql.exe"
DB = "fci_retail"
OUT_DIR = os.path.dirname(os.path.abspath(__file__))
DATE = "2026-12-25"

GROUPS = [
    ("01_SYS_员工管理", "SYS 员工管理", "employee\\_%"),
    ("02_ART_商品与定价", "ART 商品与定价", "art\\_%"),
    ("03_PUR_进货与供应商", "PUR 进货与供应商", "pur\\_%"),
    ("04_STK_储鲜与损耗管控", "STK 储鲜与损耗管控", "stk\\_%"),
    ("05_STORE_门店运营与收银", "STORE 门店运营与收银", "store\\_%"),
    ("06_OMP_线上商城", "OMP 线上商城", "omp\\_%"),
    ("07_OMS_备货交付与售后", "OMS 备货交付与售后", "oms\\_%"),
    ("08_CRM_会员经营与促销", "CRM 会员经营与促销", "crm\\_%"),
    ("09_FIN_账务与经营分析", "FIN 账务与经营分析", "fin\\_%"),
    ("10_mq_trade", "MQ 交易事件基础设施", "t\\_trade\\_%"),
]

# 库中少量注释在历史导入时被错误转码，按模块原始 DDL 恢复为可读中文
COLUMN_COMMENT_FIX = {
    ("employee_attendance", "should_minutes"): "应出勤分钟",
    ("employee_attendance", "actual_minutes"): "实出勤分钟",
    ("employee_attendance", "source"): "1导入 2手工 3补卡",
    ("employee_attendance_record", "source"): "1打卡机 2手工补卡",
    ("employee_leave_request", "status"): "0待审 1通过 2驳回 3撤销",
    ("employee_shift", "store_id"): "门店",
    ("employee_shift", "shift_code"): "班次编码",
    ("employee_shift", "cross_day"): "是否跨天",
    ("employee_work_schedule", "status"): "0草稿 1发布 2锁定",
}
TABLE_COMMENT_FIX = {
    "t_trade_outbox": "交易事件发件箱（OMS 本地事务写，事务提交后发送 MQ，失败定时补偿）",
    "t_trade_event_consume": "交易事件消费幂等表（event_id+consumer 唯一去重）",
}
# 已损坏注释原文 -> 正确文本（按列定位，避免误替换正常注释）
BROKEN_COLUMN_COMMENTS = {
    "搴斿嚭鍕ゅ垎閽": "应出勤分钟",
    "瀹炲嚭鍕ゅ垎閽": "实出勤分钟",
    "1瀵煎叆 2鎵嬪伐 3琛ュ崱": "1导入 2手工 3补卡",
    "1鎵撳崱鏈?2鎵嬪伐琛ュ崱": "1打卡机 2手工补卡",
    "0寰呭? 1閫氳繃 2椹冲洖 3鎾ら攢": "0待审 1通过 2驳回 3撤销",
    "闂ㄥ簵": "门店",
    "鐝??缂栫爜": "班次编码",
    "鏄?惁璺ㄥぉ": "是否跨天",
    "0鑽夌? 1鍙戝竷 2閿佸畾": "0草稿 1发布 2锁定",
}


def run(args):
    p = subprocess.run(args, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
    if p.returncode != 0:
        raise RuntimeError(p.stderr.decode("utf-8", errors="ignore"))
    return p.stdout.decode("utf-8", errors="ignore")


def fix_comments(text):
    for bad, good in BROKEN_COLUMN_COMMENTS.items():
        text = text.replace("COMMENT '" + bad + "'", "COMMENT '" + good + "'")
    for table, good in TABLE_COMMENT_FIX.items():
        # 表注释出现在 ) ENGINE=... COMMENT='...'; 行
        pattern = re.compile(r"(CREATE TABLE `" + re.escape(table) + r"`[\s\S]*?ENGINE=InnoDB[^\n]*COMMENT=')[^']*(')")
        text = pattern.sub(lambda m: m.group(1) + good + m.group(2), text)
    return text


def query(sql):
    return run([MYSQL, "-h127.0.0.1", "-uroot", "-p123456", "--default-character-set=utf8mb4", "-N", "-e", sql]).strip()


def all_tables():
    out = query("SELECT table_name FROM information_schema.tables WHERE table_schema='%s' ORDER BY table_name;" % DB)
    return [x.strip() for x in out.splitlines() if x.strip()]


def tables_like(pattern):
    sql = ("SELECT table_name FROM information_schema.tables WHERE table_schema='%s' AND table_name LIKE '%s' ORDER BY table_name;"
           % (DB, pattern))
    return [x.strip() for x in query(sql).splitlines() if x.strip()]


def row_count(table):
    return int(query("SELECT COUNT(*) FROM `%s`.`%s`;" % (DB, table)) or 0)


def dump_ddl(tables):
    args = [MYSQLDUMP, "-h127.0.0.1", "-uroot", "-p123456", "--default-character-set=utf8mb4",
            "--no-data", "--skip-comments", "--skip-add-locks", "--no-tablespaces", DB] + tables
    return fix_comments(run(args))


def dump_inserts(table):
    args = [MYSQLDUMP, "-h127.0.0.1", "-uroot", "-p123456", "--default-character-set=utf8mb4",
            "--no-create-info", "--complete-insert", "--skip-extended-insert", "--skip-triggers",
            "--skip-comments", "--skip-add-locks", "--no-tablespaces", DB, table]
    text = run(args)
    return [ln for ln in text.splitlines() if ln.startswith("INSERT INTO ")]


def header(title, tables, total_rows):
    lines = [
        "-- " + "=" * 76,
        "-- 模块：%s" % title,
        "-- 来源：本机 MySQL 9.3 实例 fci_retail 库实际落库结构（%s 导出）" % DATE,
        "-- 统计：%d 张表，测试数据 %d 行" % (len(tables), total_rows),
        "-- 说明：本文件为最终建表 DDL（含 DROP TABLE IF EXISTS，执行将重建模块内全部表）。",
        "-- 配套：同模块 seed 文件提供测试数据。",
        "-- " + "=" * 76,
        "CREATE DATABASE IF NOT EXISTS `%s` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;" % DB,
        "USE `%s`;" % DB,
        "",
    ]
    return "\n".join(lines)


def seed_header(title, tables, total_rows):
    lines = [
        "-- " + "=" * 76,
        "-- 模块：%s · 测试数据" % title,
        "-- 来源：本机 MySQL 9.3 实例 fci_retail 库实际数据（%s 导出）" % DATE,
        "-- 统计：%d 张表，共 %d 行；按表先 DELETE 再 INSERT，可重复执行。" % (len(tables), total_rows),
        "-- 前置：先执行同模块 DDL 文件建表。",
        "-- " + "=" * 76,
        "CREATE DATABASE IF NOT EXISTS `%s` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;" % DB,
        "USE `%s`;" % DB,
        "SET NAMES utf8mb4;",
        "SET FOREIGN_KEY_CHECKS = 0;",
        "",
    ]
    return "\n".join(lines)


def build_group(prefix, title, pattern):
    tables = tables_like(pattern)
    if not tables:
        raise RuntimeError("no tables for " + pattern)
    counts = {t: row_count(t) for t in tables}
    total = sum(counts.values())
    ddl = header(title, tables, total) + "\n" + dump_ddl(tables).strip() + "\n"
    ddl_file = os.path.join(OUT_DIR, prefix + ".sql")
    open(ddl_file, "w", encoding="utf-8", newline="\n").write(ddl)

    parts = [seed_header(title, tables, total)]
    for t in tables:
        parts.append("-- ---------------------------- %s (%d 行) ----------------------------" % (t, counts[t]))
        parts.append("DELETE FROM `%s`;" % t)
        parts.extend(dump_inserts(t))
        parts.append("")
    parts.append("SET FOREIGN_KEY_CHECKS = 1;")
    parts.append("")
    seed_file = os.path.join(OUT_DIR, prefix + "seed.sql")
    open(seed_file, "w", encoding="utf-8", newline="\n").write("\n".join(parts))
    print("%-28s tables=%2d rows=%5d  %s / %s" % (prefix, len(tables), total,
                                                   os.path.basename(ddl_file), os.path.basename(seed_file)))
    return tables, counts


def build_all(tables):
    counts = {t: row_count(t) for t in tables}
    total = sum(counts.values())
    head = [
        "-- " + "=" * 76,
        "-- fci_retail 全库最终建表脚本（99 张表）",
        "-- 来源：本机 MySQL 9.3 实例 fci_retail 库实际落库结构（%s 导出）" % DATE,
        "-- 统计：99 张表，测试数据 %d 行；各模块拆分见同目录 01~10 脚本。" % total,
        "-- " + "=" * 76,
        "CREATE DATABASE IF NOT EXISTS `%s` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;" % DB,
        "USE `%s`;" % DB,
        "",
    ]
    open(os.path.join(OUT_DIR, "fci_retail_schema.sql"), "w", encoding="utf-8", newline="\n").write(
        "\n".join(head) + dump_ddl(tables).strip() + "\n")
    parts = [
        "-- " + "=" * 76,
        "-- fci_retail 全库测试数据脚本（99 张表）",
        "-- 来源：本机 MySQL 9.3 实例 fci_retail 库实际数据（%s 导出）" % DATE,
        "-- 统计：99 张表，共 %d 行；按表先 DELETE 再 INSERT，可重复执行。" % total,
        "-- " + "=" * 76,
        "CREATE DATABASE IF NOT EXISTS `%s` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;" % DB,
        "USE `%s`;" % DB,
        "SET NAMES utf8mb4;",
        "SET FOREIGN_KEY_CHECKS = 0;",
        "",
    ]
    for t in tables:
        parts.append("-- ---------------------------- %s (%d 行) ----------------------------" % (t, counts[t]))
        parts.append("DELETE FROM `%s`;" % t)
        parts.extend(dump_inserts(t))
        parts.append("")
    parts.append("SET FOREIGN_KEY_CHECKS = 1;")
    parts.append("")
    open(os.path.join(OUT_DIR, "fci_retail_seed.sql"), "w", encoding="utf-8", newline="\n").write("\n".join(parts))
    print("全库汇总: tables=%d rows=%d" % (len(tables), total))


if __name__ == "__main__":
    tables = all_tables()
    print("fci_retail 实际表数:", len(tables))
    used = set()
    for prefix, title, pattern in GROUPS:
        group_tables, _ = build_group(prefix, title, pattern)
        used.update(group_tables)
    missing = [t for t in tables if t not in used]
    if missing:
        print("WARN 未分组表:", missing)
    build_all(tables)