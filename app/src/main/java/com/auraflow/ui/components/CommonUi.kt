package com.auraflow.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flame
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.auraflow.data.local.TaskEntity
import com.auraflow.data.repository.HabitWithStats
import com.auraflow.ui.theme.Coral
import com.auraflow.ui.theme.Emerald
import com.auraflow.ui.theme.GlassCard
import com.auraflow.ui.theme.GlassSurface
import com.auraflow.ui.theme.LocalAccentPalette
import com.auraflow.ui.theme.TextPrimary
import com.auraflow.ui.theme.TextSecondary
import com.auraflow.ui.theme.relativeDueLabel

fun priorityColor(priority: Int): Color = when (priority) {
    2 -> Coral
    0 -> Color(0xFF60A5FA)
    else -> com.auraflow.ui.theme.Amber
}

fun categoryColor(category: String): Color = when (category) {
    "Food" -> Coral
    "Transport" -> com.auraflow.ui.theme.AuroraCyan
    "Bills" -> com.auraflow.ui.theme.MidnightViolet
    "Shopping" -> com.auraflow.ui.theme.Amber
    else -> com.auraflow.ui.theme.Emerald
}

fun habitColor(colorKey: String): Color = when (colorKey) {
    "violet" -> com.auraflow.ui.theme.MidnightViolet
    "emerald" -> Emerald
    "coral" -> Coral
    "amber" -> com.auraflow.ui.theme.Amber
    else -> com.auraflow.ui.theme.AuroraCyan
}

@Composable
fun PriorityBadge(priority: Int) {
    val color = priorityColor(priority)
    val label = when (priority) {
        2 -> "High"
        0 -> "Low"
        else -> "Medium"
    }
    Text(
        label,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

@Composable
fun GlassSegmentedControl(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAccentPalette.current
    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(50),
        alpha = 0.12f
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (selected) Brush.horizontalGradient(
                                listOf(palette.primary.copy(alpha = 0.34f), palette.secondary.copy(alpha = 0.30f))
                            ) else Color.Transparent
                        )
                        .clickable(role = Role.Button) { onSelect(index) }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) TextPrimary else TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun AnimatedCheckCircle(
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = Emerald
) {
    val bg by animateColorAsState(
        targetValue = if (checked) accent else Color.White.copy(alpha = 0.06f),
        label = "checkBg"
    )
    val border by animateColorAsState(
        targetValue = if (checked) accent else Color.White.copy(alpha = 0.30f),
        label = "checkBorder"
    )
    Box(
        modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .clickable(role = Role.Checkbox, onClick = onToggle),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Icon(Icons.Rounded.Check, contentDescription = "Completed", tint = Color(0xFF0B1020), modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
fun TaskRow(
    task: TaskEntity,
    onToggle: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        cornerRadius = 18.dp,
        alpha = 0.10f,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnimatedCheckCircle(checked = task.isCompleted, onToggle = onToggle)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (task.isCompleted) TextSecondary else TextPrimary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PriorityBadge(task.priority)
                    if (task.dueAt != null) {
                        Text(
                            relativeDueLabel(task.dueAt!!),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    if (task.subtasks.isNotEmpty()) {
                        val done = task.subtasks.count { it.isDone }
                        Text(
                            "• $done/${task.subtasks.size} steps",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HabitStreakPill(
    stats: HabitWithStats,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val color = habitColor(stats.habit.colorKey)
    val bg by animateColorAsState(
        targetValue = if (stats.completedToday) color.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.09f),
        label = "habitPill"
    )
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .width(118.dp)
            .clickable(role = Role.Button, onClick = onToggle),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Text(stats.habit.emoji, style = MaterialTheme.typography.titleLarge)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stats.habit.title,
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(5.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Icon(Icons.Rounded.Flame, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
            Text("${stats.streak}d", style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.Bold)
            if (stats.completedToday) {
                Icon(Icons.Rounded.Check, contentDescription = "Done today", tint = Emerald, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
fun HabitCard(
    stats: HabitWithStats,
    onToggleToday: () -> Unit,
    onToggleDay: (String) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val color = habitColor(stats.habit.colorKey)
    val dayKeys = com.auraflow.data.local.DateKeys.run { (6 downTo 0).map { daysAgo(it) } }
    val dayLabels = listOf("6d", "5d", "4d", "3d", "2d", "1d", "Today")
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        alpha = 0.10f,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(color.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center
            ) {
                Text(stats.habit.emoji, style = MaterialTheme.typography.headlineMedium)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stats.habit.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("🔥 ${stats.streak} day streak", style = MaterialTheme.typography.labelSmall, color = color)
                    Text("${(stats.completionRate * 100).toInt()}% · 7d", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
            TextButtonMini(
                text = if (stats.completedToday) "Done" else "Check in",
                active = stats.completedToday,
                color = color,
                onClick = onToggleToday
            )
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete habit", tint = TextSecondary, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            dayKeys.forEachIndexed { index, key ->
                val done = stats.last7Days[index]
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(dayLabels[index], style = MaterialTheme.typography.labelSmall, color = TextMutedSafe())
                    Spacer(Modifier.height(5.dp))
                    Box(
                        Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (done) color else Color.White.copy(alpha = 0.08f))
                            .clickable(role = Role.Checkbox) { onToggleDay(key) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (done) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFF0B1020), modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun TextButtonMini(
    text: String,
    active: Boolean,
    color: Color,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) color.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.08f))
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = if (active) color else TextPrimary, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun TextMutedSafe(): Color = TextSecondary.copy(alpha = 0.7f)
