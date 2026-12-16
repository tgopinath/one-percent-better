package com.onepercent.app.ui.screens.habits

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.core.friendlyMessage
import com.onepercent.app.data.prefs.SettingsStore
import com.onepercent.app.data.repo.GrowthRepository
import com.onepercent.app.data.repo.GrowthSnapshot
import com.onepercent.app.data.repo.HabitRepository
import com.onepercent.app.data.repo.ShieldRepository
import com.onepercent.app.ui.common.UiState
import com.onepercent.app.ui.common.asUiState
import com.onepercent.app.ui.components.HabitRow
import com.onepercent.app.ui.navigation.HabitDetailRoute
import com.onepercent.app.ui.navigation.HabitEditRoute
import com.onepercent.app.ui.navigation.HabitHistoryRoute
import com.onepercent.domain.content.HabitColors
import com.onepercent.domain.content.HabitIcons
import com.onepercent.domain.content.HabitTemplates
import com.onepercent.domain.logic.HabitStrength
import com.onepercent.domain.logic.HabitTimer
import com.onepercent.domain.logic.PeriodProgress
import com.onepercent.domain.logic.Schedule
import com.onepercent.domain.logic.Streak
import com.onepercent.domain.logic.StreakCalculator
import com.onepercent.domain.model.Completion
import com.onepercent.domain.model.Difficulty
import com.onepercent.domain.model.Frequency
import com.onepercent.domain.model.Habit
import com.onepercent.domain.model.HabitCategory
import com.onepercent.domain.model.HabitStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import javax.inject.Inject

// ---------- List ----------

data class HabitListData(val active: List<HabitRow>, val paused: List<HabitRow>, val archived: List<HabitRow>, val isPremium: Boolean)

@HiltViewModel
class HabitListViewModel @Inject constructor(
    growth: GrowthRepository,
    settings: SettingsStore,
    private val habits: HabitRepository,
    private val time: TimeProvider,
) : ViewModel() {
    val state: StateFlow<UiState<HabitListData>> = combine(growth.snapshot, settings.settings) { s, prefs ->
        fun rows(status: HabitStatus) = s.habits.filter { it.status == status }.map { h ->
            val dates = s.calc.doneDates(h.id)
            val ws = Schedule.weekStart(s.today)
            HabitRow(
                h, s.calc.isDone(h.id, s.today), StreakCalculator.forHabit(h, dates, s.today, s.shields), dates.count { !it.isBefore(ws) },
                strength = HabitStrength.percent(HabitStrength.score(h, dates, s.today, s.shields)),
            )
        }
        HabitListData(rows(HabitStatus.ACTIVE), rows(HabitStatus.PAUSED), rows(HabitStatus.ARCHIVED), prefs.isPremium(time.now()))
    }.asUiState().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

    fun toggle(id: String) = viewModelScope.launch { runCatching { habits.toggle(id, time.today()) } }
}

// ---------- Create / edit ----------

enum class FrequencyKind(val label: String) { DAILY("Every day"), WEEKDAYS("Specific days"), TIMES("Times a week"), DATES("Selected dates") }

data class HabitForm(
    val id: String? = null,
    val title: String = "",
    val description: String = "",
    val category: HabitCategory = HabitCategory.HEALTH,
    val icon: String = HabitIcons.all.first(),
    val color: Long = HabitColors.all.first(),
    val kind: FrequencyKind = FrequencyKind.DAILY,
    val weekdays: Set<DayOfWeek> = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
    val timesPerWeek: Int = 3,
    val dates: Set<LocalDate> = emptySet(),
    val startDate: LocalDate = LocalDate.now(),
    val reminder: LocalTime? = null,
    val weeklyTarget: Int? = null,
    val difficulty: Difficulty = Difficulty.EASY,
    val notes: String = "",
    /** Countdown length for the habit timer; null = off (stopwatch only). */
    val timerMinutes: Int? = null,
    /** True once the user picked a timer, so we stop suggesting one from the name. */
    val timerTouched: Boolean = false,
    val titleError: String? = null,
    val error: String? = null,
    val saving: Boolean = false,
    val loading: Boolean = true,
    val original: Habit? = null,
)

