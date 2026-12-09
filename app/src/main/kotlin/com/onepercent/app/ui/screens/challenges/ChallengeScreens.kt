package com.onepercent.app.ui.screens.challenges

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onepercent.app.ui.common.StateContent
import com.onepercent.app.ui.common.challengeIcon
import com.onepercent.app.ui.common.short
import com.onepercent.designsystem.component.BodyText
import com.onepercent.designsystem.component.EmptyState
import com.onepercent.designsystem.component.OpCard
import com.onepercent.designsystem.component.OpTextField
import com.onepercent.designsystem.component.OpTopBar
import com.onepercent.designsystem.component.PrimaryButton
import com.onepercent.designsystem.component.SectionHeader
import com.onepercent.designsystem.component.SecondaryButton
import com.onepercent.designsystem.component.SelectChip
import com.onepercent.designsystem.component.Tag
import com.onepercent.designsystem.theme.OnePercentTheme
import com.onepercent.designsystem.theme.Spacing
import com.onepercent.domain.model.Challenge
import com.onepercent.domain.model.ChallengeCategory
import com.onepercent.domain.model.ChallengeStatus
import com.onepercent.domain.model.Difficulty

@Composable
private fun ChallengeTile(c: Challenge, done: Boolean, onClick: () -> Unit) {
    OpCard(Modifier.fillMaxWidth(), onClick = onClick, padding = PaddingValues(Spacing.sm)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                Icon(challengeIcon(c.category), null, tint = MaterialTheme.colorScheme.primary)
            }
            Column(Modifier.weight(1f)) {
                Text(c.title, style = MaterialTheme.typography.titleSmall)
                Text("${c.category.label}${if (c.minutes > 0) " · ${c.minutes} min" else ""} · +${c.xpReward} XP", style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary)
            }
            if (done) Icon(Icons.Rounded.CheckCircle, "Completed", tint = OnePercentTheme.colors.success)
        }
    }
}

