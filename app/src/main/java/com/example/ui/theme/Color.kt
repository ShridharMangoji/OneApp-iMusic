package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core iMusic Dark Neon Palette
val BgMidnight = Color(0xFF080B1C)
val BgSecondary = Color(0xFF111832)
val BgCard = Color(0xFF182344)
val BgCardElevated = Color(0xFF202E58)

val AccentPink = Color(0xFFF000A8)
val AccentPurple = Color(0xFF6755FF)
val AccentCyan = Color(0xFF00BFFF)
val AccentEmerald = Color(0xFF25D98B)
val AccentAmber = Color(0xFFFFB020)
val AccentRed = Color(0xFFFF4B6E)

val TextPrimary = Color(0xFFFFFFFF)
val TextSecondary = Color(0xFFA6AEC8)
val TextMuted = Color(0xFF6E7899)

val DividerDark = Color(0xFF26335A)

// Optional Light Palette (when user selects Light Mode in Appearance settings)
val LightBg = Color(0xFFF4F6FC)
val LightSurface = Color(0xFFFFFFFF)
val LightCard = Color(0xFFE9EEFA)
val LightTextPrimary = Color(0xFF0D1328)
val LightTextSecondary = Color(0xFF4A5472)
val LightDivider = Color(0xFFD2DAEE)

// Accent Preset Options
enum class AccentThemeOption(val label: String, val primary: Color, val secondary: Color, val tertiary: Color) {
    NEON_PINK("Neon Pink", AccentPink, AccentPurple, AccentCyan),
    ELECTRIC_VIOLET("Electric Violet", AccentPurple, AccentCyan, AccentPink),
    CYBER_CYAN("Cyber Cyan", AccentCyan, AccentPurple, AccentEmerald),
    EMERALD_PULSE("Emerald Pulse", AccentEmerald, AccentCyan, AccentPurple)
}
