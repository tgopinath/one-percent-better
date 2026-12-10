package com.onepercent.domain.logic

import com.onepercent.domain.model.Completion
import com.onepercent.domain.model.Frequency
import com.onepercent.domain.model.Habit
import java.time.LocalDate

data class DayProgress(
    val date: LocalDate,
    /** Habits counted for the day (due habits plus flexible habits done that day). */
    val total: Int,
    val completed: Int,
    /** A streak shield covers this day: falling short doesn't break the overall streak. */
    val shielded: Boolean = false,
) {
    val percent: Int get() = if (total == 0) 0 else (completed * 100) / total
    val remaining: Int get() = (total - completed).coerceAtLeast(0)
}

data class PeriodProgress(
    val slots: Int,
    val done: Int,
) {
    val percent: Int get() = if (slots == 0) 0 else (done.coerceAtMost(slots) * 100) / slots
}

/**
 * Every number here is computed from real completion records; nothing is estimated.
 * Missed slots on shielded days are left out of percentages; done slots still count.
 */
class ProgressCalculator private constructor(
    private val habits: List<Habit>,
    private val byHabit: Map<String, Set<LocalDate>>,
    val shields: ShieldCalendar,
) {
    constructor(habits: List<Habit>, completions: List<Completion>, shields: ShieldCalendar = ShieldCalendar.NONE) : this(
        habits,
        completions.groupBy { it.habitId }.mapValues { (_, list) -> list.mapTo(HashSet()) { it.date } },
        shields,
    )

    fun isShielded(date: LocalDate): Boolean = shields.covers(date)

    fun doneDates(habitId: String): Set<LocalDate> = byHabit[habitId].orEmpty()

    fun isDone(habitId: String, date: LocalDate): Boolean = byHabit[habitId]?.contains(date) == true

    fun day(date: LocalDate): DayProgress {
        var total = 0
        var done = 0
        for (h in habits) {
            val completed = isDone(h.id, date)
            val counts = if (h.frequency.isFlexible) completed && Schedule.isActiveOn(h, date) else Schedule.isDueOn(h, date)
            if (counts) {
                total++
                if (completed) done++
            }
        }
        return DayProgress(date, total, done, shields.covers(date))
    }

    /**
     * Completion over [from]..[to] (inclusive), never counting days after [today].
     * Due habits contribute one slot per due day. Flexible habits contribute their weekly
     * target, prorated for the part of the week that has happened.
     */
    fun period(from: LocalDate, to: LocalDate, today: LocalDate): PeriodProgress {
        val end = if (to.isAfter(today)) today else to
        if (end.isBefore(from)) return PeriodProgress(0, 0)
        var slots = 0
        var done = 0
        for (h in habits) {
            val f = h.frequency
            if (f is Frequency.TimesPerWeek) {
                var weekStart = Schedule.weekStart(from)
                while (!weekStart.isAfter(end)) {
                    val weekEnd = weekStart.plusDays(6)
                    val rangeStart = maxOf(weekStart, from)
                    val rangeEnd = minOf(weekEnd, end)
                    val days = generateSequence(rangeStart) { it.plusDays(1) }.takeWhile { !it.isAfter(rangeEnd) }.toList()
                    val active = days.count { Schedule.isActiveOn(h, it) && !shields.covers(it) }
                    if (active > 0) {
                        val target = Math.ceil(f.times * active / 7.0).toInt().coerceAtMost(f.times)
                        val hits = days.count { isDone(h.id, it) && Schedule.isActiveOn(h, it) }
                        slots += target
                        done += minOf(hits, target)
                    }
                    weekStart = weekStart.plusWeeks(1)
                }
            } else {
                var d = from
                while (!d.isAfter(end)) {
                    if (Schedule.isDueOn(h, d)) {
                        if (isDone(h.id, d)) { slots++; done++ } else if (!shields.covers(d)) slots++
                    }
                    d = d.plusDays(1)
                }
            }
        }
        return PeriodProgress(slots, done)
    }

    /** Per-habit completion rate over a period (for best / most-missed habit). */
    fun habitRate(habit: Habit, from: LocalDate, to: LocalDate, today: LocalDate): PeriodProgress =
        ProgressCalculator(listOf(habit), byHabit, shields).period(from, to, today)
}
