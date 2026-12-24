package com.auraflow.ui.components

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.auraflow.data.local.NoteEntity
import com.auraflow.ui.AuraViewModel
import com.auraflow.ui.theme.Coral
import com.auraflow.ui.theme.FrostedSheet
import com.auraflow.ui.theme.GlassCard
import com.auraflow.ui.theme.GlassChip
import com.auraflow.ui.theme.GlassGradientButton
import com.auraflow.ui.theme.GlassOutlineButton
import com.auraflow.ui.theme.GlassTextField
import com.auraflow.ui.theme.LocalAccentPalette
import com.auraflow.ui.theme.TextPrimary
import com.auraflow.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun NoteEditorSheet(
    note: NoteEntity,
    viewModel: AuraViewModel,
    onDismiss: () -> Unit
) {
    var title by remember(note.id) { mutableStateOf(note.title) }
    var content by remember(note.id) { mutableStateOf(note.content) }
    var tags by remember(note.id) { mutableStateOf(note.tags.joinToString(", ")) }
    var pinned by remember(note.id) { mutableStateOf(note.isPinned) }
    var summary by remember(note.id) { mutableStateOf<List<String>?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val palette = LocalAccentPalette.current

    FrostedSheet(
        onDismiss = onDismiss,
        title = "Note editor",
        subtitle = "Saved offline in Room"
    ) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            GlassTextField(value = title, onValueChange = { title = it }, label = "Title")
            Spacer(Modifier.height(12.dp))
            GlassTextField(
                value = content,
                onValueChange = { content = it; summary = null },
                label = "Content",
                singleLine = false,
                maxLines = 10
            )
            Spacer(Modifier.height(12.dp))
            GlassTextField(value = tags, onValueChange = { tags = it }, label = "Tags (comma separated)")
            Spacer(Modifier.height(12.dp))
            GlassChip(
                text = if (pinned) "📌 Pinned to top" else "Pin this note",
                selected = pinned,
                onClick = { pinned = !pinned }
            )

            Spacer(Modifier.height(16.dp))
            GlassOutlineButton(
                text = if (busy) "Summarizing…" else "Summarize with AI",
                onClick = {
                    busy = true
                    scope.launch {
                        summary = viewModel.summarizeNote(note.copy(title = title, content = content))
                        busy = false
                    }
                },
                enabled = content.isNotBlank() && !busy,
                icon = {
                    if (busy) CircularProgressIndicator(Modifier.size(15.dp), strokeWidth = 2.dp, color = palette.primary)
                    else Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.secondary, modifier = Modifier.size(16.dp))
                }
            )

            if (summary != null) {
                Spacer(Modifier.height(12.dp))
                GlassCard(alpha = 0.12f, cornerRadius = 18.dp) {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.secondary, modifier = Modifier.size(16.dp))
                        Text("AI Summary", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Spacer(Modifier.height(8.dp))
                    summary!!.forEach { bullet ->
                        Row(Modifier.padding(vertical = 3.dp)) {
                            Text("•  ", style = MaterialTheme.typography.bodyMedium, color = palette.primary)
                            Text(bullet, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            GlassGradientButton(
                text = "Save Note",
                onClick = {
                    val tagList = tags.split(",").map { it.trim() }.filter { it.isNotBlank() }
                    viewModel.updateNote(
                        note.copy(title = title.trim().ifBlank { "Untitled note" }, content = content.trim(), tags = tagList, isPinned = pinned)
                    )
                    onDismiss()
                },
                enabled = title.isNotBlank() || content.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            GlassOutlineButton(
                text = "Delete Note",
                onClick = { viewModel.deleteNote(note); onDismiss() },
                modifier = Modifier.fillMaxWidth(),
                icon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = Coral, modifier = Modifier.size(17.dp)) }
            )
        }
    }
}
