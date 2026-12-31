#!/usr/bin/env python3
"""Fills missing entries in assets/i18n/<code>.json with Gemini.

Usage: GEMINI_API_KEY=... python3 scripts/translate-missing.py tr az
Existing entries are never changed, so hand corrections are kept.
"""
import json, os, pathlib, re, sys, time, urllib.request

FOLDER = pathlib.Path("app/src/main/assets/i18n")
NAMES = {"az": "Azerbaijani", "tr": "Turkish", "de": "German", "ru": "Russian"}
SLOT = re.compile(r"\{\d+\}")
BATCH = 60


def ask(texts, language, key, model):
    prompt = (
        f"Translate these user interface texts of a German learning app into natural {language}. "
        "Keep German words and example sentences in German. Keep placeholders like {1}, emoji and line breaks. "
        "Return a JSON array of strings, same length and order.\n" + json.dumps(texts, ensure_ascii=False)
    )
    body = {"contents": [{"parts": [{"text": prompt}]}], "generationConfig": {"responseMimeType": "application/json"}}
    request = urllib.request.Request(
        f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent",
        data=json.dumps(body).encode(),
        headers={"Content-Type": "application/json", "x-goog-api-key": key},
    )
    with urllib.request.urlopen(request, timeout=120) as response:
        reply = json.load(response)
    return json.loads(reply["candidates"][0]["content"]["parts"][0]["text"])


def fill(code, english, key, model, translate=ask):
    path = FOLDER / f"{code}.json"
    table = json.loads(path.read_text(encoding="utf-8")) if path.exists() else {}
    missing = [k for k in english if k not in table]
    for start in range(0, len(missing), BATCH):
        keys = missing[start:start + BATCH]
        for attempt in range(4):
            try:
                result = translate([english[k] for k in keys], NAMES.get(code, code), key, model)
                if len(result) != len(keys):
                    raise ValueError("wrong number of translations")
                break
            except Exception as error:
                print(f"{code}: {error}; retrying")
                time.sleep(20 * (attempt + 1))
        else:
            print(f"{code}: stopped early, run again to continue")
            return False
        for k, value in zip(keys, result):
            # A translation that lost a placeholder is left for the next run.
            if isinstance(value, str) and sorted(SLOT.findall(value)) == sorted(SLOT.findall(english[k])):
                table[k] = value
        path.write_text(json.dumps(table, ensure_ascii=False, indent=1), encoding="utf-8")
        print(f"{code}: {min(start + BATCH, len(missing))}/{len(missing)}")
    return True


if __name__ == "__main__":
    key = os.environ.get("GEMINI_API_KEY") or sys.exit("Set GEMINI_API_KEY")
    model = os.environ.get("GEMINI_MODEL") or "gemini-flash-latest"
    english = json.loads((FOLDER / "en.json").read_text(encoding="utf-8"))
    results = [fill(code, english, key, model) for code in sys.argv[1:] or ["tr", "az"]]
    if not all(results):
        sys.exit("Some translations are still missing")
