package com.onepercent.app.ui.screens.progress

import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onepercent.app.data.export.ShareCard
import com.onepercent.app.ui.common.StateContent
import com.onepercent.app.ui.common.achievementIcon
import com.onepercent.app.ui.common.short
import com.onepercent.app.ui.common.tierColor
import com.onepercent.designsystem.component.BarChart
import com.onepercent.designsystem.component.BarDatum
import com.onepercent.designsystem.component.BodyText
import com.onepercent.designsystem.component.EmptyState
import com.onepercent.designsystem.component.Medal
import com.onepercent.designsystem.component.MonthHeatmap
import com.onepercent.designsystem.component.OpCard
import com.onepercent.designsystem.component.OpTopBar
import com.onepercent.designsystem.component.PrimaryButton
import com.onepercent.designsystem.component.ProgressBar
import com.onepercent.designsystem.component.ProgressRing
import com.onepercent.designsystem.component.SectionHeader
import com.onepercent.designsystem.component.SelectChip
import com.onepercent.designsystem.component.StatTile
import com.onepercent.designsystem.component.TrendLine
import com.onepercent.designsystem.theme.OnePercentTheme
import com.onepercent.designsystem.theme.Spacing
import com.onepercent.domain.logic.Insight
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

@Composable
private fun LockedCard(title: String, body: String, onPremium: () -> Unit) {
    OpCard(Modifier.fillMaxWidth(), onClick = onPremium, color = MaterialTheme.colorScheme.primaryContainer) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Icon(Icons.Rounded.Lock, null, tint = OnePercentTheme.colors.warning)
            Column(Modifier.weight(1f)) { Text(title, style = MaterialTheme.typography.titleSmall); BodyText(body) }
        }
    }
}

@Composable
private fun NavRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit, locked: Boolean = false) {
    OpCard(Modifier.fillMaxWidth(), onClick = onClick, padding = PaddingValues(Spacing.sm)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) { Text(title, style = MaterialTheme.typography.titleSmall); Text(subtitle, style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary) }
            if (locked) Icon(Icons.Rounded.Lock, "Premium", tint = OnePercentTheme.colors.warning) else Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null)
        }
    }
}

