package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.CefrLevel
import com.example.data.model.LeaderboardEntry
import com.example.data.model.ReviewItem
import com.example.data.model.StreakLog
import com.example.data.model.UserProfile
import com.example.data.model.UserProgress
import com.example.data.model.VocabItem
import com.example.domain.Sm2Scheduler
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class FirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must sign in with Google before accessing Firestore.")

    fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun yesterdayDateKey(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user profile observation." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeLessonProgress(userId: String): Flow<List<UserProgress>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user progress observation." }
        val path = "users/$uid/progress"
        emitAll(
            db.collection("users").document(uid).collection("progress")
                .snapshots()
                .map { snap -> snap.toObjects(UserProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeReviews(userId: String): Flow<List<ReviewItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user reviews observation." }
        val path = "users/$uid/reviews"
        emitAll(
            db.collection("users").document(uid).collection("reviews")
                .snapshots()
                .map { snap -> snap.toObjects(ReviewItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeStreakLogs(userId: String): Flow<List<StreakLog>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user streakLogs observation." }
        val path = "users/$uid/streakLogs"
        emitAll(
            db.collection("users").document(uid).collection("streakLogs")
                .snapshots()
                .map { snap -> snap.toObjects(StreakLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .whereEqualTo("optedIn", true)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.weeklyXp }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfileExists(displayNameHint: String): Result<UserProfile> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) return Result.success(existing)
            }
            val safeName = displayNameHint.ifBlank { "طالب جديد" }.take(80)
            val initial = UserProfile(
                userId = uid,
                displayName = safeName,
                currentLevel = "A0",
                dailyGoalMinutes = 10L,
            )
            docRef.set(initial.toCreateMap(uid)).await()
            val createdSnap = docRef.get().await()
            val created = createdSnap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: initial
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun completePlacement(
        assignedLevel: CefrLevel,
        dailyGoalMinutes: Int,
        preferredAccent: String,
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val clampedGoal = when {
                dailyGoalMinutes <= 5 -> 5L
                dailyGoalMinutes <= 10 -> 10L
                dailyGoalMinutes <= 15 -> 15L
                else -> 20L
            }
            db.collection("users").document(uid).update(
                mapOf(
                    "currentLevel" to assignedLevel.code,
                    "dailyGoalMinutes" to clampedGoal,
                    "preferredAccent" to if (preferredAccent == "UK") "UK" else "US",
                    "microModeEnabled" to (clampedGoal == 5L),
                    "placementCompleted" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSettings(updates: Map<String, Any>): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val sanitized = updates.toMutableMap().apply {
                this["updatedAt"] = FieldValue.serverTimestamp()
            }
            db.collection("users").document(uid).update(sanitized).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncLeaderboard(profile: UserProfile): Result<Unit> {
        var path = "leaderboard"
        return try {
            val uid = requireUserId()
            path = "leaderboard/$uid"
            val docRef = db.collection("leaderboard").document(uid)
            if (!profile.leaderboardOptIn) {
                val snap = docRef.get().await()
                if (snap.exists()) {
                    docRef.delete().await()
                }
                return Result.success(Unit)
            }
            val snap = docRef.get().await()
            val safeName = profile.displayName.ifBlank { "Learner" }.take(40)
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "currentLevel" to CefrLevel.fromCode(profile.currentLevel).code,
                        "weeklyXp" to profile.totalXp.coerceAtLeast(0L),
                        "streakDays" to profile.streakDays.coerceAtLeast(0L),
                        "optedIn" to true,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "currentLevel" to CefrLevel.fromCode(profile.currentLevel).code,
                        "weeklyXp" to profile.totalXp.coerceAtLeast(0L),
                        "streakDays" to profile.streakDays.coerceAtLeast(0L),
                        "optedIn" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordLessonCompletion(
        profile: UserProfile,
        lessonId: String,
        unitId: String,
        levelId: String,
        score: Int,
        xpEarned: Int,
        minutesStudied: Int,
        speakingScores: List<Int>,
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val safeScore = score.coerceIn(0, 100).toLong()
            val safeXp = xpEarned.coerceIn(0, 10000).toLong()
            val safeMins = minutesStudied.coerceIn(1, 120).toLong()

            // 1. Update or create lesson progress
            path = "users/$uid/progress/$lessonId"
            val progressRef = db.collection("users").document(uid).collection("progress").document(lessonId)
            val existingProgress = progressRef.get().await()
            if (existingProgress.exists()) {
                val prevBest = existingProgress.getLong("bestScore") ?: 0L
                val prevAttempts = existingProgress.getLong("attemptsCount") ?: 0L
                progressRef.update(
                    mapOf(
                        "completed" to true,
                        "bestScore" to maxOf(prevBest, safeScore),
                        "attemptsCount" to (prevAttempts + 1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                progressRef.set(
                    mapOf(
                        "userId" to uid,
                        "lessonId" to lessonId,
                        "unitId" to unitId,
                        "levelId" to CefrLevel.fromCode(levelId).code,
                        "completed" to true,
                        "bestScore" to safeScore,
                        "attemptsCount" to 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            // 2. Update streak log for today
            val today = todayDateKey()
            path = "users/$uid/streakLogs/$today"
            val streakRef = db.collection("users").document(uid).collection("streakLogs").document(today)
            val existingStreak = streakRef.get().await()
            if (existingStreak.exists()) {
                streakRef.update(
                    mapOf(
                        "minutesStudied" to FieldValue.increment(safeMins),
                        "xpEarned" to FieldValue.increment(safeXp),
                        "lessonsCompleted" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                streakRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to today,
                        "minutesStudied" to safeMins,
                        "xpEarned" to safeXp,
                        "lessonsCompleted" to 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            // 3. Update profile totals and streak
            path = "users/$uid"
            val newStreak = when (profile.lastActiveDate) {
                today -> profile.streakDays.coerceAtLeast(1L)
                yesterdayDateKey() -> profile.streakDays + 1L
                else -> 1L
            }
            val speakSumAdd = speakingScores.sum().toDouble()
            val speakCountAdd = speakingScores.size.toLong()
            db.collection("users").document(uid).update(
                mapOf(
                    "streakDays" to newStreak,
                    "totalXp" to FieldValue.increment(safeXp),
                    "studyMinutesTotal" to FieldValue.increment(safeMins),
                    "speakingAccuracySum" to (profile.speakingAccuracySum + speakSumAdd),
                    "speakingAttemptsCount" to (profile.speakingAttemptsCount + speakCountAdd),
                    "lastActiveDate" to today,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            if (profile.leaderboardOptIn) {
                syncLeaderboard(
                    profile.copy(
                        streakDays = newStreak,
                        totalXp = profile.totalXp + safeXp,
                    )
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun logExerciseAttempt(
        lessonId: String,
        exerciseId: String,
        exerciseType: String,
        score: Int,
        recognizedText: String,
        durationSec: Int,
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("attempts").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "lessonId" to lessonId.take(128),
                    "exerciseId" to exerciseId.take(128),
                    "exerciseType" to exerciseType.take(64),
                    "score" to score.coerceIn(0, 100).toLong(),
                    "recognizedText" to recognizedText.take(500),
                    "durationSec" to durationSec.coerceIn(0, 7200).toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveVocabToReview(vocab: VocabItem, incrementWrong: Boolean = false): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val safeVocabId = vocab.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
            path = "users/$uid/reviews/$safeVocabId"
            val docRef = db.collection("users").document(uid).collection("reviews").document(safeVocabId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "savedByUser" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (incrementWrong) {
                    updates["wrongCount"] = FieldValue.increment(1L)
                    updates["dueAtMillis"] = System.currentTimeMillis()
                }
                docRef.update(updates).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "vocabId" to safeVocabId,
                        "word" to vocab.word.take(100),
                        "ipa" to vocab.ipa.take(100),
                        "meaningAr" to vocab.meaningAr.take(200),
                        "exampleEn" to vocab.exampleEn.take(300),
                        "exampleAr" to vocab.exampleAr.take(300),
                        "soundTipAr" to vocab.soundTipAr.take(300),
                        "levelId" to CefrLevel.fromCode(vocab.levelId).code,
                        "easeFactor" to 2.5,
                        "intervalDays" to 0L,
                        "repetitions" to 0L,
                        "dueAtMillis" to System.currentTimeMillis(),
                        "lastQuality" to 0L,
                        "wrongCount" to if (incrementWrong) 1L else 0L,
                        "savedByUser" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                db.collection("users").document(uid).update(
                    mapOf(
                        "wordsLearnedCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitSm2Review(item: ReviewItem, quality: Int): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val update = Sm2Scheduler.schedule(item, quality)
            val vocabKey = item.vocabId.ifBlank { item.id }
            path = "users/$uid/reviews/$vocabKey"
            val docRef = db.collection("users").document(uid).collection("reviews").document(vocabKey)
            docRef.update(
                mapOf(
                    "easeFactor" to update.easeFactor,
                    "intervalDays" to update.intervalDays,
                    "repetitions" to update.repetitions,
                    "dueAtMillis" to update.dueAtMillis,
                    "lastQuality" to update.lastQuality,
                    "wrongCount" to (item.wrongCount + update.wrongCountDelta),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            db.collection("users").document(uid).update(
                mapOf(
                    "totalXp" to FieldValue.increment(5L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun handleFlowError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
