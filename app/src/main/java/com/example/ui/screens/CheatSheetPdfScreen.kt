package com.example.ui.screens

import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

@Composable
fun CheatSheetPdfScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var status by remember { mutableStateOf("Generates a crisp A4 printable PDF containing articles, prepositions, adjective endings, and core German rules.") }

    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val doc = PdfDocument()
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                val page = doc.startPage(pageInfo)
                val canvas = page.canvas
                val titlePaint = Paint().apply { textSize = 20f; isFakeBoldText = true }
                val headPaint = Paint().apply { textSize = 13f; isFakeBoldText = true }
                val bodyPaint = Paint().apply { textSize = 11f }

                var y = 52f
                canvas.drawText("SprachWeg — German Quick Cheat Sheet", 40f, y, titlePaint)
                y += 34f

                val sections = listOf(
                    "1. Definite Articles" to listOf("Nom: der | die | das | die", "Akk: den | die | das | die", "Dat: dem | der | dem | den (+n)", "Gen: des(+s) | der | des(+s) | der"),
                    "2. Noun Gender Endings" to listOf("der: -er, -ling, -ig, -ismus, days/months", "die: -ung, -heit, -keit, -schaft, -tion, -e", "das: -chen, -lein, -ment, -um, infinitives"),
                    "3. Two-Way Prepositions (Wo=Dat / Wohin=Akk)" to listOf("an, auf, hinter, in, neben, über, unter, vor, zwischen"),
                    "4. Subordinating Conjunctions (Verb → End)" to listOf("weil, dass, obwohl, wenn, als, damit, bevor, während"),
                    "5. Top Irregular Verbs" to listOf("sein / ist / war / ist gewesen", "haben / hat / hatte / hat gehabt", "werden / wird / wurde / ist geworden", "gehen / geht / ging / ist gegangen", "fahren / fährt / fuhr / ist gefahren"),
                    "6. Essay Connectors (B1–C2)" to listOf("trotzdem (V2), einerseits…andererseits, je…desto, nicht nur…sondern auch"),
                )
                sections.forEach { (head, lines) ->
                    canvas.drawText(head, 40f, y, headPaint)
                    y += 18f
                    lines.forEach { line ->
                        canvas.drawText("• $line", 52f, y, bodyPaint)
                        y += 16f
                    }
                    y += 14f
                }
                doc.finishPage(page)
                context.contentResolver.openOutputStream(uri)?.use { doc.writeTo(it) }
                doc.close()
            }.onSuccess {
                status = com.example.core.Translations.now("Cheat sheet PDF saved successfully!")
            }.onFailure {
                status = "Could not save PDF: ${it.localizedMessage}"
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader("Printable Cheat Sheet PDF", "Export clean A4 German reference sheet", onBack = onBack)
        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(com.example.core.tr("One-Page A4 Reference"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(status, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(
                        onClick = { saveLauncher.launch("SprachWeg_German_CheatSheet.pdf") },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("export_cheatsheet_pdf_btn"),
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(com.example.core.tr("Save Printable PDF"))
                    }
                }
            }
        }
    }
}
