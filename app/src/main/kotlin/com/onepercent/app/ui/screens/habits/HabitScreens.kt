package com.onepercent.app.ui.screens.habits

import com.baniantree.lang.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import com.baniantree.lang.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import com.baniantree.lang.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onepercent.app.ui.common.StateContent
import com.onepercent.app.ui.common.categoryEmoji
import com.onepercent.app.ui.common.habitIcon
import com.onepercent.app.ui.common.pretty
import com.onepercent.app.ui.common.short
import com.onepercent.app.ui.components.CompletionCheck
import com.onepercent.app.ui.components.HabitCard
import com.onepercent.designsystem.component.BodyText
import com.onepercent.designsystem.component.EmptyState
import com.onepercent.designsystem.component.LoadingState
import com.onepercent.designsystem.component.MonthHeatmap
import com.onepercent.designsystem.component.OpCard
import com.onepercent.designsystem.component.OpTextField
import com.onepercent.designsystem.component.OpTopBar
import com.onepercent.designsystem.component.PrimaryButton
import com.onepercent.designsystem.component.ProgressRing
import com.onepercent.designsystem.component.SectionHeader
import com.onepercent.designsystem.component.SecondaryButton
import com.onepercent.designsystem.component.SelectChip
import com.onepercent.designsystem.component.StatTile
import com.onepercent.designsystem.component.Tag
import com.onepercent.designsystem.component.TrendLine
import com.onepercent.app.ui.screens.shields.ShieldColor
import com.onepercent.domain.logic.HabitStrength
import com.onepercent.domain.logic.HabitTimer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.onepercent.designsystem.theme.OnePercentTheme
import com.onepercent.designsystem.theme.Spacing
import com.onepercent.domain.content.HabitColors
import com.onepercent.domain.content.HabitIcons
import com.onepercent.domain.content.HabitTemplates
import com.onepercent.domain.logic.Streak
import com.onepercent.domain.model.Difficulty
import com.onepercent.domain.model.Frequency
import com.onepercent.domain.model.HabitCategory
import com.onepercent.domain.model.HabitStatus
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.TextStyle
import java.util.Locale

// ======================= Habit list =======================

