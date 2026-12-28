package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AiProviderType
import com.example.core.CefrLevel
import com.example.core.LocalAppStrings
import com.example.core.ProgressReportGenerator
import com.example.core.SupportLanguage
import com.example.core.ThemeMode
import com.example.core.UiLanguage
import com.example.core.pickLocalized
import com.example.data.ai.AiProviderCatalog
import com.example.data.ai.ConnectionTestResult
import com.example.data.books.ReaderStateStore
import com.example.data.books.SeedGermanBooks
import com.example.data.database.AchievementEntity
import com.example.data.database.DailyActivityEntity
import com.example.data.database.DownloadItemEntity
import com.example.data.database.ExamAttemptEntity
import com.example.data.database.FlashcardEntity
import com.example.data.database.LessonEntity
import com.example.data.database.VocabEntry
import com.example.data.database.WritingSubmissionEntity
import com.example.data.downloads.DownloadFolderHelper
import com.example.data.extras.LearnerExtrasStore
import com.example.data.preferences.UserSettings
import com.example.ui.components.CloudSyncCard
import com.example.ui.components.DailyReminderCard
import com.example.ui.components.SectionHeading
import com.example.ui.components.StudyInsightsCard
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class ProfileTab { SETTINGS, PROGRESS, LIBRARY }
private enum class PickerKind { UI_LANG, SUPPORT_LANG, CEFR }

