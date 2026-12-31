# Translating SprachWeg
1. Copy `app/src/main/assets/i18n/en.json` to `<code>.json` and translate the values only. Keep German examples in German.
2. Add the language to `UiLanguage` and `SupportLanguage` in `core/AppLanguage.kt` with the same code, then fix the places the compiler reports.
3. Run `python3 scripts/check-translations.py` to see missing entries.
4. Downloadable lessons go in `downloadables/<category>/<code>/`; add the code to `matchesLanguage` in `ExtrasScreen.kt`.

Not yet in these files: lesson data in `data/seed/` and messages that contain numbers or names.

## Filling the gaps automatically
Add the repository secret `GEMINI_API_KEY`, then run the **Translate missing texts** workflow in Actions. Review the result: it is machine translation.
