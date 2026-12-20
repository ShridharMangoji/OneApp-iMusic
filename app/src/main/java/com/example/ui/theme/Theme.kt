package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.domain.model.ThemePreference

data class IMusicExtras(
    val accentPink: Color = AccentPink,
    val accentPurple: Color = AccentPurple,
    val accentCyan: Color = AccentCyan,
    val success: Color = AccentEmerald,
    val cardBg: Color = BgCard,
    val cardElevated: Color = BgCardElevated,
    val secondaryBg: Color = BgSecondary,
    val isDark: Boolean = true,
    val animationsEnabled: Boolean = true,
    val albumArtBackdrop: Boolean = true
)

val LocalIMusicExtras = staticCompositionLocalOf { IMusicExtras() }

val IMusicShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun IMusicTheme(
    themePreference: ThemePreference = ThemePreference.DARK,
    accentOption: AccentThemeOption = AccentThemeOption.NEON_PINK,
    animationsEnabled: Boolean = true,
    albumArtBackdrop: Boolean = true,
    content: @Composable () -> Unit
) {
    val useDark = when (themePreference) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = accentOption.primary,
            onPrimary = Color.White,
            primaryContainer = BgCardElevated,
            onPrimaryContainer = Color.White,
            secondary = accentOption.secondary,
            onSecondary = Color.White,
            secondaryContainer = BgSecondary,
            onSecondaryContainer = TextPrimary,
            tertiary = accentOption.tertiary,
            onTertiary = BgMidnight,
            background = BgMidnight,
            onBackground = TextPrimary,
            surface = BgSecondary,
            onSurface = TextPrimary,
            surfaceVariant = BgCard,
            onSurfaceVariant = TextSecondary,
            outline = DividerDark,
            error = AccentRed,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = accentOption.primary,
            onPrimary = Color.White,
            primaryContainer = LightCard,
            onPrimaryContainer = LightTextPrimary,
            secondary = accentOption.secondary,
            onSecondary = Color.White,
            secondaryContainer = LightCard,
            onSecondaryContainer = LightTextPrimary,
            tertiary = accentOption.tertiary,
            onTertiary = Color.White,
            background = LightBg,
            onBackground = LightTextPrimary,
            surface = LightSurface,
            onSurface = LightTextPrimary,
            surfaceVariant = LightCard,
            onSurfaceVariant = LightTextSecondary,
            outline = LightDivider,
            error = AccentRed,
            onError = Color.White
        )
    }

    val extras = IMusicExtras(
        accentPink = accentOption.primary,
        accentPurple = accentOption.secondary,
        accentCyan = accentOption.tertiary,
        success = AccentEmerald,
        cardBg = if (useDark) BgCard else LightSurface,
        cardElevated = if (useDark) BgCardElevated else LightCard,
        secondaryBg = if (useDark) BgSecondary else LightCard,
        isDark = useDark,
        animationsEnabled = animationsEnabled,
        albumArtBackdrop = albumArtBackdrop
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useDark
                controller.isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    CompositionLocalProvider(LocalIMusicExtras provides extras) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = IMusicTypography,
            shapes = IMusicShapes,
            content = content
        )
    }
}
