package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.extras.LearnerExtrasStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

private data class NumTimeDrill(
    val category: String,
    val spokenDe: String,
    val options: List<String>,
    val correctIndex: Int,
    val tip: String,
)

private val numCategories = listOf("Numbers", "Clock Times", "Prices")
private val numTimeBank = listOf(
    NumTimeDrill("Numbers", "einundzwanzig", listOf("12", "21", "31", "20"), 1, "German says ones before tens: ein (1) + und + zwanzig (20) = 21."),
    NumTimeDrill("Numbers", "siebenundvierzig", listOf("74", "47", "48", "57"), 1, "sieben (7) + und + vierzig (40) = 47."),
    NumTimeDrill("Numbers", "sechshundertzweiundneunzig", listOf("629", "692", "962", "682"), 1, "600 + zweiundneunzig (92) = 692."),
    NumTimeDrill("Numbers", "dreizehn", listOf("30", "13", "31", "14"), 1, "drei (3) + zehn (10) = 13 (dreißig is 30)."),
    NumTimeDrill("Clock Times", "halb vier", listOf("04:30", "03:30", "04:15", "03:45"), 1, "'halb vier' means halfway to four → 03:30!"),
    NumTimeDrill("Clock Times", "Viertel vor acht", listOf("08:15", "07:45", "07:15", "08:45"), 1, "'vor' = before; a quarter before 8 → 07:45."),
    NumTimeDrill("Clock Times", "Viertel nach zwei", listOf("01:45", "02:15", "02:30", "02:45"), 1, "'nach' = past; quarter past 2 → 02:15."),
    NumTimeDrill("Clock Times", "siebzehn Uhr zwanzig", listOf("05:20 AM", "17:20 (5:20 PM)", "17:12", "07:20 PM"), 1, "Official 24-hour clock: 17:00 = 5:00 PM."),
    NumTimeDrill("Prices", "drei Euro fünfzig", listOf("€3.05", "€3.50", "€3.15", "€5.30"), 1, "Cents follow Euro directly without saying 'Cent'."),
    NumTimeDrill("Prices", "vierzehn Euro neunundneunzig", listOf("€40.99", "€14.99", "€14.89", "€19.49"), 1, "vierzehn (14) + neunundneunzig (99) = €14.99."),
    NumTimeDrill("Prices", "zweiundzwanzig Euro fünf", listOf("€22.50", "€22.05", "€20.25", "€25.02"), 1, "Careful: 'fünf' = €0.05, while 'fünfzig' = €0.50."),
)

@Composable
fun NumbersTimeTrainerScreen(
    onBack: () -> Unit,
    onSpeak: (String, Float?) -> Unit,
    onRecordMinutes: (Int) -> Unit,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val extrasPrefs = remember(context) { LearnerExtrasStore.prefs(context) }

    var cat by remember { mutableStateOf("Numbers") }
    val items = remember(cat) { numTimeBank.filter { it.category == cat } }
    var idx by remember(cat) { mutableIntStateOf(0) }
    var picked by remember(cat, idx) { mutableIntStateOf(-1) }
    var correct by remember { mutableIntStateOf(0) }
    var total by remember { mutableIntStateOf(0) }

    val drill = items[idx % items.size]

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader(
            title = "Numbers, Time & Prices",
            subtitle = if (total == 0) "Audio drills for spoken German digits" else "Score: $correct / $total",
            onBack = onBack,
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    numCategories.forEach { c ->
                        FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c) })
                    }
                }
            }
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(com.example.core.trf("{1} · Listen carefully", drill.category), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onSpeak(drill.spokenDe, 0.95f) }, modifier = Modifier.weight(1f).height(48.dp).testTag("num_play_btn")) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(com.example.core.tr("Play Normal"))
                            }
                            OutlinedButton(onClick = { onSpeak(drill.spokenDe, 0.65f) }, modifier = Modifier.height(48.dp)) {
                                Text(com.example.core.tr("Slow"))
                            }
                        }
                        drill.options.forEachIndexed { oIdx, opt ->
                            val bg = when {
                                picked < 0 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                oIdx == drill.correctIndex -> MaterialTheme.colorScheme.primaryContainer
                                oIdx == picked -> MaterialTheme.colorScheme.errorContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = bg,
                                onClick = {
                                    if (picked < 0) {
                                        picked = oIdx
                                        total++
                                        if (oIdx == drill.correctIndex) correct++
                                        else {
                                            LearnerExtrasStore.recordMistake(
                                                prefs = extrasPrefs,
                                                source = "Numbers & Time",
                                                prompt = drill.spokenDe,
                                                wrongAnswer = opt,
                                                correctAnswer = drill.options[drill.correctIndex],
                                                tip = drill.tip,
                                            )
                                        }
                                        if (total % 4 == 0) onRecordMinutes(2)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("num_opt_$oIdx"),
                            ) {
                                Text(opt, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                            }
                        }
                        if (picked >= 0) {
                            Surface(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(com.example.core.trf("Spoken: \"{1}\" — {2}", drill.spokenDe, drill.tip), modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
                            }
                            Button(onClick = { idx++; picked = -1 }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                Text(com.example.core.tr("Next Drill →"))
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
