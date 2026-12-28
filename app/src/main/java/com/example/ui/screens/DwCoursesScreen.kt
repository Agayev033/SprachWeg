package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.CourseLocalization
import com.example.core.LocalAppStrings
import com.example.core.pickLocalized
import com.example.data.database.DownloadItemEntity
import com.example.data.database.DwResourceEntity
import com.example.data.database.LessonEntity
import com.example.data.database.ResearchItemEntity
import com.example.data.preferences.UserSettings
import com.example.data.seed.CourseCurriculumEngine
import com.example.data.seed.SeedOfflineCoursePacks
import com.example.data.seed.SeedOpenMedia
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.SectionHeading

private enum class CoursesSectionTab {
    INTEGRATED,
    MEDIA,
    PORTALS,
}

@Composable
fun DwCoursesScreen(
    resources: List<DwResourceEntity>,
    researchItems: List<ResearchItemEntity>,
    settings: UserSettings,
    onToggleBookmark: (String, Boolean) -> Unit,
    onToggleCompleted: (String, Boolean) -> Unit,
    downloads: List<DownloadItemEntity> = emptyList(),
    onInstallCoursePack: (String) -> Unit = {},
    onOpenLearn: () -> Unit = {},
    onPlayMedia: (title: String, url: String, subtitle: String, licenseNote: String) -> Unit = { _, _, _, _ -> },
    onOpenDownloadsMedia: () -> Unit = {},
    lessons: List<LessonEntity> = emptyList(),
    onOpenLesson: (String) -> Unit = {},
    onOpenTrack: (Int) -> Unit = {},
    onInstallAndOpenPack: (String) -> Unit = onInstallCoursePack,
) {
    val strings = LocalAppStrings.current
    val support = com.example.core.LocalSupportLanguage.current
    val context = LocalContext.current

    var activeSection by remember { mutableStateOf(CoursesSectionTab.INTEGRATED) }
    var portalFilter by remember { mutableStateOf("ALL") }
    val expandedPacks = remember { mutableStateMapOf<String, Boolean>() }

    val filteredPortals = remember(resources, portalFilter) {
        when (portalFilter) {
            "ALL" -> resources
            "SAVED" -> resources.filter { it.isBookmarked }
            "DW" -> resources.filter { it.officialUrl.contains("dw.com", ignoreCase = true) }
            "VHS" -> resources.filter { it.courseKey == "vhs_lernportal" }
            "GOETHE" -> resources.filter { it.courseKey == "goethe_institut" }
            "OPEN" -> resources.filter { it.courseKey in listOf("coerll_open", "schubert", "open_other") }
            "EXAMS" -> resources.filter { it.courseKey == "exam_boards" }
            else -> resources.filter { it.cefrLevel == portalFilter }
        }
    }

    fun sourceBadge(res: DwResourceEntity): String = when {
        res.officialUrl.contains("dw.com", ignoreCase = true) -> "DW"
        res.courseKey == "vhs_lernportal" -> "VHS"
        res.courseKey == "goethe_institut" -> "Goethe"
        res.courseKey == "coerll_open" -> "COERLL"
        res.courseKey == "schubert" -> "Schubert"
        res.courseKey == "exam_boards" -> res.courseTitle
        else -> res.courseTitle
    }

    fun portalButtonLabel(res: DwResourceEntity, localizedUrl: String): String = when {
        localizedUrl.contains("learngerman.dw.com/de/") -> "Auf learngerman.dw.com/de öffnen"
        localizedUrl.contains("learngerman.dw.com/tr/") -> "learngerman.dw.com/tr adresinde aç"
        localizedUrl.contains("learngerman.dw.com/") -> strings.dwOpenPortal
        else -> {
            val host = runCatching { Uri.parse(localizedUrl).host?.removePrefix("www.") }.getOrNull().orEmpty()
            val target = host.ifBlank { res.courseTitle }
            pickLocalized(support, "Open on $target", "$target saytında aç", "$target adresinde aç")
        }
    }

    val bannerPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_dw_banner_1798155611129) else null

    fun openExternal(url: String) {
        if (url.startsWith("http")) return com.example.ui.WebActivity.open(context, url)
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Warm Hero Header
        item {
            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth().height(144.dp)) {
                    AsyncImage(
                        model = R.drawable.img_dw_banner_1798155611129,
                        contentDescription = "German courses banner",
                        placeholder = bannerPainter,
                        error = bannerPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.25f),
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                    ) {
                        Text(
                            pickLocalized(support, "Course Studio", "Kurs Studiyası", "Kurs Stüdyosu"),
                            style = MaterialTheme.typography.displayMedium,
                        )
                        Text(
                            pickLocalized(
                                support,
                                "6 integrated interactive tracks + curated audio & official portals",
                                "6 daxili interaktiv kurs + audio və rəsmi portallar",
                                "6 yerleşik etkileşimli kurs + ses ve resmi portallar",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Clean 3-tab section switcher
        item {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val tabs = listOf(
                        CoursesSectionTab.INTEGRATED to pickLocalized(support, "Integrated", "Daxili", "Yerleşik"),
                        CoursesSectionTab.MEDIA to pickLocalized(support, "Audio", "Audio", "Ses"),
                        CoursesSectionTab.PORTALS to pickLocalized(support, "Portals", "Portallar", "Portallar"),
                    )
                    tabs.forEach { (tab, label) ->
                        val selected = activeSection == tab
                        Surface(
                            onClick = { activeSection = tab },
                            shape = RoundedCornerShape(50),
                            color = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0f),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        when (activeSection) {
            CoursesSectionTab.INTEGRATED -> {
                item {
                    SectionHeading(
                        title = pickLocalized(
                            support,
                            "Integrated Offline Courses",
                            "Daxili oflayn kurslar",
                            "Yerleşik Çevrimdışı Kurslar",
                        ),
                        actionLabel = pickLocalized(support, "Learn Path", "Öyrən", "Öğren"),
                        onAction = onOpenLearn,
                    )
                }

                items(SeedOfflineCoursePacks.allPacks, key = { it.id }) { pack ->
                    val unitIndex = pack.lessons.firstOrNull()?.unitIndex ?: 10
                    val trackInfo = CourseCurriculumEngine.trackForUnit(unitIndex, pack.lessons.firstOrNull())
                    val installedLessons = lessons
                        .filter { it.id.startsWith(pack.lessonIdPrefix) }
                        .sortedWith(compareBy({ it.lessonIndex }, { it.id }))
                    val downloadRow = downloads.firstOrNull { it.id == pack.id }
                    val isInstalled = installedLessons.isNotEmpty() || downloadRow?.status == "completed"
                    val displayLessons = if (installedLessons.isNotEmpty()) installedLessons else pack.lessons
                    val completedInPack = displayLessons.count { it.isCompleted }
                    val progressRatio = completedInPack.toFloat() / displayLessons.size.coerceAtLeast(1).toFloat()
                    val nextLesson = displayLessons.firstOrNull { !it.isCompleted } ?: displayLessons.firstOrNull()
                    val isExpanded = expandedPacks[pack.id] ?: false

                    EditorialCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = if (completedInPack == displayLessons.size && displayLessons.isNotEmpty()) {
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.25f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CefrBadge(pack.cefrLevel)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        pickLocalized(support, trackInfo.titleEn, trackInfo.titleAz, trackInfo.titleTr),
                                        style = MaterialTheme.typography.titleLarge,
                                    )
                                    Text(
                                        pickLocalized(support, trackInfo.subtitleEn, trackInfo.subtitleAz, trackInfo.subtitleTr),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (completedInPack == displayLessons.size) MaterialTheme.colorScheme.tertiaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                ) {
                                    Text(
                                        "$completedInPack/${displayLessons.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { progressRatio.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50)),
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            )

                            Text(
                                pickLocalized(
                                    support,
                                    "${pack.lessons.size} interactive multi-step lessons · ${pack.vocab.size} key words · Ready offline",
                                    "${pack.lessons.size} interaktiv dərs · ${pack.vocab.size} əsas söz · Oflayn hazırdır",
                                    "${pack.lessons.size} etkileşimli ders · ${pack.vocab.size} anahtar kelime · Çevrimdışı hazır",
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )

                            // Expandable syllabus preview
                            Surface(
                                onClick = { expandedPacks[pack.id] = !isExpanded },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        com.example.core.tr(if (isExpanded) pickLocalized(support, "Hide syllabus", "Proqramı gizlət", "Müfredatı gizle")
                                        else pickLocalized(support, "Preview ${displayLessons.size} lessons", "${displayLessons.size} dərsə bax", "${displayLessons.size} dersi gör")),
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                    Icon(
                                        if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = null,
                                    )
                                }
                            }

                            if (isExpanded) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    displayLessons.forEachIndexed { idx, l ->
                                        Surface(
                                            onClick = {
                                                if (installedLessons.isNotEmpty()) onOpenLesson(l.id)
                                                else onInstallAndOpenPack(pack.id)
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (l.isCompleted) MaterialTheme.colorScheme.tertiaryContainer
                                                            else MaterialTheme.colorScheme.primaryContainer
                                                        ),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    if (l.isCompleted) {
                                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onTertiaryContainer)
                                                    } else {
                                                        Text("${idx + 1}", style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(l.titleDe, style = MaterialTheme.typography.titleSmall)
                                                    Text(
                                                        pickLocalized(support, l.titleEn, l.titleAz, l.titleTr),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        if (isInstalled && installedLessons.isNotEmpty() && nextLesson != null) {
                                            onOpenLesson(nextLesson.id)
                                        } else {
                                            onInstallAndOpenPack(pack.id)
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        com.example.core.tr(when {
                                            completedInPack in 1 until displayLessons.size -> pickLocalized(support, "Continue", "Davam et", "Devam Et")
                                            completedInPack == displayLessons.size && displayLessons.isNotEmpty() -> pickLocalized(support, "Review", "Təkrar et", "Tekrar Et")
                                            else -> pickLocalized(support, "Start Track", "Kursa başla", "Kursa Başla")
                                        }
                                    ))
                                }
                                OutlinedButton(
                                    onClick = { onOpenTrack(unitIndex) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text(pickLocalized(support, "View in Learn", "Öyrən", "Öğren'de Aç"))
                                }
                            }
                        }
                    }
                }
            }

            CoursesSectionTab.MEDIA -> {
                // Built-in Media3 Player quick card
                item {
                    EditorialCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.OndemandVideo, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    pickLocalized(
                                        support,
                                        "Built-in Video & Audio Player (Media3)",
                                        "Daxili video və audio pleyer (Media3)",
                                        "Yerleşik Video ve Ses Oynatıcı (Media3)",
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                            Text(
                                pickLocalized(
                                    support,
                                    "Play Public-Domain German audio below or open any downloaded MP4, WebM, MKV, MP3, or OGG file with speed control (0.75x–1.5x).",
                                    "Aşağıdakı ictimai mülkiyyət alman audiolarını oxudun və ya cihazınızdakı MP4/MP3/OGG faylını açın.",
                                    "Aşağıdaki kamu malı Almanca sesleri oynatın veya cihazınızdaki MP4/MP3/OGG dosyalarını 0.75x–1.5x hızda açın.",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onPlayMedia("", "", "", "") },
                                    modifier = Modifier.height(48.dp).testTag("courses_open_local_player_button"),
                                ) {
                                    Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(pickLocalized(support, "Open local media", "Lokal fayl aç", "Yerel medya aç"))
                                }
                                OutlinedButton(
                                    onClick = onOpenDownloadsMedia,
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text(pickLocalized(support, "Manage folder", "Qovluq", "Klasör"))
                                }
                            }
                        }
                    }
                }

                item {
                    SectionHeading(
                        pickLocalized(
                            support,
                            "Public-Domain Audio",
                            "İctimai mülkiyyət audiolar",
                            "Kamu Malı Ses Kayıtları",
                        )
                    )
                }

                items(SeedOpenMedia.directPlayableMedia, key = { it.id }) { entry ->
                    val downloadRow = downloads.firstOrNull { it.id == entry.id }
                    val isDownloaded = downloadRow?.status == "completed" && downloadRow.localPath.isNotBlank()
                    val playTarget = if (isDownloaded) downloadRow.localPath else entry.url
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CefrBadge(entry.cefrLevel)
                                Icon(Icons.Filled.Headphones, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                                Text(com.example.core.tr(entry.title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            }
                            Text(
                                pickLocalized(support, entry.descriptionEn, entry.descriptionAz, entry.descriptionTr),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(entry.licenseNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        onPlayMedia(
                                            entry.title,
                                            playTarget,
                                            pickLocalized(support, entry.descriptionEn, entry.descriptionAz, entry.descriptionTr),
                                            entry.licenseNote,
                                        )
                                    },
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(com.example.core.tr(if (isDownloaded) pickLocalized(support, "Play offline", "Oflayn oxut", "Çevrimdışı oynat") else pickLocalized(support, "Play in app", "Tətbiqdə oxut", "Uygulamada oynat")))
                                }
                                if (!isDownloaded) {
                                    OutlinedButton(
                                        onClick = { onInstallCoursePack(entry.id) },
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
                                            Text(pickLocalized(support, "Saved", "Saxlanılıb", "Kaydedildi"), style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    SectionHeading(
                        pickLocalized(
                            support,
                            "Video Channels & Open Archives",
                            "Video kanallar və açıq arxivlər",
                            "Video Kanalları ve Açık Arşivler",
                        )
                    )
                }

                items(SeedOpenMedia.communityChannels, key = { it.id }) { ch ->
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CefrBadge(ch.cefrLevel)
                                Text(com.example.core.tr(ch.title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            }
                            Text(ch.creator, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(
                                pickLocalized(support, ch.descriptionEn, ch.descriptionAz, ch.descriptionTr),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedButton(
                                onClick = { openExternal(ch.url) },
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text(pickLocalized(support, "Open channel", "Kanalı aç", "Kanalı aç"))
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                items(SeedOpenMedia.openArchives, key = { it.id }) { arch ->
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CefrBadge(arch.cefrLevel)
                                Text(com.example.core.tr(arch.title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            }
                            Text(
                                pickLocalized(support, arch.descriptionEn, arch.descriptionAz, arch.descriptionTr),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(arch.licenseNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                            OutlinedButton(onClick = { openExternal(arch.url) }, modifier = Modifier.height(48.dp)) {
                                Text(pickLocalized(support, "Browse archive", "Arxivə bax", "Arşive göz at"))
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            CoursesSectionTab.PORTALS -> {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(18.dp))
                            Text(strings.dwDisclaimer, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                }

                item {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "ALL" to strings.allLabel,
                            "SAVED" to strings.bookmarkedLabel,
                            "DW" to "DW",
                            "VHS" to "VHS",
                            "GOETHE" to "Goethe",
                            "OPEN" to pickLocalized(support, "Open & Free", "Açıq", "Açık"),
                            "EXAMS" to pickLocalized(support, "Exam Boards", "İmtahanlar", "Sınavlar"),
                            "A1" to "A1",
                            "A2" to "A2",
                            "B1" to "B1",
                            "B2" to "B2",
                            "C1" to "C1",
                        ).forEach { (k, lbl) ->
                            FilterChip(selected = portalFilter == k, onClick = { portalFilter = k }, label = { Text(lbl) })
                        }
                    }
                }

                items(filteredPortals, key = { it.id }) { res ->
                    val localizedUrl = CourseLocalization.dwPortalUrl(res.officialUrl, settings.uiLanguage, support)
                    val portalLabel = portalButtonLabel(res, localizedUrl)
                    val isOpenCc = res.licenseStatus.contains("CC BY", ignoreCase = true)
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        CefrBadge(res.cefrLevel)
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                            shape = RoundedCornerShape(6.dp),
                                        ) {
                                            Text(
                                                sourceBadge(res),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                        Text(
                                            CourseLocalization.dwLocalizedCategory(res.category, support),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (isOpenCc) {
                                            Text("• CC BY 4.0", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                        } else if (res.hasSubtitles) {
                                            Text(
                                                pickLocalized(support, "• Subtitles", "• Altyazılı", "• Altyazılı"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.tertiary,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        CourseLocalization.dwLocalizedTitle(res.id, res.title, support),
                                        style = MaterialTheme.typography.titleLarge,
                                    )
                                }
                                IconButton(onClick = { onToggleCompleted(res.id, res.isCompleted) }) {
                                    Icon(
                                        if (res.isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                                        contentDescription = strings.completedLabel,
                                        tint = if (res.isCompleted) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { onToggleBookmark(res.id, res.isBookmarked) }) {
                                    Icon(
                                        if (res.isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                        contentDescription = strings.bookmarkLabel,
                                        tint = if (res.isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text(
                                pickLocalized(support, res.descriptionEn, res.descriptionAz, res.descriptionTr),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                "${CourseLocalization.dwLocalizedLicense(res.licenseStatus, support)} · ${pickLocalized(support, "Verified", "Təsdiqlənib", "Doğrulandı")} ${res.verifiedDate}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(
                                onClick = { openExternal(localizedUrl) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text(portalLabel)
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                if (researchItems.isNotEmpty()) {
                    item {
                        SectionHeading(
                            pickLocalized(support, "Source & Provenance Registry", "Mənbə və lisenziya qeydləri", "Kaynak ve Lisans Kayıtları")
                        )
                    }
                    items(researchItems, key = { it.id }) { item ->
                        EditorialCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CefrBadge(item.cefrLevel)
                                    Text(
                                        pickLocalized(support, item.verificationStatus, "Təsdiqlənmiş mənbə", "Doğrulanmış kaynak"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.tertiary,
                                    )
                                }
                                Text(item.sourceName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    pickLocalized(support, item.summaryEn, item.summaryAz, item.summaryTr),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Text(
                                    item.retrievedDate,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}
