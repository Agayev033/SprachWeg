package com.example.data.extras

import java.util.Locale

data class KompositaSegment(
    val part: String,
    val meaning: String,
    val genderHint: String = "",
)

data class KompositaResult(
    val original: String,
    val segments: List<KompositaSegment>,
    val detectedArticle: String,
    val ruleNote: String,
)

object GermanKompositaEngine {
    // Ordered longest-first for greedy decomposition of German compounds.
    private val knownRoots: List<Triple<String, String, String>> = listOf(
        Triple("versicherung", "insurance", "die"),
        Triple("gesellschaft", "company / society", "die"),
        Triple("geschwindigkeit", "speed / velocity", "die"),
        Triple("begrenzung", "limit / restriction", "die"),
        Triple("krankenhaus", "hospital", "das"),
        Triple("führerschein", "driver's license", "der"),
        Triple("arbeitslos", "unemployed", ""),
        Triple("wohnungs", "apartment (genitive link)", "die"),
        Triple("krankheit", "illness", "die"),
        Triple("kranken", "sick / health", ""),
        Triple("gesundheit", "health", "die"),
        Triple("prüfung", "exam / test", "die"),
        Triple("vertrag", "contract", "der"),
        Triple("arbeits", "work (link)", "die"),
        Triple("arbeit", "work / job", "die"),
        Triple("verkehr", "traffic", "der"),
        Triple("bahnhof", "train station", "der"),
        Triple("schlüssel", "key", "der"),
        Triple("rechnung", "bill / invoice", "die"),
        Triple("termin", "appointment", "der"),
        Triple("meldung", "notice / report", "die"),
        Triple("schule", "school", "die"),
        Triple("steuer", "tax", "die"),
        Triple("zeichen", "sign / mark", "das"),
        Triple("wetter", "weather", "das"),
        Triple("kinder", "children", "die"),
        Triple("bücher", "books", "die"),
        Triple("wasser", "water", "das"),
        Triple("garten", "garden", "der"),
        Triple("zimmer", "room", "das"),
        Triple("küche", "kitchen", "die"),
        Triple("suche", "search", "die"),
        Triple("karte", "card / ticket", "die"),
        Triple("schein", "certificate / slip", "der"),
        Triple("preis", "price", "der"),
        Triple("haus", "house", "das"),
        Triple("bahn", "rail / train", "die"),
        Triple("zeit", "time", "die"),
        Triple("buch", "book", "das"),
        Triple("tier", "animal", "das"),
        Triple("hand", "hand", "die"),
        Triple("arzt", "doctor", "der"),
        Triple("geld", "money", "das"),
        Triple("land", "country", "das"),
        Triple("luft", "air", "die"),
        Triple("amt", "office / agency", "das"),
        Triple("weg", "way / path", "der"),
        Triple("tür", "door", "die"),
        Triple("zug", "train", "der"),
        Triple("rad", "wheel / bike", "das"),
        Triple("bus", "bus", "der"),
        Triple("tag", "day", "der"),
    )

    fun split(rawWord: String): KompositaResult {
        val clean = rawWord.trim().replace(Regex("^(der|die|das)\\s+", RegexOption.IGNORE_CASE), "")
        if (clean.isBlank()) {
            return KompositaResult("", emptyList(), "", "Enter a German compound noun to split.")
        }
        var remaining = clean.lowercase(Locale.GERMAN)
        val segments = mutableListOf<KompositaSegment>()
        var lastGender = ""

        while (remaining.isNotEmpty()) {
            // Skip Fugen-s / linking letter when sitting between roots
            if (segments.isNotEmpty() && (remaining.startsWith("s") || remaining.startsWith("n")) && remaining.length > 2) {
                val afterLink = remaining.substring(1)
                if (knownRoots.any { afterLink.startsWith(it.first) }) {
                    segments += KompositaSegment("-${remaining.first()}-", "linking sound (Fugenlaut)", "")
                    remaining = afterLink
                    continue
                }
            }
            val match = knownRoots.firstOrNull { remaining.startsWith(it.first) }
            if (match != null) {
                val display = match.first.replaceFirstChar { it.titlecase(Locale.GERMAN) }
                segments += KompositaSegment(display, match.second, match.third)
                if (match.third.isNotBlank()) lastGender = match.third
                remaining = remaining.removePrefix(match.first)
            } else {
                // Consume until next known root or end
                val nextIdx = (1 until remaining.length).firstOrNull { idx ->
                    knownRoots.any { remaining.substring(idx).startsWith(it.first) }
                } ?: remaining.length
                val chunk = remaining.substring(0, nextIdx)
                val guessedArticle = when {
                    chunk.endsWith("ung") || chunk.endsWith("heit") || chunk.endsWith("keit") || chunk.endsWith("schaft") || chunk.endsWith("tion") -> "die"
                    chunk.endsWith("chen") || chunk.endsWith("lein") || chunk.endsWith("ment") -> "das"
                    chunk.endsWith("er") || chunk.endsWith("ling") || chunk.endsWith("ismus") -> "der"
                    else -> ""
                }
                if (guessedArticle.isNotBlank()) lastGender = guessedArticle
                segments += KompositaSegment(chunk.replaceFirstChar { it.titlecase(Locale.GERMAN) }, "stem / modifier", guessedArticle)
                remaining = remaining.substring(nextIdx)
            }
        }

        val ruleNote = if (lastGender.isNotBlank()) {
            "German compound rule (Grundwort): the LAST noun determines the gender → \"$lastGender ${clean.replaceFirstChar { it.titlecase(Locale.GERMAN) }}\"."
        } else {
            "Tip: In German compounds, the final part always sets both the core meaning and grammatical gender (der/die/das)."
        }

        return KompositaResult(
            original = clean.replaceFirstChar { it.titlecase(Locale.GERMAN) },
            segments = segments,
            detectedArticle = lastGender,
            ruleNote = ruleNote,
        )
    }
}
