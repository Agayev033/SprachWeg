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
import com.example.data.ai.GgufRuntimeStatus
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
import com.example.data.preferences.UserSettings
import com.example.data.seed.DatabaseSeeder
import com.example.domain.pronunciation.PronunciationAnalyzer
import com.example.domain.pronunciation.PronunciationReport
import com.example.domain.sm2.ReviewRating
import com.example.domain.sm2.Sm2Scheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

    val aiMessages: StateFlow<List<AiMessageEntity>> = db.practiceRecordsDao().observeMessages("default")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isSeeded = MutableStateFlow(false)
    val isSeeded: StateFlow<Boolean> = _isSeeded.asStateFlow()

    init {
        viewModelScope.launch {
            container.seeder.seedIfNeeded()
            _isSeeded.value = true
            refreshStorageSummary()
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
    fun setPreferredAiProvider(p: AiProviderType) = viewModelScope.launch { container.prefs.setPreferredAiProvider(p) }
    fun setCustomEndpoint(url: String, model: String) = viewModelScope.launch { container.prefs.setCustomEndpoint(url, model) }
    fun setActiveGgufModel(id: String) = viewModelScope.launch { container.prefs.setActiveGgufModel(id) }
    fun setMicPrivacyAccepted(accepted: Boolean) = viewModelScope.launch { container.prefs.setMicPrivacyAccepted(accepted) }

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
            recordActivity(minutesDelta = minutesSpent, lessonsDelta = 1, wordsDelta = 4)
            syncAchievements()
            _statusMessage.value = "Lesson completed! Score: $score%"
        }
    }

    // --- Vocabulary ---
    fun toggleVocabFavorite(id: String, current: Boolean) {
        viewModelScope.launch { db.vocabDao().setFavorite(id, !current) }
    }

    fun saveVocabNote(id: String, note: String) {
        viewModelScope.launch {
            db.vocabDao().setNote(id, note.trim())
            _statusMessage.value = "Note saved locally."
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
    }

    fun sendTutorMessage(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            db.practiceRecordsDao().insertMessage(
                AiMessageEntity(sessionId = "default", role = "user", text = clean)
            )
            _aiUiState.value = AiChatUiState.Loading
            val res = container.aiTutor.chat(
                userMessage = clean,
                scenario = _selectedScenario.value,
                level = settings.value.currentLevel,
                supportLanguage = settings.value.supportLanguage,
                settings = settings.value,
                isOnline = isOnline.value,
                onStreamChunk = { partial -> _aiUiState.value = AiChatUiState.Streaming(partial) },
            )
            res.onSuccess { reply ->
                db.practiceRecordsDao().insertMessage(
                    AiMessageEntity(
                        sessionId = "default",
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
        viewModelScope.launch {
            db.practiceRecordsDao().clearSession("default")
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
                isOnline = isOnline.value,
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

    // --- Downloads & Local GGUF ---
    fun startOrResumeDownload(itemId: String) {
        container.downloadManager.startOrResume(itemId, settings.value.wifiOnlyDownloads)
    }

    fun pauseDownload(itemId: String) {
        container.downloadManager.pause(itemId)
    }

    fun deleteDownload(itemId: String) {
        viewModelScope.launch {
            container.downloadManager.deleteDownload(itemId)
            refreshStorageSummary()
            _statusMessage.value = "Download removed."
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

    fun inspectGgufStatus(item: DownloadItemEntity): GgufRuntimeStatus =
        container.aiTutor.localGgufEngine.inspectModel(item.title, item.localPath)

    fun refreshStorageSummary() {
        _storageSummary.value = container.downloadManager.computeStorageSummary()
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

    fun clearPersonalProgressAndData() {
        viewModelScope.launch {
            db.lessonDao().resetAllProgress()
            db.practiceRecordsDao().clearAllMessages()
            db.practiceRecordsDao().clearAllExams()
            db.practiceRecordsDao().clearAllWriting()
            db.progressDao().clearActivity()
            container.secretVault.clearAll()
            _statusMessage.value = "Local progress, chats, and saved API keys cleared."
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
