#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Stage 2: 将 final_draft.md 转换为符合 html_rules 的完整 HTML 版式"""
import re
import html as html_lib

MD_PATH = "D:/project/online-exam-system/output/report-20261204/stage1/final_draft.md"
OUT_PATH = "D:/project/online-exam-system/output/report-20261204/stage2/formatted-实训报告.html"

with open(MD_PATH, encoding="utf-8") as f:
    lines = f.read().split("\n")

# 解析 Markdown 为块列表
blocks = []
i = 0
while i < len(lines):
    line = lines[i]
    stripped = line.strip()
    if not stripped:
        i += 1
        continue

    # 一级标题 # （文档标题，作为封面用，不进正文）
    if stripped.startswith("# ") and not stripped.startswith("## "):
        i += 1
        continue
    # 二级标题 ## -> h1（章级）
    if stripped.startswith("## "):
        blocks.append(("h1", stripped[3:].strip()))
        i += 1
        continue
    # 三级标题 ### -> h2（节级）
    if stripped.startswith("### "):
        blocks.append(("h2", stripped[4:].strip()))
        i += 1
        continue
    # 四级标题 #### -> h3
    if stripped.startswith("#### "):
        blocks.append(("h3", stripped[5:].strip()))
        i += 1
        continue
    # 水平线
    if stripped.startswith("---"):
        blocks.append(("hr", ""))
        i += 1
        continue
    # 表格
    if stripped.startswith("|"):
        table_lines = []
        while i < len(lines) and lines[i].strip().startswith("|"):
            table_lines.append(lines[i].strip())
            i += 1
        rows = []
        for tl in table_lines:
            cells = [c.strip() for c in tl.strip("|").split("|")]
            # 跳过分隔行 |---|---|
            if all(re.fullmatch(r":?-{2,}:?", c) for c in cells):
                continue
            rows.append(cells)
        if rows:
            blocks.append(("table", rows))
        continue
    # 无序列表
    if stripped.startswith("- "):
        items = []
        while i < len(lines) and lines[i].strip().startswith("- "):
            items.append(lines[i].strip()[2:].strip())
            i += 1
        blocks.append(("ul", items))
        continue
    # 有序列表
    if re.match(r"^\d+\.\s", stripped):
        items = []
        while i < len(lines) and re.match(r"^\d+\.\s", lines[i].strip()):
            items.append(re.sub(r"^\d+\.\s+", "", lines[i].strip()))
            i += 1
        blocks.append(("ol", items))
        continue
    # 普通段落（可能跨多行）
    para = [stripped]
    i += 1
    while i < len(lines):
        nxt = lines[i].strip()
        if (not nxt or nxt.startswith("#") or nxt.startswith("|") or
            nxt.startswith("- ") or re.match(r"^\d+\.\s", nxt) or nxt.startswith("---")):
            break
        para.append(nxt)
        i += 1
    blocks.append(("p", " ".join(para)))

def inline(text):
    """处理行内格式：**加粗** 与 `代码`"""
    text = html_lib.escape(text)
    text = re.sub(r"\*\*(.+?)\*\*", r"<strong>\1</strong>", text)
    text = re.sub(r"`(.+?)`", r"<code>\1</code>", text)
    return text

