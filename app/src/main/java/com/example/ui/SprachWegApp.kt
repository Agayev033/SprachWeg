package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.LocalAppStrings
import com.example.core.ThemeMode
import com.example.core.stringsFor
import com.example.ui.components.GrammarCheatSheetModal
import com.example.ui.theme.LocalIsPureBlack
import com.example.ui.screens.AdjectiveEndingsScreen
import com.example.ui.screens.AiTutorScreen
import com.example.ui.screens.ArticleGenderGameScreen
import com.example.ui.screens.AudioOnlyListenScreen
import com.example.ui.screens.AudioPodcastModeScreen
import com.example.ui.screens.AudiobookLibraryScreen
import com.example.ui.screens.BackupRestoreScreen
import com.example.ui.screens.BranchingStoryScreen
import com.example.ui.screens.BureaucracyGuideScreen
import com.example.ui.screens.CheatSheetPdfScreen
import com.example.ui.screens.CitizenshipTestScreen
import com.example.ui.screens.ClozeCardsScreen
import com.example.ui.screens.CommuteAudioDrillScreen
import com.example.ui.screens.ConjugationTrainerScreen
import com.example.ui.screens.ConnectorBankScreen
import com.example.ui.screens.CorrectionJournalScreen
import com.example.ui.screens.CultureTipsScreen
import com.example.ui.screens.CustomDecksScreen
import com.example.ui.screens.DailyQuestsAndPathScreen
import com.example.ui.screens.DeskFlashcardScreen
import com.example.ui.screens.DialectTrainerScreen
import com.example.ui.screens.DictationTrainerScreen
import com.example.ui.screens.DownloadsStorageScreen
import com.example.ui.screens.OfficialMaterialsScreen
import com.example.ui.screens.LocalOpenOfficial
import com.example.ui.screens.DrillsScreen
import com.example.ui.screens.DwCoursesScreen
import com.example.ui.screens.ExamPrepScreen
import com.example.ui.screens.FalseFriendsScreen
import com.example.ui.screens.FlashcardsScreen
import com.example.ui.screens.FrequencyClozeScreen
import com.example.ui.screens.FullCertificateExamScreen
import com.example.ui.screens.GermanNewsScreen
import com.example.ui.screens.GlobalSearchScreen
import com.example.ui.screens.GlobalToolShortcut
import com.example.ui.screens.GradedReaderScreen
import com.example.ui.screens.GrammarCenterScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IdiomsScreen
import com.example.ui.screens.KompositaSplitterScreen
import com.example.ui.screens.KonjunktivStudioScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.screens.LessonPlayerScreen
import com.example.ui.screens.LetterBuilderScreen
import com.example.ui.screens.LingQReaderScreen
import com.example.ui.screens.ListeningReadingScreen
import com.example.ui.screens.ListeningSpeakingTestScreen
import com.example.ui.screens.LiteralBreakdownScreen
import com.example.ui.screens.MatchMadnessScreen
import com.example.ui.screens.MediaPlayerScreen
import com.example.ui.screens.MinimalPairsScreen
import com.example.ui.screens.MistakeNotebookScreen
import com.example.ui.screens.MnemonicsScreen
import com.example.ui.screens.ModalParticlesScreen
import com.example.ui.screens.NDeklinationScreen
import com.example.ui.screens.NativeReviewScreen
import com.example.ui.screens.NumbersTimeTrainerScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ParallelReaderScreen
import com.example.ui.screens.PassivVoiceScreen
import com.example.ui.screens.PhrasebookScreen
import com.example.ui.screens.PictureImmersionScreen
import com.example.ui.screens.PlacementTestScreen
import com.example.ui.screens.PluralTrainerScreen
import com.example.ui.screens.PomodoroTimerScreen
import com.example.ui.screens.PracticeHubScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.PronunciationScreen
import com.example.ui.screens.ReflexiveVerbsScreen
import com.example.ui.screens.RelativeClausesScreen
import com.example.ui.screens.RootFamilyScreen
import com.example.ui.screens.SentenceBuilderScreen
import com.example.ui.screens.ShadowingLoopScreen
import com.example.ui.screens.SieVsDuScreen
import com.example.ui.screens.StreetGermanScreen
import com.example.ui.screens.StudyAnalyticsScreen
import com.example.ui.screens.StudyPlanScreen
import com.example.ui.screens.TopicSprintsScreen
import com.example.ui.screens.UmlautTypingTestScreen
import com.example.ui.screens.VerbPrefixScreen
import com.example.ui.screens.VideoCatalogScreen
import com.example.ui.screens.VocabVaultScreen
import com.example.ui.screens.VoiceFlashcardsScreen
import com.example.ui.screens.WeakWordsCramScreen
import com.example.ui.screens.WechselpraepositionenScreen
import com.example.ui.screens.WritingCenterScreen

private enum class MainTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME(Icons.Filled.Home, Icons.Outlined.Home),
    LEARN(Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
    PRACTICE(Icons.Filled.Psychology, Icons.Outlined.Psychology),
    DW(Icons.Filled.PlayCircle, Icons.Outlined.PlayCircle),
    PROFILE(Icons.Filled.Person, Icons.Outlined.Person),
}

private sealed interface SubRoute {
    data class Lesson(val lessonId: String) : SubRoute
    data object Grammar : SubRoute
    data object ListeningReading : SubRoute
    data object Flashcards : SubRoute
    data object Pronunciation : SubRoute
    data object AiTutor : SubRoute
    data object Writing : SubRoute
    data object Exams : SubRoute
    data object VocabVault : SubRoute
    data object VideoCatalog : SubRoute
    data object Drills : SubRoute
    data object GradedReader : SubRoute
    data object ListeningSpeakingTest : SubRoute
    data object GermanNews : SubRoute
    data object FullCertificateExam : SubRoute
    data object DictationTrainer : SubRoute
    data object ConjugationTrainer : SubRoute
    data object PlacementTest : SubRoute
    data object ArticleGenderGame : SubRoute
    data object SentenceBuilder : SubRoute
    data object NumbersTimeTrainer : SubRoute
    data object BranchingStory : SubRoute
    data object Audiobooks : SubRoute
    data object Phrasebook : SubRoute
    data object CustomDecks : SubRoute
    data object MistakeNotebook : SubRoute
    data object DailyQuestsPath : SubRoute
    data object MatchMadness : SubRoute
    data object AudioOnlyListen : SubRoute
    data object NativeReview : SubRoute
    data object CultureTips : SubRoute
    data object StudyPlan : SubRoute
    data object TopicSprints : SubRoute
    data object MinimalPairs : SubRoute
    data object ClozeCards : SubRoute
    data object WeakWordsCram : SubRoute
    data object LingqReader : SubRoute
    data object ParallelReader : SubRoute
    data object CommuteAudio : SubRoute
    data object FrequencyCloze : SubRoute
    data object StreetGerman : SubRoute
    data object LiteralBreakdown : SubRoute
    data object PictureImmersion : SubRoute
    data object CorrectionJournal : SubRoute
    data object StudyAnalytics : SubRoute
    data object RootFamilies : SubRoute
    data object DialectTrainer : SubRoute
    data object UmlautTyping : SubRoute
    data object LetterBuilder : SubRoute
    data object Wechselpraepositionen : SubRoute
    data object AdjectiveEndings : SubRoute
    data object CitizenshipTest : SubRoute
    data object GlobalSearch : SubRoute
    data object PomodoroTimer : SubRoute
    data object KompositaSplitter : SubRoute
    data object FalseFriends : SubRoute
    data object BackupRestore : SubRoute
    data object VerbPrefixes : SubRoute
    data object AudioPodcast : SubRoute
    data object ShadowingLoop : SubRoute
    data object PluralTrainer : SubRoute
    data object NDeklinationStudio : SubRoute
    data object KonjunktivStudio : SubRoute
    data object PassivVoice : SubRoute
    data object ConnectorBank : SubRoute
    data object Idioms : SubRoute
    data object BureaucracyGuide : SubRoute
    data object Mnemonics : SubRoute
    data object DeskFlashcard : SubRoute
    data object VoiceFlashcards : SubRoute
    data object CheatSheetPdf : SubRoute
    data object ReflexiveVerbs : SubRoute
    data object ModalParticles : SubRoute
    data object SieVsDu : SubRoute
    data object RelativeClauses : SubRoute
    data class OfficialMaterials(val url: String? = null, val returnTo: SubRoute? = null) : SubRoute
    data class Downloads(val initialFilter: String = "all") : SubRoute
    data class MediaPlayer(
        val itemId: String = "",
        val title: String = "",
        val mediaUrl: String = "",
        val subtitle: String = "",
        val licenseNote: String = "",
        val subtitlePath: String = "",
        val startFullscreen: Boolean = false,
    ) : SubRoute
}

