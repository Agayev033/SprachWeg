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

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
class SprachWegDomainTest {
    // Interface strings are read from the language files.
    @org.junit.Before
    fun loadTranslations() =
        com.example.core.Translations.init(org.robolectric.RuntimeEnvironment.getApplication())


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

    @Test
    fun subtitleParserParsesSrtVttAndTokenizesGermanWords() {
        val srt = """
            1
            00:00:01,000 --> 00:00:04,500
            <i>Guten Morgen!</i> Die Straße ist groß.

            2
            00:00:05,200 --> 00:00:08,000
            Ich öffne das Fenster.
        """.trimIndent()
        val srtCues = com.example.data.downloads.SubtitleParser.parse(srt)
        assertEquals(2, srtCues.size)
        assertEquals("Guten Morgen! Die Straße ist groß.", srtCues[0].text)
        assertEquals(1000L, srtCues[0].startMs)
        assertEquals(4500L, srtCues[0].endMs)
        assertEquals(srtCues[0], com.example.data.downloads.SubtitleParser.activeCue(srtCues, 2500L))
        assertEquals(null, com.example.data.downloads.SubtitleParser.activeCue(srtCues, 4800L))

        val vtt = """
            WEBVTT

            NOTE Header comment

            00:02.000 --> 00:05.500
            Wir üben Deutsch &amp; Hören.
        """.trimIndent()
        val vttCues = com.example.data.downloads.SubtitleParser.parse(vtt)
        assertEquals(1, vttCues.size)
        assertEquals("Wir üben Deutsch & Hören.", vttCues[0].text)
        assertEquals(2000L, vttCues[0].startMs)

        val words = com.example.data.downloads.SubtitleParser.tokenizeWords("Äpfel, Straße und öffnen!")
        assertEquals(listOf("Äpfel", "Straße", "und", "öffnen"), words)
        assertEquals("straße", com.example.data.downloads.SubtitleParser.normalizeWord("Straße!"))
        assertEquals("01:05", com.example.data.downloads.SubtitleParser.formatTimestamp(65_000L))
        assertEquals("1:02:03", com.example.data.downloads.SubtitleParser.formatTimestamp(3_723_000L))
    }

    @Test
    fun themeModeSupportsPureBlackAmoled() {
        assertEquals(com.example.core.ThemeMode.BLACK, com.example.core.ThemeMode.fromKey("black"))
        assertEquals("Pure Black", com.example.core.ThemeMode.BLACK.displayLabel)
        assertEquals(com.example.core.ThemeMode.SYSTEM, com.example.core.ThemeMode.fromKey("unknown"))
        assertEquals(4, com.example.core.ThemeMode.entries.size)
    }

    @Test
    fun tieredGermanBooksCoverAllCefrLevelsInOrder() {
        val tiers = com.example.data.books.SeedGermanBooks.tiers
        assertEquals(listOf("A0", "A1", "A2", "B1", "B2", "C1", "C2"), tiers.map { it.code })

        val books = com.example.data.books.SeedGermanBooks.allBooks
        assertEquals(books.size, books.map { it.id }.toSet().size)
        assertEquals(books.map { it.tierOrder }.sorted(), books.map { it.tierOrder })

        val grouped = com.example.data.books.SeedGermanBooks.booksByTier()
        grouped.forEach { (tier, list) ->
            assertTrue("Tier ${tier.code} must have at least 2 books", list.size >= 2)
        }
        books.filter { it.downloadUrl.isNotBlank() }.forEach { book ->
            assertTrue("Download URL must be HTTPS for ${book.id}", book.downloadUrl.startsWith("https://"))
        }
    }

