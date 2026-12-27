package com.example.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File

private const val LATEST_RELEASE = "https://api.github.com/repos/Agayev033/SprachWeg/releases/latest"

private data class Update(val version: Int, val apkUrl: String)

private val client = OkHttpClient()

/** Release tags are "v<versionCode>"; the release carries one signed APK. */
private fun findUpdate(): Update? =
    client.newCall(Request.Builder().url(LATEST_RELEASE).build()).execute().use { response ->
        check(response.isSuccessful || response.code == 404) { "HTTP ${response.code}" }
        if (!response.isSuccessful) return null
        val release = JSONObject(response.body!!.string())
        val version = release.getString("tag_name").removePrefix("v").toIntOrNull() ?: return null
        val assets = release.getJSONArray("assets")
        val apk = (0 until assets.length()).map { assets.getJSONObject(it) }
            .firstOrNull { it.getString("name").endsWith(".apk") } ?: return null
        Update(version, apk.getString("browser_download_url")).takeIf { it.version > BuildConfig.VERSION_CODE }
    }

private fun downloadApk(context: Context, update: Update): File {
    val dir = File(context.cacheDir, "updates").apply { mkdirs() }
    val apk = File(dir, "update.apk")
    client.newCall(Request.Builder().url(update.apkUrl).build()).execute().use { response ->
        check(response.isSuccessful) { "HTTP ${response.code}" }
        apk.outputStream().use { response.body!!.byteStream().copyTo(it) }
    }
    return apk
}

private fun install(context: Context, apk: File) {
    if (android.os.Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        return
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", apk)
    context.startActivity(
        Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}

@Composable
fun UpdatePrompt() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var update by remember { mutableStateOf<Update?>(null) }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        update = withContext(Dispatchers.IO) { runCatching { findUpdate() }.getOrNull() }
    }
    val found = update ?: return
    AlertDialog(
        onDismissRequest = { if (!busy) update = null },
        title = { Text("Update available") },
        text = { Text(message.ifEmpty { "Version ${found.version} is ready to install." }) },
        confirmButton = {
            TextButton(
                enabled = !busy,
                onClick = {
                    busy = true
                    message = "Downloading…"
                    scope.launch {
                        runCatching {
                            install(context, withContext(Dispatchers.IO) { downloadApk(context, found) })
                        }.onSuccess { message = "Allow the install, then tap Update again if needed." }
                            .onFailure { message = "Update failed: ${it.message}" }
                        busy = false
                    }
                },
            ) { Text("Update") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = { update = null }) { Text("Later") } },
    )
}

/** Profile button: checks on demand and reports the result. */
@Composable
fun CheckForUpdatesButton() {
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf("") }
    var check by remember { mutableStateOf(0) }
    androidx.compose.material3.OutlinedButton(
        modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
        onClick = {
            message = "…"
            scope.launch {
                val result = withContext(Dispatchers.IO) { runCatching { findUpdate() } }
                message = when {
                    result.isFailure -> "Check failed: ${result.exceptionOrNull()?.message}"
                    result.getOrNull() == null -> "No update found (version ${BuildConfig.VERSION_CODE})."
                    else -> { check++; "" }
                }
            }
        },
    ) { Text(tr("Check for updates")) }
    if (message.isNotEmpty()) Text(message)
    if (check > 0) key(check) { UpdatePrompt() }
}
