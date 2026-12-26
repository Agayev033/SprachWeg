package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.CourseLocalization
import com.example.core.LocalAppStrings
import com.example.core.pickLocalized
import com.example.data.database.DownloadItemEntity
import com.example.data.database.DwResourceEntity
import com.example.data.database.ResearchItemEntity
import com.example.data.preferences.UserSettings
import com.example.data.seed.SeedOfflineCoursePacks
import com.example.data.seed.SeedOpenMedia
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.SectionHeading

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
) {
    val strings = LocalAppStrings.current
    val support = settings.supportLanguage
    val context = LocalContext.current
    var filter by remember { mutableStateOf("ALL") }

    val filtered = remember(resources, filter) {
        when (filter) {
            "ALL" -> resources
            "SAVED" -> resources.filter { it.isBookmarked }
            "DW" -> resources.filter { it.officialUrl.contains("dw.com", ignoreCase = true) }
            "VHS" -> resources.filter { it.courseKey == "vhs_lernportal" }
            "GOETHE" -> resources.filter { it.courseKey == "goethe_institut" }
            "OPEN" -> resources.filter {
                it.courseKey in listOf("coerll_open", "schubert", "open_other")
            }
            "EXAMS" -> resources.filter { it.courseKey == "exam_boards" }
            else -> resources.filter { it.cefrLevel == filter }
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
        item {
            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                    AsyncImage(
                        model = R.drawable.img_dw_banner_1798155611129,
                        contentDescription = "Free German courses banner",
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
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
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
                            pickLocalized(support, "German Courses", "Alman Kursları", "Almanca Kursları"),
                            style = MaterialTheme.typography.displayMedium,
                        )
                        Text(
                            strings.dwSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        item {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(18.dp))
                    Text(strings.dwDisclaimer, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
        }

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
                            "Play Public-Domain German audio below or open any downloaded MP4, WebM, MKV, MP3, or OGG lesson directly with speed control (0.75x–1.5x).",
                            "Aşağıdakı ictimai mülkiyyət alman audiolarını oxut və ya cihazındakı istənilən MP4, WebM, MKV, MP3, OGG faylını 0.75x–1.5x sürətlə aç.",
                            "Aşağıdaki kamu malı Almanca sesleri oynatın veya cihazınızdaki MP4, WebM, MKV, MP3, OGG dosyalarını 0.75x–1.5x hızda açın.",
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
                            Text(pickLocalized(support, "Manage folder", "Qovluğu idarə et", "Klasörü yönet"))
                        }
                    }
                }
            }
        }

        // Direct Playable & Downloadable Public-Domain German Audio
        item {
            SectionHeading(
                pickLocalized(
                    support,
                    "Public-Domain Audio (Play & Download)",
                    "İctimai mülkiyyət audiolar (oxut və yüklə)",
                    "Kamu Malı Ses Kayıtları (Oynat ve İndir)",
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
                        Text(entry.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    }
                    Text(
                        pickLocalized(support, entry.descriptionEn, entry.descriptionAz, entry.descriptionTr),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        entry.licenseNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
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
                            Text(if (isDownloaded) pickLocalized(support, "Play offline", "Oflayn oxut", "Çevrimdışı oynat") else pickLocalized(support, "Play in app", "Tətbiqdə oxut", "Uygulamada oynat"))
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

        // Community-Loved German Video Channels
        item {
            SectionHeading(
                pickLocalized(
                    support,
                    "Community-Loved Video Channels",
                    "İcmanın sevdiyi video kanallar",
                    "Topluluğun Sevdiği Video Kanalları",
                )
            )
        }
        items(SeedOpenMedia.communityChannels, key = { it.id }) { ch ->
            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CefrBadge(ch.cefrLevel)
                        Text(ch.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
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

        // Offline Courses (Install in App)
        item {
            SectionHeading(
                pickLocalized(
                    support,
                    "Offline Courses (Install in App)",
                    "Oflayn kurslar (tətbiqə quraşdır)",
                    "Çevrimdışı Kurslar (Uygulamaya Kur)",
                )
            )
        }
        items(SeedOfflineCoursePacks.allPacks, key = { it.id }) { pack ->
            val downloadRow = downloads.firstOrNull { it.id == pack.id }
            val installed = downloadRow?.status == "completed"
            EditorialCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = if (installed) {
                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.25f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CefrBadge(pack.cefrLevel)
                        Text(pack.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        if (installed) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = strings.completedLabel,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Text(pack.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        pickLocalized(
                            support,
                            "${pack.lessons.size} interactive offline lessons · ${pack.vocab.size} new words · EN/AZ/TR",
                            "${pack.lessons.size} interaktiv oflayn dərs · ${pack.vocab.size} yeni söz · EN/AZ/TR",
                            "${pack.lessons.size} etkileşimli çevrimdışı ders · ${pack.vocab.size} yeni kelime · EN/AZ/TR",
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (installed) {
                            OutlinedButton(onClick = onOpenLearn, modifier = Modifier.height(48.dp)) {
                                Text(
                                    pickLocalized(support, "Open in Learn", "Öyrən bölməsində aç", "Öğren'de Aç")
                                )
                            }
                        } else {
                            Button(onClick = { onInstallCoursePack(pack.id) }, modifier = Modifier.height(48.dp)) {
                                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    pickLocalized(support, "Install offline", "Oflayn quraşdır", "Çevrimdışı kur")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Open Archives (CC / Public Domain video & audio libraries)
        item {
            SectionHeading(
                pickLocalized(
                    support,
                    "Open CC & Public-Domain Archives",
                    "Açıq CC və ictimai mülkiyyət arxivləri",
                    "Açık CC ve Kamu Malı Arşivler",
                )
            )
        }
        items(SeedOpenMedia.openArchives, key = { it.id }) { arch ->
            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CefrBadge(arch.cefrLevel)
                        Text(arch.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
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

        item {
            SectionHeading(
                pickLocalized(
                    support,
                    "Official Online Portals & References",
                    "Rəsmi onlayn portallar və mənbələr",
                    "Resmi Çevrimiçi Portallar ve Kaynaklar",
                )
            )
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
                    FilterChip(selected = filter == k, onClick = { filter = k }, label = { Text(lbl) })
                }
            }
        }

        items(filtered, key = { it.id }) { res ->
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
                        shape = RoundedCornerShape(10.dp),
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
        item { Spacer(Modifier.height(12.dp)) }
    }
}
