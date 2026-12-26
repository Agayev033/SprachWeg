package com.example.data.seed

import com.example.data.database.DailyActivityEntity
import com.example.data.database.FlashcardEntity
import com.example.data.database.SprachWegDatabase
import com.example.data.database.VocabEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DatabaseSeeder(private val db: SprachWegDatabase) {

    suspend fun seedIfNeeded() = withContext(Dispatchers.IO) {
        db.vocabDao().insertAllIgnore(SeedVocabulary.entries)
        db.lessonDao().insertAllIgnore(SeedLessons.lessons)
        // Always ensure all 6 integrated SprachWeg course tracks (vocab + 24 lessons) are available offline out of the box,
        // preserving any existing completion status or scores via OnConflictStrategy.IGNORE.
        SeedOfflineCoursePacks.allPacks.forEach { pack ->
            db.vocabDao().insertAllIgnore(pack.vocab)
            db.lessonDao().insertAllIgnore(pack.lessons)
        }
        // Refresh shipped lesson text while keeping each learner's progress.
        val saved = db.lessonDao().getAllNow().associateBy { it.id }
        val shipped = SeedLessons.lessons + SeedOfflineCoursePacks.allPacks.flatMap { it.lessons }
        val changed = shipped.distinctBy { it.id }.mapNotNull { seed ->
            val old = saved[seed.id] ?: return@mapNotNull null
            seed.copy(
                isCompleted = old.isCompleted,
                bestScore = old.bestScore,
                lastStep = old.lastStep,
                completedAt = old.completedAt,
            ).takeIf { it != old }
        }
        if (changed.isNotEmpty()) db.lessonDao().updateAll(changed)
        if (db.grammarDao().count() == 0) {
            db.grammarDao().insertAllIgnore(SeedGrammar.topics)
        }
        // Always merge official course links & provenance records with IGNORE so existing installs
        // receive newly added courses (VHS, Goethe, COERLL, etc.) while keeping user bookmarks/progress.
        db.dwDao().insertAllIgnore(SeedDwAndMedia.dwResources)
        if (db.mediaContentDao().count() == 0) {
            db.mediaContentDao().insertAllIgnore(SeedDwAndMedia.listeningReadingItems)
        }
        // Always merge catalog items with IGNORE so existing installs pick up new GGUF models & exam packs
        // without touching any user download status or local paths.
        db.downloadDao().insertAllIgnore(SeedDwAndMedia.downloadCatalog)
        if (db.progressDao().achievementCount() == 0) {
            db.progressDao().insertAchievementsIgnore(SeedDwAndMedia.achievements)
        }
        db.progressDao().insertResearchIgnore(SeedDwAndMedia.researchItems)
        if (db.flashcardDao().count() == 0) {
            val generatedCards = buildFlashcardsFromVocab(SeedVocabulary.entries)
            db.flashcardDao().insertAllIgnore(generatedCards)
        }
        val today = todayIso()
        if (db.progressDao().getActivityForDate(today) == null) {
            db.progressDao().upsertActivity(DailyActivityEntity(dateIso = today))
        }
    }

    companion object {
        fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        fun buildFlashcardsFromVocab(entries: List<VocabEntry>): List<FlashcardEntity> {
            val list = mutableListOf<FlashcardEntity>()
            entries.forEach { v ->
                val displayFront = if (v.article.isNotBlank()) "${v.article} ${v.german}" else v.german
                // Primary DE -> Support card
                list += FlashcardEntity(
                    id = "fc_de_${v.id}",
                    vocabId = v.id,
                    cefrLevel = v.cefrLevel,
                    cardType = "de_to_support",
                    frontText = displayFront,
                    promptHint = v.wordClass,
                    backEn = v.meaningEn,
                    backAz = v.meaningAz,
                    backTr = v.meaningTr,
                    article = v.article,
                    ipa = v.ipa,
                    exampleDe = v.exampleDe,
                    exampleEn = v.exampleEn,
                    exampleAz = v.exampleAz,
                    exampleTr = v.exampleTr,
                )
                // Article recognition card for nouns
                if (v.wordClass == "noun" && v.article.isNotBlank()) {
                    list += FlashcardEntity(
                        id = "fc_art_${v.id}",
                        vocabId = v.id,
                        cefrLevel = v.cefrLevel,
                        cardType = "article",
                        frontText = "___ ${v.german}",
                        promptHint = "der / die / das?",
                        backEn = "${v.article} ${v.german} — ${v.meaningEn}" + if (v.plural.isNotBlank()) " (pl. ${v.plural})" else "",
                        backAz = "${v.article} ${v.german} — ${v.meaningAz}",
                        backTr = "${v.article} ${v.german} — ${v.meaningTr}",
                        article = v.article,
                        ipa = v.ipa,
                        exampleDe = v.exampleDe,
                        exampleEn = v.exampleEn,
                        exampleAz = v.exampleAz,
                        exampleTr = v.exampleTr,
                    )
                }
                // Verb conjugation card for verbs
                if (v.wordClass == "verb" && v.verbForms.isNotBlank()) {
                    list += FlashcardEntity(
                        id = "fc_verb_${v.id}",
                        vocabId = v.id,
                        cefrLevel = v.cefrLevel,
                        cardType = "verb",
                        frontText = v.german,
                        promptHint = "Present • Past • Perfekt",
                        backEn = "${v.verbForms}\n${v.meaningEn}",
                        backAz = "${v.verbForms}\n${v.meaningAz}",
                        backTr = "${v.verbForms}\n${v.meaningTr}",
                        article = "",
                        ipa = v.ipa,
                        exampleDe = v.exampleDe,
                        exampleEn = v.exampleEn,
                        exampleAz = v.exampleAz,
                        exampleTr = v.exampleTr,
                    )
                }
                // Reverse card for core A0-A2 words
                if (v.cefrLevel in listOf("A0", "A1", "A2")) {
                    list += FlashcardEntity(
                        id = "fc_rev_${v.id}",
                        vocabId = v.id,
                        cefrLevel = v.cefrLevel,
                        cardType = "reverse",
                        frontText = v.meaningEn,
                        promptHint = "Write / say in German",
                        backEn = displayFront,
                        backAz = displayFront,
                        backTr = displayFront,
                        article = v.article,
                        ipa = v.ipa,
                        exampleDe = v.exampleDe,
                        exampleEn = v.exampleEn,
                        exampleAz = v.exampleAz,
                        exampleTr = v.exampleTr,
                    )
                }
            }
            return list
        }
    }
}
