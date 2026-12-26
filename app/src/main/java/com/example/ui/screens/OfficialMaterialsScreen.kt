package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.text.Html
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import android.os.ParcelFileDescriptor
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

val LocalOpenOfficial = staticCompositionLocalOf<(String) -> Unit> { {} }

fun isOfficial(url: String): Boolean {
    val host = Uri.parse(url).host.orEmpty()
    return listOf("goethe.de", "dw.com").any { host == it || host.endsWith(".$it") }
}

private data class Source(val title: String, val url: String)
internal data class Material(val title: String, val url: String, val description: String = "")

private fun dwFeed(title: String, id: String) = Source(title, "https://rss.dw.com/xml/DKpodcast_$id")
private fun goethe(level: String, code: String) =
    Source("Goethe $level", "https://www.goethe.de/ins/be/de/spr/prf/$code/ueb.html")

private val SOURCES = listOf(
    goethe("A1", "gzsd1"), goethe("A2", "gzsd2"), goethe("B1", "gzb1"), goethe("B2", "gzb2"), goethe("C1", "gzc1"), goethe("C2", "gzc2"),
    dwFeed("DW Top-Thema (B1)", "topthemamitvokabeln_de"),
    dwFeed("DW Video-Thema (B2)", "videothema_de"),
    dwFeed("DW Deutschtrainer (A1)", "deutschtrainer_video_de"),
    dwFeed("DW Slow News", "lgn_de"),
)

private val client = OkHttpClient()

private const val USER_AGENT = "SprachWeg/1.0 (+https://github.com/Agayev033/SprachWeg)"

// Direct links listed on the official A1 practice page, used if the page cannot be read.
private fun a1Fallback(): List<Material> {
    val pdf = "https://www.goethe.de/pro/relaunch/prf/materialien/A1_sd1/sd_1_"
    val video = "https://goethemp4s.akamaized.net/resources/files/mp430/pruefungstraining_"
    return listOf(
        Material("A1 Modellsatz (PDF)", "${pdf}modellsatz.pdf"),
        Material("A1 Übungssatz 01 (PDF)", "${pdf}uebungssatz01.pdf"),
        Material("A1 Übungssatz 02 (PDF)", "${pdf}uebungssatz02.pdf"),
    ) + (1..3).map { Material("A1 Hören $it (MP4)", "$video${it}_hoeren_a1_erwachsene.mp4") }
}

internal fun <T> fetch(url: String, read: (okhttp3.Response) -> T): T =
    client.newCall(Request.Builder().url(url).header("User-Agent", USER_AGENT).build()).execute().use {
        check(it.isSuccessful) { "HTTP ${it.code}" }
        read(it)
    }

private fun plain(html: String) = Html.fromHtml(html, Html.FROM_HTML_MODE_LEGACY).toString().trim()

internal fun parseFeed(xml: String): List<Material> {
    val parser = Xml.newPullParser().apply { setInput(xml.reader()) }
    val result = mutableListOf<Material>()
    var inItem = false
    var title = ""
    var url = ""
    var description = ""
    while (parser.next() != XmlPullParser.END_DOCUMENT) {
        if (parser.eventType == XmlPullParser.START_TAG) {
            when (parser.name) {
                "item" -> { inItem = true; title = ""; url = ""; description = "" }
                "title" -> if (inItem) title = parser.nextText()
                "description" -> if (inItem) description = plain(parser.nextText())
                "enclosure" -> url = parser.getAttributeValue(null, "url").orEmpty()
            }
        } else if (parser.eventType == XmlPullParser.END_TAG && parser.name == "item") {
            inItem = false
            if (url.isNotBlank()) result += Material(title, url.replace("http://", "https://"), description)
        }
    }
    return result
}

/** Reads the direct file links from an official Goethe practice page. */
internal fun parsePage(html: String): List<Material> =
    Regex(
        """<a\b[^>]*?href\s*=\s*["']([^"']+\.(?:pdf|mp3|mp4)(?:\?[^"']*)?)["'][^>]*>(.*?)</a>""",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
    )
        .findAll(html)
        .map { match ->
            val (href, label) = match.destructured
            val url = when {
                href.startsWith("//") -> "https:$href"
                href.startsWith("/") -> "https://www.goethe.de$href"
                else -> href.replace("http://", "https://")
            }
            Material(plain(label).ifBlank { url.substringAfterLast('/') }, url)
        }
        .distinctBy { it.url }
        .toList()

