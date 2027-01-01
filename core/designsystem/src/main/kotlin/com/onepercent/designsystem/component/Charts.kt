package com.onepercent.designsystem.component

import com.baniantree.lang.tr
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import com.baniantree.lang.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.onepercent.designsystem.theme.OnePercentTheme

/** Animated circular progress ring. [progress] is 0f..1f. */
@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 180.dp,
    stroke: Dp = 16.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    secondColor: Color = MaterialTheme.colorScheme.secondary,
    content: @Composable () -> Unit = {},
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(progress) { anim.animateTo(progress.coerceIn(0f, 1f), tween(900, easing = FastOutSlowInEasing)) }
    val track = OnePercentTheme.colors.track
    Box(modifier.size(size).semantics { contentDescription = tr("${(progress * 100).toInt()} percent") }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val s = stroke.toPx()
            val arcSize = Size(this.size.width - s, this.size.height - s)
            val topLeft = Offset(s / 2, s / 2)
            drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(s, cap = StrokeCap.Round))
            if (anim.value > 0f) drawArc(
                Brush.sweepGradient(listOf(secondColor, color, color)),
                -90f, 360f * anim.value, false, topLeft, arcSize, style = Stroke(s, cap = StrokeCap.Round),
            )
        }
        content()
    }
}

data class BarDatum(val label: String, val value: Float, val highlight: Boolean = false)

/** Compact bar chart (e.g. last 7 days). Values 0f..1f. */
@Composable
fun BarChart(data: List<BarDatum>, modifier: Modifier = Modifier, height: Dp = 120.dp, onBarClick: ((Int) -> Unit)? = null) {
    val track = OnePercentTheme.colors.track
    Row(modifier.fillMaxWidth().height(height), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
        data.forEachIndexed { i, d ->
            val h by animateFloatAsState(d.value.coerceIn(0f, 1f), tween(700, delayMillis = i * 40), label = "bar")
            Column(
                Modifier.weight(1f).fillMaxHeight().then(if (onBarClick != null) Modifier.clickable { onBarClick(i) } else Modifier)
                    .semantics { contentDescription = tr("${d.label}: ${(d.value * 100).toInt()} percent") },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                Box(Modifier.weight(1f).size(width = 18.dp, height = 0.dp).fillMaxHeight().clip(RoundedCornerShape(9.dp)).background(track), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        Modifier.fillMaxWidth().fillMaxHeight(h.coerceAtLeast(0.001f)).clip(RoundedCornerShape(9.dp))
                            .background(if (d.highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary),
                    )
                }
                Text(d.label, style = MaterialTheme.typography.labelSmall, color = if (d.highlight) MaterialTheme.colorScheme.primary else OnePercentTheme.colors.textSecondary)
            }
        }
    }
}

/** A month calendar heatmap. [levels] maps day-of-month (1..n) to 0..4 intensity, -1 = no data. */
@Composable
fun MonthHeatmap(
    daysInMonth: Int,
    firstDayOffset: Int,
    levels: (Int) -> Int,
    modifier: Modifier = Modifier,
    weekdayLabels: List<String> = listOf("M", "T", "W", "T", "F", "S", "S"),
    selectedDay: Int? = null,
    onDayClick: ((Int) -> Unit)? = null,
    /** Days drawn with an outline in [markColor] (e.g. streak-shielded days). */
    marked: (Int) -> Boolean = { false },
    markColor: Color = Color.Unspecified,
) {
    val heat = OnePercentTheme.colors.heat
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            weekdayLabels.forEach { Text(it, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = OnePercentTheme.colors.textSecondary, textAlign = TextAlign.Center) }
        }
        val cells = firstDayOffset + daysInMonth
        val rows = (cells + 6) / 7
        for (r in 0 until rows) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (c in 0 until 7) {
                    val day = r * 7 + c - firstDayOffset + 1
                    if (day in 1..daysInMonth) {
                        val lvl = levels(day)
                        val bg = if (lvl < 0) Color.Transparent else heat.getOrElse(lvl) { heat.last() }
                        val selected = selectedDay == day
                        val isMarked = markColor != Color.Unspecified && marked(day)
                        Box(
                            Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(8.dp)).background(bg)
                                .then(if (lvl < 0) Modifier.background(OnePercentTheme.colors.track.copy(alpha = 0.4f)) else Modifier)
                                .then(if (isMarked) Modifier.border(2.dp, markColor, RoundedCornerShape(8.dp)) else Modifier)
                                .then(if (onDayClick != null) Modifier.clickable { onDayClick(day) } else Modifier)
                                .semantics { contentDescription = tr("Day $day, level $lvl" + if (isMarked) ", shielded" else "") },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "$day",
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    selected -> MaterialTheme.colorScheme.onPrimary
                                    lvl >= 3 -> Color.White
                                    else -> MaterialTheme.colorScheme.onSurface
                                },
                            )
                            if (selected) Box(Modifier.matchParentSizeBorder())
                        }
                    } else {
                        Box(Modifier.weight(1f).aspectRatio(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun Modifier.matchParentSizeBorder(): Modifier = this
    .fillMaxWidth()
    .fillMaxHeight()
    .clip(RoundedCornerShape(8.dp))
    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))

/** Smooth line chart for trends. Values 0f..1f. */
@Composable
fun TrendLine(values: List<Float>, modifier: Modifier = Modifier, height: Dp = 120.dp, color: Color = MaterialTheme.colorScheme.primary) {
    val grid = OnePercentTheme.colors.track
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(values) { reveal.snapTo(0f); reveal.animateTo(1f, tween(900)) }
    Canvas(modifier.fillMaxWidth().height(height)) {
        val w = size.width
        val h = size.height
        for (i in 0..3) drawLine(grid, Offset(0f, h * i / 3f), Offset(w, h * i / 3f), 1.dp.toPx())
        if (values.size < 2) return@Canvas
        val step = w / (values.size - 1)
        val pts = values.mapIndexed { i, v -> Offset(i * step, h - v.coerceIn(0f, 1f) * h) }
        val path = Path().apply {
            moveTo(pts[0].x, pts[0].y)
            for (i in 1 until pts.size) {
                val p0 = pts[i - 1]; val p1 = pts[i]
                val mx = (p0.x + p1.x) / 2
                cubicTo(mx, p0.y, mx, p1.y, p1.x, p1.y)
            }
        }
        val fill = Path().apply { addPath(path); lineTo(pts.last().x, h); lineTo(0f, h); close() }
        clipRect(right = w * reveal.value) {
            drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.25f), Color.Transparent)))
            drawPath(path, color, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

/** Thin linear progress bar with rounded ends. */
@Composable
fun ProgressBar(progress: Float, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary, height: Dp = 8.dp) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), tween(700), label = "pb")
    Box(modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(50)).background(OnePercentTheme.colors.track)) {
        Box(Modifier.fillMaxWidth(p).fillMaxHeight().clip(RoundedCornerShape(50)).background(color))
    }
}
