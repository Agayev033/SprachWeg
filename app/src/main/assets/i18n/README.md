# Translations
One file per language: `<code>.json`, mapping the English text to its translation. Keep German examples in German.
Missing entries show in English. Run `python3 scripts/check-translations.py` to list them.
A new language also needs an entry in `SupportLanguage` (core/AppLanguage.kt).
To start a new language, copy `en.json` and translate the values. In-code `pickLocalized` texts read these files first.
