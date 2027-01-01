package com.onepercent.app.ui.screens.shields

import com.baniantree.lang.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import com.baniantree.lang.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import com.baniantree.lang.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onepercent.app.data.repo.ShieldState
import com.onepercent.app.ui.common.StateContent
import com.onepercent.app.ui.common.short
import com.onepercent.designsystem.component.BodyText
import com.onepercent.designsystem.component.OpCard
import com.onepercent.designsystem.component.OpTextField
import com.onepercent.designsystem.component.OpTopBar
import com.onepercent.designsystem.component.PrimaryButton
import com.onepercent.designsystem.component.ProgressBar
import com.onepercent.designsystem.component.SecondaryButton
import com.onepercent.designsystem.component.SectionHeader
import com.onepercent.designsystem.component.SelectChip
import com.onepercent.designsystem.component.Tag
import com.onepercent.designsystem.theme.OnePercentTheme
import com.onepercent.designsystem.theme.Spacing
import com.onepercent.domain.content.ThemedChallenges
import com.onepercent.domain.logic.ShieldPolicy
import com.onepercent.domain.model.ShieldReason
import com.onepercent.domain.model.StreakShield
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Shield colour: a calm teal that reads as "protected" in light and dark themes. */
val ShieldColor = Color(0xFF26A69A)

fun shieldIcon(reason: ShieldReason): ImageVector = when (reason) {
    ShieldReason.FESTIVAL -> Icons.Rounded.Celebration
    ShieldReason.EXAMS -> Icons.Rounded.MenuBook
    ShieldReason.TRAVEL -> Icons.Rounded.Flight
    ShieldReason.ILLNESS -> Icons.Rounded.Healing
    ShieldReason.OTHER -> Icons.Rounded.Shield
}

fun StreakShield.rangeText(): String = if (start == end) start.short() else "${start.short()} – ${end.short()}"

@Composable
fun ShieldsScreen(onBack: () -> Unit, vm: ShieldViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val form by vm.form.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var confirmEnd by remember { mutableStateOf<StreakShield?>(null) }
    LaunchedEffect(message) { message?.let { snackbar.showSnackbar(tr(it)); vm.messageShown() } }

    Scaffold(
        topBar = { OpTopBar("Streak shields", onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        StateContent(state, modifier = Modifier.padding(pad)) { s ->
            LazyColumn(
                Modifier.padding(pad),
                contentPadding = PaddingValues(Spacing.gutter, Spacing.sm, Spacing.gutter, Spacing.xl),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                item { AllowanceCard(s, vm::openForm) }
                s.active?.let { a ->
                    item { SectionHeader("On now") }
                    item { ActiveShieldCard(a, s.today, { confirmEnd = a }, { on -> vm.setThemedChallenges(a.id, on) }) }
                }
                if (s.upcoming.isNotEmpty()) {
                    item { SectionHeader("Coming up") }
                    items(s.upcoming, key = { it.id }) { sh -> ShieldRow(sh, actionLabel = "Remove") { vm.delete(sh.id) } }
                }
                if (s.past.isNotEmpty()) {
                    item { SectionHeader("Earlier") }
                    items(s.past.take(12), key = { it.id }) { sh -> ShieldRow(sh) }
                }
                if (s.shields.isEmpty()) item {
                    BodyText("No shields yet. Add one before a festival, an exam week or a trip, and missed days in it won't break your streaks.", center = true)
                }
            }
        }
    }
    if (form.open) NewShieldSheet(form, vm, (state as? com.onepercent.app.ui.common.UiState.Ready)?.data?.availableNow ?: 0)
    confirmEnd?.let { sh ->
        AlertDialog(
            onDismissRequest = { confirmEnd = null },
            title = { Text("End ${sh.name} shield?") },
            text = { Text("From today, missed days count again. Unused shield-days go back to your bank.") },
            confirmButton = { TextButton({ vm.endEarly(sh.id); confirmEnd = null }) { Text("End shield") } },
            dismissButton = { TextButton({ confirmEnd = null }) { Text("Keep it") } },
        )
    }
}

@Composable
private fun AllowanceCard(s: ShieldState, onAdd: () -> Unit) {
    OpCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(ShieldColor.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Shield, null, tint = ShieldColor)
                }
                Column(Modifier.weight(1f)) {
                    Text("${s.availableNow} shield-day${if (s.availableNow == 1) "" else "s"} available", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                    Text("this month", style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary)
                }
            }
            ProgressBar(s.availableNow / ShieldPolicy.BANK_CAP.toFloat(), color = ShieldColor)
            BodyText(
                "Protect your streaks during festivals, exams, travel or illness. You get ${ShieldPolicy.MONTHLY_GRANT} free shield-days " +
                    "every month; unused ones roll over, up to ${ShieldPolicy.BANK_CAP}. Missed days inside a shield don't break streaks or lower your stats. " +
                    "Shields never add XP: that still comes from showing up.",
            )
            PrimaryButton("Add a shield", onAdd, Modifier.fillMaxWidth(), icon = Icons.Rounded.Add)
        }
    }
}

