package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

private data class BureaucracyTopic(val term: String, val summary: String, val keyDoc: String)

private val bureaucracyBank = listOf(
    BureaucracyTopic("Anmeldung", "Register your address at the Bürgeramt within 14 days of moving in. Unlocks tax ID, bank accounts, and contracts.", "Wohnungsgeberbestätigung + Passport"),
    BureaucracyTopic("Steuerklasse (Tax Class)", "Determines monthly income tax withholding (1 = single, 3/5 or 4/4 = married, 2 = single parent).", "Steuer-ID (mailed after Anmeldung)"),
    BureaucracyTopic("Rundfunkbeitrag (GEZ)", "Mandatory public broadcasting fee per household (~18.36 €/month), even if you don't own a TV.", "Beitragsnummer letter"),
    BureaucracyTopic("Krankenkasse", "Mandatory health insurance: GKV (public, ~14.6% split with employer) or PKV (private).", "Versicherungskarte"),
    BureaucracyTopic("Schufa", "Germany's credit score agency. Landlords nearly always ask for a Schufa-BonitätsAuskunft before signing a lease.", "Schufa report + last 3 payslips"),
    BureaucracyTopic("Kaution (Deposit)", "Security deposit up to 3× cold rent (Kaltmiete), returned after moving out if the apartment is intact.", "Mietvertrag + Übergabeprotokoll"),
    BureaucracyTopic("Feiertage (Holidays)", "National days off include Tag der Deutschen Einheit (Oct 3), Neujahr, Tag der Arbeit (May 1), and Christmas. Several differ by Bundesland.", "Regional state calendar"),
)

@Composable
fun BureaucracyGuideScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader("Life & Bureaucracy Guide", "Anmeldung, Taxes, Schufa & Holidays explained", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(bureaucracyBank, key = { it.term }) { t ->
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(t.term, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(t.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(com.example.core.trf("Needed: {1}", t.keyDoc), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
