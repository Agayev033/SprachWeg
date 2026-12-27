package com.example.ui.screens

import com.example.core.tr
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppStrings
import com.example.data.database.WritingSubmissionEntity
import com.example.ui.components.CefrBadge
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader

private val writingTasks = listOf(
    "Sentence" to "Schreiben Sie zwei Sätze über Ihre Familie oder Ihren Alltag.",
    "Email" to "Schreiben Sie eine kurze E-Mail, um einen Termin beim Arzt zu verschieben.",
    "Opinion" to "Was ist Ihre Meinung zum Arbeiten von zu Hause? Begründen Sie kurz.",
    "Essay" to "Erörtern Sie Vor- und Nachteile nachhaltiger Verkehrsmittel in Großstädten.",
)

@Composable
fun WritingCenterScreen(
    submissions: List<WritingSubmissionEntity>,
    feedback: String?,
    score: Int?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSubmit: (String, String, String) -> Unit,
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    var selectedTask by remember { mutableStateOf(writingTasks.first()) }
    var draft by remember { mutableStateOf("") }
    val wordCount = remember(draft) { draft.trim().split(Regex("\\s+")).count { it.isNotBlank() } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = strings.writingCenterTitle,
            subtitle = "AI evaluation online • Deterministic check offline",
            onBack = onBack,
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    writingTasks.forEach { task ->
                        FilterChip(
                            selected = selectedTask.first == task.first,
                            onClick = { selectedTask = task },
                            label = { Text(task.first) },
                        )
                    }
                }
            }
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(selectedTask.second, style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            label = { Text(com.example.core.trf("Your German text ({1} words)", wordCount)) },
                            minLines = 5,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = { onSubmit(selectedTask.first, selectedTask.second, draft) },
                            enabled = draft.isNotBlank() && !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                            } else {
                                Text(tr("Evaluate writing"))
                            }
                        }
                    }
                }
            }
            if (feedback != null) {
                item {
                    EditorialCard(modifier = Modifier.fillMaxWidth(), containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Feedback${score?.let { " · $it/100" }.orEmpty()}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Text(feedback, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            if (submissions.isNotEmpty()) {
                item { Text(tr("Recent submissions"), style = MaterialTheme.typography.titleMedium) }
                items(submissions.take(5), key = { it.id }) { sub ->
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CefrBadge(sub.cefrLevel)
                                Text("${sub.taskType} · ${sub.score}/100", style = MaterialTheme.typography.labelLarge)
                            }
                            Text(sub.userText, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                            Text(sub.providerUsed, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
