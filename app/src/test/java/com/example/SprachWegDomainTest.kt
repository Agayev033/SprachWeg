package com.example

import com.example.core.AiProviderType
import com.example.core.CefrLevel
import com.example.core.CourseLocalization
import com.example.core.SupportLanguage
import com.example.core.UiLanguage
import com.example.core.pickLocalized
import com.example.core.stringsFor
import com.example.data.ai.AiProviderCatalog
import com.example.data.ai.AiTutorScenarios
import com.example.data.ai.DeterministicGermanChecker
import com.example.data.ai.GgufRuntimeStatus
import com.example.data.ai.NativeLlamaBridge
import com.example.data.ai.StandardLocalGgufBridge
import com.example.data.anki.AnkiTextCodec
import com.example.data.database.FlashcardEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.preferences.UserSettings
import com.example.data.seed.SeedLessons
import com.example.domain.pronunciation.PronunciationAnalyzer
import com.example.domain.sm2.ReviewRating
import com.example.domain.sm2.Sm2Scheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SprachWegDomainTest {

    private val sampleCard = FlashcardEntity(
        id = "fc_test",
        vocabId = "v_test",
        cefrLevel = "A1",
        cardType = "de_to_support",
        frontText = "das Haus",
        promptHint = "noun",
        backEn = "house",
        backAz = "ev",
        backTr = "ev",
        article = "das",
    )

    @Test
    fun sm2SchedulesGoodAndEasyIntervalsProgressively() {
        val good1 = Sm2Scheduler.schedule(sampleCard, ReviewRating.GOOD, nowMs = 0L)
        assertEquals(1, good1.intervalDays)
        assertEquals(1, good1.repetitions)

        val good2 = Sm2Scheduler.schedule(
            sampleCard.copy(repetitions = good1.repetitions, intervalDays = good1.intervalDays, easeFactor = good1.easeFactor),
            ReviewRating.GOOD,
            nowMs = 0L
        )
        assertEquals(6, good2.intervalDays)

        val again = Sm2Scheduler.schedule(
            sampleCard.copy(repetitions = 3, intervalDays = 14, easeFactor = 2.5),
            ReviewRating.AGAIN,
            nowMs = 0L
        )
        assertEquals(0, again.repetitions)
        assertEquals(1, again.lapses)
    }

    @Test
    fun pronunciationAnalyzerDetectsUmlautsAndSpecialSounds() {
        val report = PronunciationAnalyzer.evaluate("Die Straße öffnen und üben", "die straße öffnen und üben")
        assertTrue(report.wordRecognitionPercent >= 90)
        assertTrue(report.focusSoundsDetected.any { it.contains("ß") })
        assertTrue(report.focusSoundsDetected.any { it.contains("Ö") })
        assertTrue(report.focusSoundsDetected.any { it.contains("Ü") })
    }

    @Test
    fun deterministicCheckerFlagsUncapitalizedNounsAndMissingPeriod() {
        val result = DeterministicGermanChecker.evaluate("ich gehe ins haus", CefrLevel.A1, SupportLanguage.EN)
        assertTrue(result.score < 88)
        assertTrue(result.feedback.contains("capital"))
        assertTrue(result.feedback.contains("punctuation"))
    }

    @Test
    fun multilingualHelpersReturnDistinctTranslations() {
        assertEquals("Mən evə gedirəm.", pickLocalized(SupportLanguage.AZ, "I go home.", "Mən evə gedirəm.", "Eve gidiyorum."))
        assertEquals("Eve gidiyorum.", pickLocalized(SupportLanguage.TR, "I go home.", "Mən evə gedirəm.", "Eve gidiyorum."))
        assertEquals("Əsas", stringsFor(UiLanguage.AZ).navHome)
        assertEquals("Start", stringsFor(UiLanguage.DE).navHome)
        val en = stringsFor(UiLanguage.EN)
        val az = stringsFor(UiLanguage.AZ)
        val tr = stringsFor(UiLanguage.TR)
        val de = stringsFor(UiLanguage.DE)
        assertNotEquals(en.practiceHubSubtitle, az.practiceHubSubtitle)
        assertNotEquals(en.alphabetTitle, tr.alphabetTitle)
        assertNotEquals(en.lessonQuizTitle, de.lessonQuizTitle)
    }

    @Test
    fun courseLanguageAutoSyncsAndLocalizesQuizzesAndDwUrls() {
        // Stale EN support language auto-syncs to AZ/TR when not explicitly overridden
        assertEquals(
            SupportLanguage.AZ,
            UserPreferencesRepository.resolveSupportLanguage(UiLanguage.AZ, SupportLanguage.EN, isExplicitOverride = false),
        )
        assertEquals(
            SupportLanguage.TR,
            UserPreferencesRepository.resolveSupportLanguage(UiLanguage.TR, SupportLanguage.EN, isExplicitOverride = false),
        )
        // Explicit override is preserved
        assertEquals(
            SupportLanguage.EN,
            UserPreferencesRepository.resolveSupportLanguage(UiLanguage.AZ, SupportLanguage.EN, isExplicitOverride = true),
        )

        val firstLesson = SeedLessons.lessons.first()
        val quizEn = CourseLocalization.lessonQuiz(firstLesson, SupportLanguage.EN)
        val quizAz = CourseLocalization.lessonQuiz(firstLesson, SupportLanguage.AZ)
        val quizTr = CourseLocalization.lessonQuiz(firstLesson, SupportLanguage.TR)
        assertNotEquals(quizEn.question, quizAz.question)
        assertNotEquals(quizEn.question, quizTr.question)
        assertTrue(quizAz.fillBlankPrompt.contains("küçə"))
        assertTrue(quizTr.fillBlankPrompt.contains("cadde"))

        val baseDw = "https://learngerman.dw.com/en/nicos-weg/c-36519789"
        assertTrue(CourseLocalization.dwPortalUrl(baseDw, UiLanguage.TR, SupportLanguage.TR).contains("/tr/"))
        assertTrue(CourseLocalization.dwPortalUrl(baseDw, UiLanguage.DE, SupportLanguage.EN).contains("/de/"))
        assertTrue(CourseLocalization.dwPortalUrl(baseDw, UiLanguage.AZ, SupportLanguage.AZ).contains("/en/"))
    }

    @Test
    fun localGgufBridgeReportsMissingNativeRuntimeHonestlyOnJvm() {
        val bridge = StandardLocalGgufBridge()
        assertEquals(GgufRuntimeStatus.NoModelSelected, bridge.inspectModel("Test", ""))
        assertTrue(bridge.inspectModel("Test", "/does/not/exist/model.gguf") is GgufRuntimeStatus.FileMissing)

        val temp = File.createTempFile("sprachweg_test_", ".gguf")
        try {
            temp.writeBytes(byteArrayOf(0x47, 0x47, 0x55, 0x46))
            assertFalse(NativeLlamaBridge.isAvailable)
            val status = bridge.inspectModel("Tiny GGUF", temp.absolutePath)
            assertTrue(status is GgufRuntimeStatus.DownloadedRuntimeUnavailable)
        } finally {
            temp.delete()
        }
    }

    @Test
    fun aiTutorScenariosHaveDistinctOpeningsAndOfflineReplies() {
        assertEquals(8, AiTutorScenarios.all.size)
        val openings = AiTutorScenarios.all.map { it.openingDe }.toSet()
        assertEquals(8, openings.size)
        val sessionIds = AiTutorScenarios.all.map { it.sessionId }.toSet()
        assertEquals(8, sessionIds.size)

        val cafe = AiTutorScenarios.buildOfflineReply("Ordering Food", "Hallo!", CefrLevel.A1, SupportLanguage.EN)
        val hotel = AiTutorScenarios.buildOfflineReply("Hotel Reservation", "Hallo!", CefrLevel.A1, SupportLanguage.EN)
        val shopping = AiTutorScenarios.buildOfflineReply("Shopping", "Hallo!", CefrLevel.A1, SupportLanguage.EN)
        val uni = AiTutorScenarios.buildOfflineReply("University Conversation", "Hallo!", CefrLevel.A1, SupportLanguage.EN)
        assertNotEquals(cafe.text, hotel.text)
        assertNotEquals(shopping.text, uni.text)
        assertTrue(cafe.providerUsed.contains("Ordering Food"))
        assertTrue(uni.correctionNote.contains("University"))
    }

    @Test
    fun ankiTextCodecImportsTsvCleansHtmlAndExportsRoundTrip() {
        val raw = """
            #separator:tab
            #html:true
            <b>der Bahnhof</b>	train station<br><i>station</i>	Der Bahnhof ist groß.	German::A1
            die Straße	street	Die Straße ist ruhig.	German::A2
            die Straße	street	dup	German::A2
        """.trimIndent()
        val parsed = AnkiTextCodec.parseTextDeck(raw, "A1")
        assertEquals(2, parsed.cards.size)
        assertEquals(1, parsed.skippedCount)
        assertEquals("der Bahnhof", parsed.cards[0].frontText)
        assertEquals("der", parsed.cards[0].article)
        assertEquals("A1", parsed.cards[0].cefrLevel)
        assertFalse(parsed.cards[0].backEn.contains("<"))
        assertEquals("die", parsed.cards[1].article)
        assertEquals("A2", parsed.cards[1].cefrLevel)

        val exported = AnkiTextCodec.exportToAnkiTsv(parsed.cards)
        assertTrue(exported.contains("#separator:tab"))
        assertTrue(exported.contains("der Bahnhof\ttrain station"))
    }

    @Test
    fun aiProviderCatalogNormalizesUrlsModelsAndPerProviderConfig() {
        assertEquals(
            "https://api.groq.com/openai/v1/chat/completions",
            AiProviderCatalog.buildChatCompletionsUrl("https://api.groq.com/openai/v1"),
        )
        assertEquals(
            "https://api.openai.com/v1/chat/completions",
            AiProviderCatalog.buildChatCompletionsUrl("https://api.openai.com/v1/chat/completions"),
        )
        assertEquals(
            "https://api.anthropic.com/v1/messages",
            AiProviderCatalog.buildAnthropicMessagesUrl("https://api.anthropic.com/v1/"),
        )
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent",
            AiProviderCatalog.buildGeminiGenerateUrl("https://generativelanguage.googleapis.com/v1beta/", "models/gemini-2.5-flash"),
        )

        // Built-in Gemini thinking level safety rules
        assertFalse(AiProviderCatalog.usesMinimalThinking("gemini-4-hydrogen"))
        assertFalse(AiProviderCatalog.usesMinimalThinking("gemini-3.8-flash"))
        assertTrue(AiProviderCatalog.usesMinimalThinking("gemini-3.5-flash-lite"))
        assertEquals("gemini-4-hydrogen", AiProviderCatalog.normalizeBuiltinGeminiModel("gemini-1.5-flash"))

        // Per-provider isolation: OpenAI and Anthropic must not overwrite each other
        val settings = UserSettings(
            geminiBuiltinModel = "gemini-3.8-flash",
            providerModels = mapOf(
                AiProviderType.OPENAI.id to "gpt-4.1-mini",
                AiProviderType.ANTHROPIC.id to "claude-3-5-sonnet-latest",
            ),
            providerBaseUrls = mapOf(
                AiProviderType.OPENROUTER.id to "https://openrouter.ai/api/v1/",
            ),
        )
        assertEquals("gemini-3.8-flash", settings.modelFor(AiProviderType.GEMINI_BUILTIN, "gemini-4-hydrogen"))
        assertEquals("gpt-4.1-mini", settings.modelFor(AiProviderType.OPENAI, "gpt-4o-mini"))
        assertEquals("claude-3-5-sonnet-latest", settings.modelFor(AiProviderType.ANTHROPIC, "claude-3-5-haiku-latest"))
        assertEquals("openai/gpt-4o-mini", settings.modelFor(AiProviderType.OPENROUTER, "openai/gpt-4o-mini"))
    }

    @Test
    fun downloadableFlashcardDecksHaveUniqueIdsAndTrilingualMeanings() {
        val packs = com.example.data.seed.SeedFlashcardDecks.allPacks
        assertEquals(6, packs.size)
        val allCards = packs.flatMap { it.cards }
        assertEquals(allCards.size, allCards.map { it.id }.toSet().size)
        assertTrue(allCards.size >= 170)
        assertTrue(allCards.all { it.backEn.isNotBlank() && it.backAz.isNotBlank() && it.backTr.isNotBlank() })
        assertTrue(allCards.all { it.exampleDe.isNotBlank() && it.id.startsWith("deck_") })

        val exported = AnkiTextCodec.exportToAnkiTsv(packs.first().cards)
        assertTrue(exported.contains("#separator:tab"))
        assertTrue(exported.contains("die Adresse"))
    }

    @Test
    fun missingApiKeyHelperHandlesCloudLocalAndCustomEndpoints() {
        assertFalse(AiProviderCatalog.isMissingApiKey(AiProviderType.GEMINI_BUILTIN, "", hasSavedKey = false))
        assertFalse(AiProviderCatalog.isMissingApiKey(AiProviderType.LOCAL_GGUF, "", hasSavedKey = false))
        assertFalse(AiProviderCatalog.isMissingApiKey(AiProviderType.OFFLINE_RULES, "", hasSavedKey = false))

        assertTrue(AiProviderCatalog.isMissingApiKey(AiProviderType.OPENAI, "https://api.openai.com/v1/", hasSavedKey = false))
        assertFalse(AiProviderCatalog.isMissingApiKey(AiProviderType.OPENAI, "https://api.openai.com/v1/", hasSavedKey = true))
        assertTrue(AiProviderCatalog.isMissingApiKey(AiProviderType.GEMINI_BYOK, "https://generativelanguage.googleapis.com/v1beta/", hasSavedKey = false))
        assertTrue(AiProviderCatalog.isMissingApiKey(AiProviderType.ANTHROPIC, "https://api.anthropic.com/v1/", hasSavedKey = false))
        assertTrue(AiProviderCatalog.isMissingApiKey(AiProviderType.OPENROUTER, "https://openrouter.ai/api/v1/", hasSavedKey = false))

        // Local Ollama / LM Studio custom endpoints do not require an API key
        assertFalse(AiProviderCatalog.isMissingApiKey(AiProviderType.CUSTOM_COMPAT, "http://10.0.2.2:11434/v1/", hasSavedKey = false))
        assertFalse(AiProviderCatalog.isMissingApiKey(AiProviderType.CUSTOM_COMPAT, "http://localhost:1234/v1/", hasSavedKey = false))
        // Remote custom OpenAI-compatible hosts (e.g. Groq) do require a key
        assertTrue(AiProviderCatalog.isMissingApiKey(AiProviderType.CUSTOM_COMPAT, "https://api.groq.com/openai/v1/", hasSavedKey = false))
    }

    @Test
    fun expandedCourseCatalogHasUniqueIdsHttpsUrlsAndSafeLocalization() {
        val courses = com.example.data.seed.SeedDwAndMedia.dwResources
        assertTrue(courses.size >= 20)
        assertEquals(courses.size, courses.map { it.id }.toSet().size)
        assertTrue(courses.all { it.officialUrl.startsWith("https://") })
        assertTrue(courses.all { it.descriptionEn.isNotBlank() && it.descriptionAz.isNotBlank() && it.descriptionTr.isNotBlank() })
        assertTrue(courses.any { it.courseKey == "vhs_lernportal" })
        assertTrue(courses.any { it.courseKey == "goethe_institut" })
        assertTrue(courses.any { it.courseKey == "coerll_open" })
        assertTrue(courses.any { it.courseKey == "schubert" })
        assertTrue(courses.any { it.courseKey == "exam_boards" })

        // Non-DW URLs must never be rewritten by DW locale logic
        val vhsUrl = "https://www.vhs-lernportal.de/deutsch"
        val goetheUrl = "https://www.goethe.de/en/spr/ueb.html"
        assertEquals(vhsUrl, CourseLocalization.dwPortalUrl(vhsUrl, UiLanguage.TR, SupportLanguage.TR))
        assertEquals(goetheUrl, CourseLocalization.dwPortalUrl(goetheUrl, UiLanguage.DE, SupportLanguage.EN))

        // Non-DW licenses must not be mislabeled as DW in AZ/TR
        assertFalse(CourseLocalization.dwLocalizedLicense("CC BY 4.0 — Open Access (UT Austin COERLL)", SupportLanguage.TR).contains("DW"))
        assertFalse(CourseLocalization.dwLocalizedLicense("DVV/BAMF Official — Free public portal", SupportLanguage.AZ).contains("DW"))
        assertTrue(CourseLocalization.dwLocalizedLicense("Goethe-Institut Official — Free online access", SupportLanguage.TR).contains("Goethe"))
    }

    @Test
    fun offlineCoursePacksHaveUniqueIdsValidVocabRefsAndTrilingualContent() {
        val packs = com.example.data.seed.SeedOfflineCoursePacks.allPacks
        assertEquals(6, packs.size)
        val allLessons = packs.flatMap { it.lessons }
        assertEquals(24, allLessons.size)
        assertEquals(allLessons.size, allLessons.map { it.id }.toSet().size)

        val catalogIds = com.example.data.seed.SeedDwAndMedia.downloadCatalog.map { it.id }.toSet()
        val baseVocabIds = com.example.data.seed.SeedVocabulary.entries.map { it.id }.toSet()
        packs.forEach { pack ->
            assertTrue("Missing catalog entry for ${pack.id}", pack.id in catalogIds)
            assertTrue(pack.lessons.all { it.id.startsWith(pack.lessonIdPrefix) })
            val validVocabIds = baseVocabIds + pack.vocab.map { it.id }.toSet()
            pack.lessons.forEach { lesson ->
                val refs = lesson.vocabIdsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
                assertTrue("Invalid vocab ref in ${lesson.id}", refs.all { it in validVocabIds })
                val options = lesson.quizOptionsCsv.split("|")
                assertTrue(lesson.quizCorrectIndex in options.indices)
                assertTrue(lesson.titleEn.isNotBlank() && lesson.titleAz.isNotBlank() && lesson.titleTr.isNotBlank())
                assertTrue(lesson.introEn.isNotBlank() && lesson.introAz.isNotBlank() && lesson.introTr.isNotBlank())
                val azQuiz = CourseLocalization.lessonQuiz(lesson, SupportLanguage.AZ)
                val trQuiz = CourseLocalization.lessonQuiz(lesson, SupportLanguage.TR)
                assertNotEquals(lesson.quizQuestion, azQuiz.question)
                assertNotEquals(lesson.quizQuestion, trQuiz.question)
            }
        }
    }

    @Test
    fun openMediaCatalogAndFolderHelperAreValid() {
        val entries = com.example.data.seed.SeedOpenMedia.allEntries
        assertEquals(entries.size, entries.map { it.id }.toSet().size)
        assertTrue(entries.all { it.url.startsWith("https://") })
        assertTrue(entries.all { it.licenseNote.isNotBlank() && it.descriptionEn.isNotBlank() && it.descriptionAz.isNotBlank() && it.descriptionTr.isNotBlank() })
        assertTrue(com.example.data.seed.SeedOpenMedia.directPlayableMedia.all { it.isDirectlyPlayable && it.url.endsWith(".mp3") })
        assertTrue(com.example.data.seed.SeedOpenMedia.communityChannels.size >= 5)

        val catalogIds = com.example.data.seed.SeedDwAndMedia.downloadCatalog.map { it.id }.toSet()
        com.example.data.seed.SeedOpenMedia.directPlayableMedia.forEach { entry ->
            assertTrue("Missing download catalog entry for ${entry.id}", entry.id in catalogIds)
        }

        val helper = com.example.data.downloads.DownloadFolderHelper
        assertEquals(helper.DEFAULT_LABEL, helper.formatFolderLabel("", ""))
        assertEquals("Internal / SprachWeg", helper.formatFolderLabel("content://tree/primary%3ASprachWeg", "Internal / SprachWeg"))
        assertEquals(".mp3", helper.extensionFor("media_pack", "audio/mpeg", "https://example.org/a.mp3"))
        assertEquals(".mp4", helper.extensionFor("media_pack", "video/mp4", "https://example.org/a.mp4"))
        assertEquals(".gguf", helper.extensionFor("gguf_model", "application/octet-stream", "https://example.org/m.gguf"))
    }

    @Test
    fun subtitleFormatHelperMapsExtensionsAndMimeTypes() {
        val helper = com.example.data.downloads.SubtitleFormatHelper
        assertEquals("srt", helper.extensionFromNameOrUrl("https://example.org/lesson.de.srt?dl=1"))
        assertEquals("vtt", helper.extensionFromNameOrUrl("talk.vtt#track=1"))
        assertEquals("ass", helper.extensionFromNameOrUrl("movie.ASS"))
        assertEquals("srt", helper.extensionFromNameOrUrl("unknown.txt"))
        assertTrue(helper.isSupportedSubtitleFile("episode.de.vtt"))
        assertTrue(helper.isSupportedSubtitleFile("film.srt"))
        assertFalse(helper.isSupportedSubtitleFile("video.mp4"))
        assertEquals(androidx.media3.common.MimeTypes.TEXT_VTT, helper.mimeTypeFor("lesson.vtt"))
        assertEquals(androidx.media3.common.MimeTypes.APPLICATION_SUBRIP, helper.mimeTypeFor("lesson.srt"))
        assertEquals(androidx.media3.common.MimeTypes.TEXT_SSA, helper.mimeTypeFor("lesson.ass"))
        assertEquals(androidx.media3.common.MimeTypes.APPLICATION_TTML, helper.mimeTypeFor("lesson.ttml"))
    }
}
