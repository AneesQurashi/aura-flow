package com.auraflow.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.auraflow.data.local.Subtask
import com.auraflow.data.local.TaskEntity
import com.auraflow.ui.AuraViewModel
import com.auraflow.ui.theme.Coral
import com.auraflow.ui.theme.FrostedSheet
import com.auraflow.ui.theme.GlassChip
import com.auraflow.ui.theme.GlassGradientButton
import com.auraflow.ui.theme.GlassOutlineButton
import com.auraflow.ui.theme.GlassTextField
import com.auraflow.ui.theme.LocalAccentPalette
import com.auraflow.ui.theme.TextPrimary
import com.auraflow.ui.theme.TextSecondary
import com.auraflow.ui.theme.relativeDueLabel
import kotlinx.coroutines.launch

@Composable
fun TaskDetailSheet(
    task: TaskEntity,
    viewModel: AuraViewModel,
    onDismiss: () -> Unit
) {
    var title by remember(task.id) { mutableStateOf(task.title) }
    var notes by remember(task.id) { mutableStateOf(task.notes) }
    var priority by remember(task.id) { mutableStateOf(task.priority) }
    var subtasks by remember(task.id) { mutableStateOf(task.subtasks) }
    var newStep by remember { mutableStateOf("") }
    var aiBusy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val palette = LocalAccentPalette.current

    FrostedSheet(
        onDismiss = onDismiss,
        title = "Task details",
        subtitle = task.dueAt?.let { relativeDueLabel(it) } ?: "No due date"
    ) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            GlassTextField(value = title, onValueChange = { title = it }, label = "Title")
            Spacer(Modifier.height(12.dp))
            GlassTextField(value = notes, onValueChange = { notes = it }, label = "Notes", singleLine = false, maxLines = 4)

            Spacer(Modifier.height(14.dp))
            Text("Priority", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "Low", 1 to "Medium", 2 to "High").forEach { (value, label) ->
                    GlassChip(
                        text = label,
                        selected = priority == value,
                        onClick = { priority = value },
                        accentColor = if (value == 2) Coral else palette.primary
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Subtasks", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                GlassOutlineButton(
                    text = if (aiBusy) "Working…" else "Break Down with AI",
                    onClick = {
                        aiBusy = true
                        scope.launch {
                            val current = task.copy(title = title, notes = notes, priority = priority, subtasks = subtasks)
                            val ok = viewModel.breakDownTask(current)
                            if (ok) {
                                viewModel.uiState.value.snapshot.tasks
                                    .firstOrNull { it.id == task.id }?.subtasks?.let { subtasks = it }
                            }
                            aiBusy = false
                        }
                    },
                    enabled = !aiBusy && title.isNotBlank(),
                    icon = {
                        if (aiBusy) CircularProgressIndicator(Modifier.size(15.dp), strokeWidth = 2.dp, color = palette.primary)
                        else Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.secondary, modifier = Modifier.size(16.dp))
                    }
                )
            }
            Spacer(Modifier.height(10.dp))

            subtasks.forEachIndexed { index, step ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnimatedCheckCircle(
                        checked = step.isDone,
                        onToggle = { subtasks = subtasks.mapIndexed { i, s -> if (i == index) s.copy(isDone = !s.isDone) else s } }
                    )
                    Text(
                        step.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (step.isDone) TextSecondary else TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Remove step",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp).clickable { subtasks = subtasks.filterIndexed { i, _ -> i != index } }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassTextField(
                    value = newStep,
                    onValueChange = { newStep = it },
                    label = "Add a step",
                    modifier = Modifier.weight(1f)
                )
                GlassOutlineButton(
                    text = "Add",
                    onClick = {
                        if (newStep.isNotBlank()) {
                            subtasks = subtasks + Subtask(System.currentTimeMillis(), newStep.trim(), false)
                            newStep = ""
                        }
                    },
                    enabled = newStep.isNotBlank()
                )
            }

            Spacer(Modifier.height(20.dp))
            GlassGradientButton(
                text = "Save Changes",
                onClick = {
                    if (title.isNotBlank()) {
                        viewModel.updateTask(
                            task.copy(title = title.trim(), notes = notes.trim(), priority = priority, subtasks = subtasks)
                        )
                        onDismiss()
                    }
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            GlassOutlineButton(
                text = "Delete Task",
                onClick = { viewModel.deleteTask(task); onDismiss() },
                modifier = Modifier.fillMaxWidth(),
                icon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = Coral, modifier = Modifier.size(17.dp)) }
            )
        }
    }
}
