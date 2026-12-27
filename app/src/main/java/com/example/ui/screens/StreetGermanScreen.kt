package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

private data class StreetPairItem(
    val id: String,
    val tab: String, // "Street vs Textbook", "Particles", "Abbreviations"
    val textbookDe: String,
    val streetDe: String,
    val meaning: String,
    val note: String,
)

private val streetGermanBank = listOf(
    StreetPairItem("st_1", "Street vs Textbook", "Wie geht es Ihnen?", "Na, alles klar?", "Hey, everything good?", "Ultra-common greeting among friends & young adults."),
    StreetPairItem("st_2", "Street vs Textbook", "Ich habe keine Ahnung.", "Kein Plan. / Keine Peilung.", "No clue.", "Casual everyday alternative to 'ich weiß es nicht'."),
    StreetPairItem("st_3", "Street vs Textbook", "Das ist mir egal.", "Ist mir Wurst. / Mir egal.", "I couldn't care less.", "Literally 'it's sausage to me' — light, humorous."),
    StreetPairItem("st_4", "Street vs Textbook", "Das ist sehr teuer.", "Das ist echt heftig.", "That's really steep.", "Echt adds natural emphasis like 'really / seriously'."),
    StreetPairItem("st_5", "Street vs Textbook", "Möchten Sie mitkommen?", "Hast du Bock mitzukommen?", "Wanna tag along?", "'Bock haben auf' = to be in the mood for."),
    StreetPairItem("st_6", "Street vs Textbook", "Entschuldigung, ich muss gehen.", "Sorry, ich muss los.", "Sorry, I gotta head out.", "'Ich muss los' sounds much more natural than 'gehen'."),
    StreetPairItem("st_7", "Street vs Textbook", "Das stimmt nicht.", "Stimmt doch gar nicht!", "That's not even true!", "Modal particle 'doch' pushes back warmly against a claim."),
    StreetPairItem("pt_1", "Particles", "Komm bitte her.", "Komm mal kurz her.", "Come here for a sec.", "'mal' softens imperatives so they don't sound harsh."),
    StreetPairItem("pt_2", "Particles", "Es ist teuer.", "Das ist halt teuer.", "Well, that's just how it is — pricey.", "'halt' / 'eben' expresses acceptance of an unchangeable fact."),
    StreetPairItem("pt_3", "Particles", "Das weiß ich.", "Das weiß ich ja!", "Yeah, I know that already!", "'ja' marks shared or obvious knowledge."),
    StreetPairItem("pt_4", "Particles", "Lass mich machen.", "Mach ich doch gern!", "Of course I'm happy to do it!", "'doch' reassures the listener warmly."),
    StreetPairItem("pt_5", "Particles", "Es wird gut.", "Das wird schon!", "It'll work out, don't worry!", "'schon' adds comforting optimism."),
    StreetPairItem("ab_1", "Abbreviations", "zum Beispiel", "z. B.", "for example (e.g.)", "Always written with a space after the first period."),
    StreetPairItem("ab_2", "Abbreviations", "beziehungsweise", "bzw.", "respectively / or rather", "Very frequent in emails, menus, and news articles."),
    StreetPairItem("ab_3", "Abbreviations", "und so weiter", "usw.", "and so on (etc.)", "Replaces 'etc.' in everyday German writing."),
    StreetPairItem("ab_4", "Abbreviations", "Wohngemeinschaft", "WG", "shared apartment / flatshare", "Used everywhere in housing ads (WG-Zimmer)."),
    StreetPairItem("ab_5", "Abbreviations", "Hauptbahnhof", "Hbf", "main train station", "Appears on every bus, tram, and ICE board."),
    StreetPairItem("ab_6", "Abbreviations", "vielleicht / ungefähr", "evtl. / ca.", "possibly / approximately", "Short forms used in texts and appointment notes."),
)

private val streetTabs = listOf("Street vs Textbook", "Particles", "Abbreviations")

@Composable
fun StreetGermanScreen(
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    var selectedTab by remember { mutableStateOf(streetTabs.first()) }
    val filtered = remember(selectedTab) { streetGermanBank.filter { it.tab == selectedTab } }

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = "Street German & Particles",
            subtitle = "Memrise-style · Textbook vs. real spoken Deutsch",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(streetTabs) { tab ->
                        FilterChip(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            label = { Text(tab) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("street_tab_$tab"),
                        )
                    }
                }
            }

            items(filtered, key = { it.id }) { item ->
                EditorialCard(modifier = Modifier.fillMaxWidth().testTag("street_card_${item.id}")) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(item.meaning, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(com.example.core.tr("TEXTBOOK / FULL"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(item.textbookDe, style = MaterialTheme.typography.bodyMedium)
                                }
                                IconButton(onClick = { onSpeak(item.textbookDe) }) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Hear textbook German", modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.30f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(com.example.core.tr("REAL STREET / SHORT"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(item.streetDe, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { onSpeak(if (selectedTab == "Abbreviations") item.textbookDe else item.streetDe) }) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Hear street German", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                        Text(item.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
