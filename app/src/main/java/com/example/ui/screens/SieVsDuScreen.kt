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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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

private data class RegisterPair(
    val situation: String,
    val formalSie: String,
    val casualDu: String,
    val englishEn: String,
    val tip: String,
)

private val registerPairs = listOf(
    RegisterPair("Greeting & asking how someone is", "Guten Tag! Wie geht es Ihnen?", "Hallo! Wie geht's dir?", "Hello! How are you?", "Use 'Sie' with strangers, officials, and doctors; 'du' with friends, kids, and casual cafés."),
    RegisterPair("Asking for a small favor", "Könnten Sie mir bitte kurz helfen?", "Kannst du mir mal kurz helfen?", "Could you help me briefly?", "Formal adds Konjunktiv II ('Könnten') + 'Ihnen/Sie'."),
    RegisterPair("At a café / bakery", "Ich hätte gern einen Kaffee. Haben Sie Hafermilch?", "Ich nehm gern einen Kaffee. Habt ihr Hafermilch?", "I'd like a coffee. Do you have oat milk?", "Friendly young-vibe cafés often say 'du/ihr' to guests."),
    RegisterPair("Apologizing for being late", "Entschuldigen Sie bitte die Verspätung.", "Tut mir leid, dass ich zu spät bin!", "Sorry I'm late.", "'Entschuldigen Sie' fits meetings; 'Tut mir leid' is warm and personal."),
    RegisterPair("Saying goodbye", "Auf Wiedersehen! Einen schönen Tag noch.", "Tschüss! Hab noch einen schönen Tag!", "Goodbye! Have a nice day.", "'Tschüss' is normal almost everywhere; 'Auf Wiedersehen' is politely formal."),
    RegisterPair("Offering informal address (Duzen)", "Wollen wir uns duzen?", "Bleiben wir beim Du!", "Shall we switch to 'du'?", "In Germany, the older or higher-ranked person usually offers the 'Du'."),
)

@Composable
fun SieVsDuScreen(
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    var preferFormal by remember { mutableStateOf(true) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader("Polite Sie vs. Warm Du", "Toggle between formal & everyday German", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = preferFormal,
                        onClick = { preferFormal = true },
                        label = { Text(com.example.core.tr("Polite (Sie)")) },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("sie_du_formal"),
                    )
                    FilterChip(
                        selected = !preferFormal,
                        onClick = { preferFormal = false },
                        label = { Text(com.example.core.tr("Warm Casual (Du)")) },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("sie_du_casual"),
                    )
                }
            }
            items(registerPairs, key = { it.situation }) { pair ->
                val shown = if (preferFormal) pair.formalSie else pair.casualDu
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(pair.situation, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(shown, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(pair.englishEn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(pair.tip, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                        }
                        IconButton(onClick = { onSpeak(shown) }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Speak phrase")
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