@Composable
private fun ActiveShieldCard(s: StreakShield, today: LocalDate, onEnd: () -> Unit, onThemed: (Boolean) -> Unit) {
    OpCard(Modifier.fillMaxWidth(), color = ShieldColor.copy(alpha = 0.10f)) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Icon(shieldIcon(s.reason), null, tint = ShieldColor)
                Column(Modifier.weight(1f)) {
                    Text(s.name, style = MaterialTheme.typography.titleMedium)
                    val day = (today.toEpochDay() - s.start.toEpochDay() + 1).toInt()
                    Text("${s.rangeText()} · day $day of ${s.days}", style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary)
                }
                Tag("Shielded", ShieldColor)
            }
            if (ThemedChallenges.forShield(s.reason, s.festival).isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Themed daily challenges", style = MaterialTheme.typography.bodyLarge)
                        Text(themeExample(s), style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary)
                    }
                    Switch(s.themedChallenges, onThemed)
                }
            }
            SecondaryButton("End shield now", onEnd, Modifier.fillMaxWidth())
        }
    }
}

private fun themeExample(s: StreakShield): String =
    ThemedChallenges.forShield(s.reason, s.festival).firstOrNull()?.let { "e.g. \"${it.title}\"" } ?: ""

@Composable
private fun ShieldRow(s: StreakShield, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    OpCard(Modifier.fillMaxWidth(), padding = PaddingValues(Spacing.sm)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(ShieldColor.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                Icon(shieldIcon(s.reason), null, tint = ShieldColor, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(s.name, style = MaterialTheme.typography.titleSmall)
                Text("${s.rangeText()} · ${s.days} day${if (s.days == 1) "" else "s"}", style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary)
            }
            if (actionLabel != null && onAction != null) TextButton(onAction) { Text(actionLabel) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun NewShieldSheet(f: ShieldForm, vm: ShieldViewModel, available: Int) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pickDates by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = vm::closeForm, sheetState = sheet, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter).padding(bottom = Spacing.lg).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text("New streak shield", style = MaterialTheme.typography.titleLarge)
            Text("What's it for?", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                ShieldSuggestion.all.forEach { s -> SelectChip(s.label, f.suggestion == s, { vm.pick(s) }) }
            }
            f.festival?.let { BodyText(it.hint) }
            OpTextField(f.name, vm::setName, "Name", placeholder = "e.g. Semester exams, Goa trip")
            Text("Dates", style = MaterialTheme.typography.titleSmall)
            OpCard(Modifier.fillMaxWidth(), onClick = { pickDates = true }, padding = PaddingValues(Spacing.sm)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Icon(Icons.Rounded.CalendarMonth, null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        if (f.start != null && f.end != null) "${f.start.short()} – ${f.end.short()} · ${f.days} day${if (f.days == 1) "" else "s"}" else "Pick the start and end dates",
                        style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f),
                    )
                }
            }
            if (f.festival != null && f.festival.fixedStart == null) {
                BodyText("${f.festival.label} moves every year, so check this year's dates and pick them here.")
            }
            if (f.hasTheme) Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Themed daily challenges", style = MaterialTheme.typography.bodyLarge)
                    Text(ThemedChallenges.forShield(f.reason, f.festival).first().title.let { "e.g. \"$it\"" }, style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary)
                }
                Switch(f.themed, vm::setThemed)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Icon(Icons.Rounded.WbSunny, null, tint = OnePercentTheme.colors.warning, modifier = Modifier.size(18.dp))
                Text("$available shield-day${if (available == 1) "" else "s"} left this month. Days in later months use those months' days.", style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary)
            }
            f.problems.forEach { p -> Text(p.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
            PrimaryButton("Shield ${if (f.days > 0) "${f.days} day${if (f.days == 1) "" else "s"}" else "my streak"}", vm::save, Modifier.fillMaxWidth(), enabled = f.canSave, loading = f.saving, icon = Icons.Rounded.Shield)
        }
    }
    if (pickDates) ShieldDatePicker(f, vm.today, onDismiss = { pickDates = false }) { a, b -> vm.setRange(a, b); pickDates = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShieldDatePicker(f: ShieldForm, today: LocalDate, onDismiss: () -> Unit, onPicked: (LocalDate, LocalDate) -> Unit) {
    fun LocalDate.ms() = atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
    fun Long.date() = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
    val earliest = today.minusDays(ShieldPolicy.MAX_BACKDATE_DAYS)
    val latest = today.plusDays(ShieldPolicy.MAX_LEAD_DAYS + ShieldPolicy.MAX_DAYS)
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = f.start?.ms(),
        initialSelectedEndDateMillis = f.end?.ms(),
        yearRange = today.year..latest.year,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis.date().let { !it.isBefore(earliest) && !it.isAfter(latest) }
            override fun isSelectableYear(year: Int): Boolean = year in today.year..latest.year
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val a = state.selectedStartDateMillis?.date() ?: return@TextButton
                    onPicked(a, state.selectedEndDateMillis?.date() ?: a)
                },
                enabled = state.selectedStartDateMillis != null,
            ) { Text("OK") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    ) {
        DateRangePicker(state, Modifier.weight(1f), title = { Text("Shield dates", Modifier.padding(start = 24.dp, top = 16.dp)) })
    }
}
