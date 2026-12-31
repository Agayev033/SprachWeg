package com.example.ui.screens

import com.example.ui.i18n.Text
import com.example.core.tr
import androidx.compose.foundation.clickable
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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

internal data class Extra(val path: String, val sha: String) {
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

/** Which tab of Downloads & Storage a repository folder belongs to. */
private fun tabOf(folder: String) = when (folder) {
    "audio", "videos" -> "media"
    "courses", "books" -> "course"
    "cards" -> "cards"
    "exams" -> "exam"
    "ai" -> "gguf"
    else -> "all"
}

internal class Extras {
    var all by mutableStateOf(emptyList<Extra>())
    var status by mutableStateOf("Loading…")
    var attempt by mutableStateOf(0)
    var version by mutableStateOf(0)
    var busy by mutableStateOf("")
    fun count(tab: String) = all.count { tab == "all" || tabOf(it.category) == tab }
}

/** Loads the list of files published in the repository's downloadables folder. */
@Composable
internal fun rememberExtras(): Extras {
    val context = LocalContext.current
    val state = remember { Extras() }
    LaunchedEffect(state.attempt) {
        state.status = "Loading…"
        val dir = File(context.filesDir, "extras")
        val cache = File(dir, "tree.json")
        var error = ""
        state.all = withContext(Dispatchers.IO) {
            runCatching {
                // The index file has no API rate limit. The API is the backup if it is missing.
                val json = runCatching {
                    fetch("https://raw.githubusercontent.com/$REPO/main/downloadables/index.json") { it.body!!.string() }
                }.getOrElse {
                    fetch("https://api.github.com/repos/$REPO/git/trees/main?recursive=1") { it.body!!.string() }
                }
                parseTree(json).also { dir.mkdirs(); cache.writeText(json) }
            }.getOrElse {
                error = it.message.orEmpty()
                runCatching { parseTree(cache.readText()) }.getOrDefault(emptyList())
            }
        }
        state.status = if (state.all.isEmpty()) "Could not load online files. $error" else ""
    }
    return state
}

/** Repository files shown inside the matching tab of Downloads & Storage. */
@Composable
internal fun ExtrasSection(extras: Extras, tab: String, onPlayMedia: (String, String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dir = remember { File(context.filesDir, "extras") }
    var open by remember { mutableStateOf<File?>(null) }

    open?.let { file ->
        Dialog(onDismissRequest = { open = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.fillMaxSize()) {
                Column(Modifier.padding(16.dp)) {
                    TextButton(onClick = { open = null }) { Text(tr("← Back")) }
                    when (file.extension) {
                        "pdf" -> PdfViewer(file)
                        "csv" -> Cards(file)
                        else -> Text(file.readText(), Modifier.verticalScroll(rememberScrollState()))
                    }
                }
            }
        }
    }

    val language = com.example.core.LocalSupportLanguage.current.code
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text(tr("Online from SprachWeg"), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = { extras.attempt++ }) { Text(tr("Refresh")) }
        }
        if (extras.status.isNotEmpty()) Text(extras.status)
        extras.all.filter { (tab == "all" || tabOf(it.category) == tab) && matchesLanguage(it.path, language) }.sortedBy { it.path }.forEach { item ->
            key(item.path) {
                // The content hash is in the file name, so an edited file is offered again.
                val target = File(dir, "${item.sha.take(8)}_${item.name}")
                val saved = remember(item.sha, extras.version) { target.exists() }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(item.category, style = MaterialTheme.typography.labelMedium)
                        Text(item.name.substringBeforeLast('.'), style = MaterialTheme.typography.titleMedium)
                        Row {
                            Button(
                                enabled = extras.busy.isEmpty(),
                                onClick = {
                                    if (saved) {
                                        if (target.extension in setOf("mp3", "mp4")) onPlayMedia(item.name, target.absolutePath)
                                        else open = target
                                    } else {
                                        extras.busy = item.path
                                        scope.launch {
                                            runCatching { withContext(Dispatchers.IO) { download(item.url, target) {} } }
                                                .onFailure { extras.status = "Download failed: ${it.message}" }
                                            extras.busy = ""
                                            extras.version++
                                        }
                                    }
                                },
                            ) { Text(tr(if (extras.busy == item.path) "Downloading…" else if (saved) "Open" else "Download")) }
                            if (saved) TextButton(onClick = { target.delete(); extras.version++ }) { Text(tr("Delete")) }
                        }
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
        Text(com.example.core.tr("No cards in this file."))
        return
    }
    var index by remember(file) { mutableStateOf(0) }
    var flipped by remember(file) { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth().height(220.dp).clickable { flipped = !flipped }) {
        Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
            Text(if (flipped) cards[index].second else cards[index].first, style = MaterialTheme.typography.headlineMedium)
        }
    }
    Button(onClick = { index = (index + 1) % cards.size; flipped = false }) { Text(com.example.core.trf("Next ({1}/{2})", index + 1, cards.size)) }
}

/** A file inside an en, az or tr folder is only for that language; others are for everyone. */
private fun matchesLanguage(path: String, language: String): Boolean {
    val folder = path.split('/').dropLast(1).firstOrNull { it in setOf("en", "az", "tr") }
    return folder == null || folder == language
}
