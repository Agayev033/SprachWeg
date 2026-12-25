package com.example.domain.sm2

import com.example.data.database.FlashcardEntity
import kotlin.math.max
import kotlin.math.roundToInt

enum class ReviewRating(val key: String, val quality: Int) {
    AGAIN("again", 1),
    HARD("hard", 3),
    GOOD("good", 4),
    EASY("easy", 5);
}

data class Sm2Result(
    val easeFactor: Double,
    val intervalDays: Int,
    val repetitions: Int,
    val lapses: Int,
    val nextReviewAt: Long,
    val lastRating: String,
)

object Sm2Scheduler {
    private const val DAY_MS = 24L * 60L * 60L * 1000L
    private const val MIN_EASE = 1.3

    fun schedule(
        card: FlashcardEntity,
        rating: ReviewRating,
        nowMs: Long = System.currentTimeMillis(),
    ): Sm2Result {
        var ef = card.easeFactor
        var reps = card.repetitions
        var lapses = card.lapses
        val nextIntervalDays: Int
        val nextReviewAt: Long

        when (rating) {
            ReviewRating.AGAIN -> {
                reps = 0
                lapses += 1
                nextIntervalDays = 0
                ef = max(MIN_EASE, ef - 0.20)
                // Re-queue in 5 minutes during short-term learning
                nextReviewAt = nowMs + 5L * 60L * 1000L
            }
            ReviewRating.HARD -> {
                reps = if (reps == 0) 1 else reps + 1
                nextIntervalDays = if (card.intervalDays <= 1) 1 else max(1, (card.intervalDays * 1.2).roundToInt())
                ef = max(MIN_EASE, ef - 0.15)
                nextReviewAt = nowMs + nextIntervalDays * DAY_MS
            }
            ReviewRating.GOOD -> {
                nextIntervalDays = when (reps) {
                    0 -> 1
                    1 -> 6
                    else -> max(1, (card.intervalDays * ef).roundToInt())
                }
                reps += 1
                nextReviewAt = nowMs + nextIntervalDays * DAY_MS
            }
            ReviewRating.EASY -> {
                nextIntervalDays = when (reps) {
                    0 -> 4
                    1 -> 10
                    else -> max(2, (card.intervalDays * ef * 1.3).roundToInt())
                }
                reps += 1
                ef = (ef + 0.15).coerceAtMost(3.5)
                nextReviewAt = nowMs + nextIntervalDays * DAY_MS
            }
        }

        return Sm2Result(
            easeFactor = ef,
            intervalDays = nextIntervalDays,
            repetitions = reps,
            lapses = lapses,
            nextReviewAt = nextReviewAt,
            lastRating = rating.key,
        )
    }

    fun previewLabel(card: FlashcardEntity, rating: ReviewRating): String {
        val result = schedule(card, rating, nowMs = 0L)
        return when {
            rating == ReviewRating.AGAIN -> "5m"
            result.intervalDays == 1 -> "1d"
            result.intervalDays < 30 -> "${result.intervalDays}d"
            else -> "${(result.intervalDays / 30.0).roundToInt()}mo"
        }
    }
}