@Composable
fun ChallengeTodayScreen(onBack: () -> Unit, onOpen: (String) -> Unit, onHistory: () -> Unit, onPremium: () -> Unit, vm: ChallengeTodayViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    var creating by remember { mutableStateOf(false) }
    Scaffold(
        topBar = { OpTopBar("Daily challenge", onBack) { IconButton(onClick = onHistory) { Icon(Icons.Rounded.History, "Challenge history") } } },
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        StateContent(state, modifier = Modifier.padding(pad)) { d ->
            LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                item {
                    val c = d.today.challenge
                    if (c == null) EmptyState(Icons.Rounded.TrackChanges, "No challenge right now", "You've skipped them all today. Fresh ones arrive tomorrow.")
                    else {
                        val done = d.today.status == ChallengeStatus.COMPLETED
                        OpCard(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primaryContainer) {
                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Tag("Today's 1%"); Tag(c.category.label); Tag("+${c.xpReward} XP", OnePercentTheme.colors.success)
                                }
                                Text(c.title, style = MaterialTheme.typography.headlineSmall)
                                BodyText(c.description)
                                c.instructions.forEachIndexed { i, step -> Text("${i + 1}. $step", style = MaterialTheme.typography.bodyMedium) }
                                if (done) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.CheckCircle, null, tint = OnePercentTheme.colors.success)
                                        Text("  Completed — nice work!", style = MaterialTheme.typography.titleSmall)
                                    }
                                } else {
                                    PrimaryButton("Mark complete", { vm.complete(c.id) }, Modifier.fillMaxWidth())
                                    SecondaryButton("Skip — show me another", { vm.skip(c.id) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.SkipNext)
                                }
                            }
                        }
                    }
                }
                item { Text("${d.completedTotal} challenge${if (d.completedTotal == 1) "" else "s"} completed so far", style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary) }
                item { SectionHeader("More to try") }
                items(d.picks, key = { it.id }) { c -> ChallengeTile(c, c.id in d.doneToday) { onOpen(c.id) } }
                item { SectionHeader("Your challenges", action = "Create", onAction = { if (d.isPremium) creating = true else onPremium() }) }
                if (d.custom.isEmpty()) item {
                    BodyText(if (d.isPremium) "Create challenges of your own. They work just like the daily ones." else "Premium lets you create unlimited custom challenges.")
                }
                items(d.custom, key = { it.id }) { c -> ChallengeTile(c, c.id in d.doneToday) { onOpen(c.id) } }
            }
        }
    }
    if (creating) CustomChallengeDialog(onDismiss = { creating = false }) { t, desc, cat, min, diff, steps ->
        vm.createCustom(t, desc, cat, min, diff, steps); creating = false
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomChallengeDialog(onDismiss: () -> Unit, onSave: (String, String, ChallengeCategory, Int, Difficulty, List<String>) -> Unit) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var steps by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf(ChallengeCategory.LIFESTYLE) }
    var minutes by remember { mutableIntStateOf(10) }
    var diff by remember { mutableStateOf(Difficulty.EASY) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New challenge") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                OpTextField(title, { title = it }, "Title")
                OpTextField(desc, { desc = it }, "Description")
                OpTextField(steps, { steps = it }, "Steps (one per line)", singleLine = false, minLines = 3)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ChallengeCategory.entries.forEach { c -> SelectChip(c.label, cat == c, { cat = c }) }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(5, 10, 20, 30, 60).forEach { m -> SelectChip("$m min", minutes == m, { minutes = m }) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Difficulty.entries.forEach { dd -> SelectChip(dd.label, diff == dd, { diff = dd }) } }
            }
        },
        confirmButton = { TextButton({ onSave(title, desc, cat, minutes, diff, steps.lines()) }, enabled = title.isNotBlank()) { Text("Create") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun ChallengeDetailScreen(onBack: () -> Unit, vm: ChallengeDetailViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    Scaffold(topBar = { OpTopBar("Challenge", onBack) }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        StateContent(state, modifier = Modifier.padding(pad)) { d ->
            val c = d.challenge
            if (c == null) { EmptyState(Icons.Rounded.TrackChanges, "Challenge not found", "It may have been removed.", Modifier.padding(pad), "Go back", onBack); return@StateContent }
            Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Box(Modifier.size(72.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                    Icon(challengeIcon(c.category), null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                }
                Text(c.title, style = MaterialTheme.typography.headlineMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Tag(c.category.label); Tag(c.difficulty.label, OnePercentTheme.colors.warning)
                    if (c.minutes > 0) Tag("${c.minutes} min", OnePercentTheme.colors.textSecondary)
                    Tag("+${c.xpReward} XP", OnePercentTheme.colors.success)
                }
                BodyText(c.description)
                OpCard(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Text("How to do it", style = MaterialTheme.typography.titleMedium)
                        c.instructions.forEachIndexed { i, s -> Text("${i + 1}. $s", style = MaterialTheme.typography.bodyMedium) }
                    }
                }
                when (d.status) {
                    ChallengeStatus.COMPLETED -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = OnePercentTheme.colors.success); Text("  Completed today", style = MaterialTheme.typography.titleSmall)
                    }
                    else -> {
                        PrimaryButton("Mark complete", vm::complete, Modifier.fillMaxWidth())
                        if (d.status == null) SecondaryButton("Skip", { vm.skip(); onBack() }, Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
fun ChallengeHistoryScreen(onBack: () -> Unit, vm: ChallengeHistoryViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    Scaffold(topBar = { OpTopBar("Challenge history", onBack) }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        StateContent(state, modifier = Modifier.padding(pad)) { list ->
            if (list.isEmpty()) { EmptyState(Icons.Rounded.History, "No challenges yet", "Complete today's 1% challenge to start your history.", Modifier.padding(pad)); return@StateContent }
            LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                items(list, key = { it.entry.date.toString() + it.entry.challengeId }) { item ->
                    OpCard(Modifier.fillMaxWidth(), padding = PaddingValues(Spacing.sm)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(item.challenge?.title ?: "Challenge", style = MaterialTheme.typography.titleSmall)
                                Text(item.entry.date.short(), style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary)
                            }
                            if (item.entry.status == ChallengeStatus.COMPLETED) Tag("+${item.challenge?.xpReward ?: 0} XP", OnePercentTheme.colors.success)
                            else Tag("Skipped", OnePercentTheme.colors.textSecondary)
                        }
                    }
                }
            }
        }
    }
}
