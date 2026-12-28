package com.example.core

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import org.json.JSONObject

val LocalSupportLanguage = staticCompositionLocalOf { SupportLanguage.EN }

/** Language files: assets/i18n/<code>.json maps English text to its translation. */
object Translations {
    @Volatile private var appContext: Context? = null
    private val tables = java.util.concurrent.ConcurrentHashMap<String, Map<String, String>>()

    /** The language on screen, for messages built outside composables. */
    @Volatile var currentCode = "en"

    fun now(english: String): String = find(currentCode, english) ?: english

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun find(code: String, english: String): String? {
        val context = appContext ?: return null
        return tables.getOrPut(code) {
            runCatching {
                val json = JSONObject(context.assets.open("i18n/$code.json").bufferedReader().use { it.readText() })
                json.keys().asSequence().associateWith { json.getString(it) }
            }.getOrDefault(emptyMap())
        }[english]
    }
}

/** Translation of an English text. Missing entries stay in English. */
@Composable
fun tr(english: String): String {
    Translations.init(LocalContext.current)
    Translations.currentCode = LocalSupportLanguage.current.code
    return Translations.find(LocalSupportLanguage.current.code, english) ?: english
}

/** Like [tr] for messages with values: "{1}", "{2}" are replaced in order. */
@Composable
fun trf(template: String, vararg values: Any?): String =
    values.foldIndexed(tr(template)) { index, text, value -> text.replace("{${index + 1}}", value.toString()) }
