package com.example.data.downloads

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.media3.common.MimeTypes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

object SubtitleFormatHelper {
    private val supportedExts = listOf("srt", "vtt", "ass", "ssa", "ttml", "xml")

    fun extensionFromNameOrUrl(nameOrUrl: String): String {
        val clean = nameOrUrl.substringBefore('?').substringBefore('#').lowercase()
        val ext = clean.substringAfterLast('.', "")
        return if (ext in supportedExts) ext else "srt"
    }

    fun mimeTypeFor(pathOrUrl: String): String = when (extensionFromNameOrUrl(pathOrUrl)) {
        "vtt" -> MimeTypes.TEXT_VTT
        "ass", "ssa" -> MimeTypes.TEXT_SSA
        "ttml", "xml" -> MimeTypes.APPLICATION_TTML
        else -> MimeTypes.APPLICATION_SUBRIP
    }

    fun isSupportedSubtitleFile(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in supportedExts
    }
}

class SubtitleBundleManager(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private fun subsDir(): File = File(context.filesDir, "media_subs").apply { mkdirs() }

    /**
     * Finds any bundled companion subtitle file for a media item:
     * 1. Saved in app-private `media_subs/<itemId>.<ext>`
     * 2. Sitting side-by-side next to a downloaded local file (e.g. `video.mp4` + `video.srt` / `video.de.srt` / `video.vtt`)
     */
    fun findBundledSubtitle(itemId: String, localVideoPath: String = ""): File? {
        if (itemId.isNotBlank()) {
            val match = subsDir().listFiles()?.firstOrNull { f ->
                f.isFile && f.nameWithoutExtension == itemId && SubtitleFormatHelper.isSupportedSubtitleFile(f.name)
            }
            if (match != null && match.length() > 0L) return match
        }
        if (localVideoPath.startsWith("/")) {
            val videoFile = File(localVideoPath)
            val parent = videoFile.parentFile
            if (parent != null && parent.isDirectory) {
                val base = videoFile.nameWithoutExtension
                val candidates = listOf(
                    "$base.srt", "$base.de.srt", "$base.vtt", "$base.de.vtt",
                    "$base.ass", "$base.ssa", "$base.ttml",
                )
                for (name in candidates) {
                    val f = File(parent, name)
                    if (f.isFile && f.length() > 0L) return f
                }
            }
        }
        return null
    }

    fun allBundledMap(): Map<String, File> {
        val out = mutableMapOf<String, File>()
        subsDir().listFiles()?.forEach { f ->
            if (f.isFile && f.length() > 0L && SubtitleFormatHelper.isSupportedSubtitleFile(f.name)) {
                out[f.nameWithoutExtension] = f
            }
        }
        return out
    }

    /**
     * Downloads a remote subtitle track (.srt/.vtt) and bundles it alongside the media item
     * (and mirrors a copy to the user's custom SAF download folder when configured).
     */
    suspend fun downloadSubtitleForItem(
        itemId: String,
        subtitleUrl: String,
        customTreeUri: String = "",
    ): File? = withContext(Dispatchers.IO) {
        if (itemId.isBlank() || subtitleUrl.isBlank()) return@withContext null
        runCatching {
            val ext = SubtitleFormatHelper.extensionFromNameOrUrl(subtitleUrl)
            val dest = File(subsDir(), "$itemId.$ext")
            deleteSubtitleForItem(itemId)
            client.newCall(Request.Builder().url(subtitleUrl).build()).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val bytes = resp.body?.bytes() ?: return@runCatching null
                if (bytes.isEmpty()) return@runCatching null
                dest.writeBytes(bytes)
                if (customTreeUri.isNotBlank()) {
                    mirrorToSaf(customTreeUri, "$itemId.$ext", SubtitleFormatHelper.mimeTypeFor(dest.name), bytes)
                }
            }
            if (dest.exists() && dest.length() > 0L) dest else null
        }.getOrNull()
    }

    /**
     * Copies a user-picked local .srt/.vtt/.ass/.ttml subtitle file and bundles it with the given item ID.
     */
    suspend fun attachLocalSubtitle(itemId: String, uri: Uri, displayName: String): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeId = itemId.ifBlank { "media_sub_${System.currentTimeMillis()}" }
                val ext = SubtitleFormatHelper.extensionFromNameOrUrl(displayName)
                deleteSubtitleForItem(safeId)
                val dest = File(subsDir(), "$safeId.$ext")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                } ?: throw IllegalStateException("Could not open selected subtitle file.")
                require(dest.length() > 0L) { "Selected subtitle file is empty." }
                dest
            }
        }

    fun deleteSubtitleForItem(itemId: String) {
        if (itemId.isBlank()) return
        subsDir().listFiles()?.forEach { f ->
            if (f.isFile && f.nameWithoutExtension == itemId) {
                runCatching { f.delete() }
            }
        }
    }

    private fun mirrorToSaf(treeUriStr: String, fileName: String, mime: String, bytes: ByteArray) {
        runCatching {
            val treeUri = Uri.parse(treeUriStr)
            val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
            val docUri = DocumentsContract.createDocument(context.contentResolver, parentUri, mime, fileName) ?: return
            context.contentResolver.openOutputStream(docUri, "w")?.use { it.write(bytes) }
        }
    }
}