@Composable
fun HabitListScreen(
    onAdd: () -> Unit,
    onTemplate: (String) -> Unit,
    onOpen: (String) -> Unit,
    onPremium: () -> Unit,
    contentPadding: PaddingValues,
    vm: HabitListViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Scaffold(
        topBar = { OpTopBar("Habits") },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd, containerColor = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(bottom = contentPadding.calculateBottomPadding())) {
                Icon(Icons.Rounded.Add, "Add habit")
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        StateContent(state, modifier = Modifier.padding(pad)) { d ->
            Column(Modifier.padding(top = pad.calculateTopPadding())) {
                PrimaryTabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.background) {
                    listOf("Active (${d.active.size})", "Paused (${d.paused.size})", "Archived (${d.archived.size})").forEachIndexed { i, t ->
                        Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t, style = MaterialTheme.typography.labelMedium) })
                    }
                }
                val rows = when (tab) { 0 -> d.active; 1 -> d.paused; else -> d.archived }
                LazyColumn(
                    contentPadding = PaddingValues(Spacing.gutter, Spacing.md, Spacing.gutter, contentPadding.calculateBottomPadding() + 88.dp),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    if (rows.isEmpty()) item {
                        when (tab) {
                            0 -> EmptyState(Icons.Rounded.TaskAlt, "No active habits", "Add your own or start from a template below.", action = "Create a habit", onAction = onAdd)
                            1 -> EmptyState(Icons.Rounded.Pause, "Nothing paused", "Pause a habit when life gets busy. Paused days never count as missed.")
                            else -> EmptyState(Icons.Rounded.Archive, "No archived habits", "Archive habits you've finished with. Their history stays.")
                        }
                    }
                    items(rows, key = { it.habit.id }) { row ->
                        HabitCard(row, { vm.toggle(row.habit.id) }, { onOpen(row.habit.id) }, Modifier.animateItem(), enabled = tab == 0)
                    }
                    if (tab == 0) {
                        item { SectionHeader("Templates", Modifier.padding(top = Spacing.md)) }
                        val existing = (d.active + d.paused).map { it.habit.title }.toSet()
                        items(HabitTemplates.all.filter { it.title !in existing }.take(12), key = { "t-" + it.id }) { t ->
                            val locked = t.premium && !d.isPremium
                            OpCard(Modifier.fillMaxWidth(), onClick = { if (locked) onPremium() else onTemplate(t.id) }, padding = PaddingValues(Spacing.sm)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                    Text(categoryEmoji(t.category), style = MaterialTheme.typography.titleLarge)
                                    Column(Modifier.weight(1f)) {
                                        Text(t.title, style = MaterialTheme.typography.titleSmall)
                                        Text(t.description, style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary, maxLines = 1)
                                    }
                                    if (locked) Tag("Premium", OnePercentTheme.colors.warning) else Icon(Icons.Rounded.Add, "Add ${t.title}", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ======================= Create / edit =======================

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HabitEditScreen(onBack: () -> Unit, vm: HabitEditViewModel = hiltViewModel()) {
    val f by vm.form.collectAsStateWithLifecycle()
    var showTime by remember { mutableStateOf(false) }
    var showStart by remember { mutableStateOf(false) }
    var showAddDate by remember { mutableStateOf(false) }

    Scaffold(topBar = { OpTopBar(if (vm.isEdit) "Edit habit" else "New habit", onBack) }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        if (f.loading) { LoadingState(Modifier.padding(pad)); return@Scaffold }
        Column(Modifier.fillMaxSize().padding(pad).imePadding()) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                OpTextField(f.title, { v -> vm.update { it.copy(title = v, titleError = null) } }, "Habit name", error = f.titleError, placeholder = "e.g. Read 10 pages")
                OpTextField(f.description, { v -> vm.update { it.copy(description = v) } }, "Description (optional)", singleLine = false, minLines = 2)

                Label("Category")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    HabitCategory.entries.forEach { c -> SelectChip(c.label, f.category == c, { vm.update { it.copy(category = c) } }, leading = categoryEmoji(c)) }
                }

                Label("Icon")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    HabitIcons.all.forEach { key ->
                        val sel = f.icon == key
                        Box(
                            Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                                .background(if (sel) Color(f.color) else MaterialTheme.colorScheme.surface)
                                .border(1.dp, if (sel) Color.Transparent else MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                                .clickable { vm.update { it.copy(icon = key) } },
                            contentAlignment = Alignment.Center,
                        ) { Icon(habitIcon(key), key, tint = if (sel) Color.White else MaterialTheme.colorScheme.onSurface) }
                    }
                }

                Label("Color")
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    HabitColors.all.forEach { c ->
                        Box(
                            Modifier.size(36.dp).clip(CircleShape).background(Color(c))
                                .border(3.dp, if (f.color == c) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
                                .clickable { vm.update { it.copy(color = c) } },
                            contentAlignment = Alignment.Center,
                        ) { if (f.color == c) Icon(Icons.Rounded.Check, "Selected color", tint = Color.White, modifier = Modifier.size(18.dp)) }
                    }
                }

                Label("Frequency")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    FrequencyKind.entries.forEach { k -> SelectChip(k.label, f.kind == k, { vm.update { it.copy(kind = k) } }) }
                }
                when (f.kind) {
                    FrequencyKind.DAILY -> BodyText("Due every day.")
                    FrequencyKind.WEEKDAYS -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        DayOfWeek.entries.forEach { d ->
                            val sel = d in f.weekdays
                            Box(
                                Modifier.size(40.dp).clip(CircleShape).background(if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                                    .border(1.dp, if (sel) Color.Transparent else MaterialTheme.colorScheme.outline, CircleShape)
                                    .clickable { vm.update { it.copy(weekdays = if (sel) it.weekdays - d else it.weekdays + d) } },
                                contentAlignment = Alignment.Center,
                            ) { Text(d.getDisplayName(TextStyle.NARROW, Locale.getDefault()), color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge) }
                        }
                    }
                    FrequencyKind.TIMES -> Column {
                        BodyText("Any days you like — just hit the number each Monday–Sunday week.")
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs), modifier = Modifier.padding(top = Spacing.xs)) {
                            (1..7).forEach { n -> SelectChip("$n×", f.timesPerWeek == n, { vm.update { it.copy(timesPerWeek = n) } }) }
                        }
                    }
                    FrequencyKind.DATES -> Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            f.dates.sorted().forEach { d ->
                                SelectChip(d.short(), true, { vm.update { it.copy(dates = it.dates - d) } })
                            }
                        }
                        SecondaryButton("Add a date", { showAddDate = true }, icon = Icons.Rounded.Add)
                    }
                }
                if (f.kind == FrequencyKind.DAILY || f.kind == FrequencyKind.WEEKDAYS) {
                    Label("Weekly target")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        SelectChip("Every scheduled day", f.weeklyTarget == null, { vm.update { it.copy(weeklyTarget = null) } })
                        (3..6).forEach { n -> SelectChip("$n a week", f.weeklyTarget == n, { vm.update { it.copy(weeklyTarget = n) } }) }
                    }
                }

                Label("Difficulty")
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Difficulty.entries.forEach { d -> SelectChip("${d.label} · ${d.xp} XP", f.difficulty == d, { vm.update { it.copy(difficulty = d) } }) }
                }

                Label("Timer")
                Text(
                    if (f.timerMinutes == null) "Off. You can still use a stopwatch from the habit's page."
                    else "A ${f.timerMinutes}-minute countdown that checks the habit off when it ends.",
                    style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    SelectChip("Off", f.timerMinutes == null, { vm.setTimer(null) })
                    (HabitTimer.PRESETS + listOfNotNull(f.timerMinutes)).distinct().sorted().forEach { m ->
                        SelectChip("$m min", f.timerMinutes == m, { vm.setTimer(m) })
                    }
                }

                OpCard(Modifier.fillMaxWidth(), onClick = { showStart = true }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Label("Start date"); BodyText(f.startDate.pretty()) }
                        Icon(Icons.Rounded.Edit, "Change start date", tint = MaterialTheme.colorScheme.primary)
                    }
                }
                OpCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).clickable(enabled = f.reminder != null) { showTime = true }) {
                            Label("Reminder")
                            BodyText(f.reminder?.pretty() ?: "Off")
                        }
                        Switch(f.reminder != null, { on -> if (on) showTime = true else vm.update { it.copy(reminder = null) } })
                    }
                }
                OpTextField(f.notes, { v -> vm.update { it.copy(notes = v) } }, "Notes (optional)", singleLine = false, minLines = 2, placeholder = "Why does this habit matter to you?")
                if (f.error != null) Text(f.error!!, color = MaterialTheme.colorScheme.error)
            }
            PrimaryButton(if (vm.isEdit) "Save changes" else "Create habit", { vm.save(onBack) }, Modifier.fillMaxWidth().navigationBarsPadding().padding(Spacing.gutter), loading = f.saving)
        }
    }

    if (showTime) {
        val initial = f.reminder ?: LocalTime.of(8, 0)
        val tp = rememberTimePickerState(initial.hour, initial.minute)
        AlertDialog(
            onDismissRequest = { showTime = false },
            confirmButton = { TextButton({ vm.update { it.copy(reminder = LocalTime.of(tp.hour, tp.minute)) }; showTime = false }) { Text("Set") } },
            dismissButton = { TextButton({ showTime = false }) { Text("Cancel") } },
            text = { TimePicker(tp) },
        )
    }
    if (showStart || showAddDate) {
        val initial = if (showStart) f.startDate else LocalDate.now()
        val dp = rememberDatePickerState(initialSelectedDateMillis = initial.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { showStart = false; showAddDate = false },
            confirmButton = {
                TextButton({
                    dp.selectedDateMillis?.let { ms ->
                        val d = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                        if (showStart) vm.update { it.copy(startDate = d) } else vm.update { it.copy(dates = it.dates + d) }
                    }
                    showStart = false; showAddDate = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton({ showStart = false; showAddDate = false }) { Text("Cancel") } },
        ) { DatePicker(dp) }
    }
}

@Composable
private fun Label(text: String) = Text(text, style = MaterialTheme.typography.titleSmall)

// ======================= Details =======================

@Composable
fun HabitDetailScreen(onBack: () -> Unit, onEdit: () -> Unit, onHistory: () -> Unit, onTimer: () -> Unit = {}, vm: HabitDetailViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }
    Scaffold(
        topBar = { OpTopBar("Habit", onBack) { IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, "Edit habit") } } },
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        StateContent(state, modifier = Modifier.padding(pad)) { d ->
            if (d == null) { EmptyState(Icons.Rounded.TaskAlt, "Habit not found", "It may have been deleted.", Modifier.padding(pad), "Go back", onBack); return@StateContent }
            val h = d.habit
            val accent = Color(h.color)
            Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter, vertical = Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    Box(Modifier.size(64.dp).clip(RoundedCornerShape(20.dp)).background(accent.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                        Icon(habitIcon(h.icon), null, tint = accent, modifier = Modifier.size(32.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(h.title, style = MaterialTheme.typography.headlineSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Tag(h.category.label, accent)
                            Tag(h.difficulty.label, OnePercentTheme.colors.success)
                            if (h.status != HabitStatus.ACTIVE) Tag(h.status.name.lowercase().replaceFirstChar { it.uppercase() }, OnePercentTheme.colors.warning)
                        }
                    }
                    if (h.status == HabitStatus.ACTIVE) CompletionCheck(d.doneToday, accent, true, "Done today") { vm.toggleToday() }
                }
                if (h.description.isNotBlank()) BodyText(h.description)
                BodyText(frequencyText(h.frequency) + (h.reminderTime?.let { " · Reminder ${it.pretty()}" } ?: "") + (h.timerMinutes?.let { " · $it-min timer" } ?: "") + " · Since ${h.startDate.short()}")

                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    val unit = if (d.streak.unit == Streak.Unit.WEEKS) "weeks" else "days"
                    StatTile("Current streak ($unit)", "${d.streak.current}", Modifier.weight(1f))
                    StatTile("Longest streak", "${d.streak.longest}", Modifier.weight(1f))
                    StatTile("Times done", "${d.total}", Modifier.weight(1f))
                }
                if (h.status == HabitStatus.ACTIVE) {
                    if (h.timerMinutes != null) PrimaryButton("Start ${h.timerMinutes}-min timer", onTimer, Modifier.fillMaxWidth(), icon = Icons.Rounded.Timer)
                    else SecondaryButton("Time it", onTimer, Modifier.fillMaxWidth(), icon = Icons.Rounded.Timer)
                }
                StrengthCard(d, accent)
                OpCard(Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                        listOf("7 days" to d.week, "This month" to d.month, "All time" to d.allTime).forEach { (label, p) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                ProgressRing(p.percent / 100f, size = 76.dp, stroke = 8.dp, color = accent, secondColor = accent.copy(alpha = 0.6f)) {
                                    Text("${p.percent}%", style = MaterialTheme.typography.labelLarge)
                                }
                                Text(label, style = MaterialTheme.typography.labelSmall, color = OnePercentTheme.colors.textSecondary, modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                    }
                }
                OpCard(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Text(d.today.month.getDisplayName(TextStyle.FULL, Locale.getDefault()), style = MaterialTheme.typography.titleMedium)
                        val first = d.today.withDayOfMonth(1)
                        MonthHeatmap(d.today.lengthOfMonth(), first.dayOfWeek.value - 1, { day ->
                            val date = first.withDayOfMonth(day)
                            when {
                                date.isAfter(d.today) || date.isBefore(h.startDate) -> -1
                                date in d.doneDates -> 4
                                else -> 0
                            }
                        }, marked = { day -> first.withDayOfMonth(day) in d.shieldedDates }, markColor = ShieldColor)
                        if (d.shieldedDates.isNotEmpty()) Text("Outlined days are shielded: misses there don't count.", style = MaterialTheme.typography.labelSmall, color = OnePercentTheme.colors.textSecondary)
                    }
                }
                if (h.notes.isNotBlank()) OpCard(Modifier.fillMaxWidth()) { Column { Label("Notes"); BodyText(h.notes) } }

                SecondaryButton("View history", onHistory, Modifier.fillMaxWidth(), icon = Icons.Rounded.History)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    when (h.status) {
                        HabitStatus.ACTIVE -> SecondaryButton("Pause", vm::pause, Modifier.weight(1f), icon = Icons.Rounded.Pause)
                        HabitStatus.PAUSED -> SecondaryButton("Resume", vm::resume, Modifier.weight(1f), icon = Icons.Rounded.PlayArrow)
                        HabitStatus.ARCHIVED -> SecondaryButton("Restore", vm::unarchive, Modifier.weight(1f), icon = Icons.Rounded.Unarchive)
                    }
                    if (h.status != HabitStatus.ARCHIVED) SecondaryButton("Archive", vm::archive, Modifier.weight(1f), icon = Icons.Rounded.Archive)
                }
                TextButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error)
                    Text("  Delete habit", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete this habit?") },
        text = { Text("Its completion history will be removed from your stats. If you just want a break, pause or archive it instead.") },
        confirmButton = { TextButton({ confirmDelete = false; vm.delete(onBack) }) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text("Cancel") } },
    )
}

