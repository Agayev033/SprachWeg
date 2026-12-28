package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.pickLocalized
import com.example.data.database.DownloadItemEntity
import com.example.data.preferences.UserSettings
import com.example.data.seed.SeedOpenMedia
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.SectionHeading
import com.example.ui.components.SubScreenHeader
import com.example.ui.components.formatBytes
import java.io.File

private fun isVideoDownload(item: DownloadItemEntity): Boolean {
    val mime = item.mimeType.lowercase()
    val path = "${item.title} ${item.localPath} ${item.remoteUrl}".lowercase()
    return mime.startsWith("video/") || item.cefrLevel.equals("Video", ignoreCase = true) ||
        path.endsWith(".mp4") || path.endsWith(".webm") || path.endsWith(".mkv") || path.endsWith(".mov")
}

private fun queryPickedFileInfo(context: Context, uri: Uri, fallbackName: String): Pair<String, Long> {
    var name = fallbackName
    var size = 0L
    runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst()) {
                if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: fallbackName
                if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
            }
        }
    }
    return name to size
}

@Composable
fun VideoCatalogScreen(
    downloads: List<DownloadItemEntity>,
    bundledSubtitles: Map<String, String>,
    settings: UserSettings,
    onBack: () -> Unit,
    onPlayMedia: (
        itemId: String,
        title: String,
        url: String,
        subtitle: String,
        licenseNote: String,
        subtitlePath: String,
        startFullscreen: Boolean,
    ) -> Unit,
    onStartDownload: (String) -> Unit,
    onDeleteDownload: (String) -> Unit,
    onImportLocalMedia: (Uri, String, String, Long) -> Unit,
    onAttachSubtitle: (itemId: String, uri: Uri, displayName: String) -> Unit,
    onOpenPronunciation: () -> Unit,
    onOpenFlashcards: () -> Unit,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val support = com.example.core.LocalSupportLanguage.current
    var filter by remember { mutableStateOf("all") }
    var pendingSubtitleItemId by remember { mutableStateOf<String?>(null) }

    val localMediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val (name, size) = queryPickedFileInfo(context, uri, "german_video.mp4")
            val mime = context.contentResolver.getType(uri) ?: "video/mp4"
            onImportLocalMedia(uri, name, mime, size)
        }
    }

    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val targetId = pendingSubtitleItemId
        pendingSubtitleItemId = null
        if (uri != null && !targetId.isNullOrBlank()) {
            val (name, _) = queryPickedFileInfo(context, uri, "subtitles.srt")
            onAttachSubtitle(targetId, uri, name)
        }
    }

    val downloadedMedia = remember(downloads) {
        downloads.filter { it.category == "media_pack" && it.status == "completed" && it.localPath.isNotBlank() }
    }

    val filteredDownloaded = remember(downloadedMedia, bundledSubtitles, filter) {
        when (filter) {
            "subtitles" -> downloadedMedia.filter { !bundledSubtitles[it.id].isNullOrBlank() }
            "videos" -> downloadedMedia.filter { isVideoDownload(it) }
            "audio" -> downloadedMedia.filter { !isVideoDownload(it) }
            else -> downloadedMedia
        }
    }

    val showDirectPublicDomain = filter in listOf("all", "audio", "subtitles")
    val directEntries = remember(filter, bundledSubtitles) {
        if (filter == "subtitles") {
            SeedOpenMedia.directPlayableMedia.filter {
                it.subtitleUrl.isNotBlank() || !bundledSubtitles[it.id].isNullOrBlank()
            }
        } else {
            SeedOpenMedia.directPlayableMedia
        }
    }
    val showArchives = filter in listOf("all", "videos")
    val showChannels = filter in listOf("all", "videos")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = pickLocalized(support, "Video Catalog", "Video kataloq", "Video Kataloğu"),
            subtitle = pickLocalized(
                support,
                "Downloaded videos, full-screen playback & bundled subtitles",
                "Yüklənmiş videolar, tam ekran oxutma və altyazılar",
                "İndirilen videolar, tam ekran oynatma ve altyazılar",
            ),
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Quick actions & practice links inside the catalog
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { localMediaPicker.launch(arrayOf("video/*", "audio/*")) },
                        modifier = Modifier.height(48.dp).testTag("video_catalog_add_local_btn"),
                    ) {
                        Icon(Icons.Filled.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(pickLocalized(support, "Add local video", "Lokal video əlavə et", "Yerel video ekle"))
                    }
                    OutlinedButton(
                        onClick = onOpenPronunciation,
                        modifier = Modifier.height(48.dp).testTag("video_catalog_practice_speaking_btn"),
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(pickLocalized(support, "Shadowing", "Tələffüz", "Telaffuz"))
                    }
                    OutlinedButton(
                        onClick = onOpenFlashcards,
                        modifier = Modifier.height(48.dp).testTag("video_catalog_practice_cards_btn"),
                    ) {
                        Icon(Icons.Filled.Style, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(pickLocalized(support, "Flashcards", "Kartlar", "Kartlar"))
                    }
                }
            }

            // Filter chips
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val chips = listOf(
                        "all" to pickLocalized(support, "All", "Hamısı", "Tümü"),
                        "downloaded" to "${pickLocalized(support, "Downloaded", "Yüklənmiş", "İndirilenler")} (${downloadedMedia.size})",
                        "subtitles" to pickLocalized(support, "With Subtitles", "Altyazılı", "Altyazılı"),
                        "videos" to pickLocalized(support, "Videos", "Videolar", "Videolar"),
                        "audio" to pickLocalized(support, "Audio", "Audio", "Ses"),
                    )
                    chips.forEach { (key, label) ->
                        FilterChip(
                            selected = filter == key,
                            onClick = { filter = key },
                            label = { Text(label) },
                            modifier = Modifier.testTag("video_catalog_filter_$key"),
                        )
                    }
                }
            }

            // Section 1: Downloaded & Local Videos / Audio
            item {
                SectionHeading(
                    pickLocalized(
                        support,
                        "Downloaded & Local Library (${filteredDownloaded.size})",
                        "Yüklənmiş və lokal kitabxana (${filteredDownloaded.size})",
                        "İndirilen ve Yerel Kitaplık (${filteredDownloaded.size})",
                    )
                )
            }

            if (filteredDownloaded.isEmpty()) {
                item {
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                pickLocalized(
                                    support,
                                    "No downloaded videos or audio in this filter yet.",
                                    "Bu filtrdə hələ yüklənmiş video və ya audio yoxdur.",
                                    "Bu filtrede henüz indirilen video veya ses yok.",
                                ),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                pickLocalized(
                                    support,
                                    "Add any MP4/WebM/MKV/MP3 file from your device or download public-domain German stories below. Companion .srt/.vtt subtitles bundle automatically or can be attached to any item.",
                                    "Cihazından istənilən MP4/WebM/MKV/MP3 faylını əlavə et və ya aşağıdan ictimai mülkiyyət alman hekayələrini yüklə. .srt/.vtt altyazılarını istənilən videoya bağlaya bilərsən.",
                                    "Cihazınızdan MP4/WebM/MKV/MP3 ekleyin veya aşağıdan kamu malı Almanca kayıtları indirin. .srt/.vtt altyazıları otomatik paketlenir ya da sonradan eklenebilir.",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(filteredDownloaded, key = { "downloaded_${it.id}" }) { item ->
                    val isVideo = isVideoDownload(item)
                    val subPath = bundledSubtitles[item.id].orEmpty()
                    val hasSub = subPath.isNotBlank()
                    val subName = if (hasSub) File(subPath).name else ""
                    EditorialCard(modifier = Modifier.fillMaxWidth().testTag("video_item_${item.id}")) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    if (isVideo) Icons.Filled.OndemandVideo else Icons.Filled.Headphones,
                                    contentDescription = null,
                                    tint = if (isVideo) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(22.dp),
                                )
                                Text(
                                    com.example.core.tr(item.title),
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { onDeleteDownload(item.id) },
                                    modifier = Modifier.testTag("video_delete_${item.id}"),
                                ) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = pickLocalized(support, "Remove", "Sil", "Sil"),
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                CefrBadge(if (isVideo) "Video" else "Audio")
                                if (item.totalBytes > 0L) {
                                    Text(
                                        formatBytes(item.totalBytes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (hasSub) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                                        shape = RoundedCornerShape(8.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                Icons.Filled.ClosedCaption,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                "CC · $subName",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            )
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = {
                                        onPlayMedia(
                                            item.id,
                                            item.title,
                                            item.localPath,
                                            item.subtitle,
                                            item.integrityNote,
                                            subPath,
                                            false,
                                        )
                                    },
                                    modifier = Modifier.height(48.dp).testTag("video_play_${item.id}"),
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(pickLocalized(support, "Play", "Oxut", "Oynat"))
                                }
                                OutlinedButton(
                                    onClick = {
                                        onPlayMedia(
                                            item.id,
                                            item.title,
                                            item.localPath,
                                            item.subtitle,
                                            item.integrityNote,
                                            subPath,
                                            true,
                                        )
                                    },
                                    modifier = Modifier.height(48.dp).testTag("video_fullscreen_${item.id}"),
                                ) {
                                    Icon(Icons.Filled.Fullscreen, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(pickLocalized(support, "Full screen", "Tam ekran", "Tam ekran"))
                                }
                                OutlinedButton(
                                    onClick = {
                                        pendingSubtitleItemId = item.id
                                        subtitlePicker.launch(arrayOf("*/*"))
                                    },
                                    modifier = Modifier.height(48.dp).testTag("video_attach_sub_${item.id}"),
                                ) {
                                    Icon(Icons.Filled.Subtitles, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        com.example.core.tr(if (hasSub) {
                                            pickLocalized(support, "Update CC", "Altyazı dəyiş", "CC güncelle")
                                        } else {
                                            pickLocalized(support, "Add .srt/.vtt", "Altyazı bağla", ".srt/.vtt ekle")
                                        }
                                    ))
                                }
                            }
                        }
                    }
                }
            }

            // Section 2: Direct Public-Domain Stream & Download
            if (showDirectPublicDomain && directEntries.isNotEmpty()) {
                item {
                    SectionHeading(
                        pickLocalized(
                            support,
                            "Public-Domain Stories (Stream & Download)",
                            "İctimai mülkiyyət hekayələr (dinlə və yüklə)",
                            "Kamu Malı Kayıtlar (İzle ve İndir)",
                        )
                    )
                }
                items(directEntries, key = { "direct_${it.id}" }) { entry ->
                    val row = downloads.firstOrNull { it.id == entry.id }
                    val isDownloaded = row?.status == "completed" && row.localPath.isNotBlank()
                    val subPath = bundledSubtitles[entry.id].orEmpty()
                    val playUrl = if (isDownloaded) row.localPath else entry.url
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CefrBadge(entry.cefrLevel)
                                Icon(Icons.Filled.Headphones, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                                Text(com.example.core.tr(entry.title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            }
                            Text(
                                pickLocalized(support, entry.descriptionEn, entry.descriptionAz, entry.descriptionTr),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                if (subPath.isNotBlank()) {
                                    "${entry.licenseNote} · CC bundled"
                                } else if (entry.subtitleUrl.isNotBlank()) {
                                    "${entry.licenseNote} · Subtitle downloads automatically"
                                } else {
                                    "${entry.licenseNote} · No official .srt published — attach local file anytime"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = {
                                        onPlayMedia(
                                            entry.id,
                                            entry.title,
                                            playUrl,
                                            pickLocalized(support, entry.descriptionEn, entry.descriptionAz, entry.descriptionTr),
                                            entry.licenseNote,
                                            subPath,
                                            false,
                                        )
                                    },
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(com.example.core.tr(if (isDownloaded) pickLocalized(support, "Play offline", "Oflayn oxut", "Çevrimdışı oynat") else pickLocalized(support, "Stream", "Dinlə", "Oynat")))
                                }
                                OutlinedButton(
                                    onClick = {
                                        onPlayMedia(
                                            entry.id,
                                            entry.title,
                                            playUrl,
                                            pickLocalized(support, entry.descriptionEn, entry.descriptionAz, entry.descriptionTr),
                                            entry.licenseNote,
                                            subPath,
                                            true,
                                        )
                                    },
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(Icons.Filled.Fullscreen, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(pickLocalized(support, "Full screen", "Tam ekran", "Tam ekran"))
                                }
                                if (!isDownloaded) {
                                    OutlinedButton(
                                        onClick = { onStartDownload(entry.id) },
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(pickLocalized(support, "Download", "Yüklə", "İndir"))
                                    }
                                } else {
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                                            Text(pickLocalized(support, "Saved", "Yüklənib", "Kaydedildi"), style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section 3: Open CC & Public-Domain Video Archives
            if (showArchives) {
                item {
                    SectionHeading(
                        pickLocalized(
                            support,
                            "Open CC & Public-Domain Video Archives",
                            "Açıq CC və ictimai mülkiyyət video arxivləri",
                            "Açık CC ve Kamu Malı Video Arşivleri",
                        )
                    )
                }
                items(SeedOpenMedia.openArchives, key = { "archive_${it.id}" }) { arch ->
                    ExternalVideoCard(
                        title = arch.title,
                        cefr = arch.cefrLevel,
                        creator = arch.creator,
                        description = pickLocalized(support, arch.descriptionEn, arch.descriptionAz, arch.descriptionTr),
                        license = arch.licenseNote,
                        actionLabel = pickLocalized(support, "Open archive", "Arxivi aç", "Arşivi aç"),
                        onOpen = {
                            runCatching {
                                com.example.ui.WebActivity.open(context, arch.url)
                            }
                        },
                    )
                }
            }

            // Section 4: Community-Loved Channels
            if (showChannels) {
                item {
                    SectionHeading(
                        pickLocalized(
                            support,
                            "Community-Loved German Channels",
                            "İcmanın sevdiyi alman video kanalları",
                            "Topluluğun Sevdiği Almanca Kanallar",
                        )
                    )
                }
                items(SeedOpenMedia.communityChannels, key = { "channel_${it.id}" }) { ch ->
                    ExternalVideoCard(
                        title = ch.title,
                        cefr = ch.cefrLevel,
                        creator = ch.creator,
                        description = pickLocalized(support, ch.descriptionEn, ch.descriptionAz, ch.descriptionTr),
                        license = ch.licenseNote,
                        actionLabel = pickLocalized(support, "Watch channel", "Kanala bax", "Kanalı izle"),
                        onOpen = {
                            runCatching {
                                com.example.ui.WebActivity.open(context, ch.url)
                            }
                        },
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ExternalVideoCard(
    title: String,
    cefr: String,
    creator: String,
    description: String,
    license: String,
    actionLabel: String,
    onOpen: () -> Unit,
) {
    EditorialCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CefrBadge(cefr)
                Icon(Icons.Filled.OndemandVideo, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                Text(com.example.core.tr(title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            }
            Text(creator, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    license,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(
                    onClick = onOpen,
                    modifier = Modifier.height(48.dp),
                ) {
                    Text(actionLabel)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
