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

    private val patterns = java.util.concurrent.ConcurrentHashMap<String, List<Pair<Regex, String>>>()
    private val slot = Regex("\\{(\\d+)\\}")

    /** Exact entry first, then entries with {1}, {2} slots such as "Page {1}". */
    fun translate(code: String, text: String): String {
        find(code, text)?.let { return it }
        val list = patterns.getOrPut(code) {
            tables[code].orEmpty().filterKeys { slot.containsMatchIn(it) && slot.replace(it, "").count(Char::isLetter) >= 3 }
                .entries.sortedByDescending { it.key.length }
                .map { (key, value) ->
                    val regex = slot.split(key).joinToString("(.+?)") { Regex.escape(it) }
                    Regex(regex, RegexOption.DOT_MATCHES_ALL) to value
                }
        }
        for ((regex, value) in list) {
            val match = regex.matchEntire(text) ?: continue
            return slot.replace(value) { match.groupValues.getOrElse(it.groupValues[1].toInt()) { "" } }
        }
        return text
    }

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
