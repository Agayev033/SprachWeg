package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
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
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PracticeHubScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.PronunciationScreen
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
    data object Downloads : SubRoute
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
                contentWindowInsets = WindowInsets.safeDrawing,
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
                                    uiState = aiUiState,
                                    onBack = { subRoute = null },
                                    onScenarioChange = viewModel::setScenario,
                                    onProviderChange = viewModel::setPreferredAiProvider,
                                    onSendMessage = viewModel::sendTutorMessage,
                                    onClearChat = viewModel::clearAiChat,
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
                                    onBack = { subRoute = null },
                                    onRecordAttempt = viewModel::recordExamAttempt,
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
                                SubRoute.Downloads -> DownloadsStorageScreen(
                                    items = downloads,
                                    storage = storageSummary,
                                    settings = settings,
                                    onBack = { subRoute = null },
                                    onWifiOnlyChange = viewModel::setWifiOnlyDownloads,
                                    onStartOrResume = viewModel::startOrResumeDownload,
                                    onPause = viewModel::pauseDownload,
                                    onDelete = viewModel::deleteDownload,
                                    onImportGguf = viewModel::importLocalGguf,
                                    onSelectActiveGguf = viewModel::setActiveGgufModel,
                                    inspectGguf = viewModel::inspectGgufStatus,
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
                                        onOpenDownloads = { viewModel.refreshStorageSummary(); subRoute = SubRoute.Downloads },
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
                                    )
                                    MainTab.PRACTICE -> PracticeHubScreen(
                                        dueCardsCount = dueCardsCount,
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
                                    )
                                    MainTab.PROFILE -> ProfileSettingsScreen(
                                        settings = settings,
                                        lessons = lessons,
                                        vocab = vocab,
                                        activity = activity,
                                        achievements = achievements,
                                        streakDays = streakDays,
                                        onOpenVocabVault = { subRoute = SubRoute.VocabVault },
                                        onOpenDownloads = { viewModel.refreshStorageSummary(); subRoute = SubRoute.Downloads },
                                        onUiLangChange = viewModel::setUiLanguage,
                                        onSupportLangChange = viewModel::setSupportLanguage,
                                        onLevelChange = viewModel::setCurrentLevel,
                                        onThemeChange = viewModel::setThemeMode,
                                        onAudioSpeedChange = viewModel::setAudioSpeed,
                                        onRegionChange = viewModel::setGermanRegion,
                                        onOfflineOnlyChange = viewModel::setOfflineModeOnly,
                                        onWifiOnlyChange = viewModel::setWifiOnlyDownloads,
                                        onAiProviderChange = viewModel::setPreferredAiProvider,
                                        onSaveCustomEndpoint = viewModel::setCustomEndpoint,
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
