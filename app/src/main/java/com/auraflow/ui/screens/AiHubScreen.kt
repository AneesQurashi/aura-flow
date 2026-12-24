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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.auraflow.BuildConfig
import com.auraflow.data.local.CreatedItemRef
import com.auraflow.data.local.CreatedItemType
import com.auraflow.ui.AuraViewModel
import com.auraflow.ui.ChatMessage
import com.auraflow.ui.theme.CanvasTop
import com.auraflow.ui.theme.Emerald
import com.auraflow.ui.theme.EmptyGlassState
import com.auraflow.ui.theme.GlassCard
import com.auraflow.ui.theme.GlassChip
import com.auraflow.ui.theme.GlassLoadingCard
import com.auraflow.ui.theme.GlassOutlineButton
import com.auraflow.ui.theme.GlassTextField
import com.auraflow.ui.theme.LocalAccentPalette
import com.auraflow.ui.theme.MidnightViolet
import com.auraflow.ui.theme.TextPrimary
import com.auraflow.ui.theme.TextSecondary

private data class QuickPrompt(val label: String, val message: String)

private val quickPrompts = listOf(
    QuickPrompt("Plan my day", "Plan my day based on my tasks and habits."),
    QuickPrompt("Analyze my spending", "Analyze my spending and highlight the biggest categories."),
    QuickPrompt("Check my habit streaks", "Check my habit streaks and tell me where to focus."),
    QuickPrompt("Weekly coaching", "Give me brief weekly spending and habit coaching."),
    QuickPrompt("Add from text", "Spent 850 on groceries and remind me to email the client tomorrow at 4pm")
)

@Composable
fun AiHubScreen(
    ui: com.auraflow.ui.AuraUiState,
    viewModel: AuraViewModel,
    contentPadding: PaddingValues
) {
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val palette = LocalAccentPalette.current
    val liveKey = BuildConfig.GEMINI_API_KEY.isNotBlank() &&
        !BuildConfig.GEMINI_API_KEY.equals("YOUR_GEMINI_API_KEY", ignoreCase = true)

    LaunchedEffect(ui.chat.size, ui.chatLoading) {
        if (ui.chat.isNotEmpty()) listState.animateScrollToItem(ui.chat.lastIndex)
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(horizontal = 18.dp, vertical = 18.dp)
            .imePadding()
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.horizontalGradient(listOf(MidnightViolet, palette.primary))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CanvasTop, modifier = Modifier.size(22.dp))
                }
                Column {
                    Text("Gemini AI Hub", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text("Grounded in your local Room data", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
            GlassChip(
                text = if (liveKey) "Live Gemini" else "Demo AI",
                selected = true,
                onClick = {},
                accentColor = if (liveKey) com.auraflow.ui.theme.AuroraCyan else MidnightViolet
            )
        }

        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickPrompts.forEach { prompt ->
                GlassChip(
                    text = prompt.label,
                    selected = false,
                    onClick = { viewModel.sendChatMessage(prompt.message) },
                    accentColor = palette.secondary,
                    leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(12.dp)) }
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        if (ui.aiNotice != null) {
            GlassCard(alpha = 0.09f, cornerRadius = 14.dp, contentPadding = PaddingValues(12.dp)) {
                Text(ui.aiNotice!!, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
            Spacer(Modifier.height(10.dp))
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (ui.chat.isEmpty()) {
                item {
                    EmptyGlassState(
                        emoji = "✦",
                        title = "Ask AuraFlow anything",
                        subtitle = "Your assistant reads tasks, habits, expenses, and notes on-device " +
                            "to give grounded answers — or turn a sentence into real items.",
                        actionLabel = "Plan my day",
                        onAction = { viewModel.sendChatMessage(quickPrompts[0].message) }
                    )
                }
                item {
                    GlassCard(alpha = 0.08f, cornerRadius = 18.dp) {
                        Text("Try:", style = MaterialTheme.typography.labelMedium, color = palette.primary)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "“Spent 850 on groceries and remind me to email the client tomorrow at 4pm”",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                items(ui.chat, key = { it.id }) { msg ->
                    ChatBubble(
                        message = msg,
                        snapshot = ui.snapshot,
                        onUndo = { viewModel.undoChatActions(msg.id) }
                    )
                }
                if (ui.chatLoading) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.secondary)
                            GlassLoadingCard(modifier = Modifier.weight(1f), height = 46.dp)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlassTextField(
                value = input,
                onValueChange = { input = it },
                label = "Ask AuraFlow or describe an item…",
                modifier = Modifier.weight(1f)
            )
            Box(
                Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(palette.primary, palette.secondary)))
                    .clickable(role = androidx.compose.ui.semantics.Role.Button, enabled = input.isNotBlank() && !ui.chatLoading) {
                        if (input.isNotBlank() && !ui.chatLoading) {
                            viewModel.sendChatMessage(input.trim())
                            input = ""
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Send, contentDescription = "Send", tint = CanvasTop, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    snapshot: com.auraflow.data.repository.AuraSnapshot,
    onUndo: () -> Unit
) {
    val palette = LocalAccentPalette.current
    val alignment = if (message.isUser) Alignment.CenterEnd else Alignment.CenterStart
    Box(Modifier.fillMaxWidth(), contentAlignment = alignment) {
        Column(
            Modifier.fillMaxWidth(0.88f),
            horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start
        ) {
            GlassCard(
                cornerRadius = 20.dp,
                alpha = if (message.isUser) 0.16f else 0.10f,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!message.isUser) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.secondary, modifier = Modifier.size(15.dp))
                    }
                    Text(
                        if (message.isUser) "You" else "AuraFlow AI",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (message.isUser) palette.primary else palette.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            }

            if (message.createdRefs.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                GlassCard(
                    cornerRadius = 16.dp,
                    alpha = 0.12f,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            if (message.undone) "Creation undone" else "Created ${message.createdRefs.size} item${if (message.createdRefs.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (message.undone) TextSecondary else Emerald,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (!message.undone) {
                            Row(
                                Modifier.clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onUndo),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Undo, contentDescription = "Undo creation", tint = palette.primary, modifier = Modifier.size(15.dp))
                                Text("Undo", style = MaterialTheme.typography.labelMedium, color = palette.primary)
                            }
                        }
                    }
                    if (!message.undone) {
                        Spacer(Modifier.height(8.dp))
                        message.createdRefs.forEach { ref ->
                            val title = describeRef(ref, snapshot)
                            Text("• ${ref.type.name.lowercase().replaceFirstChar { it.uppercaseChar() }}: $title",
                                style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

private fun describeRef(ref: CreatedItemRef, snapshot: com.auraflow.data.repository.AuraSnapshot): String =
    when (ref.type) {
        CreatedItemType.TASK -> snapshot.tasks.firstOrNull { it.id == ref.id }?.title ?: "Task #${ref.id}"
        CreatedItemType.HABIT -> snapshot.habits.firstOrNull { it.id == ref.id }?.title ?: "Habit #${ref.id}"
        CreatedItemType.EXPENSE -> snapshot.expenses.firstOrNull { it.id == ref.id }?.title ?: "Expense #${ref.id}"
        CreatedItemType.NOTE -> snapshot.notes.firstOrNull { it.id == ref.id }?.title ?: "Note #${ref.id}"
    }