# 生成正文 HTML
body_parts = []
h1_counter = 0
in_abstract = False
for kind, content in blocks:
    if kind == "h1":
        h1_counter += 1
        sec_id = f"section-{h1_counter}"
        title = inline(content)
        # 摘要特殊处理：不加编号
        body_parts.append(f'<h1 id="{sec_id}" style="font-family:var(--ff-heading);font-size:var(--fs-h1);font-weight:var(--fw-bold);color:var(--color-primary);text-align:center;margin-top:var(--spacing-section);margin-bottom:var(--spacing-block)">{title}</h1>')
    elif kind == "h2":
        body_parts.append(f'<h2 style="font-family:var(--ff-heading);font-size:var(--fs-h2);font-weight:var(--fw-bold);color:var(--color-primary);margin-top:var(--spacing-block);margin-bottom:var(--spacing-paragraph)">{inline(content)}</h2>')
    elif kind == "h3":
        body_parts.append(f'<h3 style="font-family:var(--ff-heading);font-size:var(--fs-h3);font-weight:var(--fw-bold);color:var(--color-text);margin-top:var(--spacing-block);margin-bottom:var(--spacing-paragraph)">{inline(content)}</h3>')
    elif kind == "hr":
        # 章节分隔用满版下边框段落
        body_parts.append('<p style="border-bottom:1px solid var(--color-border);margin-top:var(--spacing-block);margin-bottom:var(--spacing-block)">&nbsp;</p>')
    elif kind == "p":
        is_abstract = content.startswith("本报告记录了") or content.startswith("**关键词**")
        style = "font-family:var(--ff-body);font-size:var(--fs-body);line-height:var(--lh-body);text-indent:2em;text-align:justify;margin-bottom:var(--spacing-paragraph)"
        if is_abstract:
            style += ";background:var(--color-callout-bg);padding:var(--spacing-paragraph)"
        body_parts.append(f'<p style="{style}">{inline(content)}</p>')
    elif kind == "ul":
        items = "".join(f'<li style="font-family:var(--ff-body);font-size:var(--fs-body);line-height:var(--lh-body);margin-bottom:0.4em">{inline(it)}</li>' for it in content)
        body_parts.append(f'<ul style="margin-left:2em;margin-bottom:var(--spacing-paragraph)">{items}</ul>')
    elif kind == "ol":
        items = "".join(f'<li style="font-family:var(--ff-body);font-size:var(--fs-body);line-height:var(--lh-body);margin-bottom:0.4em">{inline(it)}</li>' for it in content)
        body_parts.append(f'<ol style="margin-left:2em;margin-bottom:var(--spacing-paragraph)">{items}</ol>')
    elif kind == "table":
        rows = content
        header = rows[0]
        body_rows = rows[1:]
        thead = "<tr>" + "".join(f'<th style="font-family:var(--ff-heading);font-size:var(--fs-small);font-weight:var(--fw-bold);background:var(--color-primary);color:#FFFFFF;padding:6px;text-align:center;border:1px solid var(--color-border)">{inline(c)}</th>' for c in header) + "</tr>"
        tbody = ""
        for r in body_rows:
            tds = "".join(f'<td style="font-family:var(--ff-body);font-size:var(--fs-small);padding:6px;border:1px solid var(--color-border);text-align:left">{inline(c)}</td>' for c in r)
            tbody += f"<tr>{tds}</tr>"
        body_parts.append(f'<table style="width:100%;border-collapse:collapse;margin-top:var(--spacing-paragraph);margin-bottom:var(--spacing-block)"><thead>{thead}</thead><tbody>{tbody}</tbody></table>')

body_html = "\n".join(body_parts)

# 生成目录条目（h1 级别）
toc_items = []
h1_counter = 0
for kind, content in blocks:
    if kind == "h1":
        h1_counter += 1
        toc_items.append(f'<li><a href="#section-{h1_counter}" style="font-family:var(--ff-body);font-size:var(--fs-body);color:var(--color-text)">{inline(content)}</a></li>')
toc_html = "\n".join(toc_items)

