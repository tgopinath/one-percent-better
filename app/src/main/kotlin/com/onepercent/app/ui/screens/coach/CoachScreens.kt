package com.onepercent.app.ui.screens.coach

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.onepercent.app.data.coach.Narrator
import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.prefs.SettingsStore
import com.onepercent.app.ui.navigation.LessonRoute
import com.onepercent.designsystem.component.BodyText
import com.onepercent.designsystem.component.EmptyState
import com.onepercent.designsystem.component.OpCard
import com.onepercent.designsystem.component.OpTopBar
import com.onepercent.designsystem.component.PrimaryButton
import com.onepercent.designsystem.component.ProgressBar
import com.onepercent.designsystem.component.SecondaryButton
import com.onepercent.designsystem.component.SelectChip
import com.onepercent.designsystem.component.Tag
import com.onepercent.designsystem.theme.OnePercentTheme
import com.onepercent.designsystem.theme.Spacing
import com.onepercent.domain.content.Coaching
import com.onepercent.domain.content.Course
import com.onepercent.domain.logic.CoachingProgress
import com.onepercent.domain.logic.LessonState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

private fun courseIcon(key: String) = when (key) { "sprout" -> Icons.Rounded.Spa; "refresh" -> Icons.Rounded.Refresh; else -> Icons.Rounded.School }

@HiltViewModel
class CoachViewModel @Inject constructor(private val settings: SettingsStore, private val time: TimeProvider) : ViewModel() {
    val done: StateFlow<Set<String>?> = settings.coachDone.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val today: LocalDate get() = time.today()
    fun restart(courseId: String) = viewModelScope.launch { settings.resetCoach(courseId) }
}

