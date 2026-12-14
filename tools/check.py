#!/usr/bin/env python3
"""فحوص سريعة لملفات المشروع (لا تغني عن البناء)."""
import glob, re, sys
import xml.dom.minidom as xml

root = "app/src/main/"
src = root + "java/com/arabickb/shaped/"
read = lambda p: open(p, encoding="utf-8").read()
failed = []

def check(name, ok):
    print("PASS" if ok else "FAIL", name)
    if not ok:
        failed.append(name)

for f in glob.glob(root + "assets/*.txt"):
    check("asset " + f.split("/")[-1], bool(read(f).strip()))
for f in glob.glob(root + "**/*.xml", recursive=True):
    xml.parse(f)
check("xml parses", True)
for f in glob.glob(src + "*.kt"):
    s = re.sub(r'//.*|/\*[\s\S]*?\*/|"(\\.|[^"\\\n])*"|\'(\\.|[^\'\\])+\'', "", read(f))
    check("brackets " + f.split("/")[-1], all(s.count(a) == s.count(b) for a, b in ("{}", "()", "[]")))
tools = read(src + "Tools.kt")
service = read(src + "ShapedKeyboardService.kt")
iface = tools.split("interface ToolsActions {")[1].split("\n}")[0]
missing = [n for n in re.findall(r"fun (\w+)", iface) if "override fun " + n + "(" not in service]
check("ToolsActions implemented %s" % missing, not missing)
icons = read(src + "Icons.kt")
names = re.findall(r"[A-Z_]{3,}", icons.split("enum class Ic {")[1].split("}")[0])
undrawn = [n for n in names if not re.search(r"Ic\.%s\b" % n, icons)]
check("icons drawn %s" % undrawn, not undrawn)
themes = re.findall(r'ThemeDef\("([^"]+)"', read(src + "Themes.kt"))
check("theme names unique", len(themes) == len(set(themes)))
sys.exit(1 if failed else 0)
