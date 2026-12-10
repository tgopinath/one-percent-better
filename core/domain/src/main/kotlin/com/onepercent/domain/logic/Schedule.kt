package com.onepercent.domain.logic

import com.onepercent.domain.model.Frequency
import com.onepercent.domain.model.Habit
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Answers "does this habit count on this date?" without looking at completions. */
object Schedule {

    /** Whether the habit exists and is running on [date] (started, not archived, not paused). */
    fun isActiveOn(habit: Habit, date: LocalDate): Boolean {
        if (date.isBefore(habit.startDate)) return false
        val archived = habit.archivedOn
        if (archived != null && !date.isBefore(archived)) return false
        return habit.pausedRanges.none { date in it }
    }

    /**
     * Whether the habit is due on [date]. Flexible (times-per-week) habits are never "due" on a
     * specific day; they are judged per week, see [weekSlots].
     */
    fun isDueOn(habit: Habit, date: LocalDate): Boolean {
        if (!isActiveOn(habit, date)) return false
        return when (val f = habit.frequency) {
            Frequency.Daily -> true
            is Frequency.Weekdays -> date.dayOfWeek in f.days
            is Frequency.SelectedDates -> date in f.dates
            is Frequency.TimesPerWeek -> false
        }
    }

    /** Whether the habit should appear on [date]'s list (due, or flexible and still needed). */
    fun showsOn(habit: Habit, date: LocalDate, completionsThisWeekBefore: Int, doneToday: Boolean): Boolean {
        if (!isActiveOn(habit, date)) return false
        val f = habit.frequency
        return if (f is Frequency.TimesPerWeek) doneToday || completionsThisWeekBefore < f.times
        else isDueOn(habit, date)
    }

    fun weekStart(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    /**
     * Number of completions the habit wants in the Monday–Sunday week containing [anyDay].
     * Shielded days are left out, like paused days, so a shield lowers the week's target.
     */
    fun weekSlots(habit: Habit, anyDay: LocalDate, shields: ShieldCalendar = ShieldCalendar.NONE): Int {
        val start = weekStart(anyDay)
        val days = (0L..6L).map { start.plusDays(it) }.filter { !shields.covers(it) }
        val f = habit.frequency
        if (f is Frequency.TimesPerWeek) {
            val activeDays = days.count { isActiveOn(habit, it) }
            return minOf(f.times, activeDays)
        }
        val due = days.count { isDueOn(habit, it) }
        return habit.weeklyTarget?.let { minOf(it, due) } ?: due
    }
}
