package com.auraflow.ui.theme

import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldColors
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.auraflow.data.local.DateKeys
import java.text.SimpleDateFormat
import java.util.Locale

/** Deep midnight gradient canvas with luminous drifting orbs behind all frosted surfaces. */
@Composable
fun AmbientBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalAccentPalette.current
    val glass = LocalGlassConfig.current
    val transition = rememberInfiniteTransition(label = "ambient-drift")
    val driftA by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(13_000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "driftA"
    )
    val driftB by transition.animateFloat(
        initialValue = 1f, targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(17_000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "driftB"
    )

    Box(
        modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(CanvasTop, CanvasMid, CanvasBottom))
        )
    ) {
        val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && glass.enabled) {
            Modifier.blur(radiusX = (26f + glass.intensity * 42f).dp, radiusY = (26f + glass.intensity * 42f).dp)
        } else Modifier

        Box(Modifier.matchParentSize().then(blurModifier)) {
            Box(
                Modifier.size(360.dp)
                    .offset(x = (-95 + driftA * 55).dp, y = (-120 + driftB * 40).dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(palette.glow.copy(alpha = 0.46f), palette.glow.copy(alpha = 0f))
                        )
                    )
            )
            Box(
                Modifier.size(400.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = (110 - driftB * 60).dp, y = (-140 + driftA * 45).dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFF7C3AED).copy(alpha = 0.36f), Color(0xFF7C3AED).copy(alpha = 0f))
                        )
                    )
            )
            Box(
                Modifier.size(380.dp)
                    .align(Alignment.BottomCenter)
                    .offset(x = (driftB - 0.5f) * 120f.dp, y = (150 - driftA * 50).dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(AuroraIndigo.copy(alpha = 0.38f), AuroraIndigo.copy(alpha = 0f))
                        )
                    )
            )
        }

        // Smooth translucent scrim fallback on pre-Android 12 devices where RenderEffect blur is absent.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.045f), Color.White.copy(alpha = 0.015f))
                    )
                )
            )
        }

        content()
    }
}

/** Translucent frosted surface with a luminous diagonal gradient hairline border. */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    alpha: Float = 0.11f,
    borderTopAlpha: Float = 0.28f,
    borderBottomAlpha: Float = 0.05f,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalGlassConfig.current
    val fillAlpha = (alpha * (0.75f + glass.intensity * 0.45f)).coerceIn(0.05f, 0.26f)
    val border = Brush.linearGradient(
        colors = listOf(Color.White.copy(borderTopAlpha), Color.White.copy(borderBottomAlpha)),
        start = Offset.Zero,
        end = Offset(1000f, 1000f)
    )
    Column(
        modifier
            .clip(shape)
            .background(Color.White.copy(alpha = fillAlpha))
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.05f), Color.Transparent)))
            .border(1.dp, border, shape)
    ) {
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = 22.dp,
    alpha: Float = 0.11f,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val clickModifier = if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
    GlassSurface(
        modifier = modifier.then(clickModifier),
        shape = RoundedCornerShape(cornerRadius),
        alpha = alpha
    ) {
        Column(Modifier.fillMaxWidth().padding(contentPadding), content = content)
    }
}

@Composable
fun GlassGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val palette = LocalAccentPalette.current
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .height(52.dp)
            .clip(shape)
            .background(
                if (enabled) Brush.horizontalGradient(listOf(palette.primary, palette.secondary))
                else Brush.horizontalGradient(listOf(Color.White.copy(0.14f), Color.White.copy(0.09f)))
            )
            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)), shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (leadingIcon != null) leadingIcon()
            Text(
                text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (enabled) CanvasTop else TextSecondary
            )
        }
    }
}

@Composable
fun GlassOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier
            .height(46.dp)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.20f), shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            icon()
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
    }
}

@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.09f))
            .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun GlassChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = LocalAccentPalette.current.primary,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier
            .clip(shape)
            .background(if (selected) accentColor.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.07f))
            .border(
                1.dp,
                if (selected) accentColor.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.16f),
                shape
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (leadingIcon != null) leadingIcon()
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) TextPrimary else TextSecondary,
            maxLines = 1
        )
    }
}