private fun fileFor(dir: File, url: String): File {
    val name = Uri.parse(url).lastPathSegment.orEmpty()
    return File(dir, "${url.hashCode().toUInt()}_$name")
}

// App-wide scope so leaving the screen does not cancel a download. Values are percentages.
private object Downloads {
    val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.Main)
    val progress = mutableStateMapOf<String, Int>()
    val slots = kotlinx.coroutines.sync.Semaphore(2)
}

internal fun download(url: String, target: File, onProgress: (Int) -> Unit) {
    target.parentFile?.mkdirs()
    val part = File(target.path + ".part")
    val have = if (part.exists()) part.length() else 0L
    val request = Request.Builder().url(url).header("User-Agent", USER_AGENT)
    if (have > 0) request.header("Range", "bytes=$have-")
    client.newCall(request.build()).execute().use { response ->
        if (response.code == 416) part.delete()
        check(response.isSuccessful) { "HTTP ${response.code}" }
        val resumed = response.code == 206
        val body = response.body!!
        val start = if (resumed) have else 0L
        val total = if (body.contentLength() > 0) start + body.contentLength() else -1L
        java.io.FileOutputStream(part, resumed).use { out ->
            val input = body.byteStream()
            val buffer = ByteArray(64 * 1024)
            var done = start
            var shown = -1
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                out.write(buffer, 0, count)
                done += count
                val percent = if (total > 0) (done * 100 / total).toInt() else 0
                if (percent != shown) { shown = percent; onProgress(percent) }
            }
        }
    }
    check(part.renameTo(target)) { "Could not save file" }
}

private fun startDownload(app: android.content.Context, url: String, file: File) {
    if (url in Downloads.progress || file.exists()) return
    Downloads.progress[url] = 0
    Downloads.scope.launch {
        runCatching {
            withContext(Dispatchers.IO) { Downloads.slots.withPermit { download(url, file) { Downloads.progress[url] = it } } }
        }.onFailure { Toast.makeText(app, "Download failed: ${it.message}", Toast.LENGTH_SHORT).show() }
        Downloads.progress.remove(url)
    }
}

