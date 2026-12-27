#!/usr/bin/env python3
"""Lists the texts each language file is missing compared with all the others."""
import json, pathlib

files = {p.stem: json.loads(p.read_text(encoding="utf-8")) for p in pathlib.Path("app/src/main/assets/i18n").glob("*.json")}
keys = set().union(*files.values())
for code, table in sorted(files.items()):
    missing = sorted(keys - table.keys())
    print(f"{code}: {len(table)} translated, {len(missing)} missing")
    for text in missing:
        print("  -", text.splitlines()[0][:80])
