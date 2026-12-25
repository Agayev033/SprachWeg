package com.example.data.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

sealed interface GgufRuntimeStatus {
    data object NoModelSelected : GgufRuntimeStatus
    data class FileMissing(val modelTitle: String) : GgufRuntimeStatus
    data class DownloadedRuntimeUnavailable(
        val modelTitle: String,
        val fileSizeBytes: Long,
        val message: String,
    ) : GgufRuntimeStatus
    data class Ready(val modelTitle: String) : GgufRuntimeStatus
}

interface LocalGgufEngine {
    fun inspectModel(modelTitle: String, localPath: String): GgufRuntimeStatus
    suspend fun generateReply(systemPrompt: String, userPrompt: String, localPath: String): Result<String>
}

/**
 * Optional JNI bridge to native `libsprachweg_llama.so` (built from `native/llama_jni/`
 * using `scripts/build-llama-android.sh` or `.github/workflows/android-build-llama.yml`).
 * Pure-Kotlin cloud builds without NDK artifacts safely degrade to `isAvailable = false`.
 */
object NativeLlamaBridge {
    val isAvailable: Boolean
    val loadError: String?

    init {
        var loaded = false
        var error: String? = null
        try {
            System.loadLibrary("sprachweg_llama")
            loaded = true
        } catch (t: UnsatisfiedLinkError) {
            error = t.message
        } catch (t: Throwable) {
            error = t.message
        }
        isAvailable = loaded
        loadError = error
    }

    external fun nativeLoadModel(path: String, nThreads: Int, nCtx: Int): Long
    external fun nativeGenerate(handle: Long, systemPrompt: String, userPrompt: String, maxTokens: Int): String
    external fun nativeFreeModel(handle: Long)
}

/**
 * Bridges SprachWeg to the optional native llama.cpp JNI runtime when packaged in `jniLibs`.
 * When `libsprachweg_llama.so` is absent, validates downloaded GGUF files honestly and reports
 * the build step needed instead of simulating or fabricating model responses.
 */
class StandardLocalGgufBridge : LocalGgufEngine {
    private val sessionMutex = Mutex()
    private var loadedPath: String = ""
    private var sessionHandle: Long = 0L

    override fun inspectModel(modelTitle: String, localPath: String): GgufRuntimeStatus {
        if (localPath.isBlank()) return GgufRuntimeStatus.NoModelSelected
        val file = File(localPath)
        if (!file.exists() || file.length() <= 0L) {
            return GgufRuntimeStatus.FileMissing(modelTitle)
        }
        return if (NativeLlamaBridge.isAvailable) {
            GgufRuntimeStatus.Ready(modelTitle)
        } else {
            GgufRuntimeStatus.DownloadedRuntimeUnavailable(
                modelTitle = modelTitle,
                fileSizeBytes = file.length(),
                message = "GGUF file is stored locally and verified, but this build does not include the native llama.cpp library (libsprachweg_llama.so). Run scripts/build-llama-android.sh or use the GitHub Actions workflow to bundle on-device inference, or switch to Built-in Gemini / Offline Rule Tutor.",
            )
        }
    }

    override suspend fun generateReply(
        systemPrompt: String,
        userPrompt: String,
        localPath: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!NativeLlamaBridge.isAvailable) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Local GGUF inference requires the native llama.cpp runtime (libsprachweg_llama.so). Build with scripts/build-llama-android.sh or the GitHub Actions workflow, or switch to Built-in Gemini (online), a Custom API key, or Offline Rule Tutor."
                )
            )
        }
        val file = File(localPath)
        if (!file.exists() || file.length() <= 0L) {
            return@withContext Result.failure(
                IllegalStateException("Selected GGUF file is missing on disk. Re-download or import it in Downloads & Storage.")
            )
        }

        sessionMutex.withLock {
            try {
                if (sessionHandle == 0L || loadedPath != localPath) {
                    if (sessionHandle != 0L) {
                        NativeLlamaBridge.nativeFreeModel(sessionHandle)
                        sessionHandle = 0L
                        loadedPath = ""
                    }
                    val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 6)
                    val newHandle = NativeLlamaBridge.nativeLoadModel(localPath, threads, 2048)
                    if (newHandle == 0L) {
                        return@withLock Result.failure(
                            IllegalStateException("llama.cpp could not load this GGUF file. Ensure it is a valid quantized model and the device has enough RAM.")
                        )
                    }
                    sessionHandle = newHandle
                    loadedPath = localPath
                }

                val text = NativeLlamaBridge.nativeGenerate(
                    handle = sessionHandle,
                    systemPrompt = systemPrompt,
                    userPrompt = userPrompt,
                    maxTokens = 256,
                ).trim()

                if (text.isBlank() || text.startsWith("Error:")) {
                    Result.failure(IllegalStateException(text.ifBlank { "Local model returned an empty response." }))
                } else {
                    Result.success(text)
                }
            } catch (t: Throwable) {
                Result.failure(IllegalStateException("Local llama.cpp inference failed: ${t.message ?: t::class.simpleName}"))
            }
        }
    }

    fun release() {
        if (NativeLlamaBridge.isAvailable && sessionHandle != 0L) {
            NativeLlamaBridge.nativeFreeModel(sessionHandle)
        }
        sessionHandle = 0L
        loadedPath = ""
    }
}
