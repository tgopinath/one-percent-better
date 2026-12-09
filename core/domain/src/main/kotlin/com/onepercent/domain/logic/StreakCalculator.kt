package com.onepercent.domain.logic

import com.onepercent.domain.model.Frequency
import com.onepercent.domain.model.Habit
import java.time.LocalDate

data class Streak(val current: Int, val longest: Int, val unit: Unit = Unit.DAYS) {
    enum class Unit { DAYS, WEEKS }
}

/**
 * Streak rules, designed to encourage rather than punish:
 *  - Today never breaks a streak; it only adds once it's done.
 *  - Days a habit isn't due (or is paused) are skipped, not counted as misses.
 *  - A missed day ends the current streak, but history and the longest streak are kept.
 */
object StreakCalculator {

    fun forHabit(habit: Habit, doneDates: Set<LocalDate>, today: LocalDate): Streak {
        val f = habit.frequency
        return if (f is Frequency.TimesPerWeek) weekly(habit, f.times, doneDates, today) else daily(habit, doneDates, today)
    }

    private fun daily(habit: Habit, done: Set<LocalDate>, today: LocalDate): Streak {
        // Longest: walk forward through every due day since the start.
        var longest = 0
        var run = 0
        var d = habit.startDate
        while (!d.isAfter(today)) {
            if (Schedule.isDueOn(habit, d)) {
                if (d in done) { run++; longest = maxOf(longest, run) }
                else if (d != today) run = 0
            }
            d = d.plusDays(1)
        }
        // Current: walk back from today; today only counts if done.
        var current = 0
        d = today
        while (!d.isBefore(habit.startDate)) {
            if (Schedule.isDueOn(habit, d)) {
                if (d in done) current++
                else if (d != today) break
            }
            d = d.minusDays(1)
        }
        return Streak(current, maxOf(longest, current))
    }

    private fun weekly(habit: Habit, times: Int, done: Set<LocalDate>, today: LocalDate): Streak {
        val thisWeek = Schedule.weekStart(today)
        fun met(weekStart: LocalDate): Boolean {
            val target = minOf(times, Schedule.weekSlots(habit, weekStart))
            if (target == 0) return true
            val hits = (0L..6L).count { weekStart.plusDays(it) in done }
            return hits >= target
        }
        fun skipped(weekStart: LocalDate) = Schedule.weekSlots(habit, weekStart) == 0

        var longest = 0
        var run = 0
        var w = Schedule.weekStart(habit.startDate)
        while (!w.isAfter(thisWeek)) {
            if (!skipped(w)) {
                if (met(w)) { run++; longest = maxOf(longest, run) }
                else if (w != thisWeek) run = 0
            }
            w = w.plusWeeks(1)
        }
        var current = 0
        w = thisWeek
        while (!w.isBefore(Schedule.weekStart(habit.startDate))) {
            if (!skipped(w)) {
                if (met(w)) current++
                else if (w != thisWeek) break
            }
            w = w.minusWeeks(1)
        }
        return Streak(current, maxOf(longest, current), Streak.Unit.WEEKS)
    }

    /**
     * Overall "1% day" streak. A day is a success when the number of improvements
     * (habit completions + a finished challenge) reaches the daily commitment, capped by how
     * many habits were due. A day with nothing due and nothing done is a rest day and is skipped.
     */
    fun overall(
        habits: List<Habit>,
        calculator: ProgressCalculator,
        challengeDays: Set<LocalDate>,
        commitment: Int,
        firstDay: LocalDate,
        today: LocalDate,
    ): Streak {
        fun outcome(d: LocalDate): DayOutcome = dayOutcome(calculator.day(d), d in challengeDays, commitment)

        var longest = 0
        var run = 0
        var d = firstDay
        while (!d.isAfter(today)) {
            when (outcome(d)) {
                DayOutcome.SUCCESS -> { run++; longest = maxOf(longest, run) }
                DayOutcome.MISSED -> if (d != today) run = 0
                DayOutcome.REST -> Unit
            }
            d = d.plusDays(1)
        }
        var current = 0
        d = today
        while (!d.isBefore(firstDay)) {
            when (outcome(d)) {
                DayOutcome.SUCCESS -> current++
                DayOutcome.MISSED -> if (d != today) break
                DayOutcome.REST -> Unit
            }
            d = d.minusDays(1)
        }
        return Streak(current, maxOf(longest, current))
    }

    enum class DayOutcome { SUCCESS, MISSED, REST }

    fun dayOutcome(day: DayProgress, challengeDone: Boolean, commitment: Int): DayOutcome {
        val improvements = day.completed + if (challengeDone) 1 else 0
        if (day.total == 0 && improvements == 0) return DayOutcome.REST
        val target = minOf(commitment.coerceAtLeast(1), day.total.coerceAtLeast(1))
        return if (improvements >= target) DayOutcome.SUCCESS else DayOutcome.MISSED
    }

    val MILESTONES = listOf(3, 7, 14, 30, 60, 100, 365)
}
