package com.example.domain.pronunciation

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

class GermanTtsController(context: Context) {
    private var tts: TextToSpeech? = null
    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private var currentLocaleTag = "de-DE"

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    applyLocale(currentLocaleTag)
                    _isReady.value = true
                } else {
                    Log.w("GermanTTS", "TextToSpeech init failed with status=$status")
                }
            }
        } catch (e: Exception) {
            Log.e("GermanTTS", "Could not initialize TextToSpeech", e)
        }
    }

    fun applyLocale(tag: String) {
        currentLocaleTag = tag
        val locale = Locale.forLanguageTag(tag)
        val result = tts?.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.setLanguage(Locale.GERMAN)
        }
    }

    fun speak(text: String, speed: Float = 1.0f) {
        val engine = tts ?: return
        val clean = text.trim()
        if (clean.isEmpty()) return
        engine.setSpeechRate(speed.coerceIn(0.4f, 1.5f))
        engine.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "sprachweg_${System.currentTimeMillis()}")
    }

    fun stop() {
        tts?.stop()
    }

    fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}

data class PronunciationReport(
    val expectedText: String,
    val recognizedText: String,
    val wordRecognitionPercent: Int,
    val charAlignmentPercent: Int,
    val focusSoundsDetected: List<String>,
    val tips: List<String>,
    val assessmentNote: String,
)

object PronunciationAnalyzer {

    private val specialSoundTips: List<Triple<String, String, String>> = listOf(
        Triple("ä", "Ä / ä", "Open front vowel — like 'e' in 'bed', held slightly longer when stressed."),
        Triple("ö", "Ö / ö", "Rounded 'e' — keep lips rounded as for 'o' while saying 'e' (exact AZ/TR 'ö')."),
        Triple("ü", "Ü / ü", "Rounded 'i' — keep lips rounded as for 'u' while saying 'ee' (exact AZ/TR 'ü')."),
        Triple("ß", "ß (Eszett)", "Crisp unvoiced double 'ss' after a long vowel or diphthong."),
        Triple("sch", "SCH", "One smooth 'sh' sound as in 'shut' — never separate s-c-h."),
        Triple("ch", "CH", "Soft front palatal hiss after e/i/ä/ö/ü ('ich'), deeper back breath after a/o/u ('Buch')."),
        Triple("ei", "EI", "Always sounds like English 'eye' (/aɪ/), never like 'ee'."),
        Triple("ie", "IE", "Always long clean 'ee' (/iː/) as in 'see'."),
        Triple("z", "Z", "Crisp sharp 'ts' (/ts/) as in 'cats' — never English 'z'."),
        Triple("w", "W", "Always voiced 'v' (/v/) as in 'Wasser'."),
        Triple("v", "V", "Usually unvoiced 'f' (/f/) in native German words like 'Vater'."),
        Triple("r", "R", "Soft uvular back 'r' at the start of a syllable; vowel-like '-er' at word end."),
    )

    fun evaluate(expected: String, recognized: String): PronunciationReport {
        val normExp = normalize(expected)
        val normRec = normalize(recognized)

        val expWords = normExp.split(" ").filter { it.isNotBlank() }
        val recWords = normRec.split(" ").filter { it.isNotBlank() }

        val matchedCount = expWords.count { w -> recWords.any { it == w || similarity(it, w) >= 0.8 } }
        val wordPct = if (expWords.isEmpty()) 0 else ((matchedCount.toDouble() / expWords.size) * 100).toInt()
        val charPct = (similarity(normExp, normRec) * 100).toInt()

        val lowerExp = expected.lowercase(Locale.GERMAN)
        val sounds = mutableListOf<String>()
        val tips = mutableListOf<String>()

        specialSoundTips.forEach { (needle, label, tip) ->
            if (needle in lowerExp) {
                sounds += label
                if (charPct < 92 || tips.size < 3) {
                    tips += "$label: $tip"
                }
            }
        }
        if (tips.isEmpty()) {
            tips += if (charPct >= 85) {
                "Great clarity! Repeat once slowly to lock in natural German vowel length and sentence rhythm."
            } else {
                "Listen once at 0.75x speed, tap each syllable mentally, then repeat clearly closer to the microphone."
            }
        }

        val note = "Word recognition reflects Android Speech-to-Text (de-DE). Alignment is character-level only — not studio acoustic phoneme grading."
        return PronunciationReport(
            expectedText = expected,
            recognizedText = recognized.ifBlank { "(no speech captured)" },
            wordRecognitionPercent = wordPct.coerceIn(0, 100),
            charAlignmentPercent = charPct.coerceIn(0, 100),
            focusSoundsDetected = sounds.distinct(),
            tips = tips.take(4),
            assessmentNote = note,
        )
    }

    private fun normalize(input: String): String = input
        .lowercase(Locale.GERMAN)
        .replace(Regex("[^a-zäöüß0-9\\s]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    internal fun similarity(a: String, b: String): Double {
        if (a == b) return 1.0
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val dist = levenshtein(a, b)
        return 1.0 - dist.toDouble() / max(a.length, b.length)
    }

    private fun levenshtein(a: String, b: String): Int {
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            System.arraycopy(curr, 0, prev, 0, prev.size)
        }
        return prev[b.length]
    }
}