@Composable
private fun StrengthCard(d: HabitDetailData, accent: Color) {
    val pct = HabitStrength.percent(d.strength)
    OpCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Habit strength", style = MaterialTheme.typography.titleMedium)
                    Text(
                        when {
                            d.strengthChange > 0 -> "Up ${d.strengthChange} points in 30 days"
                            d.strengthChange < 0 -> "Down ${-d.strengthChange} points in 30 days"
                            else -> "Steady over 30 days"
                        },
                        style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary,
                    )
                }
                Text("$pct%", style = MaterialTheme.typography.headlineMedium, color = accent, modifier = Modifier.semantics { contentDescription = tr("Habit strength $pct percent") })
            }
            TrendLine(d.strengthTrend, Modifier.semantics { contentDescription = tr("Habit strength over the last 60 days") }, height = 84.dp, color = accent)
            Text(HabitStrength.EXPLAINER, style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary)
        }
    }
}

fun frequencyText(f: Frequency): String = when (f) {
    Frequency.Daily -> "Every day"
    is Frequency.Weekdays -> if (f.days.size == 7) "Every day" else f.days.sorted().joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }
    is Frequency.TimesPerWeek -> "${f.times}× a week"
    is Frequency.SelectedDates -> "${f.dates.size} selected date${if (f.dates.size == 1) "" else "s"}"
}

