package com.example.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CefrLevel
import com.example.data.model.LessonInfo
import com.example.data.model.UnitInfo
import com.example.data.model.UserProfile
import com.example.data.model.UserProgress
import com.example.data.seed.CurriculumRepository
import com.example.ui.theme.LocalSemanticColors

@Composable
fun HomePathScreen(
    profile: UserProfile,
    selectedLevel: CefrLevel,
    progressMap: Map<String, UserProgress>,
    downloadedUnitIds: Set<String>,
    dueReviewCount: Int,
    todayMinutes: Int,
    onSelectLevel: (CefrLevel) -> Unit,
    onStartLesson: (LessonInfo) -> Unit,
    onToggleUnitOffline: (UnitInfo) -> Unit,
    onToggleMicroMode: (Boolean) -> Unit,
    onOpenReviewTab: () -> Unit,
) {
    val units = remember(selectedLevel, profile.microModeEnabled) {
        CurriculumRepository.unitsForLevel(selectedLevel)
    }
    val semanticColors = LocalSemanticColors.current
    val nextLesson = remember(units, progressMap) {
        units.flatMap { it.lessons }.firstOrNull { progressMap[it.id]?.completed != true }
            ?: units.firstOrNull()?.lessons?.firstOrNull()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Streak, XP & Daily Goal Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                )
                            )
                        )
                        .padding(18.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "أهلاً ${profile.displayName.substringBefore(" ")} 👋",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "مستواك الحالي: ${profile.currentLevel} • ${CefrLevel.fromCode(profile.currentLevel).arabicRatioHint}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StatPill(
                                    icon = { Icon(Icons.Rounded.LocalFireDepartment, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp)) },
                                    label = "${profile.streakDays} يوم",
                                )
                                StatPill(
                                    icon = { Icon(Icons.Rounded.Bolt, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) },
                                    label = "${profile.totalXp} XP",
                                )
                            }
                        }

                        val goalMins = profile.dailyGoalMinutes.toInt().coerceAtLeast(5)
                        val progressRatio = (todayMinutes.toFloat() / goalMins.toFloat()).coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("هدف اليوم: $todayMinutes / $goalMins دقيقة", style = MaterialTheme.typography.labelLarge)
                                Text("${(progressRatio * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                            LinearProgressIndicator(
                                progress = { progressRatio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                            )
                        }

                        // Study-Friendly 5-Minute Micro Mode toggle
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "وضع المحاضرات السريع (5 دقائق)",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                    Text(
                                        text = "تركيز سريع بين المحاضرات بدون إطالة",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = profile.microModeEnabled,
                                    onCheckedChange = onToggleMicroMode,
                                    modifier = Modifier.testTag("micro_mode_switch"),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Due SRS Review Alert Banner
        if (dueReviewCount > 0) {
            item {
                Card(
                    onClick = onOpenReviewTab,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.testTag("due_review_banner"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                            Column {
                                Text(
                                    text = "لديك $dueReviewCount كلمة جاهزة للمراجعة اليوم",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                Text(
                                    text = "اضغط لتثبيتها في ذاكرتك طويلة المدى (SM-2)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                                )
                            }
                        }
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "ابدأ المراجعة", tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
            }
        }

        // 3. Continue Next Lesson CTA
        if (nextLesson != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "درسك التالي • ${if (profile.microModeEnabled) "5 د (مضغوط)" else "${nextLesson.estimatedMinutes} د"}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                            )
                            Text(
                                text = nextLesson.titleAr,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Text(
                                text = nextLesson.titleEn,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = { onStartLesson(nextLesson) },
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary,
                            ),
                            modifier = Modifier.testTag("continue_next_lesson_button"),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ابدأ")
                        }
                    }
                }
            }
        }

        // 4. CEFR Level Selector (A0 -> B2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("مسار المستويات (A0 → B2)", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CefrLevel.entries) { level ->
                        FilterChip(
                            selected = selectedLevel == level,
                            onClick = { onSelectLevel(level) },
                            label = {
                                Text("${level.code} • ${level.titleEn.substringBefore(" ")}")
                            },
                            leadingIcon = if (level == CefrLevel.B2) {
                                { Icon(Icons.Rounded.School, null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            modifier = Modifier.testTag("level_chip_${level.code}"),
                        )
                    }
                }
                Text(
                    text = "${selectedLevel.titleAr}: ${selectedLevel.descriptionAr}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 5. Units & Stepped Lesson Path Nodes
        itemsIndexed(units, key = { _, u -> u.id }) { _, unit ->
            val isDownloaded = unit.id in downloadedUnitIds
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(22.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (!unit.trackName.isNullOrBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        text = "🎓 ${unit.trackName}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                            Text(
                                text = unit.titleAr,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${unit.titleEn} • ${unit.topicTag}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = { onToggleUnitOffline(unit) },
                            modifier = Modifier.testTag("download_unit_${unit.id}"),
                        ) {
                            Icon(
                                imageVector = if (isDownloaded) Icons.Rounded.CloudDone else Icons.Rounded.CloudDownload,
                                contentDescription = if (isDownloaded) "محمّلة للعمل بدون نت" else "تنزيل للعمل بدون نت",
                                tint = if (isDownloaded) semanticColors.success else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // Path nodes inside the unit
                    unit.lessons.forEachIndexed { idx, lesson ->
                        val prog = progressMap[lesson.id]
                        val completed = prog?.completed == true
                        val isNext = lesson.id == nextLesson?.id
                        val nodeColor by animateColorAsState(
                            targetValue = when {
                                completed -> semanticColors.success
                                isNext -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            label = "nodeColor",
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isNext) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    else MaterialTheme.colorScheme.surface
                                )
                                .border(
                                    width = if (isNext) 1.5.dp else 1.dp,
                                    color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(16.dp),
                                )
                                .clickable { onStartLesson(lesson) }
                                .padding(12.dp)
                                .testTag("lesson_node_${lesson.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(nodeColor),
                                contentAlignment = Alignment.Center,
                            ) {
                                when {
                                    completed -> Icon(Icons.Rounded.Check, contentDescription = "مكتمل", tint = MaterialTheme.colorScheme.onPrimary)
                                    lesson.unitReview -> Icon(
                                        Icons.Rounded.EmojiEvents,
                                        contentDescription = "اختبار الوحدة",
                                        tint = if (isNext) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.secondary,
                                    )
                                    else -> Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isNext) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = lesson.titleAr,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = lesson.subtitleAr,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "⏱ ${if (profile.microModeEnabled) 5 else lesson.estimatedMinutes} د",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = "+${lesson.xpReward} XP",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                    if (prog != null && prog.bestScore > 0) {
                                        Text(
                                            text = "أفضل درجة: ${prog.bestScore}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = semanticColors.success,
                                        )
                                    }
                                }
                            }

                            Icon(
                                imageVector = if (isNext) Icons.Rounded.AutoAwesome else Icons.Rounded.PlayArrow,
                                contentDescription = "فتح الدرس",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPill(icon: @Composable () -> Unit, label: String) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            icon()
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}
