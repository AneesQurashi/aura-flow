package com.auraflow.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.auraflow.BuildConfig
import com.auraflow.data.preferences.AppSettings
import com.auraflow.ui.AuraViewModel
import com.auraflow.ui.AuthUiState
import com.auraflow.ui.AuthViewModel
import com.auraflow.ui.theme.AccentPalette
import com.auraflow.ui.theme.CanvasTop
import com.auraflow.ui.theme.Coral
import com.auraflow.ui.theme.GlassCard
import com.auraflow.ui.theme.GlassChip
import com.auraflow.ui.theme.GlassOutlineButton
import com.auraflow.ui.theme.LocalAccentPalette
import com.auraflow.ui.theme.TextPrimary
import com.auraflow.ui.theme.TextSecondary

private val currencies = listOf("USD", "PKR", "EUR", "GBP")

@Composable
fun SettingsScreen(
    ui: com.auraflow.ui.AuraUiState,
    authUi: AuthUiState,
    viewModel: AuraViewModel,
    authViewModel: AuthViewModel,
    onBack: () -> Unit,
    onSignedOut: () -> Unit
) {
    var confirmClear by remember { mutableStateOf(false) }
    val palette = LocalAccentPalette.current
    val settings = ui.settings
    val isGuest = settings.authMode != "FIREBASE"
    val displayIdentity = settings.userEmail.ifBlank { "Offline Guest Mode" }
    val liveGemini = BuildConfig.GEMINI_API_KEY.isNotBlank() &&
        !BuildConfig.GEMINI_API_KEY.equals("YOUR_GEMINI_API_KEY", ignoreCase = true)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .clickable(role = Role.Button, onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Text("Profile & Settings", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            }
        }

        // Account status
        item {
            GlassCard(cornerRadius = 24.dp, alpha = 0.13f, contentPadding = PaddingValues(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(palette.primary, palette.secondary))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AccountCircle, contentDescription = null, tint = CanvasTop, modifier = Modifier.size(30.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (isGuest) "Guest Mode" else "Signed In",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(displayIdentity, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, maxLines = 1)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (isGuest) "All data stays on this device" else "Firebase Authentication active",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.primary
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                if (isGuest) {
                    GlassOutlineButton(
                        text = "Sign In / Create Account",
                        onClick = { authViewModel.signOut { onSignedOut() } },
                        modifier = Modifier.fillMaxWidth(),
                        icon = { Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(17.dp)) }
                    )
                } else {
                    GlassOutlineButton(
                        text = if (authUi.isLoading) "Signing out…" else "Sign Out",
                        onClick = { authViewModel.signOut { onSignedOut() } },
                        enabled = !authUi.isLoading,
                        modifier = Modifier.fillMaxWidth(),
                        icon = { Icon(Icons.Rounded.Logout, contentDescription = null, tint = Coral, modifier = Modifier.size(17.dp)) }
                    )
                }
            }
        }

        // Currency
        item {
            GlassCard(cornerRadius = 20.dp, alpha = 0.10f) {
                Text("Currency", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text("Used across expenses, dashboard, and AI insights", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    currencies.forEach { code ->
                        GlassChip(text = code, selected = settings.currency == code, onClick = { viewModel.setCurrency(code) })
                    }
                }
            }
        }

        // Glass appearance
        item {
            GlassCard(cornerRadius = 20.dp, alpha = 0.10f) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("Glass Blur", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text("Ambient orb blur & frosted intensity", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Switch(
                        checked = settings.blurEnabled,
                        onCheckedChange = { viewModel.setBlurEnabled(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CanvasTop,
                            checkedTrackColor = palette.primary,
                            uncheckedTrackColor = Color.White.copy(alpha = 0.18f)
                        )
                    )
                }
                Spacer(Modifier.height(8.dp))
                Slider(
                    value = settings.blurIntensity,
                    onValueChange = { viewModel.setBlurIntensity(it) },
                    valueRange = 0f..1f,
                    steps = 4,
                    enabled = settings.blurEnabled
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Subtle", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Text("${(settings.blurIntensity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = palette.primary)
                    Text("Luminous", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
        }

        // Accent palette
        item {
            GlassCard(cornerRadius = 20.dp, alpha = 0.10f) {
                Text("Accent Palette", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text("Tints gradients, highlights, and controls", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccentPalette.all.forEach { option ->
                        val selected = settings.accent == option.key
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) option.primary.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.05f))
                                .clickable(role = Role.Button, onClick = { viewModel.setAccent(option.key) })
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Brush.horizontalGradient(listOf(option.primary, option.secondary)))
                            )
                            Text(option.label, style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                            if (selected) Text("Active", style = MaterialTheme.typography.labelMedium, color = option.primary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Data management
        item {
            GlassCard(cornerRadius = 20.dp, alpha = 0.10f) {
                Text("Local Data", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Room database: ${ui.snapshot.tasks.size} tasks · ${ui.snapshot.habits.size} habits · " +
                        "${ui.snapshot.expenses.size} expenses · ${ui.snapshot.notes.size} notes",
                    style = MaterialTheme.typography.bodySmall, color = TextSecondary
                )
                Spacer(Modifier.height(14.dp))
                GlassOutlineButton(
                    text = "Clear Sample Data",
                    onClick = { confirmClear = true },
                    modifier = Modifier.fillMaxWidth(),
                    icon = { Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = Coral, modifier = Modifier.size(17.dp)) }
                )
                Spacer(Modifier.height(10.dp))
                GlassOutlineButton(
                    text = "Restore Sample Data",
                    onClick = { viewModel.restoreSampleData() },
                    modifier = Modifier.fillMaxWidth(),
                    icon = { Icon(Icons.Rounded.Restore, contentDescription = null, tint = palette.primary, modifier = Modifier.size(17.dp)) }
                )
            }
        }

        item {
            GlassCard(cornerRadius = 18.dp, alpha = 0.08f, contentPadding = PaddingValues(14.dp)) {
                Text("AuraFlow 1.0.0", style = MaterialTheme.typography.labelMedium, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Offline-first · ${if (liveGemini) "Gemini API connected" else "Gemini demo mode (add GEMINI_API_KEY in local.properties)"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            shape = RoundedCornerShape(22.dp),
            containerColor = Color(0xFF182242),
            title = { Text("Clear all local data?", color = TextPrimary, style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "This deletes every task, habit, completion log, expense, and note from AuraFlow's Room database. " +
                        "You can restore the sample set afterward.",
                    color = TextSecondary, style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.clearAllData(); confirmClear = false }) {
                    Text("Clear everything", color = Coral)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}
