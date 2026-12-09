package com.onepercent.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * The 1% Better mark: three rising steps that end in an upward arrow, on a violet tile.
 * Same geometry as the launcher icon.
 */
@Composable
fun LogoMark(modifier: Modifier = Modifier, size: Dp = 72.dp) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    Box(
        modifier.size(size).clip(RoundedCornerShape(size * 0.28f)).background(Brush.linearGradient(listOf(secondary, primary))),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size * 0.62f)) {
            val w = this.size.width
            val h = this.size.height
            val stroke = Stroke(w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val p = Path().apply {
                moveTo(w * 0.08f, h * 0.86f)
                lineTo(w * 0.36f, h * 0.86f)
                lineTo(w * 0.36f, h * 0.60f)
                lineTo(w * 0.62f, h * 0.60f)
                lineTo(w * 0.62f, h * 0.34f)
                lineTo(w * 0.86f, h * 0.10f)
            }
            drawPath(p, Color.White, style = stroke)
            val head = Path().apply {
                moveTo(w * 0.58f, h * 0.10f)
                lineTo(w * 0.86f, h * 0.10f)
                lineTo(w * 0.86f, h * 0.38f)
            }
            drawPath(head, Color.White, style = stroke)
        }
    }
}

/** Achievement medal: a colored disc with an icon. Locked medals render muted. */
@Composable
fun Medal(icon: ImageVector, color: Color, unlocked: Boolean, modifier: Modifier = Modifier, size: Dp = 64.dp) {
    Box(
        modifier.size(size).clip(CircleShape)
            .background(if (unlocked) Brush.linearGradient(listOf(color.copy(alpha = 0.75f), color)) else Brush.linearGradient(listOf(Color(0x22808090), Color(0x33808090))))
            .alpha(if (unlocked) 1f else 0.55f),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = if (unlocked) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(size * 0.46f))
    }
}

/** A short confetti burst used when something is unlocked. Plays once per [key]. */
@Composable
fun ConfettiBurst(key: Any, modifier: Modifier = Modifier) {
    val progress = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { progress.animateTo(1f, tween(1600)) }
    val colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary, Color(0xFF20B486), Color(0xFFF5A623), Color(0xFFEC6FAE))
    val pieces = remember(key) {
        val r = Random(key.hashCode())
        List(48) { Triple(r.nextFloat() * 360f, 0.4f + r.nextFloat() * 0.6f, r.nextInt(colors.size)) }
    }
    Canvas(modifier.fillMaxSize()) {
        val t = progress.value
        if (t >= 1f) return@Canvas
        val center = Offset(size.width / 2, size.height * 0.35f)
        val maxR = size.minDimension * 0.7f
        pieces.forEach { (angle, speed, ci) ->
            val rad = Math.toRadians(angle.toDouble())
            val dist = maxR * speed * t
            val gravity = size.height * 0.4f * t * t
            val pos = Offset(center.x + (cos(rad) * dist).toFloat(), center.y + (sin(rad) * dist).toFloat() + gravity)
            rotate(angle + t * 720f, pos) {
                drawRect(colors[ci].copy(alpha = 1f - t), topLeft = Offset(pos.x - 6f, pos.y - 3f), size = androidx.compose.ui.geometry.Size(12f, 6f))
            }
        }
    }
}
