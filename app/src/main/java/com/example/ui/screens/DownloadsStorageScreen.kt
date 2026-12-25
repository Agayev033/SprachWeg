package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppStrings
import com.example.data.ai.GgufRuntimeStatus
import com.example.data.ai.NativeLlamaBridge
import com.example.data.database.DownloadItemEntity
import com.example.data.downloads.StorageSummary
import com.example.data.preferences.UserSettings
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader
import com.example.ui.components.formatBytes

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
    onSelectActiveGguf: (String) -> Unit,
    inspectGguf: (DownloadItemEntity) -> GgufRuntimeStatus,
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            var displayName = "model.gguf"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) {
                    displayName = cursor.getString(idx) ?: displayName
                }
            }
            onImportGguf(uri, displayName)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = strings.downloadsTitle,
            subtitle = "Offline packs & optional local GGUF models",
            onBack = onBack,
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Storage usage summary
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Local storage usage", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            "Database: ${formatBytes(storage.dbBytes)}  •  GGUF models: ${formatBytes(storage.ggufBytes)}  •  Packs: ${formatBytes(storage.otherMediaBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            "Device free space: ${formatBytes(storage.freeDeviceBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Wi-Fi-only downloads", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = settings.wifiOnlyDownloads, onCheckedChange = onWifiOnlyChange)
                        }
                    }
                }
            }

            // Honest local GGUF notice + local file import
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
                                "Native llama.cpp runtime is bundled in this build. Download or import any compatible .gguf model below to run AI Tutor fully offline on-device."
                            } else {
                                "Local GGUF models can be downloaded or imported directly below. This pure-Kotlin build does not bundle libsprachweg_llama.so; use scripts/build-llama-android.sh or the GitHub Actions workflow to compile llama.cpp, or use Built-in Gemini / Offline Rule Tutor."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("*/*")) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Filled.FileOpen, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Import local .gguf file from device")
                }
            }

            items(items, key = { it.id }) { item ->
                val isGguf = item.category == "gguf_model" || item.category == "local_import"
                val progress = if (item.totalBytes > 0L) (item.downloadedBytes.toFloat() / item.totalBytes).coerceIn(0f, 1f) else 0f
                val ggufStatus = if (isGguf && item.status == "completed") inspectGguf(item) else null

                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CefrBadge(item.cefrLevel.ifBlank { "Pack" })
                            Text(item.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            if (item.remoteUrl.isNotBlank() || item.category == "local_import") {
                                IconButton(onClick = { onDelete(item.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = strings.deleteLabel)
                                }
                            }
                        }
                        Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                            Text(
                                "${formatBytes(item.totalBytes)} · Status: ${item.status}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.status == "completed") MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (item.errorMessage.isNotBlank()) {
                            Text(item.errorMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        when (ggufStatus) {
                            is GgufRuntimeStatus.Ready -> Text(
                                "llama.cpp runtime ready — select below to chat fully offline.",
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
                        if (item.remoteUrl.isNotBlank() && item.status != "completed") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (item.status == "downloading") {
                                    OutlinedButton(onClick = { onPause(item.id) }) {
                                        Icon(Icons.Filled.Pause, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Pause")
                                    }
                                } else {
                                    Button(onClick = { onStartOrResume(item.id) }) {
                                        Icon(Icons.Filled.Download, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (item.downloadedBytes > 0) "Resume" else "Download")
                                    }
                                }
                            }
                        } else if (isGguf && item.status == "completed") {
                            OutlinedButton(onClick = { onSelectActiveGguf(item.id) }) {
                                Text(if (settings.activeGgufModelId == item.id) "Selected model" else "Set as active GGUF")
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