@HiltViewModel
class HabitEditViewModel @Inject constructor(
    handle: SavedStateHandle,
    private val habits: HabitRepository,
    private val time: TimeProvider,
) : ViewModel() {
    private val route = handle.toRoute<HabitEditRoute>()
    private val _form = MutableStateFlow(HabitForm(startDate = time.today()))
    val form: StateFlow<HabitForm> = _form
    val isEdit = route.habitId != null

    init {
        viewModelScope.launch {
            val existing = route.habitId?.let { habits.habit(it).first() }
            val template = route.templateId?.let(HabitTemplates::byId)
            _form.update { f ->
                when {
                    existing != null -> fromHabit(existing)
                    template != null -> f.copy(
                        title = template.title, description = template.description, category = template.category, icon = template.icon,
                        difficulty = template.difficulty, reminder = template.suggestedTime, loading = false,
                        timerMinutes = HabitTimer.minutesInTitle(template.title),
                    ).withFrequency(template.frequency)
                    else -> f.copy(loading = false)
                }
            }
        }
    }

    private fun fromHabit(h: Habit) = HabitForm(
        id = h.id, title = h.title, description = h.description, category = h.category, icon = h.icon, color = h.color,
        startDate = h.startDate, reminder = h.reminderTime, weeklyTarget = h.weeklyTarget, difficulty = h.difficulty, notes = h.notes,
        timerMinutes = h.timerMinutes, timerTouched = true, loading = false, original = h,
    ).withFrequency(h.frequency)

    private fun HabitForm.withFrequency(f: Frequency) = when (f) {
        Frequency.Daily -> copy(kind = FrequencyKind.DAILY)
        is Frequency.Weekdays -> copy(kind = FrequencyKind.WEEKDAYS, weekdays = f.days)
        is Frequency.TimesPerWeek -> copy(kind = FrequencyKind.TIMES, timesPerWeek = f.times)
        is Frequency.SelectedDates -> copy(kind = FrequencyKind.DATES, dates = f.dates)
    }

    fun update(transform: (HabitForm) -> HabitForm) = _form.update { old ->
        val f = transform(old).copy(error = null)
        // "Read 20 min" suggests a 20-minute timer until the user chooses one themselves.
        if (!f.timerTouched && f.title != old.title) f.copy(timerMinutes = HabitTimer.minutesInTitle(f.title)) else f
    }

    fun setTimer(minutes: Int?) = _form.update { it.copy(timerMinutes = minutes, timerTouched = true) }

    fun save(onDone: () -> Unit) {
        val f = _form.value
        val titleErr = when {
            f.title.isBlank() -> "Give your habit a name"
            f.title.length > 60 -> "Keep it under 60 characters"
            else -> null
        }
        val freqErr = when {
            f.kind == FrequencyKind.WEEKDAYS && f.weekdays.isEmpty() -> "Pick at least one day"
            f.kind == FrequencyKind.DATES && f.dates.isEmpty() -> "Pick at least one date"
            else -> null
        }
        if (titleErr != null || freqErr != null) { _form.update { it.copy(titleError = titleErr, error = freqErr) }; return }
        val frequency = when (f.kind) {
            FrequencyKind.DAILY -> Frequency.Daily
            FrequencyKind.WEEKDAYS -> Frequency.Weekdays(f.weekdays)
            FrequencyKind.TIMES -> Frequency.TimesPerWeek(f.timesPerWeek)
            FrequencyKind.DATES -> Frequency.SelectedDates(f.dates)
        }
        val base = f.original
        val habit = Habit(
            id = f.id ?: UUID.randomUUID().toString(), title = f.title.trim(), description = f.description.trim(), category = f.category,
            icon = f.icon, color = f.color, frequency = frequency, startDate = f.startDate, reminderTime = f.reminder,
            weeklyTarget = if (f.kind == FrequencyKind.TIMES) null else f.weeklyTarget, difficulty = f.difficulty,
            status = base?.status ?: HabitStatus.ACTIVE, notes = f.notes.trim(), pausedRanges = base?.pausedRanges.orEmpty(),
            archivedOn = base?.archivedOn, createdAt = base?.createdAt ?: time.now(), timerMinutes = f.timerMinutes,
        )
        _form.update { it.copy(saving = true) }
        viewModelScope.launch {
            runCatching { habits.save(habit) }
                .onSuccess { onDone() }
                .onFailure { e -> _form.update { it.copy(saving = false, error = e.friendlyMessage()) } }
        }
    }
}

// ---------- Details ----------

