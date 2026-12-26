package com.example.data.seed

import com.example.core.SupportLanguage
import com.example.core.pickLocalized
import com.example.data.database.LessonEntity
import com.example.data.database.VocabEntry

/**
 * Pure curriculum enrichment engine built on top of Room LessonEntity + VocabEntry
 * without altering the Room database schema (stays at v1 cleanly).
 */
object CourseCurriculumEngine {

    data class DialogueTurn(
        val speaker: String,
        val isPrimarySpeaker: Boolean,
        val textDe: String,
    )

    data class WordOrderExercise(
        val promptLabel: String,
        val targetSentence: String,
        val correctTokens: List<String>,
        val shuffledTokens: List<String>,
    )

    data class ArticleCheckItem(
        val vocabId: String,
        val noun: String,
        val correctArticle: String,
        val hint: String,
    )

    data class CourseTrackInfo(
        val unitIndex: Int,
        val packId: String?,
        val titleDe: String,
        val titleEn: String,
        val titleAz: String,
        val titleTr: String,
        val subtitleEn: String,
        val subtitleAz: String,
        val subtitleTr: String,
        val cefrBadge: String,
        val categoryTag: String, // "core" | "story" | "integration" | "work" | "grammar" | "dach" | "academic" | "custom"
    )

    fun trackForUnit(unitIndex: Int, sampleLesson: LessonEntity? = null): CourseTrackInfo = when (unitIndex) {
        0 -> CourseTrackInfo(
            unitIndex = 0, packId = "pack_a0_a2_core",
            titleDe = "Grundlagen", titleEn = "A0: Foundations", titleAz = "A0: Əsaslar", titleTr = "A0: Temeller",
            subtitleEn = "Alphabet, umlauts, polite greetings, numbers & classroom nouns",
            subtitleAz = "Əlifba, umlautlar, salamlaşma, rəqəmlər və sinif sözləri",
            subtitleTr = "Alfabe, umlautlar, selamlaşma, sayılar ve sınıf kelimeleri",
            cefrBadge = "A0", categoryTag = "core",
        )
        1 -> CourseTrackInfo(
            unitIndex = 1, packId = "pack_a0_a2_core",
            titleDe = "Erste Schritte", titleEn = "A1: Daily Essentials", titleAz = "A1: Gündəlik əsaslar", titleTr = "A1: Günlük Temeller",
            subtitleEn = "Articles, family, present verbs, shopping Accusative & modals",
            subtitleAz = "Artikllar, ailə, indiki zaman, alış-veriş və modal feillər",
            subtitleTr = "Artikeller, aile, şimdiki zaman, alışveriş ve modal fiiller",
            cefrBadge = "A1", categoryTag = "core",
        )
        2 -> CourseTrackInfo(
            unitIndex = 2, packId = "pack_a0_a2_core",
            titleDe = "Unterwegs im Alltag", titleEn = "A2: Everyday Communication", titleAz = "A2: Gündəlik ünsiyyət", titleTr = "A2: Günlük İletişim",
            subtitleEn = "Travel & transit, doctor appointments, separable verbs & Perfekt",
            subtitleAz = "Səyahət, həkim qəbulu, ayrılan feillər və Perfekt",
            subtitleTr = "Seyahat, doktor randevusu, ayrılabilen fiiller ve Perfekt",
            cefrBadge = "A2", categoryTag = "core",
        )
        3 -> CourseTrackInfo(
            unitIndex = 3, packId = "pack_b1_c2_core",
            titleDe = "Selbstständig sprechen", titleEn = "B1: Independent German", titleAz = "B1: Müstəqil alman dili", titleTr = "B1: Bağımsız Almanca",
            subtitleEn = "Nuanced opinions, subordinate clauses & career discussions",
            subtitleAz = "Əsaslandırılmış fikir, budaq cümlələr və karyera",
            subtitleTr = "Gerekçeli görüş, yan cümleler ve kariyer sohbetleri",
            cefrBadge = "B1", categoryTag = "core",
        )
        4 -> CourseTrackInfo(
            unitIndex = 4, packId = "pack_b1_c2_core",
            titleDe = "Diskurs & Wissenschaft", titleEn = "B2: Professional Discourse", titleAz = "B2: Peşəkar ünsiyyət", titleTr = "B2: Profesyonel Anlatım",
            subtitleEn = "Structured arguments, formal collocations & passive voice",
            subtitleAz = "Arqumentasiya, akademik ifadələr və məchul növ",
            subtitleTr = "Tartışma, akademik kalıplar ve edilgen çatı",
            cefrBadge = "B2", categoryTag = "core",
        )
        5 -> CourseTrackInfo(
            unitIndex = 5, packId = "pack_b1_c2_core",
            titleDe = "Präzise Kommunikation", titleEn = "C1: Research & Nuance", titleAz = "C1: Akademik dəqiqlik", titleTr = "C1: İncelikli Anlatım",
            subtitleEn = "Formal Genitiv prepositions, research prose & Konjunktiv I",
            subtitleAz = "Genitiv sözönülər, elmi üslub və Konjunktiv I",
            subtitleTr = "Genitiv edatları, araştırma dili ve Konjunktiv I",
            cefrBadge = "C1", categoryTag = "core",
        )
        6 -> CourseTrackInfo(
            unitIndex = 6, packId = "pack_b1_c2_core",
            titleDe = "Stilistische Meisterschaft", titleEn = "C2: Stylistic Mastery", titleAz = "C2: Üslubi ustalıq", titleTr = "C2: Üslup Ustalığı",
            subtitleEn = "Precision diction, rhetorical nuance & elevated connectors",
            subtitleAz = "Dəqiq leksika, ritorik incəliklər və yüksək üslub",
            subtitleTr = "Keskin söz seçimi, retorik incelik ve ileri bağlaçlar",
            cefrBadge = "C2", categoryTag = "core",
        )
        10 -> CourseTrackInfo(
            unitIndex = 10, packId = "course_pack_everyday_story",
            titleDe = "Alltag in Deutschland", titleEn = "Story: Everyday Germany", titleAz = "Hekayə: Almaniyada həyat", titleTr = "Hikâye: Almanya'da Yaşam",
            subtitleEn = "Follow Lina from Leipzig station to a shared flat, clinic & first office job",
            subtitleAz = "Linanın Leypsiq vağzalından ilk işə qədər 4 bölümlük hekayəsi",
            subtitleTr = "Lina'nın Leipzig istasyonundan ilk işine uzanan 4 bölümlük hikâyesi",
            cefrBadge = "A1–B1", categoryTag = "story",
        )
        11 -> CourseTrackInfo(
            unitIndex = 11, packId = "course_pack_integration_dtz",
            titleDe = "Alltag & Integration", titleEn = "Track: Integration & Civic Life", titleAz = "İnteqrasiya və gündəlik həyat", titleTr = "Uyum ve Günlük Yaşam",
            subtitleEn = "Bürgeramt registration, rental leases, school clubs & official deadlines",
            subtitleAz = "Bürgeramt qeydiyyatı, kirayə müqaviləsi, məktəb və rəsmi məktublar",
            subtitleTr = "Bürgeramt kaydı, kira sözleşmesi, okul dernekleri ve resmi mektuplar",
            cefrBadge = "A2–B1", categoryTag = "integration",
        )
        12 -> CourseTrackInfo(
            unitIndex = 12, packId = "course_pack_beruf_b2",
            titleDe = "Deutsch im Beruf", titleEn = "Track: B2 Workplace", titleAz = "B2 İş alman dili", titleTr = "B2 İş Almancası",
            subtitleEn = "Cover letters, interviews, meetings & diplomatic workplace emails",
            subtitleAz = "CV və müraciət məktubu, müsahibə, iclaslar və iş e-poçtları",
            subtitleTr = "Ön yazı ve CV, iş görüşmesi, toplantılar ve iş e-postaları",
            cefrBadge = "B2", categoryTag = "work",
        )
        13 -> CourseTrackInfo(
            unitIndex = 13, packId = "course_pack_grammar_intensive",
            titleDe = "Grammatik Intensiv", titleEn = "Track: Grammar Drills", titleAz = "Qrammatika məşqləri", titleTr = "Dilbilgisi Alıştırmaları",
            subtitleEn = "Two-way prepositions, Perfekt vs. Präteritum, connectors & Passive",
            subtitleAz = "İkitərəfli sözönülər, keçmiş zamanlar, bağlayıcılar və məchul növ",
            subtitleTr = "Çift yönlü edatlar, geçmiş zamanlar, bağlaçlar ve edilgen çatı",
            cefrBadge = "A1–B2", categoryTag = "grammar",
        )
        14 -> CourseTrackInfo(
            unitIndex = 14, packId = "course_pack_dach_regional",
            titleDe = "D-A-CH Deutsch", titleEn = "Track: D-A-CH Regional", titleAz = "D-A-CH regional alman dili", titleTr = "D-A-CH Bölgesel Almanca",
            subtitleEn = "Explore standard Austrian, Swiss & German vocabulary and etiquette",
            subtitleAz = "Avstriya, İsveçrə və Almaniya standart sözləri və etiketi",
            subtitleTr = "Avusturya, İsviçre ve Almanya standart kelimeleri ve görgüsü",
            cefrBadge = "A2–B2", categoryTag = "dach",
        )
        15 -> CourseTrackInfo(
            unitIndex = 15, packId = "course_pack_university_c1",
            titleDe = "Studium & Wissenschaft", titleEn = "Track: University C1", titleAz = "Universitet və akademik alman dili", titleTr = "Üniversite ve Akademik Almanca",
            subtitleEn = "Chart descriptions, balanced essays, Genitive style & lecture notes",
            subtitleAz = "Qrafik təsviri, akademik esse, Genitiv üslubu və mühazirə qeydləri",
            subtitleTr = "Grafik anlatımı, akademik tartışma, Genitiv üslubu ve ders notları",
            cefrBadge = "B2–C1", categoryTag = "academic",
        )
        else -> CourseTrackInfo(
            unitIndex = unitIndex,
            packId = null,
            titleDe = sampleLesson?.unitTitleDe?.ifBlank { "Kursmodul" } ?: "Kursmodul",
            titleEn = sampleLesson?.unitTitleEn?.ifBlank { "Custom Track" } ?: "Custom Track",
            titleAz = sampleLesson?.unitTitleAz?.ifBlank { "Əlavə kurs" } ?: "Əlavə kurs",
            titleTr = sampleLesson?.unitTitleTr?.ifBlank { "Ek Kurs" } ?: "Ek Kurs",
            subtitleEn = "Imported offline track lessons",
            subtitleAz = "Əlavə edilmiş oflayn kurs dərsləri",
            subtitleTr = "Eklenmiş çevrimdışı kurs dersleri",
            cefrBadge = sampleLesson?.cefrLevel ?: "A1",
            categoryTag = "custom",
        )
    }

