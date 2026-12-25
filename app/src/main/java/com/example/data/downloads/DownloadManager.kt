package com.example.data.downloads

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.provider.DocumentsContract
import android.util.Log
import com.example.core.NetworkMonitor
import com.example.data.database.DownloadDao
import com.example.data.database.DownloadItemEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class StorageSummary(
    val dbBytes: Long,
    val ggufBytes: Long,
    val otherMediaBytes: Long,
    val freeDeviceBytes: Long,
)

object DownloadFolderHelper {
    const val DEFAULT_LABEL = "App Internal Storage (Default)"

    fun formatFolderLabel(customUri: String, customLabel: String): String {
        if (customUri.isBlank()) return DEFAULT_LABEL
        if (customLabel.isNotBlank()) return customLabel
        val lastSeg = runCatching {
            val decoded = Uri.decode(customUri)
            decoded.substringAfterLast('/').substringAfterLast(':').ifBlank { decoded }
        }.getOrDefault(customUri)
        return lastSeg.ifBlank { DEFAULT_LABEL }
    }

    fun readableTreeLabel(treeUri: Uri): String {
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull().orEmpty()
        if (docId.isNotBlank()) {
            val parts = docId.split(':', limit = 2)
            val root = if (parts[0].equals("primary", ignoreCase = true)) "Internal" else parts[0]
            val path = parts.getOrNull(1)?.trim('/')?.ifBlank { "Root" } ?: "Root"
            return "$root / $path"
        }
        return treeUri.lastPathSegment?.substringAfterLast(':')?.ifBlank { "Selected Folder" } ?: "Selected Folder"
    }

    fun extensionFor(category: String, mimeType: String, remoteUrl: String): String {
        val lowerUrl = remoteUrl.lowercase()
        val lowerMime = mimeType.lowercase()
        return when {
            category == "gguf_model" || lowerUrl.endsWith(".gguf") -> ".gguf"
            lowerMime.contains("audio/mpeg") || lowerUrl.endsWith(".mp3") -> ".mp3"
            lowerMime.contains("video/mp4") || lowerUrl.endsWith(".mp4") -> ".mp4"
            lowerMime.contains("video/webm") || lowerUrl.endsWith(".webm") -> ".webm"
            lowerMime.contains("audio/ogg") || lowerUrl.endsWith(".ogg") -> ".ogg"
            lowerMime.contains("tab-separated") || lowerUrl.endsWith(".tsv") -> ".tsv"
            lowerMime.contains("json") || lowerUrl.endsWith(".json") -> ".json"
            else -> ".bin"
        }
    }
}

