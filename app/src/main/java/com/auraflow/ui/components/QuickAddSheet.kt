package com.auraflow.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Repeat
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.auraflow.data.local.DateKeys
import com.auraflow.ui.AuraViewModel
import com.auraflow.ui.theme.Amber
import com.auraflow.ui.theme.AuroraCyan
import com.auraflow.ui.theme.CanvasTop
import com.auraflow.ui.theme.Coral
import com.auraflow.ui.theme.Emerald
import com.auraflow.ui.theme.FrostedSheet
import com.auraflow.ui.theme.GlassChip
import com.auraflow.ui.theme.GlassGradientButton
import com.auraflow.ui.theme.GlassLoadingCard
import com.auraflow.ui.theme.GlassOutlineButton
import com.auraflow.ui.theme.GlassTextField
import com.auraflow.ui.theme.LocalAccentPalette
import com.auraflow.ui.theme.MidnightViolet
import com.auraflow.ui.theme.TextPrimary
import com.auraflow.ui.theme.TextSecondary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

enum class QuickAddType(val label: String, val icon: ImageVector) {
    TASK("Task", Icons.Rounded.Checklist),
    HABIT("Habit", Icons.Rounded.Repeat),
    EXPENSE("Expense", Icons.Rounded.Payments),
    NOTE("Note", Icons.Rounded.EditNote),
    AI("AI Entry", Icons.Rounded.AutoAwesome)
}

private val expenseCategories = listOf("Food", "Transport", "Bills", "Shopping", "Other")
private val habitEmojis = listOf("✨", "🏋️", "📚", "💧", "🧘", "✍️", "🏃", "😴")
private val habitColors = listOf("cyan", "violet", "emerald", "coral", "amber")
private val aiExamples = listOf(
    "Spent 850 on groceries and remind me to email the client tomorrow at 4pm",
    "Remind me to pay rent tomorrow at 10am",
    "Start a daily habit of reading 20 pages",
    "Note: brainstorm ideas for the weekend retreat"
)

@Composable
fun QuickAddSheet(
    viewModel: AuraViewModel,
    onDismiss: () -> Unit,
    initialType: QuickAddType = QuickAddType.TASK
) {
    var type by remember { mutableStateOf(initialType) }
    val palette = LocalAccentPalette.current
    val scope = rememberCoroutineScope()

    FrostedSheet(
        onDismiss = onDismiss,
        title = "Quick capture",
        subtitle = "Everything is saved locally, offline-first."
    ) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickAddType.entries.forEach { item ->
                GlassChip(
                    text = item.label,
                    selected = type == item,
                    onClick = { type = item },
                    accentColor = if (item == QuickAddType.AI) palette.secondary else palette.primary,
                    leadingIcon = { Icon(item.icon, contentDescription = null, modifier = Modifier.size(15.dp)) }
                )
            }
        }
        Spacer(Modifier.height(18.dp))

        when (type) {
            QuickAddType.TASK -> TaskQuickForm(
                onSaved = onDismiss,
                submit = { title, notes, priority, dueAt -> viewModel.addTask(title, notes, priority, dueAt) }
            )
            QuickAddType.HABIT -> HabitQuickForm(
                onSaved = onDismiss,
                submit = { title, emoji, color -> viewModel.addHabit(title, emoji, color) }
            )
            QuickAddType.EXPENSE -> ExpenseQuickForm(
                onSaved = onDismiss,
                submit = { title, amount, category, note -> viewModel.addExpense(title, amount, category, note) }
            )
            QuickAddType.NOTE -> NoteQuickForm(
                onSaved = onDismiss,
                submit = { title, content, tags, pinned -> viewModel.addNote(title, content, tags, pinned) }
            )
            QuickAddType.AI -> AiQuickForm(viewModel, onDismiss, scope)
        }
    }
}

