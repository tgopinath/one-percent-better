package com.onepercent.app.ui.screens.home

import androidx.compose.ui.graphics.Color
import com.onepercent.app.ui.screens.timer.RunningTimerCard
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onepercent.app.ui.common.StateContent
import com.onepercent.app.ui.common.challengeIcon
import com.onepercent.app.ui.common.greeting
import com.onepercent.app.ui.common.pretty
import com.onepercent.app.ui.components.HabitCard
import com.onepercent.designsystem.component.Avatar
import com.onepercent.designsystem.component.BarChart
import com.onepercent.designsystem.component.EmptyState
import com.onepercent.designsystem.component.OpCard
import com.onepercent.designsystem.component.ProgressRing
import com.onepercent.designsystem.component.SectionHeader
import com.onepercent.designsystem.component.Tag
import com.onepercent.designsystem.theme.OnePercentTheme
import com.onepercent.designsystem.theme.Spacing
import com.onepercent.domain.logic.StreakCalculator
import com.onepercent.app.ui.screens.shields.ShieldColor
import com.onepercent.app.ui.screens.shields.shieldIcon
import com.onepercent.domain.model.ChallengeStatus
import java.time.LocalTime

@Composable
fun HomeScreen(
    unread: Int,
    onAddHabit: () -> Unit,
    onOpenHabit: (String) -> Unit,
    onJournal: () -> Unit,
    onChallenge: () -> Unit,
    onProgress: () -> Unit,
    onNotifications: () -> Unit,
    onProfile: () -> Unit,
    contentPadding: PaddingValues,
    onShields: () -> Unit = {},
    onTimer: (String) -> Unit = {},
    vm: HomeViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val timer by vm.timer.collectAsStateWithLifecycle()
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.notificationsAsked() }

    StateContent(state, modifier = Modifier.statusBarsPadding()) { d ->
        LaunchedEffect(d.askNotifications, d.snapshot.habits.isNotEmpty()) {
            if (d.askNotifications && d.snapshot.habits.isNotEmpty() && Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            else if (d.askNotifications && Build.VERSION.SDK_INT < 33) vm.notificationsAsked()
        }
        val s = d.snapshot
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = Spacing.gutter, end = Spacing.gutter, top = contentPadding.calculateTopPadding(), bottom = contentPadding.calculateBottomPadding() + Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            item {
                Row(Modifier.fillMaxWidth().statusBarsPadding().padding(top = Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${greeting(LocalTime.now())}${if (d.name.isNotBlank()) ", ${d.name}" else ""}", style = MaterialTheme.typography.headlineSmall)
                        Text(s.today.pretty(), style = MaterialTheme.typography.bodyMedium, color = OnePercentTheme.colors.textSecondary)
                    }
                    IconButton(onClick = onNotifications) {
                        BadgedBox(badge = { if (unread > 0) Badge { Text(if (unread > 9) "9+" else "$unread") } }) {
                            Icon(Icons.Rounded.Notifications, "Notifications")
                        }
                    }
                    Box(Modifier.clip(CircleShape)) { IconButton(onClick = onProfile) { Avatar(d.name, size = 40.dp) } }
                }
            }

            item { ScoreCard(d, onProgress) }

            timer?.let { t ->
                s.habits.firstOrNull { it.id == t.habitId }?.let { h ->
                    item { RunningTimerCard(t, h.title, Color(h.color), vm::nowMs) { onTimer(h.id) } }
                }
            }

            s.shields.shieldOn(s.today)?.let { shield ->
                item {
                    OpCard(Modifier.fillMaxWidth(), onClick = onShields, color = ShieldColor.copy(alpha = 0.10f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            Icon(shieldIcon(shield.reason), null, tint = ShieldColor)
                            Column(Modifier.weight(1f)) {
                                Text("${shield.name} shield is on", style = MaterialTheme.typography.titleSmall)
                                Text("Until ${shield.end.pretty()}. Missed habits won't break your streaks.", style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary)
                            }
                        }
                    }
                }
            }

            item {
                OpCard(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primaryContainer) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Icon(Icons.Rounded.FormatQuote, null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            if (d.welcomeBack) Text("Welcome back", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            Text(d.motivation, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            item { SectionHeader("Today's habits", action = "Add", onAction = onAddHabit) }
            if (s.habits.isEmpty()) {
                item { EmptyState(Icons.Rounded.TaskAlt, "No habits yet", "Start with one tiny habit. Two minutes is enough.", action = "Add a habit", onAction = onAddHabit) }
            } else if (d.rows.isEmpty()) {
                item { EmptyState(Icons.Rounded.CheckCircle, "Nothing scheduled today", "Enjoy a rest day — or try today's 1% challenge.") }
            } else {
                items(d.rows, key = { it.habit.id }) { row -> HabitCard(row, { vm.toggle(row.habit.id) }, { onOpenHabit(row.habit.id) }, Modifier.animateItem()) }
            }

            item { ChallengeCard(d, onChallenge) }

            item {
                OpCard(Modifier.fillMaxWidth(), onClick = onProgress) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("This week", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            val week = s.calc.period(s.today.minusDays(6), s.today, s.today)
                            Text("${week.percent}%", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        BarChart(d.week, height = 110.dp)
                    }
                }
            }

            item { SectionHeader("Quick actions") }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    QuickAction(Icons.Rounded.Add, "Add habit", onAddHabit, Modifier.weight(1f))
                    QuickAction(Icons.Rounded.EditNote, "Journal", onJournal, Modifier.weight(1f))
                    QuickAction(Icons.Rounded.TrackChanges, "Challenge", onChallenge, Modifier.weight(1f))
                    QuickAction(Icons.Rounded.Insights, "Progress", onProgress, Modifier.weight(1f))
                    QuickAction(Icons.Rounded.Shield, "Shields", onShields, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ScoreCard(d: HomeData, onClick: () -> Unit) {
    val s = d.snapshot
    val p = s.todayProgress
    val outcome = StreakCalculator.dayOutcome(p, s.challengeDoneToday, s.commitment)
    val status = when {
        s.habits.isEmpty() -> "Add a habit to start your first day."
        outcome == StreakCalculator.DayOutcome.SUCCESS && p.completed == p.total && p.total > 0 -> "Perfect day! You're 1% better today."
        outcome == StreakCalculator.DayOutcome.SUCCESS -> "Daily target reached. You're 1% better today."
        p.shielded && p.total > 0 -> "Shielded today. Anything you do still counts."
        p.total == 0 -> "Rest day. Nothing scheduled."
        else -> "${(s.dayTarget - s.improvementsToday).coerceAtLeast(0)} more to reach today's target"
    }
    OpCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            ProgressRing(p.percent / 100f, size = 132.dp, stroke = 14.dp) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${p.percent}%", style = MaterialTheme.typography.headlineMedium)
                    Text("today", style = MaterialTheme.typography.labelSmall, color = OnePercentTheme.colors.textSecondary)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Today's progress", style = MaterialTheme.typography.titleMedium)
                Text(status, style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary)
                Spacer(Modifier.height(2.dp))
                MiniStat("Completed", "${p.completed}")
                MiniStat("Remaining", "${p.remaining}")
                MiniStat("XP today", "+${s.xpToday}")
                MiniStat("Streak", "${s.streak.current} day${if (s.streak.current == 1) "" else "s"}")
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun ChallengeCard(d: HomeData, onOpen: () -> Unit) {
    val c = d.challenge.challenge ?: return
    val done = d.challenge.status == ChallengeStatus.COMPLETED
    OpCard(Modifier.fillMaxWidth(), onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(OnePercentTheme.colors.warning.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                Icon(challengeIcon(c.category), null, tint = OnePercentTheme.colors.warning)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(d.challenge.themedBy?.let { "$it challenge" } ?: "Daily 1% challenge", style = MaterialTheme.typography.labelMedium, color = OnePercentTheme.colors.textSecondary)
                Text(c.title, style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (c.minutes > 0) Tag("${c.minutes} min")
                    Tag("+${c.xpReward} XP", OnePercentTheme.colors.success)
                }
            }
            if (done) Icon(Icons.Rounded.CheckCircle, "Completed", tint = OnePercentTheme.colors.success)
        }
    }
}

@Composable
private fun QuickAction(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier) {
    OpCard(modifier, onClick = onClick, padding = PaddingValues(vertical = Spacing.sm, horizontal = 4.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 1)
        }
    }
}
