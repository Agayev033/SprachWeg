package com.example

import com.example.core.CefrLevel
import com.example.core.CourseLocalization
import com.example.core.SupportLanguage
import com.example.core.UiLanguage
import com.example.core.pickLocalized
import com.example.core.stringsFor
import com.example.data.ai.DeterministicGermanChecker
import com.example.data.ai.GgufRuntimeStatus
import com.example.data.ai.NativeLlamaBridge
import com.example.data.ai.StandardLocalGgufBridge
import com.example.data.database.FlashcardEntity
import com.example.data.preferences.UserPreferencesRepository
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
}
