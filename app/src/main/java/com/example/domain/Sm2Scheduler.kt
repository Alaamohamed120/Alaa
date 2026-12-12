package com.example.domain

import com.example.data.model.ReviewItem
import kotlin.math.roundToLong

object Sm2Scheduler {
    private const val DAY_MS = 24L * 60L * 60L * 1000L

    data class Sm2Update(
        val easeFactor: Double,
        val intervalDays: Long,
        val repetitions: Long,
        val dueAtMillis: Long,
        val lastQuality: Long,
        val wrongCountDelta: Long,
    )

    /**
     * Standard SM-2 spaced repetition calculation.
     * quality: 0..5 (0-2 = reset/again, 3 = hard, 4 = good, 5 = easy)
     */
    fun schedule(current: ReviewItem, quality: Int, nowMillis: Long = System.currentTimeMillis()): Sm2Update {
        val q = quality.coerceIn(0, 5)
        var ef = current.easeFactor.coerceIn(1.3, 4.0)
        var reps = current.repetitions
        val interval: Long
        var wrongDelta = 0L

        if (q < 3) {
            reps = 0L
            interval = 0L // Review again today / soon
            wrongDelta = 1L
        } else {
            interval = when (reps) {
                0L -> 1L
                1L -> 6L
                else -> (current.intervalDays.coerceAtLeast(1L) * ef).roundToLong().coerceIn(1L, 3650L)
            }
            reps += 1L
        }

        val efDelta = 0.1 - (5 - q) * (0.08 + (5 - q) * 0.02)
        ef = (ef + efDelta).coerceIn(1.3, 4.0)

        val dueAt = if (interval == 0L) {
            nowMillis + 10L * 60L * 1000L // 10 minutes later for "Again"
        } else {
            nowMillis + interval * DAY_MS
        }

        return Sm2Update(
            easeFactor = ef,
            intervalDays = interval,
            repetitions = reps,
            dueAtMillis = dueAt,
            lastQuality = q.toLong(),
            wrongCountDelta = wrongDelta,
        )
    }
}
