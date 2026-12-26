package com.example.data.audio

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class AudiobookItem(
    val id: String,
    val title: String,
    val author: String,
    val downloads: Int,
    val coverUrl: String,
)

data class AudioTrack(
    val title: String,
    val mp3Url: String,
    val sizeBytes: Long,
)

object LibriVoxRepository {

    suspend fun searchGermanAudiobooks(query: String): Result<List<AudiobookItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val qClean = query.trim()
                val rawQuery = if (qClean.isBlank()) {
                    "collection:librivoxaudio AND language:(ger OR German)"
                } else {
                    "collection:librivoxaudio AND language:(ger OR German) AND ($qClean)"
                }
                val encoded = URLEncoder.encode(rawQuery, "UTF-8")
                val url = "https://archive.org/advancedsearch.php?q=$encoded&fl[]=identifier&fl[]=title&fl[]=creator&fl[]=downloads&sort[]=downloads+desc&rows=25&page=1&output=json"
                val body = httpGet(url)
                parseArchiveAudiobooksJson(body)
            }
        }

    fun parseArchiveAudiobooksJson(rawJson: String): List<AudiobookItem> {
        val docs = JSONObject(rawJson).optJSONObject("response")?.optJSONArray("docs") ?: return emptyList()
        val out = mutableListOf<AudiobookItem>()
        for (i in 0 until docs.length()) {
            val d = docs.optJSONObject(i) ?: continue
            val id = d.optString("identifier").trim()
            val title = d.optString("title").trim()
            if (id.isBlank() || title.isBlank()) continue
            val creator = when (val c = d.opt("creator")) {
                is String -> c
                is org.json.JSONArray -> (0 until c.length()).joinToString(", ") { c.optString(it) }
                else -> "LibriVox Reader"
            }.ifBlank { "LibriVox Reader" }
            out.add(
                AudiobookItem(
                    id = id,
                    title = title,
                    author = creator,
                    downloads = d.optInt("downloads", 0),
                    coverUrl = "https://archive.org/services/img/$id",
                )
            )
        }
        return out
    }

    suspend fun fetchTracks(identifier: String): Result<List<AudioTrack>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = httpGet("https://archive.org/metadata/$identifier/files")
                parseArchiveAudioTracks(identifier, body)
            }
        }

    fun parseArchiveAudioTracks(identifier: String, rawJson: String): List<AudioTrack> {
        val arr = JSONObject(rawJson).optJSONArray("result") ?: return emptyList()
        val tracks = mutableListOf<AudioTrack>()
        for (i in 0 until arr.length()) {
            val f = arr.optJSONObject(i) ?: continue
            val name = f.optString("name")
            if (!name.endsWith(".mp3", ignoreCase = true)) continue
            if (name.contains("_64kb", ignoreCase = true)) continue
            val label = f.optString("title").ifBlank { name.removeSuffix(".mp3").replace('_', ' ') }
            tracks.add(
                AudioTrack(
                    title = label,
                    mp3Url = "https://archive.org/download/$identifier/${URLEncoder.encode(name, "UTF-8").replace("+", "%20")}",
                    sizeBytes = f.optLong("size", 0L),
                )
            )
        }
        if (tracks.isEmpty()) {
            // Fall back to 64kb MP3s if only those exist
            for (i in 0 until arr.length()) {
                val f = arr.optJSONObject(i) ?: continue
                val name = f.optString("name")
                if (!name.endsWith(".mp3", ignoreCase = true)) continue
                tracks.add(
                    AudioTrack(
                        title = f.optString("title").ifBlank { name.removeSuffix(".mp3").replace('_', ' ') },
                        mp3Url = "https://archive.org/download/$identifier/${URLEncoder.encode(name, "UTF-8").replace("+", "%20")}",
                        sizeBytes = f.optLong("size", 0L),
                    )
                )
            }
        }
        return tracks.sortedBy { it.title }.take(40)
    }

    private fun httpGet(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 12_000
            instanceFollowRedirects = true
            requestMethod = "GET"
            setRequestProperty("User-Agent", "SprachWeg-Android/1.0")
        }
        return try {
            if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
