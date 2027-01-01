package com.baniantree.lang.widget

import androidx.compose.runtime.Composable
import androidx.glance.GlanceModifier
import androidx.glance.text.TextDefaults
import androidx.glance.text.TextStyle
import com.baniantree.lang.tr
import androidx.glance.text.Text as GlanceText

/** Home-screen widget text in the chosen language. */
@Composable
fun Text(text: String, modifier: GlanceModifier = GlanceModifier, style: TextStyle = TextDefaults.defaultTextStyle, maxLines: Int = Int.MAX_VALUE) =
    GlanceText(tr(text), modifier, style, maxLines)