data class HabitDetailData(
    val habit: Habit,
    val streak: Streak,
    val doneToday: Boolean,
    val total: Int,
    val week: PeriodProgress,
    val month: PeriodProgress,
    val allTime: PeriodProgress,
    val doneDates: Set<LocalDate>,
    val today: LocalDate,
    /** Habit strength 0f..1f and its last 60 days for the trend chart. */
    val strength: Float = 0f,
    val strengthTrend: List<Float> = emptyList(),
    /** Change in strength, in points, over the last 30 days (positive = growing). */
    val strengthChange: Int = 0,
    val shieldedDates: Set<LocalDate> = emptySet(),
)

@HiltViewModel
class HabitDetailViewModel @Inject constructor(
    handle: SavedStateHandle,
    growth: GrowthRepository,
    private val habits: HabitRepository,
    private val time: TimeProvider,
) : ViewModel() {
    val habitId = handle.toRoute<HabitDetailRoute>().habitId

    val state: StateFlow<UiState<HabitDetailData?>> = growth.snapshot.map { s -> detail(s, habitId) }
        .asUiState().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

    fun toggleToday() = viewModelScope.launch { habits.toggle(habitId, time.today()) }
    fun pause() = viewModelScope.launch { habits.pause(habitId) }
    fun resume() = viewModelScope.launch { habits.resume(habitId) }
    fun archive() = viewModelScope.launch { habits.archive(habitId) }
    fun unarchive() = viewModelScope.launch { habits.unarchive(habitId) }
    fun delete(onDone: () -> Unit) = viewModelScope.launch { habits.delete(habitId); onDone() }
}

fun detail(s: GrowthSnapshot, id: String): HabitDetailData? {
    val h = s.habits.firstOrNull { it.id == id } ?: return null
    val dates = s.calc.doneDates(h.id)
    val series = HabitStrength.series(h, dates, s.today, s.shields)
    val trend = HabitStrength.trend(series, 60)
    val strength = series.lastOrNull()?.score ?: 0f
    val monthAgo = series.getOrNull(series.size - 31)?.score ?: 0f
    val first = s.today.withDayOfMonth(1)
    return HabitDetailData(
        habit = h,
        streak = StreakCalculator.forHabit(h, dates, s.today, s.shields),
        doneToday = h.id.let { s.calc.isDone(it, s.today) },
        total = dates.size,
        week = s.calc.habitRate(h, s.today.minusDays(6), s.today, s.today),
        month = s.calc.habitRate(h, s.today.withDayOfMonth(1), s.today, s.today),
        allTime = s.calc.habitRate(h, h.startDate, s.today, s.today),
        doneDates = dates,
        today = s.today,
        strength = strength,
        strengthTrend = trend,
        strengthChange = HabitStrength.percent(strength) - HabitStrength.percent(monthAgo),
        shieldedDates = (0 until s.today.lengthOfMonth()).map { first.plusDays(it.toLong()) }.filter { s.shields.covers(it) }.toSet(),
    )
}

// ---------- History ----------

data class HistoryDay(
    val date: LocalDate,
    val due: Boolean,
    val done: Boolean,
    val note: String,
    val editable: Boolean,
    /** Name of the streak shield covering this day, if any. */
    val shield: String? = null,
)

@HiltViewModel
class HabitHistoryViewModel @Inject constructor(
    handle: SavedStateHandle,
    shields: ShieldRepository,
    private val habits: HabitRepository,
    private val time: TimeProvider,
) : ViewModel() {
    private val habitId = handle.toRoute<HabitHistoryRoute>().habitId
    private val limit = MutableStateFlow(60)

    val habit = habits.habit(habitId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val state: StateFlow<UiState<List<HistoryDay>>> = combine(habits.habit(habitId), habits.completionsFor(habitId), limit, shields.state) { h, comps, n, sh ->
        if (h == null) return@combine emptyList()
        val byDate: Map<LocalDate, Completion> = comps.associateBy { it.date }
        val today = time.today()
        (0 until n).map { today.minusDays(it.toLong()) }.filter { !it.isBefore(h.startDate) }.map { d ->
            val due = if (h.frequency.isFlexible) Schedule.isActiveOn(h, d) else Schedule.isDueOn(h, d)
            HistoryDay(d, due, d in byDate, byDate[d]?.notes.orEmpty(), editable = !d.isBefore(today.minusDays(7)), shield = sh.calendar.shieldOn(d)?.name)
        }
    }.asUiState().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

    fun loadMore() = limit.update { it + 60 }
    fun toggle(date: LocalDate, done: Boolean) = viewModelScope.launch { runCatching { habits.setDone(habitId, date, !done) } }
    fun saveNote(date: LocalDate, note: String) = viewModelScope.launch { habits.saveNote(habitId, date, note) }
}
