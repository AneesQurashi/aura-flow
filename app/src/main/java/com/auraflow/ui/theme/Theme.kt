package com.auraflow.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.auraflow.data.preferences.AppSettings

val LocalAccentPalette = staticCompositionLocalOf { AccentPalette.AuroraCyanPalette }
val LocalGlassConfig = staticCompositionLocalOf { GlassConfig() }

@Composable
fun AuraFlowTheme(
    settings: AppSettings = AppSettings(),
    content: @Composable () -> Unit
) {
    val palette = AccentPalette.fromKey(settings.accent)
    val glass = GlassConfig(enabled = settings.blurEnabled, intensity = settings.blurIntensity)
    val scheme = darkColorScheme(
        primary = palette.primary,
        onPrimary = CanvasTop,
        secondary = palette.secondary,
        onSecondary = TextPrimary,
        tertiary = Emerald,
        background = CanvasTop,
        onBackground = TextPrimary,
        surface = Color(0xFF1A2342),
        onSurface = TextPrimary,
        surfaceVariant = Color(0xFF222C4E),
        onSurfaceVariant = TextSecondary,
        outline = Color.White.copy(alpha = 0.18f),
        error = Coral,
        onError = CanvasTop
    )
    CompositionLocalProvider(
        LocalAccentPalette provides palette,
        LocalGlassConfig provides glass
    ) {
        MaterialTheme(colorScheme = scheme, typography = AuraTypography, content = content)
    }
}
