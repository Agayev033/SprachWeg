package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

private const val REPO = "Agayev033/SprachWeg"
private val TYPES = setOf("md", "txt", "csv", "pdf", "mp3", "mp4")

private val CATEGORIES = listOf("courses", "cards", "books", "audio", "videos", "exams", "ai")

private data class Extra(val path: String, val sha: String) {
    val category get() = path.split('/').getOrElse(1) { "" }
    val name get() = path.substringAfterLast('/')
    val url get() = android.net.Uri.Builder().scheme("https").authority("raw.githubusercontent.com")
        .appendEncodedPath("$REPO/main").apply { path.split('/').forEach { appendPath(it) } }.build().toString()
}

private fun parseTree(json: String): List<Extra> {
    val tree = JSONObject(json).getJSONArray("tree")
    return (0 until tree.length()).map { tree.getJSONObject(it) }
        .map { Extra(it.getString("path"), it.getString("sha")) }
        .filter {
            it.path.startsWith("downloadables/") && it.path.count { c -> c == '/' } >= 2 &&
                it.name.substringAfterLast('.') in TYPES && it.name != "README.md"
        }
}

/** Lessons and cards published in the repository's downloadables folder. */
@Composable
internal fun ExtrasScreen(onBack: () -> Unit, onPlayMedia: (String, String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dir = remember { File(context.filesDir, "extras") }
    var extras by remember { mutableStateOf(emptyList<Extra>()) }
    var status by remember { mutableStateOf("Loading…") }
    var attempt by remember { mutableStateOf(0) }
    var version by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf("") }
    var open by remember { mutableStateOf<File?>(null) }
    var category by remember { mutableStateOf(CATEGORIES.first()) }

    LaunchedEffect(attempt) {
        status = "Loading…"
        val cache = File(dir, "tree.json")
        var error = ""
        extras = withContext(Dispatchers.IO) {
            runCatching {
                val json = fetch("https://api.github.com/repos/$REPO/git/trees/main?recursive=1") { it.body!!.string() }
                parseTree(json).also { dir.mkdirs(); cache.writeText(json) }
            }.getOrElse {
                error = it.message.orEmpty()
                runCatching { parseTree(cache.readText()) }.getOrDefault(emptyList())
            }
        }
        status = if (extras.isEmpty()) "Nothing to show. $error" else ""
    }

    androidx.activity.compose.BackHandler { if (open != null) open = null else onBack() }

    Column(Modifier.fillMaxSize().statusBarsPadding().padding(16.dp)) {
        val file = open
        if (file != null) {
            TextButton(onClick = { open = null }) { Text("← Back") }
            when (file.extension) {
                "pdf" -> PdfViewer(file)
                "csv" -> Cards(file)
                else -> Text(file.readText(), Modifier.verticalScroll(rememberScrollState()))
            }
            return@Column
        }
        Row {
            TextButton(onClick = onBack) { Text("← Back") }
            TextButton(onClick = { attempt++ }) { Text("Refresh") }
        }
        if (status.isNotEmpty()) Text(status)
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            (CATEGORIES + extras.map { it.category }).distinct().forEach { name ->
                FilterChip(
                    selected = name == category,
                    onClick = { category = name },
                    label = { Text(name.replaceFirstChar { it.uppercase() }) },
                )
                Spacer(Modifier.width(8.dp))
            }
        }
        val shown = extras.filter { it.category == category }.sortedBy { it.path }
        if (status.isEmpty() && shown.isEmpty()) Text("Nothing here yet.")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(shown, key = { it.path }) { item ->
                // The content hash is in the file name, so an edited file is offered again.
                val target = File(dir, "${item.sha.take(8)}_${item.name}")
                val saved = remember(item.sha, version) { target.exists() }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(item.path.removePrefix("downloadables/").substringBeforeLast('/'), style = MaterialTheme.typography.labelMedium)
                        Text(item.name.substringBeforeLast('.'), style = MaterialTheme.typography.titleMedium)
                        Button(
                            enabled = busy.isEmpty(),
                            onClick = {
                                if (saved) {
                                    if (target.extension in setOf("mp3", "mp4")) onPlayMedia(item.name, target.absolutePath)
                                    else open = target
                                } else {
                                    busy = item.path
                                    scope.launch {
                                        runCatching { withContext(Dispatchers.IO) { download(item.url, target) {} } }
                                            .onFailure { status = "Download failed: ${it.message}" }
                                        busy = ""
                                        version++
                                    }
                                }
                            },
                        ) { Text(if (busy == item.path) "Downloading…" else if (saved) "Open" else "Download") }
                    }
                }
            }
        }
    }
}

@Composable
private fun Cards(file: File) {
    val cards = remember(file) {
        file.readLines().filter { ';' in it }.map { it.substringBefore(';') to it.substringAfter(';') }
    }
    if (cards.isEmpty()) {
        Text("No cards in this file.")
        return
    }
    var index by remember(file) { mutableStateOf(0) }
    var flipped by remember(file) { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth().height(220.dp).clickable { flipped = !flipped }) {
        Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
            Text(if (flipped) cards[index].second else cards[index].first, style = MaterialTheme.typography.headlineMedium)
        }
    }
    Button(onClick = { index = (index + 1) % cards.size; flipped = false }) { Text("Next (${index + 1}/${cards.size})") }
}
