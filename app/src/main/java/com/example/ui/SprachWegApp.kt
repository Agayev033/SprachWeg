package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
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
import com.example.core.stringsFor
import com.example.ui.screens.AiTutorScreen
import com.example.ui.screens.DownloadsStorageScreen
import com.example.ui.screens.DwCoursesScreen
import com.example.ui.screens.ExamPrepScreen
import com.example.ui.screens.FlashcardsScreen
import com.example.ui.screens.GrammarCenterScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.screens.LessonPlayerScreen
import com.example.ui.screens.ListeningReadingScreen
import com.example.ui.screens.MediaPlayerScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PracticeHubScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.PronunciationScreen
import com.example.ui.screens.VideoCatalogScreen
import com.example.ui.screens.VocabVaultScreen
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

    val appStrings = remember(settings.uiLanguage) { stringsFor(settings.uiLanguage) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMsg) {
        statusMsg?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
        }
    }

    CompositionLocalProvider(LocalAppStrings provides appStrings) {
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
        val streakDays = remember(activity) { viewModel.computeStreak(activity) }
        val dueCardsCount = remember(flashcards) {
            val now = System.currentTimeMillis()
            flashcards.count { it.nextReviewAt <= now }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail && subRoute == null) {
                        NavigationBar {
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
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail && subRoute == null) {
                        NavigationRail {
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
                                is SubRoute.Downloads -> DownloadsStorageScreen(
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
                                is SubRoute.MediaPlayer -> MediaPlayerScreen(
                                    itemId = active.itemId,
                                    initialTitle = active.title,
                                    initialMediaUrl = active.mediaUrl,
                                    initialSubtitle = active.subtitle,
                                    initialLicenseNote = active.licenseNote,
                                    initialSubtitlePath = active.subtitlePath,
                                    startFullscreen = active.startFullscreen,
                                    supportLanguage = settings.supportLanguage,
                                    onAttachSubtitle = viewModel::attachSubtitleToMedia,
                                    onBack = { subRoute = null },
                                )
                                null -> when (currentTab) {
                                    MainTab.HOME -> HomeScreen(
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
                                        onOpenLearn = { currentTab = MainTab.LEARN },
                                        onSpeak = { viewModel.speakGerman(it) },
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
                                    )
                                    MainTab.PRACTICE -> PracticeHubScreen(
                                        dueCardsCount = dueCardsCount,
                                        downloadedMediaCount = downloads.count { it.category == "media_pack" && it.status == "completed" && it.localPath.isNotBlank() },
                                        supportLanguage = settings.supportLanguage,
                                        onOpenVideoCatalog = { viewModel.refreshBundledSubtitles(); subRoute = SubRoute.VideoCatalog },
                                        onOpenFlashcards = { subRoute = SubRoute.Flashcards },
                                        onOpenPronunciation = { subRoute = SubRoute.Pronunciation },
                                        onOpenAiTutor = { subRoute = SubRoute.AiTutor },
                                        onOpenWriting = { subRoute = SubRoute.Writing },
                                        onOpenExams = { subRoute = SubRoute.Exams },
                                    )
                                    MainTab.DW -> DwCoursesScreen(
                                        resources = dwResources,
                                        researchItems = research,
                                        settings = settings,
                                        onToggleBookmark = viewModel::toggleDwBookmark,
                                        onToggleCompleted = viewModel::toggleDwCompleted,
                                        downloads = downloads,
                                        onInstallCoursePack = viewModel::startOrResumeDownload,
                                        onOpenLearn = { currentTab = MainTab.LEARN },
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
