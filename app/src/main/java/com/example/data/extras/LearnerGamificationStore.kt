package com.example.data.extras

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DailyQuest(
    val id: String,
    val title: String,
    val progress: Int,
    val target: Int,
    val xpReward: Int,
    val claimed: Boolean,
)

data class StudyPlanConfig(
    val targetLevel: String = "B1",
    val targetBoard: String = "Goethe",
    val targetDays: Int = 90,
    val checkedTodayCsv: String = "",
    val lastCheckedDateIso: String = "",
)

data class RankInfo(
    val title: String,
    val levelNumber: Int,
    val currentLevelXp: Int,
    val nextLevelXp: Int,
)

object LearnerGamificationStore {
    private const val PREFS = "sprachweg_gamification"
    private const val KEY_XP = "total_xp"
    private const val KEY_QUESTS_DATE = "quests_date_iso"
    private const val KEY_QUESTS_JSON = "quests_json"
    private const val KEY_PLAN_JSON = "study_plan_json"

    fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun loadXp(prefs: SharedPreferences): Int = prefs.getInt(KEY_XP, 0)

    fun addXp(prefs: SharedPreferences, amount: Int): Int {
        val next = (loadXp(prefs) + amount.coerceAtLeast(0)).coerceAtLeast(0)
        prefs.edit().putInt(KEY_XP, next).apply()
        return next
    }

    fun rankForXp(xp: Int): RankInfo {
        val level = (xp / 250) + 1
        val title = when {
            level >= 15 -> "Sprachmeister"
            level >= 10 -> "Kenner"
            level >= 6 -> "Entdecker"
            level >= 3 -> "Lerner"
            else -> "Anfänger"
        }
        return RankInfo(
            title = title,
            levelNumber = level,
            currentLevelXp = xp % 250,
            nextLevelXp = 250,
        )
    }

    fun loadDailyQuests(prefs: SharedPreferences): List<DailyQuest> {
        val today = todayIso()
        val storedDate = prefs.getString(KEY_QUESTS_DATE, "").orEmpty()
        if (storedDate != today) {
            val fresh = listOf(
                DailyQuest("q_practice", "Earn 60 XP in any practice drill", 0, 60, 30, false),
                DailyQuest("q_listen", "Complete 5 audio or speaking checks", 0, 5, 25, false),
                DailyQuest("q_review", "Review 8 flashcards or cloze cards", 0, 8, 25, false),
            )
            saveDailyQuests(prefs, today, fresh)
            return fresh
        }
        val raw = prefs.getString(KEY_QUESTS_JSON, "[]").orEmpty()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                DailyQuest(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    progress = o.optInt("progress", 0),
                    target = o.optInt("target", 1).coerceAtLeast(1),
                    xpReward = o.optInt("xpReward", 20),
                    claimed = o.optBoolean("claimed", false),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun saveDailyQuests(prefs: SharedPreferences, dateIso: String, quests: List<DailyQuest>) {
        val arr = JSONArray()
        quests.forEach { q ->
            arr.put(
                JSONObject().apply {
                    put("id", q.id)
                    put("title", q.title)
                    put("progress", q.progress)
                    put("target", q.target)
                    put("xpReward", q.xpReward)
                    put("claimed", q.claimed)
                }
            )
        }
        prefs.edit()
            .putString(KEY_QUESTS_DATE, dateIso)
            .putString(KEY_QUESTS_JSON, arr.toString())
            .apply()
    }

    fun recordQuestProgress(prefs: SharedPreferences, questId: String, delta: Int) {
        val today = todayIso()
        val quests = loadDailyQuests(prefs).map { q ->
            if (q.id == questId) q.copy(progress = (q.progress + delta).coerceAtMost(q.target)) else q
        }
        saveDailyQuests(prefs, today, quests)
    }

    fun awardActivityXp(prefs: SharedPreferences, xpAmount: Int, questId: String? = null, questDelta: Int = 1): Int {
        val newXp = addXp(prefs, xpAmount)
        recordQuestProgress(prefs, "q_practice", xpAmount)
        if (questId != null && questId != "q_practice") {
            recordQuestProgress(prefs, questId, questDelta)
        }
        return newXp
    }

    fun claimQuest(prefs: SharedPreferences, questId: String): Pair<Int, List<DailyQuest>> {
        val today = todayIso()
        var xp = loadXp(prefs)
        val updated = loadDailyQuests(prefs).map { q ->
            if (q.id == questId && !q.claimed && q.progress >= q.target) {
                xp += q.xpReward
                q.copy(claimed = true)
            } else q
        }
        prefs.edit().putInt(KEY_XP, xp).apply()
        saveDailyQuests(prefs, today, updated)
        return xp to updated
    }

    fun loadStudyPlan(prefs: SharedPreferences): StudyPlanConfig {
        val today = todayIso()
        val raw = prefs.getString(KEY_PLAN_JSON, "").orEmpty()
        val base = if (raw.isBlank()) StudyPlanConfig(lastCheckedDateIso = today) else runCatching {
            val o = JSONObject(raw)
            StudyPlanConfig(
                targetLevel = o.optString("targetLevel", "B1"),
                targetBoard = o.optString("targetBoard", "Goethe"),
                targetDays = o.optInt("targetDays", 90),
                checkedTodayCsv = o.optString("checkedTodayCsv", ""),
                lastCheckedDateIso = o.optString("lastCheckedDateIso", today),
            )
        }.getOrDefault(StudyPlanConfig(lastCheckedDateIso = today))
        return if (base.lastCheckedDateIso != today) {
            base.copy(checkedTodayCsv = "", lastCheckedDateIso = today).also { saveStudyPlan(prefs, it) }
        } else base
    }

    fun saveStudyPlan(prefs: SharedPreferences, config: StudyPlanConfig) {
        val obj = JSONObject().apply {
            put("targetLevel", config.targetLevel)
            put("targetBoard", config.targetBoard)
            put("targetDays", config.targetDays)
            put("checkedTodayCsv", config.checkedTodayCsv)
            put("lastCheckedDateIso", config.lastCheckedDateIso)
        }
        prefs.edit().putString(KEY_PLAN_JSON, obj.toString()).apply()
    }

    fun computeExamReadinessPercent(
        targetLevelCode: String,
        completedLessons: Int,
        totalLessons: Int,
        masteredCards: Int,
        totalCards: Int,
        avgExamPct: Int,
        writingCount: Int,
    ): Int {
        val lessonScore = if (totalLessons > 0) (completedLessons * 100f / totalLessons) else 0f
        val vocabScore = if (totalCards > 0) (masteredCards * 100f / totalCards) else 0f
        val examScore = avgExamPct.toFloat().coerceIn(0f, 100f)
        val writingScore = (writingCount * 20f).coerceIn(0f, 100f)
        val difficultyFactor = when (targetLevelCode.uppercase()) {
            "A0", "A1" -> 1.0f
            "A2" -> 0.96f
            "B1" -> 0.92f
            "B2" -> 0.88f
            "C1" -> 0.82f
            "C2" -> 0.76f
            else -> 0.92f
        }
        val raw = (lessonScore * 0.30f) + (vocabScore * 0.25f) + (examScore * 0.30f) + (writingScore * 0.15f)
        return (raw * difficultyFactor).toInt().coerceIn(0, 100)
    }
}