@Composable
private fun TaskQuickForm(
    onSaved: () -> Unit,
    submit: (String, String, Int, Long?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf(1) }
    var due by remember { mutableStateOf(0) } // 0 = none, 1 = today, 2 = tomorrow

    GlassTextField(value = title, onValueChange = { title = it }, label = "What needs to get done?", placeholder = "e.g. Send revised proposal")
    Spacer(Modifier.height(12.dp))
    GlassTextField(value = notes, onValueChange = { notes = it }, label = "Notes (optional)", singleLine = false)

    Spacer(Modifier.height(14.dp))
    Text("Priority", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(0 to "Low", 1 to "Medium", 2 to "High").forEach { (value, label) ->
            GlassChip(
                text = label,
                selected = priority == value,
                onClick = { priority = value },
                accentColor = if (value == 2) Coral else LocalAccentPalette.current.primary
            )
        }
    }
    Spacer(Modifier.height(14.dp))
    Text("Due date", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(0 to "No date", 1 to "Today", 2 to "Tomorrow").forEach { (value, label) ->
            GlassChip(text = label, selected = due == value, onClick = { due = value })
        }
    }
    Spacer(Modifier.height(20.dp))
    GlassGradientButton(
        text = "Save Task",
        onClick = {
            if (title.isNotBlank()) {
                val dueAt = when (due) {
                    1 -> DateKeys.dateMillis(0, 17, 0)
                    2 -> DateKeys.dateMillis(1, 17, 0)
                    else -> null
                }
                submit(title.trim(), notes, priority, dueAt)
                onSaved()
            }
        },
        enabled = title.isNotBlank(),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun HabitQuickForm(
    onSaved: () -> Unit,
    submit: (String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf(habitEmojis[0]) }
    var colorKey by remember { mutableStateOf(habitColors[0]) }

    GlassTextField(value = title, onValueChange = { title = it }, label = "Habit name", placeholder = "e.g. Morning stretch")
    Spacer(Modifier.height(14.dp))
    Text("Icon", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    Spacer(Modifier.height(8.dp))
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        habitEmojis.forEach { item ->
            val selected = emoji == item
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (selected) 0.24f else 0.06f))
                    .clickable(role = Role.Button, onClick = { emoji = item })
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(item, style = MaterialTheme.typography.titleLarge)
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    Text("Accent", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        habitColors.forEach { key ->
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(habitTint(key).copy(alpha = if (colorKey == key) 1f else 0.35f))
                    .clickable(role = Role.Button, onClick = { colorKey = key })
            )
        }
    }
    Spacer(Modifier.height(20.dp))
    GlassGradientButton(
        text = "Create Habit",
        onClick = { if (title.isNotBlank()) { submit(title.trim(), emoji, colorKey); onSaved() } },
        enabled = title.isNotBlank(),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun ExpenseQuickForm(
    onSaved: () -> Unit,
    submit: (String, Double, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Food") }
    var note by remember { mutableStateOf("") }
    val amountValue = amount.replace(",", "").toDoubleOrNull()

    GlassTextField(value = title, onValueChange = { title = it }, label = "What did you spend on?", placeholder = "e.g. Weekly groceries")
    Spacer(Modifier.height(12.dp))
    GlassTextField(
        value = amount,
        onValueChange = { amount = it },
        label = "Amount",
        placeholder = "0.00",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    )
    Spacer(Modifier.height(14.dp))
    Text("Category", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    Spacer(Modifier.height(8.dp))
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        expenseCategories.forEach { cat ->
            GlassChip(text = cat, selected = category == cat, onClick = { category = cat }, accentColor = categoryTint(cat))
        }
    }
    Spacer(Modifier.height(12.dp))
    GlassTextField(value = note, onValueChange = { note = it }, label = "Note (optional)", singleLine = false)
    Spacer(Modifier.height(20.dp))
    GlassGradientButton(
        text = "Record Expense",
        onClick = {
            if (title.isNotBlank() && amountValue != null && amountValue > 0) {
                submit(title.trim(), amountValue, category, note)
                onSaved()
            }
        },
        enabled = title.isNotBlank() && amountValue != null && amountValue > 0,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun NoteQuickForm(
    onSaved: () -> Unit,
    submit: (String, String, List<String>, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }
    var pinned by remember { mutableStateOf(false) }

    GlassTextField(value = title, onValueChange = { title = it }, label = "Title", placeholder = "Give this thought a name")
    Spacer(Modifier.height(12.dp))
    GlassTextField(value = content, onValueChange = { content = it }, label = "Write anything…", singleLine = false, maxLines = 7)
    Spacer(Modifier.height(12.dp))
    GlassTextField(value = tags, onValueChange = { tags = it }, label = "Tags (comma separated)", placeholder = "ideas, work")
    Spacer(Modifier.height(12.dp))
    GlassChip(text = if (pinned) "📌 Pinned" else "Pin to top", selected = pinned, onClick = { pinned = !pinned })
    Spacer(Modifier.height(20.dp))
    GlassGradientButton(
        text = "Save Note",
        onClick = {
            if (content.isNotBlank() || title.isNotBlank()) {
                val tagList = tags.split(",").map { it.trim() }.filter { it.isNotBlank() }
                submit(title.trim(), content.trim(), tagList, pinned)
                onSaved()
            }
        },
        enabled = title.isNotBlank() || content.isNotBlank(),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun AiQuickForm(
    viewModel: AuraViewModel,
    onDismiss: () -> Unit,
    scope: CoroutineScope
) {
    var input by remember { mutableStateOf("") }
    var resultText by remember { mutableStateOf<String?>(null) }
    var isWorking by remember { mutableStateOf(false) }
    val palette = LocalAccentPalette.current

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.secondary, modifier = Modifier.size(20.dp))
        Text("Smart Natural-Language Entry", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.SemiBold)
    }
    Spacer(Modifier.height(6.dp))
    Text(
        "Describe anything naturally. Gemini turns it into structured tasks, habits, expenses, or notes.",
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary
    )
    Spacer(Modifier.height(14.dp))
    GlassTextField(
        value = input,
        onValueChange = { input = it },
        label = "Describe what happened or what to do",
        placeholder = "Spent 850 on groceries and remind me to email the client tomorrow at 4pm",
        singleLine = false,
        maxLines = 5
    )
    Spacer(Modifier.height(12.dp))
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        aiExamples.forEach { example ->
            GlassChip(
                text = example.take(32) + if (example.length > 32) "…" else "",
                selected = false,
                onClick = { input = example },
                accentColor = palette.secondary
            )
        }
    }
    Spacer(Modifier.height(16.dp))
    if (isWorking) {
        GlassLoadingCard(height = 76.dp)
        Spacer(Modifier.height(10.dp))
    }
    if (resultText != null) {
        Text(resultText!!, style = MaterialTheme.typography.bodyMedium, color = Emerald)
        Spacer(Modifier.height(12.dp))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassGradientButton(
            text = "Parse & Create",
            modifier = Modifier.weight(1f),
            enabled = input.isNotBlank() && !isWorking,
            leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CanvasTop, modifier = Modifier.size(18.dp)) },
            onClick = {
                isWorking = true
                resultText = null
                scope.launch {
                    val outcome = viewModel.smartQuickAdd(input.trim())
                    isWorking = false
                    resultText = when {
                        outcome == null -> "No items created. Check the message below for details."
                        outcome.created.isEmpty() -> outcome.explanation
                        else -> "${outcome.explanation} Created ${outcome.created.size} item${if (outcome.created.size == 1) "" else "s"}."
                    }
                    if (outcome != null && outcome.created.isNotEmpty()) input = ""
                }
            }
        )
        GlassOutlineButton(text = "Done", onClick = onDismiss)
    }
}

private fun habitTint(key: String): Color = when (key) {
    "violet" -> MidnightViolet
    "emerald" -> Emerald
    "coral" -> Coral
    "amber" -> Amber
    else -> AuroraCyan
}

private fun categoryTint(cat: String): Color = when (cat) {
    "Food" -> Coral
    "Transport" -> AuroraCyan
    "Bills" -> MidnightViolet
    "Shopping" -> Amber
    else -> Emerald
}
