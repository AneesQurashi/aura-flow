package com.auraflow.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.auraflow.data.local.DateKeys
import com.auraflow.data.local.TaskEntity
import com.auraflow.ui.AuraViewModel
import com.auraflow.ui.components.GlassSegmentedControl
import com.auraflow.ui.components.HabitCard
import com.auraflow.ui.components.TaskDetailSheet
import com.auraflow.ui.components.TaskRow
import com.auraflow.ui.theme.Coral
import com.auraflow.ui.theme.EmptyGlassState
import com.auraflow.ui.theme.GlassChip
import com.auraflow.ui.theme.GlassLoadingCard
import com.auraflow.ui.theme.GlassTextField
import com.auraflow.ui.theme.LocalAccentPalette
import com.auraflow.ui.theme.SectionHeader
import com.auraflow.ui.theme.TextSecondary
import com.auraflow.ui.components.QuickAddType

private enum class TaskFilter(val label: String) {
    ALL("All"), TODAY("Today"), HIGH("High Priority"), COMPLETED("Completed")
}

@Composable
fun PlannerScreen(
    ui: com.auraflow.ui.AuraUiState,
    viewModel: AuraViewModel,
    contentPadding: PaddingValues,
    onOpenQuickAdd: (QuickAddType) -> Unit
) {
    var selectedSegment by remember { mutableIntStateOf(0) }
    var filter by remember { mutableStateOf(TaskFilter.ALL) }
    var query by remember { mutableStateOf("") }
    var selectedTask by remember { mutableStateOf<TaskEntity?>(null) }
    val palette = LocalAccentPalette.current

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { GlassSegmentedControl(listOf("Tasks", "Habits"), selectedSegment) { selectedSegment = it } }

        if (selectedSegment == 0) {
            item {
                GlassTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = "Search tasks",
                    placeholder = "Find by title or note…",
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = androidx.compose.foundation.layout.size(18.dp)) }
                )
            }
            item {
                androidx.compose.foundation.layout.Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TaskFilter.entries.forEach { item ->
                        GlassChip(text = item.label, selected = filter == item, onClick = { filter = item }, accentColor = palette.primary)
                    }
                }
            }

            val filtered = ui.snapshot.tasks.filter { task ->
                val matchesQuery = query.isBlank() || task.title.contains(query, true) || task.notes.contains(query, true)
                val matchesFilter = when (filter) {
                    TaskFilter.ALL -> true
                    TaskFilter.TODAY -> !task.isCompleted && task.dueAt != null && DateKeys.key(task.dueAt!!) <= DateKeys.today()
                    TaskFilter.HIGH -> task.priority == 2 && !task.isCompleted
                    TaskFilter.COMPLETED -> task.isCompleted
                }
                matchesQuery && matchesFilter
            }

            item {
                SectionHeader(
                    "Tasks",
                    actionLabel = "${filtered.size} shown · + Add",
                    onAction = { onOpenQuickAdd(QuickAddType.TASK) }
                )
            }
            if (!ui.isHydrated) {
                items(4) { GlassLoadingCard(height = 72.dp) }
            } else if (filtered.isEmpty()) {
                item {
                    EmptyGlassState(
                        emoji = "🗂️",
                        title = "No matching tasks",
                        subtitle = "Try another filter or capture a new task with the + button.",
                        actionLabel = "Add a task",
                        onAction = { onOpenQuickAdd(QuickAddType.TASK) }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { task ->
                    SwipeableTaskRow(
                        task = task,
                        onComplete = { if (!task.isCompleted) viewModel.toggleTask(task) },
                        onDelete = { viewModel.deleteTask(task) },
                        onClick = { selectedTask = task }
                    )
                }
                item {
                    Text(
                        "Swipe right to complete · swipe left to delete",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                    )
                }
            }
        } else {
            item {
                SectionHeader(
                    "Daily Habits",
                    actionLabel = "+ New habit",
                    onAction = { onOpenQuickAdd(QuickAddType.HABIT) }
                )
            }
            item {
                Text(
                    "Tap today's dot or the check-in button to build your streak.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
            if (!ui.isHydrated) {
                items(3) { GlassLoadingCard(height = 130.dp) }
            } else if (ui.snapshot.habitStats.isEmpty()) {
                item {
                    EmptyGlassState(
                        emoji = "🔥",
                        title = "Start your first streak",
                        subtitle = "Small daily rituals turn into momentum.",
                        actionLabel = "Create a habit",
                        onAction = { onOpenQuickAdd(QuickAddType.HABIT) }
                    )
                }
            } else {
                items(ui.snapshot.habitStats, key = { it.habit.id }) { stats ->
                    HabitCard(
                        stats = stats,
                        onToggleToday = { viewModel.toggleHabit(stats.habit.id) },
                        onToggleDay = { key ->
                            val index = (6 - DateKeys.daysBetween(key, DateKeys.today())).coerceIn(0, 6)
                            viewModel.setHabitDay(stats.habit.id, key, !stats.last7Days[index])
                        },
                        onDelete = { viewModel.deleteHabit(stats.habit) }
                    )
                }
            }
        }
    }

    selectedTask?.let { task ->
        val latest = ui.snapshot.tasks.firstOrNull { it.id == task.id } ?: task
        TaskDetailSheet(task = latest, viewModel = viewModel, onDismiss = { selectedTask = null })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableTaskRow(
    task: TaskEntity,
    onComplete: () -> Unit,
    onDelete: () -> Unit,
    onClick: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> { onComplete(); true }
                SwipeToDismissBoxValue.EndToStart -> { onDelete(); true }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )
    val direction = dismissState.dismissDirection
    val background = when (direction) {
        SwipeToDismissBoxValue.StartToEnd -> com.auraflow.ui.theme.Emerald.copy(alpha = 0.28f)
        SwipeToDismissBoxValue.EndToStart -> Coral.copy(alpha = 0.28f)
        SwipeToDismissBoxValue.Settled -> Color.Transparent
    }
    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(background)
                    .padding(horizontal = 20.dp),
                contentAlignment = if (direction == SwipeToDismissBoxValue.StartToEnd)
                    Alignment.CenterStart else Alignment.CenterEnd
            ) {
                Icon(
                    if (direction == SwipeToDismissBoxValue.StartToEnd) Icons.Rounded.Check else Icons.Rounded.Delete,
                    contentDescription = null,
                    tint = Color.White
                )
            }
        },
        content = {
            TaskRow(
                task = task,
                onToggle = { if (!task.isCompleted) onComplete() },
                onClick = onClick
            )
        }
    )
}