@Composable
fun ProgressScreen(
    onWeekly: () -> Unit,
    onMonthly: () -> Unit,
    onAchievements: () -> Unit,
    onInsights: () -> Unit,
    onLeaderboard: () -> Unit,
    onPremium: () -> Unit,
    contentPadding: PaddingValues,
    vm: ProgressViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var habitIndex by rememberSaveable { mutableIntStateOf(0) }
    Scaffold(topBar = { OpTopBar("Progress") }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        StateContent(state, modifier = Modifier.padding(pad)) { d ->
            val s = d.s
            Column(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()).verticalScroll(rememberScrollState()).padding(bottom = contentPadding.calculateBottomPadding() + Spacing.lg)) {
                PrimaryTabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.background) {
                    listOf("Day", "Week", "Month", "Year").forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t) }) }
                }
                Column(Modifier.padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    if (s.isEmpty) {
                        EmptyState(Icons.AutoMirrored.Rounded.TrendingUp, "No progress yet", "Complete your first habit and your stats will appear here — every number comes from what you actually do.")
                        return@Column
                    }
                    // Level card (always)
                    OpCard(Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(s.level.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                                Text("${s.totalXp} XP", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            ProgressBar(s.levelProgress)
                            Text(s.level.next?.let { "${it.minXp - s.totalXp} XP to ${it.title}" } ?: "Highest level reached", style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary)
                        }
                    }
                    when (tab) {
                        0 -> DayTab(d)
                        1 -> WeekSummary(d.week)
                        2 -> if (d.isPremium) MonthSummary(d.month, vm) else LockedCard("Monthly analytics", "Calendar heatmap, trends and growth summary with Premium.", onPremium)
                        3 -> if (d.isPremium) YearTab(d) else LockedCard("Yearly review", "Your year in numbers — totals, active days and milestones.", onPremium)
                    }

                    SectionHeader("Habit performance")
                    val habits = selectableHabits(s)
                    if (habits.isEmpty()) BodyText("Add habits to see how each one is going.")
                    else {
                        val idx = habitIndex.coerceIn(0, habits.lastIndex)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            habits.forEachIndexed { i, h -> SelectChip(h.title, i == idx, { habitIndex = i }) }
                        }
                        val h = habits[idx]
                        OpCard(Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                val all = s.calc.habitRate(h, h.startDate, s.today, s.today)
                                Row {
                                    Text("Last 12 weeks", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    Text("All time ${all.percent}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                if (d.isPremium) TrendLine(habitWeeklyTrend(s, h), color = Color(h.color))
                                else BarChart(habitWeeklyTrend(s, h).takeLast(4).mapIndexed { i, v -> BarDatum("W${i + 1}", v, i == 3) }, height = 100.dp)
                                if (!d.isPremium) Text("Premium shows the full 12-week trend.", style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary)
                            }
                        }
                    }

                    SectionHeader("Explore")
                    NavRow(Icons.Rounded.ViewWeek, "Weekly analytics", "Consistency, best habit and missed days", onWeekly)
                    NavRow(Icons.Rounded.CalendarMonth, "Monthly analytics", "Heatmap, trends and streak history", if (d.isPremium) onMonthly else onPremium, locked = !d.isPremium)
                    NavRow(Icons.Rounded.EmojiEvents, "Achievements", "${s.unlocked.size} of ${d.achievements.size} unlocked", onAchievements)
                    NavRow(Icons.Rounded.Lightbulb, "Growth insights", "Your weekly report and suggestions", if (d.isPremium) onInsights else onPremium, locked = !d.isPremium)
                    NavRow(Icons.Rounded.Leaderboard, "Leaderboard", "Compare weekly XP with friends", onLeaderboard)
                }
            }
        }
    }
}

@Composable
private fun DayTab(d: ProgressData) {
    val s = d.s
    val p = s.todayProgress
    OpCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            ProgressRing(p.percent / 100f, size = 110.dp, stroke = 12.dp) { Text("${p.percent}%", style = MaterialTheme.typography.titleLarge) }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Daily score", style = MaterialTheme.typography.titleMedium)
                BodyText("${p.completed} of ${p.total} habits done")
                BodyText("${s.improvementsToday} of ${s.dayTarget} improvements")
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        StatTile("Habits done", "${p.completed}", Modifier.weight(1f), icon = Icons.Rounded.CheckCircle)
        StatTile("XP earned", "+${s.xpToday}", Modifier.weight(1f), icon = Icons.Rounded.Bolt, accent = OnePercentTheme.colors.warning)
        StatTile("Streak", "${s.streak.current}", Modifier.weight(1f), icon = Icons.Rounded.LocalFireDepartment, accent = OnePercentTheme.colors.warning)
    }
}

@Composable
fun WeekSummary(w: WeekStats) {
    OpCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${w.rate.percent}%", style = MaterialTheme.typography.headlineMedium)
                    val diff = w.rate.percent - w.previous.percent
                    Text(
                        if (w.previous.slots == 0) "Weekly completion" else if (diff >= 0) "Up $diff points on last week" else "Down ${-diff} points — fresh start tomorrow",
                        style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary,
                    )
                }
                Text("${w.from.short()} – ${w.to.short()}", style = MaterialTheme.typography.labelSmall, color = OnePercentTheme.colors.textSecondary)
            }
            BarChart(w.perDay.map { (d, v) -> BarDatum(d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()), v, d == w.from.plusDays(w.daysElapsed - 1L)) }, height = 110.dp)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        StatTile("Consistency", "${w.activeDays}/${w.daysElapsed} days", Modifier.weight(1f))
        StatTile("XP this week", "${w.xp}", Modifier.weight(1f))
    }
}

