package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.CefrLevel
import com.example.core.SupportLanguage
import com.example.core.UiLanguage
import com.example.core.stringsFor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    onComplete: (UiLanguage, SupportLanguage, CefrLevel, Int) -> Unit,
) {
    var uiLang by remember { mutableStateOf(UiLanguage.EN) }
    var supportLang by remember { mutableStateOf(SupportLanguage.EN) }
    var level by remember { mutableStateOf(CefrLevel.A0) }
    var dailyMinutes by remember { mutableIntStateOf(15) }
    val strings = stringsFor(uiLang)

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_onboarding_welcome_1798155611354)
    } else null

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 600.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            AsyncImage(
                model = R.drawable.img_onboarding_welcome_1798155611354,
                contentDescription = "SprachWeg welcome illustration",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(22.dp)),
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = strings.welcomeTitle,
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = strings.welcomeSubtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(22.dp))

            Text(strings.uiLanguageLabel, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(2.dp))
            Text(
                strings.uiLanguageSyncNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                UiLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = uiLang == lang,
                        onClick = {
                            uiLang = lang
                            when (lang) {
                                UiLanguage.EN -> supportLang = SupportLanguage.EN
                                UiLanguage.AZ -> supportLang = SupportLanguage.AZ
                                UiLanguage.TR -> supportLang = SupportLanguage.TR
                                UiLanguage.DE -> Unit
                            }
                        },
                        label = { Text(lang.nativeName) },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(strings.explanationLanguageLabel, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SupportLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = supportLang == lang,
                        onClick = { supportLang = lang },
                        label = { Text(lang.nativeName) },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(strings.startingLevelLabel, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CefrLevel.entries.forEach { lvl ->
                    FilterChip(
                        selected = level == lvl,
                        onClick = { level = lvl },
                        label = { Text("${lvl.code} · ${lvl.germanName}") },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("${strings.dailyGoal}: $dailyMinutes ${strings.minutesShort}", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(10, 15, 25, 40).forEach { min ->
                    FilterChip(
                        selected = dailyMinutes == min,
                        onClick = { dailyMinutes = min },
                        label = { Text("$min ${strings.minutesShort}") },
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = { onComplete(uiLang, supportLang, level, dailyMinutes) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("onboarding_start_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(strings.beginJourney, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = strings.noAccountNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}
