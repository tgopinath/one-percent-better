package com.onepercent.app.ui.screens.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.export.ShareCard
import com.onepercent.app.data.export.ShareCardRenderer
import com.onepercent.app.data.prefs.SettingsStore
import com.onepercent.app.data.repo.GrowthRepository
import com.onepercent.app.data.repo.GrowthSnapshot
import com.onepercent.app.ui.common.UiState
import com.onepercent.app.ui.common.asUiState
import com.onepercent.domain.logic.Achievement
import com.onepercent.domain.logic.Achievements
import com.onepercent.domain.logic.Insight
import com.onepercent.domain.logic.InsightEngine
import com.onepercent.domain.logic.PeriodProgress
import com.onepercent.domain.logic.Schedule
import com.onepercent.domain.logic.StreakCalculator
import com.onepercent.domain.model.Habit
import com.onepercent.domain.model.HabitStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class HabitRate(val habit: Habit, val rate: PeriodProgress)

data class WeekStats(
    val from: LocalDate,
    val to: LocalDate,
    val rate: PeriodProgress,
    val previous: PeriodProgress,
    val activeDays: Int,
    val daysElapsed: Int,
    val perDay: List<Pair<LocalDate, Float>>,
    val habits: List<HabitRate>,
    val missed: List<Pair<Habit, Int>>,
    val xp: Int,
)

data class MonthStats(
    val month: YearMonth,
    val rate: PeriodProgress,
    val previous: PeriodProgress,
    val levels: Map<Int, Int>,
    val trend: List<Float>,
    val activeDays: Int,
    val completions: Int,
    val xp: Int,
    /** Days of the month covered by a streak shield. */
    val shieldedDays: Set<Int> = emptySet(),
)

data class YearStats(val completions: Int, val activeDays: Int, val longestStreak: Int, val totalXp: Int, val milestones: List<Int>, val unlocked: Int)

data class ProgressData(
    val s: GrowthSnapshot,
    val week: WeekStats,
    val month: MonthStats,
    val year: YearStats,
    val isPremium: Boolean,
    val insights: List<Insight>,
    val achievements: List<Pair<Achievement, Long?>>,
)

@HiltViewModel
class ProgressViewModel @Inject constructor(
    growth: GrowthRepository,
    settings: SettingsStore,
    private val insightEngine: InsightEngine,
    private val shareCards: ShareCardRenderer,
    private val time: TimeProvider,
) : ViewModel() {
    val monthOffset = MutableStateFlow(0L)

    val state: StateFlow<UiState<ProgressData>> = combine(growth.snapshot, settings.settings, monthOffset) { s, prefs, offset ->
        ProgressData(
            s = s,
            week = week(s),
            month = month(s, YearMonth.from(s.today).minusMonths(offset)),
            year = year(s),
            isPremium = prefs.isPremium(time.now()),
            insights = insightEngine.weekly(s.habits, s.calc, s.today, s.streak.current),
            achievements = Achievements.all.map { it to s.unlocked[it.id] },
        )
    }.asUiState().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

    suspend fun share(card: ShareCard) = shareCards.share(card)

    companion object {
        fun week(s: GrowthSnapshot): WeekStats {
            val from = Schedule.weekStart(s.today)
            val to = from.plusDays(6)
            val elapsed = (s.today.toEpochDay() - from.toEpochDay() + 1).toInt()
            val days = (0 until elapsed).map { from.plusDays(it.toLong()) }
            val perDay = (0..6).map { from.plusDays(it.toLong()) }.map { d -> d to s.calc.day(d).let { if (d.isAfter(s.today) || it.total == 0) 0f else it.completed / it.total.toFloat() } }
            val active = s.habits.filter { h -> days.any { Schedule.isActiveOn(h, it) } }
            val rates = active.map { HabitRate(it, s.calc.habitRate(it, from, s.today, s.today)) }.filter { it.rate.slots > 0 }.sortedByDescending { it.rate.percent }
            val missed = active.filter { !it.frequency.isFlexible }.map { h -> h to days.count { Schedule.isDueOn(h, it) && !s.calc.isDone(h.id, it) && it != s.today && !s.calc.isShielded(it) } }.filter { it.second > 0 }.sortedByDescending { it.second }
            return WeekStats(
                from, to, s.calc.period(from, to, s.today), s.calc.period(from.minusDays(7), from.minusDays(1), s.today),
                days.count { s.calc.day(it).completed > 0 }, elapsed, perDay, rates, missed,
                s.xpEvents.filter { !it.date.isBefore(from) && !it.date.isAfter(to) }.sumOf { it.amount },
            )
        }

        fun month(s: GrowthSnapshot, ym: YearMonth): MonthStats {
            val from = ym.atDay(1)
            val to = ym.atEndOfMonth()
            val levels = (1..ym.lengthOfMonth()).associateWith { day ->
                val d = ym.atDay(day)
                if (d.isAfter(s.today) || d.isBefore(s.firstDay)) -1 else s.calc.day(d).let { p -> if (p.total == 0) (if (p.completed > 0) 4 else 0) else ((p.completed * 4 + p.total - 1) / p.total).coerceIn(0, 4) }
            }
            val lastDay = if (to.isAfter(s.today)) s.today else to
            val trend = generateSequence(from) { it.plusDays(1) }.takeWhile { !it.isAfter(lastDay) }.map { d -> s.calc.day(d).let { if (it.total == 0) 0f else it.completed / it.total.toFloat() } }.toList()
            val prev = ym.minusMonths(1)
            val inMonth = s.completions.filter { !it.date.isBefore(from) && !it.date.isAfter(to) }
            return MonthStats(
                ym, s.calc.period(from, to, s.today), s.calc.period(prev.atDay(1), prev.atEndOfMonth(), s.today), levels, trend,
                inMonth.map { it.date }.distinct().size, inMonth.size,
                s.xpEvents.filter { !it.date.isBefore(from) && !it.date.isAfter(to) }.sumOf { it.amount },
                (1..ym.lengthOfMonth()).filter { s.shields.covers(ym.atDay(it)) }.toSet(),
            )
        }

        fun year(s: GrowthSnapshot): YearStats {
            val start = s.today.withDayOfYear(1)
            val inYear = s.completions.filter { !it.date.isBefore(start) }
            return YearStats(
                inYear.size, inYear.map { it.date }.distinct().size, s.streak.longest, s.totalXp,
                StreakCalculator.MILESTONES.filter { s.streak.longest >= it }, s.unlocked.size,
            )
        }
    }
}

/** Per-habit trend: weekly completion % for the last 12 weeks. */
fun habitWeeklyTrend(s: GrowthSnapshot, habit: Habit): List<Float> {
    val thisWeek = Schedule.weekStart(s.today)
    return (11 downTo 0).map { back ->
        val from = thisWeek.minusWeeks(back.toLong())
        s.calc.habitRate(habit, from, from.plusDays(6), s.today).percent / 100f
    }
}

fun selectableHabits(s: GrowthSnapshot): List<Habit> = s.habits.filter { it.status != HabitStatus.ARCHIVED || s.calc.doneDates(it.id).isNotEmpty() }