@Composable
fun SprachWegApp(viewModel: SprachWegViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val vocab by viewModel.vocabEntries.collectAsStateWithLifecycle()
    val lessons by viewModel.lessons.collectAsStateWithLifecycle()
    val grammar by viewModel.grammarTopics.collectAsStateWithLifecycle()
    val flashcards by viewModel.allFlashcards.collectAsStateWithLifecycle()
    val dwResources by viewModel.dwResources.collectAsStateWithLifecycle()
    val downloads by viewModel.downloadItems.collectAsStateWithLifecycle()
    val mediaItems by viewModel.mediaItems.collectAsStateWithLifecycle()
    val examAttempts by viewModel.examAttempts.collectAsStateWithLifecycle()
    val examQuestions by viewModel.examQuestions.collectAsStateWithLifecycle()
    val writingSubs by viewModel.writingSubmissions.collectAsStateWithLifecycle()
    val activity by viewModel.recentActivity.collectAsStateWithLifecycle()
    val achievements by viewModel.achievements.collectAsStateWithLifecycle()
    val research by viewModel.researchItems.collectAsStateWithLifecycle()
    val aiMessages by viewModel.aiMessages.collectAsStateWithLifecycle()
    val aiUiState by viewModel.aiUiState.collectAsStateWithLifecycle()
    val selectedScenario by viewModel.selectedScenario.collectAsStateWithLifecycle()
    val writingFeedback by viewModel.writingFeedback.collectAsStateWithLifecycle()
    val writingScore by viewModel.writingScore.collectAsStateWithLifecycle()
    val writingBusy by viewModel.writingBusy.collectAsStateWithLifecycle()
    val pronReport by viewModel.pronunciationReport.collectAsStateWithLifecycle()
    val storageSummary by viewModel.storageSummary.collectAsStateWithLifecycle()
    val bundledSubtitles by viewModel.bundledSubtitles.collectAsStateWithLifecycle()
    val statusMsg by viewModel.statusMessage.collectAsStateWithLifecycle()
    val cloudSyncBusy by viewModel.cloudSyncBusy.collectAsStateWithLifecycle()
    val cloudSyncStatus by viewModel.cloudSyncStatus.collectAsStateWithLifecycle()
    val downloadedBooks by viewModel.downloadedBooks.collectAsStateWithLifecycle()
    val downloadingBookId by viewModel.downloadingBookId.collectAsStateWithLifecycle()
    val bookSearchResults by viewModel.bookSearchResults.collectAsStateWithLifecycle()
    val bookSearchBusy by viewModel.bookSearchBusy.collectAsStateWithLifecycle()
    val bookSearchError by viewModel.bookSearchError.collectAsStateWithLifecycle()

    val appStrings = remember(settings.uiLanguage) { stringsFor(settings.uiLanguage) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMsg) {
        statusMsg?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
        }
    }

    val officialRequest = remember { mutableStateOf<String?>(null) }
    CompositionLocalProvider(
        LocalAppStrings provides appStrings,
        com.example.core.LocalSupportLanguage provides
            // The interface language wins; otherwise use the learner's support language.
            (com.example.core.SupportLanguage.entries.firstOrNull {
                it.code == settings.uiLanguage.code && it.code != "en"
            } ?: settings.supportLanguage),
        LocalOpenOfficial provides { url -> officialRequest.value = url },
    ) {
        if (!settings.onboardingCompleted) {
            OnboardingScreen(
                onComplete = { ui, support, level, min ->
                    viewModel.completeOnboarding(ui, support, level, min)
                }
            )
            return@CompositionLocalProvider
        }

        var currentTab by remember { mutableStateOf(MainTab.HOME) }
        var subRoute by remember { mutableStateOf<SubRoute?>(null) }
        LaunchedEffect(officialRequest.value) {
            officialRequest.value?.let {
                subRoute = SubRoute.OfficialMaterials(it, subRoute)
                officialRequest.value = null
            }
        }
        var learnFocusUnitIndex by remember { mutableStateOf<Int?>(null) }
        var showCheatSheet by remember { mutableStateOf(false) }
        val streakDays = remember(activity) { viewModel.computeStreak(activity) }
        val dueCardsCount = remember(flashcards) {
            val now = System.currentTimeMillis()
            flashcards.count { it.nextReviewAt <= now }
        }
        val appContext = androidx.compose.ui.platform.LocalContext.current
        LaunchedEffect(vocab.size, streakDays, dueCardsCount) {
            val noun = vocab.firstOrNull { it.article.isNotBlank() } ?: vocab.firstOrNull()
            if (noun != null) {
                com.example.data.extras.LearnerExtrasStore.saveWidgetSnapshot(
                    context = appContext,
                    snapshot = com.example.data.extras.WidgetSnapshot(
                        germanWord = noun.german,
                        article = noun.article,
                        meaning = noun.meaningEn,
                        streakDays = streakDays,
                        dueCards = dueCardsCount,
                    ),
                )
            }
        }

        if (showCheatSheet) {
            GrammarCheatSheetModal(onDismiss = { showCheatSheet = false })
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp
            val isPureBlack = LocalIsPureBlack.current
            val navBarContainer = if (isPureBlack) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.surface

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail && subRoute == null) {
                        NavigationBar(
                            containerColor = if (isPureBlack) MaterialTheme.colorScheme.background
                            else MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp,
                        ) {
                            MainTab.entries.forEach { tab ->
                                val label = when (tab) {
                                    MainTab.HOME -> appStrings.navHome
                                    MainTab.LEARN -> appStrings.navLearn
                                    MainTab.PRACTICE -> appStrings.navPractice
                                    MainTab.DW -> appStrings.navDw
                                    MainTab.PROFILE -> appStrings.navProfile
                                }
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                    icon = {
                                        Icon(
                                            if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = label,
                                        )
                                    },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail && subRoute == null) {
                        NavigationRail(containerColor = navBarContainer) {
                            MainTab.entries.forEach { tab ->
                                val label = when (tab) {
                                    MainTab.HOME -> appStrings.navHome
                                    MainTab.LEARN -> appStrings.navLearn
                                    MainTab.PRACTICE -> appStrings.navPractice
                                    MainTab.DW -> appStrings.navDw
                                    MainTab.PROFILE -> appStrings.navProfile
                                }
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                    icon = {
                                        Icon(
                                            if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = label,
                                        )
                                    },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        val contentMod = if (useRail) Modifier.widthIn(max = 820.dp) else Modifier.fillMaxSize()
                        Box(modifier = contentMod) {
                            when (val active = subRoute) {
                                is SubRoute.Lesson -> {
                                    val lesson = lessons.firstOrNull { it.id == active.lessonId }
                                    if (lesson != null) {
                                        val nextLesson = remember(lesson.id, lessons) {
                                            com.example.data.seed.CourseCurriculumEngine.nextLessonAfter(lesson, lessons)
                                        }
                                        LessonPlayerScreen(
                                            lesson = lesson,
                                            allVocab = vocab,
                                            settings = settings,
                                            onBack = { subRoute = null },
                                            onSpeak = { text, spd -> viewModel.speakGerman(text, spd) },
                                            onAddFlashcard = { viewModel.addWordToFlashcards(it) },
                                            onOpenPronunciation = { subRoute = SubRoute.Pronunciation },
                                            onSaveStep = { step -> viewModel.saveLessonStep(lesson.id, step) },
                                            onComplete = { score -> viewModel.completeLesson(lesson.id, score) },
                                            nextLesson = nextLesson,
                                            onOpenNextLesson = { nextId -> subRoute = SubRoute.Lesson(nextId) },
                                        )
                                    } else {
                                        subRoute = null
                                    }
                                }
                                SubRoute.Grammar -> GrammarCenterScreen(
                                    topics = grammar,
                                    settings = settings,
                                    onBack = { subRoute = null },
                                    onToggleBookmark = viewModel::toggleGrammarBookmark,
                                )
                                SubRoute.ListeningReading -> ListeningReadingScreen(
                                    items = mediaItems,
                                    vocab = vocab,
                                    settings = settings,
                                    onBack = { subRoute = null },
                                    onSpeak = { text, spd -> viewModel.speakGerman(text, spd) },
                                    onCompleteItem = viewModel::completeMediaItem,
                                    onAddFlashcard = viewModel::addWordToFlashcards,
                                )
                                SubRoute.Flashcards -> FlashcardsScreen(
                                    allCards = flashcards,
                                    allVocab = vocab,
                                    settings = settings,
                                    onBack = { subRoute = null },
                                    onRate = viewModel::rateFlashcard,
                                    onSpeak = { viewModel.speakGerman(it) },
                                    onImportAnki = viewModel::importAnkiDeck,
                                    buildAnkiExportTsv = viewModel::buildAnkiExportTsv,
                                    onOpenDeckDownloads = {
                                        viewModel.refreshStorageSummary()
                                        subRoute = SubRoute.Downloads(initialFilter = "cards")
                                    },
                                )
                                SubRoute.Pronunciation -> PronunciationScreen(
                                    settings = settings,
                                    report = pronReport,
                                    onBack = { subRoute = null },
                                    onSpeak = { text, spd -> viewModel.speakGerman(text, spd) },
                                    onEvaluate = viewModel::evaluatePronunciation,
                                    onClearReport = viewModel::clearPronunciationReport,
                                    onMicPrivacyAccepted = { viewModel.setMicPrivacyAccepted(true) },
                                )
                                SubRoute.AiTutor -> AiTutorScreen(
                                    settings = settings,
                                    isOnline = isOnline,
                                    selectedScenario = selectedScenario,
                                    messages = aiMessages,
                                    downloads = downloads,
                                    uiState = aiUiState,
                                    onBack = { subRoute = null },
                                    onScenarioChange = viewModel::setScenario,
                                    onProviderChange = viewModel::setPreferredAiProvider,
                                    onSendMessage = viewModel::sendTutorMessage,
                                    onClearChat = viewModel::clearAiChat,
                                    onOpenDownloads = {
                                        viewModel.refreshStorageSummary()
                                        subRoute = SubRoute.Downloads(initialFilter = "gguf")
                                    },
                                    onSpeak = { viewModel.speakGerman(it) },
                                    hasApiKey = viewModel::hasApiKey,
                                    onSaveApiKey = viewModel::saveApiKey,
                                    onDeleteApiKey = viewModel::deleteApiKey,
                                    onSaveProviderConfig = viewModel::setProviderConfig,
                                    onTestConnection = viewModel::testAiConnection,
                                    onDisableOfflineMode = { viewModel.setOfflineModeOnly(false) },
                                )
                                SubRoute.Writing -> WritingCenterScreen(
                                    submissions = writingSubs,
                                    feedback = writingFeedback,
                                    score = writingScore,
                                    isBusy = writingBusy,
                                    onBack = { subRoute = null },
                                    onSubmit = viewModel::submitWriting,
                                )
                                SubRoute.Exams -> ExamPrepScreen(
                                    attempts = examAttempts,
                                    questionBank = examQuestions,
                                    onBack = { subRoute = null },
                                    onRecordAttempt = viewModel::recordExamAttempt,
                                    onOpenExamDownloads = {
                                        viewModel.refreshStorageSummary()
                                        subRoute = SubRoute.Downloads(initialFilter = "exam")
                                    },
                                    onImportExamJson = viewModel::importExamPackJson,
                                )
                                SubRoute.VocabVault -> VocabVaultScreen(
                                    entries = vocab,
                                    settings = settings,
                                    onBack = { subRoute = null },
                                    onToggleFavorite = viewModel::toggleVocabFavorite,
                                    onSaveNote = viewModel::saveVocabNote,
                                    onAddFlashcard = viewModel::addWordToFlashcards,
                                    onSpeak = { viewModel.speakGerman(it) },
                                    onImportJson = viewModel::importVocabFromJson,
                                )
                                is SubRoute.OfficialMaterials -> OfficialMaterialsScreen(
                                    initialUrl = active.url,
                                    onBack = { subRoute = active.returnTo },
                                    onPlayMedia = { t, path -> subRoute = SubRoute.MediaPlayer(title = t, mediaUrl = path) },
                                )
                                is SubRoute.Downloads -> DownloadsStorageScreen(
                                    onOpenOfficial = { subRoute = SubRoute.OfficialMaterials(returnTo = active) },
                                    items = downloads,
                                    storage = storageSummary,
                                    settings = settings,
                                    onBack = { subRoute = null },
                                    onWifiOnlyChange = viewModel::setWifiOnlyDownloads,
                                    onStartOrResume = viewModel::startOrResumeDownload,
                                    onPause = viewModel::pauseDownload,
                                    onDelete = viewModel::deleteDownload,
                                    onImportGguf = viewModel::importLocalGguf,
                                    onImportMedia = viewModel::importLocalMedia,
                                    onImportCoursePack = viewModel::importLocalCoursePack,
                                    onImportFlashcardDeck = viewModel::importLocalFlashcardDeck,
                                    onImportExamPack = viewModel::importLocalExamPackUri,
                                    onSelectActiveGguf = viewModel::setActiveGgufModel,
                                    onSetDownloadFolder = viewModel::setDownloadFolder,
                                    onResetDownloadFolder = viewModel::resetDownloadFolder,
                                    onPlayMedia = { t, u, s, l ->
                                        val match = downloads.firstOrNull { it.localPath == u || (t.isNotBlank() && it.title == t) }
                                        val id = match?.id.orEmpty()
                                        val subPath = if (id.isNotBlank()) viewModel.findSubtitlePath(id, u) else ""
                                        subRoute = SubRoute.MediaPlayer(
                                            itemId = id,
                                            title = t,
                                            mediaUrl = u,
                                            subtitle = s,
                                            licenseNote = l,
                                            subtitlePath = subPath,
                                            startFullscreen = false,
                                        )
                                    },
                                    inspectGguf = viewModel::inspectGgufStatus,
                                    initialFilter = active.initialFilter,
                                )
                                SubRoute.VideoCatalog -> VideoCatalogScreen(
                                    downloads = downloads,
                                    bundledSubtitles = bundledSubtitles,
                                    settings = settings,
                                    onBack = { subRoute = null },
                                    onPlayMedia = { id, t, u, s, l, subPath, startFs ->
                                        val resolvedSub = subPath.ifBlank {
                                            if (id.isNotBlank()) viewModel.findSubtitlePath(id, u) else ""
                                        }
                                        subRoute = SubRoute.MediaPlayer(
                                            itemId = id,
                                            title = t,
                                            mediaUrl = u,
                                            subtitle = s,
                                            licenseNote = l,
                                            subtitlePath = resolvedSub,
                                            startFullscreen = startFs,
                                        )
                                    },
                                    onStartDownload = viewModel::startOrResumeDownload,
                                    onDeleteDownload = viewModel::deleteDownload,
                                    onImportLocalMedia = viewModel::importLocalMedia,
                                    onAttachSubtitle = viewModel::attachSubtitleToMedia,
                                    onOpenPronunciation = { subRoute = SubRoute.Pronunciation },
                                    onOpenFlashcards = { subRoute = SubRoute.Flashcards },
                                )
                                SubRoute.Drills -> DrillsScreen(
                                    vocab = vocab,
                                    supportLanguage = settings.supportLanguage,
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                    onOpenCheatSheet = { showCheatSheet = true },
                                    onRecordDrillMinutes = viewModel::recordQuickPracticeMinutes,
                                )
                                SubRoute.GradedReader -> GradedReaderScreen(
                                    vocab = vocab,
                                    supportLanguage = settings.supportLanguage,
                                    downloadedBooks = downloadedBooks,
                                    downloadingBookId = downloadingBookId,
                                    searchResults = bookSearchResults,
                                    searchBusy = bookSearchBusy,
                                    searchError = bookSearchError,
                                    onSearchBooks = viewModel::searchGermanBooks,
                                    onDownloadBook = viewModel::downloadBook,
                                    onDeleteDownloadedBook = viewModel::deleteDownloadedBook,
                                    onImportLocalBookUri = viewModel::importLocalBookUri,
                                    loadBookText = viewModel::loadBookText,
                                    onBack = { subRoute = null },
                                    onSpeak = { text, spd -> viewModel.speakGerman(text, spd) },
                                    onAddFlashcard = viewModel::addWordToFlashcards,
                                    onAddCustomWordCard = viewModel::addCustomWordCard,
                                    onOpenCheatSheet = { showCheatSheet = true },
                                )
                                SubRoute.GermanNews -> GermanNewsScreen(
                                    vocab = vocab,
                                    supportLanguage = settings.supportLanguage,
                                    onBack = { subRoute = null },
                                    onSpeak = { text, spd -> viewModel.speakGerman(text, spd) },
                                    onAddFlashcard = viewModel::addWordToFlashcards,
                                    onAddCustomWordCard = viewModel::addCustomWordCard,
                                )
                                SubRoute.FullCertificateExam -> FullCertificateExamScreen(
                                    settings = settings,
                                    onBack = { subRoute = null },
                                    onSpeak = { text, spd -> viewModel.speakGerman(text, spd) },
                                    onRecordAttempt = viewModel::recordExamAttempt,
                                    onOpenListeningTest = { subRoute = SubRoute.ListeningSpeakingTest },
                                    onOpenWriting = { subRoute = SubRoute.Writing },
                                    onOpenReader = { subRoute = SubRoute.GradedReader },
                                )
                                SubRoute.DictationTrainer -> DictationTrainerScreen(
                                    initialLevel = settings.currentLevel.code,
                                    onBack = { subRoute = null },
                                    onSpeak = { text, spd -> viewModel.speakGerman(text, spd) },
                                    onRecordMinutes = viewModel::recordQuickPracticeMinutes,
                                )
                                SubRoute.ConjugationTrainer -> ConjugationTrainerScreen(
                                    onBack = { subRoute = null },
                                    onRecordMinutes = viewModel::recordQuickPracticeMinutes,
                                )
                                SubRoute.PlacementTest -> PlacementTestScreen(
                                    onBack = { subRoute = null },
                                    onApplyLevel = viewModel::setCurrentLevel,
                                )
                                SubRoute.ArticleGenderGame -> ArticleGenderGameScreen(
                                    vocab = vocab,
                                    onBack = { subRoute = null },
                                    onSpeak = { text, spd -> viewModel.speakGerman(text, spd) },
                                    onRecordMinutes = viewModel::recordQuickPracticeMinutes,
                                )
                                SubRoute.SentenceBuilder -> SentenceBuilderScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { text, spd -> viewModel.speakGerman(text, spd) },
                                    onRecordMinutes = viewModel::recordQuickPracticeMinutes,
                                )
                                SubRoute.NumbersTimeTrainer -> NumbersTimeTrainerScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { text, spd -> viewModel.speakGerman(text, spd) },
                                    onRecordMinutes = viewModel::recordQuickPracticeMinutes,
                                )
                                SubRoute.BranchingStory -> BranchingStoryScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { text, spd -> viewModel.speakGerman(text, spd) },
                                    onRecordMinutes = viewModel::recordQuickPracticeMinutes,
                                )
                                SubRoute.Audiobooks -> AudiobookLibraryScreen(
                                    onBack = { subRoute = null },
                                )
                                SubRoute.Phrasebook -> PhrasebookScreen(
                                    supportLanguage = settings.supportLanguage,
                                    onBack = { subRoute = null },
                                    onSpeak = { text, spd -> viewModel.speakGerman(text, spd) },
                                )
                                SubRoute.CustomDecks -> CustomDecksScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { text, spd -> viewModel.speakGerman(text, spd) },
                                )
                                SubRoute.MistakeNotebook -> MistakeNotebookScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { text, spd -> viewModel.speakGerman(text, spd) },
                                )
                                SubRoute.DailyQuestsPath -> DailyQuestsAndPathScreen(
                                    targetLevelCode = settings.currentLevel.code,
                                    lessons = lessons,
                                    flashcards = flashcards,
                                    examAttempts = examAttempts,
                                    writingSubmissions = writingSubs,
                                    onBack = { subRoute = null },
                                    onOpenLesson = { subRoute = SubRoute.Lesson(it) },
                                )
                                SubRoute.MatchMadness -> MatchMadnessScreen(
                                    vocab = vocab,
                                    supportLanguage = settings.supportLanguage,
                                    onBack = { subRoute = null },
                                    onSpeak = { text, spd -> viewModel.speakGerman(text, spd) },
                                    onRecordMinutes = viewModel::recordQuickPracticeMinutes,
                                )
                                SubRoute.AudioOnlyListen -> AudioOnlyListenScreen(
                                    vocab = vocab,
                                    supportLanguage = settings.supportLanguage,
                                    onBack = { subRoute = null },
                                    onSpeak = { text, spd -> viewModel.speakGerman(text, spd) },
                                    onRecordMinutes = viewModel::recordQuickPracticeMinutes,
                                )
                                SubRoute.NativeReview -> NativeReviewScreen(
                                    supportLanguage = settings.supportLanguage,
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                    onRecordMinutes = viewModel::recordQuickPracticeMinutes,
                                )
                                SubRoute.CultureTips -> CultureTipsScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                    onSavePhrase = { german, _, _ -> viewModel.addCustomWordCard(german) },
                                )
                                SubRoute.StudyPlan -> StudyPlanScreen(
                                    onBack = { subRoute = null },
                                    onRecordMinutes = viewModel::recordQuickPracticeMinutes,
                                )
                                SubRoute.TopicSprints -> TopicSprintsScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                    onRecordMinutes = viewModel::recordQuickPracticeMinutes,
                                )
                                SubRoute.MinimalPairs -> MinimalPairsScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { text, spd -> viewModel.speakGerman(text, spd) },
                                    onRecordMinutes = viewModel::recordQuickPracticeMinutes,
                                )
                                SubRoute.ClozeCards -> ClozeCardsScreen(
                                    vocab = vocab,
                                    supportLanguage = settings.supportLanguage,
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                    onRecordMinutes = viewModel::recordQuickPracticeMinutes,
                                )
                                SubRoute.WeakWordsCram -> WeakWordsCramScreen(
                                    flashcards = flashcards,
                                    supportLanguage = settings.supportLanguage,
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                    onRecordMinutes = viewModel::recordQuickPracticeMinutes,
                                )
                                SubRoute.LingqReader -> LingQReaderScreen(
                                    vocab = vocab,
                                    supportLanguage = settings.supportLanguage,
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                    onAddCustomWordCard = viewModel::addCustomWordCard,
                                    onRecordMinutes = viewModel::recordQuickPracticeMinutes,
                                )
                                SubRoute.ParallelReader -> ParallelReaderScreen(
                                    supportLanguage = settings.supportLanguage,
                                    onBack = { subRoute = null },
                                    onSpeak = { text, spd -> viewModel.speakGerman(text, spd) },
                                    onRecordMinutes = viewModel::recordQuickPracticeMinutes,
                                )
                                SubRoute.CommuteAudio -> CommuteAudioDrillScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { text, spd -> viewModel.speakGerman(text, spd) },
                                    onRecordMinutes = viewModel::recordQuickPracticeMinutes,
                                )
                                SubRoute.FrequencyCloze -> FrequencyClozeScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                    onRecordMinutes = viewModel::recordQuickPracticeMinutes,
                                )
                                SubRoute.StreetGerman -> StreetGermanScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                )
                                SubRoute.LiteralBreakdown -> LiteralBreakdownScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                )
                                SubRoute.PictureImmersion -> PictureImmersionScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                    onRecordMinutes = viewModel::recordQuickPracticeMinutes,
                                )
                                SubRoute.CorrectionJournal -> CorrectionJournalScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                    onRecordMinutes = viewModel::recordQuickPracticeMinutes,
                                )
                                SubRoute.StudyAnalytics -> StudyAnalyticsScreen(
                                    activity = activity,
                                    flashcards = flashcards,
                                    streakDays = streakDays,
                                    onBack = { subRoute = null },
                                )
                                SubRoute.RootFamilies -> RootFamilyScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                    onAddCustomWordCard = viewModel::addCustomWordCard,
                                )
                                SubRoute.DialectTrainer -> DialectTrainerScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                )
                                SubRoute.UmlautTyping -> UmlautTypingTestScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                    onRecordMinutes = viewModel::recordQuickPracticeMinutes,
                                )
                                SubRoute.LetterBuilder -> LetterBuilderScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                )
                                SubRoute.Wechselpraepositionen -> WechselpraepositionenScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                )
                                SubRoute.AdjectiveEndings -> AdjectiveEndingsScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                )
                                SubRoute.CitizenshipTest -> CitizenshipTestScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                )
                                SubRoute.PomodoroTimer -> PomodoroTimerScreen(
                                    onBack = { subRoute = null },
                                    onRecordMinutes = viewModel::recordQuickPracticeMinutes,
                                )
                                SubRoute.KompositaSplitter -> KompositaSplitterScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                )
                                SubRoute.FalseFriends -> FalseFriendsScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                )
                                SubRoute.BackupRestore -> BackupRestoreScreen(
                                    onBack = { subRoute = null },
                                )
                                SubRoute.VerbPrefixes -> VerbPrefixScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                )
                                SubRoute.AudioPodcast -> AudioPodcastModeScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { text, spd -> viewModel.speakGerman(text, spd) },
                                    onRecordMinutes = viewModel::recordQuickPracticeMinutes,
                                )
                                SubRoute.ShadowingLoop -> ShadowingLoopScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { text, spd -> viewModel.speakGerman(text, spd) },
                                )
                                SubRoute.PluralTrainer -> PluralTrainerScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                )
                                SubRoute.NDeklinationStudio -> NDeklinationScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                )
                                SubRoute.KonjunktivStudio -> KonjunktivStudioScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                )
                                SubRoute.PassivVoice -> PassivVoiceScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                )
                                SubRoute.ConnectorBank -> ConnectorBankScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                )
                                SubRoute.Idioms -> IdiomsScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                )
                                SubRoute.BureaucracyGuide -> BureaucracyGuideScreen(
                                    onBack = { subRoute = null },
                                )
                                SubRoute.Mnemonics -> MnemonicsScreen(
                                    onBack = { subRoute = null },
                                )
                                SubRoute.DeskFlashcard -> DeskFlashcardScreen(
                                    vocab = vocab,
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                )
                                SubRoute.VoiceFlashcards -> VoiceFlashcardsScreen(
                                    vocab = vocab,
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                )
                                SubRoute.CheatSheetPdf -> CheatSheetPdfScreen(
                                    onBack = { subRoute = null },
                                )
                                SubRoute.ReflexiveVerbs -> ReflexiveVerbsScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                )
                                SubRoute.ModalParticles -> ModalParticlesScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                )
                                SubRoute.SieVsDu -> SieVsDuScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                )
                                SubRoute.RelativeClauses -> RelativeClausesScreen(
                                    onBack = { subRoute = null },
                                    onSpeak = { viewModel.speakGerman(it) },
                                )
                                SubRoute.GlobalSearch -> GlobalSearchScreen(
                                    lessons = lessons,
                                    vocab = vocab,
                                    grammarTopics = grammar,
                                    toolShortcuts = remember {
                                        listOf(
                                            GlobalToolShortcut("s_flash", "Flashcards", "SM-2 spaced repetition", "anki cards review") { subRoute = SubRoute.Flashcards },
                                            GlobalToolShortcut("s_lingq", "Word-Status Reader", "LingQ highlighting", "read new learning known") { subRoute = SubRoute.LingqReader },
                                            GlobalToolShortcut("s_par", "Parallel Reader", "Dual-language karaoke", "beelinguapp side by side") { subRoute = SubRoute.ParallelReader },
                                            GlobalToolShortcut("s_komp", "Compound Word Splitter", "Komposita gender finder", "split long words der die das") { subRoute = SubRoute.KompositaSplitter },
                                            GlobalToolShortcut("s_letter", "Official Letter Builder", "Kündigung, sick note", "brief email formal") { subRoute = SubRoute.LetterBuilder },
                                            GlobalToolShortcut("s_prep", "Prepositions & Cases", "Wo/Wohin Dativ Akkusativ", "wechselpräpositionen verb") { subRoute = SubRoute.Wechselpraepositionen },
                                            GlobalToolShortcut("s_adj", "Adjective Ending Decoder", "der / ein / zero tables", "declension endings") { subRoute = SubRoute.AdjectiveEndings },
                                            GlobalToolShortcut("s_cit", "Leben in Deutschland", "Citizenship test quiz", "einbürgerung politics") { subRoute = SubRoute.CitizenshipTest },
                                            GlobalToolShortcut("s_pomo", "Focus / Pomodoro Timer", "25/5 focus sessions", "timer study minutes") { subRoute = SubRoute.PomodoroTimer },
                                            GlobalToolShortcut("s_backup", "Backup & Daily Quiz Push", "JSON export + notification quiz", "restore export push") { subRoute = SubRoute.BackupRestore },
                                            GlobalToolShortcut("s_pref", "Verb Prefix Trainer", "Separable vs inseparable", "ab an auf be ver") { subRoute = SubRoute.VerbPrefixes },
                                            GlobalToolShortcut("s_ff", "False Friends & Traps", "bekommen, aktuell, kennen/wissen", "confusable lookalikes") { subRoute = SubRoute.FalseFriends },
                                            GlobalToolShortcut("s_pod", "Audio Podcast Mode", "Hands-free sentence playlist", "tts listen sleep") { subRoute = SubRoute.AudioPodcast },
                                            GlobalToolShortcut("s_shad", "Shadowing A-B Loop", "Repeat phrases with pause", "shadowing speaking echo") { subRoute = SubRoute.ShadowingLoop },
                                            GlobalToolShortcut("s_plur", "Plural Rule Trainer", "5 plural patterns & quiz", "plural umlaut endings") { subRoute = SubRoute.PluralTrainer },
                                            GlobalToolShortcut("s_ndek", "N-Deklination Lab", "Weak masculine nouns", "n deklination den dem des") { subRoute = SubRoute.NDeklinationStudio },
                                            GlobalToolShortcut("s_konj", "Konjunktiv I & II Studio", "Polite wishes & news speech", "wäre hätte würde") { subRoute = SubRoute.KonjunktivStudio },
                                            GlobalToolShortcut("s_pass", "Passiv Voice Builder", "Vorgangs vs Zustandspassiv", "werden sein participle") { subRoute = SubRoute.PassivVoice },
                                            GlobalToolShortcut("s_conn", "Essay Connectors", "B1-C2 transitions", "obwohl trotzdem je desto") { subRoute = SubRoute.ConnectorBank },
                                            GlobalToolShortcut("s_idiom", "Idioms & Proverbs", "Redewendungen literal vs real", "slang sayings") { subRoute = SubRoute.Idioms },
                                            GlobalToolShortcut("s_bur", "Holidays & Bureaucracy", "Anmeldung, Rundfunk, rules", "germany paperwork guide") { subRoute = SubRoute.BureaucracyGuide },
                                            GlobalToolShortcut("s_mnem", "Memory Palace Notes", "Custom word mnemonics", "memory hooks associations") { subRoute = SubRoute.Mnemonics },
                                            GlobalToolShortcut("s_desk", "OLED Desk Flashcard", "Pure black bedside flip", "night amoled ambient") { subRoute = SubRoute.DeskFlashcard },
                                            GlobalToolShortcut("s_vfc", "Voice Flashcards", "Hands-free mic review", "voice speak zeigen gut leicht") { subRoute = SubRoute.VoiceFlashcards },
                                            GlobalToolShortcut("s_pdf", "Cheat Sheet PDF", "Print A4 grammar summary", "export pdf printable") { subRoute = SubRoute.CheatSheetPdf },
                                            GlobalToolShortcut("s_refl", "Reflexive Verbs & sich", "Akkusativ vs Dativ sich", "mich mir dich dir reflexive") { subRoute = SubRoute.ReflexiveVerbs },
                                            GlobalToolShortcut("s_part", "Modal Particles Lab", "mal, doch, halt, eben, ja", "particles natural spoken") { subRoute = SubRoute.ModalParticles },
                                            GlobalToolShortcut("s_siedu", "Polite Sie vs. Warm Du", "Formal vs casual switcher", "sie du formal informal") { subRoute = SubRoute.SieVsDu },
                                            GlobalToolShortcut("s_rel", "Relative Clauses", "Relativsätze & word order", "der den dem deren dessen") { subRoute = SubRoute.RelativeClauses },
                                        )
                                    },
                                    onBack = { subRoute = null },
                                    onOpenLesson = { subRoute = SubRoute.Lesson(it) },
                                    onOpenGrammar = { subRoute = SubRoute.Grammar },
                                    onSpeak = { viewModel.speakGerman(it) },
                                )
                                SubRoute.ListeningSpeakingTest -> ListeningSpeakingTestScreen(
                                    settings = settings,
                                    onBack = { subRoute = null },
                                    onSpeak = { text, spd -> viewModel.speakGerman(text, spd) },
                                    onRecordAttempt = { board, level, skill, score, total, durationSec ->
                                        viewModel.recordExamAttempt(
                                            board = board,
                                            level = com.example.core.CefrLevel.fromCode(level),
                                            skill = skill,
                                            score = score,
                                            total = total,
                                            durationSec = durationSec,
                                        )
                                    },
                                )
                                is SubRoute.MediaPlayer -> MediaPlayerScreen(
                                    itemId = active.itemId,
                                    initialTitle = active.title,
                                    initialMediaUrl = active.mediaUrl,
                                    initialSubtitle = active.subtitle,
                                    initialLicenseNote = active.licenseNote,
                                    initialSubtitlePath = active.subtitlePath,
                                    startFullscreen = active.startFullscreen,
                                    supportLanguage = settings.supportLanguage,
                                    vocab = vocab,
                                    onSpeak = { viewModel.speakGerman(it) },
                                    onAddFlashcard = viewModel::addWordToFlashcards,
                                    onAddCustomWordCard = viewModel::addCustomWordCard,
                                    onAttachSubtitle = viewModel::attachSubtitleToMedia,
                                    onBack = { subRoute = null },
                                )
                                null -> when (currentTab) {
                                    MainTab.HOME -> HomeScreen(
                                        onOpenCourses = { subRoute = SubRoute.OfficialMaterials() },
                                        settings = settings,
                                        isOnline = isOnline,
                                        lessons = lessons,
                                        vocab = vocab,
                                        flashcards = flashcards,
                                        activity = activity,
                                        downloads = downloads,
                                        streakDays = streakDays,
                                        onOpenLesson = { subRoute = SubRoute.Lesson(it) },
                                        onOpenFlashcards = { subRoute = SubRoute.Flashcards },
                                        onOpenPronunciation = { subRoute = SubRoute.Pronunciation },
                                        onOpenAiTutor = { subRoute = SubRoute.AiTutor },
                                        onOpenDownloads = { viewModel.refreshStorageSummary(); subRoute = SubRoute.Downloads() },
                                        onOpenVideoCatalog = { viewModel.refreshBundledSubtitles(); subRoute = SubRoute.VideoCatalog },
                                        onOpenDrills = { subRoute = SubRoute.Drills },
                                        onOpenReader = { subRoute = SubRoute.GradedReader },
                                        onOpenLearn = { currentTab = MainTab.LEARN },
                                        onOpenGlobalSearch = { subRoute = SubRoute.GlobalSearch },
                                        onSpeak = { viewModel.speakGerman(it) },
                                        onCycleTheme = {
                                            val next = when (settings.themeMode) {
                                                ThemeMode.SYSTEM -> ThemeMode.LIGHT
                                                ThemeMode.LIGHT -> ThemeMode.DARK
                                                ThemeMode.DARK -> ThemeMode.BLACK
                                                ThemeMode.BLACK -> ThemeMode.LIGHT
                                            }
                                            viewModel.setThemeMode(next)
                                        },
                                    )
                                    MainTab.LEARN -> LearnScreen(
                                        settings = settings,
                                        lessons = lessons,
                                        onOpenLesson = { subRoute = SubRoute.Lesson(it) },
                                        onOpenGrammar = { subRoute = SubRoute.Grammar },
                                        onOpenListeningReading = { subRoute = SubRoute.ListeningReading },
                                        onSpeak = { viewModel.speakGerman(it) },
                                        onOpenCourseDownloads = {
                                            viewModel.refreshStorageSummary()
                                            subRoute = SubRoute.Downloads(initialFilter = "course")
                                        },
                                        selectedUnitFocus = learnFocusUnitIndex,
                                        onClearUnitFocus = { learnFocusUnitIndex = null },
                                    )
                                    MainTab.PRACTICE -> PracticeHubScreen(
                                        dueCardsCount = dueCardsCount,
                                        downloadedMediaCount = downloads.count { it.category == "media_pack" && it.status == "completed" && it.localPath.isNotBlank() },
                                        supportLanguage = settings.supportLanguage,
                                        onOpenVideoCatalog = { viewModel.refreshBundledSubtitles(); subRoute = SubRoute.VideoCatalog },
                                        onOpenDrills = { subRoute = SubRoute.Drills },
                                        onOpenReader = { subRoute = SubRoute.GradedReader },
                                        onOpenCheatSheet = { showCheatSheet = true },
                                        onOpenFlashcards = { subRoute = SubRoute.Flashcards },
                                        onOpenPronunciation = { subRoute = SubRoute.Pronunciation },
                                        onOpenAiTutor = { subRoute = SubRoute.AiTutor },
                                        onOpenWriting = { subRoute = SubRoute.Writing },
                                        onOpenExams = { subRoute = SubRoute.Exams },
                                        onOpenListeningSpeakingTest = { subRoute = SubRoute.ListeningSpeakingTest },
                                        onOpenNewsReader = { subRoute = SubRoute.GermanNews },
                                        onOpenCertificateExam = { subRoute = SubRoute.FullCertificateExam },
                                        onOpenDictationTrainer = { subRoute = SubRoute.DictationTrainer },
                                        onOpenConjugationTrainer = { subRoute = SubRoute.ConjugationTrainer },
                                        onOpenPlacementTest = { subRoute = SubRoute.PlacementTest },
                                        onOpenArticleGame = { subRoute = SubRoute.ArticleGenderGame },
                                        onOpenSentenceBuilder = { subRoute = SubRoute.SentenceBuilder },
                                        onOpenNumbersTrainer = { subRoute = SubRoute.NumbersTimeTrainer },
                                        onOpenBranchingStory = { subRoute = SubRoute.BranchingStory },
                                        onOpenAudiobooks = { subRoute = SubRoute.Audiobooks },
                                        onOpenPhrasebook = { subRoute = SubRoute.Phrasebook },
                                        onOpenCustomDecks = { subRoute = SubRoute.CustomDecks },
                                        onOpenMistakeNotebook = { subRoute = SubRoute.MistakeNotebook },
                                        onOpenDailyQuestsPath = { subRoute = SubRoute.DailyQuestsPath },
                                        onOpenMatchMadness = { subRoute = SubRoute.MatchMadness },
                                        onOpenAudioOnlyListen = { subRoute = SubRoute.AudioOnlyListen },
                                        onOpenNativeReview = { subRoute = SubRoute.NativeReview },
                                        onOpenCultureTips = { subRoute = SubRoute.CultureTips },
                                        onOpenStudyPlan = { subRoute = SubRoute.StudyPlan },
                                        onOpenTopicSprints = { subRoute = SubRoute.TopicSprints },
                                        onOpenMinimalPairs = { subRoute = SubRoute.MinimalPairs },
                                        onOpenClozeCards = { subRoute = SubRoute.ClozeCards },
                                        onOpenWeakWordsCram = { subRoute = SubRoute.WeakWordsCram },
                                        onOpenLingqReader = { subRoute = SubRoute.LingqReader },
                                        onOpenParallelReader = { subRoute = SubRoute.ParallelReader },
                                        onOpenCommuteAudio = { subRoute = SubRoute.CommuteAudio },
                                        onOpenFrequencyCloze = { subRoute = SubRoute.FrequencyCloze },
                                        onOpenStreetGerman = { subRoute = SubRoute.StreetGerman },
                                        onOpenLiteralBreakdown = { subRoute = SubRoute.LiteralBreakdown },
                                        onOpenPictureImmersion = { subRoute = SubRoute.PictureImmersion },
                                        onOpenCorrectionJournal = { subRoute = SubRoute.CorrectionJournal },
                                        onOpenStudyAnalytics = { subRoute = SubRoute.StudyAnalytics },
                                        onOpenRootFamilies = { subRoute = SubRoute.RootFamilies },
                                        onOpenDialectTrainer = { subRoute = SubRoute.DialectTrainer },
                                        onOpenUmlautTyping = { subRoute = SubRoute.UmlautTyping },
                                        onOpenLetterBuilder = { subRoute = SubRoute.LetterBuilder },
                                        onOpenWechselpraepositionen = { subRoute = SubRoute.Wechselpraepositionen },
                                        onOpenAdjectiveEndings = { subRoute = SubRoute.AdjectiveEndings },
                                        onOpenCitizenshipTest = { subRoute = SubRoute.CitizenshipTest },
                                        onOpenGlobalSearch = { subRoute = SubRoute.GlobalSearch },
                                        onOpenPomodoroTimer = { subRoute = SubRoute.PomodoroTimer },
                                        onOpenKompositaSplitter = { subRoute = SubRoute.KompositaSplitter },
                                        onOpenFalseFriends = { subRoute = SubRoute.FalseFriends },
                                        onOpenBackupRestore = { subRoute = SubRoute.BackupRestore },
                                        onOpenVerbPrefixes = { subRoute = SubRoute.VerbPrefixes },
                                        onOpenAudioPodcast = { subRoute = SubRoute.AudioPodcast },
                                        onOpenShadowingLoop = { subRoute = SubRoute.ShadowingLoop },
                                        onOpenPluralTrainer = { subRoute = SubRoute.PluralTrainer },
                                        onOpenNDeklination = { subRoute = SubRoute.NDeklinationStudio },
                                        onOpenKonjunktiv = { subRoute = SubRoute.KonjunktivStudio },
                                        onOpenPassivVoice = { subRoute = SubRoute.PassivVoice },
                                        onOpenConnectors = { subRoute = SubRoute.ConnectorBank },
                                        onOpenIdioms = { subRoute = SubRoute.Idioms },
                                        onOpenBureaucracy = { subRoute = SubRoute.BureaucracyGuide },
                                        onOpenMnemonics = { subRoute = SubRoute.Mnemonics },
                                        onOpenDeskFlashcard = { subRoute = SubRoute.DeskFlashcard },
                                        onOpenVoiceFlashcards = { subRoute = SubRoute.VoiceFlashcards },
                                        onOpenCheatSheetPdf = { subRoute = SubRoute.CheatSheetPdf },
                                        onOpenReflexiveVerbs = { subRoute = SubRoute.ReflexiveVerbs },
                                        onOpenModalParticles = { subRoute = SubRoute.ModalParticles },
                                        onOpenSieVsDu = { subRoute = SubRoute.SieVsDu },
                                        onOpenRelativeClauses = { subRoute = SubRoute.RelativeClauses },
                                    )
                                    MainTab.DW -> DwCoursesScreen(
                                        resources = dwResources,
                                        researchItems = research,
                                        settings = settings,
                                        onToggleBookmark = viewModel::toggleDwBookmark,
                                        onToggleCompleted = viewModel::toggleDwCompleted,
                                        downloads = downloads,
                                        onInstallCoursePack = viewModel::startOrResumeDownload,
                                        onOpenLearn = {
                                            learnFocusUnitIndex = null
                                            currentTab = MainTab.LEARN
                                        },
                                        onPlayMedia = { t, u, s, l ->
                                            val match = downloads.firstOrNull { it.localPath == u || (t.isNotBlank() && it.title == t) }
                                            val id = match?.id.orEmpty()
                                            val subPath = if (id.isNotBlank()) viewModel.findSubtitlePath(id, u) else ""
                                            subRoute = SubRoute.MediaPlayer(
                                                itemId = id,
                                                title = t,
                                                mediaUrl = u,
                                                subtitle = s,
                                                licenseNote = l,
                                                subtitlePath = subPath,
                                                startFullscreen = false,
                                            )
                                        },
                                        onOpenDownloadsMedia = {
                                            viewModel.refreshStorageSummary()
                                            subRoute = SubRoute.Downloads(initialFilter = "media")
                                        },
                                        lessons = lessons,
                                        onOpenLesson = { subRoute = SubRoute.Lesson(it) },
                                        onOpenTrack = { unitIdx ->
                                            learnFocusUnitIndex = unitIdx
                                            currentTab = MainTab.LEARN
                                        },
                                        onInstallAndOpenPack = { packId ->
                                            viewModel.ensureCoursePackInstalled(packId) { readyLessonId ->
                                                if (!readyLessonId.isNullOrBlank()) {
                                                    subRoute = SubRoute.Lesson(readyLessonId)
                                                }
                                            }
                                        },
                                    )
                                    MainTab.PROFILE -> ProfileSettingsScreen(
                                        settings = settings,
                                        lessons = lessons,
                                        vocab = vocab,
                                        flashcards = flashcards,
                                        examAttempts = examAttempts,
                                        writingSubmissions = writingSubs,
                                        downloads = downloads,
                                        activity = activity,
                                        achievements = achievements,
                                        streakDays = streakDays,
                                        onOpenVocabVault = { subRoute = SubRoute.VocabVault },
                                        onOpenDownloads = { viewModel.refreshStorageSummary(); subRoute = SubRoute.Downloads() },
                                        onOpenMediaPlayer = { subRoute = SubRoute.MediaPlayer() },
                                        onOpenPlacementTest = { subRoute = SubRoute.PlacementTest },
                                        onOpenMistakeNotebook = { subRoute = SubRoute.MistakeNotebook },
                                        onUiLangChange = viewModel::setUiLanguage,
                                        onSupportLangChange = viewModel::setSupportLanguage,
                                        onLevelChange = viewModel::setCurrentLevel,
                                        onThemeChange = viewModel::setThemeMode,
                                        onAudioSpeedChange = viewModel::setAudioSpeed,
                                        onRegionChange = viewModel::setGermanRegion,
                                        onDailyGoalsChange = viewModel::setDailyGoals,
                                        onOfflineOnlyChange = viewModel::setOfflineModeOnly,
                                        onWifiOnlyChange = viewModel::setWifiOnlyDownloads,
                                        onSetDownloadFolder = viewModel::setDownloadFolder,
                                        onResetDownloadFolder = viewModel::resetDownloadFolder,
                                        onAiProviderChange = viewModel::setPreferredAiProvider,
                                        onSaveProviderConfig = viewModel::setProviderConfig,
                                        onTestAiConnection = viewModel::testAiConnection,
                                        onSaveApiKey = viewModel::saveApiKey,
                                        hasApiKey = viewModel::hasApiKey,
                                        onDeleteApiKey = viewModel::deleteApiKey,
                                        buildBackupJson = viewModel::buildBackupJson,
                                        onRestoreJson = viewModel::restoreFromJson,
                                        onClearAllData = viewModel::clearPersonalProgressAndData,
                                        cloudSyncBusy = cloudSyncBusy,
                                        cloudSyncStatus = cloudSyncStatus,
                                        onSetCloudStatus = viewModel::setCloudStatusMessage,
                                        onSyncProfileToCloud = viewModel::syncProfileToCloud,
                                        onUploadCloudBackup = viewModel::uploadCloudBackup,
                                        onRestoreCloudBackup = viewModel::restoreCloudBackup,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
