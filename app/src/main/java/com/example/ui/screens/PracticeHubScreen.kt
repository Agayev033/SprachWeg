package com.example.ui.screens

import com.example.core.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AltRoute
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardAlt
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.PsychologyAlt
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShortText
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppStrings
import com.example.core.SupportLanguage
import com.example.core.pickLocalized

private data class HubToolEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val testTag: String,
    val onClick: () -> Unit,
)

private val hubCategories = listOf("Today", "Speak & Listen", "Grammar", "Read & Words", "Exams & Games", "Tools")

@Composable
fun PracticeHubScreen(
    dueCardsCount: Int,
    downloadedMediaCount: Int = 0,
    supportLanguage: SupportLanguage = SupportLanguage.EN,
    onOpenVideoCatalog: () -> Unit = {},
    onOpenDrills: () -> Unit = {},
    onOpenReader: () -> Unit = {},
    onOpenCheatSheet: () -> Unit = {},
    onOpenFlashcards: () -> Unit,
    onOpenPronunciation: () -> Unit,
    onOpenAiTutor: () -> Unit,
    onOpenWriting: () -> Unit,
    onOpenExams: () -> Unit,
    onOpenListeningSpeakingTest: () -> Unit = {},
    onOpenNewsReader: () -> Unit = {},
    onOpenCertificateExam: () -> Unit = {},
    onOpenDictationTrainer: () -> Unit = {},
    onOpenConjugationTrainer: () -> Unit = {},
    onOpenPlacementTest: () -> Unit = {},
    onOpenArticleGame: () -> Unit = {},
    onOpenSentenceBuilder: () -> Unit = {},
    onOpenNumbersTrainer: () -> Unit = {},
    onOpenBranchingStory: () -> Unit = {},
    onOpenAudiobooks: () -> Unit = {},
    onOpenPhrasebook: () -> Unit = {},
    onOpenCustomDecks: () -> Unit = {},
    onOpenMistakeNotebook: () -> Unit = {},
    onOpenDailyQuestsPath: () -> Unit = {},
    onOpenMatchMadness: () -> Unit = {},
    onOpenAudioOnlyListen: () -> Unit = {},
    onOpenNativeReview: () -> Unit = {},
    onOpenCultureTips: () -> Unit = {},
    onOpenStudyPlan: () -> Unit = {},
    onOpenTopicSprints: () -> Unit = {},
    onOpenMinimalPairs: () -> Unit = {},
    onOpenClozeCards: () -> Unit = {},
    onOpenWeakWordsCram: () -> Unit = {},
    onOpenLingqReader: () -> Unit = {},
    onOpenParallelReader: () -> Unit = {},
    onOpenCommuteAudio: () -> Unit = {},
    onOpenFrequencyCloze: () -> Unit = {},
    onOpenStreetGerman: () -> Unit = {},
    onOpenLiteralBreakdown: () -> Unit = {},
    onOpenPictureImmersion: () -> Unit = {},
    onOpenCorrectionJournal: () -> Unit = {},
    onOpenStudyAnalytics: () -> Unit = {},
    onOpenRootFamilies: () -> Unit = {},
    onOpenDialectTrainer: () -> Unit = {},
    onOpenUmlautTyping: () -> Unit = {},
    onOpenLetterBuilder: () -> Unit = {},
    onOpenWechselpraepositionen: () -> Unit = {},
    onOpenAdjectiveEndings: () -> Unit = {},
    onOpenCitizenshipTest: () -> Unit = {},
    onOpenGlobalSearch: () -> Unit = {},
    onOpenPomodoroTimer: () -> Unit = {},
    onOpenKompositaSplitter: () -> Unit = {},
    onOpenFalseFriends: () -> Unit = {},
    onOpenBackupRestore: () -> Unit = {},
    onOpenVerbPrefixes: () -> Unit = {},
    onOpenAudioPodcast: () -> Unit = {},
    onOpenShadowingLoop: () -> Unit = {},
    onOpenPluralTrainer: () -> Unit = {},
    onOpenNDeklination: () -> Unit = {},
    onOpenKonjunktiv: () -> Unit = {},
    onOpenPassivVoice: () -> Unit = {},
    onOpenConnectors: () -> Unit = {},
    onOpenIdioms: () -> Unit = {},
    onOpenBureaucracy: () -> Unit = {},
    onOpenMnemonics: () -> Unit = {},
    onOpenDeskFlashcard: () -> Unit = {},
    onOpenVoiceFlashcards: () -> Unit = {},
    onOpenCheatSheetPdf: () -> Unit = {},
    onOpenReflexiveVerbs: () -> Unit = {},
    onOpenModalParticles: () -> Unit = {},
    onOpenSieVsDu: () -> Unit = {},
    onOpenRelativeClauses: () -> Unit = {},
) {
    val strings = LocalAppStrings.current
    var selectedCategory by remember { mutableStateOf("Today") }

    val itemsForCategory = remember(selectedCategory, dueCardsCount, downloadedMediaCount) {
        when (selectedCategory) {
            "Speak & Listen" -> listOf(
                HubToolEntry("ai", "AI Tutor", "Voice roleplay & live replies", Icons.Filled.Psychology, "practice_ai_tutor_card", onOpenAiTutor),
                HubToolEntry("pron", "Pronunciation", "Record & compare speech", Icons.Filled.Mic, "practice_pronunciation_card", onOpenPronunciation),
                HubToolEntry("shad", "Shadowing Loop", "A–B repeat & speed control", Icons.Filled.Loop, "practice_shadowing_card", onOpenShadowingLoop),
                HubToolEntry("comm", "Commute Audio", "Hands-free listen & repeat", Icons.Filled.DirectionsCar, "practice_commute_audio_card", onOpenCommuteAudio),
                HubToolEntry("pod", "Audio Podcast Mode", "Turn any text into a playlist", Icons.Filled.Podcasts, "practice_audio_podcast_card", onOpenAudioPodcast),
                HubToolEntry("audiob", "German Audiobooks", "Free LibriVox streaming", Icons.Filled.Headphones, "practice_audiobooks_card", onOpenAudiobooks),
                HubToolEntry("dict", "Dictation Trainer", "Slow audio & umlaut bar", Icons.Filled.Keyboard, "practice_dictation_card", onOpenDictationTrainer),
                HubToolEntry("minp", "Minimal Pairs", "schon/schön · bieten/bitten", Icons.Filled.GraphicEq, "practice_minimal_pairs_card", onOpenMinimalPairs),
                HubToolEntry("aonly", "Audio-Only Listen", "No text until you answer", Icons.Filled.Hearing, "practice_audio_only_card", onOpenAudioOnlyListen),
                HubToolEntry("siedu", "Polite Sie vs. Warm Du", "Switch register & listen", Icons.Filled.RecordVoiceOver, "practice_sie_du_card", onOpenSieVsDu),
                HubToolEntry("vid", "Video Catalog", if (downloadedMediaCount > 0) "$downloadedMediaCount saved" else "Subtitles", Icons.Filled.OndemandVideo, "practice_video_catalog_card", onOpenVideoCatalog),
            )
            "Grammar" -> listOf(
                HubToolEntry("drills", "Grammar Drills", "Articles, verbs & word order", Icons.Filled.Spellcheck, "practice_drills_card", onOpenDrills),
                HubToolEntry("conj", "Conjugation & Tables", "Quizzes + 20-verb lookup table", Icons.Filled.Translate, "practice_conjugation_card", onOpenConjugationTrainer),
                HubToolEntry("refl", "Reflexive Verbs & sich", "Akkusativ vs. Dativ pronouns", Icons.Filled.CompareArrows, "practice_reflexive_card", onOpenReflexiveVerbs),
                HubToolEntry("rel", "Relative Clauses", "der / den / dem / dessen order", Icons.Filled.ShortText, "practice_relative_card", onOpenRelativeClauses),
                HubToolEntry("prep", "Prepositions (Wo/Wohin)", "Dativ vs. Akkusativ & verbs", Icons.Filled.AltRoute, "practice_wechsel_card", onOpenWechselpraepositionen),
                HubToolEntry("adj", "Adjective Endings", "der / ein / zero tables", Icons.Filled.TableChart, "practice_adj_endings_card", onOpenAdjectiveEndings),
                HubToolEntry("plur", "Plural Rules", "5 plural ending patterns", Icons.Filled.ViewCarousel, "practice_plural_card", onOpenPluralTrainer),
                HubToolEntry("ndekl", "N-Deklination Lab", "Weak masculine nouns", Icons.Filled.Spellcheck, "practice_ndekl_card", onOpenNDeklination),
                HubToolEntry("konj", "Konjunktiv I & II", "Polite requests & news", Icons.Filled.Translate, "practice_konjunktiv_card", onOpenKonjunktiv),
                HubToolEntry("pass", "Passiv Voice", "Vorgangs- vs. Zustandspassiv", Icons.Filled.CompareArrows, "practice_passiv_card", onOpenPassivVoice),
                HubToolEntry("pref", "Verb Prefixes", "Separable vs. inseparable", Icons.Filled.CallSplit, "practice_verb_prefixes_card", onOpenVerbPrefixes),
                HubToolEntry("conn", "Essay Connectors", "trotzdem, obwohl, je…desto", Icons.Filled.ShortText, "practice_connectors_card", onOpenConnectors),
                HubToolEntry("lit", "Literal Breakdown", "Word-for-word German order", Icons.Filled.CompareArrows, "practice_literal_breakdown_card", onOpenLiteralBreakdown),
                HubToolEntry("komp", "Compound Splitter", "Break long Komposita", Icons.Filled.CallSplit, "practice_komposita_card", onOpenKompositaSplitter),
            )
            "Read & Words" -> listOf(
                HubToolEntry("books", "Book Library", "Tiered books A0–C2", Icons.AutoMirrored.Filled.MenuBook, "practice_reader_card", onOpenReader),
                HubToolEntry("news", "German News", "DW Langsam & Tagesschau", Icons.Filled.Newspaper, "practice_news_reader_card", onOpenNewsReader),
                HubToolEntry("lingq", "Word-Status Reader", "New / learning / known", Icons.Filled.FormatColorFill, "practice_lingq_reader_card", onOpenLingqReader),
                HubToolEntry("par", "Parallel Reader", "Dual-text karaoke sync", Icons.Filled.Layers, "practice_parallel_reader_card", onOpenParallelReader),
                HubToolEntry("part", "Modal Particles", "mal, doch, halt, ja, eigentlich", Icons.Filled.ChatBubbleOutline, "practice_particles_card", onOpenModalParticles),
                HubToolEntry("cloze", "Cloze Cards", "Fill-in-context sentences", Icons.Filled.ShortText, "practice_cloze_cards_card", onOpenClozeCards),
                HubToolEntry("freq", "Frequency Mass Fill", "Top 100 / 500 / 1000 words", Icons.Filled.ShortText, "practice_frequency_cloze_card", onOpenFrequencyCloze),
                HubToolEntry("weak", "Weak Words Cram", "Lapsed cards & mistakes", Icons.Filled.PsychologyAlt, "practice_weak_cram_card", onOpenWeakWordsCram),
                HubToolEntry("mist", "Mistake Notebook", "Review missed answers", Icons.Filled.ErrorOutline, "practice_mistake_notebook_card", onOpenMistakeNotebook),
                HubToolEntry("desk", "OLED Desk Card", "Pure black + sleep timer", Icons.Filled.DarkMode, "practice_desk_card", onOpenDeskFlashcard),
                HubToolEntry("vc", "Voice Flashcards", "Hands-free card review", Icons.Filled.Mic, "practice_voice_cards_card", onOpenVoiceFlashcards),
                HubToolEntry("mnem", "Memory Palace", "Personal word tricks", Icons.Filled.Lightbulb, "practice_mnemonics_card", onOpenMnemonics),
                HubToolEntry("street", "Street German", "Slang, particles & short forms", Icons.Filled.RecordVoiceOver, "practice_street_german_card", onOpenStreetGerman),
                HubToolEntry("idiom", "Idioms", "Redewendungen & literal sense", Icons.Filled.AutoStories, "practice_idioms_card", onOpenIdioms),
                HubToolEntry("root", "Root Families", "One root → 6+ words", Icons.Filled.AccountTree, "practice_root_families_card", onOpenRootFamilies),
                HubToolEntry("ff", "False Friends", "bekommen, aktuell & traps", Icons.Filled.Warning, "practice_false_friends_card", onOpenFalseFriends),
                HubToolEntry("dial", "Dialects", "Austrian, Swiss & regional", Icons.Filled.Language, "practice_dialect_trainer_card", onOpenDialectTrainer),
                HubToolEntry("pic", "Picture Immersion", "Zero-translation audio mode", Icons.Filled.Image, "practice_picture_immersion_card", onOpenPictureImmersion),
                HubToolEntry("pb", "Survival Phrasebook", "Airport, doctor & renting", Icons.Filled.RecordVoiceOver, "practice_phrasebook_card", onOpenPhrasebook),
                HubToolEntry("decks", "Custom Decks", "Personal decks & CSV", Icons.Filled.FolderCopy, "practice_custom_decks_card", onOpenCustomDecks),
            )
            "Exams & Games" -> listOf(
                HubToolEntry("place", "Placement Test", "Find your A0–C2 level", Icons.Filled.Speed, "practice_placement_test_card", onOpenPlacementTest),
                HubToolEntry("ls", "Listen & Speak Test", "Scored A0–C2 audio + mic", Icons.Filled.Hearing, "practice_listening_speaking_test_card", onOpenListeningSpeakingTest),
                HubToolEntry("cert", "4-Skill Cert Exam", "Timed Goethe-style mock", Icons.Filled.WorkspacePremium, "practice_cert_exam_card", onOpenCertificateExam),
                HubToolEntry("exam", "Mock Exams", "Timed drills & history", Icons.Filled.Quiz, "practice_exams_card", onOpenExams),
                HubToolEntry("cit", "Leben in Deutschland", "Citizenship quiz trainer", Icons.Filled.Gavel, "practice_citizenship_card", onOpenCitizenshipTest),
                HubToolEntry("mm", "Match Madness (90s)", "Speed tile matching blitz", Icons.Filled.Bolt, "practice_match_madness_card", onOpenMatchMadness),
                HubToolEntry("art", "der / die / das Game", "60s gender streak quiz", Icons.Filled.AutoAwesomeMotion, "practice_article_game_card", onOpenArticleGame),
                HubToolEntry("sent", "Sentence Builder", "V2 & weil word-order tiles", Icons.Filled.ViewCarousel, "practice_sentence_builder_card", onOpenSentenceBuilder),
                HubToolEntry("num", "Numbers & Prices", "Audio time & euro drills", Icons.Filled.Pin, "practice_numbers_card", onOpenNumbersTrainer),
                HubToolEntry("story", "Branching Stories", "Real-life German adventures", Icons.Filled.AutoStories, "practice_story_card", onOpenBranchingStory),
                HubToolEntry("spr", "5-Min Topic Sprints", "Rapid visual word packs", Icons.Filled.Timer, "practice_topic_sprints_card", onOpenTopicSprints),
                HubToolEntry("type", "Umlaut Typing (60s)", "ä/ö/ü/ß & WPM sprint", Icons.Filled.KeyboardAlt, "practice_umlaut_typing_card", onOpenUmlautTyping),
            )
            "Tools" -> listOf(
                HubToolEntry("qp", "Quests & Skill Tree", "XP, crowns & readiness", Icons.Filled.EmojiEvents, "practice_quests_path_card", onOpenDailyQuestsPath),
                HubToolEntry("plan", "Study Plan", "Daily target checklist", Icons.Filled.CalendarMonth, "practice_study_plan_card", onOpenStudyPlan),
                HubToolEntry("stat", "Heatmap & Forecast", "12-week calendar & 30d due", Icons.Filled.BarChart, "practice_study_analytics_card", onOpenStudyAnalytics),
                HubToolEntry("writ", "Writing Center", "AI feedback & history", Icons.Filled.EditNote, "practice_writing_card", onOpenWriting),
                HubToolEntry("nrev", "Native Review", "5-point fluency checklist", Icons.Filled.RateReview, "practice_native_review_card", onOpenNativeReview),
                HubToolEntry("cjour", "Correction Journal", "Red/green inline edits", Icons.Filled.ChatBubbleOutline, "practice_correction_journal_card", onOpenCorrectionJournal),
                HubToolEntry("let", "Letter Builder", "Kündigung & formal emails", Icons.Filled.MailOutline, "practice_letter_builder_card", onOpenLetterBuilder),
                HubToolEntry("cult", "Culture Notes", "Tip of the day & etiquette", Icons.Filled.Public, "practice_culture_tips_card", onOpenCultureTips),
                HubToolEntry("bur", "Bureaucracy Guide", "Anmeldung, taxes & Schufa", Icons.Filled.AccountBalance, "practice_bureaucracy_card", onOpenBureaucracy),
                HubToolEntry("pomo", "Focus Timer", "Pomodoro 15/25/50m", Icons.Filled.HourglassTop, "practice_pomodoro_card", onOpenPomodoroTimer),
                HubToolEntry("cs", "Cheat Sheet", "Quick grammar tables", Icons.Filled.Lightbulb, "practice_cheatsheet_card", onOpenCheatSheet),
                HubToolEntry("pdf", "Printable PDF Sheet", "Export A4 reference PDF", Icons.Filled.PictureAsPdf, "practice_cheatsheet_pdf_card", onOpenCheatSheetPdf),
                HubToolEntry("bkp", "Backup & Daily Push", "JSON export + quiz notif", Icons.Filled.Backup, "practice_backup_restore_card", onOpenBackupRestore),
            )
            else -> listOf(
                HubToolEntry("qp", "Quests & Skill Tree", "XP, crowns & exam readiness", Icons.Filled.EmojiEvents, "practice_quests_path_card", onOpenDailyQuestsPath),
                HubToolEntry("writ", "Writing & Review", "Formal letters & feedback", Icons.Filled.EditNote, "practice_writing_card", onOpenWriting),
                HubToolEntry("mm", "Match Madness (90s)", "Fast vocab matching blitz", Icons.Filled.Bolt, "practice_match_madness_card", onOpenMatchMadness),
                HubToolEntry("plan", "Study Plan", "Custom daily checklist", Icons.Filled.CalendarMonth, "practice_study_plan_card", onOpenStudyPlan),
                HubToolEntry("stat", "Heatmap & Forecast", "Streak & 30-day chart", Icons.Filled.BarChart, "practice_study_analytics_card", onOpenStudyAnalytics),
            )
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    strings.practiceHubTitle,
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    pickLocalized(supportLanguage, "Focused studios at a calm pace", "Sakit və səliqəli kateqoriyalar", "Sakin ve düzenli kategoriler"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Soft warm pill Search Bar (borderless tonal fill)
        item {
            Surface(
                onClick = onOpenGlobalSearch,
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
                modifier = Modifier.fillMaxWidth().testTag("practice_global_search_card"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    Text(tr("Search all studios & words…"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Clean single-row warm pill category tabs
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(hubCategories) { cat ->
                    val selected = selectedCategory == cat
                    Surface(
                        onClick = { selectedCategory = cat },
                        shape = RoundedCornerShape(50),
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surface,
                        modifier = Modifier.heightIn(min = 44.dp).testTag("hub_cat_$cat"),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = tr(cat),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Today shows a soft tonal 2x2 core studio grid first
        if (selectedCategory == "Today") {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CoreTile(
                            title = "Flashcards",
                            subtitle = "$dueCardsCount waiting",
                            icon = Icons.Filled.Style,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            testTag = "practice_flashcards_card",
                            onClick = onOpenFlashcards,
                            modifier = Modifier.weight(1f),
                        )
                        CoreTile(
                            title = "AI Tutor",
                            subtitle = "Gentle voice chat",
                            icon = Icons.Filled.Psychology,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            testTag = "practice_ai_tutor_card",
                            onClick = onOpenAiTutor,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CoreTile(
                            title = "Books",
                            subtitle = "Stories A0–C2",
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            testTag = "practice_reader_card",
                            onClick = onOpenReader,
                            modifier = Modifier.weight(1f),
                        )
                        CoreTile(
                            title = "Grammar",
                            subtitle = "Calm drills",
                            icon = Icons.Filled.Spellcheck,
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            testTag = "practice_drills_card",
                            onClick = onOpenDrills,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Soft borderless rounded row list for selected category
        items(itemsForCategory, key = { "${selectedCategory}_${it.id}" }) { entry ->
            Surface(
                onClick = entry.onClick,
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().testTag(entry.testTag),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                    ) {
                        Box(
                            modifier = Modifier.padding(9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(entry.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr(entry.title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            com.example.core.tr(entry.subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun CoreTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.testTag(testTag),
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(24.dp))
            Column {
                Text(tr(title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = contentColor, maxLines = 1)
                Text(tr(subtitle), style = MaterialTheme.typography.bodySmall, color = contentColor.copy(alpha = 0.78f), maxLines = 1)
            }
        }
    }
}