@Composable
private fun MonthSummary(m: MonthStats, vm: ProgressViewModel) {
    OpCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { vm.monthOffset.value += 1 }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous month") }
                Text("${m.month.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${m.month.year}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                IconButton(onClick = { vm.monthOffset.value = (vm.monthOffset.value - 1).coerceAtLeast(0) }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next month") }
            }
            MonthHeatmap(m.month.lengthOfMonth(), m.month.atDay(1).dayOfWeek.value - 1, { m.levels[it] ?: -1 }, marked = { it in m.shieldedDays }, markColor = com.onepercent.app.ui.screens.shields.ShieldColor)
            if (m.shieldedDays.isNotEmpty()) Text("Outlined days were shielded.", style = MaterialTheme.typography.labelSmall, color = com.onepercent.designsystem.theme.OnePercentTheme.colors.textSecondary)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        StatTile("Completion", "${m.rate.percent}%", Modifier.weight(1f))
        StatTile("Active days", "${m.activeDays}", Modifier.weight(1f))
        StatTile("XP", "${m.xp}", Modifier.weight(1f))
    }
}

@Composable
private fun YearTab(d: ProgressData) {
    val y = d.year
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        StatTile("Habits completed", "${y.completions}", Modifier.weight(1f))
        StatTile("Active days", "${y.activeDays}", Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        StatTile("Longest streak", "${y.longestStreak}", Modifier.weight(1f))
        StatTile("Total XP", "${y.totalXp}", Modifier.weight(1f))
    }
    OpCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text("Milestones", style = MaterialTheme.typography.titleMedium)
            if (y.milestones.isEmpty()) BodyText("Your first milestone is a 3-day streak.")
            else BodyText("Streak milestones reached: " + y.milestones.joinToString(" · ") { "$it days" })
            BodyText("Achievements unlocked: ${y.unlocked}")
        }
    }
}

// ---------- Weekly analytics ----------

@Composable
fun WeeklyAnalyticsScreen(onBack: () -> Unit, vm: ProgressViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    Scaffold(topBar = { OpTopBar("Weekly analytics", onBack) }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        StateContent(state, modifier = Modifier.padding(pad)) { d ->
            val w = d.week
            Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                if (d.s.isEmpty) { EmptyState(Icons.Rounded.ViewWeek, "No data this week", "Complete a habit to start your weekly report."); return@Column }
                WeekSummary(w)
                SectionHeader("Best-performing habit")
                w.habits.firstOrNull()?.let { (h, r) ->
                    OpCard(Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Favorite, null, tint = Color(h.color))
                            Text("  ${h.title}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Text("${r.percent}%", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                } ?: BodyText("Complete a habit this week to see your best one.")
                SectionHeader("Habit consistency")
                w.habits.forEach { (h, r) ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row { Text(h.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f)); Text("${r.done.coerceAtMost(r.slots)}/${r.slots}", style = MaterialTheme.typography.labelMedium) }
                        ProgressBar(r.percent / 100f, color = Color(h.color))
                    }
                }
                SectionHeader("Missed this week")
                if (w.missed.isEmpty()) BodyText("Nothing missed so far. Lovely.")
                else w.missed.forEach { (h, n) -> BodyText("${h.title} — missed $n time${if (n == 1) "" else "s"}. Consider a smaller version or a different time.") }
            }
        }
    }
}

// ---------- Monthly analytics ----------

