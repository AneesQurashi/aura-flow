package com.auraflow.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auraflow.ui.AuthViewModel
import com.auraflow.ui.theme.CanvasTop
import com.auraflow.ui.theme.GlassCard
import com.auraflow.ui.theme.GlassGradientButton
import com.auraflow.ui.theme.GlassOutlineButton
import com.auraflow.ui.theme.GlassTextField
import com.auraflow.ui.theme.LocalAccentPalette
import com.auraflow.ui.theme.TextPrimary
import com.auraflow.ui.theme.TextSecondary

@Composable
fun AuthScreen(
    viewModel: AuthViewModel,
    onAuthenticated: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var isSignUp by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var resetDialogOpen by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }
    val palette = LocalAccentPalette.current

    LaunchedEffect(state.isAuthenticated) {
        if (state.isAuthenticated) onAuthenticated()
    }

    LaunchedEffect(state.notice?.id) {
        state.notice?.let { snackbarHostState.showSnackbar(it.message) }
    }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                androidx.compose.ui.graphics.Brush.horizontalGradient(
                                    listOf(palette.primary, palette.secondary)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CanvasTop, modifier = Modifier.size(26.dp))
                    }
                    Text("AuraFlow", style = MaterialTheme.typography.displayMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Your calm, offline-first productivity space",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(28.dp))

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 26.dp,
                    alpha = 0.13f,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(22.dp)
                ) {
                    Row(Modifier.fillMaxWidth()) {
                        listOf(false, true).forEach { signUpMode ->
                            val selected = isSignUp == signUpMode
                            Box(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .run {
                                        if (selected) background(palette.primary.copy(alpha = 0.22f))
                                        else background(Color.White.copy(alpha = 0.04f))
                                    }
                                    .clickable {
                                        isSignUp = signUpMode
                                        validationError = null
                                    }
                                    .padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    if (signUpMode) "Create Account" else "Sign In",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) TextPrimary else TextSecondary,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                            if (!signUpMode) Spacer(Modifier.width(8.dp))
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                    GlassTextField(
                        value = email,
                        onValueChange = { email = it; validationError = null },
                        label = "Email address",
                        placeholder = "you@example.com",
                        leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                    )
                    Spacer(Modifier.height(14.dp))
                    GlassTextField(
                        value = password,
                        onValueChange = { password = it; validationError = null },
                        label = "Password",
                        placeholder = "At least 6 characters",
                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )

                    if (validationError != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = com.auraflow.ui.theme.Coral)
                    }

                    if (!isSignUp) {
                        Spacer(Modifier.height(6.dp))
                        TextButton(
                            onClick = { resetEmail = email; resetDialogOpen = true },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Forgot password?", color = palette.primary, style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    GlassGradientButton(
                        text = if (isSignUp) "Create Account" else "Sign In",
                        onClick = {
                            val emailError = when {
                                email.isBlank() -> "Email is required."
                                !android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> "Enter a valid email address."
                                else -> null
                            }
                            val passError = when {
                                password.isBlank() -> "Password is required."
                                password.length < 6 -> "Password must be at least 6 characters."
                                else -> null
                            }
                            validationError = emailError ?: passError
                            if (validationError == null) {
                                if (isSignUp) viewModel.signUp(email.trim(), password)
                                else viewModel.signIn(email.trim(), password)
                            }
                        },
                        enabled = !state.isLoading,
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = if (state.isLoading) {
                            {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = CanvasTop
                                )
                            }
                        } else null
                    )

                    Spacer(Modifier.height(14.dp))
                    GlassOutlineButton(
                        text = "Continue Offline as Guest",
                        onClick = { viewModel.continueAsGuest() },
                        enabled = !state.isLoading,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (!state.firebaseConfigured) {
                    Spacer(Modifier.height(14.dp))
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        alpha = 0.07f,
                        cornerRadius = 16.dp,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)
                    ) {
                        Text(
                            "Firebase is optional: add app/google-services.json to enable email accounts. " +
                                "All AuraFlow features work fully offline in Guest Mode.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (resetDialogOpen) {
        AlertDialog(
            onDismissRequest = { resetDialogOpen = false },
            shape = RoundedCornerShape(22.dp),
            containerColor = Color(0xFF182242),
            title = { Text("Reset password", color = TextPrimary, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column {
                    Text("Enter your account email and we'll send a reset link.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(12.dp))
                    GlassTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it },
                        label = "Email",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (resetEmail.isBlank()) {
                        validationError = "Enter your email to reset your password."
                    } else {
                        viewModel.resetPassword(resetEmail.trim())
                        resetDialogOpen = false
                    }
                }) { Text("Send link", color = palette.primary) }
            },
            dismissButton = {
                TextButton(onClick = { resetDialogOpen = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}
