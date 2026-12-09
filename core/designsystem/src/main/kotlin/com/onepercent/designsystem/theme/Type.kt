package com.onepercent.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.onepercent.designsystem.R

val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

private fun style(size: Int, weight: FontWeight, line: Int, spacing: Double = 0.0) =
    TextStyle(fontFamily = Inter, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = spacing.sp)

val OnePercentTypography = Typography(
    displayLarge = style(48, FontWeight.Bold, 56, -1.0),
    displayMedium = style(40, FontWeight.Bold, 48, -0.8),
    displaySmall = style(34, FontWeight.Bold, 40, -0.6),
    headlineLarge = style(30, FontWeight.Bold, 38, -0.5),
    headlineMedium = style(26, FontWeight.Bold, 34, -0.4),
    headlineSmall = style(22, FontWeight.SemiBold, 30, -0.2),
    titleLarge = style(20, FontWeight.SemiBold, 28, -0.2),
    titleMedium = style(16, FontWeight.SemiBold, 24),
    titleSmall = style(14, FontWeight.SemiBold, 20),
    bodyLarge = style(16, FontWeight.Normal, 24),
    bodyMedium = style(14, FontWeight.Normal, 21),
    bodySmall = style(12, FontWeight.Normal, 18),
    labelLarge = style(15, FontWeight.SemiBold, 20),
    labelMedium = style(13, FontWeight.Medium, 18),
    labelSmall = style(11, FontWeight.Medium, 16, 0.3),
)
