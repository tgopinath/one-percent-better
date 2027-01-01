package com.onepercent.app.widget

import com.baniantree.lang.tr
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.color.ColorProvider
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

/** Widget palette with day and night values, so it follows the system light/dark theme. */
object WColors {
    // Base colours match res/values(-night)/colors.xml widget_* (used by the picker previews).
    val background = dn(0xFFFFFFFF, 0xFF1B1B29)
    val surface = dn(0xFFF4F3FA, 0xFF252536)
    val text = dn(0xFF191927, 0xFFFFFFFF)
    val textSecondary = dn(0xFF6B6B80, 0xFFA6A6BA)
    val primary = dn(0xFF6C63FF, 0xFFA78BFA)
    val onPrimary = dn(0xFFFFFFFF, 0xFF11111B)
    val track = dn(0xFFE6E4F5, 0xFF34344A)
    val outline = dn(0xFFC9C7DA, 0xFF4A4A62)
    val flame = dn(0xFFF59E0B, 0xFFFBBF24)
    val success = dn(0xFF20B486, 0xFF34D399)
    val shield = dn(0xFF1F8F84, 0xFF4DB6AC)

    private fun dn(day: Long, night: Long): ColorProvider = ColorProvider(day = Color(day), night = Color(night))

    /** A habit's own colour, slightly lifted in dark mode so it stays readable. */
    fun habit(argb: Long): ColorProvider {
        val c = Color(argb)
        val lifted = Color(
            red = c.red + (1f - c.red) * 0.25f,
            green = c.green + (1f - c.green) * 0.25f,
            blue = c.blue + (1f - c.blue) * 0.25f,
        )
        return ColorProvider(day = c, night = lifted)
    }
}

fun wText(size: TextUnit, color: ColorProvider = WColors.text, weight: FontWeight = FontWeight.Normal) =
    TextStyle(color = color, fontSize = size, fontWeight = weight)

val TitleStyle get() = wText(15.sp, weight = FontWeight.Bold)
val BodyStyle get() = wText(13.sp, weight = FontWeight.Medium)
val CaptionStyle get() = wText(11.sp, WColors.textSecondary)

@Composable
fun WIcon(res: Int, tint: ColorProvider, size: Dp, description: String? = null, modifier: GlanceModifier = GlanceModifier) {
    Image(ImageProvider(res), contentDescription = tr(description), colorFilter = ColorFilter.tint(tint), modifier = modifier.size(size))
}

fun streakLabel(n: Int, weekly: Boolean): String = if (weekly) "${n}w" else "$n"

val WidgetPadding = 14.dp
