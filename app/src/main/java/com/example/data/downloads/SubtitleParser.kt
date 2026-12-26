package com.example.data.downloads

data class SubtitleCue(
    val index: Int,
    val startMs: Long,
    val endMs: Long,
    val text: String,
)

object SubtitleParser {
    private val timeRegex = Regex(
        "(?:(\\d{1,2}):)?(\\d{2}):(\\d{2})[,.](\\d{1,3})\\s*-->\\s*(?:(\\d{1,2}):)?(\\d{2}):(\\d{2})[,.](\\d{1,3})"
    )
    private val htmlTagRegex = Regex("<[^>]+>")
    private val assTagRegex = Regex("\\{[^}]*\\}")
    private val wordRegex = Regex("[\\p{L}ÄÖÜäöüß0-9'-]+")

    fun parse(rawContent: String): List<SubtitleCue> {
        if (rawContent.isBlank()) return emptyList()
        val normalized = rawContent
            .removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace("\r", "\n")
        val blocks = normalized.split(Regex("\\n{2,}"))
        val cues = mutableListOf<SubtitleCue>()
        var idx = 1
        for (block in blocks) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.isEmpty()) continue
            if (lines.first().startsWith("WEBVTT", ignoreCase = true) ||
                lines.first().startsWith("NOTE", ignoreCase = true)
            ) continue
            val timeLineIdx = lines.indexOfFirst { timeRegex.containsMatchIn(it) }
            if (timeLineIdx < 0) continue
            val match = timeRegex.find(lines[timeLineIdx]) ?: continue
            val startMs = toMillis(match.groupValues[1], match.groupValues[2], match.groupValues[3], match.groupValues[4])
            val endMs = toMillis(match.groupValues[5], match.groupValues[6], match.groupValues[7], match.groupValues[8])
            if (endMs <= startMs) continue
            val bodyLines = lines.drop(timeLineIdx + 1)
            val cleanText = bodyLines
                .joinToString(" ")
                .replace(htmlTagRegex, "")
                .replace(assTagRegex, "")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&nbsp;", " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            if (cleanText.isNotEmpty()) {
                cues.add(SubtitleCue(index = idx++, startMs = startMs, endMs = endMs, text = cleanText))
            }
        }
        return cues.sortedBy { it.startMs }
    }

    fun activeCue(cues: List<SubtitleCue>, positionMs: Long): SubtitleCue? =
        cues.firstOrNull { positionMs in it.startMs..it.endMs }

    fun tokenizeWords(sentence: String): List<String> =
        wordRegex.findAll(sentence).map { it.value }.toList()

    fun normalizeWord(word: String): String =
        word.trim().trim { !it.isLetterOrDigit() && it !in "äöüßÄÖÜ" }.lowercase()

    fun formatTimestamp(ms: Long): String {
        val totalSec = (ms.coerceAtLeast(0L) / 1000L)
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return if (hours > 0) {
            String.format("%d:%02d:%02d", hours, mins, secs)
        } else {
            String.format("%02d:%02d", mins, secs)
        }
    }

    private fun toMillis(h: String, m: String, s: String, ms: String): Long {
        val hours = h.toLongOrNull() ?: 0L
        val mins = m.toLongOrNull() ?: 0L
        val secs = s.toLongOrNull() ?: 0L
        val millis = ms.padEnd(3, '0').take(3).toLongOrNull() ?: 0L
        return ((hours * 3600L) + (mins * 60L) + secs) * 1000L + millis
    }
}
