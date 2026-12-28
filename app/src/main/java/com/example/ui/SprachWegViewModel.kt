package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.AiProviderType
import com.example.core.AppContainer
import com.example.core.CefrLevel
import com.example.core.SupportLanguage
import com.example.core.ThemeMode
import com.example.core.UiLanguage
import com.example.data.ai.AiProviderCatalog
import com.example.data.ai.AiTutorScenarios
import com.example.data.ai.ConnectionTestResult
import com.example.data.ai.GgufRuntimeStatus
import com.example.data.anki.AnkiTextCodec
import com.example.data.books.BookSearchSource
import com.example.data.books.DownloadedBookMeta
import com.example.data.books.GermanBook
import com.example.data.database.AchievementEntity
import com.example.data.database.AiMessageEntity
import com.example.data.database.DailyActivityEntity
import com.example.data.database.DownloadItemEntity
import com.example.data.database.DwResourceEntity
import com.example.data.database.ExamAttemptEntity
import com.example.data.database.FlashcardEntity
import com.example.data.database.GrammarTopicEntity
import com.example.data.database.LessonEntity
import com.example.data.database.ListeningReadingEntity
import com.example.data.database.ResearchItemEntity
import com.example.data.database.ReviewLogEntity
import com.example.data.database.UserVocabListEntity
import com.example.data.database.VocabEntry
import com.example.data.database.WritingSubmissionEntity
import com.example.data.downloads.StorageSummary
import com.example.data.exams.ExamQuestionItem
import com.example.data.exams.SeedExamBank
import com.example.data.preferences.UserSettings
import com.example.data.seed.DatabaseSeeder
import com.example.data.seed.SeedFlashcardDecks
import com.example.domain.pronunciation.PronunciationAnalyzer
import com.example.domain.pronunciation.PronunciationReport
import com.example.domain.sm2.ReviewRating
import com.example.domain.sm2.Sm2Scheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AiChatUiState {
    data object Idle : AiChatUiState
    data object Loading : AiChatUiState
    data class Streaming(val partialText: String) : AiChatUiState
    data class Error(val message: String) : AiChatUiState
}

class SprachWegViewModel(val container: AppContainer) : ViewModel() {

    private val db = container.database

    val settings: StateFlow<UserSettings> = container.prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    val isOnline: StateFlow<Boolean> = container.networkMonitor.isOnline