@Composable
fun OfficialMaterialsScreen(initialUrl: String?, onBack: () -> Unit, onPlayMedia: (String, String) -> Unit) {
    val context = LocalContext.current
    val dir = remember { File(context.filesDir, "official") }
    var source by remember {
        mutableStateOf(SOURCES.first { initialUrl?.contains("dw.com") != true || it.url.contains("dw.com") })
    }
    var materials by remember { mutableStateOf(emptyList<Material>()) }
    var status by remember { mutableStateOf("") }
    var version by remember { mutableStateOf(0) }
    var pdf by remember { mutableStateOf<File?>(null) }

    // The list is cached so downloaded lessons stay reachable offline.
    var attempt by remember { mutableStateOf(0) }
    var savedOnly by remember { mutableStateOf(false) }
    LaunchedEffect(source, attempt) {
        materials = emptyList()
        status = "Loading…"
        val cache = File(dir, "list_${source.url.hashCode().toUInt()}")
        val isFeed = source.url.contains("rss.dw.com")
        var error = ""
        materials = withContext(Dispatchers.IO) {
            fun parse(text: String) =
                if (isFeed) parseFeed(text.removePrefix("\uFEFF").trimStart()) else parsePage(text)

            val online = runCatching {
                val text = fetch(source.url) { it.body!!.string() }
                parse(text).also {
                    check(it.isNotEmpty()) { "No file links in the response" }
                    dir.mkdirs()
                    cache.writeText(text)
                }
            }.onFailure { error = "${it.javaClass.simpleName}: ${it.message}" }.getOrNull()

            online
                ?: runCatching { parse(cache.readText()) }.getOrNull()?.takeIf { it.isNotEmpty() }
                ?: when (source.title) {
                    "Goethe A1" -> a1Fallback()
                    "Goethe A2" -> listOf(Material("A2 Übungssatz (PDF)", "https://www.goethe.de/pro/relaunch/prf/materialien/A2/A2_Uebungssatz_Erwachsene.pdf"))
                    "Goethe C2" -> listOf(Material("C2 Übungssatz (PDF)", "https://www.goethe.de/pro/relaunch/prf/materialien/C2/c2-uebungssatz.pdf"))
                    else -> emptyList()
                }
        }
        status = if (materials.isEmpty()) "Could not load this list. $error" else ""
    }

    var showExtras by remember { mutableStateOf(false) }
    if (showExtras) {
        ExtrasScreen(onBack = { showExtras = false }, onPlayMedia = onPlayMedia)
        return
    }
    BackHandler { if (pdf != null) pdf = null else onBack() }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        val openPdf = pdf
        if (openPdf != null) {
            PdfViewer(openPdf)
            return@Column
        }
        TextButton(onClick = onBack) { Text("← Back") }
        Button(onClick = { showExtras = true }, modifier = Modifier.padding(horizontal = 16.dp)) {
            Text("SprachWeg downloads")
        }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            SOURCES.forEach {
                FilterChip(selected = it == source, onClick = { source = it }, label = { Text(it.title) })
                Spacer(Modifier.width(8.dp))
            }
        }
        Text("© Goethe-Institut / DW. SprachWeg is not affiliated with them.", Modifier.padding(16.dp))
        Row(Modifier.padding(horizontal = 16.dp)) {
            TextButton(onClick = { savedOnly = !savedOnly }) { Text(if (savedOnly) "Show list" else "Downloaded") }
            if (!savedOnly) TextButton(onClick = {
                materials.forEach { startDownload(context.applicationContext, it.url, fileFor(dir, it.url)) }
            }) { Text("Download all") }
        }
        if (savedOnly) {
            val files = remember(version, Downloads.progress.size) {
                dir.listFiles().orEmpty().filter { it.extension in setOf("pdf", "mp3", "mp4") }
            }
            LazyColumn(Modifier.padding(horizontal = 16.dp)) {
                items(files, key = { it.name }) { file ->
                    val name = file.name.substringAfter('_')
                    Row(Modifier.fillMaxWidth()) {
                        TextButton(
                            onClick = { if (file.extension == "pdf") pdf = file else onPlayMedia(name, file.absolutePath) },
                            modifier = Modifier.weight(1f),
                        ) { Text("$name (${file.length() / 1024} KB)") }
                        TextButton(onClick = { file.delete(); version++ }) { Text("Delete") }
                    }
                }
            }
            return@Column
        }
        if (status.isNotEmpty()) {
            Text(if ("403" in status) "The site refused the app (HTTP 403)." else status, Modifier.padding(16.dp))
            if (status != "Loading…") Row {
                TextButton(onClick = { attempt++ }) { Text("Retry") }
                val uri = androidx.compose.ui.platform.LocalUriHandler.current
                TextButton(onClick = { uri.openUri(source.url) }) { Text("Open in browser") }
            }
        }
        LazyColumn(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(materials, key = { it.url }) { item ->
                val file = fileFor(dir, item.url)
                val percent = Downloads.progress[item.url]
                val saved = remember(item.url, version, percent) { file.exists() }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                        if (item.description.isNotBlank()) Text(item.description, maxLines = 4)
                        Row {
                            Button(
                                enabled = percent == null,
                                onClick = {
                                    if (saved) {
                                        if (file.extension == "pdf") pdf = file
                                        else onPlayMedia(item.title, file.absolutePath)
                                    } else {
                                        startDownload(context.applicationContext, item.url, file)
                                    }
                                },
                            ) { Text(if (percent != null) "Downloading $percent%" else if (saved) "Open" else "Download") }
                            if (saved) TextButton(onClick = { file.delete(); version++ }) { Text("Delete") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PdfViewer(file: File) {
    val renderer = remember(file) {
        runCatching { PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)) }.getOrNull()
    }
    if (renderer == null) {
        Text("Could not open this PDF", Modifier.padding(16.dp))
        return
    }
    DisposableEffect(renderer) { onDispose { synchronized(renderer) { renderer.close() } } }
    val width = LocalContext.current.resources.displayMetrics.widthPixels
    LazyColumn(Modifier.fillMaxSize()) {
        items(renderer.pageCount) { index ->
            val bitmap = remember(index) {
                synchronized(renderer) {
                    renderer.openPage(index).use { page ->
                        Bitmap.createBitmap(width, width * page.height / page.width, Bitmap.Config.ARGB_8888).also {
                            it.eraseColor(Color.WHITE)
                            page.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        }
                    }
                }
            }
            Image(bitmap.asImageBitmap(), contentDescription = "Page ${index + 1}", modifier = Modifier.fillMaxWidth())
        }
    }
}
