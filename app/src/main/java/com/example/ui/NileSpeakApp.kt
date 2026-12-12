package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.firebase.FirestoreRepository
import com.example.data.local.NileSpeakDatabase
import com.example.data.local.UserPreferencesStore
import com.example.data.model.CefrLevel
import com.example.data.model.LessonInfo
import com.example.data.model.VocabItem
import com.example.speech.SpeechRecognitionController
import com.example.speech.TtsController
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.WordDetailBottomSheet
import com.example.ui.home.HomePathScreen
import com.example.ui.lesson.LessonPlayerScreen
import com.example.ui.placement.PlacementOnboardingScreen
import com.example.ui.progress.ProgressAndSettingsScreen
import com.example.ui.review.ReviewAndPronunciationScreen
import com.example.ui.tutor.AiTutorScreen
import com.example.ui.tutor.AiTutorViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun NileSpeakApp(
    prefsStore: UserPreferencesStore,
    auth: FirebaseAuth = Firebase.auth,
) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedShell(
                currentUserId = user.uid,
                displayNameHint = user.displayName.orEmpty(),
                prefsStore = prefsStore,
            )
        }
    }
}

@Composable
private fun AuthenticatedShell(
    currentUserId: String,
    displayNameHint: String,
    prefsStore: UserPreferencesStore,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val ttsController = remember(context) { TtsController(context) }
    val speechController = remember(context) { SpeechRecognitionController(context) }
    DisposableEffect(Unit) {
        onDispose {
            ttsController.shutdown()
            speechController.stopListening()
        }
    }

    val mainVm: NileSpeakViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                NileSpeakViewModel(
                    firestoreRepo = FirestoreRepository(db),
                    localDb = NileSpeakDatabase.getInstance(app),
                    prefsStore = prefsStore,
                    currentUserId = currentUserId,
                    displayNameHint = displayNameHint,
                )
            }
        },
    )

    val tutorVm: AiTutorViewModel = viewModel(
        key = "tutor_$currentUserId",
        factory = viewModelFactory {
            initializer { AiTutorViewModel() }
        },
    )

    val profileState by mainVm.profileState.collectAsStateWithLifecycle()
    val selectedLevel by mainVm.selectedLevel.collectAsStateWithLifecycle()
    val progressMap by mainVm.lessonProgressMap.collectAsStateWithLifecycle()
    val downloadedUnitIds by mainVm.downloadedUnitIds.collectAsStateWithLifecycle()
    val reviewItems by mainVm.reviewItems.collectAsStateWithLifecycle()
    val dueReviewItems by mainVm.dueReviewItems.collectAsStateWithLifecycle()
    val streakLogs by mainVm.streakLogs.collectAsStateWithLifecycle()
    val leaderboard by mainVm.leaderboard.collectAsStateWithLifecycle()
    val statusBanner by mainVm.statusBanner.collectAsStateWithLifecycle()
    val isSavingOnboarding by mainVm.isSavingOnboarding.collectAsStateWithLifecycle()

    var activeLesson by remember { mutableStateOf<LessonInfo?>(null) }
    var tappedWord by remember { mutableStateOf<VocabItem?>(null) }
    var forcePlacement by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            mainVm.clearBanner()
        }
    }

    when (val state = profileState) {
        is ProfileUiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator()
                    Text("جارٍ تجهيز مسارك التعليمي...")
                }
            }
        }
        is ProfileUiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(state.message)
                    Button(onClick = { mainVm.retryProfileInit() }) {
                        Text("إعادة المحاولة")
                    }
                }
            }
        }
        is ProfileUiState.Ready -> {
            val profile = state.profile
            if (!profile.placementCompleted || forcePlacement) {
                PlacementOnboardingScreen(
                    displayName = profile.displayName,
                    ttsController = ttsController,
                    speechController = speechController,
                    isSaving = isSavingOnboarding,
                    errorMessage = statusBanner,
                    onCompleteOnboarding = { assignedLevel, dailyGoal, accent ->
                        forcePlacement = false
                        mainVm.completePlacement(assignedLevel, dailyGoal, accent)
                    },
                )
            } else if (activeLesson != null) {
                val lesson = activeLesson!!
                LessonPlayerScreen(
                    lesson = lesson,
                    microModeEnabled = profile.microModeEnabled,
                    preferredAccent = profile.preferredAccent,
                    arabicHelpEnabled = profile.arabicHelpEnabled,
                    ttsController = ttsController,
                    speechController = speechController,
                    onWordTapped = { tappedWord = it },
                    onSaveVocab = { vocab, wrong -> mainVm.saveVocabToReview(vocab, wrong) },
                    onLogAttempt = { exId, type, score, rec -> mainVm.logAttempt(lesson.id, exId, type, score, rec) },
                    onLessonFinished = { score, xp, mins, speakScores ->
                        mainVm.completeLesson(lesson.id, lesson.unitId, lesson.levelId, score, xp, mins, speakScores)
                    },
                    onExit = { activeLesson = null },
                )
            } else {
                val isWide = LocalConfiguration.current.screenWidthDp >= 720
                val todayKey = remember { FirestoreRepository(context).todayDateKey() }
                val todayMinutes = remember(streakLogs, todayKey) {
                    streakLogs.firstOrNull { it.dateKey == todayKey }?.minutesStudied?.toInt() ?: 0
                }

                val navItems = listOf(
                    Triple(0, "المسار", Icons.Rounded.Map),
                    Triple(1, "المراجعة", Icons.Rounded.Style),
                    Triple(2, "المعلم الذكي", Icons.Rounded.AutoAwesome),
                    Triple(3, "التقدم", Icons.Rounded.AutoGraph),
                )

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (!isWide) {
                            NavigationBar {
                                navItems.forEach { (idx, label, icon) ->
                                    NavigationBarItem(
                                        selected = selectedTab == idx,
                                        onClick = { selectedTab = idx },
                                        icon = { Icon(icon, contentDescription = label) },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("nav_tab_$idx"),
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        if (isWide) {
                            NavigationRail {
                                navItems.forEach { (idx, label, icon) ->
                                    NavigationRailItem(
                                        selected = selectedTab == idx,
                                        onClick = { selectedTab = idx },
                                        icon = { Icon(icon, contentDescription = label) },
                                        label = { Text(label) },
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier.weight(1f).fillMaxSize(),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            when (selectedTab) {
                                0 -> HomePathScreen(
                                    profile = profile,
                                    selectedLevel = selectedLevel,
                                    progressMap = progressMap,
                                    downloadedUnitIds = downloadedUnitIds,
                                    dueReviewCount = dueReviewItems.size,
                                    todayMinutes = todayMinutes,
                                    onSelectLevel = mainVm::selectLevel,
                                    onStartLesson = { activeLesson = it },
                                    onToggleUnitOffline = mainVm::toggleUnitOffline,
                                    onToggleMicroMode = mainVm::toggleMicroMode,
                                    onOpenReviewTab = { selectedTab = 1 },
                                )
                                1 -> ReviewAndPronunciationScreen(
                                    allReviews = reviewItems,
                                    dueReviews = dueReviewItems,
                                    preferredAccent = profile.preferredAccent,
                                    ttsController = ttsController,
                                    speechController = speechController,
                                    onSubmitReviewQuality = mainVm::submitReviewQuality,
                                    onSaveVocab = { mainVm.saveVocabToReview(it, false) },
                                    onWordTapped = { tappedWord = it },
                                )
                                2 -> AiTutorScreen(
                                    tutorViewModel = tutorVm,
                                    currentLevel = CefrLevel.fromCode(profile.currentLevel),
                                    preferredAccent = profile.preferredAccent,
                                    ttsController = ttsController,
                                    speechController = speechController,
                                    onSelectLevel = { lvl ->
                                        mainVm.updateUserSettings(context, mapOf("currentLevel" to lvl.code))
                                    },
                                    onWordTapped = { tappedWord = it },
                                )
                                else -> ProgressAndSettingsScreen(
                                    profile = profile,
                                    progressMap = progressMap,
                                    reviewItems = reviewItems,
                                    leaderboard = leaderboard,
                                    onUpdateSettings = { updates, remChanged, remEnabled, hr, min ->
                                        mainVm.updateUserSettings(context, updates, remChanged, remEnabled, hr, min)
                                    },
                                    onRetakePlacement = { forcePlacement = true },
                                    onSignOut = { signOutUser(credentialManager, scope) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    tappedWord?.let { word ->
        val alreadySaved = reviewItems.any { it.vocabId == word.id }
        WordDetailBottomSheet(
            vocab = word,
            alreadySaved = alreadySaved,
            preferredAccent = (profileState as? ProfileUiState.Ready)?.profile?.preferredAccent ?: "US",
            onSpeak = { txt, rate ->
                val accent = (profileState as? ProfileUiState.Ready)?.profile?.preferredAccent ?: "US"
                ttsController.speak(txt, accent, rate)
            },
            onSaveToReview = { mainVm.saveVocabToReview(it, false) },
            onDismiss = { tappedWord = null },
        )
    }
}
