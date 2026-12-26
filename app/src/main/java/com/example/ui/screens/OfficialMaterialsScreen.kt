package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.zip.ZipInputStream

val LocalOpenOfficial = staticCompositionLocalOf<(String) -> Unit> { {} }

private val SOURCES = listOf(
    "Goethe-Institut" to "https://www.goethe.de/en/spr/ueb.html",
    "DW Learn German" to "https://learngerman.dw.com/en/overview",
)
private val FILE_TYPES = setOf("pdf", "mp3", "mp4", "zip")

fun isOfficial(url: String): Boolean {
    val uri = Uri.parse(url)
    val host = uri.host.orEmpty()
    return uri.scheme == "https" &&
        listOf("goethe.de", "dw.com").any { host == it || host.endsWith(".$it") }
}

private fun extensionOf(name: String) = name.substringAfterLast('.', "").lowercase()

private fun download(url: String, name: String, agent: String, dir: File): File {
    dir.mkdirs()
    val request = Request.Builder().url(url).header("User-Agent", agent).apply {
        CookieManager.getInstance().getCookie(url)?.let { header("Cookie", it) }
    }.build()
    val target = File(dir, name)
    val part = File(dir, "$name.part")
    OkHttpClient().newCall(request).execute().use { response ->
        check(response.isSuccessful) { "HTTP ${response.code}" }
        part.outputStream().use { response.body!!.byteStream().copyTo(it) }
    }
    check(part.renameTo(target)) { "Could not save file" }
    return target
}

private fun unzip(zip: File) {
    val dir = File(zip.parentFile, zip.nameWithoutExtension).apply { mkdirs() }
    ZipInputStream(zip.inputStream().buffered()).use { input ->
        generateSequence { input.nextEntry }.filter { !it.isDirectory }.forEach { entry ->
            // Flatten paths so an entry can never escape the target folder.
            val name = File(entry.name).name
            if (extensionOf(name) in FILE_TYPES - "zip") {
                File(dir, name).outputStream().use { input.copyTo(it) }
            }
        }
    }
    zip.delete()
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun OfficialMaterialsScreen(initialUrl: String?, onBack: () -> Unit, onPlayMedia: (String, String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dir = remember { File(context.filesDir, "official") }
    fun listFiles() = dir.walk().filter { it.isFile && extensionOf(it.name) in FILE_TYPES }.toList()
    var files by remember { mutableStateOf(listFiles()) }
    var page by remember { mutableStateOf(initialUrl) }
    var pdf by remember { mutableStateOf<File?>(null) }
    var webView by remember { mutableStateOf<WebView?>(null) }

    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

    fun save(url: String, name: String, agent: String) {
        if (!isOfficial(url)) return toast("Only official Goethe / DW files")
        toast("Downloading $name")
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val file = download(url, name, agent, dir)
                    if (extensionOf(name) == "zip") unzip(file)
                }
            }.onSuccess { files = listFiles(); toast("Saved $name") }
                .onFailure { toast("Download failed: ${it.message}") }
        }
    }

    BackHandler {
        when {
            pdf != null -> pdf = null
            page != null && webView?.canGoBack() == true -> webView?.goBack()
            page != null -> page = null
            else -> onBack()
        }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        val openPdf = pdf
        val openPage = page
        when {
            openPdf != null -> PdfViewer(openPdf)
            openPage != null -> {
                TextButton(onClick = { page = null }) { Text("← My files") }
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                                    val url = request.url.toString()
                                    val name = request.url.lastPathSegment.orEmpty()
                                    if (extensionOf(name) !in FILE_TYPES) return false
                                    save(url, File(name).name, view.settings.userAgentString)
                                    return true
                                }
                            }
                            setDownloadListener { url, agent, disposition, mime, _ ->
                                save(url, File(URLUtil.guessFileName(url, disposition, mime)).name, agent)
                            }
                            loadUrl(openPage)
                            webView = this
                        }
                    },
                )
            }
            else -> LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    TextButton(onClick = onBack) { Text("← Back") }
                    Text("Official materials", style = MaterialTheme.typography.headlineSmall)
                    Text("Files come directly from the official sites and belong to their owners. SprachWeg is not affiliated with Goethe-Institut or DW.")
                }
                items(SOURCES) { (title, url) ->
                    Button(onClick = { page = url }, modifier = Modifier.fillMaxWidth()) { Text(title) }
                }
                items(files, key = { it.path }) { file ->
                    Row(Modifier.fillMaxWidth()) {
                        Text(
                            file.name,
                            Modifier.weight(1f).clickable {
                                if (extensionOf(file.name) == "pdf") pdf = file
                                else onPlayMedia(file.name, file.absolutePath)
                            }.padding(vertical = 12.dp),
                        )
                        TextButton(onClick = { file.delete(); files = listFiles() }) { Text("Delete") }
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfViewer(file: File) {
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