/** Course list with progress, for the Discover tab and the coaching screen. */
@Composable
fun CoachScreen(onBack: () -> Unit, onLesson: (String, Int) -> Unit, vm: CoachViewModel = hiltViewModel()) {
    val rows by vm.done.collectAsStateWithLifecycle()
    Scaffold(topBar = { OpTopBar("Guided coaching", onBack) }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        val all = rows ?: return@Scaffold
        Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            BodyText("Short daily lessons on building habits that last. One lesson opens each day; tap Listen to hear it read aloud.")
            Coaching.courses.forEach { c ->
                val done = CoachingProgress.decode(all, c.id)
                OpCard(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                                Icon(courseIcon(c.icon), null, tint = MaterialTheme.colorScheme.primary)
                            }
                            Column(Modifier.weight(1f)) {
                                Text(c.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                                Text(c.subtitle, style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary)
                            }
                        }
                        ProgressBar(CoachingProgress.completed(c, done) / c.days.toFloat())
                        Text("${CoachingProgress.completed(c, done)} of ${c.days} days", style = MaterialTheme.typography.labelSmall, color = OnePercentTheme.colors.textSecondary)
                        c.lessons.forEachIndexed { i, l ->
                            val st = CoachingProgress.state(c, i, done, vm.today)
                            LessonRow(l.title, l.minutes, st) { onLesson(c.id, i) }
                        }
                        if (CoachingProgress.isComplete(c, done)) TextButton({ vm.restart(c.id) }) { Text("Start this course again") }
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonRow(title: String, minutes: Int, st: LessonState, onOpen: () -> Unit) {
    val open = st == LessonState.DONE || st == LessonState.AVAILABLE
    OpCard(Modifier.fillMaxWidth(), onClick = if (open) onOpen else null, padding = PaddingValues(horizontal = Spacing.sm, vertical = 10.dp), color = if (st == LessonState.AVAILABLE) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Icon(
                when (st) { LessonState.DONE -> Icons.Rounded.CheckCircle; LessonState.AVAILABLE -> Icons.Rounded.PlayArrow; else -> Icons.Rounded.Lock },
                null, tint = if (open) MaterialTheme.colorScheme.primary else OnePercentTheme.colors.textSecondary, modifier = Modifier.size(20.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = if (open) MaterialTheme.colorScheme.onSurface else OnePercentTheme.colors.textSecondary)
                Text(
                    when (st) { LessonState.DONE -> "Done · replay any time"; LessonState.AVAILABLE -> "$minutes min · ready today"; LessonState.TOMORROW -> "Opens tomorrow"; LessonState.LOCKED -> "Finish the lesson before" },
                    style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary,
                )
            }
        }
    }
}

/** Discover-tab entry card: shows the next lesson of the first unfinished course. */
@Composable
fun CoachingCard(onOpen: () -> Unit, vm: CoachViewModel = hiltViewModel()) {
    val rows by vm.done.collectAsStateWithLifecycle()
    val all = rows ?: emptySet()
    val course = Coaching.courses.firstOrNull { !CoachingProgress.isComplete(it, CoachingProgress.decode(all, it.id)) } ?: Coaching.startSmall
    val done = CoachingProgress.decode(all, course.id)
    val next = CoachingProgress.current(course, done)
    OpCard(Modifier.fillMaxWidth(), onClick = onOpen, color = MaterialTheme.colorScheme.primaryContainer) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Headphones, null, tint = MaterialTheme.colorScheme.onPrimary)
            }
            Column(Modifier.weight(1f)) {
                Text("Guided coaching", style = MaterialTheme.typography.titleSmall)
                Text(
                    if (next == null) "${course.title} complete. Try another course."
                    else "${course.title} · ${course.lessons[next].title}",
                    style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary,
                )
                Text("Read or listen · ${CoachingProgress.completed(course, done)}/${course.days} days", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

// ---------------------------------------------------------------- Lesson

@HiltViewModel
class LessonViewModel @Inject constructor(
    handle: SavedStateHandle,
    private val settings: SettingsStore,
    private val time: TimeProvider,
    @ApplicationContext context: Context,
) : ViewModel() {
    private val route = handle.toRoute<LessonRoute>()
    val course: Course? = Coaching.byId(route.courseId)
    val index = route.index
    val narrator = Narrator(context)
    val rate: StateFlow<Float> = settings.ttsRate.stateIn(viewModelScope, SharingStarted.Eagerly, 1f)
    val state: StateFlow<LessonState?> = settings.coachDone.map { rows ->
        course?.let { CoachingProgress.state(it, index, CoachingProgress.decode(rows, it.id), time.today()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun listen() {
        val c = course ?: return
        narrator.setRate(rate.value)
        narrator.speak(Coaching.script(c.lessons[index]))
    }
    fun stop() = narrator.stop()
    fun setRate(r: Float) = viewModelScope.launch {
        settings.setTtsRate(r); narrator.setRate(r)
        if (narrator.status.value == Narrator.Status.SPEAKING) { val p = narrator.paragraph.value.coerceAtLeast(0); course?.let { narrator.speak(Coaching.script(it.lessons[index]), p) } }
    }
    fun markDone(onDone: () -> Unit) = viewModelScope.launch {
        course?.let { settings.addCoachDone(CoachingProgress.encode(it.id, index, time.today())) }
        narrator.stop(); onDone()
    }

    override fun onCleared() = narrator.shutdown()
}

@Composable
fun LessonScreen(onBack: () -> Unit, vm: LessonViewModel = hiltViewModel()) {
    val c = vm.course
    val st by vm.state.collectAsStateWithLifecycle()
    val status by vm.narrator.status.collectAsStateWithLifecycle()
    val para by vm.narrator.paragraph.collectAsStateWithLifecycle()
    val rate by vm.rate.collectAsStateWithLifecycle()
    DisposableEffect(Unit) { onDispose { vm.stop() } }
    Scaffold(topBar = { OpTopBar(c?.title ?: "Lesson", onBack) }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        if (c == null || vm.index !in c.lessons.indices) { EmptyState(Icons.Rounded.School, "Lesson not found", "It may have been removed.", Modifier.padding(pad), "Go back", onBack); return@Scaffold }
        val l = c.lessons[vm.index]
        if (st == LessonState.LOCKED || st == LessonState.TOMORROW) {
            EmptyState(Icons.Rounded.Lock, if (st == LessonState.TOMORROW) "Opens tomorrow" else "Not yet", "One lesson a day gives each idea time to sink in.", Modifier.padding(pad), "Go back", onBack); return@Scaffold
        }
        // Paragraph 0 of the script is the title, so body paragraph i is script index i + 1.
        Column(Modifier.fillMaxSize().padding(pad)) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter, vertical = Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Tag("Day ${vm.index + 1} of ${c.days}"); Tag("${l.minutes} min", OnePercentTheme.colors.textSecondary) }
                Text(l.title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
                OpCard(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Headphones, null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                when (status) {
                                    Narrator.Status.LOADING -> "  Preparing voice…"
                                    Narrator.Status.UNAVAILABLE -> "  Read-aloud isn't available on this phone"
                                    Narrator.Status.SPEAKING -> "  Listening"
                                    Narrator.Status.READY -> "  Listen to this lesson"
                                },
                                style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f),
                            )
                        }
                        if (status == Narrator.Status.SPEAKING) SecondaryButton("Stop", vm::stop, Modifier.fillMaxWidth(), icon = Icons.Rounded.Stop)
                        else PrimaryButton("Listen", vm::listen, Modifier.fillMaxWidth(), enabled = status == Narrator.Status.READY, icon = Icons.Rounded.PlayArrow)
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                            Text("Speed", style = MaterialTheme.typography.labelMedium, color = OnePercentTheme.colors.textSecondary)
                            listOf(0.8f to "Slow", 1f to "Normal", 1.25f to "Fast").forEach { (r, label) -> SelectChip(label, rate == r, { vm.setRate(r) }) }
                        }
                    }
                }
                l.paragraphs.forEachIndexed { i, p ->
                    val speaking = para == i + 1
                    Text(
                        p, style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .background(if (speaking) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.background).padding(if (speaking) 8.dp else 0.dp),
                    )
                }
                OpCard(Modifier.fillMaxWidth(), color = if (para == l.paragraphs.size + 1) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Text("Today's step", style = MaterialTheme.typography.titleMedium)
                        Text(l.step, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            if (st == LessonState.DONE) SecondaryButton("Lesson done", onBack, Modifier.fillMaxWidth().navigationBarsPadding().padding(Spacing.gutter), icon = Icons.Rounded.CheckCircle)
            else PrimaryButton("Mark lesson done", { vm.markDone(onBack) }, Modifier.fillMaxWidth().navigationBarsPadding().padding(Spacing.gutter), icon = Icons.Rounded.TaskAlt)
        }
    }
}
