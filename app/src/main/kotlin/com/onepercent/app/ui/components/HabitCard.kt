package com.onepercent.app.ui.components

import com.baniantree.lang.tr
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocalFireDepartment
import com.baniantree.lang.Icon
import androidx.compose.material3.MaterialTheme
import com.baniantree.lang.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.onepercent.app.ui.common.habitIcon
import com.onepercent.app.ui.common.pretty
import com.onepercent.designsystem.component.OpCard
import com.onepercent.designsystem.component.ProgressBar
import com.onepercent.designsystem.theme.OnePercentTheme
import com.onepercent.designsystem.theme.Spacing
import com.onepercent.domain.logic.Streak
import com.onepercent.domain.model.Frequency
import com.onepercent.domain.model.Habit

data class HabitRow(
    val habit: Habit,
    val done: Boolean,
    val streak: Streak,
    /** For flexible habits: completions this week. */
    val weekCount: Int = 0,
    /** Habit strength 0..100, shown in the habit list. Null hides it. */
    val strength: Int? = null,
)

@Composable
fun HabitCard(row: HabitRow, onToggle: () -> Unit, onOpen: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val h = row.habit
    val accent = Color(h.color)
    val haptics = LocalHapticFeedback.current
    OpCard(modifier.fillMaxWidth(), onClick = onOpen, padding = androidx.compose.foundation.layout.PaddingValues(Spacing.sm)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(accent.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                Icon(habitIcon(h.icon), null, tint = accent)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    h.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    textDecoration = if (row.done) TextDecoration.LineThrough else null,
                    color = if (row.done) OnePercentTheme.colors.textSecondary else MaterialTheme.colorScheme.onSurface,
                )
                val f = h.frequency
                val meta = buildList {
                    add(h.category.label)
                    h.reminderTime?.let { add(it.pretty()) }
                    if (f is Frequency.TimesPerWeek) add("${row.weekCount}/${f.times} this week")
                }.joinToString(" · ")
                Text(meta, style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                row.strength?.let { pct ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = tr("Habit strength $pct percent") },
                    ) {
                        ProgressBar(pct / 100f, Modifier.width(72.dp), color = accent, height = 5.dp)
                        Text("$pct% strong", style = MaterialTheme.typography.labelSmall, color = OnePercentTheme.colors.textSecondary)
                    }
                }
            }
            if (row.streak.current > 0) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.LocalFireDepartment, null, tint = OnePercentTheme.colors.warning, modifier = Modifier.size(16.dp))
                    Text("${row.streak.current}${if (row.streak.unit == Streak.Unit.WEEKS) "w" else ""}", style = MaterialTheme.typography.labelMedium)
                }
            }
            CompletionCheck(row.done, accent, enabled, h.title) {
                haptics.performHapticFeedback(if (row.done) HapticFeedbackType.TextHandleMove else HapticFeedbackType.LongPress)
                onToggle()
            }
        }
    }
}

@Composable
fun CompletionCheck(done: Boolean, color: Color, enabled: Boolean, label: String, onClick: () -> Unit) {
    val bg by animateColorAsState(if (done) color else Color.Transparent, label = "checkBg")
    val scale by animateFloatAsState(if (done) 1f else 0.92f, spring(dampingRatio = 0.35f, stiffness = 500f), label = "checkScale")
    Box(
        Modifier.size(40.dp).scale(scale).clip(CircleShape).background(bg)
            .border(2.dp, if (done) color else MaterialTheme.colorScheme.outline, CircleShape)
            .clickable(enabled = enabled, role = Role.Checkbox, onClick = onClick)
            .semantics { contentDescription = tr(label); stateDescription = tr(if (done) "Done" else "Not done") },
        contentAlignment = Alignment.Center,
    ) {
        if (done) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(22.dp))
    }
}
