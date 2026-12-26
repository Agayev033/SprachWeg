package com.example.data.books

data class CefrEstimate(
    val level: String,
    /** "graded" (built-in reader), "curated" (known classic), "measured" (analyzed from full text), "estimated" (author/title heuristic) */
    val source: String,
    val note: String,
)

object GermanCefrEstimator {

    private val curatedByGutenbergId: Map<Int, CefrEstimate> = mapOf(
        // A1
        24571 to CefrEstimate("A1", "curated", "Short rhyming children's stories"),
        19792 to CefrEstimate("A1", "curated", "Short rhyming children's stories"),
        // A2
        17161 to CefrEstimate("A2", "curated", "Classic illustrated comic verse"),
        21149 to CefrEstimate("A2", "curated", "Classic illustrated comic verse"),
        20051 to CefrEstimate("A2", "curated", "Brothers Grimm fairy tales"),
        14515 to CefrEstimate("A2", "curated", "Grimm fairy tales"),
        2591 to CefrEstimate("A2", "curated", "Fairy tale collection"),
        // B1
        9158 to CefrEstimate("B1", "curated", "Short witty Enlightenment fables"),
        21989 to CefrEstimate("B1", "curated", "Short Kafka parables & sketches"),
        23532 to CefrEstimate("B1", "curated", "Short reflective prose pieces"),
        19638 to CefrEstimate("B1", "curated", "Ultra-short narrative sketch"),
        // B2
        22367 to CefrEstimate("B2", "curated", "Iconic modern novella, clear syntax"),
        21593 to CefrEstimate("B2", "curated", "Focused dramatic short story"),
        25791 to CefrEstimate("B2", "curated", "Compact narrative novella"),
        30655 to CefrEstimate("B2", "curated", "Classic short story"),
        16304 to CefrEstimate("B2", "curated", "Short novel fragment"),
        2499 to CefrEstimate("B2", "curated", "Lyrical meditative novel"),
        41907 to CefrEstimate("B2", "curated", "Coming-of-age psychological novel"),
        // C1
        19790 to CefrEstimate("C1", "curated", "North Sea realist novella"),
        23313 to CefrEstimate("C1", "curated", "Elevated literary novella"),
        5323 to CefrEstimate("C1", "curated", "Literary realism & nuanced dialogue"),
        2407 to CefrEstimate("C1", "curated", "Classical epistolary novel"),
        2408 to CefrEstimate("C1", "curated", "Classical epistolary novel"),
        69327 to CefrEstimate("C1", "curated", "Layered modernist novel"),
        34811 to CefrEstimate("C1", "curated", "Expansive multi-generation novel"),
        65661 to CefrEstimate("C1", "curated", "Dense intellectual novel (Vol. 1)"),
        65662 to CefrEstimate("C1", "curated", "Dense intellectual novel (Vol. 2)"),
        // C2
        2229 to CefrEstimate("C2", "curated", "Classical dramatic verse tragedy"),
        2230 to CefrEstimate("C2", "curated", "Complex allegorical verse drama"),
        21000 to CefrEstimate("C2", "curated", "Classical dramatic verse tragedy"),
        7205 to CefrEstimate("C2", "curated", "Aphoristic philosophical prose"),
        7204 to CefrEstimate("C2", "curated", "High philosophical prose"),
        7203 to CefrEstimate("C2", "curated", "Polemical philosophy"),
        6343 to CefrEstimate("C2", "curated", "Dense foundational epistemology"),
        5740 to CefrEstimate("C2", "curated", "Analytical philosophy treatise"),
        47406 to CefrEstimate("C2", "curated", "Classical philosophical essays"),
        40739 to CefrEstimate("C2", "curated", "Academic psychoanalytic treatise"),
        61543 to CefrEstimate("C2", "curated", "Complex analytical psychology"),
        8085 to CefrEstimate("C2", "curated", "Epic poetic verse translation"),
        58804 to CefrEstimate("C2", "curated", "Historical linguistics reference"),
    )

    private val c2Keywords = listOf(
        "kritik", "philosoph", "metaphysik", "tractatus", "vernunft", "zarathustra",
        "aphorismen", "traumdeutung", "psychologische", "ethik", "ontologie",
        "jenseits von gut", "götzen", "schopenhauer", "kant", "hegel", "wittgenstein",
    )

    private val c1Keywords = listOf(
        "tragödie", "faust", "komödie", "drama", "schauspiel", "gedichte", "roman",
        "zauberberg", "buddenbrooks", "effi briest", "werther", "schimmelreiter",
        "tonio kröger", "novelle", "prozess", "briefe", "geschichtlich",
    )

    private val a2Keywords = listOf(
        "märchen", "kinder", "kinderbuch", "bilderbuch", "struwwelpeter", "max und moritz",
        "heidi", "geschichten für kinder", "sagen", "reime", "jugendbuch", "abc",
    )

