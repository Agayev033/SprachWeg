package com.example.data.downloads

import com.example.data.database.LessonEntity
import com.example.data.database.VocabEntry
import org.json.JSONArray
import org.json.JSONObject

data class ParsedCoursePack(
    val title: String,
    val cefrLevel: String,
    val lessonIdPrefix: String,
    val lessons: List<LessonEntity>,
    val vocab: List<VocabEntry>,
)

/**
 * Pure-Kotlin codec for importing custom SprachWeg offline course packs from local JSON files.
 * Accepts either `{ "title": "...", "cefrLevel": "A2", "lessons": [...], "vocab": [...] }`
 * or a bare JSON array `[ { ...lesson... } ]`.
 */
object LocalCoursePackCodec {

    fun parseJson(
        rawJson: String,
        fallbackTitle: String,
        packStamp: Long = System.currentTimeMillis(),
    ): Result<ParsedCoursePack> = runCatching {
        val trimmed = rawJson.trim()
        require(trimmed.isNotBlank()) { "Selected course file is empty." }

        val prefix = "lc_${packStamp}_"
        val title: String
        val level: String
        val lessonsArray: JSONArray
        val vocabArray: JSONArray?

        if (trimmed.startsWith("{")) {
            val root = JSONObject(trimmed)
            title = root.optString("title", fallbackTitle).trim().ifBlank { fallbackTitle }
            level = root.optString("cefrLevel", "A1").trim().uppercase().ifBlank { "A1" }
            lessonsArray = root.optJSONArray("lessons")
                ?: throw IllegalArgumentException("JSON object must contain a 'lessons' array.")
            vocabArray = root.optJSONArray("vocab")
        } else if (trimmed.startsWith("[")) {
            title = fallbackTitle.ifBlank { "Imported Course" }
            level = "A1"
            lessonsArray = JSONArray(trimmed)
            vocabArray = null
        } else {
            throw IllegalArgumentException("Expected a JSON object or array for a course pack.")
        }

        val vocab = mutableListOf<VocabEntry>()
        if (vocabArray != null) {
            for (i in 0 until vocabArray.length()) {
                val v = vocabArray.optJSONObject(i) ?: continue
                val german = v.optString("german").trim()
                if (german.isBlank()) continue
                val meaningEn = v.optString("meaningEn", v.optString("meaning", german)).trim()
                val vocabId = v.optString("id").trim().ifBlank { "${prefix}v_$i" }
                vocab += VocabEntry(
                    id = vocabId,
                    german = german,
                    article = v.optString("article", "").trim(),
                    gender = v.optString("gender", "").trim(),
                    plural = v.optString("plural", "").trim(),
                    wordClass = v.optString("wordClass", "phrase").trim().ifBlank { "phrase" },
                    verbForms = v.optString("verbForms", "").trim(),
                    ipa = v.optString("ipa", "").trim(),
                    cefrLevel = v.optString("cefrLevel", level).trim().uppercase().ifBlank { level },
                    category = v.optString("category", "Imported").trim().ifBlank { "Imported" },
                    meaningEn = meaningEn,
                    meaningAz = v.optString("meaningAz", meaningEn).trim().ifBlank { meaningEn },
                    meaningTr = v.optString("meaningTr", meaningEn).trim().ifBlank { meaningEn },
                    exampleDe = v.optString("exampleDe", german).trim().ifBlank { german },
                    exampleEn = v.optString("exampleEn", meaningEn).trim().ifBlank { meaningEn },
                    exampleAz = v.optString("exampleAz", meaningEn).trim().ifBlank { meaningEn },
                    exampleTr = v.optString("exampleTr", meaningEn).trim().ifBlank { meaningEn },
                )
            }
        }

        val lessons = mutableListOf<LessonEntity>()
        for (i in 0 until lessonsArray.length()) {
            val l = lessonsArray.optJSONObject(i) ?: continue
            val titleDe = l.optString("titleDe", l.optString("title", "")).trim()
            val titleEn = l.optString("titleEn", titleDe).trim()
            if (titleDe.isBlank() && titleEn.isBlank()) continue
            val resolvedDe = titleDe.ifBlank { titleEn }
            val resolvedEn = titleEn.ifBlank { titleDe }
            val rawLevel = l.optString("cefrLevel", level).trim().uppercase().ifBlank { level }
            val introEn = l.optString("introEn", l.optString("intro", "Imported local German lesson.")).trim()
            val objectivesEn = l.optString("objectivesEn", "Practice key vocabulary and phrases.").trim()
            val grammarEn = l.optString("grammarTipEn", "Review word order and noun capitalization.").trim()
            val revisionEn = l.optString("revisionHintEn", "Repeat key sentences aloud.").trim()
            val optsArr = l.optJSONArray("quizOptions")
            val optionsCsv = when {
                optsArr != null && optsArr.length() >= 2 ->
                    (0 until optsArr.length()).mapNotNull { idx ->
                        optsArr.optString(idx).trim().takeIf { it.isNotEmpty() }
                    }.joinToString("|")
                l.optString("quizOptionsCsv").isNotBlank() -> l.optString("quizOptionsCsv").trim()
                else -> "Ja|Nein"
            }
            val optionCount = optionsCsv.split("|").size.coerceAtLeast(1)
            val correctIndex = l.optInt("quizCorrectIndex", 0).coerceIn(0, optionCount - 1)
            val rawId = l.optString("id").trim()
            val lessonId = if (rawId.isNotBlank()) "${prefix}${rawId}" else "${prefix}l_$i"

            lessons += LessonEntity(
                id = lessonId,
                cefrLevel = rawLevel,
                unitIndex = l.optInt("unitIndex", 90),
                unitTitleEn = l.optString("unitTitleEn", title).trim().ifBlank { title },
                unitTitleAz = l.optString("unitTitleAz", title).trim().ifBlank { title },
                unitTitleTr = l.optString("unitTitleTr", title).trim().ifBlank { title },
                unitTitleDe = l.optString("unitTitleDe", title).trim().ifBlank { title },
                lessonIndex = l.optInt("lessonIndex", i + 1),
                titleDe = resolvedDe,
                titleEn = resolvedEn,
                titleAz = l.optString("titleAz", resolvedEn).trim().ifBlank { resolvedEn },
                titleTr = l.optString("titleTr", resolvedEn).trim().ifBlank { resolvedEn },
                objectivesEn = objectivesEn,
                objectivesAz = l.optString("objectivesAz", objectivesEn).trim().ifBlank { objectivesEn },
                objectivesTr = l.optString("objectivesTr", objectivesEn).trim().ifBlank { objectivesEn },
                introEn = introEn,
                introAz = l.optString("introAz", introEn).trim().ifBlank { introEn },
                introTr = l.optString("introTr", introEn).trim().ifBlank { introEn },
                grammarTipEn = grammarEn,
                grammarTipAz = l.optString("grammarTipAz", grammarEn).trim().ifBlank { grammarEn },
                grammarTipTr = l.optString("grammarTipTr", grammarEn).trim().ifBlank { grammarEn },
                audioScriptDe = l.optString("audioScriptDe", resolvedDe).trim().ifBlank { resolvedDe },
                speakingPromptDe = l.optString("speakingPromptDe", resolvedDe).trim().ifBlank { resolvedDe },
                vocabIdsCsv = l.optString("vocabIdsCsv", vocab.joinToString(",") { it.id }).trim(),
                quizQuestion = l.optString("quizQuestion", "What is this lesson about?").trim(),
                quizOptionsCsv = optionsCsv,
                quizCorrectIndex = correctIndex,
                fillBlankPromptDe = l.optString("fillBlankPromptDe", "___ ist wichtig.").trim(),
                fillBlankAnswer = l.optString("fillBlankAnswer", "Deutsch").trim(),
                revisionHintEn = revisionEn,
                revisionHintAz = l.optString("revisionHintAz", revisionEn).trim().ifBlank { revisionEn },
                revisionHintTr = l.optString("revisionHintTr", revisionEn).trim().ifBlank { revisionEn },
            )
        }

        require(lessons.isNotEmpty()) { "No valid lessons found in the selected JSON file." }
        ParsedCoursePack(
            title = title,
            cefrLevel = level,
            lessonIdPrefix = prefix,
            lessons = lessons,
            vocab = vocab,
        )
    }
}