@Composable
fun MonthlyAnalyticsScreen(onBack: () -> Unit, vm: ProgressViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    Scaffold(topBar = { OpTopBar("Monthly analytics", onBack) }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        StateContent(state, modifier = Modifier.padding(pad)) { d ->
            val m = d.month
            Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                MonthSummary(m, vm)
                OpCard(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Text("Daily completion trend", style = MaterialTheme.typography.titleMedium)
                        if (m.trend.size < 2) BodyText("A few more days of data and your trend line appears here.") else TrendLine(m.trend)
                    }
                }
                OpCard(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Text("Growth summary", style = MaterialTheme.typography.titleMedium)
                        val diff = m.rate.percent - m.previous.percent
                        BodyText("${m.completions} habits completed on ${m.activeDays} days.")
                        if (m.previous.slots > 0) BodyText(if (diff >= 0) "Completion is up $diff points on the previous month." else "Completion is ${-diff} points below last month — a new month is a clean slate.")
                        BodyText("Current streak ${d.s.streak.current} days · longest ${d.s.streak.longest} days.")
                    }
                }
            }
        }
    }
}

// ---------- Achievements ----------

@Composable
fun AchievementsScreen(onBack: () -> Unit, vm: ProgressViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    Scaffold(topBar = { OpTopBar("Achievements", onBack) }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        StateContent(state, modifier = Modifier.padding(pad)) { d ->
            LazyVerticalGrid(GridCells.Adaptive(104.dp), Modifier.padding(pad), contentPadding = PaddingValues(Spacing.gutter), horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                items(d.achievements, key = { it.first.id }) { (a, at) ->
                    val (cur, target) = a.progress(d.s.stats)
                    OpCard(onClick = { selected = if (selected == a.id) null else a.id }, padding = PaddingValues(Spacing.sm)) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Medal(achievementIcon(a.icon), tierColor(a.tier), at != null)
                            Text(a.title, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, maxLines = 2)
                            if (at == null) ProgressBar(cur.coerceAtMost(target) / target.toFloat(), height = 4.dp)
                            if (selected == a.id) {
                                Text(a.description, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, color = OnePercentTheme.colors.textSecondary)
                                Text(if (at != null) "Unlocked ${Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).toLocalDate().short()}" else "${cur.coerceAtMost(target)} / $target", style = MaterialTheme.typography.labelSmall)
                                if (at != null) IconButton(onClick = {
                                    scope.launch { context.startActivity(vm.share(ShareCard("I unlocked an achievement", "🏅", "${a.title} — ${a.description}"))) }
                                }) { Icon(Icons.Rounded.IosShare, "Share achievement") }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------- Growth insights (rule-based weekly report) ----------

@Composable
fun InsightsScreen(onBack: () -> Unit, vm: ProgressViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    Scaffold(topBar = { OpTopBar("Growth insights", onBack) }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        StateContent(state, modifier = Modifier.padding(pad)) { d ->
            Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                BodyText("Your weekly report, calculated from your own check-ins.")
                d.insights.forEach { InsightCard(it) }
                val w = d.week
                PrimaryButton("Share my week", {
                    scope.launch {
                        context.startActivity(vm.share(ShareCard("My week on 1% Better", "${w.rate.percent}%", "I completed ${w.rate.done.coerceAtMost(w.rate.slots)} habits this week and I'm a ${d.s.level.title}.")))
                    }
                }, Modifier.fillMaxWidth(), icon = Icons.Rounded.IosShare)
            }
        }
    }
}

@Composable
private fun InsightCard(i: Insight) {
    val (icon, color) = when (i.kind) {
        Insight.Kind.CELEBRATE -> Icons.Rounded.EmojiEvents to OnePercentTheme.colors.success
        Insight.Kind.PATTERN -> Icons.AutoMirrored.Rounded.TrendingUp to MaterialTheme.colorScheme.primary
        Insight.Kind.SUGGESTION -> Icons.Rounded.Lightbulb to OnePercentTheme.colors.warning
        Insight.Kind.ENCOURAGE -> Icons.Rounded.AutoAwesome to MaterialTheme.colorScheme.secondary
    }
    OpCard(Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Icon(icon, null, tint = color)
            Column { Text(i.title, style = MaterialTheme.typography.titleSmall); BodyText(i.body) }
        }
    }
}
