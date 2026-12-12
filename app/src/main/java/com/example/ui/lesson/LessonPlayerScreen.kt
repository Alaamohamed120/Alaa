package com.example.ui.lesson

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.ExerciseItem
import com.example.data.model.ExerciseType
import com.example.data.model.LessonInfo
import com.example.data.model.VocabItem
import com.example.speech.SpeechRecognitionController
import com.example.speech.TtsController
import com.example.ui.components.TappableEnglishText
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalSemanticColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LessonPlayerScreen(
    lesson: LessonInfo,
    microModeEnabled: Boolean,
    preferredAccent: String,
    arabicHelpEnabled: Boolean,
    ttsController: TtsController,
    speechController: SpeechRecognitionController,
    onWordTapped: (VocabItem) -> Unit,
    onSaveVocab: (VocabItem, Boolean) -> Unit,
    onLogAttempt: (exerciseId: String, type: String, score: Int, recognized: String) -> Unit,
    onLessonFinished: (score: Int, xpEarned: Int, minutesStudied: Int, speakingScores: List<Int>) -> Unit,
    onExit: () -> Unit,
) {
    BackHandler {
        speechController.stopListening()
        speechController.reset()
        onExit()
    }

    val exercises = remember(lesson.id, microModeEnabled) {
        if (microModeEnabled && lesson.exercises.size > 4) lesson.exercises.take(4) else lesson.exercises
    }
    var index by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var totalChecked by remember { mutableIntStateOf(0) }
    val speakingScores = remember { mutableStateListOf<Int>() }
    var completed by remember { mutableStateOf(false) }

    var feedbackCorrect by remember { mutableStateOf<Boolean?>(null) }
    var feedbackNote by remember { mutableStateOf("") }

    // Per-exercise transient state
    var typedText by remember(index) { mutableStateOf("") }
    var selectedWords by remember(index) { mutableStateOf(listOf<String>()) }
    var selectedLeft by remember(index) { mutableStateOf<String?>(null) }
    var matchedPairs by remember(index) { mutableStateOf(setOf<String>()) }
    var speakingPassed by remember(index) { mutableStateOf(false) }

    val haptic = LocalHapticFeedback.current
    val semanticColors = LocalSemanticColors.current

    fun submitCheck(exercise: ExerciseItem, isCorrect: Boolean, customNote: String = "") {
        if (feedbackCorrect != null) return
        totalChecked++
        if (isCorrect) {
            correctCount++
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        } else {
            exercise.vocabRef?.let { onSaveVocab(it, true) }
        }
        onLogAttempt(exercise.id, exercise.type.name, if (isCorrect) 100 else 0, typedText)
        feedbackCorrect = isCorrect
        feedbackNote = customNote.ifBlank {
            if (isCorrect) exercise.grammarTipAr.ifBlank { "إجابة صحيحة! أحسنت." }
            else "الإجابة الصحيحة: ${exercise.correctAnswer}. ${exercise.grammarTipAr}"
        }
    }

    fun advance() {
        speechController.stopListening()
        speechController.reset()
        feedbackCorrect = null
        feedbackNote = ""
        if (index < exercises.lastIndex) {
            index++
        } else {
            val score = if (totalChecked == 0) 100 else ((correctCount.toFloat() / totalChecked.toFloat()) * 100).toInt()
            val mins = if (microModeEnabled) 5 else lesson.estimatedMinutes
            completed = true
            onLessonFinished(score, lesson.xpReward, mins, speakingScores.toList())
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (completed) {
            val finalScore = if (totalChecked == 0) 100 else ((correctCount.toFloat() / totalChecked.toFloat()) * 100).toInt()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("🎉", style = MaterialTheme.typography.displaySmall)
                Spacer(modifier = Modifier.height(12.dp))
                Text("عاش! أنهيت الدرس بنجاح", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Text(lesson.titleAr, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(20.dp))

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("+${lesson.xpReward}", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                            Text("نقطة XP", style = MaterialTheme.typography.labelLarge)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$finalScore%", style = MaterialTheme.typography.headlineMedium, color = semanticColors.success)
                            Text("الدقة", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onExit,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp).height(52.dp).testTag("lesson_done_button"),
                ) {
                    Text("العودة إلى المسار")
                }
            }
            return@Surface
        }

        val current = exercises[index]
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp)
                .widthIn(max = 600.dp),
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                IconButton(onClick = {
                    speechController.stopListening()
                    onExit()
                }) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق الدرس")
                }
                LinearProgressIndicator(
                    progress = { (index + 1).toFloat() / exercises.size.toFloat() },
                    modifier = Modifier.weight(1f).height(8.dp),
                )
                Text("${index + 1}/${exercises.size}", style = MaterialTheme.typography.labelLarge)
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (arabicHelpEnabled || current.type == ExerciseType.TRANSLATE_AR_EN) {
                    Text(
                        text = current.promptAr,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }

                when (current.type) {
                    ExerciseType.VOCAB_CARD -> {
                        val vocab = current.vocabRef
                        if (vocab != null) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                Text(
                                                    text = "${vocab.emoji} ${vocab.word}",
                                                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = InterFontFamily),
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                            Text(
                                                text = vocab.ipa,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = InterFontFamily),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Row {
                                            IconButton(onClick = { ttsController.speak(vocab.word, preferredAccent, 1.0f) }) {
                                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "نطق عادي")
                                            }
                                            IconButton(onClick = { ttsController.speak(vocab.word, preferredAccent, 0.65f) }) {
                                                Icon(Icons.Rounded.SlowMotionVideo, contentDescription = "نطق بطيء")
                                            }
                                        }
                                    }

                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = vocab.meaningAr,
                                            style = MaterialTheme.typography.titleLarge,
                                            modifier = Modifier.padding(14.dp),
                                        )
                                    }

                                    TappableEnglishText(
                                        text = vocab.exampleEn,
                                        onWordTapped = onWordTapped,
                                    )
                                    Text(
                                        text = vocab.exampleAr,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )

                                    if (vocab.soundTipAr.isNotBlank()) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(
                                                text = "👄 سر النطق: ${vocab.soundTipAr}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.padding(12.dp),
                                            )
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { onSaveVocab(vocab, false) },
                                        modifier = Modifier.fillMaxWidth().testTag("vocab_save_button"),
                                    ) {
                                        Icon(Icons.Rounded.BookmarkAdd, null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("احفظ في قائمة المراجعة (SM-2)")
                                    }
                                }
                            }
                        }
                        Button(
                            onClick = { advance() },
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("vocab_next_button"),
                        ) {
                            Text("فهمت الكلمة — التالي")
                        }
                    }

                    ExerciseType.LISTEN_CHOOSE,
                    ExerciseType.FILL_BLANK,
                    ExerciseType.TRANSLATE_EN_AR,
                    ExerciseType.TRANSLATE_AR_EN,
                    ExerciseType.COMPREHENSION -> {
                        if (current.passageEn.isNotBlank()) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TappableEnglishText(text = current.passageEn, onWordTapped = onWordTapped)
                                    if (arabicHelpEnabled && current.passageAr.isNotBlank()) {
                                        Text(current.passageAr, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }

                        if (current.audioText.isNotBlank()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = { ttsController.speak(current.audioText, preferredAccent, 1.0f) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("اسمع")
                                }
                                OutlinedButton(
                                    onClick = { ttsController.speak(current.audioText, preferredAccent, 0.68f) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Rounded.SlowMotionVideo, null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("ببطء")
                                }
                            }
                        }

                        if (current.promptEn.isNotBlank()) {
                            TappableEnglishText(
                                text = current.promptEn,
                                style = MaterialTheme.typography.titleLarge,
                                onWordTapped = onWordTapped,
                            )
                        }

                        current.options.forEach { option ->
                            OutlinedButton(
                                onClick = {
                                    submitCheck(current, option == current.correctAnswer)
                                },
                                enabled = feedbackCorrect == null,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Text(option, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 4.dp))
                            }
                        }
                    }

                    ExerciseType.LISTEN_TYPE -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { ttsController.speak(current.audioText, preferredAccent, 0.9f) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("اسمع الجملة")
                            }
                            OutlinedButton(
                                onClick = { ttsController.speak(current.audioText, preferredAccent, 0.65f) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.SlowMotionVideo, null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ببطء")
                            }
                        }
                        OutlinedTextField(
                            value = typedText,
                            onValueChange = { typedText = it },
                            label = { Text("اكتب ما سمعته بالإنجليزية") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("listen_type_input"),
                        )
                        Button(
                            onClick = {
                                val norm = typedText.trim().lowercase()
                                val match = norm == current.correctAnswer.lowercase() ||
                                    current.acceptedVariants.any { it.lowercase() == norm }
                                submitCheck(current, match)
                            },
                            enabled = typedText.isNotBlank() && feedbackCorrect == null,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                        ) {
                            Text("تحقق من الإجابة")
                        }
                    }

                    ExerciseType.ORDER_WORDS -> {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                FlowRow(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (selectedWords.isEmpty()) {
                                        Text("اضغط على الكلمات بالأسفل بالترتيب...", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    } else {
                                        selectedWords.forEachIndexed { wIdx, word ->
                                            AssistChip(
                                                onClick = {
                                                    if (feedbackCorrect == null) {
                                                        selectedWords = selectedWords.toMutableList().also { it.removeAt(wIdx) }
                                                    }
                                                },
                                                label = { Text(word, fontFamily = InterFontFamily) },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        val remaining = remember(current.wordBank, selectedWords) {
                            val pool = current.wordBank.toMutableList()
                            selectedWords.forEach { pool.remove(it) }
                            pool
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                remaining.forEach { word ->
                                    OutlinedButton(
                                        onClick = { selectedWords = selectedWords + word },
                                        enabled = feedbackCorrect == null,
                                    ) {
                                        Text(word, fontFamily = InterFontFamily)
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                val built = selectedWords.joinToString(" ").trim()
                                submitCheck(current, built.equals(current.correctAnswer, ignoreCase = true))
                            },
                            enabled = selectedWords.isNotEmpty() && feedbackCorrect == null,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                        ) {
                            Text("تحقق من الترتيب")
                        }
                    }

                    ExerciseType.MATCH_PAIRS -> {
                        val rightOptions = remember(current.pairs) { current.pairs.map { it.arabic }.shuffled() }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                current.pairs.forEach { pair ->
                                    val done = pair.english in matchedPairs
                                    val selected = selectedLeft == pair.english
                                    OutlinedButton(
                                        onClick = {
                                            selectedLeft = pair.english
                                            ttsController.speak(pair.english, preferredAccent, 0.95f)
                                        },
                                        enabled = !done,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = if (selected) "▶ ${pair.english}" else pair.english,
                                            fontFamily = InterFontFamily,
                                            color = if (done) semanticColors.success else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                rightOptions.forEach { arabic ->
                                    val matchedEng = current.pairs.firstOrNull { it.arabic == arabic }?.english
                                    val done = matchedEng != null && matchedEng in matchedPairs
                                    OutlinedButton(
                                        onClick = {
                                            val left = selectedLeft
                                            if (left != null) {
                                                val isMatch = current.pairs.any { it.english == left && it.arabic == arabic }
                                                if (isMatch) {
                                                    matchedPairs = matchedPairs + left
                                                    selectedLeft = null
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    if (matchedPairs.size == current.pairs.size) {
                                                        submitCheck(current, true)
                                                    }
                                                } else {
                                                    selectedLeft = null
                                                }
                                            }
                                        },
                                        enabled = !done,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(arabic)
                                    }
                                }
                            }
                        }
                    }

                    ExerciseType.SPEAK_SENTENCE -> {
                        SpeakingExerciseCard(
                            targetPhrase = current.promptEn.ifBlank { current.correctAnswer },
                            accent = preferredAccent,
                            ttsController = ttsController,
                            speechController = speechController,
                            onWordTapped = onWordTapped,
                            onEvaluated = { result ->
                                speakingScores.add(result.score)
                                onLogAttempt(current.id, current.type.name, result.score, result.recognizedText)
                                speakingPassed = result.passed
                                if (result.passed && feedbackCorrect == null) {
                                    totalChecked++
                                    correctCount++
                                    feedbackCorrect = true
                                    feedbackNote = "${result.feedbackAr} (${current.grammarTipAr})"
                                }
                            },
                        )
                        if (feedbackCorrect == null) {
                            OutlinedButton(
                                onClick = {
                                    totalChecked++
                                    feedbackCorrect = true
                                    feedbackNote = "تم التخطي مؤقتاً — يمكنك التدرب في معمل النطق لاحقاً."
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("لا أستطيع التحدث الآن — تخطي")
                            }
                        }
                    }

                    ExerciseType.MINI_DIALOGUE -> {
                        current.dialogueLines.forEach { line ->
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (line.userTurn) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                    else MaterialTheme.colorScheme.surfaceContainerLow
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = if (line.userTurn) "دورك (You)" else line.speaker,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        IconButton(onClick = { ttsController.speak(line.textEn, preferredAccent, 0.95f) }) {
                                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "استمع للسطر")
                                        }
                                    }
                                    TappableEnglishText(text = line.textEn, onWordTapped = onWordTapped)
                                    if (arabicHelpEnabled) {
                                        Text(line.meaningAr, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }

                        val finalUserLine = current.dialogueLines.lastOrNull { it.userTurn }?.textEn ?: current.correctAnswer
                        SpeakingExerciseCard(
                            targetPhrase = finalUserLine,
                            accent = preferredAccent,
                            ttsController = ttsController,
                            speechController = speechController,
                            onWordTapped = onWordTapped,
                            onEvaluated = { res ->
                                speakingScores.add(res.score)
                                if (res.passed && feedbackCorrect == null) {
                                    submitCheck(current, true)
                                }
                            },
                        )
                        if (feedbackCorrect == null) {
                            OutlinedButton(
                                onClick = { submitCheck(current, true) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("أتممت قراءة الحوار — متابعة")
                            }
                        }
                    }
                }
            }

            // Instant green/red Arabic feedback bar + Next button
            AnimatedVisibility(visible = feedbackCorrect != null) {
                val ok = feedbackCorrect == true
                Surface(
                    color = if (ok) semanticColors.successContainer else MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
                                contentDescription = null,
                                tint = if (ok) semanticColors.success else MaterialTheme.colorScheme.error,
                            )
                            Text(
                                text = feedbackNote,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (ok) semanticColors.onSuccessContainer else MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                        Button(
                            onClick = { advance() },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("lesson_continue_button"),
                        ) {
                            Text(if (index < exercises.lastIndex) "التالي" else "إنهاء الدرس")
                        }
                    }
                }
            }
        }
    }
}
