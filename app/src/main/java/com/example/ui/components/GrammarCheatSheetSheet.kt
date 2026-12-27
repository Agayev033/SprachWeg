package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrammarCheatSheetModal(onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tab by remember { mutableStateOf("cases") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(com.example.core.tr("German Grammar Cheat Sheet"), style = MaterialTheme.typography.headlineSmall)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(selected = tab == "cases", onClick = { tab = "cases" }, label = { Text(com.example.core.tr("Cases")) })
                FilterChip(selected = tab == "articles", onClick = { tab = "articles" }, label = { Text(com.example.core.tr("Articles")) })
                FilterChip(selected = tab == "adjectives", onClick = { tab = "adjectives" }, label = { Text(com.example.core.tr("Adjectives")) })
                FilterChip(selected = tab == "preps", onClick = { tab = "preps" }, label = { Text(com.example.core.tr("Prepositions")) })
            }
            when (tab) {
                "cases" -> {
                    CheatRow("Nominativ (Wer/Was?)", "Subject of the sentence: Der Hund schläft.")
                    CheatRow("Akkusativ (Wen/Was?)", "Direct object: Ich sehe den Hund.")
                    CheatRow("Dativ (Wem?)", "Indirect object / receiver: Ich helfe dem Hund.")
                    CheatRow("Genitiv (Wessen?)", "Possession: Das Haus des Lehrers.")
                }
                "articles" -> {
                    CheatRow("Nominativ", "der / die / das / die  ·  ein / eine / ein")
                    CheatRow("Akkusativ", "den / die / das / die  ·  einen / eine / ein")
                    CheatRow("Dativ", "dem / der / dem / den (+n)  ·  einem / einer / einem")
                    CheatRow("Genitiv", "des (+s) / der / des (+s) / der  ·  eines / einer / eines")
                }
                "adjectives" -> {
                    CheatRow("After der/die/das", "Nom: -e / -e / -e / -en  ·  Akk: -en / -e / -e / -en")
                    CheatRow("After ein/eine/ein", "Nom: -er / -e / -es / -en  ·  Akk: -en / -e / -es / -en")
                    CheatRow("No article (strong)", "Matches article endings: kalter Tee, frische Milch, gutes Brot")
                    CheatRow("Dativ / Genitiv", "Almost always -en after der/ein!")
                }
                "preps" -> {
                    CheatRow("Always Akkusativ", "für · durch · gegen · ohne · um · bis")
                    CheatRow("Always Dativ", "aus · bei · mit · nach · seit · von · zu · gegenüber")
                    CheatRow("Two-way (Wo=Dat / Wohin=Akk)", "an · auf · hinter · in · neben · über · unter · vor · zwischen")
                    CheatRow("Genitiv (B2–C1)", "wegen · trotz · während · innerhalb · außerhalb")
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun CheatRow(title: String, detail: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(com.example.core.tr(title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
            Text(detail, style = MaterialTheme.typography.bodySmall)
        }
    }
}
