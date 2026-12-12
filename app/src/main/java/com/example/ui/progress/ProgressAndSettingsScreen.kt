package com.example.ui.progress

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.BadgeInfo
import com.example.data.model.LeaderboardEntry
import com.example.data.model.ReviewItem
import com.example.data.model.UserProfile
import com.example.data.model.UserProgress
import com.example.ui.theme.LocalSemanticColors

@OptIn(ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ProgressAndSettingsScreen(
    profile: UserProfile,
    progressMap: Map<String, UserProgress>,
    reviewItems: List<ReviewItem>,
    leaderboard: List<LeaderboardEntry>,
    onUpdateSettings: (
        updates: Map<String, Any>,
        reminderChanged: Boolean,
        reminderEnabled: Boolean,
        reminderHour: Int,
        reminderMinute: Int,
    ) -> Unit,
    onRetakePlacement: () -> Unit,
    onSignOut: () -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    val semanticColors = LocalSemanticColors.current

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onUpdateSettings(
                mapOf("reminderEnabled" to true),
                true,
                true,
                profile.reminderHour.toInt(),
                profile.reminderMinute.toInt(),
            )
        }
    }

    val completedCount = remember(progressMap) { progressMap.values.count { it.completed } }
    val weakItems = remember(reviewItems) {
        reviewItems.filter { it.wrongCount > 0L }.sortedByDescending { it.wrongCount }.take(5)
    }
    val badges = remember(profile, completedCount, reviewItems) {
        listOf(
            BadgeInfo("b_first", "أول خطوة", "أكمل أول درس", "🌱", completedCount >= 1),
            BadgeInfo("b_streak", "التزام جامعي", "سلسلة 3 أيام", "🔥", profile.streakDays >= 3),
            BadgeInfo("b_speak", "نطق واثق", "دقة نطق فوق 80%", "🎙️", profile.averageSpeakingAccuracy >= 80),
            BadgeInfo("b_vocab", "جامع الكلمات", "احفظ 10 كلمات", "📚", reviewItems.size >= 10),
            BadgeInfo("b_a0", "بطل الأساس", "أكمل 5 دروس", "🏆", completedCount >= 5),
        )
    }

    Column(modifier = Modifier.fillMaxSize().widthIn(max = 640.dp)) {
        PrimaryTabRow(selectedTabIndex = tab) {
            Tab(
                selected = tab == 0,
                onClick = { tab = 0 },
                text = { Text("تقدمي") },
                icon = { Icon(Icons.Rounded.AutoGraph, null, modifier = Modifier.size(18.dp)) },
            )
            Tab(
                selected = tab == 1,
                onClick = { tab = 1 },
                text = { Text("الإعدادات") },
                icon = { Icon(Icons.Rounded.Settings, null, modifier = Modifier.size(18.dp)) },
            )
        }

        if (tab == 0) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MetricCard("المستوى", profile.currentLevel, "🎯", Modifier.weight(1f))
                        MetricCard("دقة النطق", "${profile.averageSpeakingAccuracy}%", "🎙️", Modifier.weight(1f))
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MetricCard("كلمات متعلمة", "${maxOf(profile.wordsLearnedCount, reviewItems.size.toLong())}", "📖", Modifier.weight(1f))
                        MetricCard("دقائق الدراسة", "${profile.studyMinutesTotal} د", "⏱️", Modifier.weight(1f))
                    }
                }

                // Weak areas
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.WarningAmber, null, tint = MaterialTheme.colorScheme.secondary)
                                Text("نقاط تحتاج مراجعة إضافية", style = MaterialTheme.typography.titleMedium)
                            }
                            if (weakItems.isEmpty()) {
                                Text(
                                    text = "لا توجد أخطاء متكررة حالياً — أداؤك متوازن جداً!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = semanticColors.success,
                                )
                            } else {
                                weakItems.forEach { w ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text("${w.word} (${w.meaningAr})", style = MaterialTheme.typography.bodyMedium)
                                        Text("${w.wrongCount} خطأ", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                // Badges
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.EmojiEvents, null, tint = MaterialTheme.colorScheme.secondary)
                                Text("الأوسمة والإنجازات", style = MaterialTheme.typography.titleMedium)
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                badges.forEach { b ->
                                    Surface(
                                        color = if (b.unlocked) MaterialTheme.colorScheme.secondaryContainer
                                        else MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(14.dp),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Text(if (b.unlocked) b.iconEmoji else "🔒", style = MaterialTheme.typography.titleLarge)
                                            Text(b.titleAr, style = MaterialTheme.typography.labelLarge)
                                            Text(b.subtitleAr, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Opt-in Weekly Leaderboard
                if (profile.leaderboardOptIn) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("لوحة الشرف الأسبوعية (اختيارية)", style = MaterialTheme.typography.titleMedium)
                                if (leaderboard.isEmpty()) {
                                    Text("أكمل درساً لتظهر في الترتيب الأسبوعي.", style = MaterialTheme.typography.bodyMedium)
                                } else {
                                    leaderboard.take(8).forEachIndexed { idx, entry ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text("#${idx + 1}  ${entry.displayName} (${entry.currentLevel})", style = MaterialTheme.typography.bodyMedium)
                                            Text("${entry.weeklyXp} XP 🔥${entry.streakDays}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                        }
                                        if (idx < leaderboard.take(8).lastIndex) HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                // Appearance & Font Size
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("المظهر وحجم الخط", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("SYSTEM" to "تلقائي", "LIGHT" to "نهاري", "DARK" to "ليلي").forEach { (key, label) ->
                                    FilterChip(
                                        selected = profile.darkModePref == key,
                                        onClick = { onUpdateSettings(mapOf("darkModePref" to key), false, false, 20, 0) },
                                        label = { Text(label) },
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("NORMAL" to "خط عادي", "LARGE" to "خط كبير").forEach { (key, label) ->
                                    FilterChip(
                                        selected = profile.fontScalePref == key,
                                        onClick = { onUpdateSettings(mapOf("fontScalePref" to key), false, false, 20, 0) },
                                        label = { Text(label) },
                                    )
                                }
                            }
                        }
                    }
                }

                // Audio, Arabic Help & Daily Goal
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.GraphicEq, null, tint = MaterialTheme.colorScheme.primary)
                                Text("الصوت واللغة والهدف اليومي", style = MaterialTheme.typography.titleMedium)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("US" to "أمريكي US", "UK" to "بريطاني UK").forEach { (key, label) ->
                                    FilterChip(
                                        selected = profile.preferredAccent == key,
                                        onClick = { onUpdateSettings(mapOf("preferredAccent" to key), false, false, 20, 0) },
                                        label = { Text(label) },
                                    )
                                }
                                listOf(0.75 to "بطيء 0.75x", 1.0 to "عادي 1.0x").forEach { (rate, label) ->
                                    FilterChip(
                                        selected = kotlin.math.abs(profile.speechRate - rate) < 0.08,
                                        onClick = { onUpdateSettings(mapOf("speechRate" to rate), false, false, 20, 0) },
                                        label = { Text(label) },
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(5L, 10L, 15L, 20L).forEach { mins ->
                                    FilterChip(
                                        selected = profile.dailyGoalMinutes == mins,
                                        onClick = { onUpdateSettings(mapOf("dailyGoalMinutes" to mins), false, false, 20, 0) },
                                        label = { Text("$mins د") },
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("إظهار المساعدة والشرح بالعربي", style = MaterialTheme.typography.bodyLarge)
                                Switch(
                                    checked = profile.arabicHelpEnabled,
                                    onCheckedChange = { onUpdateSettings(mapOf("arabicHelpEnabled" to it), false, false, 20, 0) },
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("المشاركة في لوحة الشرف الأسبوعية", style = MaterialTheme.typography.bodyLarge)
                                Switch(
                                    checked = profile.leaderboardOptIn,
                                    onCheckedChange = { onUpdateSettings(mapOf("leaderboardOptIn" to it), false, false, 20, 0) },
                                )
                            }
                        }
                    }
                }

                // Smart Study Reminders
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.NotificationsActive, null, tint = MaterialTheme.colorScheme.secondary)
                                    Text("تذكير المذاكرة اليومي", style = MaterialTheme.typography.titleMedium)
                                }
                                Switch(
                                    checked = profile.reminderEnabled,
                                    onCheckedChange = { enabled ->
                                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.POST_NOTIFICATIONS
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (!granted) {
                                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                return@Switch
                                            }
                                        }
                                        onUpdateSettings(
                                            mapOf("reminderEnabled" to enabled),
                                            true,
                                            enabled,
                                            profile.reminderHour.toInt(),
                                            profile.reminderMinute.toInt(),
                                        )
                                    },
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AccessTime, null, modifier = Modifier.size(18.dp))
                                listOf(9 to "9 صباحاً", 16 to "4 عصراً", 20 to "8 مساءً", 22 to "10 مساءً").forEach { (hr, lbl) ->
                                    FilterChip(
                                        selected = profile.reminderHour.toInt() == hr,
                                        onClick = {
                                            onUpdateSettings(
                                                mapOf("reminderHour" to hr.toLong(), "reminderMinute" to 0L),
                                                profile.reminderEnabled,
                                                profile.reminderEnabled,
                                                hr,
                                                0,
                                            )
                                        },
                                        label = { Text(lbl) },
                                    )
                                }
                            }
                        }
                    }
                }

                // Placement & Sign Out
                item {
                    OutlinedButton(
                        onClick = onRetakePlacement,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                    ) {
                        Icon(Icons.Rounded.Quiz, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("إعادة اختبار تحديد المستوى")
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onSignOut,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("تسجيل الخروج")
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(title: String, value: String, emoji: String, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(emoji, style = MaterialTheme.typography.titleLarge)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