full_html = f'''<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="UTF-8">
<meta name="docx-page-size" content="A4">
<title>计算机系统综合开发实训报告</title>
<style>
:root {{
  --typography-fontFamily-heading: "黑体", "SimHei", sans-serif;
  --typography-fontFamily-body: "宋体", "SimSun", serif;
  --typography-fontSize-h1: 18pt;
  --typography-fontSize-h2: 15pt;
  --typography-fontSize-h3: 13pt;
  --typography-fontSize-h4: 12pt;
  --typography-fontSize-body: 12pt;
  --typography-fontSize-small: 10.5pt;
  --typography-lineHeight-body: 1.6;
  --typography-lineHeight-heading: 1.3;
  --typography-fontWeight-bold: 700;
  --typography-fontWeight-normal: 400;
  --color-primary: #1565C0;
  --color-text: #212121;
  --color-muted: #616161;
  --color-border: #BDBDBD;
  --color-bg: #F5F7FA;
  --color-highlight: #00897B;
  --color-callout-bg: #EEF4FB;
  --fs-h1: var(--typography-fontSize-h1);
  --fs-h2: var(--typography-fontSize-h2);
  --fs-h3: var(--typography-fontSize-h3);
  --fs-h4: var(--typography-fontSize-h4);
  --fs-body: var(--typography-fontSize-body);
  --fs-small: var(--typography-fontSize-small);
  --ff-heading: var(--typography-fontFamily-heading);
  --ff-body: var(--typography-fontFamily-body);
  --lh-body: var(--typography-lineHeight-body);
  --lh-heading: var(--typography-lineHeight-heading);
  --fw-bold: var(--typography-fontWeight-bold);
  --fw-normal: var(--typography-fontWeight-normal);
  --fs-cover-title: 30pt;
  --spacing-paragraph: 0.8em;
  --spacing-section: 2em;
  --spacing-block: 1.2em;
  --page-content-width: 15.6cm;
}}
@page {{
  margin: 2.5cm 2.5cm 2.5cm 2.5cm;
  @bottom-center {{ content: counter(page); }}
}}
@page cover {{
  @bottom-center {{ content: none; }}
}}
section[role="cover"] {{ page: cover; }}
body {{
  max-width: var(--page-content-width);
  margin-left: auto;
  margin-right: auto;
  font-family: var(--ff-body);
  font-size: var(--fs-body);
  color: var(--color-text);
}}
.cover-title {{
  font-family: var(--ff-heading);
  font-size: var(--fs-cover-title);
  font-weight: var(--fw-bold);
  color: var(--color-primary);
  text-align: center;
  margin-top: 4em;
  margin-bottom: 1em;
}}
.cover-subtitle {{
  font-family: var(--ff-heading);
  font-size: var(--fs-h2);
  color: var(--color-muted);
  text-align: center;
  margin-bottom: 4em;
}}
.cover-meta {{
  font-family: var(--ff-body);
  font-size: var(--fs-body);
  text-align: center;
  line-height: var(--lh-body);
  margin-bottom: 1em;
}}
.toc-title {{
  font-family: var(--ff-heading);
  font-size: var(--fs-h1);
  font-weight: var(--fw-bold);
  text-align: center;
  margin-bottom: var(--spacing-block);
}}
.toc-list, .toc-list ol, .toc-list ul {{ list-style: none; }}
.toc-list li {{ margin-bottom: 0.6em; }}
code {{
  font-family: "Consolas", "Courier New", monospace;
  font-size: var(--fs-small);
  background: var(--color-bg);
}}
</style>
</head>
<body>
<section role="cover">
  <p class="cover-title">计算机系统综合开发实训报告</p>
  <p class="cover-subtitle">在线考试系统 —— 智能刷题与 AI 自动判卷平台</p>
  <p class="cover-meta">2026—2027 学年第一学期</p>
  <p class="cover-meta">4 学分 / 160 学时</p>
  <p class="cover-meta">提交日期：2026 年 12 月 18 日</p>
</section>
<section role="cover">
  <nav class="doc-toc" aria-label="文档目录">
    <p class="toc-title">目录</p>
    <ol class="toc-list">
      {toc_html}
    </ol>
  </nav>
</section>
<section role="body" data-page-restart="1">
{body_html}
</section>
</body>
</html>
'''

with open(OUT_PATH, "w", encoding="utf-8") as f:
    f.write(full_html)

print(f"HTML 已生成: {OUT_PATH}")
print(f"总 h1 章节数: {h1_counter}")
print(f"文件大小: {len(full_html)} 字符")
