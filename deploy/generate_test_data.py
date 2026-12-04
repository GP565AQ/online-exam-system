#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
生成 1000 条测试题目 Excel，用于验证批量导入性能（目标 ≤30 秒）
依赖：pip install openpyxl
"""
try:
    from openpyxl import Workbook
except ImportError:
    print("请先安装: pip install openpyxl")
    exit(1)

wb = Workbook()
ws = wb.active
ws.title = "题目导入模板"
ws.append(["题型", "题目内容", "选项A", "选项B", "选项C", "选项D", "答案", "分值", "难度", "分类"])

types = ["单选", "多选", "判断", "简答"]
categories = ["Java基础", "数据库", "计算机网络", "数据结构与算法", "系统设计"]
difficulties = ["EASY", "MEDIUM", "HARD"]

for i in range(1, 1001):
    t = types[i % 4]
    cat = categories[i % len(categories)]
    diff = difficulties[i % 3]
    content = f"【测试题{i}】在{cat}中，下列关于第{i}个知识点的描述，正确的是？"
    if t == "判断":
        ws.append([t, content, "正确", "错误", "", "", "A", 5, diff, cat])
    elif t == "简答":
        ws.append([t, f"【测试题{i}】简述{cat}中第{i}个知识点的核心原理。", "", "", "", "", "参考答案", 10, diff, cat])
    elif t == "多选":
        ws.append([t, content, "选项A内容", "选项B内容", "选项C内容", "选项D内容", "AC", 5, diff, cat])
    else:
        ws.append([t, content, "选项A内容", "选项B内容", "选项C内容", "选项D内容", "B", 5, diff, cat])

wb.save("questions_1000.xlsx")
print("已生成 questions_1000.xlsx，共 1000 条题目")
