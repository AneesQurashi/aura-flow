package com.auraflow.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.auraflow.data.local.TaskEntity
import com.auraflow.ui.AuraViewModel
import com.auraflow.ui.components.HabitStreakPill
import com.auraflow.ui.components.TaskDetailSheet
import com.auraflow.ui.components.TaskRow
import com.auraflow.ui.theme.AuroraCyan
import com.auraflow.ui.theme.CanvasTop
import com.auraflow.ui.theme.Coral
import com.auraflow.ui.theme.EmptyGlassState
import com.auraflow.ui.theme.GlassCard
import com.auraflow.ui.theme.GlassIconButton
import com.auraflow.ui.theme.GlassLoadingCard
import com.auraflow.ui.theme.GlassSurface
import com.auraflow.ui.theme.LocalAccentPalette
import com.auraflow.ui.theme.MidnightViolet
import com.auraflow.ui.theme.SectionHeader
import com.auraflow.ui.theme.TextPrimary
import com.auraflow.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun HomeScreen(
    ui: com.auraflow.ui.AuraUiState,
    viewModel: AuraViewModel,
    contentPadding: PaddingValues,
    onOpenSettings: () -> Unit,
    onOpenQuickAdd: () -> Unit,
    onOpenPlanner: () -> Unit
) {
    var selectedTask by remember { mutableStateOf<TaskEntity?>(null) }
    val palette = LocalAccentPalette.current
    val calendar = Calendar.getInstance()
    val hour = calendar.get(Calendar.HOUR_OF_DAY)
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }
    val displayName = ui.settings.userEmail.substringBefore("@").takeIf { it.isNotBlank() } ?: "Aura"
    val dateLabel = SimpleDateFormat("EEEE, MMMM d", Locale.US).format(calendar.time)
    val todayTasks = ui.snapshot.todayTasks.sortedByDescending { it.priority }
    val currency = ui.settings.currency

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(dateLabel.uppercase(Locale.US), style = MaterialTheme.typography.labelMedium, color = palette.primary)
                    Spacer(Modifier.height(4.dp))
                    Text("$greeting, $displayName", style = MaterialTheme.typography.displayMedium, color = TextPrimary)
                }
                GlassIconButton(onClick = onOpenSettings) {
                    Box(
                        Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(palette.primary, palette.secondary))),
                        contentAlignment = Alignment.Center
                    ) {
                        if (ui.settings.authMode == "FIREBASE" && displayName.isNotBlank()) {
                            Text(displayName.take(1).uppercase(Locale.US), style = MaterialTheme.typography.titleMedium, color = CanvasTop, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Rounded.Person, contentDescription = "Profile & Settings", tint = CanvasTop, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // AI Daily Briefing
        item {
            GlassSurface(
                shape = RoundedCornerShape(24.dp),
                alpha = 0.13f,
                borderTopAlpha = 0.42f,
                borderBottomAlpha = 0.12f
            ) {
                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Brush.horizontalGradient(listOf(MidnightViolet, AuroraCyan))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CanvasTop, modifier = Modifier.size(18.dp))
                            }
                            Column {
                                Text("AI Daily Briefing", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                Text("Your 3-point action plan", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                        }
                        GlassIconButton(onClick = { viewModel.refreshBriefing() }) {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = "Refresh briefing",
                                tint = palette.primary,
                                modifier = Modifier.size(if (ui.briefingLoading) 20.dp else 18.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    if (ui.briefingLoading && ui.briefing.isEmpty()) {
                        GlassLoadingCard(height = 30.dp)
                        Spacer(Modifier.height(8.dp))
                        GlassLoadingCard(height = 30.dp)
                        Spacer(Modifier.height(8.dp))
                        GlassLoadingCard(height = 30.dp)
                    } else if (ui.briefing.isEmpty()) {
                        Text(
                            "Tap refresh to generate your daily briefing from local tasks, habits, and spending.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    } else {
                        ui.briefing.forEach { bullet ->
                            Row(Modifier.padding(vertical = 4.dp)) {
                                Text("✦  ", style = MaterialTheme.typography.bodyMedium, color = palette.secondary)
                                Text(bullet, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    if (ui.briefingDemoReason != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(ui.briefingDemoReason!!, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }
            }
        }

        // Progress Overview
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                GlassCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 22.dp,
                    alpha = 0.11f,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Text("Daily Progress", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        com.auraflow.ui.theme.CircularProgressRing(
                            progress = ui.snapshot.dailyCompletionPercent / 100f,
                            size = 92.dp,
                            centerLabel = "${ui.snapshot.dailyCompletionPercent}%",
                            centerSubLabel = "complete"
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("${ui.snapshot.tasks.count { it.isCompleted }}", style = MaterialTheme.typography.titleLarge, color = com.auraflow.ui.theme.Emerald)
                            Text("tasks done", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Spacer(Modifier.height(6.dp))
                            Text("${ui.snapshot.habitStats.count { it.completedToday }}/${ui.snapshot.habitStats.size}", style = MaterialTheme.typography.titleLarge, color = palette.primary)
                            Text("habits today", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                }

                GlassCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 22.dp,
                    alpha = 0.11f,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = Coral, modifier = Modifier.size(16.dp))
                        Text("Today's Spend", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        com.auraflow.ui.theme.CurrencyFormatter.format(ui.snapshot.todaySpend, currency),
                        style = MaterialTheme.typography.displayMedium,
                        color = Coral,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("${ui.snapshot.expenses.count { com.auraflow.data.local.DateKeys.key(it.createdAt) == com.auraflow.data.local.DateKeys.today() }} transactions logged", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "This month: ${com.auraflow.ui.theme.CurrencyFormatter.format(ui.snapshot.monthSpend, currency)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
            }
        }

        // Up Next Tasks
        item {
            SectionHeader("Up Next", actionLabel = "See all →", onAction = onOpenPlanner)
        }

        if (!ui.isHydrated) {
            items(3) { GlassLoadingCard(height = 72.dp) }
        } else if (todayTasks.isEmpty()) {
            item {
                EmptyGlassState(
                    emoji = "🌿",
                    title = "Your day is wide open",
                    subtitle = "Add a priority task or enjoy the calm.",
                    actionLabel = "Add a task",
                    onAction = onOpenQuickAdd
                )
            }
        } else {
            items(todayTasks.take(6)) { task ->
                TaskRow(
                    task = task,
                    onToggle = { viewModel.toggleTask(task) },
                    onClick = { selectedTask = task }
                )
            }
        }

        // Habit Streak Strip
        if (ui.snapshot.habitStats.isNotEmpty()) {
            item {
                SectionHeader("Habit Streaks", actionLabel = "Manage →", onAction = onOpenPlanner)
            }
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ui.snapshot.habitStats.forEach { stats ->
                        HabitStreakPill(stats = stats, onToggle = { viewModel.toggleHabit(stats.habit.id) })
                    }
                }
            }
        }

        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Icon(Icons.Rounded.Settings, contentDescription = null, tint = Color.White.copy(alpha = 0.12f), modifier = Modifier.size(20.dp))
                Spacer(Modifier.height(4.dp))
                Text("AuraFlow · 100% offline-first", style = MaterialTheme.typography.labelSmall, color = TextSecondary.copy(alpha = 0.6f))
            }
        }
    }

    selectedTask?.let { task ->
        val latest = ui.snapshot.tasks.firstOrNull { it.id == task.id } ?: task
        TaskDetailSheet(task = latest, viewModel = viewModel, onDismiss = { selectedTask = null })
    }
}
