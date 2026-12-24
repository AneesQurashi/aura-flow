package com.auraflow.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.auraflow.data.local.CreatedItemType
import com.auraflow.data.local.DateKeys
import com.auraflow.data.local.ExpenseEntity
import com.auraflow.data.local.NoteEntity
import com.auraflow.ui.AuraViewModel
import com.auraflow.ui.components.GlassSegmentedControl
import com.auraflow.ui.components.NoteEditorSheet
import com.auraflow.ui.components.QuickAddType
import com.auraflow.ui.components.categoryColor
import com.auraflow.ui.theme.Coral
import com.auraflow.ui.theme.CurrencyFormatter
import com.auraflow.ui.theme.EmptyGlassState
import com.auraflow.ui.theme.GlassCard
import com.auraflow.ui.theme.GlassChip
import com.auraflow.ui.theme.GlassLoadingCard
import com.auraflow.ui.theme.GlassTextField
import com.auraflow.ui.theme.LocalAccentPalette
import com.auraflow.ui.theme.SectionHeader
import com.auraflow.ui.theme.TextPrimary
import com.auraflow.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Locale

private val allCategories = listOf("All", "Food", "Transport", "Bills", "Shopping", "Other")
private val shortDate = SimpleDateFormat("MMM d", Locale.US)

@Composable
fun TrackerScreen(
    ui: com.auraflow.ui.AuraUiState,
    viewModel: AuraViewModel,
    contentPadding: PaddingValues,
    onOpenQuickAdd: (QuickAddType) -> Unit
) {
    var segment by remember { mutableIntStateOf(0) }
    val palette = LocalAccentPalette.current

    Column(
        Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(horizontal = 18.dp, vertical = 18.dp)
    ) {
        GlassSegmentedControl(listOf("Expenses", "Notes"), segment) { segment = it }
        Spacer(Modifier.height(16.dp))

        if (segment == 0) {
            ExpensesView(ui, viewModel, onOpenQuickAdd)
        } else {
            NotesView(ui, viewModel, onOpenQuickAdd)
        }
    }
}

@Composable
private fun ExpensesView(
    ui: com.auraflow.ui.AuraUiState,
    viewModel: AuraViewModel,
    onOpenQuickAdd: (QuickAddType) -> Unit
) {
    var categoryFilter by remember { mutableStateOf("All") }
    val currency = ui.settings.currency
    val byCategory = ui.snapshot.spendingByCategory()
    val monthTotal = ui.snapshot.monthSpend
    val maxCategory = byCategory.values.maxOrNull() ?: 1.0
    val expenses = ui.snapshot.expenses.filter { categoryFilter == "All" || it.category == categoryFilter }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GlassCard(cornerRadius = 24.dp, alpha = 0.13f, contentPadding = PaddingValues(18.dp)) {
                Text("Monthly Spend", style = MaterialTheme.typography.titleMedium, color = TextSecondary)
                Spacer(Modifier.height(6.dp))
                Text(
                    CurrencyFormatter.format(monthTotal, currency),
                    style = MaterialTheme.typography.displayLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Today: ${CurrencyFormatter.format(ui.snapshot.todaySpend, currency)} · " +
                        "${ui.snapshot.expenses.size} transactions",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Coral
                )
            }
        }

        item {
            GlassCard(cornerRadius = 20.dp, alpha = 0.10f, contentPadding = PaddingValues(16.dp)) {
                SectionHeader("Category Breakdown", actionLabel = "+ Expense", onAction = { onOpenQuickAdd(QuickAddType.EXPENSE) })
                Spacer(Modifier.height(14.dp))
                val ordered = allCategories.drop(1).map { it to (byCategory[it] ?: 0.0) }
                    .sortedByDescending { it.second }
                ordered.forEach { (cat, amount) ->
                    val tint = categoryColor(cat)
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(cat, style = MaterialTheme.typography.labelMedium, color = TextSecondary, modifier = Modifier.width(76.dp))
                        Box(
                            Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.08f))
                        ) {
                            if (amount > 0) {
                                Box(
                                    Modifier
                                        .fillMaxWidth((amount / maxCategory).toFloat().coerceIn(0.04f, 1f))
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(tint)
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            CurrencyFormatter.format(amount, currency),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            modifier = Modifier.width(74.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.End
                        )
                    }
                }
            }
        }

        item {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                allCategories.forEach { cat ->
                    GlassChip(
                        text = cat,
                        selected = categoryFilter == cat,
                        onClick = { categoryFilter = cat },
                        accentColor = if (cat == "All") palette.primary else categoryColor(cat)
                    )
                }
            }
        }

        item { SectionHeader("Transactions") }

        if (!ui.isHydrated) {
            items(4) { GlassLoadingCard(height = 68.dp) }
        } else if (expenses.isEmpty()) {
            item {
                EmptyGlassState(
                    emoji = "💳",
                    title = "No expenses here yet",
                    subtitle = "Log a purchase manually or say \"Spent 850 on groceries\".",
                    actionLabel = "Add expense",
                    onAction = { onOpenQuickAdd(QuickAddType.EXPENSE) }
                )
            }
        } else {
            items(expenses, key = { it.id }) { expense ->
                ExpenseRow(
                    expense = expense,
                    currency = currency,
                    onDelete = { viewModel.deleteExpense(expense) }
                )
            }
        }
    }
}

