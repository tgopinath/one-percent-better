package com.onepercent.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

/** 8dp spacing system. */
object Spacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
    val xxl = 48.dp
    /** Side gutter for screens. */
    val gutter = 20.dp
}

val OnePercentShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun OnePercentTheme(
    mode: ThemeMode = ThemeMode.SYSTEM,
    accent: Accent = Accent.VIOLET,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val primary = if (dark) accent.dark else accent.light
    val scheme = if (dark) darkColorScheme(
        primary = primary,
        onPrimary = Palette.DarkBackground,
        primaryContainer = lerp(Palette.DarkSurface, primary, 0.22f),
        onPrimaryContainer = Palette.DarkText,
        secondary = accent.secondary,
        onSecondary = Palette.DarkBackground,
        secondaryContainer = lerp(Palette.DarkSurface, accent.secondary, 0.18f),
        onSecondaryContainer = Palette.DarkText,
        background = Palette.DarkBackground,
        onBackground = Palette.DarkText,
        surface = Palette.DarkSurface,
        onSurface = Palette.DarkText,
        surfaceVariant = Color(0xFF252536),
        onSurfaceVariant = Palette.DarkTextSecondary,
        surfaceContainer = Palette.DarkSurface,
        surfaceContainerHigh = Color(0xFF23233A),
        surfaceContainerLow = Color(0xFF161622),
        outline = Color(0xFF34344A),
        outlineVariant = Color(0xFF2A2A3D),
        error = Palette.Error,
        onError = Color.White,
    ) else lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = lerp(Color.White, primary, 0.12f),
        onPrimaryContainer = Palette.TextPrimary,
        secondary = accent.secondary,
        onSecondary = Color.White,
        secondaryContainer = lerp(Color.White, accent.secondary, 0.16f),
        onSecondaryContainer = Palette.TextPrimary,
        background = Palette.Background,
        onBackground = Palette.TextPrimary,
        surface = Palette.Surface,
        onSurface = Palette.TextPrimary,
        surfaceVariant = Color(0xFFF1F0F8),
        onSurfaceVariant = Palette.TextSecondary,
        surfaceContainer = Palette.Surface,
        surfaceContainerHigh = Color(0xFFF4F3FA),
        surfaceContainerLow = Palette.Background,
        outline = Color(0xFFD9D8E6),
        outlineVariant = Color(0xFFEDEDF5),
        error = Palette.Error,
        onError = Color.White,
    )
    val ext = ExtendedColors(
        success = Palette.Success,
        warning = Palette.Warning,
        textSecondary = if (dark) Palette.DarkTextSecondary else Palette.TextSecondary,
        track = if (dark) Color(0xFF2A2A3D) else Color(0xFFECEBF8),
        cardBorder = if (dark) Color(0xFF26263A) else Color(0xFFEFEFF6),
        heat = (0..4).map { i -> lerp(if (dark) Color(0xFF242436) else Color(0xFFEDECF7), primary, i / 4f) },
    )
    CompositionLocalProvider(LocalExtendedColors provides ext) {
        MaterialTheme(colorScheme = scheme, typography = OnePercentTypography, shapes = OnePercentShapes, content = content)
    }
}

object OnePercentTheme {
    val colors: ExtendedColors
        @Composable @ReadOnlyComposable get() = LocalExtendedColors.current
}
