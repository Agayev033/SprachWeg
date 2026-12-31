#!/usr/bin/env python3
"""Copies translations written inside Kotlin code into assets/i18n, the one place to edit them.

Reads pickLocalized(...), pickUiLocalized(...) and fooEn/fooAz/fooTr(/fooDe) values.
Entries already in a language file are kept.
"""
import glob, json, pathlib, re

FOLDER = pathlib.Path("app/src/main/assets/i18n")
S = r'"((?:[^"\\\n]|\\.)*)"'
VALUE = re.compile(r"(?<!\\)\$(?:\{[^{}]*\}|[A-Za-z_]\w*)")
GAP = r"\s*,\s*"
CALLS = [
    (re.compile(r"pickLocalized\(\s*[\w.()]+" + GAP + GAP.join([S] * 3)), ("en", "az", "tr")),
    (re.compile(r"pickUiLocalized\(\s*[\w.()]+" + GAP + GAP.join([S] * 4)), ("en", "az", "tr", "de")),
]
FIELD = re.compile(r"\b(\w+?)(En|Az|Tr|De) = " + S)


def plain(raw, names):
    """Kotlin literal to text; values become {1}, {2} in the order of the English text."""
    def slot(match):
        name = match.group().strip("${}")
        if name not in names:
            names.append(name)
        return "{%d}" % (names.index(name) + 1)
    text = VALUE.sub(slot, raw).replace("\\$", "$").replace("\\'", "'")
    return json.loads('"' + text + '"')


tables = {p.stem: json.loads(p.read_text(encoding="utf-8")) for p in FOLDER.glob("*.json")}
found = []
for path in glob.glob("app/src/main/java/**/*.kt", recursive=True):
    source = pathlib.Path(path).read_text(encoding="utf-8")
    for pattern, codes in CALLS:
        found += [dict(zip(codes, m.groups())) for m in pattern.finditer(source)]
    open_groups = {}
    for name, suffix, raw in FIELD.findall(source):
        code = suffix.lower()
        if code == "en":
            open_groups[name] = {"en": raw}
            found.append(open_groups[name])
        elif name in open_groups:
            open_groups[name][code] = raw

options = {}
for group in found:
    names = []
    try:
        english = plain(group.pop("en"), names)
        others = {code: plain(raw, names) for code, raw in group.items()}
    except ValueError:
        continue
    if not others or not re.search(r"[A-Za-z]{2}", english):
        continue
    tables["en"].setdefault(english, english)
    for code, text in others.items():
        options.setdefault((code, english), set()).add(text)

added = ambiguous = 0
for (code, english), texts in options.items():
    if code not in tables or english in tables[code]:
        continue
    # One English text with different wordings stays in the code, which knows the context.
    if len(texts) > 1:
        ambiguous += 1
        continue
    tables[code][english] = texts.pop()
    added += 1

# Lesson quizzes: English sits in the lesson, Azerbaijani and Turkish in maps keyed by lesson id.
# Keys are "English#lessonId", so one lesson's wording never leaks into another.
def unquote(raw):
    return json.loads('"' + raw.replace("\\$", "$").replace("\\'", "'") + '"')


lessons, quizzes = {}, []
QUIZ = re.compile(
    r'"(l_\w+)" to (?:CourseLocalization\.)?LocalizedQuiz\(\s*(?:question = )?' + S +
    r'\s*,\s*(?:options = )?listOf\(([^)]*)\)\s*,\s*(?:fillBlankPrompt = )?' + S
)
for path in glob.glob("app/src/main/java/**/*.kt", recursive=True):
    source = pathlib.Path(path).read_text(encoding="utf-8")
    for block in source.split("LessonEntity(")[1:]:
        fields = dict(re.findall(r"\b(id|quizQuestion|quizOptionsCsv|fillBlankPromptDe) = " + S, block))
        if len(fields) == 4:
            lessons[fields["id"]] = fields
    for m in QUIZ.finditer(source):
        maps = re.findall(r"\b\w*Quizzes(Az|Tr)\b[^\n]*(?:mapOf|buildMap)", source[: m.start()])
        if maps:
            quizzes.append((maps[-1].lower(), m))

matched = 0
for code, m in quizzes:
    lesson = lessons.get(m[1])
    if not lesson:
        continue
    english = [unquote(lesson["quizQuestion"]), unquote(lesson["fillBlankPromptDe"])]
    english += [o.strip() for o in unquote(lesson["quizOptionsCsv"]).split("|")]
    other = [unquote(m[2]), unquote(m[4])] + [unquote(o) for o in re.findall(S, m[3])]
    if len(english) != len(other):
        continue
    for source_text, text in zip(english, other):
        key = f"{source_text}#{m[1]}"
        tables["en"].setdefault(key, source_text)
        tables[code].setdefault(key, text)
    matched += 1
print(matched, "lesson quizzes copied")

for code, table in tables.items():
    (FOLDER / f"{code}.json").write_text(json.dumps(table, ensure_ascii=False, indent=1), encoding="utf-8")
print(added, "translations copied from code;", ambiguous, "left because wordings differ")
