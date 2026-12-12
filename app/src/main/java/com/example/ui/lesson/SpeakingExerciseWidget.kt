package com.example.ui.lesson

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.VocabItem
import com.example.domain.PronunciationResult
import com.example.domain.PronunciationScorer
import com.example.domain.WordMatchStatus
import com.example.speech.SpeechListenState
import com.example.speech.SpeechRecognitionController
import com.example.speech.TtsController
import com.example.ui.components.TappableEnglishText
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalSemanticColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpeakingExerciseCard(
    targetPhrase: String,
    accent: String,
    ttsController: TtsController,
    speechController: SpeechRecognitionController,
    onWordTapped: (VocabItem) -> Unit,
    onEvaluated: (PronunciationResult) -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val semanticColors = LocalSemanticColors.current
    val listenState by speechController.state.collectAsStateWithLifecycle()
    val rms by speechController.rmsDb.collectAsStateWithLifecycle()
    var lastResult by remember(targetPhrase) { mutableStateOf<PronunciationResult?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            speechController.startListening(accent)
        }
    }

    val isListening = listenState is SpeechListenState.Listening || listenState is SpeechListenState.Partial
    val pulseScale by animateFloatAsState(
        targetValue = if (isListening) (1.0f + (rms / 40f)).coerceIn(1.0f, 1.18f) else 1.0f,
        label = "micPulse",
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
            TappableEnglishText(
                text = targetPhrase,
                style = MaterialTheme.typography.headlineSmall,
                onWordTapped = onWordTapped,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { ttsController.speak(targetPhrase, accent, 1.0f) },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("استمع (عادي)")
                }
                OutlinedButton(
                    onClick = { ttsController.speak(targetPhrase, accent, 0.68f) },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.SlowMotionVideo, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("استمع (بطيء)")
                }
            }

            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (isListening) {
                        speechController.stopListening()
                    } else {
                        lastResult = null
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            speechController.startListening(accent)
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .scale(pulseScale)
                    .testTag("speak_mic_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                ),
            ) {
                Icon(if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isListening) "أستمع الآن... اضغط للإيقاف" else "اضغط وتحدث بالإنجليزية")
            }

            when (val st = listenState) {
                is SpeechListenState.Partial -> {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "... ${st.text}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = InterFontFamily),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                is SpeechListenState.Result -> {
                    val evaluated = remember(st.text, targetPhrase) {
                        PronunciationScorer.evaluate(targetPhrase, st.text)
                    }
                    if (lastResult?.recognizedText != evaluated.recognizedText) {
                        lastResult = evaluated
                        onEvaluated(evaluated)
                    }
                }
                is SpeechListenState.Error -> {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = st.messageAr,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
                else -> {}
            }

            lastResult?.let { res ->
                Surface(
                    color = if (res.passed) semanticColors.successContainer else MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "دقة النطق: ${res.score}%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(res.feedbackAr, style = MaterialTheme.typography.bodyMedium)

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                res.wordFeedback.forEach { wf ->
                                    val chipColor = when (wf.status) {
                                        WordMatchStatus.MATCHED -> semanticColors.success.copy(alpha = 0.2f)
                                        WordMatchStatus.CLOSE -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)
                                        WordMatchStatus.MISSED -> MaterialTheme.colorScheme.error.copy(alpha = 0.22f)
                                    }
                                    Surface(color = chipColor, shape = RoundedCornerShape(8.dp)) {
                                        Text(
                                            text = wf.targetWord,
                                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = InterFontFamily),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
