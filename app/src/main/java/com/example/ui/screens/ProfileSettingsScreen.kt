package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.AiProviderType
import com.example.core.CefrLevel
import com.example.core.LocalAppStrings
import com.example.core.SupportLanguage
import com.example.core.ThemeMode
import com.example.core.UiLanguage
import com.example.core.pickLocalized
import com.example.data.ai.AiProviderCatalog
import com.example.data.ai.ConnectionTestResult
import com.example.data.database.AchievementEntity
import com.example.data.database.DailyActivityEntity
import com.example.data.database.DownloadItemEntity
import com.example.data.database.ExamAttemptEntity
import com.example.data.database.FlashcardEntity
import com.example.data.database.LessonEntity
import com.example.data.database.VocabEntry
import com.example.data.database.WritingSubmissionEntity
import com.example.data.downloads.DownloadFolderHelper
import com.example.data.preferences.UserSettings
import com.example.ui.components.EditorialCard
import com.example.ui.components.SectionHeading
import kotlinx.coroutines.launch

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
) {
    val strings = LocalAppStrings.current
    val support = settings.supportLanguage
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showApiSettingsDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var backupText by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }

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
            title = { Text("Local JSON Backup & Restore") },
            text = {
                OutlinedTextField(
                    value = backupText,
                    onValueChange = { backupText = it },
                    label = { Text("Backup JSON (copy to save or paste to restore)") },
                    minLines = 6,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = { onRestoreJson(backupText); showBackupDialog = false }) { Text("Restore JSON") }
            },
            dismissButton = {
                TextButton(onClick = { showBackupDialog = false }) { Text("Close") }
            },
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear local learning data?") },
            text = { Text("This deletes your lesson progress, AI chat history, exam history, and encrypted API keys on this device.") },
            confirmButton = {
                TextButton(onClick = { onClearAllData(); showClearConfirm = false }) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Page heading
        item {
            Text(strings.navProfile, style = MaterialTheme.typography.displayMedium)
        }

        // Calm sunlit hero learner card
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

        // Detailed progress overview (2x3 calm grid)
        item {
            SectionHeading(pickLocalized(support, "Progress Overview", "İrəliləyiş icmalı", "İlerleme Özeti"))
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
                        sublabel = pickLocalized(support, "${examAttempts.size} attempts", "${examAttempts.size} cəhd", "${examAttempts.size} deneme"),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CalmStatCard(
                        icon = Icons.Filled.EditNote,
                        label = pickLocalized(support, "Writing", "Yazı", "Yazma"),
                        value = "${writingSubmissions.size}",
                        sublabel = pickLocalized(support, "submissions", "təqdimat", "çalışma"),
                        modifier = Modifier.weight(1f),
                    )
                    CalmStatCard(
                        icon = Icons.Filled.DownloadDone,
                        label = pickLocalized(support, "Offline Packs", "Oflayn paketlər", "Çevrimdışı Paket"),
                        value = "$installedPacks",
                        sublabel = pickLocalized(support, "ready offline", "oflayn hazırdır", "çevrimdışı hazır"),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Calm study rhythm chart + gentle daily goals
        item {
            CalmStudyRhythmCard(
                activity = activity,
                dailyGoalMinutes = settings.dailyGoalMinutes,
                dailyGoalCards = settings.dailyGoalCards,
                support = support,
                onDailyGoalsChange = onDailyGoalsChange,
            )
        }

        // Quick Shortcuts
        item {
            SectionHeading(pickLocalized(support, "Your Library", "Kitabxanan", "Kitaplığın"))
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ProfileShortcutRow(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    iconTint = MaterialTheme.colorScheme.primary,
                    title = strings.vocabVaultTitle,
                    subtitle = pickLocalized(
                        support,
                        "${vocab.size} words · Search, favorites, notes, import",
                        "${vocab.size} söz · Axtarış, seçilmişlər, qeydlər",
                        "${vocab.size} kelime · Arama, favoriler, notlar",
                    ),
                    onClick = onOpenVocabVault,
                )
                ProfileShortcutRow(
                    icon = Icons.Filled.OndemandVideo,
                    iconTint = MaterialTheme.colorScheme.secondary,
                    title = pickLocalized(support, "Video & Audio Player", "Video və audio pleyer", "Video ve Ses Oynatıcı"),
                    subtitle = pickLocalized(
                        support,
                        "Play downloaded lessons or local MP4/MP3/WebM files",
                        "Yüklənmiş dərsləri və ya lokal MP4/MP3/WebM fayllarını oxut",
                        "İndirilen dersleri veya yerel MP4/MP3/WebM dosyalarını oynat",
                    ),
                    onClick = onOpenMediaPlayer,
                )
                ProfileShortcutRow(
                    icon = Icons.Filled.DownloadDone,
                    iconTint = MaterialTheme.colorScheme.tertiary,
                    title = strings.downloadsTitle,
                    subtitle = activeFolderLabel,
                    onClick = onOpenDownloads,
                )
            }
        }

        // Detailed Achievements shelf
        item { SectionHeading(strings.achievementsTitle) }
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

        // Breathable grouped Settings cards
        item { SectionHeading(strings.settingsTitle) }

        // Card 1: Language & CEFR Level
        item {
            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SettingsCardTitle(
                        icon = Icons.Filled.Translate,
                        title = pickLocalized(support, "Language & Level", "Dil və səviyyə", "Dil ve Seviye"),
                    )
                    Text(strings.uiLanguageLabel, style = MaterialTheme.typography.titleSmall)
                    Text(strings.uiLanguageSyncNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UiLanguage.entries.forEach { lang ->
                            FilterChip(selected = settings.uiLanguage == lang, onClick = { onUiLangChange(lang) }, label = { Text(lang.nativeName) })
                        }
                    }
                    Text(strings.explanationLanguageLabel, style = MaterialTheme.typography.titleSmall)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SupportLanguage.entries.forEach { lang ->
                            FilterChip(selected = settings.supportLanguage == lang, onClick = { onSupportLangChange(lang) }, label = { Text(lang.nativeName) })
                        }
                    }
                    Text(strings.targetLevelLabel, style = MaterialTheme.typography.titleSmall)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CefrLevel.entries.forEach { lvl ->
                            FilterChip(selected = settings.currentLevel == lvl, onClick = { onLevelChange(lvl) }, label = { Text(lvl.code) })
                        }
                    }
                }
            }
        }

        // Card 2: Appearance & Calm Audio
        item {
            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SettingsCardTitle(
                        icon = Icons.Filled.Palette,
                        title = pickLocalized(support, "Appearance & Audio", "Görünüş və səs", "Görünüm ve Ses"),
                    )
                    Text(strings.themeLabel, style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(selected = settings.themeMode == mode, onClick = { onThemeChange(mode) }, label = { Text(mode.name.lowercase().replaceFirstChar(Char::titlecase)) })
                        }
                    }
                    Text("${strings.voiceSpeedLabel} (${settings.audioSpeed}x)", style = MaterialTheme.typography.titleSmall)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("de-DE" to "DE", "de-AT" to "AT", "de-CH" to "CH").forEach { (tag, label) ->
                            FilterChip(selected = settings.germanRegionTag == tag, onClick = { onRegionChange(tag) }, label = { Text(label) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0.75f, 0.9f, 1.0f, 1.2f).forEach { spd ->
                            FilterChip(selected = settings.audioSpeed == spd, onClick = { onAudioSpeedChange(spd) }, label = { Text("${spd}x") })
                        }
                    }
                }
            }
        }

        // Card 3: Downloads & Storage Folder
        item {
            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SettingsCardTitle(
                        icon = Icons.Filled.FolderOpen,
                        title = pickLocalized(support, "Downloads & Storage Folder", "Yükləmə qovluğu", "İndirme Klasörü"),
                    )
                    Surface(
                        color = if (hasCustomFolder) {
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                if (hasCustomFolder) {
                                    pickLocalized(support, "Custom folder", "Seçilmiş qovluq", "Özel klasör")
                                } else {
                                    pickLocalized(support, "Default safe folder", "Standart təhlükəsiz qovluq", "Varsayılan güvenli klasör")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(activeFolderLabel, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { folderPicker.launch(null) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("profile_choose_folder_button"),
                        ) {
                            Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(pickLocalized(support, "Choose folder", "Qovluq seç", "Klasör seç"))
                        }
                        if (hasCustomFolder) {
                            OutlinedButton(
                                onClick = onResetDownloadFolder,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("profile_reset_folder_button"),
                            ) {
                                Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(pickLocalized(support, "Default", "Standart", "Varsayılan"))
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.wifiOnlyLabel, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = settings.wifiOnlyDownloads, onCheckedChange = onWifiOnlyChange)
                    }
                }
            }
        }

        // Card 4: AI Tutor & Offline Mode
        item {
            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SettingsCardTitle(
                        icon = Icons.Filled.Psychology,
                        title = pickLocalized(support, "AI Tutor & Offline Mode", "AI Müəllim və oflayn rejim", "Yapay Zeka Öğretmen ve Çevrimdışı"),
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.offlineOnlyLabel, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = settings.offlineModeOnly, onCheckedChange = onOfflineOnlyChange)
                    }
                    Text(strings.aiProviderLabel, style = MaterialTheme.typography.titleSmall)
                    val activeModel = settings.modelFor(
                        settings.preferredAiProvider,
                        AiProviderCatalog.defaultModel(settings.preferredAiProvider),
                    )
                    Text(
                        text = if (activeModel.isNotBlank()) "${settings.preferredAiProvider.displayName} · $activeModel" else settings.preferredAiProvider.displayName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AiProviderType.entries.forEach { p ->
                            FilterChip(selected = settings.preferredAiProvider == p, onClick = { onAiProviderChange(p) }, label = { Text(p.displayName) })
                        }
                    }
                    OutlinedButton(
                        onClick = { showApiSettingsDialog = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("AI API Keys, Models & Test Connection")
                    }
                }
            }
        }

        // Card 5: Data & Backup
        item {
            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        pickLocalized(support, "Data, Backup & Reset", "Məlumat və ehtiyat nüsxə", "Veri, Yedekleme ve Sıfırlama"),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    backupText = buildBackupJson()
                                    showBackupDialog = true
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) { Text(strings.backupRestoreLabel) }
                        Button(
                            onClick = { showClearConfirm = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) { Text(strings.clearDataLabel) }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun SettingsCardTitle(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun ProfileShortcutRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    EditorialCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(icon, contentDescription = null, tint = iconTint)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
        }
    }
}
