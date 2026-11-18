# -*- coding: utf-8 -*-
"""把原型 Vue 组件里的 <style scoped> 抽出来，加页面前缀后合成一份 pages.css。
   前缀做隔离：Vue 里靠 data-v-xxx 属性作用域，JSP 里靠一层包装 div（.pg-xxx）。
"""
import re, io, os

SRC = r"D:/IDEA_experience/Worklog/frontend/src"
OUT = r"D:/WorkBuddy_Workspace/Worklog/src/main/webapp/css/pages.css"

MAP = [
    ("workbench", "views/workbench/WorkbenchView.vue"),
    ("daily", "views/report/DailyReportView.vue"),
    ("daily", "components/report/ReportCalendar.vue"),
    ("weekly", "views/report/WeeklyReportView.vue"),
    ("messages", "views/message/MessageCenterView.vue"),
    ("profile", "views/profile/ProfileView.vue"),
    ("summary", "views/summary/SummaryView.vue"),
    ("summary", "components/common/MemberRosterDialog.vue"),
    ("settings", "views/system/SystemSettingsView.vue"),
    ("board", "views/dashboard/DashboardView.vue"),
    ("login", "views/LoginView.vue"),
]


def read(path):
    with io.open(path, encoding="utf-8") as f:
        return f.read()


def style_block(text):
    m = re.search(r"<style[^>]*>(.*?)</style>", text, re.S)
    return m.group(1) if m else ""


def strip_comments(css):
    return re.sub(r"/\*.*?\*/", "", css, flags=re.S)


def split_rules(css):
    """把 css 拆成 [(selector, body)] 与 @media 块，保留顺序。"""
    items = []
    i, n = 0, len(css)
    buf = []
    while i < n:
        ch = css[i]
        if ch == "{":
            sel = "".join(buf).strip()
            buf = []
            depth = 1
            j = i + 1
            start = j
            while j < n and depth:
                if css[j] == "{":
                    depth += 1
                elif css[j] == "}":
                    depth -= 1
                j += 1
            body = css[start:j - 1]
            items.append((sel, body))
            i = j
            continue
        if ch == "}":
            i += 1
            buf = []
            continue
        buf.append(ch)
        i += 1
    return items


def prefix_selector(sel, prefix):
    out = []
    for part in sel.split(","):
        part = part.strip()
        if not part:
            continue
        out.append(prefix + " " + part)
    return ", ".join(out)


def transform(css, prefix):
    css = strip_comments(css)
    css = re.sub(r":deep\(([^()]*(?:\([^()]*\))?[^()]*)\)", r"\1", css)
    css = re.sub(r":global\(([^()]*)\)", r"\1", css)
    out = []
    for sel, body in split_rules(css):
        sel = " ".join(sel.split())
        if not sel:
            continue
        if sel.startswith("@media") or sel.startswith("@supports"):
            out.append("%s {\n%s\n}" % (sel, transform(body, prefix)))
        elif sel.startswith("@keyframes") or sel.startswith("@-webkit-keyframes"):
            out.append("%s {%s}" % (sel, body))
        elif sel.startswith("@"):
            out.append("%s {%s}" % (sel, body))
        else:
            out.append("%s {\n%s\n}" % (prefix_selector(sel, prefix), body.strip()))
    return "\n".join(out)


chunks = ["/* =====================================================================\n"
          "   周览 Worklog · 页面级样式\n"
          "   由原型（Vue 版）各视图的 scoped 样式逐条等价迁移而来，未改任何数值；\n"
          "   每条规则加了 .pg-xxx 前缀做作用域隔离（对应原型里的 data-v 属性作用域）。\n"
          "   注意：本文件是生成产物，改样式请改对应结构的 app.css 或这里同步改。\n"
          "   ===================================================================== */\n"]

for key, rel in MAP:
    path = os.path.join(SRC, rel)
    css = style_block(read(path))
    if not css.strip():
        continue
    chunks.append("\n/* ---------- %s : %s ---------- */" % (key, os.path.basename(rel)))
    chunks.append(transform(css, ".pg-%s" % key))

with io.open(OUT, "w", encoding="utf-8", newline="\n") as f:
    f.write("\n".join(chunks))

print("written", OUT, os.path.getsize(OUT), "bytes")