    /**
     * Breaks `audioScriptDe` into natural conversational turns so Listening feels like a real dialogue studio.
     */
    fun extractDialogueTurns(lesson: LessonEntity): List<DialogueTurn> {
        val raw = lesson.audioScriptDe.trim()
        if (raw.isBlank()) return emptyList()
        val sentences = raw
            .split(Regex("(?<=[.!?])\\s+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
        if (sentences.isEmpty()) return emptyList()
        return sentences.mapIndexed { idx, line ->
            val primary = idx % 2 == 0
            val speaker = when {
                lesson.id.startsWith("cp_story_") && primary -> "Lina"
                lesson.id.startsWith("cp_story_") && !primary -> "Partner"
                lesson.id.startsWith("cp_beruf_") && primary -> "Bewerber/in"
                lesson.id.startsWith("cp_beruf_") && !primary -> "Team"
                primary -> "Sprecher A"
                else -> "Sprecher B"
            }
            DialogueTurn(speaker = speaker, isPrimarySpeaker = primary, textDe = line)
        }
    }

    /**
     * Generates a deterministic, engaging sentence word-order puzzle from the lesson's speaking or audio script.
     */
    fun buildWordOrderExercise(lesson: LessonEntity, support: SupportLanguage): WordOrderExercise? {
        val candidate = lesson.speakingPromptDe.trim()
            .ifBlank { extractDialogueTurns(lesson).firstOrNull()?.textDe.orEmpty() }
            .trim()
        val tokens = candidate
            .split(Regex("\\s+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
        if (tokens.size < 3 || tokens.size > 11) return null

        // Deterministic shuffle seeded by lesson id so UI & unit tests remain consistent.
        val shuffled = tokens.toMutableList()
        if (shuffled.size > 1) {
            val seed = lesson.id.hashCode()
            val rng = java.util.Random(seed.toLong())
            shuffled.shuffle(rng)
            if (shuffled == tokens) {
                shuffled.add(shuffled.removeAt(0))
            }
        }
        return WordOrderExercise(
            promptLabel = pickLocalized(
                support,
                "Arrange the German words in natural order:",
                "Alman sözlərini düzgün sıraya düzün:",
                "Almanca kelimeleri doğru sıraya dizin:",
            ),
            targetSentence = candidate,
            correctTokens = tokens,
            shuffledTokens = shuffled,
        )
    }

    /**
     * Extracts up to 3 noun-article mini checks from the lesson's linked vocabulary.
     */
    fun buildArticleChecks(lessonVocab: List<VocabEntry>, support: SupportLanguage): List<ArticleCheckItem> {
        return lessonVocab
            .filter { it.article.lowercase() in listOf("der", "die", "das") && it.german.isNotBlank() }
            .take(3)
            .map { v ->
                ArticleCheckItem(
                    vocabId = v.id,
                    noun = v.german,
                    correctArticle = v.article.lowercase(),
                    hint = pickLocalized(support, v.meaningEn, v.meaningAz, v.meaningTr),
                )
            }
    }

    fun nextLessonAfter(currentLesson: LessonEntity, allLessons: List<LessonEntity>): LessonEntity? {
        val sorted = allLessons.sortedWith(compareBy({ it.unitIndex }, { it.lessonIndex }, { it.id }))
        val sameUnitNext = sorted.firstOrNull {
            it.unitIndex == currentLesson.unitIndex && it.lessonIndex > currentLesson.lessonIndex
        }
        if (sameUnitNext != null) return sameUnitNext
        val currentIdx = sorted.indexOfFirst { it.id == currentLesson.id }
        if (currentIdx >= 0 && currentIdx + 1 < sorted.size) {
            return sorted[currentIdx + 1]
        }
        return sorted.firstOrNull { !it.isCompleted && it.id != currentLesson.id }
    }

    fun firstUncompletedInUnit(unitIndex: Int, lessons: List<LessonEntity>): LessonEntity? {
        val unitLessons = lessons
            .filter { it.unitIndex == unitIndex }
            .sortedWith(compareBy({ it.lessonIndex }, { it.id }))
        return unitLessons.firstOrNull { !it.isCompleted } ?: unitLessons.firstOrNull()
    }
}
