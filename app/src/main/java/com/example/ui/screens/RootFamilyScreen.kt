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
import androidx.compose.material.icons.filled.BookmarkAdd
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
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

private data class RootBranchWord(
    val prefixOrForm: String,
    val wordDe: String,
    val level: String,
    val meaning: String,
)

private data class RootWordFamily(
    val id: String,
    val rootDe: String,
    val baseMeaning: String,
    val branches: List<RootBranchWord>,
)

private val rootFamiliesBank = listOf(
    RootWordFamily(
        id = "rf_fahren",
        rootDe = "fahren",
        baseMeaning = "to drive / go by vehicle",
        branches = listOf(
            RootBranchWord("ab-", "abfahren", "A1", "to depart"),
            RootBranchWord("an-", "anfahren", "B1", "to start up / drive into"),
            RootBranchWord("er-", "erfahren", "B1", "to experience / find out"),
            RootBranchWord("ver-", "sich verfahren", "B1", "to lose one's way while driving"),
            RootBranchWord("noun", "der Fahrer", "A2", "the driver"),
            RootBranchWord("compound", "das Fahrrad", "A1", "the bicycle (drive-wheel)"),
            RootBranchWord("compound", "der Führerschein", "B1", "the driver's license"),
        ),
    ),
    RootWordFamily(
        id = "rf_stehen",
        rootDe = "stehen",
        baseMeaning = "to stand",
        branches = listOf(
            RootBranchWord("auf-", "aufstehen", "A1", "to get up / stand up"),
            RootBranchWord("ver-", "verstehen", "A1", "to understand"),
            RootBranchWord("ent-", "entstehen", "B2", "to emerge / arise"),
            RootBranchWord("be-", "bestehen", "B1", "to pass (exam) / exist"),
            RootBranchWord("aus-", "ausstehen", "B2", "to be pending / endure"),
            RootBranchWord("noun", "der Verstand", "C1", "intellect / common sense"),
        ),
    ),
    RootWordFamily(
        id = "rf_nehmen",
        rootDe = "nehmen",
        baseMeaning = "to take",
        branches = listOf(
            RootBranchWord("mit-", "mitnehmen", "A1", "to take along"),
            RootBranchWord("ab-", "abnehmen", "A2", "to lose weight / pick up phone"),
            RootBranchWord("zu-", "zunehmen", "B1", "to increase / gain weight"),
            RootBranchWord("an-", "annehmen", "B1", "to accept / assume"),
            RootBranchWord("teil-", "teilnehmen", "B1", "to participate"),
            RootBranchWord("noun", "die Ausnahme", "B2", "the exception"),
        ),
    ),
    RootWordFamily(
        id = "rf_gehen",
        rootDe = "gehen",
        baseMeaning = "to go / walk",
        branches = listOf(
            RootBranchWord("aus-", "ausgehen", "A1", "to go out"),
            RootBranchWord("um-", "umgehen mit", "B2", "to deal with / handle"),
            RootBranchWord("ver-", "vergehen", "B2", "to pass (time)"),
            RootBranchWord("noun", "der Ausgang", "A1", "the exit"),
            RootBranchWord("noun", "der Eingang", "A1", "the entrance"),
            RootBranchWord("noun", "der Umgang", "C1", "interaction / handling"),
        ),
    ),
    RootWordFamily(
        id = "rf_sprechen",
        rootDe = "sprechen",
        baseMeaning = "to speak",
        branches = listOf(
            RootBranchWord("ver-", "versprechen", "A2", "to promise"),
            RootBranchWord("an-", "ansprechen", "B2", "to address / appeal to"),
            RootBranchWord("ent-", "entsprechen", "B2", "to correspond to"),
            RootBranchWord("wider-", "widersprechen", "C1", "to contradict"),
            RootBranchWord("noun", "das Gespräch", "A2", "the conversation"),
            RootBranchWord("noun", "die Aussprache", "B1", "pronunciation"),
        ),
    ),
)

@Composable
fun RootFamilyScreen(
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
    onAddCustomWordCard: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    var selected by remember { mutableStateOf(rootFamiliesBank.first()) }
    var savedNote by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = "Root-Family Explorer",
            subtitle = "One verb root unlocks 6–8 compound words",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(rootFamiliesBank, key = { it.id }) { fam ->
                        FilterChip(
                            selected = selected.id == fam.id,
                            onClick = { selected = fam; savedNote = null },
                            label = { Text(fam.rootDe) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("root_chip_${fam.id}"),
                        )
                    }
                }
            }

            item {
                EditorialCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(com.example.core.tr("CORE ROOT"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(selected.rootDe, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                            Text(selected.baseMeaning, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onSpeak(selected.rootDe) }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Speak root")
                        }
                    }
                }
            }

            if (savedNote != null) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(savedNote.orEmpty(), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(12.dp))
                    }
                }
            }

            items(selected.branches, key = { it.wordDe }) { br ->
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                br.prefixOrForm,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(br.wordDe, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                CefrBadge(br.level)
                            }
                            Text(br.meaning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onSpeak(br.wordDe) }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Speak derived word", modifier = Modifier.size(20.dp))
                        }
                        IconButton(
                            onClick = {
                                onAddCustomWordCard(br.wordDe)
                                savedNote = "Added \"${br.wordDe}\" to flashcards"
                            },
                        ) {
                            Icon(Icons.Filled.BookmarkAdd, contentDescription = "Save to flashcards", modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
