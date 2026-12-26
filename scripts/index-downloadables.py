#!/usr/bin/env python3
"""Writes downloadables/index.json, the file list the app reads."""
import json, subprocess

entries = subprocess.check_output(["git", "ls-files", "-s", "-z", "downloadables"], text=True, encoding="utf-8")
tree = []
for entry in filter(None, entries.split("\0")):
    meta, path = entry.split("\t", 1)
    if not path.endswith(("/index.json", "/README.md")):
        tree.append({"path": path, "sha": meta.split()[1]})
with open("downloadables/index.json", "w", encoding="utf-8") as out:
    json.dump({"tree": tree}, out, ensure_ascii=False, indent=1)