    @Test
    fun bookRepositoryStripsBoilerplatePaginatesAndParsesGutendexJson() {
        val raw = """
            Header text
            *** START OF THE PROJECT GUTENBERG EBOOK DIE VERWANDLUNG ***
            Erster Absatz.

            Zweiter Absatz mit Inhalt.
            *** END OF THE PROJECT GUTENBERG EBOOK DIE VERWANDLUNG ***
            Footer license text
        """.trimIndent()
        val stripped = com.example.data.books.BookLibraryRepository.stripGutenbergBoilerplate(raw)
        assertFalse(stripped.contains("Header text"))
        assertFalse(stripped.contains("Footer license"))
        assertTrue(stripped.startsWith("Erster Absatz."))
        assertTrue(stripped.endsWith("Zweiter Absatz mit Inhalt."))

        val longText = (1..20).joinToString("\n\n") { i ->
            "Absatz $i " + List(30) { "Wort" }.joinToString(" ")
        }
        val pages = com.example.data.books.BookLibraryRepository.paginateParagraphs(longText, maxWordsPerPage = 100)
        assertTrue("Expected multiple pages", pages.size >= 5)
    }

    @Test
    fun gutenbergOpdsParserAndCefrEstimatorWorkCorrectly() {
        val sampleOpds = """
            <?xml version="1.0" encoding="utf-8"?>
            <feed xmlns="http://www.w3.org/2005/Atom">
              <entry>
                <id>https://www.gutenberg.org/ebooks/authors/search.opds/?query=kafka</id>
                <title>Authors</title>
                <content type="text">2 author names match your search.</content>
              </entry>
              <entry>
                <id>https://www.gutenberg.org/ebooks/22367.opds</id>
                <title>Die Verwandlung (German)</title>
                <content type="text">Franz Kafka</content>
              </entry>
              <entry>
                <id>https://www.gutenberg.org/ebooks/6343.opds</id>
                <title>Kritik der reinen Vernunft (German)</title>
                <content type="text">Immanuel Kant</content>
              </entry>
              <entry>
                <id>https://www.gutenberg.org/ebooks/20051.opds</id>
                <title>Märchen der Gebrüder Grimm 2 (German)</title>
                <content type="text">Jacob Grimm &amp; Wilhelm Grimm</content>
              </entry>
            </feed>
        """.trimIndent()

        val parsed = com.example.data.books.BookLibraryRepository.parseGutenbergOpdsXml(sampleOpds)
        assertEquals(3, parsed.size)
        assertEquals("Die Verwandlung", parsed[0].title)
        assertEquals("B2", parsed[0].cefrLevel)
        assertEquals("curated", parsed[0].levelSource)
        assertEquals("https://www.gutenberg.org/cache/epub/22367/pg22367.cover.medium.jpg", parsed[0].coverUrl)
        assertEquals("C2", parsed[1].cefrLevel)
        assertEquals("A2", parsed[2].cefrLevel)
        assertEquals("Jacob Grimm & Wilhelm Grimm", parsed[2].author)

        val simpleGerman = """
            Hallo! Ich bin Sara. Es ist warm. Die Sonne ist da. Ich trinke Tee. Das Brot ist gut.
            Mein Haus ist klein. Die Katze schläft. Ich gehe nach Hause. Gute Nacht!
            Hallo! Ich bin Tom. Es ist kalt. Der Kaffee ist warm. Das Wasser ist gut.
        """.trimIndent()
        val denseGerman = """
            Demzufolge erschöpft sich die transzendentale Untersuchung keineswegs im bloßen Widerlegen
            tradierter Voraussetzungen, sondern zielt ungeachtet ihrer methodischen Strenge darauf ab,
            die Bedingungen der Möglichkeit jeder vernünftigen Erkenntnis in umfassender Allgemeingültigkeit
            sowie systematischer Widerspruchsfreiheit freizulegen, wenngleich eine abschließende Beurteilung
            angesichts der komplexen Begriffsbestimmungen einer fortlaufenden Überprüfung bedarf.
        """.trimIndent()
        val easyEst = com.example.data.books.GermanCefrEstimator.estimateFromText(simpleGerman)
        val hardEst = com.example.data.books.GermanCefrEstimator.estimateFromText(denseGerman)
        assertTrue("Simple German should be A0-A2, got ${easyEst.level}", easyEst.level in listOf("A0", "A1", "A2"))
        assertTrue("Dense German should be C1-C2, got ${hardEst.level}", hardEst.level in listOf("C1", "C2"))
    }

