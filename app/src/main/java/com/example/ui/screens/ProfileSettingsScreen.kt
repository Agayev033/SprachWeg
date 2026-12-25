package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.core.AiProviderType
import com.example.core.CefrLevel
import com.example.core.LocalAppStrings
import com.example.core.SupportLanguage
import com.example.core.ThemeMode
import com.example.core.UiLanguage
import com.example.core.pickLocalized
import com.example.data.database.AchievementEntity
import com.example.data.database.DailyActivityEntity
import com.example.data.database.LessonEntity
import com.example.data.database.VocabEntry
import com.example.data.preferences.UserSettings
import com.example.ui.components.EditorialCard
import com.example.ui.components.SectionHeading
import kotlinx.coroutines.launch

@Composable
fun ProfileSettingsScreen(
    settings: UserSettings,
    lessons: List<LessonEntity>,
    vocab: List<VocabEntry>,
    activity: List<DailyActivityEntity>,
    achievements: List<AchievementEntity>,
    streakDays: Int,
    onOpenVocabVault: () -> Unit,
    onOpenDownloads: () -> Unit,
    onUiLangChange: (UiLanguage) -> Unit,
    onSupportLangChange: (SupportLanguage) -> Unit,
    onLevelChange: (CefrLevel) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onAudioSpeedChange: (Float) -> Unit,
    onRegionChange: (String) -> Unit,
    onOfflineOnlyChange: (Boolean) -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit,
    onAiProviderChange: (AiProviderType) -> Unit,
    onSaveCustomEndpoint: (String, String) -> Unit,
    onSaveApiKey: (AiProviderType, String) -> Unit,
    hasApiKey: (AiProviderType) -> Boolean,
    onDeleteApiKey: (AiProviderType) -> Unit,
    buildBackupJson: suspend () -> String,
    onRestoreJson: (String) -> Unit,
    onClearAllData: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val support = settings.supportLanguage
    val scope = rememberCoroutineScope()

    var showKeyDialog by remember { mutableStateOf<AiProviderType?>(null) }
    var apiKeyDraft by remember { mutableStateOf("") }
    var baseUrlDraft by remember(settings.customApiBaseUrl) { mutableStateOf(settings.customApiBaseUrl) }
    var modelDraft by remember(settings.customApiModel) { mutableStateOf(settings.customApiModel) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var backupText by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }

    val completedLessons = lessons.count { it.isCompleted }
    val favCount = vocab.count { it.isFavorite }

    if (showKeyDialog != null) {
        val prov = showKeyDialog!!
        AlertDialog(
            onDismissRequest = { showKeyDialog = null; apiKeyDraft = "" },
            title = { Text("Configure ${prov.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Stored encrypted via Android Keystore (AES-256-GCM). Never logged or hardcoded.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = apiKeyDraft,
                        onValueChange = { apiKeyDraft = it },
                        label = { Text(if (hasApiKey(prov)) "Replace saved API key" else "API key") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (prov == AiProviderType.CUSTOM_COMPAT) {
                        OutlinedTextField(
                            value = baseUrlDraft,
                            onValueChange = { baseUrlDraft = it },
                            label = { Text("Base URL (https://.../v1/)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (prov != AiProviderType.GEMINI_BUILTIN && prov != AiProviderType.LOCAL_GGUF) {
                        OutlinedTextField(
                            value = modelDraft,
                            onValueChange = { modelDraft = it },
                            label = { Text("Model ID") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (apiKeyDraft.isNotBlank()) onSaveApiKey(prov, apiKeyDraft)
                    onSaveCustomEndpoint(baseUrlDraft, modelDraft)
                    apiKeyDraft = ""
                    showKeyDialog = null
                }) { Text(strings.saveLabel) }
            },
            dismissButton = {
                Row {
                    if (hasApiKey(prov)) {
                        TextButton(onClick = { onDeleteApiKey(prov); showKeyDialog = null }) {
                            Text(strings.deleteLabel, color = MaterialTheme.colorScheme.error)
                        }
                    }
                    TextButton(onClick = { showKeyDialog = null; apiKeyDraft = "" }) { Text(strings.cancelLabel) }
                }
            },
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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text(strings.navProfile, style = MaterialTheme.typography.displayMedium)
                Text(strings.noAccountNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Stats snapshot
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(strings.statsLessons, "$completedLessons/${lessons.size}", Modifier.weight(1f))
                StatTile(strings.statsFavorites, "$favCount", Modifier.weight(1f))
                StatTile(strings.statsStreak, "${streakDays}d", Modifier.weight(1f))
            }
        }

        // Mini weekly activity chart
        item {
            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.weeklyMinutesTitle, style = MaterialTheme.typography.titleMedium)
                    val bars = activity.take(7).reversed()
                    val maxMin = (bars.maxOfOrNull { it.minutesStudied } ?: 10).coerceAtLeast(10)
                    Row(
                        modifier = Modifier.fillMaxWidth().height(72.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        if (bars.isEmpty()) {
                            Text("Start a lesson to see your study rhythm here.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            bars.forEach { d ->
                                val h = (d.minutesStudied.toFloat() / maxMin * 52f).coerceAtLeast(4f)
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 18.dp, height = h.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(d.dateIso.takeLast(2), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Shortcuts: Vocabulary Vault & Downloads
        item {
            EditorialCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenVocabVault) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Filled.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.vocabVaultTitle, style = MaterialTheme.typography.titleMedium)
                        Text("${vocab.size} words · Search, favorites, notes, import", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                }
            }
        }
        item {
            EditorialCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenDownloads) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Filled.DownloadDone, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.downloadsTitle, style = MaterialTheme.typography.titleMedium)
                        Text("Offline packs, storage & optional local GGUF models", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                }
            }
        }

        // Achievements
        item { SectionHeading(strings.achievementsTitle) }
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                achievements.forEach { a ->
                    EditorialCard(
                        containerColor = if (a.isUnlocked) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = if (a.isUnlocked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(pickLocalized(support, a.titleEn, a.titleAz, a.titleTr), style = MaterialTheme.typography.titleSmall)
                            Text("${a.currentValue}/${a.targetValue}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Settings Panel
        item { SectionHeading(strings.settingsTitle) }
        item {
            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(strings.uiLanguageLabel, style = MaterialTheme.typography.titleSmall)
                    Text(
                        strings.uiLanguageSyncNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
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

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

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

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.offlineOnlyLabel, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = settings.offlineModeOnly, onCheckedChange = onOfflineOnlyChange)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.wifiOnlyLabel, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = settings.wifiOnlyDownloads, onCheckedChange = onWifiOnlyChange)
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(strings.aiProviderLabel, style = MaterialTheme.typography.titleSmall)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AiProviderType.entries.forEach { p ->
                            FilterChip(selected = settings.preferredAiProvider == p, onClick = { onAiProviderChange(p) }, label = { Text(p.displayName) })
                        }
                    }
                    if (settings.preferredAiProvider.requiresKey) {
                        OutlinedButton(onClick = { showKeyDialog = settings.preferredAiProvider }) {
                            Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(if (hasApiKey(settings.preferredAiProvider)) "Update encrypted API key" else "Add encrypted API key")
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    backupText = buildBackupJson()
                                    showBackupDialog = true
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text(strings.backupRestoreLabel) }
                        Button(
                            onClick = { showClearConfirm = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f),
                        ) { Text(strings.clearDataLabel) }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    EditorialCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
