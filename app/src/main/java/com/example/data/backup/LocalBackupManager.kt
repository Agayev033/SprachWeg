package com.example.data.backup

import com.example.data.database.SprachWegDatabase
import com.example.data.database.VocabEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class LocalBackupManager(private val db: SprachWegDatabase) {

    suspend fun exportFullBackupJson(): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("format", "sprachweg_backup_v1")
        root.put("exportedAt", System.currentTimeMillis())

        val vocabArr = JSONArray()
        db.vocabDao().getAllOnce().forEach { v ->
            vocabArr.put(
                JSONObject().apply {
                    put("id", v.id)
                    put("german", v.german)
                    put("article", v.article)
                    put("gender", v.gender)
                    put("plural", v.plural)
                    put("wordClass", v.wordClass)
                    put("verbForms", v.verbForms)
                    put("ipa", v.ipa)
                    put("cefrLevel", v.cefrLevel)
                    put("category", v.category)
                    put("meaningEn", v.meaningEn)
                    put("meaningAz", v.meaningAz)
                    put("meaningTr", v.meaningTr)
                    put("exampleDe", v.exampleDe)
                    put("exampleEn", v.exampleEn)
                    put("exampleAz", v.exampleAz)
                    put("exampleTr", v.exampleTr)
                    put("isFavorite", v.isFavorite)
                    put("personalNote", v.personalNote)
                    put("listName", v.listName)
                }
            )
        }
        root.put("vocabulary", vocabArr)

        val lessonArr = JSONArray()
        db.lessonDao().getAllOnce().filter { it.isCompleted || it.lastStep > 0 }.forEach { l ->
            lessonArr.put(
                JSONObject().apply {
                    put("id", l.id)
                    put("isCompleted", l.isCompleted)
                    put("bestScore", l.bestScore)
                    put("lastStep", l.lastStep)
                    put("completedAt", l.completedAt)
                }
            )
        }
        root.put("lessonProgress", lessonArr)
        root.toString(2)
    }

    suspend fun importVocabJson(rawJson: String): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val trimmed = rawJson.trim()
            val array = if (trimmed.startsWith("{")) {
                JSONObject(trimmed).getJSONArray("vocabulary")
            } else {
                JSONArray(trimmed)
            }
            val imported = mutableListOf<VocabEntry>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val german = obj.getString("german")
                val id = obj.optString("id").ifBlank { "v_imp_${german.lowercase().replace(Regex("[^a-zäöüß0-9]"), "_")}_$i" }
                imported += VocabEntry(
                    id = id,
                    german = german,
                    article = obj.optString("article"),
                    gender = obj.optString("gender"),
                    plural = obj.optString("plural"),
                    wordClass = obj.optString("wordClass", "noun"),
                    verbForms = obj.optString("verbForms"),
                    ipa = obj.optString("ipa", ""),
                    cefrLevel = obj.optString("cefrLevel", "A1"),
                    category = obj.optString("category", "Imported"),
                    meaningEn = obj.optString("meaningEn", ""),
                    meaningAz = obj.optString("meaningAz", ""),
                    meaningTr = obj.optString("meaningTr", ""),
                    exampleDe = obj.optString("exampleDe", ""),
                    exampleEn = obj.optString("exampleEn", ""),
                    exampleAz = obj.optString("exampleAz", ""),
                    exampleTr = obj.optString("exampleTr", ""),
                    isFavorite = obj.optBoolean("isFavorite", false),
                    personalNote = obj.optString("personalNote", ""),
                    listName = obj.optString("listName", "Imported"),
                )
            }
            if (imported.isNotEmpty()) {
                db.vocabDao().upsertAll(imported)
            }
            Result.success(imported.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun restoreBackupJson(rawJson: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject(rawJson)
            var restoredLessons = 0
            val lessons = root.optJSONArray("lessonProgress")
            if (lessons != null) {
                for (i in 0 until lessons.length()) {
                    val obj = lessons.getJSONObject(i)
                    db.lessonDao().updateProgress(
                        id = obj.getString("id"),
                        completed = obj.optBoolean("isCompleted", false),
                        score = obj.optInt("bestScore", 0),
                        lastStep = obj.optInt("lastStep", 0),
                        completedAt = obj.optLong("completedAt", 0L),
                    )
                    restoredLessons++
                }
            }
            val vocabCount = if (root.has("vocabulary")) importVocabJson(rawJson).getOrDefault(0) else 0
            Result.success("Restored $vocabCount vocabulary items and $restoredLessons lesson states.")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