    private val b1Keywords = listOf(
        "fabel", "erzählung", "erzählungen", "kurzgeschichte", "schwank", "anekdote",
        "reise", "abenteuer", "volksmärchen", "tiergeschichten", "humoreske",
    )

    private val c2Authors = listOf("kant", "nietzsche", "schopenhauer", "hegel", "wittgenstein", "freud", "jung", "fichte", "husserl")
    private val c1Authors = listOf("goethe", "schiller", "thomas mann", "fontane", "kleist", "hölderlin", "storm", "rilke")
    private val b2Authors = listOf("kafka", "hesse", "schnitzler", "zweig", "musil", "hoffmann", "keller")
    private val a2Authors = listOf("grimm", "busch", "spyri", "heinrich hoffmann", "andersen", "hauff", "bechstein")

    fun estimateFromMetadata(
        gutenbergId: Int?,
        title: String,
        author: String,
        subjectsHint: String = "",
        fallbackLevel: String = "B2",
    ): CefrEstimate {
        if (gutenbergId != null) {
            curatedByGutenbergId[gutenbergId]?.let { return it }
        }
        val text = "${title.lowercase()} ${subjectsHint.lowercase()}"
        val auth = author.lowercase()

        return when {
            c2Keywords.any { it in text } || c2Authors.any { it in auth } ->
                CefrEstimate("C2", "estimated", "Philosophy / academic German")
            a2Keywords.any { it in text } || a2Authors.any { it in auth } ->
                CefrEstimate("A2", "estimated", "Fairy tales / young readers")
            b1Keywords.any { it in text } ->
                CefrEstimate("B1", "estimated", "Short stories / fables")
            c1Keywords.any { it in text } || c1Authors.any { it in auth } ->
                CefrEstimate("C1", "estimated", "Classic literary German")
            b2Authors.any { it in auth } ->
                CefrEstimate("B2", "estimated", "Modern classic prose")
            else ->
                CefrEstimate(fallbackLevel.ifBlank { "B2" }, "estimated", "Estimated from catalog")
        }
    }

    /**
     * Measures CEFR reading difficulty directly from real German prose using
     * adapted German Flesch (Amstad) readability + compound word length + formal syntax markers.
     */
    fun estimateFromText(rawGermanText: String): CefrEstimate {
        val sample = rawGermanText.take(60_000).trim()
        if (sample.length < 150) {
            return CefrEstimate("A1", "measured", "Short sample text")
        }

        val sentences = sample.split(Regex("[.!?]+"))
            .map { it.trim() }
            .filter { it.count(Char::isLetter) >= 3 }
        val words = Regex("""[\p{L}]+""").findAll(sample).map { it.value }.toList()
        if (words.size < 20 || sentences.isEmpty()) {
            return CefrEstimate("A1", "measured", "Short sample text")
        }

        val avgSentenceLen = words.size.toDouble() / sentences.size.coerceAtLeast(1)
        val avgSyllablesPerWord = words.sumOf { countGermanSyllables(it) }.toDouble() / words.size
        val longWordRatio = words.count { it.length >= 12 }.toDouble() / words.size

        // Amstad readability formula for German: 180 - ASL - (58.5 * ASW)
        val amstad = 180.0 - avgSentenceLen - (58.5 * avgSyllablesPerWord)
        val lower = sample.lowercase()
        val formalMarkers = listOf(
            "demzufolge", "ungeachtet", "wenngleich", "gleichwohl", "insofern",
            "obgleich", "nichtsdestoweniger", "hierbei", "vermittels", "sodass",
            "wiewohl", "erkenntnis", "vernünft", "widerspruch", "bewusstsein",
        ).count { it in lower }

        val score = amstad - (longWordRatio * 45.0) - (formalMarkers * 3.0)
        val level = when {
            score >= 82.0 && avgSentenceLen < 8.5 -> "A0"
            score >= 72.0 -> "A1"
            score >= 60.0 -> "A2"
            score >= 47.0 -> "B1"
            score >= 34.0 -> "B2"
            score >= 20.0 -> "C1"
            else -> "C2"
        }

        val avgLenDisplay = String.format(java.util.Locale.US, "%.1f", avgSentenceLen)
        return CefrEstimate(
            level = level,
            source = "measured",
            note = "Text readability · ~$avgLenDisplay words/sentence",
        )
    }

    private fun countGermanSyllables(word: String): Int {
        val w = word.lowercase()
        val groups = Regex("[aeiouyäöü]+").findAll(w).count()
        return groups.coerceAtLeast(1)
    }

    fun shortSourceLabel(source: String): String = when (source) {
        "graded" -> "Graded"
        "curated" -> "CEFR"
        "measured" -> "Measured"
        else -> "Est."
    }
}
