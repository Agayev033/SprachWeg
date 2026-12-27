package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.SupportLanguage
import com.example.core.pickLocalized
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

private data class SurvivalPhrase(
    val category: String,
    val german: String,
    val en: String,
    val az: String,
    val tr: String,
)

private val phraseCategories = listOf("All", "Airport", "Pharmacy", "Supermarket", "Bürgeramt", "Renting", "Emergency")

private val phraseBank = listOf(
    SurvivalPhrase("Airport", "Wo ist das Gate für den Flug nach Berlin?", "Where is the gate for the flight to Berlin?", "Berlin uçuşunun qapısı haradadır?", "Berlin uçuşunun kapısı nerede?"),
    SurvivalPhrase("Airport", "Mein Gepäck ist leider nicht angekommen.", "My luggage unfortunately did not arrive.", "Baqajım təəssüf ki, gəlməyib.", "Bagajım maalesef gelmedi."),
    SurvivalPhrase("Pharmacy", "Haben Sie etwas gegen Kopfschmerzen?", "Do you have something for a headache?", "Baş ağrısına qarşı bir şeyiniz varmı?", "Baş ağrısı için bir şeyiniz var mı?"),
    SurvivalPhrase("Pharmacy", "Wie oft soll ich diese Tabletten nehmen?", "How often should I take these tablets?", "Bu həbləri nə qədər tez-tez qəbul etməliyəm?", "Bu tabletleri ne sıklıkla almalıyım?"),
    SurvivalPhrase("Supermarket", "Darf ich hier mit Karte bezahlen?", "Can I pay by card here?", "Burada kartla ödəyə bilərəmmi?", "Burada kartla ödeyebilir miyim?"),
    SurvivalPhrase("Supermarket", "Wo finde ich frisches Brot?", "Where can I find fresh bread?", "Təzə çörəyi haradan tapa bilərəm?", "Taze ekmeği nerede bulabilirim?"),
    SurvivalPhrase("Bürgeramt", "Ich möchte meine Adresse anmelden.", "I would like to register my address.", "Ünvanımı qeydiyyata salmaq istəyirəm.", "Adresimi kaydettirmek istiyorum."),
    SurvivalPhrase("Bürgeramt", "Welche Unterlagen brauche ich für den Termin?", "Which documents do I need for the appointment?", "Görüş üçün hansı sənədlər lazımdır?", "Randevu için hangi belgeler gerekli?"),
    SurvivalPhrase("Renting", "Wie hoch ist die Warmmiete inklusive Nebenkosten?", "How much is the warm rent including utilities?", "Kommunal xərclər daxil kirayə nə qədərdir?", "Faturalar dahil kira ne kadar?"),
    SurvivalPhrase("Renting", "Gibt es eine Kaution und wann bekomme ich sie zurück?", "Is there a deposit and when do I get it back?", "Depozit varmı və nə vaxt qaytarılır?", "Depozito var mı ve ne zaman geri alırım?"),
    SurvivalPhrase("Emergency", "Bitte rufen Sie sofort einen Krankenwagen!", "Please call an ambulance immediately!", "Zəhmət olmasa dərhal təcili yardım çağırın!", "Lütfen hemen ambulans çağırın!"),
    SurvivalPhrase("Emergency", "Ich brauche dringend Hilfe. Ich spreche nur wenig Deutsch.", "I urgently need help. I speak only a little German.", "Təcili köməyə ehtiyacım var. Az almanca bilirəm.", "Acil yardıma ihtiyacım var. Az Almanca konuşuyorum."),
)

@Composable
fun PhrasebookScreen(
    supportLanguage: SupportLanguage,
    onBack: () -> Unit,
    onSpeak: (String, Float?) -> Unit,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var category by remember { mutableStateOf("All") }
    var search by remember { mutableStateOf("") }
    var copiedNote by remember { mutableStateOf<String?>(null) }

    val filtered = remember(category, search) {
        phraseBank.filter { p ->
            (category == "All" || p.category == category) &&
                (search.isBlank() || p.german.contains(search, true) || p.en.contains(search, true) || p.az.contains(search, true) || p.tr.contains(search, true))
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader(
            title = "Offline Survival Phrasebook",
            subtitle = copiedNote ?: "Real-life German phrases · slow audio & one-tap copy",
            onBack = onBack,
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    singleLine = true,
                    placeholder = { Text(com.example.core.tr("Search phrases…")) },
                    modifier = Modifier.fillMaxWidth().testTag("phrasebook_search_input"),
                )
            }
            item {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    phraseCategories.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
            }
            items(filtered, key = { it.german }) { p ->
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(p.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(p.german, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(pickLocalized(supportLanguage, p.en, p.az, p.tr), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onSpeak(p.german, 0.8f) }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Speak slowly")
                        }
                        IconButton(onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("German phrase", p.german))
                            copiedNote = "Copied: \"${p.german.take(28)}…\""
                        }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy phrase", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