class AppDownloadManager(
    private val context: Context,
    private val downloadDao: DownloadDao,
    private val networkMonitor: NetworkMonitor,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = ConcurrentHashMap<String, Job>()
    val subtitleManager = SubtitleBundleManager(context)

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private fun modelsDir(): File = File(context.filesDir, "models").apply { mkdirs() }
    private fun packsDir(): File = File(context.filesDir, "packs").apply { mkdirs() }
    private fun mediaDir(): File = File(context.filesDir, "media").apply { mkdirs() }

    fun defaultFolderDisplayPath(): String = File(context.filesDir, "downloads").absolutePath

    fun startOrResume(
        itemId: String,
        wifiOnly: Boolean,
        customTreeUri: String = "",
        subtitleUrl: String = "",
    ) {
        if (jobs[itemId]?.isActive == true) return
        val job = scope.launch {
            val item = downloadDao.getById(itemId) ?: return@launch
            if (item.remoteUrl.isBlank()) {
                downloadDao.updateState(
                    id = itemId, status = "completed", downloaded = item.totalBytes,
                    total = item.totalBytes, localPath = item.localPath, error = "", updatedAt = System.currentTimeMillis()
                )
                return@launch
            }
            if (!networkMonitor.checkCurrentlyOnline()) {
                downloadDao.updateState(
                    itemId, "failed", item.downloadedBytes, item.totalBytes, item.localPath,
                    "No internet connection.", System.currentTimeMillis()
                )
                return@launch
            }
            if (wifiOnly && !networkMonitor.isOnWifi()) {
                downloadDao.updateState(
                    itemId, "paused", item.downloadedBytes, item.totalBytes, item.localPath,
                    "Waiting for Wi-Fi (Wi-Fi-only enabled in Settings).", System.currentTimeMillis()
                )
                return@launch
            }

            val ext = DownloadFolderHelper.extensionFor(item.category, item.mimeType, item.remoteUrl)
            val fileName = "${item.id}$ext"

            // Try user-chosen SAF folder first when configured (for fresh downloads).
            val useSafTree = customTreeUri.isNotBlank() && !item.localPath.startsWith("/")
            if (useSafTree) {
                val safResult = downloadToSafFolder(item, customTreeUri, fileName, subtitleUrl)
                if (safResult) return@launch
            }

            // Default app-private internal storage (supports byte-range resume).
            val targetDir = when (item.category) {
                "gguf_model" -> modelsDir()
                "media_pack" -> mediaDir()
                else -> packsDir()
            }
            val outFile = if (item.localPath.isNotBlank() && !item.localPath.startsWith("content://")) {
                File(item.localPath)
            } else {
                File(targetDir, fileName)
            }
            var existingBytes = if (outFile.exists()) outFile.length() else 0L

            try {
                downloadDao.updateState(
                    itemId, "downloading", existingBytes, item.totalBytes,
                    outFile.absolutePath, "", System.currentTimeMillis()
                )

                val reqBuilder = Request.Builder().url(item.remoteUrl)
                if (existingBytes > 0L) {
                    reqBuilder.addHeader("Range", "bytes=$existingBytes-")
                }

                client.newCall(reqBuilder.build()).execute().use { response ->
                    if (!response.isSuccessful && response.code != 206) {
                        downloadDao.updateState(
                            itemId, "failed", existingBytes, item.totalBytes, outFile.absolutePath,
                            "Server returned HTTP ${response.code}", System.currentTimeMillis()
                        )
                        return@launch
                    }

                    val body = response.body ?: throw IllegalStateException("Empty download response.")
                    val isPartial = response.code == 206
                    val totalBytes = if (isPartial) existingBytes + body.contentLength().coerceAtLeast(0L)
                    else body.contentLength().takeIf { it > 0 } ?: item.totalBytes

                    if (!isPartial && outFile.exists()) {
                        outFile.delete()
                        existingBytes = 0L
                    }

                    RandomAccessFile(outFile, "rw").use { raf ->
                        raf.seek(existingBytes)
                        body.byteStream().use { input ->
                            val buffer = ByteArray(16 * 1024)
                            var downloaded = existingBytes
                            var lastUiPush = 0L
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                raf.write(buffer, 0, read)
                                downloaded += read
                                val now = System.currentTimeMillis()
                                if (now - lastUiPush > 350L) {
                                    lastUiPush = now
                                    downloadDao.updateState(
                                        itemId, "downloading", downloaded, totalBytes,
                                        outFile.absolutePath, "", now
                                    )
                                }
                            }
                            val subFile = if (subtitleUrl.isNotBlank()) {
                                subtitleManager.downloadSubtitleForItem(itemId, subtitleUrl, customTreeUri)
                            } else null
                            val fallbackNote = when {
                                useSafTree && subFile != null -> "Saved to default storage with bundled subtitle (.${subFile.extension})."
                                useSafTree -> "Saved to default app storage (custom folder unavailable)."
                                subFile != null -> "Bundled with subtitle file (${subFile.name})."
                                else -> ""
                            }
                            downloadDao.updateState(
                                itemId, "completed", downloaded, maxOf(downloaded, totalBytes),
                                outFile.absolutePath, fallbackNote, System.currentTimeMillis()
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                val cur = if (outFile.exists()) outFile.length() else existingBytes
                downloadDao.updateState(
                    itemId, "paused", cur, item.totalBytes, outFile.absolutePath,
                    "Paused", System.currentTimeMillis()
                )
                throw e
            } catch (e: Exception) {
                Log.e("DownloadManager", "Download failed for $itemId", e)
                val cur = if (outFile.exists()) outFile.length() else existingBytes
                downloadDao.updateState(
                    itemId, "failed", cur, item.totalBytes, outFile.absolutePath,
                    e.localizedMessage ?: "Download error", System.currentTimeMillis()
                )
            } finally {
                jobs.remove(itemId)
            }
        }
        jobs[itemId] = job
    }

    private suspend fun downloadToSafFolder(
        item: DownloadItemEntity,
        treeUriString: String,
        fileName: String,
        subtitleUrl: String = "",
    ): Boolean {
        val docUri: Uri = try {
            val treeUri = Uri.parse(treeUriString)
            val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
            val mime = item.mimeType.ifBlank { "application/octet-stream" }
            if (item.localPath.startsWith("content://")) {
                runCatching { DocumentsContract.deleteDocument(context.contentResolver, Uri.parse(item.localPath)) }
            }
            DocumentsContract.createDocument(context.contentResolver, parentUri, mime, fileName)
                ?: return false
        } catch (e: Exception) {
            Log.w("DownloadManager", "Custom SAF folder unavailable, falling back to internal storage", e)
            return false
        }

        return try {
            downloadDao.updateState(
                item.id, "downloading", 0L, item.totalBytes,
                docUri.toString(), "", System.currentTimeMillis()
            )
            client.newCall(Request.Builder().url(item.remoteUrl).build()).execute().use { response ->
                if (!response.isSuccessful) {
                    runCatching { DocumentsContract.deleteDocument(context.contentResolver, docUri) }
                    downloadDao.updateState(
                        item.id, "failed", 0L, item.totalBytes, "",
                        "Server returned HTTP ${response.code}", System.currentTimeMillis()
                    )
                    return true
                }
                val body = response.body ?: throw IllegalStateException("Empty download response.")
                val totalBytes = body.contentLength().takeIf { it > 0 } ?: item.totalBytes
                val outStream = context.contentResolver.openOutputStream(docUri, "w")
                    ?: throw IllegalStateException("Cannot write to chosen folder.")
                outStream.use { output ->
                    body.byteStream().use { input ->
                        val buffer = ByteArray(16 * 1024)
                        var downloaded = 0L
                        var lastUiPush = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastUiPush > 350L) {
                                lastUiPush = now
                                downloadDao.updateState(
                                    item.id, "downloading", downloaded, totalBytes,
                                    docUri.toString(), "", now
                                )
                            }
                        }
                        val subFile = if (subtitleUrl.isNotBlank()) {
                            subtitleManager.downloadSubtitleForItem(item.id, subtitleUrl, treeUriString)
                        } else null
                        val note = if (subFile != null) "Bundled with subtitle file (${subFile.name})." else ""
                        downloadDao.updateState(
                            item.id, "completed", downloaded, maxOf(downloaded, totalBytes),
                            docUri.toString(), note, System.currentTimeMillis()
                        )
                    }
                }
            }
            true
        } catch (e: CancellationException) {
            runCatching { DocumentsContract.deleteDocument(context.contentResolver, docUri) }
            downloadDao.updateState(
                item.id, "paused", 0L, item.totalBytes, "",
                "Paused", System.currentTimeMillis()
            )
            throw e
        } catch (e: Exception) {
            Log.e("DownloadManager", "SAF download failed for ${item.id}", e)
            runCatching { DocumentsContract.deleteDocument(context.contentResolver, docUri) }
            downloadDao.updateState(
                item.id, "failed", 0L, item.totalBytes, "",
                e.localizedMessage ?: "Download error", System.currentTimeMillis()
            )
            true
        } finally {
            jobs.remove(item.id)
        }
    }

    suspend fun mirrorPackToCustomFolder(
        customTreeUri: String,
        fileName: String,
        mimeType: String,
        content: String,
    ): Uri? = withContext(Dispatchers.IO) {
        if (customTreeUri.isBlank()) return@withContext null
        runCatching {
            val treeUri = Uri.parse(customTreeUri)
            val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
            val docUri = DocumentsContract.createDocument(context.contentResolver, parentUri, mimeType, fileName)
                ?: return@runCatching null
            context.contentResolver.openOutputStream(docUri, "w")?.use {
                it.write(content.toByteArray(Charsets.UTF_8))
            }
            docUri
        }.getOrNull()
    }

    fun pause(itemId: String) {
        jobs[itemId]?.cancel()
    }

    suspend fun deleteDownload(itemId: String) = withContext(Dispatchers.IO) {
        jobs[itemId]?.cancel()
        val item = downloadDao.getById(itemId) ?: return@withContext
        val isLinkedLocalMedia = item.integrityNote.startsWith("local_media_linked")
        val isAnyLocalImport = item.category == "local_import" || item.integrityNote.startsWith("local_")
        if (!isLinkedLocalMedia) {
            if (item.localPath.startsWith("content://")) {
                runCatching {
                    DocumentsContract.deleteDocument(context.contentResolver, Uri.parse(item.localPath))
                }
            } else if (item.localPath.isNotBlank()) {
                val file = File(item.localPath)
                if (file.exists()) file.delete()
            }
        }
        subtitleManager.deleteSubtitleForItem(itemId)
        if (isAnyLocalImport) {
            downloadDao.deleteById(itemId)
        } else {
            downloadDao.updateState(
                itemId, "available", 0L, item.totalBytes, "", "", System.currentTimeMillis()
            )
        }
    }

    suspend fun importLocalMedia(uri: Uri, displayName: String, mimeType: String, sizeBytes: Long): Result<DownloadItemEntity> =
        withContext(Dispatchers.IO) {
            try {
                val id = "media_import_${System.currentTimeMillis()}"
                val persistableGranted = runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                    true
                }.getOrDefault(false)

                val localRef: String
                val totalBytes: Long
                val note: String
                if (persistableGranted) {
                    localRef = uri.toString()
                    totalBytes = sizeBytes.coerceAtLeast(0L)
                    note = "local_media_linked · Linked from device storage (stays private, zero duplicate copy)."
                } else {
                    val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                    val dest = File(mediaDir(), "${id}_$safeName")
                    var copied = 0L
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(dest).use { output ->
                            val buf = ByteArray(16 * 1024)
                            while (true) {
                                val r = input.read(buf)
                                if (r == -1) break
                                output.write(buf, 0, r)
                                copied += r
                            }
                        }
                    } ?: return@withContext Result.failure(IllegalStateException("Could not open selected media file."))
                    localRef = dest.absolutePath
                    totalBytes = copied
                    note = "local_media_copied · Copied into app media storage for offline playback."
                }

                val isVideo = mimeType.startsWith("video/") || displayName.lowercase().let {
                    it.endsWith(".mp4") || it.endsWith(".webm") || it.endsWith(".mkv") || it.endsWith(".mov")
                }
                val entity = DownloadItemEntity(
                    id = id,
                    title = displayName,
                    subtitle = if (isVideo) "Imported local video (plays in Media3 ExoPlayer)" else "Imported local audio (plays in Media3 ExoPlayer)",
                    category = "media_pack",
                    cefrLevel = if (isVideo) "Video" else "Audio",
                    remoteUrl = "",
                    localPath = localRef,
                    totalBytes = totalBytes,
                    downloadedBytes = totalBytes,
                    status = "completed",
                    mimeType = mimeType.ifBlank { if (isVideo) "video/mp4" else "audio/mpeg" },
                    ramHint = "Local file • Plays offline with 0.75x–1.5x speed control",
                    integrityNote = note,
                )
                downloadDao.upsert(entity)
                Result.success(entity)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun importLocalGguf(uri: Uri, displayName: String): Result<DownloadItemEntity> =
        withContext(Dispatchers.IO) {
            try {
                val id = "gguf_import_${System.currentTimeMillis()}"
                val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                val dest = File(modelsDir(), "${id}_$safeName")
                var bytes = 0L
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val r = input.read(buf)
                            if (r == -1) break
                            output.write(buf, 0, r)
                            bytes += r
                        }
                    }
                } ?: return@withContext Result.failure(IllegalStateException("Could not open selected file."))

                val entity = DownloadItemEntity(
                    id = id,
                    title = displayName,
                    subtitle = "Imported local GGUF file",
                    category = "local_import",
                    cefrLevel = "Local AI",
                    remoteUrl = "",
                    localPath = dest.absolutePath,
                    totalBytes = bytes,
                    downloadedBytes = bytes,
                    status = "completed",
                    integrityNote = "Imported from device storage. Requires native llama.cpp JNI bridge for inference.",
                )
                downloadDao.upsert(entity)
                Result.success(entity)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun computeStorageSummary(): StorageSummary {
        val dbFile = context.getDatabasePath("sprachweg.db")
        val dbBytes = if (dbFile.exists()) dbFile.length() else 0L
        val ggufBytes = modelsDir().walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val examPacksDir = File(context.filesDir, "exam_packs")
        val examBytes = if (examPacksDir.exists()) examPacksDir.walkTopDown().filter { it.isFile }.sumOf { it.length() } else 0L
        val flashPacksDir = File(context.filesDir, "flashcard_packs")
        val flashBytes = if (flashPacksDir.exists()) flashPacksDir.walkTopDown().filter { it.isFile }.sumOf { it.length() } else 0L
        val coursePacksDir = File(context.filesDir, "course_packs")
        val courseBytes = if (coursePacksDir.exists()) coursePacksDir.walkTopDown().filter { it.isFile }.sumOf { it.length() } else 0L
        val mediaBytes = mediaDir().walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val subsDir = File(context.filesDir, "media_subs")
        val subsBytes = if (subsDir.exists()) subsDir.walkTopDown().filter { it.isFile }.sumOf { it.length() } else 0L
        val otherBytes = packsDir().walkTopDown().filter { it.isFile }.sumOf { it.length() } + examBytes + flashBytes + courseBytes + mediaBytes + subsBytes
        val stat = try {
            StatFs(Environment.getDataDirectory().path)
        } catch (_: Exception) {
            null
        }
        val freeBytes = stat?.availableBytes ?: 0L
        return StorageSummary(dbBytes, ggufBytes, otherBytes, freeBytes)
    }
}
