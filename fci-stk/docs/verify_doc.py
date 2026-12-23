# -*- coding: utf-8 -*-
import os
from docx import Document
from docx.shared import RGBColor

OUT = r"E:/AAAmy/system-design/项目文件夹/fci-backend/fci-stk/模块设计.docx"
d = Document(OUT)

# 图片数
inlines = len(d.inline_shapes)

# 蓝色检测
def is_blue(rgb):
    if rgb is None:
        return False
    r, g, b = rgb[0], rgb[1], rgb[2]
    return b > 90 and b > r + 25 and b > g + 15

blue_hits = []
for p in d.paragraphs:
    for run in p.runs:
        c = run.font.color
        if c is not None and c.rgb is not None:
            rgb = (c.rgb[0], c.rgb[1], c.rgb[2])
            if is_blue(rgb):
                blue_hits.append((run.text[:30], rgb))
for tb in d.tables:
    for row in tb.rows:
        for cell in row.cells:
            for p in cell.paragraphs:
                for run in p.runs:
                    c = run.font.color
                    if c is not None and c.rgb is not None:
                        rgb = (c.rgb[0], c.rgb[1], c.rgb[2])
                        if is_blue(rgb):
                            blue_hits.append((run.text[:30], rgb))

# 正文字数（不含表格）
body_chars = sum(len(p.text) for p in d.paragraphs)
# 表格字数
tbl_chars = 0
for tb in d.tables:
    for row in tb.rows:
        for cell in row.cells:
            tbl_chars += len(cell.text)

# 图题
fig_caps = [p.text for p in d.paragraphs if p.text.startswith("图 3-") or p.text.startswith("图 5-")]
# 章节标题
heads = [p.text for p in d.paragraphs if p.text.strip().startswith(("1  ", "2  ", "3  ", "4  ", "5  ", "6  "))]

print("images:", inlines)
print("paragraphs:", len(d.paragraphs))
print("tables:", len(d.tables))
print("body_chars(excl tables):", body_chars)
print("table_chars:", tbl_chars)
print("blue_hits:", len(blue_hits), blue_hits[:5])
print("figure_captions:", len(fig_caps))
for c in fig_caps:
    print("  ", c)
print("headings:")
for h in heads:
    print("  ", h)