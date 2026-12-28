package com.example.ui.screens

import com.example.core.tr
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppStrings
import com.example.data.ai.GgufRuntimeStatus
import com.example.data.ai.NativeLlamaBridge
import com.example.data.database.DownloadItemEntity
import com.example.data.downloads.DownloadFolderHelper
import com.example.data.downloads.StorageSummary
import com.example.data.preferences.UserSettings
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader
import com.example.ui.components.formatBytes

private fun queryDisplayNameAndSize(context: Context, uri: Uri, fallbackName: String): Pair<String, Long> {
    var displayName = fallbackName
    var sizeBytes = 0L
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
        if (cursor.moveToFirst()) {
            if (nameIdx >= 0) displayName = cursor.getString(nameIdx) ?: fallbackName
            if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
        }
    }
    return displayName to sizeBytes
}

@Composable
fun DownloadsStorageScreen(
    items: List<DownloadItemEntity>,
    storage: StorageSummary,
    settings: UserSettings,
    onBack: () -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit,
    onStartOrResume: (String) -> Unit,
    onPause: (String) -> Unit,
    onDelete: (String) -> Unit,
    onImportGguf: (Uri, String) -> Unit,
    onImportMedia: (Uri, String, String, Long) -> Unit = { _, _, _, _ -> },
    onImportCoursePack: (Uri, String) -> Unit = { _, _ -> },
    onImportFlashcardDeck: (Uri, String) -> Unit = { _, _ -> },
    onImportExamPack: (Uri, String) -> Unit = { _, _ -> },
    onSelectActiveGguf: (String) -> Unit,
    onSetDownloadFolder: (Uri) -> Unit = {},
    onResetDownloadFolder: () -> Unit = {},
    onPlayMedia: (title: String, url: String, subtitle: String, licenseNote: String) -> Unit = { _, _, _, _ -> },
    inspectGguf: (DownloadItemEntity) -> GgufRuntimeStatus,
    initialFilter: String = "all",
    onOpenOfficial: () -> Unit = {},
) {
    BackHandler { onBack() }
    val extras = rememberExtras()
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var filter by remember(initialFilter) { mutableStateOf(initialFilter) }

    val ggufPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val (name, _) = queryDisplayNameAndSize(context, uri, "model.gguf")
            onImportGguf(uri, name)
        }
    }
    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val (name, size) = queryDisplayNameAndSize(context, uri, "german_media.mp4")
            val mime = context.contentResolver.getType(uri).orEmpty()
            onImportMedia(uri, name, mime, size)
        }
    }
    val coursePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val (name, _) = queryDisplayNameAndSize(context, uri, "course_pack.json")
            onImportCoursePack(uri, name)
        }
    }
    val cardsPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val (name, _) = queryDisplayNameAndSize(context, uri, "anki_deck.tsv")
            onImportFlashcardDeck(uri, name)
        }
    }
    val examPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val (name, _) = queryDisplayNameAndSize(context, uri, "exam_pack.json")
            onImportExamPack(uri, name)
        }
    }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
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

    val filteredItems = remember(items, filter) {
        val list = when (filter) {
            "gguf" -> items.filter { it.category == "gguf_model" || it.category == "local_import" }
            "exam" -> items.filter { it.category == "exam_pack" }
            "cards" -> items.filter { it.category == "flashcard_pack" }
            "course" -> items.filter { it.category == "course_pack" }
            "media" -> items.filter { it.category == "media_pack" }
            else -> items
        }
        list.sortedWith(compareBy<DownloadItemEntity> {
            when (it.category) {
                "flashcard_pack" -> 0
                "exam_pack" -> 1
                "course_pack" -> 2
                "media_pack" -> 3
                "local_import" -> 4
                else -> 5
            }
        }.thenBy { if (it.integrityNote.startsWith("local_") || it.category == "local_import") 0 else 1 }
            .thenBy { it.totalBytes })
    }

    val ggufCount = remember(items) { items.count { it.category == "gguf_model" || it.category == "local_import" } }
    val examCount = remember(items) { items.count { it.category == "exam_pack" } }
    val deckCount = remember(items) { items.count { it.category == "flashcard_pack" } }
    val courseCount = remember(items) { items.count { it.category == "course_pack" } }
    val mediaCount = remember(items) { items.count { it.category == "media_pack" } }

    val activeFolderLabel = DownloadFolderHelper.formatFolderLabel(
        settings.downloadFolderUri,
        settings.downloadFolderLabel,
    )
    val hasCustomFolder = settings.downloadFolderUri.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = strings.downloadsTitle,
            subtitle = "$courseCount courses · $deckCount decks · $examCount exams · $mediaCount media · $ggufCount AI",
            onBack = onBack,
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Storage usage & download folder card
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(tr("Local storage & download folder"), style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            com.example.core.trf("Database: {1}  •  GGUF models: {2}  •  Packs & Media: {3}", formatBytes(storage.dbBytes), formatBytes(storage.ggufBytes), formatBytes(storage.otherMediaBytes)),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            com.example.core.trf("Device free space: {1}", formatBytes(storage.freeDeviceBytes)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(tr("Active download folder"), style = MaterialTheme.typography.titleSmall)
                            Surface(
                                color = if (hasCustomFolder) {
                                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        Icons.Filled.FolderOpen,
                                        contentDescription = null,
                                        tint = if (hasCustomFolder) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        activeFolderLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { folderPicker.launch(null) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("choose_download_folder_button"),
                                ) {
                                    Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(tr("Choose folder"))
                                }
                                if (hasCustomFolder) {
                                    OutlinedButton(
                                        onClick = onResetDownloadFolder,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("reset_download_folder_button"),
                                    ) {
                                        Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(tr("Default"))
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(tr("Wi-Fi-only downloads"), style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = settings.wifiOnlyDownloads, onCheckedChange = onWifiOnlyChange)
                        }
                    }
                }
            }

            // Category filter chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        "all" to "${tr("All")} (${items.size + extras.count("all")})",
                        "media" to "${tr("Media & Audio")} (${mediaCount + extras.count("media")})",
                        "course" to "${tr("Courses")} (${courseCount + extras.count("course")})",
                        "cards" to "${tr("Card Decks")} (${deckCount + extras.count("cards")})",
                        "exam" to "${tr("Exams & Tests")} (${examCount + extras.count("exam")})",
                        "gguf" to "${tr("Local AI GGUF")} (${ggufCount + extras.count("gguf")})",
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = filter == key,
                            onClick = { filter = key },
                            label = { Text(label) },
                        )
                    }
                }
            }

            // Add Local Content card — makes every single category locally addable!
            item {
                Button(onClick = onOpenOfficial, modifier = Modifier.fillMaxWidth()) {
                    Text(tr("Official Goethe / DW materials"))
                }
            }

            item {
                ExtrasSection(extras, filter) { title, path -> onPlayMedia(title, path, "SprachWeg", "") }
            }

            if (filter == "all") {
                item {
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Filled.AddCircleOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(tr("Add local files from device"), style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                com.example.core.tr("Everything here can be added straight from your phone — videos/audio, custom courses, Anki decks, exam packs, and GGUF models."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                LocalImportChip(Icons.Filled.OndemandVideo, "Video / Audio", "import_local_media_chip") {
                                    mediaPicker.launch(arrayOf("video/*", "audio/*"))
                                }
                                LocalImportChip(Icons.Filled.MenuBook, "Course JSON", "import_local_course_chip") {
                                    coursePicker.launch(arrayOf("application/json", "text/*", "*/*"))
                                }
                                LocalImportChip(Icons.Filled.Style, "Anki Deck", "import_local_cards_chip") {
                                    cardsPicker.launch(arrayOf("*/*"))
                                }
                                LocalImportChip(Icons.Filled.Quiz, "Exam JSON", "import_local_exam_chip") {
                                    examPicker.launch(arrayOf("application/json", "text/*", "*/*"))
                                }
                                LocalImportChip(Icons.Filled.FileOpen, "GGUF Model", "import_local_gguf_chip") {
                                    ggufPicker.launch(arrayOf("*/*"))
                                }
                            }
                        }
                    }
                }
            }

            if (filter == "media") {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { mediaPicker.launch(arrayOf("video/*", "audio/*")) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("downloads_import_media_button"),
                        ) {
                            Icon(Icons.Filled.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Add local video / audio"))
                        }
                        OutlinedButton(
                            onClick = { onPlayMedia("", "", "", "") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("downloads_open_media_player_button"),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(com.example.core.tr("Player"))
                        }
                    }
                }
            }

            if (filter == "course") {
                item {
                    OutlinedButton(
                        onClick = { coursePicker.launch(arrayOf("application/json", "text/*", "*/*")) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("downloads_import_course_button"),
                    ) {
                        Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(com.example.core.tr("Import local course pack (.json)"))
                    }
                }
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                "Original offline course tracks (24 extra lessons) or import your own JSON pack ({ \"title\", \"cefrLevel\", \"lessons\": [...], \"vocab\": [...] }). Installed packs appear in the Learn tab.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }

            if (filter == "cards") {
                item {
                    OutlinedButton(
                        onClick = { cardsPicker.launch(arrayOf("*/*")) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("downloads_import_cards_button"),
                    ) {
                        Icon(Icons.Filled.Style, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(com.example.core.tr("Import local Anki deck (.apkg / .tsv / .csv / .txt)"))
                    }
                }
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                com.example.core.tr("Goethe-Institut publishes free official A1–B1 wordlists (not official .apkg files). These decks cover Goethe, telc/DTZ, ÖSD (D-A-CH) & TestDaF offline, and you can also import local Anki files."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }

            if (filter == "exam") {
                item {
                    OutlinedButton(
                        onClick = { examPicker.launch(arrayOf("application/json", "text/*", "*/*")) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("downloads_import_exam_button"),
                    ) {
                        Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(com.example.core.tr("Import local exam database (.json)"))
                    }
                }
            }

            // Honest local GGUF notice
            if (filter == "all" || filter == "gguf") {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(18.dp))
                            Text(
                                if (NativeLlamaBridge.isAvailable) {
                                    "Native llama.cpp runtime is bundled. Pick a model matched to your RAM (EuroLLM-1.7B / Qwen2.5-1.5B for 4 GB RAM, Qwen2.5-3B for 6 GB, Gemma-3-4B / Phi-4-Mini for 8 GB, EuroLLM-9B / Qwen2.5-7B for 12+ GB)."
                                } else {
                                    "Browse 12 verified public GGUF models from Hugging Face (271 MB → 5.58 GB) or import your own. Pure-Kotlin cloud builds omit libsprachweg_llama.so; compile via scripts/build-llama-android.sh or GitHub Actions to run locally on-device."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
                if (filter == "gguf") {
                    item {
                        OutlinedButton(
                            onClick = { ggufPicker.launch(arrayOf("*/*")) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("downloads_import_gguf_button"),
                        ) {
                            Icon(Icons.Filled.FileOpen, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(com.example.core.tr("Import local .gguf file from device"))
                        }
                    }
                }
            }

            items(filteredItems, key = { it.id }) { item ->
                val isGguf = item.category == "gguf_model" || item.category == "local_import"
                val isExamPack = item.category == "exam_pack"
                val isFlashPack = item.category == "flashcard_pack"
                val isMediaPack = item.category == "media_pack"
                val isLocalImport = item.category == "local_import" || item.integrityNote.startsWith("local_")
                val isInstallableCoursePack = item.category == "course_pack" &&
                    com.example.data.seed.SeedOfflineCoursePacks.packById(item.id) != null
                val progress = if (item.totalBytes > 0L) (item.downloadedBytes.toFloat() / item.totalBytes).coerceIn(0f, 1f) else 0f
                val ggufStatus = if (isGguf && item.status == "completed") inspectGguf(item) else null
                val canDelete = item.remoteUrl.isNotBlank() || isLocalImport ||
                    ((isExamPack || isFlashPack || isInstallableCoursePack) && item.status == "completed")

                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CefrBadge(item.cefrLevel.ifBlank { "Pack" })
                            Text(com.example.core.tr(item.title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            if (canDelete) {
                                IconButton(onClick = { onDelete(item.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = strings.deleteLabel)
                                }
                            }
                        }
                        Text(com.example.core.tr(item.subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (item.ramHint.isNotBlank()) {
                            Text(item.ramHint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        if (item.status == "downloading" || (item.downloadedBytes > 0 && item.status != "completed")) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                            )
                            Text(
                                "${formatBytes(item.downloadedBytes)} / ${formatBytes(item.totalBytes)} · ${item.status}",
                                style = MaterialTheme.typography.labelSmall,
                            )
                        } else {
                            val statusPrefix = if (isLocalImport) "Local import" else "Status: ${item.status}"
                            Text(
                                "${formatBytes(item.totalBytes)} · $statusPrefix",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.status == "completed") MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (item.errorMessage.isNotBlank()) {
                            Text(item.errorMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        when (ggufStatus) {
                            is GgufRuntimeStatus.Ready -> Text(
                                com.example.core.tr("llama.cpp runtime ready — select below to chat fully offline."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                            is GgufRuntimeStatus.DownloadedRuntimeUnavailable -> Text(
                                ggufStatus.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                            else -> Unit
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (isMediaPack) {
                                val playTarget = if (item.status == "completed" && item.localPath.isNotBlank()) item.localPath else item.remoteUrl
                                OutlinedButton(
                                    onClick = { onPlayMedia(item.title, playTarget, item.subtitle, item.integrityNote) },
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(com.example.core.tr(if (item.status == "completed") "Play offline" else "Stream"))
                                }
                            }
                            if ((item.remoteUrl.isNotBlank() || isExamPack || isFlashPack || isInstallableCoursePack) && item.status != "completed") {
                                if (item.status == "downloading") {
                                    OutlinedButton(onClick = { onPause(item.id) }, modifier = Modifier.height(48.dp)) {
                                        Icon(Icons.Filled.Pause, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text(tr("Pause"))
                                    }
                                } else {
                                    Button(onClick = { onStartOrResume(item.id) }, modifier = Modifier.height(48.dp)) {
                                        Icon(Icons.Filled.Download, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            com.example.core.tr(when {
                                                isInstallableCoursePack -> "Install course"
                                                isFlashPack -> "Install deck"
                                                isExamPack -> "Install exam DB"
                                                item.downloadedBytes > 0 -> "Resume"
                                                else -> "Download"
                                            }
                                        ))
                                    }
                                }
                            } else if (isGguf && item.status == "completed") {
                                OutlinedButton(onClick = { onSelectActiveGguf(item.id) }, modifier = Modifier.height(48.dp)) {
                                    Text(com.example.core.tr(if (settings.activeGgufModelId == item.id) "Selected model" else "Set as active GGUF"))
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun LocalImportChip(
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .height(48.dp)
            .testTag(tag),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(label)
    }
}
