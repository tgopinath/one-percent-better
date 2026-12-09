package com.onepercent.app.ui.screens.entry

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.onepercent.designsystem.component.LogoMark
import com.onepercent.designsystem.component.PrimaryButton
import com.onepercent.designsystem.component.SecondaryButton
import com.onepercent.designsystem.theme.OnePercentTheme
import com.onepercent.designsystem.theme.Spacing

@Composable
fun WelcomeScreen(onGetStarted: () -> Unit, onSignIn: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding().padding(horizontal = Spacing.gutter, vertical = Spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(0.4f))
        GrowthIllustration(Modifier.fillMaxWidth().widthIn(max = 360.dp).aspectRatio(1.2f))
        Spacer(Modifier.weight(0.3f))
        LogoMark(size = 56.dp)
        Text("Small steps.\nExtraordinary results.", style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center, modifier = Modifier.padding(top = Spacing.md))
        Text(
            "Get 1% better every day. Build habits, reflect, and watch tiny wins add up — without guilt on the days you miss.",
            style = MaterialTheme.typography.bodyLarge, color = OnePercentTheme.colors.textSecondary, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = Spacing.sm),
        )
        Spacer(Modifier.weight(0.5f))
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            PrimaryButton("Get started", onGetStarted, Modifier.fillMaxWidth())
            SecondaryButton("I already have an account", onSignIn, Modifier.fillMaxWidth())
        }
    }
}

/** 1.01^365 ≈ 37.8 — the compounding curve that inspires the app, drawn with growing dots. */
@Composable
private fun GrowthIllustration(modifier: Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val track = OnePercentTheme.colors.track
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            drawRoundRect(Brush.verticalGradient(listOf(track.copy(alpha = 0.6f), track.copy(alpha = 0.1f))), cornerRadius = androidx.compose.ui.geometry.CornerRadius(48f), size = Size(w, h))
            val n = 14
            for (i in 0 until n) {
                val t = i / (n - 1f)
                val growth = (Math.pow(1.01, (t * 365).toDouble()) - 1) / (Math.pow(1.01, 365.0) - 1)
                val x = w * (0.1f + 0.8f * t)
                val y = h * (0.85f - 0.7f * growth.toFloat())
                drawCircle(if (i == n - 1) primary else secondary.copy(alpha = 0.35f + 0.6f * t), radius = 6f + 14f * t, center = Offset(x, y))
            }
            drawLine(primary.copy(alpha = 0.25f), Offset(w * 0.1f, h * 0.85f), Offset(w * 0.9f, h * 0.85f), 4f, StrokeCap.Round)
            drawArc(primary.copy(alpha = 0.12f), 200f, 140f, false, Offset(w * 0.55f, h * 0.05f), Size(w * 0.4f, w * 0.4f), style = Stroke(10f, cap = StrokeCap.Round))
        }
    }
}
