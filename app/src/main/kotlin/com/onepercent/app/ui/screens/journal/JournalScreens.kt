package com.onepercent.app.ui.screens.journal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.onepercent.app.ui.common.moodColor
import com.onepercent.app.ui.common.pretty
import com.onepercent.designsystem.component.BodyText
import com.onepercent.designsystem.component.EmptyState
import com.onepercent.designsystem.component.LoadingState
import com.onepercent.designsystem.component.MonthHeatmap
import com.onepercent.designsystem.component.OpCard
import com.onepercent.designsystem.component.OpTextField
import com.onepercent.designsystem.component.OpTopBar
import com.onepercent.designsystem.component.PrimaryButton
import com.onepercent.designsystem.component.ProgressBar
import com.onepercent.designsystem.component.SecondaryButton
import com.onepercent.designsystem.theme.OnePercentTheme
import com.onepercent.designsystem.theme.Spacing
import com.onepercent.domain.model.JournalEntry
import com.onepercent.domain.model.Mood
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun JournalListScreen(onBack: () -> Unit, onWrite: (String?) -> Unit, onOpen: (String) -> Unit, onMood: () -> Unit, vm: JournalListViewModel = hiltViewModel()) {
    val state by vm.entries.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val month by vm.month.collectAsStateWithLifecycle()
    val all by vm.all.collectAsStateWithLifecycle()
    var calendar by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        topBar = {
            OpTopBar("Journal", onBack) {
                IconButton(onClick = onMood) { Icon(Icons.Rounded.Mood, "Mood tracker") }
                IconButton(onClick = { calendar = !calendar }) { Icon(if (calendar) Icons.Rounded.ViewList else Icons.Rounded.CalendarMonth, if (calendar) "List view" else "Calendar view") }
            }
        },
        floatingActionButton = { FloatingActionButton(onClick = { onWrite(null) }, containerColor = MaterialTheme.colorScheme.primary) { Icon(Icons.Rounded.Add, "Write today's entry") } },
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            Row(Modifier.padding(horizontal = Spacing.gutter), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Lock, null, tint = OnePercentTheme.colors.textSecondary, modifier = Modifier.size(14.dp))
                Text("  Private. Only you can see your journal.", style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary)
            }
            if (calendar) {
                val byDate = all.associateBy { it.date }
                Column(Modifier.padding(Spacing.gutter).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { vm.shiftMonth(-1) }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous month") }
                        Text("${month.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${month.year}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        IconButton(onClick = { vm.shiftMonth(1) }, enabled = month.atEndOfMonth().isBefore(vm.today)) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next month") }
                    }
                    MonthHeatmap(month.lengthOfMonth(), month.atDay(1).dayOfWeek.value - 1, { day ->
                        val e = byDate[month.atDay(day)]
                        when { e == null -> if (month.atDay(day).isAfter(vm.today)) -1 else 0; e.mood != null -> e.mood!!.score - 1; else -> 2 }
                    }, onDayClick = { day ->
                        val date = month.atDay(day)
                        val e = byDate[date]
                        if (e != null) onOpen(e.id) else if (!date.isAfter(vm.today)) onWrite(date.toString())
                    })
                    BodyText("Tap a day to read or write. Darker days had a better mood.")
                }
                return@Column
            }
            OpTextField(query, { vm.query.value = it }, "Search entries", modifier = Modifier.padding(horizontal = Spacing.gutter, vertical = Spacing.xs), trailing = { Icon(Icons.Rounded.Search, null) })
            StateContent(state) { entries ->
                if (entries.isEmpty()) {
                    if (query.isBlank()) EmptyState(Icons.Rounded.EditNote, "Your journal is empty", "Two minutes of reflection a day helps you notice progress.", action = "Write today's entry", onAction = { onWrite(null) })
                    else EmptyState(Icons.Rounded.Search, "No matches", "Nothing found for \"$query\".")
                    return@StateContent
                }
                LazyColumn(contentPadding = PaddingValues(Spacing.gutter, Spacing.xs, Spacing.gutter, 96.dp), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    items(entries, key = { it.id }) { e -> EntryCard(e) { onOpen(e.id) } }
                }
            }
        }
    }
}

@Composable
private fun EntryCard(e: JournalEntry, onClick: () -> Unit) {
    OpCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(e.mood?.emoji ?: "📝", style = MaterialTheme.typography.headlineSmall)
            Column(Modifier.weight(1f)) {
                Text(e.date.pretty(), style = MaterialTheme.typography.titleSmall)
                val preview = listOf(e.accomplished, e.learned, e.gratitude, e.improve, e.notes).firstOrNull { it.isNotBlank() }
                Text(preview ?: (e.mood?.label ?: ""), style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary, maxLines = 2)
            }
        }
    }
}