    @Test
    fun localBookParserHandlesHtmlAndEpubZip() {
        val html = "<html><head><style>body{color:red}</style></head><body><h1>Kapitel 1</h1><p>Gr&uuml;&szlig;e aus &Ouml;sterreich &amp; der Schweiz!</p></body></html>"
        val plain = com.example.data.books.LocalBookParser.stripHtmlToPlainText(html)
        assertTrue(plain.contains("Kapitel 1"))
        assertTrue(plain.contains("Grüße aus Österreich & der Schweiz!"))
        assertFalse(plain.contains("color:red"))

        val baos = java.io.ByteArrayOutputStream()
        java.util.zip.ZipOutputStream(baos).use { zos ->
            fun put(name: String, content: String) {
                zos.putNextEntry(java.util.zip.ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            put("META-INF/container.xml", """<container><rootfiles><rootfile full-path="OEBPS/content.opf"/></rootfiles></container>""")
            put(
                "OEBPS/content.opf",
                """<package><metadata><dc:title>Mein Testbuch</dc:title><dc:creator>Max Mustermann</dc:creator></metadata><manifest><item id="c1" href="ch1.xhtml" media-type="application/xhtml+xml"/><item id="c2" href="ch2.xhtml" media-type="application/xhtml+xml"/></manifest><spine><itemref idref="c2"/><itemref idref="c1"/></spine></package>""",
            )
            put("OEBPS/ch1.xhtml", "<html><body><p>Zweites Kapitel mit gen&uuml;gend Text f&uuml;r den Test.</p></body></html>")
            put("OEBPS/ch2.xhtml", "<html><body><p>Erstes Kapitel nach Spine-Reihenfolge mit genug Text.</p></body></html>")
        }

        val parsed = com.example.data.books.LocalBookParser.parseEpub(java.io.ByteArrayInputStream(baos.toByteArray())).getOrThrow()
        assertEquals("Mein Testbuch", parsed.title)
        assertEquals("Max Mustermann", parsed.author)
        assertTrue("Spine order should put ch2 before ch1", parsed.text.indexOf("Erstes Kapitel") < parsed.text.indexOf("Zweites Kapitel"))
        assertTrue(parsed.text.contains("genügend Text"))
    }

    @Test
    fun listeningSpeakingTestBankCoversAllCefrLevelsWithValidOptions() {
        val levels = com.example.data.exams.ListeningSpeakingTestBank.allLevels
        assertEquals(listOf("A0", "A1", "A2", "B1", "B2", "C1", "C2"), levels)
        levels.forEach { lvl ->
            val pack = com.example.data.exams.ListeningSpeakingTestBank.forLevel(lvl)
            assertEquals("Expected 3 listening tasks for $lvl", 3, pack.listening.size)
            assertEquals("Expected 3 speaking tasks for $lvl", 3, pack.speaking.size)
            pack.listening.forEach { item ->
                assertTrue(item.correctIndex in item.options.indices)
                assertTrue(item.audioDe.isNotBlank())
                assertTrue(item.dictationKeyword.isNotBlank())
            }
            pack.speaking.forEach { item ->
                assertTrue(item.targetDe.isNotBlank())
                assertTrue(item.focusTip.isNotBlank())
            }
        }
    }

    @Test
    fun readerStateStoreTocSearchAndWpmWorkCorrectly() {
        val pages = listOf(
            listOf("Kapitel 1", "Am Morgen scheint die Sonne über Berlin."),
            listOf("Ein ruhiger Tag beginnt im Park."),
            listOf("Kapitel 2", "Die Katze springt auf das Sofa."),
        )
        val toc = com.example.data.books.ReaderStateStore.extractTableOfContents(pages)
        assertEquals(2, toc.size)
        assertEquals("Kapitel 1", toc[0].title)
        assertEquals(0, toc[0].pageIndex)
        assertEquals("Kapitel 2", toc[1].title)
        assertEquals(2, toc[1].pageIndex)

        val hits = com.example.data.books.ReaderStateStore.searchInsidePages(pages, "katze")
        assertEquals(1, hits.size)
        assertEquals(2, hits[0].first)
        assertTrue(hits[0].second.contains("Katze"))

        val stats = com.example.data.books.BookReadingStats(
            status = com.example.data.books.ReadingListStatus.READING,
            pagesRead = 3,
            totalPages = 10,
            readingSeconds = 60,
            wordsReadEstimate = 180,
        )
        assertEquals(180, stats.wpm)
        assertEquals(0, com.example.data.books.BookReadingStats(readingSeconds = 5, wordsReadEstimate = 20).wpm)
    }

    @Test
    fun chapterQuizBuilderProducesValidQuestions() {
        val sampleVocab = listOf(
            com.example.data.database.VocabEntry(id = "v1", german = "Haus", article = "das", wordClass = "noun", ipa = "", cefrLevel = "A1", category = "home", meaningEn = "house", meaningAz = "ev", meaningTr = "ev", exampleDe = "", exampleEn = "", exampleAz = "", exampleTr = ""),
            com.example.data.database.VocabEntry(id = "v2", german = "Buch", article = "das", wordClass = "noun", ipa = "", cefrLevel = "A1", category = "home", meaningEn = "book", meaningAz = "kitab", meaningTr = "kitap", exampleDe = "", exampleEn = "", exampleAz = "", exampleTr = ""),
            com.example.data.database.VocabEntry(id = "v3", german = "Tisch", article = "der", wordClass = "noun", ipa = "", cefrLevel = "A1", category = "home", meaningEn = "table", meaningAz = "masa", meaningTr = "masa", exampleDe = "", exampleEn = "", exampleAz = "", exampleTr = ""),
            com.example.data.database.VocabEntry(id = "v4", german = "Stuhl", article = "der", wordClass = "noun", ipa = "", cefrLevel = "A1", category = "home", meaningEn = "chair", meaningAz = "stul", meaningTr = "sandalye", exampleDe = "", exampleEn = "", exampleAz = "", exampleTr = ""),
        ).associateBy { it.german.lowercase() }
        val qs = com.example.ui.screens.buildChapterCheckQuestions(
            listOf("Das Buch liegt auf dem Tisch im Haus."),
            sampleVocab,
            SupportLanguage.EN,
        )
        assertTrue(qs.isNotEmpty())
        qs.forEach { q ->
            assertEquals(4, q.options.size)
            assertTrue(q.correctIndex in q.options.indices)
        }
    }

    @Test
    fun gamificationRankAndExamReadinessWorkCorrectly() {
        val store = com.example.data.extras.LearnerGamificationStore
        val r0 = store.rankForXp(0)
        assertEquals("Anfänger", r0.title)
        assertEquals(1, r0.levelNumber)
        assertEquals(0, r0.currentLevelXp)

        val r500 = store.rankForXp(500)
        assertEquals("Lerner", r500.title)
        assertEquals(3, r500.levelNumber)

        val r1250 = store.rankForXp(1250)
        assertEquals("Entdecker", r1250.title)
        assertEquals(6, r1250.levelNumber)

        val r3500 = store.rankForXp(3500)
        assertEquals("Sprachmeister", r3500.title)
        assertEquals(15, r3500.levelNumber)

        val a1Full = store.computeExamReadinessPercent(
            targetLevelCode = "A1",
            completedLessons = 10,
            totalLessons = 10,
            masteredCards = 50,
            totalCards = 50,
            avgExamPct = 100,
            writingCount = 5,
        )
        val c2Full = store.computeExamReadinessPercent(
            targetLevelCode = "C2",
            completedLessons = 10,
            totalLessons = 10,
            masteredCards = 50,
            totalCards = 50,
            avgExamPct = 100,
            writingCount = 5,
        )
        assertEquals(100, a1Full)
        assertEquals(76, c2Full)
        assertEquals(
            0,
            store.computeExamReadinessPercent("B1", 0, 10, 0, 50, 0, 0),
        )
    }

    @Test
    fun polyglotExtrasDiffForecastAndWordStateWorkCorrectly() {
        val poly = com.example.data.extras.PolyglotExtrasStore
        assertEquals("straße", poly.normalizeToken("Straße!"))
        assertEquals(com.example.data.extras.LingqWordState.LEARNING, com.example.data.extras.LingqWordState.NEW.next())
        assertEquals(com.example.data.extras.LingqWordState.KNOWN, com.example.data.extras.LingqWordState.LEARNING.next())
        assertEquals(com.example.data.extras.LingqWordState.NEW, com.example.data.extras.LingqWordState.KNOWN.next())

        val diff = poly.buildInlineWordDiff("Ich gehe zu Haus", "Ich gehe nach Hause")
        assertTrue(diff.any { it.kind == com.example.data.extras.DiffTokenKind.MATCH && it.text == "Ich" })
        assertTrue(diff.any { it.kind == com.example.data.extras.DiffTokenKind.REMOVE && it.text == "zu" })
        assertTrue(diff.any { it.kind == com.example.data.extras.DiffTokenKind.ADD && it.text == "nach" })

        val now = 1_000_000_000L
        val day = 86_400_000L
        val buckets = poly.computeForecastBuckets(
            listOf(now - 5000L, now + 1000L, now + day * 3 + 1000L, now + day * 3 + 2000L, now + day * 40),
            nowMs = now,
            days = 10,
        )
        assertEquals(10, buckets.size)
        assertEquals(2, buckets[0])
        assertEquals(2, buckets[3])
    }

    @Test
    fun kompositaEngineSplitsLongGermanNounsAndInfersGender() {
        val engine = com.example.data.extras.GermanKompositaEngine
        val insurance = engine.split("Krankenversicherungsgesellschaft")
        assertEquals("die", insurance.detectedArticle)
        assertTrue(insurance.segments.any { it.part.contains("Versicherung", ignoreCase = true) })
        assertTrue(insurance.segments.any { it.part.contains("Gesellschaft", ignoreCase = true) })
        assertTrue(insurance.segments.any { it.part == "-s-" })

        val license = engine.split("der Führerschein")
        assertEquals("der", license.detectedArticle)
        assertEquals("Führerschein", license.original)

        val empty = engine.split("   ")
        assertTrue(empty.segments.isEmpty())
    }

    @Test
    fun genderAdvisorPredictsArticlesFromSuffixesAndCompounds() {
        val advisor = com.example.data.extras.GermanGenderAdvisor
        assertEquals("die", advisor.inspect("Freiheit")?.article)
        assertEquals("das", advisor.inspect("Mädchen")?.article)
        assertEquals("der", advisor.inspect("Tourismus")?.article)
        assertEquals("das", advisor.inspect("Krankenhaus")?.article)
        assertEquals(null, advisor.inspect("ab"))
        assertEquals(null, advisor.inspect("guten tag"))
    }

    @Test
    fun courseCurriculumEngineOrganizesTracksDialoguesAndExercises() {
        val engine = com.example.data.seed.CourseCurriculumEngine
        val allCombined = com.example.data.seed.SeedLessons.lessons +
            com.example.data.seed.SeedOfflineCoursePacks.allPacks.flatMap { it.lessons }

        assertEquals(38, allCombined.size)
        val storyLesson = com.example.data.seed.SeedOfflineCoursePacks.allPacks.first().lessons.first()
        val track = engine.trackForUnit(storyLesson.unitIndex, storyLesson)
        assertEquals("story", track.categoryTag)
        assertEquals("course_pack_everyday_story", track.packId)

        val turns = engine.extractDialogueTurns(storyLesson)
        assertTrue(turns.size >= 2)
        assertEquals("Lina", turns.first().speaker)

        val puzzle = engine.buildWordOrderExercise(storyLesson, SupportLanguage.EN)
        assertTrue(puzzle != null)
        assertEquals(puzzle!!.correctTokens.sorted(), puzzle.shuffledTokens.sorted())

        val next = engine.nextLessonAfter(storyLesson, allCombined)
        assertEquals("cp_story_2", next?.id)

        val allVocab = com.example.data.seed.SeedVocabulary.entries +
            com.example.data.seed.SeedOfflineCoursePacks.allPacks.flatMap { it.vocab }
        val lessonVocab = allVocab.filter { it.id in storyLesson.vocabIdsCsv.split(",") }
        val checks = engine.buildArticleChecks(lessonVocab, SupportLanguage.EN)
        assertTrue(checks.isNotEmpty())
        assertTrue(checks.all { it.correctArticle in listOf("der", "die", "das") })
    }
}