// ======================= History =======================

@Composable
fun HabitHistoryScreen(onBack: () -> Unit, vm: HabitHistoryViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val habit by vm.habit.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<HistoryDay?>(null) }
    Scaffold(topBar = { OpTopBar(habit?.title?.let { "$it · History" } ?: "History", onBack) }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        StateContent(state, modifier = Modifier.padding(pad)) { days ->
            if (days.isEmpty()) { EmptyState(Icons.Rounded.History, "No history yet", "Check in today to start your record.", Modifier.padding(pad)); return@StateContent }
            val accent = Color(habit?.color ?: 0xFF6C63FF)
            LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                item { BodyText("You can fix check-ins from the last 7 days. Tap a done day to add a note.", Modifier.padding(bottom = Spacing.xs)) }
                items(days, key = { it.date.toString() }) { day ->
                    OpCard(Modifier.fillMaxWidth(), onClick = if (day.done) ({ editing = day }) else null, padding = PaddingValues(Spacing.sm)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            Column(Modifier.weight(1f)) {
                                Text(day.date.pretty(), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    when {
                                        day.done -> day.note.ifBlank { "Done" }
                                        day.due && day.shield != null -> "Shielded · ${day.shield}"
                                        day.due -> "Missed — that's okay"
                                        day.shield != null -> "Not scheduled · ${day.shield}"
                                        else -> "Not scheduled"
                                    },
                                    style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary, maxLines = 2,
                                )
                            }
                            if (day.editable && (day.due || day.done)) CompletionCheck(day.done, accent, true, day.date.toString()) { vm.toggle(day.date, day.done) }
                            else if (day.done) Icon(Icons.Rounded.Check, "Done", tint = accent)
                            else if (day.due && day.shield != null) Icon(Icons.Rounded.Shield, "Shielded", tint = ShieldColor)
                            else if (day.due) Icon(Icons.Rounded.Close, "Missed", tint = OnePercentTheme.colors.textSecondary)
                            else Icon(Icons.Rounded.Lock, null, tint = Color.Transparent)
                        }
                    }
                }
                item { SecondaryButton("Load older days", vm::loadMore, Modifier.fillMaxWidth().padding(top = Spacing.sm)) }
            }
        }
    }
    editing?.let { day ->
        var note by remember(day) { mutableStateOf(day.note) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Note for ${day.date.short()}") },
            text = { OpTextField(note, { note = it }, "How did it go?", singleLine = false, minLines = 3) },
            confirmButton = { TextButton({ vm.saveNote(day.date, note); editing = null }) { Text("Save") } },
            dismissButton = { TextButton({ editing = null }) { Text("Cancel") } },
        )
    }
}
