package com.example.ui.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.ReviewItem
import com.example.data.model.VocabItem
import com.example.data.seed.CurriculumRepository
import com.example.speech.SpeechRecognitionController
import com.example.speech.TtsController
import com.example.ui.lesson.SpeakingExerciseCard
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalSemanticColors

@OptIn(ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ReviewAndPronunciationScreen(
    allReviews: List<ReviewItem>,
    dueReviews: List<ReviewItem>,
    preferredAccent: String,
    ttsController: TtsController,
    speechController: SpeechRecognitionController,
    onSubmitReviewQuality: (ReviewItem, Int) -> Unit,
    onSaveVocab: (VocabItem) -> Unit,
    onWordTapped: (VocabItem) -> Unit,
) {
    var selectedSubTab by remember { mutableIntStateOf(0) }
    var revealedCard by remember { mutableStateOf(false) }
    var dictQuery by remember { mutableStateOf("") }
    var activeDrillId by remember { mutableStateOf(CurriculumRepository.pronunciationDrills.first().id) }

    val semanticColors = LocalSemanticColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp),
    ) {
        PrimaryTabRow(selectedTabIndex = selectedSubTab) {
            Tab(
                selected = selectedSubTab == 0,
                onClick = { selectedSubTab = 0 },
                text = { Text("المراجعة (${dueReviews.size})") },
            )
            Tab(
                selected = selectedSubTab == 1,
                onClick = { selectedSubTab = 1 },
                text = { Text("معمل النطق") },
            )
            Tab(
                selected = selectedSubTab == 2,
                onClick = { selectedSubTab = 2 },
                text = { Text("قاموسي") },
            )
        }

        when (selectedSubTab) {
            0 -> {
                val activeCard = dueReviews.firstOrNull()
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (activeCard == null) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = semanticColors.success,
                                        modifier = Modifier.size(48.dp),
                                    )
                                    Text("أنهيت كل مراجعات اليوم! 🎯", style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        text = "لديك ${allReviews.size} كلمة محفوظة في نظام التكرار المتباعد SM-2. يمكنك تصفح القاموس أو التدرب في معمل النطق.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    } else {
                        item {
                            Text(
                                text = "متبقي للمراجعة الآن: ${dueReviews.size} كلمة",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(22.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                Text(
                                                    text = activeCard.word,
                                                    style = MaterialTheme.typography.displaySmall.copy(fontFamily = InterFontFamily),
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                            if (activeCard.ipa.isNotBlank()) {
                                                Text(
                                                    text = activeCard.ipa,
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = InterFontFamily),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        Row {
                                            IconButton(onClick = { ttsController.speak(activeCard.word, preferredAccent, 1.0f) }) {
                                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "تشغيل")
                                            }
                                            IconButton(onClick = { ttsController.speak(activeCard.word, preferredAccent, 0.65f) }) {
                                                Icon(Icons.Rounded.SlowMotionVideo, contentDescription = "ببطء")
                                            }
                                        }
                                    }

                                    if (!revealedCard) {
                                        Button(
                                            onClick = { revealedCard = true },
                                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("srs_reveal_button"),
                                        ) {
                                            Text("إظهار المعنى والمثال")
                                        }
                                    } else {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(
                                                text = activeCard.meaningAr,
                                                style = MaterialTheme.typography.headlineSmall,
                                                modifier = Modifier.padding(14.dp),
                                            )
                                        }
                                        if (activeCard.exampleEn.isNotBlank()) {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                Text(
                                                    text = activeCard.exampleEn,
                                                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = InterFontFamily),
                                                )
                                            }
                                            Text(activeCard.exampleAr, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (activeCard.soundTipAr.isNotBlank()) {
                                            Text("💡 ${activeCard.soundTipAr}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                                        }

                                        Text("كيف تذكرت الكلمة؟", style = MaterialTheme.typography.labelLarge)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            listOf(
                                                1 to "أعدها",
                                                3 to "صعبة",
                                                4 to "جيدة",
                                                5 to "سهلة",
                                            ).forEach { (q, label) ->
                                                OutlinedButton(
                                                    onClick = {
                                                        revealedCard = false
                                                        onSubmitReviewQuality(activeCard, q)
                                                    },
                                                    modifier = Modifier.weight(1f).testTag("srs_rate_$q"),
                                                ) {
                                                    Text(label, style = MaterialTheme.typography.labelMedium)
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

            1 -> {
                val drills = remember { CurriculumRepository.pronunciationDrills }
                val activeDrill = drills.firstOrNull { it.id == activeDrillId } ?: drills.first()
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item {
                        Text(
                            text = "أصوات تحتاج تركيزاً خاصاً للمتحدث بالعربية",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            drills.forEach { drill ->
                                AssistChip(
                                    onClick = { activeDrillId = drill.id },
                                    label = { Text(drill.ipaSymbol) },
                                    leadingIcon = { Icon(Icons.Rounded.GraphicEq, null, modifier = Modifier.size(16.dp)) },
                                )
                            }
                        }
                    }

                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(activeDrill.soundTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(activeDrill.contrastHintAr, style = MaterialTheme.typography.bodyMedium)
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "👄 وضع الفم واللسان: ${activeDrill.mouthTipAr}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }

                                Text("اضغط على أي كلمة لسماعها بوضوح:", style = MaterialTheme.typography.labelLarge)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    activeDrill.practiceWords.forEach { (eng, ar) ->
                                        OutlinedButton(onClick = { ttsController.speak(eng, preferredAccent, 0.78f) }) {
                                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("$eng ($ar)")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text("تدريب الظل (اسمع ثم ردد الجملة):", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        SpeakingExerciseCard(
                            targetPhrase = activeDrill.practiceSentence,
                            accent = preferredAccent,
                            ttsController = ttsController,
                            speechController = speechController,
                            onWordTapped = onWordTapped,
                            onEvaluated = {},
                        )
                    }
                }
            }

            else -> {
                val savedIds = remember(allReviews) { allReviews.map { it.vocabId }.toSet() }
                val filteredVocab = remember(dictQuery, allReviews) {
                    val q = dictQuery.trim().lowercase()
                    val all = CurriculumRepository.allVocab
                    if (q.isBlank()) all
                    else all.filter {
                        it.word.lowercase().contains(q) || it.meaningAr.contains(q)
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item {
                        OutlinedTextField(
                            value = dictQuery,
                            onValueChange = { dictQuery = it },
                            placeholder = { Text("ابحث بالإنجليزية أو العربية...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("dictionary_search_input"),
                        )
                    }

                    items(filteredVocab, key = { it.id }) { item ->
                        val isSaved = item.id in savedIds
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = RoundedCornerShape(16.dp),
                            onClick = { onWordTapped(item) },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = "${item.emoji} ${item.word}  ${item.ipa}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = InterFontFamily),
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    Text(item.meaningAr, style = MaterialTheme.typography.bodyLarge)
                                }
                                Row {
                                    IconButton(onClick = { ttsController.speak(item.word, preferredAccent, 0.95f) }) {
                                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "نطق الكلمة")
                                    }
                                    IconButton(
                                        onClick = { if (!isSaved) onSaveVocab(item) },
                                        enabled = !isSaved,
                                    ) {
                                        Icon(
                                            imageVector = if (isSaved) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd,
                                            contentDescription = "حفظ للمراجعة",
                                            tint = if (isSaved) semanticColors.success else MaterialTheme.colorScheme.onSurfaceVariant,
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
