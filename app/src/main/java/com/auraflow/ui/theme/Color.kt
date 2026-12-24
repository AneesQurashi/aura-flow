package com.auraflow.ui.theme

import androidx.compose.ui.graphics.Color

val CanvasTop = Color(0xFF0B1020)
val CanvasMid = Color(0xFF131B36)
val CanvasBottom = Color(0xFF0E1629)

val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF94A3B8)
val TextMuted = Color(0xFF64748B)

val AuroraCyan = Color(0xFF22D3EE)
val AuroraIndigo = Color(0xFF6366F1)
val MidnightViolet = Color(0xFFA78BFA)
val Emerald = Color(0xFF34D399)
val Coral = Color(0xFFFF7B72)
val Amber = Color(0xFFFBBF24)

data class AccentPalette(
    val key: String,
    val label: String,
    val primary: Color,
    val secondary: Color,
    val glow: Color
) {
    companion object {
        val AuroraCyanPalette = AccentPalette("AURORA_CYAN", "Aurora Cyan", AuroraCyan, AuroraIndigo, Color(0xFF22D3EE))
        val MidnightVioletPalette = AccentPalette("MIDNIGHT_VIOLET", "Midnight Violet", MidnightViolet, AuroraIndigo, Color(0xFFA78BFA))
        val EmeraldMistPalette = AccentPalette("EMERALD_MIST", "Emerald Mist", Emerald, AuroraCyan, Color(0xFF34D399))

        val all = listOf(AuroraCyanPalette, MidnightVioletPalette, EmeraldMistPalette)

        fun fromKey(key: String): AccentPalette = all.firstOrNull { it.key == key } ?: AuroraCyanPalette
    }
}

data class GlassConfig(val enabled: Boolean = true, val intensity: Float = 0.65f)
