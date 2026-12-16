package com.onepercent.app.ui.screens.home

import com.onepercent.app.data.timer.TimerRepository
import com.onepercent.domain.logic.TimerSession
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.prefs.SettingsStore
import com.onepercent.app.data.repo.AuthRepository
import com.onepercent.app.data.repo.ChallengeRepository
import com.onepercent.app.data.repo.GrowthRepository
import com.onepercent.app.data.repo.GrowthSnapshot
import com.onepercent.app.data.repo.HabitRepository
import com.onepercent.app.data.repo.TodayChallenge
import com.onepercent.app.ui.common.UiState
import com.onepercent.app.ui.common.asUiState
import com.onepercent.app.ui.components.HabitRow
import com.onepercent.designsystem.component.BarDatum
import com.onepercent.domain.content.Motivation
import com.onepercent.domain.logic.Schedule
import com.onepercent.domain.logic.StreakCalculator
import com.onepercent.domain.model.HabitStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject

data class HomeData(
    val name: String,
    val snapshot: GrowthSnapshot,
    val rows: List<HabitRow>,
    val motivation: String,
    val welcomeBack: Boolean,
    val challenge: TodayChallenge,
    val week: List<BarDatum>,
    val askNotifications: Boolean,
)

/** Builds the rows shown for [date]: due habits, plus flexible ones still needed this week. */
fun habitRowsFor(s: GrowthSnapshot, date: LocalDate): List<HabitRow> = s.habits
    .filter { it.status == HabitStatus.ACTIVE || Schedule.isActiveOn(it, date) && date != s.today }
    .mapNotNull { h ->
        val done = s.calc.isDone(h.id, date)
        val weekStart = Schedule.weekStart(date)
        val dates = s.calc.doneDates(h.id)
        val before = dates.count { !it.isBefore(weekStart) && it.isBefore(date) }
        if (!Schedule.showsOn(h, date, before, done)) return@mapNotNull null
        HabitRow(h, done, StreakCalculator.forHabit(h, dates, s.today, s.shields), weekCount = dates.count { !it.isBefore(weekStart) && !it.isAfter(weekStart.plusDays(6)) })
    }
    .sortedWith(compareBy({ it.done }, { it.habit.reminderTime ?: java.time.LocalTime.MAX }))

@HiltViewModel
class HomeViewModel @Inject constructor(
    growth: GrowthRepository,
    auth: AuthRepository,
    challenges: ChallengeRepository,
    private val settings: SettingsStore,
    private val habits: HabitRepository,
    private val time: TimeProvider,
    private val timers: TimerRepository,
) : ViewModel() {
    /** A habit timer that's running or paused, shown as a card at the top of Home. */
    val timer: StateFlow<TimerSession?> = timers.session.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    fun nowMs(): Long = timers.nowMs()

    val state: StateFlow<UiState<HomeData>> = combine(growth.snapshot, auth.user, challenges.today, settings.settings) { s, user, ch, prefs ->
        val today = s.today
        val week = (6 downTo 0).map { back ->
            val d = today.minusDays(back.toLong())
            val p = s.calc.day(d)
            BarDatum(d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()), if (p.total == 0) 0f else p.completed / p.total.toFloat(), highlight = d == today)
        }
        val hadHistory = s.completions.isNotEmpty()
        val missedYesterday = hadHistory && s.streak.current == 0 && s.calc.day(today.minusDays(1)).let { it.total > 0 && it.completed == 0 && !it.shielded }
        HomeData(
            name = user?.name?.substringBefore(" ").orEmpty(),
            snapshot = s,
            rows = habitRowsFor(s, today),
            motivation = if (missedYesterday) Motivation.restart[(today.toEpochDay() % Motivation.restart.size).toInt()] else Motivation.forDate(today),
            welcomeBack = missedYesterday,
            challenge = ch,
            week = week,
            askNotifications = !prefs.askedNotificationPermission,
        )
    }.asUiState().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

    fun toggle(habitId: String) = viewModelScope.launch { habits.toggle(habitId, time.today()) }

    fun notificationsAsked() = viewModelScope.launch { settings.setAskedNotificationPermission() }
}
