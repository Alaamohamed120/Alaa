package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "طالب جديد",
    val currentLevel: String = "A0",
    val dailyGoalMinutes: Long = 10L,
    val preferredAccent: String = "US",
    val speechRate: Double = 1.0,
    val arabicHelpEnabled: Boolean = true,
    val leaderboardOptIn: Boolean = true,
    val microModeEnabled: Boolean = false,
    val darkModePref: String = "SYSTEM",
    val fontScalePref: String = "NORMAL",
    val streakDays: Long = 0L,
    val totalXp: Long = 0L,
    val studyMinutesTotal: Long = 0L,
    val wordsLearnedCount: Long = 0L,
    val speakingAccuracySum: Double = 0.0,
    val speakingAttemptsCount: Long = 0L,
    val lastActiveDate: String = "",
    val placementCompleted: Boolean = false,
    val reminderHour: Long = 20L,
    val reminderMinute: Long = 0L,
    val reminderEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val averageSpeakingAccuracy: Int
        get() = if (speakingAttemptsCount <= 0L) 0 else (speakingAccuracySum / speakingAttemptsCount).toInt().coerceIn(0, 100)

    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "displayName" to displayName.ifBlank { "Learner" }.take(80),
        "currentLevel" to CefrLevel.fromCode(currentLevel).code,
        "dailyGoalMinutes" to dailyGoalMinutes.coerceIn(5L, 20L).let {
            when {
                it <= 5L -> 5L
                it <= 10L -> 10L
                it <= 15L -> 15L
                else -> 20L
            }
        },
        "preferredAccent" to if (preferredAccent == "UK") "UK" else "US",
        "speechRate" to speechRate.coerceIn(0.5, 1.5),
        "arabicHelpEnabled" to arabicHelpEnabled,
        "leaderboardOptIn" to leaderboardOptIn,
        "microModeEnabled" to microModeEnabled,
        "darkModePref" to darkModePref.takeIf { it in setOf("SYSTEM", "LIGHT", "DARK") }.orEmpty().ifEmpty { "SYSTEM" },
        "fontScalePref" to fontScalePref.takeIf { it in setOf("NORMAL", "LARGE") }.orEmpty().ifEmpty { "NORMAL" },
        "streakDays" to streakDays.coerceAtLeast(0L),
        "totalXp" to totalXp.coerceAtLeast(0L),
        "studyMinutesTotal" to studyMinutesTotal.coerceAtLeast(0L),
        "wordsLearnedCount" to wordsLearnedCount.coerceAtLeast(0L),
        "speakingAccuracySum" to speakingAccuracySum.coerceAtLeast(0.0),
        "speakingAttemptsCount" to speakingAttemptsCount.coerceAtLeast(0L),
        "lastActiveDate" to lastActiveDate.take(20),
        "placementCompleted" to placementCompleted,
        "reminderHour" to reminderHour.coerceIn(0L, 23L),
        "reminderMinute" to reminderMinute.coerceIn(0L, 59L),
        "reminderEnabled" to reminderEnabled,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class UserProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val lessonId: String = "",
    val unitId: String = "",
    val levelId: String = "A0",
    val completed: Boolean = false,
    val bestScore: Long = 0L,
    val attemptsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ReviewItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val vocabId: String = "",
    val word: String = "",
    val ipa: String = "",
    val meaningAr: String = "",
    val exampleEn: String = "",
    val exampleAr: String = "",
    val soundTipAr: String = "",
    val levelId: String = "A0",
    val easeFactor: Double = 2.5,
    val intervalDays: Long = 0L,
    val repetitions: Long = 0L,
    val dueAtMillis: Long = 0L,
    val lastQuality: Long = 0L,
    val wrongCount: Long = 0L,
    val savedByUser: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AttemptLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val lessonId: String = "",
    val exerciseId: String = "",
    val exerciseType: String = "",
    val score: Long = 0L,
    val recognizedText: String = "",
    val durationSec: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StreakLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val minutesStudied: Long = 0L,
    val xpEarned: Long = 0L,
    val lessonsCompleted: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val currentLevel: String = "A0",
    val weeklyXp: Long = 0L,
    val streakDays: Long = 0L,
    val optedIn: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