@Composable
fun MoodPicker(selected: Mood?, onSelect: (Mood) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Mood.entries.forEach { m ->
            val sel = m == selected
            Column(
                Modifier.clip(RoundedCornerShape(16.dp)).background(if (sel) moodColor(m).copy(alpha = 0.18f) else Color.Transparent)
                    .border(if (sel) 2.dp else 0.dp, if (sel) moodColor(m) else Color.Transparent, RoundedCornerShape(16.dp))
                    .clickable { onSelect(m) }.padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(m.emoji, style = MaterialTheme.typography.headlineMedium)
                Text(m.label, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun JournalEditScreen(onBack: () -> Unit, vm: JournalEditViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    Scaffold(topBar = { OpTopBar(if (s.existing) "Edit entry" else "Daily reflection", onBack) }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        if (s.loading) { LoadingState(Modifier.padding(pad)); return@Scaffold }
        Column(Modifier.fillMaxSize().padding(pad).imePadding()) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Text(s.date.pretty(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text("How are you feeling?", style = MaterialTheme.typography.titleMedium)
                MoodPicker(s.mood) { m -> vm.update { it.copy(mood = m) } }
                OpTextField(s.accomplished, { v -> vm.update { it.copy(accomplished = v) } }, "What did I accomplish today?", singleLine = false, minLines = 2)
                OpTextField(s.learned, { v -> vm.update { it.copy(learned = v) } }, "What did I learn today?", singleLine = false, minLines = 2)
                OpTextField(s.improve, { v -> vm.update { it.copy(improve = v) } }, "What could I improve tomorrow?", singleLine = false, minLines = 2)
                OpTextField(s.gratitude, { v -> vm.update { it.copy(gratitude = v) } }, "What am I grateful for?", singleLine = false, minLines = 2)
                OpTextField(s.notes, { v -> vm.update { it.copy(notes = v) } }, "Personal notes", singleLine = false, minLines = 3)
                if (s.error != null) Text(s.error!!, color = MaterialTheme.colorScheme.error)
            }
            PrimaryButton("Save entry", { vm.save(onBack) }, Modifier.fillMaxWidth().navigationBarsPadding().padding(Spacing.gutter), loading = s.saving)
        }
    }
}

@Composable
fun JournalDetailScreen(onBack: () -> Unit, onEdit: (String) -> Unit, vm: JournalDetailViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    var confirm by remember { mutableStateOf(false) }
    Scaffold(topBar = { OpTopBar("Entry", onBack) { IconButton(onClick = { confirm = true }) { Icon(Icons.Rounded.Delete, "Delete entry") } } }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        StateContent(state, modifier = Modifier.padding(pad)) { e ->
            if (e == null) { EmptyState(Icons.Rounded.EditNote, "Entry not found", "It may have been deleted.", Modifier.padding(pad), "Go back", onBack); return@StateContent }
            Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Text(e.mood?.emoji ?: "📝", style = MaterialTheme.typography.displaySmall)
                    Column {
                        Text(e.date.pretty(), style = MaterialTheme.typography.titleLarge)
                        e.mood?.let { Text(it.label, color = moodColor(it), style = MaterialTheme.typography.labelLarge) }
                    }
                }
                listOf(
                    "What I accomplished" to e.accomplished, "What I learned" to e.learned,
                    "What I'd improve tomorrow" to e.improve, "Grateful for" to e.gratitude, "Notes" to e.notes,
                ).filter { it.second.isNotBlank() }.forEach { (label, text) ->
                    OpCard(Modifier.fillMaxWidth()) { Column { Text(label, style = MaterialTheme.typography.titleSmall); Text(text, style = MaterialTheme.typography.bodyLarge) } }
                }
                SecondaryButton("Edit entry", { onEdit(e.date.toString()) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Edit)
            }
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Delete this entry?") },
        text = { Text("This can't be undone.") },
        confirmButton = { TextButton({ confirm = false; vm.delete(onBack) }) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton({ confirm = false }) { Text("Cancel") } },
    )
}

@Composable
fun MoodTrackerScreen(onBack: () -> Unit, onWrite: () -> Unit, onPremium: () -> Unit, vm: MoodViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    Scaffold(topBar = { OpTopBar("Mood tracker", onBack) }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        StateContent(state, modifier = Modifier.padding(pad)) { d ->
            if (d.counts.isEmpty()) { EmptyState(Icons.Rounded.Mood, "No moods logged yet", "Pick a mood in your daily reflection to see patterns here.", Modifier.padding(pad), "Log today's mood", onWrite); return@StateContent }
            Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                OpCard(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Text("Last 30 days", style = MaterialTheme.typography.titleMedium)
                        Row(Modifier.fillMaxWidth().height(110.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
                            d.last30.forEach { (_, m) ->
                                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.BottomCenter) {
                                    Box(Modifier.fillMaxWidth().fillMaxHeight(((m?.score ?: 0) / 5f).coerceAtLeast(0.04f)).clip(RoundedCornerShape(4.dp))
                                        .background(m?.let { moodColor(it) } ?: OnePercentTheme.colors.track))
                                }
                            }
                        }
                        d.average?.let { BodyText("Average mood: ${"%.1f".format(it)} / 5") }
                    }
                }
                OpCard(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Text("How you've felt", style = MaterialTheme.typography.titleMedium)
                        val total = d.counts.values.sum().coerceAtLeast(1)
                        Mood.entries.forEach { m ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                Text(m.emoji); Text(m.label, Modifier.size(width = 80.dp, height = 20.dp), style = MaterialTheme.typography.bodySmall)
                                ProgressBar((d.counts[m] ?: 0) / total.toFloat(), Modifier.weight(1f), color = moodColor(m))
                                Text("${d.counts[m] ?: 0}", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
                OpCard(Modifier.fillMaxWidth(), onClick = if (d.isPremium) null else onPremium) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Mood & habits", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            if (!d.isPremium) Icon(Icons.Rounded.Lock, "Premium", tint = OnePercentTheme.colors.warning)
                        }
                        if (!d.isPremium) BodyText("Premium shows how your habit completion relates to your mood.")
                        else if (d.completionByMood.isEmpty()) BodyText("Log moods on days with habits to see this insight.")
                        else d.completionByMood.entries.sortedByDescending { it.key.score }.forEach { (m, pct) ->
                            Row { Text("${m.emoji}  ${m.label}", Modifier.weight(1f)); Text("$pct% habits done", style = MaterialTheme.typography.labelMedium) }
                        }
                    }
                }
            }
        }
    }
}
