#!/usr/bin/env python3
"""Adds every English text the screens can show to en.json, the list translators work from."""
import glob, json, re

ROOT = "app/src/main/java/com/example/"
OUT = "app/src/main/assets/i18n/en.json"
STRING = r'"((?:[^"\\\n]|\\.)*)"'
SHOWN = re.compile(
    r'(?:Text\(\s*(?:text = )?|makeText\([^,\n]+,\s*|\b\w*(?:[Tt]itle|[Ss]ubtitle|[Ll]abel|[Dd]escription|'
    r'[Mm]essage|[Ss]tatus|[Hh]int|En)\w*(?:\.value)? = |pickLocalized\(\s*[\w.]+,\s*)' + STRING
)
VALUE = re.compile(r"\$\{[^{}]*\}|\$[A-Za-z_]\w*")

with open(OUT, encoding="utf-8") as f:
    table = json.load(f)
for path in glob.glob(ROOT + "ui/**/*.kt", recursive=True) + glob.glob(ROOT + "data/seed/*.kt"):
    with open(path, encoding="utf-8") as f:
        source = f.read()
    for raw in SHOWN.findall(source):
        count = iter(range(1, 99))
        text = VALUE.sub(lambda m: "{%d}" % next(count), raw.replace("\\$", "$"))
        if "${" in text or text.endswith("GGUF)"):
            continue
        try:
            text = json.loads('"' + text.replace("\\'", "'") + '"')
        except ValueError:
            continue
        if re.search(r"[A-Za-z]{2}", re.sub(r"\{\d+\}", "", text)) and "://" not in text and not re.search("[əƏğĞıİşŞ]", text):
            table.setdefault(text, text)
with open(OUT, "w", encoding="utf-8") as f:
    json.dump(table, f, ensure_ascii=False, indent=1)
print(len(table), "entries in en.json")
