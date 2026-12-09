package com.onepercent.app.ui.screens.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onepercent.app.ui.common.habitIcon
import com.onepercent.app.ui.common.pretty
import com.onepercent.designsystem.component.BodyText
import com.onepercent.designsystem.component.OpCard
import com.onepercent.designsystem.component.OptionCard
import com.onepercent.designsystem.component.PrimaryButton
import com.onepercent.designsystem.component.ProgressBar
import com.onepercent.designsystem.component.SelectChip
import com.onepercent.designsystem.component.Tag
import com.onepercent.designsystem.theme.OnePercentTheme
import com.onepercent.designsystem.theme.Spacing
import com.onepercent.domain.model.Goal
import java.time.LocalTime

private val goalEmoji = mapOf(
    Goal.FITNESS to "💪", Goal.MENTAL_HEALTH to "🧠", Goal.DISCIPLINE to "🎯", Goal.SKILLS to "📚",
    Goal.PRODUCTIVITY to "⚡", Goal.FINANCE to "💰", Goal.RELATIONSHIPS to "❤️", Goal.LIFESTYLE to "🌿",
)

@Composable
private fun Step(
    step: Int,
    title: String,
    subtitle: String,
    cta: String,
    ctaEnabled: Boolean,
    onBack: (() -> Unit)?,
    onNext: () -> Unit,
    loading: Boolean = false,
    content: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.xs, vertical = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } else Spacer(Modifier.size(48.dp))
            ProgressBar(step / 4f, Modifier.weight(1f).padding(horizontal = Spacing.sm), height = 6.dp)
            Text("$step/4", style = MaterialTheme.typography.labelMedium, color = OnePercentTheme.colors.textSecondary, modifier = Modifier.padding(end = Spacing.md))
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Spacer(Modifier.height(Spacing.xs))
            Text(title, style = MaterialTheme.typography.headlineMedium)
            BodyText(subtitle)
            content()
            Spacer(Modifier.height(Spacing.md))
        }
        PrimaryButton(cta, onNext, Modifier.fillMaxWidth().padding(Spacing.gutter), enabled = ctaEnabled, loading = loading)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoalsScreen(vm: OnboardingViewModel, onNext: () -> Unit) {
    val s by vm.state.collectAsStateWithLifecycle()
    Step(
        1, if (s.name.isNotBlank()) "Hi ${s.name}, what do you want to improve?" else "What do you want to improve?",
        "Pick as many as you like. We'll tailor your habits and daily challenges.",
        "Continue", s.goals.isNotEmpty(), null, onNext,
    ) {
        Goal.entries.forEach { g -> OptionCard(g.label, g in s.goals, { vm.toggleGoal(g) }, leading = goalEmoji[g]) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LifestyleScreen(vm: OnboardingViewModel, onBack: () -> Unit, onNext: () -> Unit) {
    val s by vm.state.collectAsStateWithLifecycle()
    Step(2, "Tell us about your routine", "This helps us suggest habits that fit your life.", "Continue",
        s.currentHabits.isNotBlank() && s.minutes > 0 && s.challenge.isNotBlank() && s.reminder != null, onBack, onNext) {
        Question("How many habits do you follow today?") {
            listOf("None yet", "1–2", "3–5", "More than 5").forEach { SelectChip(it, s.currentHabits == it, { vm.setCurrent(it) }) }
        }
        Question("How much time can you give each day?") {
            listOf(5 to "5 min", 15 to "15 min", 30 to "30 min", 60 to "1 hour+").forEach { (m, l) -> SelectChip(l, s.minutes == m, { vm.setMinutes(m) }) }
        }
        Question("What's your biggest challenge?") {
            listOf("Staying motivated", "Finding time", "Remembering", "Starting", "Being consistent").forEach { SelectChip(it, s.challenge == it, { vm.setChallenge(it) }) }
        }
        Question("When do you like reminders?") {
            listOf(LocalTime.of(7, 0) to "Early morning", LocalTime.of(9, 0) to "Morning", LocalTime.of(13, 0) to "Afternoon", LocalTime.of(19, 0) to "Evening")
                .forEach { (t, l) -> SelectChip("$l · ${t.pretty()}", s.reminder == t, { vm.setReminder(t) }) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Question(title: String, chips: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) { chips() }
    }
}

@Composable
fun CommitmentScreen(vm: OnboardingViewModel, onBack: () -> Unit, onNext: () -> Unit) {
    val s by vm.state.collectAsStateWithLifecycle()
    Step(3, "Your daily commitment", "How many small improvements will you aim for each day? You can change this any time.", "Continue", true, onBack, {
        vm.prepareRecommendations(); onNext()
    }) {
        OpCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.lg)) {
                    FilledTonalIconButton(onClick = { vm.setCommitment(s.commitment - 1) }, enabled = s.commitment > 1) { Icon(Icons.Rounded.Remove, "Fewer") }
                    Text("${s.commitment}", style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.primary)
                    FilledTonalIconButton(onClick = { vm.setCommitment(s.commitment + 1) }, enabled = s.commitment < 10) { Icon(Icons.Rounded.Add, "More") }
                }
                Text("small improvements a day", style = MaterialTheme.typography.titleMedium)
                BodyText(
                    when {
                        s.commitment <= 2 -> "A gentle start. Perfect for building momentum."
                        s.commitment <= 4 -> "A balanced target most people can keep up."
                        else -> "Ambitious! Remember: missing a day is fine. Restarting is what counts."
                    },
                    center = true,
                )
            }
        }
        OpCard(color = MaterialTheme.colorScheme.primaryContainer) {
            BodyText("Habits you complete and the daily 1% challenge both count as improvements. Reach your target to grow your streak.")
        }
    }
}

@Composable
fun FirstHabitsScreen(vm: OnboardingViewModel, onBack: () -> Unit, onDone: () -> Unit) {
    val s by vm.state.collectAsStateWithLifecycle()
    Step(4, "Your first habits", "Based on your answers, here are three easy places to start. Tap to keep or remove.", if (s.chosen.isEmpty()) "Skip for now" else "Start my journey", true, onBack, { vm.finish(onDone) }, loading = s.saving) {
        s.recommended.forEach { t ->
            val chosen = t.id in s.chosen
            OpCard(Modifier.fillMaxWidth(), onClick = { vm.toggleTemplate(t.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Box(Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                        Icon(habitIcon(t.icon), null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(t.title, style = MaterialTheme.typography.titleMedium)
                        Text(t.description, style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Tag(t.category.label); Tag(t.difficulty.label, Color(0xFF20B486)) }
                    }
                    Icon(if (chosen) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, if (chosen) "Selected" else "Not selected", tint = if (chosen) MaterialTheme.colorScheme.primary else OnePercentTheme.colors.textSecondary)
                }
            }
        }
        BodyText("You can add, edit or remove habits any time from the Habits tab.")
    }
}