@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 5,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    val palette = LocalAccentPalette.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label, style = MaterialTheme.typography.bodySmall) },
        placeholder = placeholder?.let { { Text(it, color = TextMuted) } },
        singleLine = singleLine,
        maxLines = maxLines,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldColors(
            textColor = TextPrimary,
            placeholderColor = TextMuted,
            focusedBorderColor = palette.primary.copy(alpha = 0.8f),
            unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
            disabledBorderColor = Color.White.copy(alpha = 0.10f),
            errorBorderColor = Coral,
            containerColor = Color.White.copy(alpha = 0.07f),
            focusedContainerColor = Color.White.copy(alpha = 0.10f),
            cursorColor = palette.primary,
            focusedLabelColor = palette.primary,
            unfocusedLabelColor = TextSecondary,
            trailingIconColor = TextSecondary,
            leadingIconColor = TextSecondary
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FrostedSheet(
    onDismiss: () -> Unit,
    title: String? = null,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        scrimColor = Color.Black.copy(alpha = 0.62f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                Modifier.padding(vertical = 12.dp)
                    .size(width = 46.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.32f))
            )
        }
    ) {
        GlassSurface(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            alpha = 0.16f,
            borderTopAlpha = 0.34f
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                if (title != null) {
                    Text(title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    if (subtitle != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Spacer(Modifier.height(16.dp))
                }
                content()
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
fun CircularProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 104.dp,
    centerLabel: String,
    centerSubLabel: String? = null
) {
    val palette = LocalAccentPalette.current
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 9.dp.toPx()
            drawArc(
                color = Color.White.copy(alpha = 0.12f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            val sweep = 360f * progress.coerceIn(0f, 1f)
            if (sweep > 1f) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(palette.primary, palette.secondary, palette.primary)),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(centerLabel, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            if (centerSubLabel != null) {
                Text(centerSubLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {}
) {
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        if (actionLabel != null) {
            Text(
                actionLabel,
                style = MaterialTheme.typography.labelMedium,
                color = LocalAccentPalette.current.primary,
                modifier = Modifier.clickable(role = Role.Button, onClick = onAction)
            )
        }
    }
}

@Composable
fun EmptyGlassState(
    emoji: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {}
) {
    GlassCard(modifier.fillMaxWidth(), contentPadding = PaddingValues(24.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(emoji, style = MaterialTheme.typography.displayMedium)
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.titleLarge, color = TextPrimary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, textAlign = TextAlign.Center)
            if (actionLabel != null) {
                Spacer(Modifier.height(16.dp))
                GlassOutlineButton(actionLabel, onAction)
            }
        }
    }
}

/** Subtle frosted shimmer used while Room/AI data loads. */
@Composable
fun GlassLoadingCard(
    modifier: Modifier = Modifier,
    height: Dp = 96.dp
) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.06f, targetValue = 0.18f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "shimmerAlpha"
    )
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = alpha))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
    )
}

object CurrencyFormatter {
    fun symbol(code: String): String = when (code.uppercase(Locale.US)) {
        "USD" -> "$"
        "PKR" -> "Rs "
        "EUR" -> "€"
        "GBP" -> "£"
        else -> "$code "
    }

    fun format(amount: Double, code: String): String {
        val abs = kotlin.math.abs(amount)
        val formatted = String.format(Locale.US, "%,.2f", abs)
            .let { if (it.endsWith(".00")) it.dropLast(3) else it }
        return "${if (amount < 0) "-" else ""}${symbol(code)}$formatted"
    }
}

private val timeFormat = SimpleDateFormat("h:mm a", Locale.US)

fun relativeDueLabel(dueAt: Long): String {
    val key = DateKeys.key(dueAt)
    val day = when (key) {
        DateKeys.today() -> "Today"
        DateKeys.daysAgo(-1) -> "Tomorrow"
        DateKeys.daysAgo(1) -> "Yesterday"
        else -> SimpleDateFormat("EEE, MMM d", Locale.US).format(java.util.Date(dueAt))
    }
    return "$day · ${timeFormat.format(java.util.Date(dueAt))}"
}
