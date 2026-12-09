package com.onepercent.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

object Palette {
    val Primary = Color(0xFF6C63FF)
    val Secondary = Color(0xFFA78BFA)
    val Background = Color(0xFFF8F8FC)
    val Surface = Color(0xFFFFFFFF)
    val TextPrimary = Color(0xFF191927)
    val TextSecondary = Color(0xFF77778A)
    val Success = Color(0xFF20B486)
    val Warning = Color(0xFFF5A623)
    val Error = Color(0xFFEF5350)

    val DarkBackground = Color(0xFF11111B)
    val DarkSurface = Color(0xFF1B1B29)
    val DarkPrimary = Color(0xFFA78BFA)
    val DarkText = Color(0xFFFFFFFF)
    val DarkTextSecondary = Color(0xFFA6A6BA)
}

/** Colors Material 3 has no slot for. Read with `OnePercentTheme.colors`. */
@Immutable
data class ExtendedColors(
    val success: Color,
    val warning: Color,
    val textSecondary: Color,
    val track: Color,
    val cardBorder: Color,
    val heat: List<Color>,
)

internal val LocalExtendedColors = staticCompositionLocalOf {
    ExtendedColors(Palette.Success, Palette.Warning, Palette.TextSecondary, Color(0xFFECEBF8), Color(0xFFEDEDF5), emptyList())
}

/** Accent options. Violet is free; the others are premium themes. */
enum class Accent(val label: String, val light: Color, val dark: Color, val secondary: Color, val premium: Boolean) {
    VIOLET("Violet", Palette.Primary, Palette.DarkPrimary, Palette.Secondary, false),
    OCEAN("Ocean", Color(0xFF2F80ED), Color(0xFF7DB4FF), Color(0xFF6FCF97), true),
    FOREST("Forest", Color(0xFF1E9E6A), Color(0xFF5FD3A0), Color(0xFF9AD47E), true),
    SUNSET("Sunset", Color(0xFFE5674A), Color(0xFFFF9A7A), Color(0xFFF5A623), true),
}

enum class ThemeMode { SYSTEM, LIGHT, DARK }
