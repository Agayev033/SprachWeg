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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.CourseLocalization
import com.example.core.LocalAppStrings
import com.example.core.pickLocalized
import com.example.data.database.DwResourceEntity
import com.example.data.database.ResearchItemEntity
import com.example.data.preferences.UserSettings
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
) {
    val strings = LocalAppStrings.current
    val support = settings.supportLanguage
    val context = LocalContext.current
    var filter by remember { mutableStateOf("ALL") }

    val filtered = remember(resources, filter) {
        when (filter) {
            "ALL" -> resources
            "SAVED" -> resources.filter { it.isBookmarked }
            else -> resources.filter { it.cefrLevel == filter }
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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                    AsyncImage(
                        model = R.drawable.img_dw_banner_1798155611129,
                        contentDescription = "Deutsche Welle learning courses banner",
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
                            pickLocalized(support, "DW Learn German", "DW Alman Dili", "DW Almanca Öğren"),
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
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL" to strings.allLabel, "SAVED" to strings.bookmarkedLabel, "A1" to "A1", "A2" to "A2", "B1" to "B1", "B2" to "B2").forEach { (k, lbl) ->
                    FilterChip(selected = filter == k, onClick = { filter = k }, label = { Text(lbl) })
                }
            }
        }

        items(filtered, key = { it.id }) { res ->
            val localizedUrl = CourseLocalization.dwPortalUrl(res.officialUrl, settings.uiLanguage, support)
            val portalLabel = when {
                settings.uiLanguage == com.example.core.UiLanguage.DE -> "Auf learngerman.dw.com/de öffnen"
                settings.uiLanguage == com.example.core.UiLanguage.TR || support == com.example.core.SupportLanguage.TR -> "learngerman.dw.com/tr adresinde aç"
                else -> strings.dwOpenPortal
            }
            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                CefrBadge(res.cefrLevel)
                                Text(
                                    CourseLocalization.dwLocalizedCategory(res.category, support),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (res.hasSubtitles) {
                                    Text("• CC", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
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
                            "${item.retrievedDate}",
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