@Composable
private fun ExpenseRow(expense: ExpenseEntity, currency: String, onDelete: () -> Unit) {
    val tint = categoryColor(expense.category)
    GlassCard(
        cornerRadius = 18.dp,
        alpha = 0.10f,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center
            ) {
                Text(expense.category.take(1), style = MaterialTheme.typography.titleMedium, color = tint, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(expense.title, style = MaterialTheme.typography.bodyLarge, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(
                    "${shortDate.format(java.util.Date(expense.createdAt))} · ${expense.category}" +
                        if (expense.note.isNotBlank()) " · ${expense.note.take(28)}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
            Text(
                CurrencyFormatter.format(expense.amount, currency),
                style = MaterialTheme.typography.titleMedium,
                color = Coral,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete expense", tint = TextSecondary, modifier = Modifier.size(17.dp))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NotesView(
    ui: com.auraflow.ui.AuraUiState,
    viewModel: AuraViewModel,
    onOpenQuickAdd: (QuickAddType) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }
    val palette = LocalAccentPalette.current
    val notes = ui.snapshot.notes.filter { note ->
        query.isBlank() || note.title.contains(query, true) || note.content.contains(query, true) ||
            note.tags.any { it.contains(query, true) }
    }

    Column(Modifier.fillMaxSize()) {
        GlassTextField(
            value = query,
            onValueChange = { query = it },
            label = "Search notes & tags",
            placeholder = "Find a thought…",
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) }
        )
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("${notes.size} notes", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Text("+ New note", style = MaterialTheme.typography.labelMedium, color = palette.primary,
                modifier = Modifier.clickable(role = Role.Button) { onOpenQuickAdd(QuickAddType.NOTE) })
        }
        Spacer(Modifier.height(10.dp))

        if (!ui.isHydrated) {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(2),
                contentPadding = PaddingValues(bottom = 110.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalItemSpacing = 12.dp
            ) {
                staggeredItems(4) { GlassLoadingCard(height = 140.dp) }
            }
        } else if (notes.isEmpty()) {
            EmptyGlassState(
                emoji = "📝",
                title = "No notes found",
                subtitle = "Capture an idea and summarize it with Gemini later.",
                actionLabel = "Write a note",
                onAction = { onOpenQuickAdd(QuickAddType.NOTE) }
            )
        } else {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 110.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalItemSpacing = 12.dp
            ) {
                staggeredItems(notes, key = { it.id }) { note ->
                    NoteCard(
                        note = note,
                        onClick = { editingNote = note },
                        onTogglePin = { viewModel.toggleNotePin(note) }
                    )
                }
            }
        }
    }

    editingNote?.let { note ->
        val latest = ui.snapshot.notes.firstOrNull { it.id == note.id } ?: note
        NoteEditorSheet(note = latest, viewModel = viewModel, onDismiss = { editingNote = null })
    }
}

@Composable
private fun NoteCard(
    note: NoteEntity,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onTogglePin: () -> Unit
) {
    val palette = LocalAccentPalette.current
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        cornerRadius = 20.dp,
        alpha = 0.11f,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            if (note.isPinned) {
                Text("📌", style = MaterialTheme.typography.bodyMedium)
            } else Spacer(Modifier.size(16.dp))
            Box(
                Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onTogglePin),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.PushPin,
                    contentDescription = if (note.isPinned) "Unpin" else "Pin",
                    tint = if (note.isPinned) palette.primary else TextSecondary.copy(alpha = 0.6f),
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            note.title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(6.dp))
        Text(
            note.content,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 5,
            overflow = TextOverflow.Ellipsis
        )
        if (note.tags.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                note.tags.take(2).forEach { tag ->
                    Text(
                        "#$tag",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.primary.copy(alpha = 0.14f))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}
