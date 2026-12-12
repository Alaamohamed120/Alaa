package com.example.ui.tutor

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.CefrLevel
import com.example.data.model.VocabItem
import com.example.speech.SpeechListenState
import com.example.speech.SpeechRecognitionController
import com.example.speech.TtsController
import com.example.ui.components.TappableEnglishText

@Composable
fun AiTutorScreen(
    tutorViewModel: AiTutorViewModel,
    currentLevel: CefrLevel,
    preferredAccent: String,
    ttsController: TtsController,
    speechController: SpeechRecognitionController,
    onSelectLevel: (CefrLevel) -> Unit,
    onWordTapped: (VocabItem) -> Unit,
) {
    val messages by tutorViewModel.messages.collectAsStateWithLifecycle()
    val streamState by tutorViewModel.streamState.collectAsStateWithLifecycle()
    val activeScenario by tutorViewModel.scenarioTitle.collectAsStateWithLifecycle()
    val speechState by speechController.state.collectAsStateWithLifecycle()

    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val context = LocalContext.current

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) speechController.startListening(preferredAccent)
    }

    LaunchedEffect(speechState) {
        if (speechState is SpeechListenState.Result) {
            val spoken = (speechState as SpeechListenState.Result).text
            speechController.reset()
            tutorViewModel.sendMessage(spoken, currentLevel)
        }
    }

    LaunchedEffect(messages.size, streamState) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val scenarios = remember {
        listOf(
            Triple("الجامعة والدراسة", "University Campus", "Hi! What faculty do you study in, and what is your favorite subject?"),
            Triple("كافيه الجامعة", "Ordering at a Café", "Welcome to the campus café! What can I get for you today?"),
            Triple("تدريب ومقابلة", "Internship Interview", "Hello! Tell me a little about yourself and why you want this internship."),
            Triple("مكالمة هاتفية", "Phone Call", "Hello, Nile Tech speaking. How can I help you today?"),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp),
    ) {
        // Tutor Header + Level & Scenario selectors
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_tutor_avatar),
                        contentDescription = "صورة معلم المحادثة الذكي",
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("شريك المحادثة الذكي • NileSpeak", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "مستوى الحوار: ${currentLevel.code} • يصحح أخطاءك بلطف",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CefrLevel.entries) { level ->
                        FilterChip(
                            selected = level == currentLevel,
                            onClick = { onSelectLevel(level) },
                            label = { Text(level.code) },
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(scenarios) { (labelAr, scenarioKey, opener) ->
                        AssistChip(
                            onClick = { tutorViewModel.startScenario(scenarioKey, opener) },
                            label = { Text(labelAr) },
                            border = if (activeScenario == scenarioKey) {
                                androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                            } else null,
                        )
                    }
                }
            }
        }

        // Chat Feed
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start,
                ) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (msg.fromUser) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.widthIn(max = 320.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (msg.fromUser) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(msg.text, style = MaterialTheme.typography.bodyLarge)
                                }
                            } else {
                                TappableEnglishText(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyLarge,
                                    onWordTapped = onWordTapped,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    IconButton(
                                        onClick = { ttsController.speak(msg.text, preferredAccent, 0.95f) },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "استمع للرد", modifier = Modifier.size(18.dp))
                                    }
                                    TextButton(
                                        onClick = { tutorViewModel.requestArabicExplanation(msg.id, currentLevel) },
                                        enabled = !msg.isExplaining,
                                    ) {
                                        Icon(Icons.Rounded.Translate, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (msg.isExplaining) "جارٍ الشرح..." else "اشرح بالعربي")
                                    }
                                }
                                if (!msg.arabicExplanation.isNullOrBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Text(
                                            text = msg.arabicExplanation,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.padding(10.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            when (val st = streamState) {
                is TutorStreamState.Loading -> {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("المعلم يفكر...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                is TutorStreamState.Streaming -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = RoundedCornerShape(18.dp),
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(st.partialText, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }
                is TutorStreamState.Error -> {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = st.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
                else -> {}
            }
        }

        // Input Row (Voice + Text)
        val isListening = speechState is SpeechListenState.Listening || speechState is SpeechListenState.Partial
        Surface(
            tonalElevation = 3.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(
                    onClick = {
                        if (isListening) {
                            speechController.stopListening()
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) speechController.startListening(preferredAccent)
                            else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier.testTag("tutor_mic_button"),
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = "تحدث بالإنجليزية",
                        tint = if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    )
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("اكتب بالإنجليزية أو اسأل بالعربي...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("tutor_text_input"),
                )

                IconButton(
                    onClick = {
                        val toSend = inputText
                        inputText = ""
                        tutorViewModel.sendMessage(toSend, currentLevel)
                    },
                    enabled = inputText.isNotBlank() && streamState !is TutorStreamState.Loading,
                    modifier = Modifier.testTag("tutor_send_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "إرسال")
                }
            }
        }
    }
}
