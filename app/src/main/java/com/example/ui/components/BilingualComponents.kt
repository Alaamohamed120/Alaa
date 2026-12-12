package com.example.ui.components

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.VocabItem
import com.example.data.seed.CurriculumRepository
import com.example.ui.theme.InterFontFamily

/**
 * Renders English text strictly LTR inside RTL layouts, letting learners tap any word
 * to inspect its Arabic meaning, IPA, sound tip, and save it to their SRS review queue.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TappableEnglishText(
    text: String,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    onWordTapped: (VocabItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = remember(text) { text.split(Regex("\\s+")).filter { it.isNotBlank() } }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        FlowRow(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            tokens.forEach { token ->
                val lookup = remember(token) { CurriculumRepository.lookupWord(token) }
                Text(
                    text = token,
                    style = style.copy(
                        fontFamily = InterFontFamily,
                        textDecoration = if (lookup != null) TextDecoration.Underline else TextDecoration.None,
                    ),
                    color = if (lookup != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    modifier = if (lookup != null) {
                        Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onWordTapped(lookup) }
                            .padding(horizontal = 2.dp, vertical = 2.dp)
                    } else {
                        Modifier.padding(vertical = 2.dp)
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordDetailBottomSheet(
    vocab: VocabItem,
    alreadySaved: Boolean,
    preferredAccent: String,
    onSpeak: (text: String, rate: Float) -> Unit,
    onSaveToReview: (VocabItem) -> Unit,
    onDismiss: () -> Unit,
) {
    var justSaved by remember(vocab.id, alreadySaved) { mutableStateOf(alreadySaved) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .padding(bottom = 28.dp),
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
                    if (vocab.ipa.isNotBlank()) {
                        Text(
                            text = vocab.ipa,
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = InterFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = { onSpeak(vocab.word, 1.0f) },
                        modifier = Modifier.testTag("dict_play_normal"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "تشغيل الصوت العادي")
                    }
                    IconButton(
                        onClick = { onSpeak(vocab.word, 0.68f) },
                        modifier = Modifier.testTag("dict_play_slow"),
                    ) {
                        Icon(Icons.Rounded.SlowMotionVideo, contentDescription = "تشغيل ببطء")
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "المعنى بالعربية",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = vocab.meaningAr,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            if (vocab.soundTipAr.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "💡 نصيحة نطق (${preferredAccent}): ${vocab.soundTipAr}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = vocab.exampleEn,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                }
                Text(
                    text = vocab.exampleAr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { onSpeak(vocab.exampleEn, 0.85f) },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("اسمع المثال")
                }
                Button(
                    onClick = {
                        justSaved = true
                        onSaveToReview(vocab)
                    },
                    enabled = !justSaved,
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("dict_save_review_button"),
                ) {
                    Icon(
                        imageVector = if (justSaved) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (justSaved) "محفوظة للمراجعة" else "أضف للمراجعة")
                }
            }
        }
    }
}
