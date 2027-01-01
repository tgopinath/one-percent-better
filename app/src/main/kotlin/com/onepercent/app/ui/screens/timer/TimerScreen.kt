package com.onepercent.app.ui.screens.timer

import com.baniantree.lang.tr
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import com.baniantree.lang.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import com.baniantree.lang.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.onepercent.app.data.repo.HabitRepository
import com.onepercent.app.data.timer.TimerRepository
import com.onepercent.app.data.timer.TimerResult
import com.onepercent.app.ui.navigation.HabitTimerRoute
import com.onepercent.designsystem.component.BodyText
import com.onepercent.designsystem.component.ConfettiBurst
import com.onepercent.designsystem.component.LoadingState
import com.onepercent.designsystem.component.OpCard
import com.onepercent.designsystem.component.OpTopBar
import com.onepercent.designsystem.component.PrimaryButton
import com.onepercent.designsystem.component.ProgressRing
import com.onepercent.designsystem.component.SecondaryButton
import com.onepercent.designsystem.component.SelectChip
import com.onepercent.designsystem.theme.OnePercentTheme
import com.onepercent.designsystem.theme.Spacing
import com.onepercent.domain.logic.HabitTimer
import com.onepercent.domain.logic.TimerSession
import com.onepercent.domain.model.Habit
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TimerViewModel @Inject constructor(
    handle: SavedStateHandle,
    habits: HabitRepository,
    private val timers: TimerRepository,
) : ViewModel() {
    val habitId = handle.toRoute<HabitTimerRoute>().habitId
    val habit: StateFlow<Habit?> = habits.habit(habitId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val session: StateFlow<TimerSession?> = timers.session.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    /** Set once the habit was checked off by this timer. */
    val result = MutableStateFlow<TimerResult?>(null)
    /** Minutes picked in the setup row; null = stopwatch. Starts from the habit's own timer length. */
    val picked = MutableStateFlow<Int?>(-1)

    fun now() = timers.nowMs()

    fun start(minutes: Int?) = viewModelScope.launch { result.value = null; timers.start(habitId, minutes) }
    fun pause() = viewModelScope.launch { timers.pause() }
    fun resume() = viewModelScope.launch { timers.resume() }
    fun cancel() = viewModelScope.launch { timers.cancel() }
    fun finish() = viewModelScope.launch { timers.finish()?.let { result.value = it } }
    fun finishIfDue() = viewModelScope.launch { timers.finishIfDue()?.let { result.value = it } }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitTimerScreen(onBack: () -> Unit, vm: TimerViewModel = hiltViewModel()) {
    val habit by vm.habit.collectAsStateWithLifecycle()
    val session by vm.session.collectAsStateWithLifecycle()
    val result by vm.result.collectAsStateWithLifecycle()
    val pickedRaw by vm.picked.collectAsStateWithLifecycle()
    val h = habit
    Scaffold(topBar = { OpTopBar(h?.title ?: "Timer", onBack) }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        if (h == null) { LoadingState(Modifier.padding(pad)); return@Scaffold }
        val accent = Color(h.color)
        val mine = session?.takeIf { it.habitId == vm.habitId }
        val other = session?.takeIf { it.habitId != vm.habitId }

        // Tick while a timer for this habit runs; the clock itself is wall time, so this only redraws.
        var now by remember { mutableLongStateOf(vm.now()) }
        LaunchedEffect(mine) {
            while (mine != null) {
                now = vm.now()
                if (mine.isFinished(now)) { vm.finishIfDue(); break }
                delay(200)
            }
        }
        // Keep the screen awake while timing, like a native timer.
        val view = LocalView.current
        DisposableEffect(mine?.isRunning == true) {
            view.keepScreenOn = mine?.isRunning == true
            onDispose { view.keepScreenOn = false }
        }

        Box(Modifier.fillMaxSize().padding(pad)) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.gutter).navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                val r = result
                if (r != null && mine == null) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = OnePercentTheme.colors.success, modifier = Modifier.padding(top = Spacing.xl).size(96.dp))
                    Text(if (r.completed) "${h.title} is checked off" else "Timer finished", style = MaterialTheme.typography.headlineSmall)
                    BodyText(r.note ?: "Nice work. Every minute counts.", center = true)
                    PrimaryButton("Done", onBack, Modifier.fillMaxWidth(), icon = Icons.Rounded.TaskAlt)
                    return@Column
                }

                if (mine == null) {
                    val picked = if (pickedRaw == -1) h.timerMinutes else pickedRaw
                    ProgressRing(0f, size = 240.dp, stroke = 14.dp, color = accent, secondColor = accent.copy(alpha = 0.6f)) {
                        TimeText(if (picked == null) "00:00" else HabitTimer.format(picked * 60_000L), if (picked == null) "Stopwatch" else "Countdown")
                    }
                    if (other != null) {
                        OpCard(Modifier.fillMaxWidth(), color = OnePercentTheme.colors.warning.copy(alpha = 0.12f)) {
                            BodyText("Another habit's timer is running. Starting this one stops it without checking that habit in.")
                        }
                    }
                    Text("How long?", style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth())
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.xs), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        SelectChip("Stopwatch", picked == null, { vm.picked.value = null })
                        (HabitTimer.PRESETS + listOfNotNull(h.timerMinutes)).distinct().sorted().forEach { m ->
                            SelectChip("$m min", picked == m, { vm.picked.value = m })
                        }
                    }
                    BodyText(
                        if (picked == null) "Counts up. Tap \"Check in\" when you're done."
                        else "When it reaches zero, ${h.title} is checked off for today, even if the app is closed.",
                    )
                    PrimaryButton("Start", { vm.start(picked) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.PlayArrow)
                    return@Column
                }

                val elapsed = mine.elapsedMs(now)
                val remaining = mine.remainingMs(now)
                ProgressRing(if (mine.isCountdown) mine.progress(now) else 0f, size = 260.dp, stroke = 14.dp, color = accent, secondColor = accent.copy(alpha = 0.6f)) {
                    TimeText(
                        if (remaining != null) HabitTimer.format(remaining, roundUp = true) else HabitTimer.format(elapsed),
                        when {
                            !mine.isRunning -> "Paused"
                            mine.isCountdown -> "of ${mine.targetSeconds!! / 60} min"
                            else -> "Stopwatch"
                        },
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), modifier = Modifier.fillMaxWidth()) {
                    if (mine.isRunning) SecondaryButton("Pause", vm::pause, Modifier.weight(1f), icon = Icons.Rounded.Pause)
                    else SecondaryButton("Resume", vm::resume, Modifier.weight(1f), icon = Icons.Rounded.PlayArrow)
                    SecondaryButton("Stop", vm::cancel, Modifier.weight(1f), icon = Icons.Rounded.Stop)
                }
                PrimaryButton(if (mine.isCountdown) "Check in now" else "Check in", vm::finish, Modifier.fillMaxWidth(), icon = Icons.Rounded.TaskAlt)
                BodyText(
                    if (mine.isCountdown) "You can leave this screen. The timer keeps going and checks ${h.title} off when it ends."
                    else "You can leave this screen; the stopwatch keeps counting.",
                    center = true,
                )
            }
            if (result?.completed == true) ConfettiBurst(result!!)
        }
    }
}

@Composable
private fun TimeText(time: String, caption: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite; contentDescription = tr("$time, $caption") }) {
        Text(time, fontSize = 52.sp, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"))
        Text(caption, style = MaterialTheme.typography.labelLarge, color = OnePercentTheme.colors.textSecondary)
    }
}

/** Small "timer running" card for the home screen. */
@Composable
fun RunningTimerCard(session: TimerSession, title: String, color: Color, nowMs: () -> Long, onOpen: () -> Unit) {
    var now by remember { mutableLongStateOf(nowMs()) }
    LaunchedEffect(session) { while (true) { now = nowMs(); delay(500) } }
    OpCard(Modifier.fillMaxWidth(), onClick = onOpen, color = color.copy(alpha = 0.10f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Icon(Icons.Rounded.Timer, null, tint = color)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(if (session.isRunning) "Timer running" else "Timer paused", style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary)
            }
            val t = session.remainingMs(now)?.let { HabitTimer.format(it, roundUp = true) } ?: HabitTimer.format(session.elapsedMs(now))
            Text(t, style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"), color = color)
        }
    }
}