    val vocabEntries: StateFlow<List<VocabEntry>> = db.vocabDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vocabLists: StateFlow<List<UserVocabListEntity>> = db.vocabDao().observeLists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lessons: StateFlow<List<LessonEntity>> = db.lessonDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val grammarTopics: StateFlow<List<GrammarTopicEntity>> = db.grammarDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allFlashcards: StateFlow<List<FlashcardEntity>> = db.flashcardDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dwResources: StateFlow<List<DwResourceEntity>> = db.dwDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadItems: StateFlow<List<DownloadItemEntity>> = db.downloadDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mediaItems: StateFlow<List<ListeningReadingEntity>> = db.mediaContentDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val examAttempts: StateFlow<List<ExamAttemptEntity>> = db.practiceRecordsDao().observeExamAttempts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val writingSubmissions: StateFlow<List<WritingSubmissionEntity>> = db.practiceRecordsDao().observeWritingSubmissions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentActivity: StateFlow<List<DailyActivityEntity>> = db.progressDao().observeRecentActivity()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val achievements: StateFlow<List<AchievementEntity>> = db.progressDao().observeAchievements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val researchItems: StateFlow<List<ResearchItemEntity>> = db.progressDao().observeResearchItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reviewLogs: StateFlow<List<ReviewLogEntity>> = db.flashcardDao().observeRecentLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedScenario = MutableStateFlow("Everyday Conversation")
    val selectedScenario: StateFlow<String> = _selectedScenario.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val aiMessages: StateFlow<List<AiMessageEntity>> = _selectedScenario
        .flatMapLatest { scenario ->
            db.practiceRecordsDao().observeMessages(AiTutorScenarios.byId(scenario).sessionId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _examQuestions = MutableStateFlow<List<ExamQuestionItem>>(SeedExamBank.builtInCoreQuestions)
    val examQuestions: StateFlow<List<ExamQuestionItem>> = _examQuestions.asStateFlow()

    private val _aiUiState = MutableStateFlow<AiChatUiState>(AiChatUiState.Idle)
    val aiUiState: StateFlow<AiChatUiState> = _aiUiState.asStateFlow()

    private val _writingFeedback = MutableStateFlow<String?>(null)
    val writingFeedback: StateFlow<String?> = _writingFeedback.asStateFlow()

    private val _writingScore = MutableStateFlow<Int?>(null)
    val writingScore: StateFlow<Int?> = _writingScore.asStateFlow()

    private val _writingBusy = MutableStateFlow(false)
    val writingBusy: StateFlow<Boolean> = _writingBusy.asStateFlow()

    private val _pronunciationReport = MutableStateFlow<PronunciationReport?>(null)
    val pronunciationReport: StateFlow<PronunciationReport?> = _pronunciationReport.asStateFlow()

    private val _storageSummary = MutableStateFlow(container.downloadManager.computeStorageSummary())
    val storageSummary: StateFlow<StorageSummary> = _storageSummary.asStateFlow()

    private val _bundledSubtitles = MutableStateFlow<Map<String, String>>(emptyMap())
    val bundledSubtitles: StateFlow<Map<String, String>> = _bundledSubtitles.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _cloudSyncBusy = MutableStateFlow(false)
    val cloudSyncBusy: StateFlow<Boolean> = _cloudSyncBusy.asStateFlow()

    private val _cloudSyncStatus = MutableStateFlow<String?>(null)
    val cloudSyncStatus: StateFlow<String?> = _cloudSyncStatus.asStateFlow()

    private val _downloadedBooks = MutableStateFlow<List<DownloadedBookMeta>>(emptyList())
    val downloadedBooks: StateFlow<List<DownloadedBookMeta>> = _downloadedBooks.asStateFlow()

    private val _downloadingBookId = MutableStateFlow<String?>(null)
    val downloadingBookId: StateFlow<String?> = _downloadingBookId.asStateFlow()

    private val _bookSearchResults = MutableStateFlow<List<GermanBook>>(emptyList())
    val bookSearchResults: StateFlow<List<GermanBook>> = _bookSearchResults.asStateFlow()

    private val _bookSearchBusy = MutableStateFlow(false)
    val bookSearchBusy: StateFlow<Boolean> = _bookSearchBusy.asStateFlow()

    private val _bookSearchError = MutableStateFlow<String?>(null)
    val bookSearchError: StateFlow<String?> = _bookSearchError.asStateFlow()

    private val _isSeeded = MutableStateFlow(false)
    val isSeeded: StateFlow<Boolean> = _isSeeded.asStateFlow()

    init {
        viewModelScope.launch {
            container.seeder.seedIfNeeded()
            _isSeeded.value = true
            refreshExamQuestions()
            refreshStorageSummary()
            refreshBundledSubtitles()
            refreshDownloadedBooks()
            syncAchievements()
        }
        viewModelScope.launch {
            settings.collect { s ->
                container.tts.applyLocale(s.germanRegionTag)
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun speakGerman(text: String, speedOverride: Float? = null) {
        container.tts.speak(text, speedOverride ?: settings.value.audioSpeed)
    }

    // --- Onboarding & Settings ---
    fun completeOnboarding(ui: UiLanguage, support: SupportLanguage, level: CefrLevel, minutes: Int) {
        viewModelScope.launch {
            container.prefs.completeOnboarding(ui, support, level, minutes)
        }
    }

    fun setUiLanguage(lang: UiLanguage) = viewModelScope.launch { container.prefs.setUiLanguage(lang, syncSupport = true) }
    fun setSupportLanguage(lang: SupportLanguage) = viewModelScope.launch { container.prefs.setSupportLanguage(lang) }
    fun setCurrentLevel(level: CefrLevel) = viewModelScope.launch { container.prefs.setCurrentLevel(level) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { container.prefs.setThemeMode(mode) }
    fun setAudioSpeed(speed: Float) = viewModelScope.launch { container.prefs.setAudioSpeed(speed) }
    fun setGermanRegion(tag: String) = viewModelScope.launch { container.prefs.setGermanRegion(tag) }
    fun setDailyGoals(min: Int, cards: Int) = viewModelScope.launch { container.prefs.setDailyGoals(min, cards) }
    fun setOfflineModeOnly(enabled: Boolean) = viewModelScope.launch { container.prefs.setOfflineModeOnly(enabled) }
    fun setWifiOnlyDownloads(enabled: Boolean) = viewModelScope.launch { container.prefs.setWifiOnlyDownloads(enabled) }
    fun setPreferredAiProvider(p: AiProviderType) = viewModelScope.launch {
        container.prefs.setPreferredAiProvider(p)
        _aiUiState.value = AiChatUiState.Idle
    }
    fun setCustomEndpoint(url: String, model: String) = viewModelScope.launch { container.prefs.setCustomEndpoint(url, model) }
    fun setProviderConfig(provider: AiProviderType, url: String, model: String) = viewModelScope.launch {
        container.prefs.setProviderConfig(provider, url, model)
        _statusMessage.value = "Saved ${provider.displayName} settings."
    }
    suspend fun testAiConnection(
        provider: AiProviderType,
        baseUrl: String,
        model: String,
        apiKeyOverride: String?,
    ): ConnectionTestResult = container.aiTutor.testConnection(
        provider = provider,
        settings = settings.value,
        isOnline = container.networkMonitor.checkCurrentlyOnline(),
        overrideBaseUrl = baseUrl,
        overrideModel = model,
        overrideApiKey = apiKeyOverride,
    )
    fun setActiveGgufModel(id: String) = viewModelScope.launch { container.prefs.setActiveGgufModel(id) }
    fun setMicPrivacyAccepted(accepted: Boolean) = viewModelScope.launch { container.prefs.setMicPrivacyAccepted(accepted) }

    fun setDownloadFolder(uri: Uri) = viewModelScope.launch {
        val label = com.example.data.downloads.DownloadFolderHelper.readableTreeLabel(uri)
        container.prefs.setDownloadFolder(uri.toString(), label)
        _statusMessage.value = "Download folder set to: $label"
    }

    fun resetDownloadFolder() = viewModelScope.launch {
        container.prefs.resetDownloadFolder()
        _statusMessage.value = com.example.core.Translations.now("Download folder reset to default app storage.")
    }

    fun saveApiKey(provider: AiProviderType, key: String) {
        container.secretVault.saveApiKey(provider, key)
        _statusMessage.value = "Encrypted API key saved for ${provider.displayName}."
    }

    fun hasApiKey(provider: AiProviderType): Boolean = container.secretVault.hasApiKey(provider)

    fun deleteApiKey(provider: AiProviderType) {
        container.secretVault.deleteApiKey(provider)
        _statusMessage.value = "Removed API key for ${provider.displayName}."
    }

    // --- Lessons ---
    fun saveLessonStep(lessonId: String, step: Int) {
        viewModelScope.launch { db.lessonDao().saveStep(lessonId, step) }
    }

    fun completeLesson(lessonId: String, score: Int, minutesSpent: Int = 5) {
        viewModelScope.launch {
            db.lessonDao().updateProgress(
                id = lessonId,
                completed = true,
                score = score,
                lastStep = 0,
                completedAt = System.currentTimeMillis(),
            )
            val xpEarned = (25 + (score / 5)).coerceIn(25, 50)
            runCatching {
                val gPrefs = com.example.data.extras.LearnerGamificationStore.prefs(container.appContext)
                com.example.data.extras.LearnerGamificationStore.awardActivityXp(gPrefs, xpEarned, "q_practice", xpEarned)
            }
            recordActivity(minutesDelta = minutesSpent, lessonsDelta = 1, wordsDelta = 4)
            syncAchievements()
            _statusMessage.value = "Lesson completed! Score: $score% · +$xpEarned XP"
        }
    }

    fun ensureCoursePackInstalled(packId: String, onReady: (String?) -> Unit = {}) {
        val pack = com.example.data.seed.SeedOfflineCoursePacks.packById(packId)
        if (pack == null) {
            onReady(null)
            return
        }
        viewModelScope.launch {
            db.vocabDao().insertAllIgnore(pack.vocab)
            db.lessonDao().insertAllIgnore(pack.lessons)
            db.downloadDao().updateState(
                id = packId,
                status = "completed",
                downloaded = pack.sizeBytes,
                total = pack.sizeBytes,
                localPath = "",
                error = "",
                updatedAt = System.currentTimeMillis(),
            )
            val all = db.lessonDao().getAllOnce()
            val target = com.example.data.seed.CourseCurriculumEngine.firstUncompletedInUnit(
                pack.lessons.firstOrNull()?.unitIndex ?: 10,
                all,
            ) ?: pack.lessons.firstOrNull()
            onReady(target?.id)
        }
    }

    // --- Vocabulary ---
    fun toggleVocabFavorite(id: String, current: Boolean) {
        viewModelScope.launch { db.vocabDao().setFavorite(id, !current) }
    }

    fun saveVocabNote(id: String, note: String) {
        viewModelScope.launch {
            db.vocabDao().setNote(id, note.trim())
            _statusMessage.value = com.example.core.Translations.now("Note saved locally.")
        }
    }

    fun assignVocabList(id: String, listName: String) {
        viewModelScope.launch { db.vocabDao().assignList(id, listName) }
    }

    fun createVocabList(name: String, desc: String = "") {
        if (name.isBlank()) return
        viewModelScope.launch {
            db.vocabDao().insertList(UserVocabListEntity(name = name.trim(), description = desc.trim()))
            _statusMessage.value = "Created list '${name.trim()}'."
        }
    }

    fun addWordToFlashcards(entry: VocabEntry) {
        viewModelScope.launch {
            val front = if (entry.article.isNotBlank()) "${entry.article} ${entry.german}" else entry.german
            db.flashcardDao().upsert(
                FlashcardEntity(
                    id = "fc_de_${entry.id}",
                    vocabId = entry.id,
                    cefrLevel = entry.cefrLevel,
                    cardType = "de_to_support",
                    frontText = front,
                    promptHint = entry.wordClass,
                    backEn = entry.meaningEn,
                    backAz = entry.meaningAz,
                    backTr = entry.meaningTr,
                    article = entry.article,
                    ipa = entry.ipa,
                    exampleDe = entry.exampleDe,
                    exampleEn = entry.exampleEn,
                    exampleAz = entry.exampleAz,
                    exampleTr = entry.exampleTr,
                    nextReviewAt = System.currentTimeMillis(),
                )
            )
            _statusMessage.value = "Queued '${front}' for flashcard review."
        }
    }

    fun addCustomWordCard(germanWord: String) {
        val clean = germanWord.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            val existingVocab = vocabEntries.value.firstOrNull {
                it.german.equals(clean, ignoreCase = true)
            }
            if (existingVocab != null) {
                addWordToFlashcards(existingVocab)
                return@launch
            }
            val id = "fc_custom_${clean.lowercase().replace(Regex("[^a-z0-9äöüß]+"), "_")}"
            db.flashcardDao().upsert(
                FlashcardEntity(
                    id = id,
                    vocabId = "",
                    cefrLevel = settings.value.currentLevel.code,
                    cardType = "de_to_support",
                    frontText = clean,
                    promptHint = "Saved from video / reader",
                    backEn = "Add translation note in Vocab Vault",
                    backAz = "Tərcüməni lüğətdə əlavə et",
                    backTr = "Sözlükte çeviri notu ekle",
                    article = "",
                    ipa = "",
                    exampleDe = clean,
                    exampleEn = "",
                    exampleAz = "",
                    exampleTr = "",
                    nextReviewAt = System.currentTimeMillis(),
                )
            )
            _statusMessage.value = "Saved '$clean' to Flashcards."
        }
    }

    fun recordQuickPracticeMinutes(minutes: Int) {
        val safe = minutes.coerceIn(1, 120)
        viewModelScope.launch {
            recordActivity(minutesDelta = safe)
            syncAchievements()
        }
    }

    // --- Grammar ---
    fun toggleGrammarBookmark(id: String, current: Boolean) {
        viewModelScope.launch { db.grammarDao().setBookmarked(id, !current) }
    }

    // --- Flashcards (SM-2) ---
    fun rateFlashcard(card: FlashcardEntity, rating: ReviewRating) {
        viewModelScope.launch {
            val result = Sm2Scheduler.schedule(card, rating)
            db.flashcardDao().update(
                card.copy(
                    easeFactor = result.easeFactor,
                    intervalDays = result.intervalDays,
                    repetitions = result.repetitions,
                    lapses = result.lapses,
                    nextReviewAt = result.nextReviewAt,
                    lastRating = result.lastRating,
                )
            )
            db.flashcardDao().insertLog(
                ReviewLogEntity(flashcardId = card.id, rating = rating.key, timestamp = System.currentTimeMillis())
            )
            recordActivity(minutesDelta = 1, cardsDelta = 1)
            syncAchievements()
        }
    }

    // --- Anki Card Import & Export ---
    fun importAnkiDeck(uri: Uri, displayName: String) {
        viewModelScope.launch {
            container.ankiManager.importFromUri(uri, displayName, settings.value.currentLevel.code)
                .onSuccess { res ->
                    db.flashcardDao().insertAllIgnore(res.cards)
                    val skippedNote = if (res.skippedCount > 0) " (${res.skippedCount} skipped/duplicate)" else ""
                    _statusMessage.value = "Imported ${res.cards.size} cards from ${res.formatLabel}$skippedNote."
                }
                .onFailure { err ->
                    _statusMessage.value = "Anki import failed: ${err.localizedMessage ?: "Unsupported file"}"
                }
        }
    }

    suspend fun buildAnkiExportTsv(): String {
        val cards = db.flashcardDao().getAllOnce()
        return AnkiTextCodec.exportToAnkiTsv(cards)
    }

    // --- Pronunciation ---
    fun evaluatePronunciation(expected: String, recognized: String) {
        _pronunciationReport.value = PronunciationAnalyzer.evaluate(expected, recognized)
    }

    fun clearPronunciationReport() {
        _pronunciationReport.value = null
    }

    // --- Listening & Reading ---
    fun completeMediaItem(id: String, score: Int) {
        viewModelScope.launch {
            db.mediaContentDao().markCompleted(id, score)
            recordActivity(minutesDelta = 3)
            _statusMessage.value = "Exercise saved ($score%)."
        }
    }

    // --- AI Tutor ---
    fun setScenario(scenario: String) {
        _selectedScenario.value = scenario
        _aiUiState.value = AiChatUiState.Idle
    }

    fun sendTutorMessage(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val scenario = _selectedScenario.value
        val sessionId = AiTutorScenarios.byId(scenario).sessionId
        val recentHistory = aiMessages.value.takeLast(6).map { it.role to it.text }
        viewModelScope.launch {
            db.practiceRecordsDao().insertMessage(
                AiMessageEntity(sessionId = sessionId, role = "user", text = clean)
            )
            _aiUiState.value = AiChatUiState.Loading
            val res = container.aiTutor.chat(
                userMessage = clean,
                scenario = scenario,
                level = settings.value.currentLevel,
                supportLanguage = settings.value.supportLanguage,
                settings = settings.value,
                isOnline = container.networkMonitor.checkCurrentlyOnline(),
                history = recentHistory,
                onStreamChunk = { partial ->
                    _aiUiState.value = if (partial.isEmpty()) AiChatUiState.Loading else AiChatUiState.Streaming(partial)
                },
            )
            res.onSuccess { reply ->
                db.practiceRecordsDao().insertMessage(
                    AiMessageEntity(
                        sessionId = sessionId,
                        role = "assistant",
                        text = reply.text,
                        correctionNote = reply.correctionNote,
                        providerUsed = reply.providerUsed,
                    )
                )
                _aiUiState.value = AiChatUiState.Idle
                recordActivity(minutesDelta = 2)
            }.onFailure { err ->
                _aiUiState.value = AiChatUiState.Error(err.localizedMessage ?: "AI Tutor request failed.")
            }
        }
    }

    fun clearAiChat() {
        val sessionId = AiTutorScenarios.byId(_selectedScenario.value).sessionId
        viewModelScope.launch {
            db.practiceRecordsDao().clearSession(sessionId)
            _aiUiState.value = AiChatUiState.Idle
        }
    }

    // --- Writing ---
    fun submitWriting(taskType: String, promptDe: String, userText: String) {
        if (userText.isBlank()) return
        viewModelScope.launch {
            _writingBusy.value = true
            _writingFeedback.value = null
            val res = container.aiTutor.evaluateWriting(
                userText = userText,
                taskPrompt = promptDe,
                level = settings.value.currentLevel,
                supportLanguage = settings.value.supportLanguage,
                settings = settings.value,
                isOnline = container.networkMonitor.checkCurrentlyOnline(),
            )
            res.onSuccess { eval ->
                _writingScore.value = eval.score
                _writingFeedback.value = "${eval.feedback}\n\n— ${eval.providerUsed}"
                db.practiceRecordsDao().insertWritingSubmission(
                    WritingSubmissionEntity(
                        cefrLevel = settings.value.currentLevel.code,
                        taskType = taskType,
                        promptDe = promptDe,
                        userText = userText,
                        feedbackText = eval.feedback,
                        providerUsed = eval.providerUsed,
                        score = eval.score,
                        timestamp = System.currentTimeMillis(),
                    )
                )
                recordActivity(minutesDelta = 4, writingDelta = 1)
                syncAchievements()
            }.onFailure { err ->
                _writingFeedback.value = "Error: ${err.localizedMessage ?: "Could not evaluate writing."}"
            }
            _writingBusy.value = false
        }
    }

    // --- Exams ---
    fun recordExamAttempt(board: String, level: CefrLevel, skill: String, score: Int, total: Int, durationSec: Int) {
        viewModelScope.launch {
            db.practiceRecordsDao().insertExamAttempt(
                ExamAttemptEntity(
                    board = board,
                    cefrLevel = level.code,
                    skill = skill,
                    score = score,
                    totalQuestions = total,
                    durationSeconds = durationSec,
                    timestamp = System.currentTimeMillis(),
                )
            )
            recordActivity(minutesDelta = (durationSec / 60).coerceAtLeast(2))
            _statusMessage.value = "$board ${level.code} $skill simulation saved: $score/$total"
        }
    }

    // --- DW Courses ---
    fun toggleDwBookmark(id: String, current: Boolean) {
        viewModelScope.launch { db.dwDao().setBookmarked(id, !current) }
    }

    fun toggleDwCompleted(id: String, current: Boolean) {
        viewModelScope.launch { db.dwDao().setCompleted(id, !current) }
    }

    // --- Downloads, Exam Packs & Local GGUF ---
    fun refreshExamQuestions() {
        viewModelScope.launch {
            _examQuestions.value = container.examDbManager.loadAllQuestions()
        }
    }

    fun importExamPackJson(rawJson: String, displayName: String) {
        viewModelScope.launch {
            container.examDbManager.importJsonPack(rawJson, displayName)
                .onSuccess { count ->
                    refreshExamQuestions()
                    refreshStorageSummary()
                    _statusMessage.value = "Imported $count exam questions from '$displayName'."
                }
                .onFailure { err ->
                    _statusMessage.value = "Exam pack import failed: ${err.localizedMessage ?: "Invalid JSON"}"
                }
        }
    }

    fun startOrResumeDownload(itemId: String) {
        val coursePack = com.example.data.seed.SeedOfflineCoursePacks.packById(itemId)
        if (coursePack != null) {
            viewModelScope.launch {
                runCatching {
                    val dir = java.io.File(container.appContext.filesDir, "course_packs").apply { mkdirs() }
                    val jsonFile = java.io.File(dir, "${coursePack.id}.json")
                    val manifest = org.json.JSONObject().apply {
                        put("id", coursePack.id)
                        put("title", coursePack.title)
                        put("cefrLevel", coursePack.cefrLevel)
                        put("lessonCount", coursePack.lessons.size)
                        put("vocabCount", coursePack.vocab.size)
                        put("license", "Original SprachWeg offline course pack")
                        put("lessonIds", org.json.JSONArray(coursePack.lessons.map { it.id }))
                    }
                    val jsonStr = manifest.toString(2)
                    jsonFile.writeText(jsonStr, Charsets.UTF_8)
                    container.downloadManager.mirrorPackToCustomFolder(
                        settings.value.downloadFolderUri,
                        "${coursePack.id}.json",
                        "application/json",
                        jsonStr,
                    )
                    db.vocabDao().insertAllIgnore(coursePack.vocab)
                    db.lessonDao().insertAllIgnore(coursePack.lessons)
                    db.downloadDao().updateState(
                        id = itemId,
                        status = "completed",
                        downloaded = jsonFile.length().coerceAtLeast(coursePack.sizeBytes),
                        total = jsonFile.length().coerceAtLeast(coursePack.sizeBytes),
                        localPath = jsonFile.absolutePath,
                        error = "",
                        updatedAt = System.currentTimeMillis(),
                    )
                    refreshStorageSummary()
                    _statusMessage.value = "Installed '${coursePack.title}' (${coursePack.lessons.size} lessons added to Learn)."
                }.onFailure { err ->
                    _statusMessage.value = "Could not install course pack: ${err.localizedMessage}"
                }
            }
            return
        }
        val flashDeck = SeedFlashcardDecks.packById(itemId)
        if (flashDeck != null) {
            viewModelScope.launch {
                runCatching {
                    val dir = java.io.File(container.appContext.filesDir, "flashcard_packs").apply { mkdirs() }
                    val tsvFile = java.io.File(dir, "${flashDeck.id}.tsv")
                    val tsvText = AnkiTextCodec.exportToAnkiTsv(flashDeck.cards)
                    tsvFile.writeText(tsvText, Charsets.UTF_8)
                    container.downloadManager.mirrorPackToCustomFolder(
                        settings.value.downloadFolderUri,
                        "${flashDeck.id}.tsv",
                        "text/tab-separated-values",
                        tsvText,
                    )
                    db.flashcardDao().insertAllIgnore(flashDeck.cards)
                    db.downloadDao().updateState(
                        id = itemId,
                        status = "completed",
                        downloaded = tsvFile.length().coerceAtLeast(flashDeck.sizeBytes),
                        total = tsvFile.length().coerceAtLeast(flashDeck.sizeBytes),
                        localPath = tsvFile.absolutePath,
                        error = "",
                        updatedAt = System.currentTimeMillis(),
                    )
                    refreshStorageSummary()
                    _statusMessage.value = "Installed '${flashDeck.title}' (${flashDeck.cards.size} cards)."
                }.onFailure { err ->
                    _statusMessage.value = "Could not install flashcard deck: ${err.localizedMessage}"
                }
            }
            return
        }
        val examPack = SeedExamBank.packById(itemId)
        if (examPack != null) {
            viewModelScope.launch {
                container.examDbManager.installBuiltInPack(examPack)
                    .onSuccess { file ->
                        runCatching {
                            container.downloadManager.mirrorPackToCustomFolder(
                                settings.value.downloadFolderUri,
                                "${examPack.id}.json",
                                "application/json",
                                file.readText(Charsets.UTF_8),
                            )
                        }
                        db.downloadDao().updateState(
                            id = itemId,
                            status = "completed",
                            downloaded = file.length().coerceAtLeast(examPack.sizeBytes),
                            total = file.length().coerceAtLeast(examPack.sizeBytes),
                            localPath = file.absolutePath,
                            error = "",
                            updatedAt = System.currentTimeMillis(),
                        )
                        refreshExamQuestions()
                        refreshStorageSummary()
                        _statusMessage.value = "Installed '${examPack.title}' (${examPack.questions.size} questions)."
                    }
                    .onFailure { err ->
                        _statusMessage.value = "Could not install exam pack: ${err.localizedMessage}"
                    }
            }
            return
        }
        container.downloadManager.startOrResume(
            itemId = itemId,
            wifiOnly = settings.value.wifiOnlyDownloads,
            customTreeUri = settings.value.downloadFolderUri,
            subtitleUrl = com.example.data.seed.SeedOpenMedia.entryById(itemId)?.subtitleUrl.orEmpty(),
        )
    }

    fun pauseDownload(itemId: String) {
        container.downloadManager.pause(itemId)
    }

    fun deleteDownload(itemId: String) {
        viewModelScope.launch {
            val existing = db.downloadDao().getById(itemId)
            com.example.data.seed.SeedOfflineCoursePacks.packById(itemId)?.let { pack ->
                db.lessonDao().deleteByPrefix(pack.lessonIdPrefix)
            }
            if (existing?.integrityNote?.startsWith("local_course_prefix:") == true) {
                val prefix = existing.integrityNote.substringAfter("local_course_prefix:").trim()
                if (prefix.isNotBlank()) db.lessonDao().deleteByPrefix(prefix)
            }
            SeedFlashcardDecks.packById(itemId)?.let { deck ->
                db.flashcardDao().deleteByPrefix(deck.idPrefix)
            }
            if (SeedExamBank.packById(itemId) != null || existing?.integrityNote?.startsWith("local_exam_import") == true) {
                container.examDbManager.deletePackFile(itemId)
                refreshExamQuestions()
            }
            container.downloadManager.deleteDownload(itemId)
            refreshStorageSummary()
            refreshBundledSubtitles()
            _statusMessage.value = com.example.core.Translations.now("Download removed.")
        }
    }

    fun importLocalGguf(uri: Uri, name: String) {
        viewModelScope.launch {
            container.downloadManager.importLocalGguf(uri, name)
                .onSuccess {
                    container.prefs.setActiveGgufModel(it.id)
                    refreshStorageSummary()
                    _statusMessage.value = "Imported '${it.title}'. Note: native llama.cpp runtime is required for on-device execution."
                }
                .onFailure {
                    _statusMessage.value = "Import failed: ${it.localizedMessage}"
                }
        }
    }

    fun importLocalMedia(uri: Uri, name: String, mimeType: String, sizeBytes: Long) {
        viewModelScope.launch {
            container.downloadManager.importLocalMedia(uri, name, mimeType, sizeBytes)
                .onSuccess {
                    refreshStorageSummary()
                    _statusMessage.value = "Added '${it.title}' to Media & Audio (ready to play offline)."
                }
                .onFailure {
                    _statusMessage.value = "Media import failed: ${it.localizedMessage}"
                }
        }
    }

    fun importLocalCoursePack(uri: Uri, name: String) {
        viewModelScope.launch {
            runCatching {
                val raw = container.appContext.contentResolver.openInputStream(uri)?.use {
                    it.bufferedReader(Charsets.UTF_8).readText()
                } ?: throw IllegalStateException("Could not open selected course file.")
                val stamp = System.currentTimeMillis()
                val parsed = com.example.data.downloads.LocalCoursePackCodec.parseJson(
                    rawJson = raw,
                    fallbackTitle = name.substringBeforeLast('.'),
                    packStamp = stamp,
                ).getOrThrow()
                val dir = java.io.File(container.appContext.filesDir, "course_packs").apply { mkdirs() }
                val packId = "course_import_$stamp"
                val outFile = java.io.File(dir, "$packId.json")
                outFile.writeText(raw, Charsets.UTF_8)
                if (parsed.vocab.isNotEmpty()) db.vocabDao().insertAllIgnore(parsed.vocab)
                db.lessonDao().insertAllIgnore(parsed.lessons)
                db.downloadDao().upsert(
                    DownloadItemEntity(
                        id = packId,
                        title = parsed.title,
                        subtitle = "Imported local course · ${parsed.lessons.size} lessons · ${parsed.vocab.size} words",
                        category = "course_pack",
                        cefrLevel = parsed.cefrLevel,
                        remoteUrl = "",
                        localPath = outFile.absolutePath,
                        totalBytes = outFile.length(),
                        downloadedBytes = outFile.length(),
                        status = "completed",
                        mimeType = "application/json",
                        ramHint = "Local JSON course • Available in Learn tab",
                        integrityNote = "local_course_prefix:${parsed.lessonIdPrefix}",
                    )
                )
                refreshStorageSummary()
                parsed
            }.onSuccess { parsed ->
                _statusMessage.value = "Imported '${parsed.title}' (${parsed.lessons.size} lessons added to Learn)."
            }.onFailure { err ->
                _statusMessage.value = "Course import failed: ${err.localizedMessage ?: "Invalid JSON"}"
            }
        }
    }

    fun importLocalFlashcardDeck(uri: Uri, name: String) {
        viewModelScope.launch {
            container.ankiManager.importFromUri(uri, name, settings.value.currentLevel.code)
                .onSuccess { res ->
                    db.flashcardDao().insertAllIgnore(res.cards)
                    val stamp = System.currentTimeMillis()
                    val packId = "cards_import_$stamp"
                    val dir = java.io.File(container.appContext.filesDir, "flashcard_packs").apply { mkdirs() }
                    val tsvFile = java.io.File(dir, "$packId.tsv")
                    tsvFile.writeText(AnkiTextCodec.exportToAnkiTsv(res.cards), Charsets.UTF_8)
                    db.downloadDao().upsert(
                        DownloadItemEntity(
                            id = packId,
                            title = name.substringBeforeLast('.').ifBlank { "Imported Anki Deck" },
                            subtitle = "${res.formatLabel} · ${res.cards.size} cards imported to Flashcards",
                            category = "flashcard_pack",
                            cefrLevel = settings.value.currentLevel.code,
                            remoteUrl = "",
                            localPath = tsvFile.absolutePath,
                            totalBytes = tsvFile.length(),
                            downloadedBytes = tsvFile.length(),
                            status = "completed",
                            mimeType = "text/tab-separated-values",
                            ramHint = "Local deck • Ready in Flashcards",
                            integrityNote = "local_cards_import",
                        )
                    )
                    refreshStorageSummary()
                    val skippedNote = if (res.skippedCount > 0) " (${res.skippedCount} skipped)" else ""
                    _statusMessage.value = "Imported ${res.cards.size} cards from '${name}'$skippedNote."
                }
                .onFailure { err ->
                    _statusMessage.value = "Deck import failed: ${err.localizedMessage ?: "Unsupported file"}"
                }
        }
    }

    fun importLocalExamPackUri(uri: Uri, name: String) {
        viewModelScope.launch {
            val raw = runCatching {
                container.appContext.contentResolver.openInputStream(uri)?.use {
                    it.bufferedReader(Charsets.UTF_8).readText()
                }
            }.getOrNull()
            if (raw.isNullOrBlank()) {
                _statusMessage.value = com.example.core.Translations.now("Could not read selected exam JSON file.")
                return@launch
            }
            val stamp = System.currentTimeMillis()
            val packId = "exam_import_$stamp"
            container.examDbManager.importJsonPack(raw, name, packId = packId)
                .onSuccess { count ->
                    val file = java.io.File(container.appContext.filesDir, "exam_packs/$packId.json")
                    db.downloadDao().upsert(
                        DownloadItemEntity(
                            id = packId,
                            title = name.substringBeforeLast('.').ifBlank { "Imported Exam DB" },
                            subtitle = "Local exam JSON · $count questions added to Exam Prep",
                            category = "exam_pack",
                            cefrLevel = settings.value.currentLevel.code,
                            remoteUrl = "",
                            localPath = file.absolutePath,
                            totalBytes = file.length(),
                            downloadedBytes = file.length(),
                            status = "completed",
                            mimeType = "application/json",
                            ramHint = "Local exam DB • Available in Exam Prep",
                            integrityNote = "local_exam_import",
                        )
                    )
                    refreshExamQuestions()
                    refreshStorageSummary()
                    _statusMessage.value = "Imported $count exam questions from '$name'."
                }
                .onFailure { err ->
                    _statusMessage.value = "Exam import failed: ${err.localizedMessage ?: "Invalid JSON"}"
                }
        }
    }

    fun inspectGgufStatus(item: DownloadItemEntity): GgufRuntimeStatus =
        container.aiTutor.localGgufEngine.inspectModel(item.title, item.localPath)

    fun refreshStorageSummary() {
        _storageSummary.value = container.downloadManager.computeStorageSummary()
    }

    fun refreshBundledSubtitles() {
        _bundledSubtitles.value = container.downloadManager.subtitleManager
            .allBundledMap()
            .mapValues { it.value.absolutePath }
    }

    fun findSubtitlePath(itemId: String, localVideoPath: String = ""): String {
        return container.downloadManager.subtitleManager
            .findBundledSubtitle(itemId, localVideoPath)
            ?.absolutePath
            .orEmpty()
    }

    fun attachSubtitleToMedia(itemId: String, uri: Uri, displayName: String) {
        viewModelScope.launch {
            container.downloadManager.subtitleManager.attachLocalSubtitle(itemId, uri, displayName)
                .onSuccess { file ->
                    refreshBundledSubtitles()
                    refreshStorageSummary()
                    _statusMessage.value = "Bundled subtitle '${displayName}' (.${file.extension}) with this media."
                }
                .onFailure { err ->
                    _statusMessage.value = "Subtitle attach failed: ${err.localizedMessage ?: "Unsupported file"}"
                }
        }
    }

    // --- Backup & Privacy ---
    suspend fun buildBackupJson(): String = container.backupManager.exportFullBackupJson()

    fun restoreFromJson(rawJson: String) {
        viewModelScope.launch {
            container.backupManager.restoreBackupJson(rawJson)
                .onSuccess { _statusMessage.value = it }
                .onFailure { _statusMessage.value = "Restore failed: ${it.localizedMessage}" }
        }
    }

    fun importVocabFromJson(rawJson: String) {
        viewModelScope.launch {
            container.backupManager.importVocabJson(rawJson)
                .onSuccess { _statusMessage.value = "Imported $it vocabulary entries." }
                .onFailure { _statusMessage.value = "Import failed: ${it.localizedMessage}" }
        }
    }

    // --- Optional Cloud Sync (Google Sign-In + Firestore) ---
    fun setCloudStatusMessage(message: String?) {
        _cloudSyncStatus.value = message
    }

    fun syncProfileToCloud(displayName: String = "") {
        viewModelScope.launch {
            _cloudSyncBusy.value = true
            _cloudSyncStatus.value = "Syncing study profile..."
            val s = settings.value
            val completedCount = lessons.value.count { it.isCompleted }
            val reviewedCount = reviewLogs.value.size
            val streak = computeStreak(recentActivity.value)
            container.cloudSync.pushSyncProfile(
                displayName = displayName.ifBlank { "SprachWeg Learner" },
                cefrLevel = s.currentLevel.code,
                uiLanguage = s.uiLanguage.name.lowercase(),
                supportLanguage = s.supportLanguage.name.lowercase(),
                dailyGoalMinutes = s.dailyGoalMinutes,
                streakDays = streak,
                completedLessonsCount = completedCount,
                reviewedCardsCount = reviewedCount,
            ).onSuccess {
                _cloudSyncStatus.value = "Profile synced (${s.currentLevel.code}, ${streak}d streak, $completedCount lessons)."
                _statusMessage.value = com.example.core.Translations.now("Cloud profile synced.")
            }.onFailure { err ->
                _cloudSyncStatus.value = "Sync failed: ${err.localizedMessage ?: "Check connection & sign-in."}"
            }
            _cloudSyncBusy.value = false
        }
    }

    fun uploadCloudBackup() {
        viewModelScope.launch {
            _cloudSyncBusy.value = true
            _cloudSyncStatus.value = "Uploading encrypted backup..."
            runCatching {
                val json = container.backupManager.exportFullBackupJson()
                val summary = "${lessons.value.count { it.isCompleted }} lessons · ${allFlashcards.value.size} cards · ${examAttempts.value.size} exams"
                container.cloudSync.uploadBackup(json, summary).getOrThrow()
                summary
            }.onSuccess { summary ->
                _cloudSyncStatus.value = "Cloud backup saved ($summary)."
                _statusMessage.value = com.example.core.Translations.now("Cloud backup uploaded.")
            }.onFailure { err ->
                _cloudSyncStatus.value = "Backup failed: ${err.localizedMessage ?: "Try local JSON export."}"
            }
            _cloudSyncBusy.value = false
        }
    }

    fun restoreCloudBackup() {
        viewModelScope.launch {
            _cloudSyncBusy.value = true
            _cloudSyncStatus.value = "Checking cloud backup..."
            container.cloudSync.fetchLatestBackup()
                .onSuccess { snapshot ->
                    if (snapshot == null || snapshot.backupJson.isBlank()) {
                        _cloudSyncStatus.value = "No cloud backup found yet."
                    } else {
                        container.backupManager.restoreBackupJson(snapshot.backupJson)
                            .onSuccess { msg ->
                                _cloudSyncStatus.value = "Restored cloud backup: ${snapshot.summary}"
                                _statusMessage.value = msg
                            }
                            .onFailure { err ->
                                _cloudSyncStatus.value = "Restore error: ${err.localizedMessage}"
                            }
                    }
                }
                .onFailure { err ->
                    _cloudSyncStatus.value = "Could not fetch backup: ${err.localizedMessage}"
                }
            _cloudSyncBusy.value = false
        }
    }

    // --- Tiered German Book Library (A0-C2) & Online Search ---
    fun refreshDownloadedBooks() {
        _downloadedBooks.value = container.bookLibrary.listDownloadedMetadata()
    }

    suspend fun loadBookText(book: GermanBook): String = container.bookLibrary.loadBookText(book)

    fun downloadBook(book: GermanBook) {
        if (_downloadingBookId.value != null) return
        viewModelScope.launch {
            _downloadingBookId.value = book.id
            container.bookLibrary.downloadBook(book)
                .onSuccess {
                    refreshDownloadedBooks()
                    refreshStorageSummary()
                    _statusMessage.value = "Downloaded '${book.title}' for offline reading."
                }
                .onFailure { err ->
                    _statusMessage.value = "Could not download '${book.title}': ${err.localizedMessage ?: "Check connection"}"
                }
            _downloadingBookId.value = null
        }
    }

    fun deleteDownloadedBook(bookId: String) {
        viewModelScope.launch {
            container.bookLibrary.deleteDownloadedBook(bookId)
            refreshDownloadedBooks()
            refreshStorageSummary()
            _statusMessage.value = com.example.core.Translations.now("Removed downloaded book from device.")
        }
    }

    fun importLocalBook(title: String, rawText: String) {
        viewModelScope.launch {
            container.bookLibrary.saveLocalImportedBook(title, rawText, settings.value.currentLevel.code)
                .onSuccess { book ->
                    refreshDownloadedBooks()
                    refreshStorageSummary()
                    _statusMessage.value = "Added '${book.title}' to your shelf."
                }
                .onFailure { err ->
                    _statusMessage.value = "Book import failed: ${err.localizedMessage}"
                }
        }
    }

    fun importLocalBookUri(uri: Uri, displayName: String) {
        viewModelScope.launch {
            _statusMessage.value = "Importing '$displayName'..."
            container.bookLibrary.importLocalBookUri(uri, displayName, settings.value.currentLevel.code)
                .onSuccess { book ->
                    refreshDownloadedBooks()
                    refreshStorageSummary()
                    _statusMessage.value = "Added '${book.title}' (${book.cefrLevel}) to your shelf."
                }
                .onFailure { err ->
                    _statusMessage.value = "Import failed: ${err.localizedMessage ?: "Unsupported file"}"
                }
        }
    }

    fun searchGermanBooks(query: String, source: BookSearchSource = BookSearchSource.ALL) {
        viewModelScope.launch {
            _bookSearchBusy.value = true
            _bookSearchError.value = null
            container.bookLibrary.searchOnlineBooks(query, source, settings.value.currentLevel.code)
                .onSuccess { results ->
                    _bookSearchResults.value = results
                }
                .onFailure { err ->
                    _bookSearchError.value = "Book search failed: ${err.localizedMessage ?: "Check internet connection"}"
                }
            _bookSearchBusy.value = false
        }
    }

    fun clearPersonalProgressAndData() {
        viewModelScope.launch {
            db.lessonDao().resetAllProgress()
            db.practiceRecordsDao().clearAllMessages()
            db.practiceRecordsDao().clearAllExams()
            db.practiceRecordsDao().clearAllWriting()
            db.progressDao().clearActivity()
            container.secretVault.clearAll()
            _statusMessage.value = com.example.core.Translations.now("Local progress, chats, and saved API keys cleared.")
        }
    }

    private suspend fun recordActivity(
        minutesDelta: Int = 0,
        wordsDelta: Int = 0,
        cardsDelta: Int = 0,
        lessonsDelta: Int = 0,
        writingDelta: Int = 0,
    ) {
        val today = DatabaseSeeder.todayIso()
        val existing = db.progressDao().getActivityForDate(today) ?: DailyActivityEntity(dateIso = today)
        db.progressDao().upsertActivity(
            existing.copy(
                minutesStudied = existing.minutesStudied + minutesDelta,
                wordsLearned = existing.wordsLearned + wordsDelta,
                cardsReviewed = existing.cardsReviewed + cardsDelta,
                lessonsCompleted = existing.lessonsCompleted + lessonsDelta,
                writingCount = existing.writingCount + writingDelta,
            )
        )
    }

    private suspend fun syncAchievements() {
        val allLessons = db.lessonDao().getAllOnce()
        val completedCount = allLessons.count { it.isCompleted }
        val a0Done = allLessons.count { it.cefrLevel == "A0" && it.isCompleted }
        val reviews = reviewLogs.value.size
        val writing = writingSubmissions.value.size
        val streak = computeStreak(recentActivity.value)
        val now = System.currentTimeMillis()

        db.progressDao().updateAchievement("ach_first_lesson", completedCount, completedCount >= 1, if (completedCount >= 1) now else 0L)
        db.progressDao().updateAchievement("ach_a0_master", a0Done, a0Done >= 3, if (a0Done >= 3) now else 0L)
        db.progressDao().updateAchievement("ach_cards_10", reviews, reviews >= 10, if (reviews >= 10) now else 0L)
        db.progressDao().updateAchievement("ach_writer", writing, writing >= 3, if (writing >= 3) now else 0L)
        db.progressDao().updateAchievement("ach_streak_7", streak, streak >= 7, if (streak >= 7) now else 0L)
    }

    fun computeStreak(activities: List<DailyActivityEntity>): Int {
        val activeDates = activities.filter { it.minutesStudied > 0 || it.cardsReviewed > 0 || it.lessonsCompleted > 0 }
            .map { it.dateIso }
            .sortedDescending()
        return activeDates.size.coerceAtLeast(0)
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SprachWegViewModel(container) as T
        }
    }
}
