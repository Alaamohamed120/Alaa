package com.example.ui.placement

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.CefrLevel
import com.example.data.seed.CurriculumRepository
import com.example.domain.PronunciationScorer
import com.example.speech.SpeechListenState
import com.example.speech.SpeechRecognitionController
import com.example.speech.TtsController
import com.example.ui.theme.InterFontFamily

@Composable
fun PlacementOnboardingScreen(
    displayName: String,
    ttsController: TtsController,
    speechController: SpeechRecognitionController,
    isSaving: Boolean,
    errorMessage: String?,
    onCompleteOnboarding: (assignedLevel: CefrLevel, dailyGoalMinutes: Int, accent: String) -> Unit,
) {
    var step by remember { mutableIntStateOf(0) } // 0 = goals, 1 = test, 2 = summary
    var dailyGoal by remember { mutableIntStateOf(10) }
    var preferredAccent by remember { mutableStateOf("US") }

    val questions = remember { CurriculumRepository.placementQuestions }
    var qIndex by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var highestPassed by remember { mutableStateOf(CefrLevel.A0) }
    var recommendedLevel by remember { mutableStateOf(CefrLevel.A0) }

    val context = LocalContext.current
    val speechState by speechController.state.collectAsStateWithLifecycle()
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) speechController.startListening(preferredAccent)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (step) {
                0 -> {
                    Text(
                        text = "أهلاً بك يا $displayName 👋",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "خلّينا نظبط خطتك اليومية بما يناسب جدول محاضراتك.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text("هدفك اليومي للدراسة", style = MaterialTheme.typography.titleMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(5 to "5 د (مضغوط)", 10 to "10 د", 15 to "15 د", 20 to "20 د").forEach { (mins, label) ->
                                    FilterChip(
                                        selected = dailyGoal == mins,
                                        onClick = { dailyGoal = mins },
                                        label = { Text(label) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text("اللكنة الصوتية المفضلة", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                FilterChip(
                                    selected = preferredAccent == "US",
                                    onClick = { preferredAccent = "US" },
                                    label = { Text("أمريكي (US)") },
                                )
                                FilterChip(
                                    selected = preferredAccent == "UK",
                                    onClick = { preferredAccent = "UK" },
                                    label = { Text("بريطاني (UK)") },
                                )
                            }
                        }
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "ما مستواك الحالي في الإنجليزية؟",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = "يمكنك البدء فوراً من الصفر (A0)، أو خوض اختبار تحديد مستوى سريع (٣ دقائق) لتخطي المستويات التي تعرفها.",
                                style = MaterialTheme.typography.bodyMedium,
                            )

                            Button(
                                onClick = {
                                    qIndex = 0
                                    correctCount = 0
                                    highestPassed = CefrLevel.A0
                                    speechController.reset()
                                    step = 1
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("start_placement_test_button"),
                            ) {
                                Icon(Icons.Rounded.Quiz, null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("ابدأ اختبار تحديد المستوى (8 أسئلة)")
                            }

                            OutlinedButton(
                                onClick = {
                                    recommendedLevel = CefrLevel.A0
                                    step = 2
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("start_from_zero_button"),
                            ) {
                                Icon(Icons.Rounded.RocketLaunch, null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("ابدأ من الصفر (المستوى A0)")
                            }
                        }
                    }
                }

                1 -> {
                    val q = questions[qIndex]
                    LinearProgressIndicator(
                        progress = { (qIndex + 1).toFloat() / questions.size.toFloat() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = "سؤال ${qIndex + 1} من ${questions.size} • مستوى ${q.targetLevel.code}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Text(q.promptAr, style = MaterialTheme.typography.titleMedium)

                            if (!q.audioText.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = { ttsController.speak(q.audioText, preferredAccent, 0.9f) },
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("استمع للصوت")
                                }
                            }

                            if (q.speakingTarget != null) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = q.promptEn,
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = InterFontFamily),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }

                                val isListening = speechState is SpeechListenState.Listening || speechState is SpeechListenState.Partial
                                Button(
                                    onClick = {
                                        if (isListening) {
                                            speechController.stopListening()
                                        } else {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) speechController.startListening(preferredAccent)
                                            else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic, null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(if (isListening) "إيقاف الاستماع" else "تحدث الآن لتقييم النطق")
                                }

                                when (val st = speechState) {
                                    is SpeechListenState.Partial -> Text("جارٍ السماع: ${st.text}")
                                    is SpeechListenState.Result -> {
                                        val res = PronunciationScorer.evaluate(q.speakingTarget, st.text)
                                        Text("نطقك (${res.score}%): ${res.feedbackAr}")
                                        Button(
                                            onClick = {
                                                if (res.passed) {
                                                    correctCount++
                                                    if (q.targetLevel.orderIndex > highestPassed.orderIndex) {
                                                        highestPassed = q.targetLevel
                                                    }
                                                }
                                                speechController.reset()
                                                recommendedLevel = CurriculumRepository.evaluatePlacementLevel(correctCount, highestPassed)
                                                step = 2
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text("عرض نتيجتي")
                                        }
                                    }
                                    is SpeechListenState.Error -> {
                                        Text(
                                            text = st.messageAr,
                                            color = MaterialTheme.colorScheme.error,
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                    }
                                    else -> {}
                                }

                                TextButton(
                                    onClick = {
                                        speechController.reset()
                                        recommendedLevel = CurriculumRepository.evaluatePlacementLevel(correctCount, highestPassed)
                                        step = 2
                                    },
                                    modifier = Modifier.align(Alignment.End),
                                ) {
                                    Text("تخطي اختبار المايك وعرض النتيجة")
                                }
                            } else {
                                if (q.promptEn.isNotBlank() && q.audioText == null) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = q.promptEn,
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = InterFontFamily),
                                        )
                                    }
                                }
                                q.options.forEach { option ->
                                    OutlinedButton(
                                        onClick = {
                                            if (option == q.correctOption) {
                                                correctCount++
                                                if (q.targetLevel.orderIndex > highestPassed.orderIndex) {
                                                    highestPassed = q.targetLevel
                                                }
                                            }
                                            if (qIndex < questions.lastIndex) {
                                                qIndex++
                                            } else {
                                                recommendedLevel = CurriculumRepository.evaluatePlacementLevel(correctCount, highestPassed)
                                                step = 2
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(option, style = MaterialTheme.typography.bodyLarge)
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text("مستواك الموصى به جاهز! 🎯", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                text = "${recommendedLevel.code} — ${recommendedLevel.titleAr}",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = recommendedLevel.descriptionAr,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                text = "الهدف اليومي: $dailyGoal دقائق • اللكنة: $preferredAccent",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Text(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }

                    Button(
                        onClick = { onCompleteOnboarding(recommendedLevel, dailyGoal, preferredAccent) },
                        enabled = !isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("confirm_placement_button"),
                    ) {
                        Text(if (isSaving) "جارٍ حفظ خطتك..." else "ابدأ رحلة التعلّم الآن")
                    }
                }
            }
        }
    }
}