@Composable
fun ProfileSettingsScreen(
    settings: UserSettings,
    lessons: List<LessonEntity>,
    vocab: List<VocabEntry>,
    flashcards: List<FlashcardEntity> = emptyList(),
    examAttempts: List<ExamAttemptEntity> = emptyList(),
    writingSubmissions: List<WritingSubmissionEntity> = emptyList(),
    downloads: List<DownloadItemEntity> = emptyList(),
    activity: List<DailyActivityEntity>,
    achievements: List<AchievementEntity>,
    streakDays: Int,
    onOpenVocabVault: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenMediaPlayer: () -> Unit = {},
    onOpenPlacementTest: () -> Unit = {},
    onOpenMistakeNotebook: () -> Unit = {},
    onUiLangChange: (UiLanguage) -> Unit,
    onSupportLangChange: (SupportLanguage) -> Unit,
    onLevelChange: (CefrLevel) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onAudioSpeedChange: (Float) -> Unit,
    onRegionChange: (String) -> Unit,
    onDailyGoalsChange: (Int, Int) -> Unit = { _, _ -> },
    onOfflineOnlyChange: (Boolean) -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit,
    onSetDownloadFolder: (Uri) -> Unit = {},
    onResetDownloadFolder: () -> Unit = {},
    onAiProviderChange: (AiProviderType) -> Unit,
    onSaveProviderConfig: (AiProviderType, String, String) -> Unit,
    onTestAiConnection: suspend (AiProviderType, String, String, String?) -> ConnectionTestResult,
    onSaveApiKey: (AiProviderType, String) -> Unit,
    hasApiKey: (AiProviderType) -> Boolean,
    onDeleteApiKey: (AiProviderType) -> Unit,
    buildBackupJson: suspend () -> String,
    onRestoreJson: (String) -> Unit,
    onClearAllData: () -> Unit,
    cloudSyncBusy: Boolean = false,
    cloudSyncStatus: String? = null,
    onSetCloudStatus: (String?) -> Unit = {},
    onSyncProfileToCloud: (String) -> Unit = {},
    onUploadCloudBackup: () -> Unit = {},
    onRestoreCloudBackup: () -> Unit = {},
) {
    val strings = LocalAppStrings.current
    val support = com.example.core.LocalSupportLanguage.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf(ProfileTab.SETTINGS) }
    var activePicker by remember { mutableStateOf<PickerKind?>(null) }
    var showAiExpanded by remember { mutableStateOf(false) }
    var showCloudExpanded by remember { mutableStateOf(false) }
    var showApiSettingsDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var backupText by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }
    var pdfStatusMsg by remember { mutableStateOf<String?>(null) }

    var draftSpeed by remember(settings.audioSpeed) { mutableFloatStateOf(settings.audioSpeed) }
    var draftGoalMin by remember(settings.dailyGoalMinutes) { mutableFloatStateOf(settings.dailyGoalMinutes.toFloat()) }

    val extrasPrefs = remember(context) { LearnerExtrasStore.prefs(context) }
    var streakFreeze by remember { mutableStateOf(LearnerExtrasStore.loadStreakFreeze(extrasPrefs)) }
    val openMistakeCount = remember(context) { LearnerExtrasStore.loadMistakes(extrasPrefs).count { !it.mastered } }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        if (uri != null) {
            val prefs = context.getSharedPreferences("sprachweg_reader", android.content.Context.MODE_PRIVATE)
            val bookStats = SeedGermanBooks.allBooks.map { it.title to ReaderStateStore.loadStats(prefs, it.id) }
            ProgressReportGenerator.writeWeeklyPdfReport(
                context = context,
                targetUri = uri,
                settings = settings,
                lessons = lessons,
                flashcards = flashcards,
                examAttempts = examAttempts,
                activity = activity,
                streakDays = streakDays,
                bookStats = bookStats,
            ).onSuccess {
                pdfStatusMsg = "Weekly PDF report saved."
            }.onFailure {
                pdfStatusMsg = it.localizedMessage ?: "Failed to save PDF report."
            }
        }
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            onSetDownloadFolder(uri)
        }
    }

    val completedLessons = remember(lessons) { lessons.count { it.isCompleted } }
    val favCount = remember(vocab) { vocab.count { it.isFavorite } }
    val dueCards = remember(flashcards) {
        val now = System.currentTimeMillis()
        flashcards.count { it.nextReviewAt <= now }
    }
    val avgExamPct = remember(examAttempts) {
        val valid = examAttempts.filter { it.totalQuestions > 0 }
        if (valid.isEmpty()) 0 else valid.map { (it.score * 100) / it.totalQuestions }.average().toInt()
    }
    val installedPacks = remember(downloads) { downloads.count { it.status == "completed" } }
    val weeklyMinutes = remember(activity) { activity.take(7).sumOf { it.minutesStudied } }
    val activeFolderLabel = DownloadFolderHelper.formatFolderLabel(
        settings.downloadFolderUri,
        settings.downloadFolderLabel,
    )
    val hasCustomFolder = settings.downloadFolderUri.isNotBlank()

    // Quick clean picker dialogs for effortless 1-tap changes
    when (activePicker) {
        PickerKind.UI_LANG -> {
            SimpleOptionDialog(
                title = strings.uiLanguageLabel,
                options = UiLanguage.entries.map { it.nativeName to (settings.uiLanguage == it) },
                onPick = { idx ->
                    onUiLangChange(UiLanguage.entries[idx])
                    activePicker = null
                },
                onDismiss = { activePicker = null },
            )
        }
        PickerKind.SUPPORT_LANG -> {
            SimpleOptionDialog(
                title = strings.explanationLanguageLabel,
                options = SupportLanguage.entries.map { it.nativeName to (settings.supportLanguage == it) },
                onPick = { idx ->
                    onSupportLangChange(SupportLanguage.entries[idx])
                    activePicker = null
                },
                onDismiss = { activePicker = null },
            )
        }
        PickerKind.CEFR -> {
            SimpleOptionDialog(
                title = strings.targetLevelLabel,
                options = CefrLevel.entries.map { "${it.code} · ${it.name}" to (settings.currentLevel == it) },
                onPick = { idx ->
                    onLevelChange(CefrLevel.entries[idx])
                    activePicker = null
                },
                onDismiss = { activePicker = null },
            )
        }
        null -> Unit
    }

    if (showApiSettingsDialog) {
        AiApiSettingsDialog(
            settings = settings,
            initialProvider = settings.preferredAiProvider,
            hasApiKey = hasApiKey,
            onSaveApiKey = onSaveApiKey,
            onDeleteApiKey = onDeleteApiKey,
            onSaveProviderConfig = onSaveProviderConfig,
            onSelectActiveProvider = onAiProviderChange,
            onTestConnection = onTestAiConnection,
            onDismiss = { showApiSettingsDialog = false },
        )
    }

    if (showBackupDialog) {
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            title = { Text("Local JSON Backup") },
            text = {
                OutlinedTextField(
                    value = backupText,
                    onValueChange = { backupText = it },
                    label = { Text("Copy to save, or paste to restore") },
                    minLines = 6,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = { onRestoreJson(backupText); showBackupDialog = false }) { Text(com.example.core.tr("Restore")) }
            },
            dismissButton = {
                TextButton(onClick = { showBackupDialog = false }) { Text(com.example.core.tr("Close")) }
            },
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear local learning data?") },
            text = { Text("This deletes your lesson progress, AI chat history, exam history, and saved keys on this device.") },
            confirmButton = {
                TextButton(onClick = { onClearAllData(); showClearConfirm = false }) {
                    Text(com.example.core.tr("Clear"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text(strings.cancelLabel) }
            },
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Clean calm masthead
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.navProfile,
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = com.example.core.trf("{1} · {2}d streak · {3}/{4} lessons", settings.currentLevel.code, streakDays, completedLessons, lessons.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = settings.currentLevel.code,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        }

        // Crisp 3-Tab Pill Switcher — defaults directly to Settings for effortless changes
        item {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(
                        ProfileTab.SETTINGS to pickLocalized(support, "Settings", "Ayarlar", "Ayarlar"),
                        ProfileTab.PROGRESS to pickLocalized(support, "Progress", "İrəliləyiş", "İlerleme"),
                        ProfileTab.LIBRARY to pickLocalized(support, "Library", "Kitabxana", "Kitaplık"),
                    ).forEach { (tab, label) ->
                        val selected = activeTab == tab
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { activeTab = tab }
                                .testTag("profile_tab_${tab.name.lowercase()}"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        when (activeTab) {
            // ─────────────────────────────────────────────────────────────────
            // TAB 1: EFFORTLESS SETTINGS
            // ─────────────────────────────────────────────────────────────────
            ProfileTab.SETTINGS -> {
                // Appearance right at the top
                item {
                    WarmSettingsGroup(
                        title = pickLocalized(support, "Appearance", "Görünüş", "Görünüm"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            WarmThemeSwatchRow(
                                selected = settings.themeMode,
                                onSelect = onThemeChange,
                            )
                        }
                    }
                }

                // Instant 1-tap picker rows for Languages & Level
                item {
                    WarmSettingsGroup(
                        title = pickLocalized(support, "Language & Level", "Dil və səviyyə", "Dil ve Seviye"),
                    ) {
                        SettingsPickerRow(
                            icon = Icons.Filled.Language,
                            label = strings.uiLanguageLabel,
                            value = settings.uiLanguage.nativeName,
                            testTag = "setting_ui_lang",
                            onClick = { activePicker = PickerKind.UI_LANG },
                        )
                        WarmInsetDivider()
                        SettingsPickerRow(
                            icon = Icons.Filled.Translate,
                            label = strings.explanationLanguageLabel,
                            value = settings.supportLanguage.nativeName,
                            testTag = "setting_support_lang",
                            onClick = { activePicker = PickerKind.SUPPORT_LANG },
                        )
                        WarmInsetDivider()
                        SettingsPickerRow(
                            icon = Icons.Filled.School,
                            label = strings.targetLevelLabel,
                            value = settings.currentLevel.code,
                            testTag = "setting_cefr_level",
                            onClick = { activePicker = PickerKind.CEFR },
                        )
                    }
                }

                // Smooth interactive sliders for Daily Goal & Audio Speed + accent
                item {
                    WarmSettingsGroup(
                        title = pickLocalized(support, "Study Pace & Voice", "Temp və səs", "Tempo ve Ses"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            // Daily goal slider
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        pickLocalized(support, "Daily goal", "Gündəlik hədəf", "Günlük hedef"),
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        com.example.core.trf("{1} min / day", draftGoalMin.roundToInt()),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Slider(
                                    value = draftGoalMin,
                                    onValueChange = { draftGoalMin = it },
                                    onValueChangeFinished = {
                                        onDailyGoalsChange(draftGoalMin.roundToInt(), settings.dailyGoalCards)
                                    },
                                    valueRange = 5f..60f,
                                    steps = 10,
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                    ),
                                    modifier = Modifier.testTag("setting_daily_goal_slider"),
                                )
                            }

                            WarmInsetDivider()

                            // Audio speed slider
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        strings.voiceSpeedLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        "${String.format("%.2f", draftSpeed)}×",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Slider(
                                    value = draftSpeed,
                                    onValueChange = { draftSpeed = it },
                                    onValueChangeFinished = {
                                        val snapped = (draftSpeed * 20f).roundToInt() / 20f
                                        onAudioSpeedChange(snapped)
                                    },
                                    valueRange = 0.6f..1.4f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                    ),
                                    modifier = Modifier.testTag("setting_speed_slider"),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    pickLocalized(support, "Accent", "Ləhcə", "Aksan"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                listOf("de-DE" to "Germany", "de-AT" to "Austria", "de-CH" to "Swiss").forEach { (tag, label) ->
                                    FilterChip(
                                        selected = settings.germanRegionTag == tag,
                                        onClick = { onRegionChange(tag) },
                                        label = { Text(label) },
                                        shape = RoundedCornerShape(50),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }

                // Clean instant toggle switches
                item {
                    WarmSettingsGroup(
                        title = pickLocalized(support, "Offline & Downloads", "Oflayn və yükləmələr", "Çevrimdışı ve İndirmeler"),
                    ) {
                        SettingsToggleRow(
                            icon = if (settings.offlineModeOnly) Icons.Filled.WifiOff else Icons.Filled.Wifi,
                            title = strings.offlineOnlyLabel,
                            subtitle = pickLocalized(support, "Pause online AI & remote feeds", "Onlayn AI və xəbərləri dayandır", "Çevrimiçi AI ve akışları duraklat"),
                            checked = settings.offlineModeOnly,
                            onCheckedChange = onOfflineOnlyChange,
                        )
                        WarmInsetDivider()
                        SettingsToggleRow(
                            icon = Icons.Filled.Wifi,
                            title = strings.wifiOnlyLabel,
                            subtitle = pickLocalized(support, "Save mobile data for books & media", "Mobil internetə qənaət et", "Mobil veriyi koru"),
                            checked = settings.wifiOnlyDownloads,
                            onCheckedChange = onWifiOnlyChange,
                        )
                        WarmInsetDivider()
                        SettingsPickerRow(
                            icon = Icons.Filled.FolderOpen,
                            label = pickLocalized(support, "Storage folder", "Yükləmə qovluğu", "İndirme klasörü"),
                            value = if (hasCustomFolder) "Custom" else "Default",
                            testTag = "profile_choose_folder_button",
                            onClick = { folderPicker.launch(null) },
                        )
                        if (hasCustomFolder) {
                            TextButton(
                                onClick = onResetDownloadFolder,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 2.dp)
                                    .testTag("profile_reset_folder_button"),
                            ) {
                                Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(com.example.core.trf("Reset to default folder ({1})", activeFolderLabel))
                            }
                        }
                    }
                }

                // Expandable AI Tutor & Keys drawer (calmly tucked away)
                item { com.example.core.CheckForUpdatesButton() }

        item {
                    WarmSettingsGroup(
                        title = pickLocalized(support, "Advanced", "Əlavə ayarlar", "Gelişmiş"),
                    ) {
                        SettingsExpandableRow(
                            icon = Icons.Filled.Psychology,
                            title = pickLocalized(support, "AI Tutor & API Keys", "AI Müəllim və açarlar", "AI Öğretmen ve Anahtarlar"),
                            subtitle = settings.preferredAiProvider.displayName,
                            expanded = showAiExpanded,
                            onClick = { showAiExpanded = !showAiExpanded },
                        )
                        AnimatedVisibility(visible = showAiExpanded) {
                            Column(
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    AiProviderType.entries.forEach { p ->
                                        FilterChip(
                                            selected = settings.preferredAiProvider == p,
                                            onClick = { onAiProviderChange(p) },
                                            label = { Text(p.displayName) },
                                            shape = RoundedCornerShape(50),
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = { showApiSettingsDialog = true },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                ) {
                                    Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Manage API Keys & Test")
                                }
                            }
                        }

                        WarmInsetDivider()

                        SettingsExpandableRow(
                            icon = Icons.Filled.Cloud,
                            title = pickLocalized(support, "Cloud Sync & Google Account", "Bulud sinxronizasiyası", "Bulut Eşitleme"),
                            subtitle = cloudSyncStatus ?: pickLocalized(support, "Optional backup", "İstəyə bağlı ehtiyat", "İsteğe bağlı yedek"),
                            expanded = showCloudExpanded,
                            onClick = { showCloudExpanded = !showCloudExpanded },
                        )
                        AnimatedVisibility(visible = showCloudExpanded) {
                            Box(modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
                                CloudSyncCard(
                                    isBusy = cloudSyncBusy,
                                    statusMessage = cloudSyncStatus,
                                    onSetStatus = onSetCloudStatus,
                                    onSyncProfile = onSyncProfileToCloud,
                                    onUploadBackup = onUploadCloudBackup,
                                    onRestoreBackup = onRestoreCloudBackup,
                                )
                            }
                        }

                        WarmInsetDivider()

                        SettingsPickerRow(
                            icon = Icons.Filled.Save,
                            label = strings.backupRestoreLabel,
                            value = "JSON",
                            testTag = "setting_json_backup",
                            onClick = {
                                scope.launch {
                                    backupText = buildBackupJson()
                                    showBackupDialog = true
                                }
                            },
                        )

                        WarmInsetDivider()

                        SettingsPickerRow(
                            icon = Icons.Filled.DeleteOutline,
                            label = strings.clearDataLabel,
                            value = "",
                            isDestructive = true,
                            testTag = "setting_clear_data",
                            onClick = { showClearConfirm = true },
                        )
                    }
                }
            }

            // ─────────────────────────────────────────────────────────────────
            // TAB 2: CALM PROGRESS & ACHIEVEMENTS
            // ─────────────────────────────────────────────────────────────────
            ProfileTab.PROGRESS -> {
                item {
                    ProfileCalmHeroCard(
                        level = settings.currentLevel,
                        streakDays = streakDays,
                        weeklyMinutes = weeklyMinutes,
                        completedLessons = completedLessons,
                        totalLessons = lessons.size,
                        support = support,
                        privacyNote = strings.noAccountNote,
                    )
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CalmStatCard(
                                icon = Icons.Filled.School,
                                label = strings.statsLessons,
                                value = "$completedLessons/${lessons.size}",
                                sublabel = pickLocalized(support, "Completed", "Tamamlanıb", "Tamamlandı"),
                                modifier = Modifier.weight(1f),
                            )
                            CalmStatCard(
                                icon = Icons.Filled.Favorite,
                                label = strings.statsFavorites,
                                value = "$favCount",
                                sublabel = pickLocalized(support, "of ${vocab.size} words", "${vocab.size} sözdən", "${vocab.size} kelimeden"),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CalmStatCard(
                                icon = Icons.Filled.Style,
                                label = pickLocalized(support, "Flashcards", "Kartlar", "Kartlar"),
                                value = "$dueCards",
                                sublabel = pickLocalized(support, "due of ${flashcards.size}", "${flashcards.size} kartdan", "${flashcards.size} karttan"),
                                modifier = Modifier.weight(1f),
                            )
                            CalmStatCard(
                                icon = Icons.Filled.Quiz,
                                label = pickLocalized(support, "Exams", "İmtahanlar", "Sınavlar"),
                                value = if (examAttempts.isEmpty()) "—" else "$avgExamPct%",
                                sublabel = "${examAttempts.size} attempts",
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CalmStatCard(
                                icon = Icons.Filled.EditNote,
                                label = pickLocalized(support, "Writing", "Yazı", "Yazma"),
                                value = "${writingSubmissions.size}",
                                sublabel = "submissions",
                                modifier = Modifier.weight(1f),
                            )
                            CalmStatCard(
                                icon = Icons.Filled.DownloadDone,
                                label = pickLocalized(support, "Offline Packs", "Oflayn", "Çevrimdışı"),
                                value = "$installedPacks",
                                sublabel = "ready offline",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                item {
                    CalmStudyRhythmCard(
                        activity = activity,
                        dailyGoalMinutes = settings.dailyGoalMinutes,
                        dailyGoalCards = settings.dailyGoalCards,
                        support = support,
                        onDailyGoalsChange = onDailyGoalsChange,
                    )
                }
                item {
                    StudyInsightsCard(
                        activity = activity,
                        lessons = lessons,
                        flashcards = flashcards,
                        examAttempts = examAttempts,
                    )
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Filled.AcUnit, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Weekly Streak Freeze", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    com.example.core.trf("{1} left this week", streakFreeze.freezesRemaining),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            OutlinedButton(
                                onClick = { streakFreeze = LearnerExtrasStore.useStreakFreezeToday(extrasPrefs) },
                                enabled = streakFreeze.freezesRemaining > 0,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.height(48.dp),
                            ) { Text(com.example.core.tr(if (streakFreeze.freezesRemaining > 0) "Protect" else "Used")) }
                        }
                    }
                }
                item {
                    SectionHeading(strings.achievementsTitle)
                }
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        achievements.forEach { a ->
                            CalmAchievementCard(achievement = a, support = support)
                        }
                    }
                }
                item {
                    Button(
                        onClick = { pdfExportLauncher.launch("SprachWeg_Weekly_Report.pdf") },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(pdfStatusMsg ?: pickLocalized(support, "Export Weekly PDF Report", "Həftəlik PDF hesabat", "Haftalık PDF Raporu"))
                    }
                }
            }

            // ─────────────────────────────────────────────────────────────────
            // TAB 3: LIBRARY & REMINDERS
            // ─────────────────────────────────────────────────────────────────
            ProfileTab.LIBRARY -> {
                item {
                    WarmSettingsGroup(title = pickLocalized(support, "Your Library", "Kitabxanan", "Kitaplığın")) {
                        SettingsActionRow(
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            title = strings.vocabVaultTitle,
                            subtitle = "${vocab.size} words · favorites & notes",
                            onClick = onOpenVocabVault,
                        )
                        WarmInsetDivider()
                        SettingsActionRow(
                            icon = Icons.Filled.OndemandVideo,
                            title = pickLocalized(support, "Video & Audio Player", "Video və audio pleyer", "Video ve Ses Oynatıcı"),
                            subtitle = "Open local or downloaded lessons",
                            onClick = onOpenMediaPlayer,
                        )
                        WarmInsetDivider()
                        SettingsActionRow(
                            icon = Icons.Filled.DownloadDone,
                            title = strings.downloadsTitle,
                            subtitle = activeFolderLabel,
                            onClick = onOpenDownloads,
                        )
                        WarmInsetDivider()
                        SettingsActionRow(
                            icon = Icons.Filled.Speed,
                            title = pickLocalized(support, "Adaptive Placement Test", "Səviyyə testi", "Seviye Belirleme Testi"),
                            subtitle = "3-min check for A0–C2",
                            onClick = onOpenPlacementTest,
                        )
                        WarmInsetDivider()
                        SettingsActionRow(
                            icon = Icons.Filled.ErrorOutline,
                            title = pickLocalized(support, "Mistake Notebook", "Səhvlər dəftəri", "Hata Defteri"),
                            subtitle = "$openMistakeCount items waiting gently",
                            onClick = onOpenMistakeNotebook,
                        )
                    }
                }
                item {
                    DailyReminderCard()
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun WarmSettingsGroup(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = com.example.core.tr(title),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp),
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column { content() }
        }
    }
}

@Composable
private fun WarmInsetDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        thickness = 0.75.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
    )
}

@Composable
private fun SettingsPickerRow(
    icon: ImageVector,
    label: String,
    value: String,
    testTag: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit,
) {
    val fg = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (isDestructive) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                    else MaterialTheme.colorScheme.surfaceVariant
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(label, style = MaterialTheme.typography.bodyLarge, color = fg, modifier = Modifier.weight(1f))
        if (value.isNotBlank()) {
            Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(19.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(com.example.core.tr(title), style = MaterialTheme.typography.titleMedium)
            Text(com.example.core.tr(subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(com.example.core.tr(title), style = MaterialTheme.typography.bodyLarge)
            Text(com.example.core.tr(subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsExpandableRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    expanded: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(com.example.core.tr(title), style = MaterialTheme.typography.bodyLarge)
            Text(com.example.core.tr(subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
            contentDescription = if (expanded) "Collapse" else "Expand",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun WarmThemeSwatchRow(
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ThemeMode.entries.forEach { mode ->
            val isSelected = selected == mode
            val (bgPreview, accentPreview, label, icon) = when (mode) {
                ThemeMode.SYSTEM -> Quad(Color(0xFFCBBBA8), Color(0xFFB85A3A), "Auto", Icons.Filled.BrightnessAuto)
                ThemeMode.LIGHT -> Quad(Color(0xFFFBF6EF), Color(0xFFB85A3A), "Warm", Icons.Filled.LightMode)
                ThemeMode.DARK -> Quad(Color(0xFF1F1915), Color(0xFFE59779), "Walnut", Icons.Filled.DarkMode)
                ThemeMode.BLACK -> Quad(Color(0xFF000000), Color(0xFFE8A084), "OLED", Icons.Filled.Contrast)
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onSelect(mode) }
                    .testTag("theme_swatch_${mode.key}"),
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(bgPreview),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Selected",
                                tint = accentPreview,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = accentPreview,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

@Composable
private fun SimpleOptionDialog(
    title: String,
    options: List<Pair<String, Boolean>>,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(com.example.core.tr(title), style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEachIndexed { idx, (label, isSelected) ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onPick(idx) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface,
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(com.example.core.tr("Done")) }
        },
    )
}
