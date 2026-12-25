package com.example.data.downloads

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.StatFs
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

class AppDownloadManager(
    private val context: Context,
    private val downloadDao: DownloadDao,
    private val networkMonitor: NetworkMonitor,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = ConcurrentHashMap<String, Job>()

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private fun modelsDir(): File = File(context.filesDir, "models").apply { mkdirs() }
    private fun packsDir(): File = File(context.filesDir, "packs").apply { mkdirs() }

    fun startOrResume(itemId: String, wifiOnly: Boolean) {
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

            val ext = if (item.category == "gguf_model") ".gguf" else ".bin"
            val targetDir = if (item.category == "gguf_model") modelsDir() else packsDir()
            val outFile = if (item.localPath.isNotBlank()) File(item.localPath) else File(targetDir, "${item.id}$ext")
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
                            downloadDao.updateState(
                                itemId, "completed", downloaded, maxOf(downloaded, totalBytes),
                                outFile.absolutePath, "", System.currentTimeMillis()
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

    fun pause(itemId: String) {
        jobs[itemId]?.cancel()
    }

    suspend fun deleteDownload(itemId: String) = withContext(Dispatchers.IO) {
        jobs[itemId]?.cancel()
        val item = downloadDao.getById(itemId) ?: return@withContext
        if (item.localPath.isNotBlank()) {
            val file = File(item.localPath)
            if (file.exists()) file.delete()
        }
        if (item.category == "local_import") {
            downloadDao.deleteById(itemId)
        } else {
            downloadDao.updateState(
                itemId, "available", 0L, item.totalBytes, "", "", System.currentTimeMillis()
            )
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
        val otherBytes = packsDir().walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val stat = try {
            StatFs(Environment.getDataDirectory().path)
        } catch (_: Exception) {
            null
        }
        val freeBytes = stat?.availableBytes ?: 0L
        return StorageSummary(dbBytes, ggufBytes, otherBytes, freeBytes)
    }
}
