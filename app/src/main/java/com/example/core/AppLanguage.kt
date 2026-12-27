package com.example.core

enum class UiLanguage(val code: String, val nativeName: String, val shortCode: String) {
    EN("en", "English", "EN"),
    AZ("az", "Azərbaycan", "AZ"),
    TR("tr", "Türkçe", "TR"),
    DE("de", "Deutsch", "DE");

    companion object {
        fun fromCode(code: String): UiLanguage = entries.firstOrNull { it.code == code } ?: EN
    }
}

enum class SupportLanguage(val code: String, val nativeName: String, val shortCode: String) {
    EN("en", "English", "EN"),
    AZ("az", "Azərbaycan dili", "AZ"),
    TR("tr", "Türkçe", "TR");

    companion object {
        fun fromCode(code: String): SupportLanguage = entries.firstOrNull { it.code == code } ?: EN
    }
}

enum class CefrLevel(val code: String, val order: Int, val germanName: String) {
    A0("A0", 0, "Grundlagen"),
    A1("A1", 1, "Anfänger"),
    A2("A2", 2, "Grundstufe"),
    B1("B1", 3, "Mittelstufe"),
    B2("B2", 4, "Gute Mittelstufe"),
    C1("C1", 5, "Fortgeschritten"),
    C2("C2", 6, "Muttersprachlich");

    companion object {
        fun fromCode(code: String): CefrLevel = entries.firstOrNull { it.code == code } ?: A0
    }
}

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark"),
    BLACK("black");

    val displayLabel: String
        get() = when (this) {
            SYSTEM -> "System"
            LIGHT -> "Light"
            DARK -> "Dark"
            BLACK -> "Pure Black"
        }

    companion object {
        fun fromKey(key: String): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class AiProviderType(val id: String, val displayName: String, val requiresKey: Boolean) {
    GEMINI_BUILTIN("gemini", "Gemini (Built-in)", false),
    GEMINI_BYOK("gemini_api", "Gemini (API Key)", true),
    LOCAL_GGUF("gguf", "Local GGUF Model", false),
    OPENAI("openai", "OpenAI API", true),
    ANTHROPIC("anthropic", "Anthropic Claude", true),
    OPENROUTER("openrouter", "OpenRouter", true),
    CUSTOM_COMPAT("custom", "Custom OpenAI-Compatible", true),
    OFFLINE_RULES("offline", "Offline Rule Tutor", false);

    companion object {
        fun fromId(id: String): AiProviderType = entries.firstOrNull { it.id == id } ?: GEMINI_BUILTIN
    }
}

fun pickLocalized(
    lang: SupportLanguage,
    en: String,
    az: String,
    tr: String,
): String = Translations.find(lang.code, en) ?: when (lang) {
    SupportLanguage.AZ -> az
    SupportLanguage.TR -> tr
    // English, and any new language whose file lacks this entry.
    else -> en
}

fun pickUiLocalized(
    lang: UiLanguage,
    en: String,
    az: String,
    tr: String,
    de: String,
): String = when (lang) {
    UiLanguage.EN -> en
    UiLanguage.AZ -> az
    UiLanguage.TR -> tr
    UiLanguage.DE -> de
}
