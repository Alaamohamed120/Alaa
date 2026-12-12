package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.FirestoreRepository
import com.example.data.local.CachedLessonProgressEntity
import com.example.data.local.DownloadedUnitEntity
import com.example.data.local.NileSpeakDatabase
import com.example.data.local.UserPreferencesStore
import com.example.data.model.CefrLevel
import com.example.data.model.LeaderboardEntry
import com.example.data.model.ReviewItem
import com.example.data.model.StreakLog
import com.example.data.model.UnitInfo
import com.example.data.model.UserProfile
import com.example.data.model.UserProgress
import com.example.data.model.VocabItem
import com.example.notifications.ReminderScheduler
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "NileSpeakVM"

sealed interface ProfileUiState {
    data object Loading : ProfileUiState
    data class Ready(val profile: UserProfile) : ProfileUiState
    data class Error(val message: String) : ProfileUiState
}

class NileSpeakViewModel(
    private val firestoreRepo: FirestoreRepository,
    private val localDb: NileSpeakDatabase,
    private val prefsStore: UserPreferencesStore,
    private val currentUserId: String,
    private val displayNameHint: String,
) : ViewModel() {

    private val offlineDao = localDb.offlineStudyDao()

    private val _selectedLevel = MutableStateFlow(CefrLevel.A0)
    val selectedLevel: StateFlow<CefrLevel> = _selectedLevel.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isSavingOnboarding = MutableStateFlow(false)
    val isSavingOnboarding: StateFlow<Boolean> = _isSavingOnboarding.asStateFlow()

    val localPreferences = prefsStore.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = com.example.data.local.LocalAppPreferences(),
    )

    val profileState: StateFlow<ProfileUiState> = firestoreRepo.observeProfile(currentUserId)
        .map<UserProfile?, ProfileUiState> { profile ->
            if (profile != null) {
                if (_selectedLevel.value == CefrLevel.A0 && profile.currentLevel != "A0") {
                    _selectedLevel.value = CefrLevel.fromCode(profile.currentLevel)
                }
                viewModelScope.launch {
                    prefsStore.syncFromProfile(
                        darkModePref = profile.darkModePref,
                        fontScalePref = profile.fontScalePref,
                        preferredAccent = profile.preferredAccent,
                        speechRate = profile.speechRate,
                        arabicHelpEnabled = profile.arabicHelpEnabled,
                        microModeEnabled = profile.microModeEnabled,
                        dailyGoalMinutes = profile.dailyGoalMinutes.toInt(),
                        reminderEnabled = profile.reminderEnabled,
                        reminderHour = profile.reminderHour.toInt(),
                        reminderMinute = profile.reminderMinute.toInt(),
                    )
                }
                ProfileUiState.Ready(profile)
            } else {
                ProfileUiState.Loading
            }
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing profile", root)
            emit(ProfileUiState.Error(root.localizedMessage ?: "تعذر تحميل ملف الطالب."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ProfileUiState.Loading,
        )

    private val cloudProgressFlow = firestoreRepo.observeLessonProgress(currentUserId)
        .catch { error ->
            unwrapFirestoreError(error, "progress")
            emit(emptyList())
        }

    val lessonProgressMap: StateFlow<Map<String, UserProgress>> = combine(
        cloudProgressFlow,
        offlineDao.observeCachedProgress(),
    ) { cloudList, localList ->
        val map = mutableMapOf<String, UserProgress>()
        localList.forEach { local ->
            map[local.lessonId] = UserProgress(
                userId = currentUserId,
                lessonId = local.lessonId,
                unitId = local.unitId,
                levelId = local.levelId,
                completed = local.completed,
                bestScore = local.bestScore.toLong(),
                attemptsCount = 1L,
            )
        }
        cloudList.forEach { cloud ->
            map[cloud.lessonId] = cloud
        }
        map.toMap()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyMap(),
    )

    val downloadedUnitIds: StateFlow<Set<String>> = offlineDao.observeDownloadedUnits()
        .map { list -> list.map { it.unitId }.toSet() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptySet(),
        )

    val reviewItems: StateFlow<List<ReviewItem>> = firestoreRepo.observeReviews(currentUserId)
        .catch { error ->
            unwrapFirestoreError(error, "reviews")
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList(),
        )

    val dueReviewItems: StateFlow<List<ReviewItem>> = reviewItems
        .map { list ->
            val now = System.currentTimeMillis()
            list.filter { it.dueAtMillis <= now }.sortedBy { it.dueAtMillis }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList(),
        )

    val streakLogs: StateFlow<List<StreakLog>> = firestoreRepo.observeStreakLogs(currentUserId)
        .catch { error ->
            unwrapFirestoreError(error, "streakLogs")
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList(),
        )

    val leaderboard: StateFlow<List<LeaderboardEntry>> = firestoreRepo.observeLeaderboard()
        .catch { error ->
            unwrapFirestoreError(error, "leaderboard")
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList(),
        )

    init {
        viewModelScope.launch {
            val res = firestoreRepo.ensureUserProfileExists(displayNameHint)
            res.onFailure { e ->
                _statusBanner.value = e.localizedMessage ?: "تعذر إنشاء الملف الشخصي على السحابة."
            }
        }
    }

    fun selectLevel(level: CefrLevel) {
        _selectedLevel.value = level
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun retryProfileInit() {
        viewModelScope.launch {
            firestoreRepo.ensureUserProfileExists(displayNameHint)
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun completePlacement(assignedLevel: CefrLevel, dailyGoalMinutes: Int, accent: String) {
        viewModelScope.launch {
            _isSavingOnboarding.value = true
            _selectedLevel.value = assignedLevel
            val res = firestoreRepo.completePlacement(assignedLevel, dailyGoalMinutes, accent)
            _isSavingOnboarding.value = false
            res.onFailure { _statusBanner.value = it.localizedMessage ?: "تعذر حفظ نتيجة التقييم." }
        }
    }

    fun toggleUnitOffline(unit: UnitInfo) {
        viewModelScope.launch {
            val isDownloaded = unit.id in downloadedUnitIds.value
            if (isDownloaded) {
                offlineDao.removeDownloadedUnit(unit.id)
                _statusBanner.value = "تم إزالة تنزيل وحدة: ${unit.titleAr}"
            } else {
                offlineDao.markUnitDownloaded(DownloadedUnitEntity(unit.id, unit.levelId))
                _statusBanner.value = "الوحدة متاحة الآن بدون إنترنت: ${unit.titleAr}"
            }
        }
    }

    fun toggleMicroMode(enabled: Boolean) {
        viewModelScope.launch {
            val res = firestoreRepo.updateSettings(mapOf("microModeEnabled" to enabled))
            res.onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun completeLesson(
        lessonId: String,
        unitId: String,
        levelId: String,
        score: Int,
        xpEarned: Int,
        minutesStudied: Int,
        speakingScores: List<Int>,
    ) {
        viewModelScope.launch {
            offlineDao.upsertProgress(
                CachedLessonProgressEntity(
                    lessonId = lessonId,
                    unitId = unitId,
                    levelId = levelId,
                    bestScore = score,
                    completed = true,
                )
            )
            val profile = (profileState.value as? ProfileUiState.Ready)?.profile ?: return@launch
            val res = firestoreRepo.recordLessonCompletion(
                profile = profile,
                lessonId = lessonId,
                unitId = unitId,
                levelId = levelId,
                score = score,
                xpEarned = xpEarned,
                minutesStudied = minutesStudied,
                speakingScores = speakingScores,
            )
            res.onFailure { _statusBanner.value = "تم الحفظ محلياً، تعذر المزامنة: ${it.localizedMessage}" }
        }
    }

    fun logAttempt(lessonId: String, exerciseId: String, type: String, score: Int, recognized: String) {
        viewModelScope.launch {
            firestoreRepo.logExerciseAttempt(lessonId, exerciseId, type, score, recognized, 5)
        }
    }

    fun saveVocabToReview(vocab: VocabItem, incrementWrong: Boolean = false) {
        viewModelScope.launch {
            val res = firestoreRepo.saveVocabToReview(vocab, incrementWrong)
            res.onSuccess {
                if (!incrementWrong) {
                    _statusBanner.value = "تمت إضافة \"${vocab.word}\" لقائمة المراجعة"
                }
            }.onFailure {
                _statusBanner.value = it.localizedMessage
            }
        }
    }

    fun submitReviewQuality(item: ReviewItem, quality: Int) {
        viewModelScope.launch {
            val res = firestoreRepo.submitSm2Review(item, quality)
            res.onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun updateUserSettings(
        context: Context,
        updates: Map<String, Any>,
        reminderChanged: Boolean = false,
        reminderEnabled: Boolean = false,
        reminderHour: Int = 20,
        reminderMinute: Int = 0,
    ) {
        viewModelScope.launch {
            (updates["darkModePref"] as? String)?.let { prefsStore.updateTheme(it) }
            (updates["fontScalePref"] as? String)?.let { prefsStore.updateFontScale(it) }

            val res = firestoreRepo.updateSettings(updates)
            res.onSuccess {
                if (updates.containsKey("leaderboardOptIn")) {
                    val current = (profileState.value as? ProfileUiState.Ready)?.profile
                    if (current != null) {
                        firestoreRepo.syncLeaderboard(
                            current.copy(leaderboardOptIn = updates["leaderboardOptIn"] as? Boolean ?: current.leaderboardOptIn)
                        )
                    }
                }
                if (reminderChanged) {
                    if (reminderEnabled) {
                        ReminderScheduler.scheduleDailyReminder(context, reminderHour, reminderMinute)
                    } else {
                        ReminderScheduler.cancelDailyReminder(context)
                    }
                }
            }.onFailure {
                _statusBanner.value = it.localizedMessage
            }
        }
    }

    private fun unwrapFirestoreError(error: Throwable, tagName: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing $tagName", firestoreError ?: error)
    }
}
