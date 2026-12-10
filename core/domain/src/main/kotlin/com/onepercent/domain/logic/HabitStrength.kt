package com.onepercent.domain.logic

import com.onepercent.domain.model.Frequency
import com.onepercent.domain.model.Habit
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Habit strength, 0..100%, in the spirit of Loop Habit Tracker's score: an exponentially
 * weighted average of your check-ins, so recent days matter most, consistency builds it up and a
 * miss only nudges it down.
 *
 *     score = score × m + checkIn × (1 − m)
 *
 * For a daily habit m = 0.5^(1/13): thirteen days in a row take a new habit to 50%, about two
 * months take it past 95%, and one miss from 100% costs about 5 points.
 * Less frequent habits use Loop's rule m_day = 0.5^(√f / 13) where f is the expected check-ins
 * per day, applied once per due day (or once per week for times-per-week habits), so they
 * build and fade over a similar calendar time without each occurrence being all-or-nothing.
 *
 * Same fairness rules as streaks: days the habit isn't due, paused and archived days, and missed
 * days covered by a streak shield leave the score unchanged. Today (or the current week) can
 * only raise the score, never lower it.
 */
object HabitStrength {
    const val HALF_LIFE_DAYS = 13.0

    /** One-line explanation for the UI. */
    const val EXPLAINER = "Strength grows each time you show up and fades slowly when you miss. Rest, paused and shielded days don't count."

    data class Point(val date: LocalDate, val score: Float)

    /** Expected check-ins per day (1.0 for daily). */
    fun frequencyPerDay(habit: Habit): Double = when (val f = habit.frequency) {
        Frequency.Daily -> 1.0
        is Frequency.Weekdays -> (f.days.size.coerceIn(1, 7)) / 7.0
        is Frequency.TimesPerWeek -> f.times.coerceIn(1, 7) / 7.0
        is Frequency.SelectedDates -> {
            val sorted = f.dates.sorted()
            if (sorted.size < 2) 1.0 / 7.0
            else (sorted.size.toDouble() / (ChronoUnit.DAYS.between(sorted.first(), sorted.last()) + 1)).coerceIn(1.0 / 30.0, 1.0)
        }
    }

    /** Daily decay multiplier m_day = 0.5^(√f / 13). */
    fun dailyMultiplier(habit: Habit): Double = 0.5.pow(sqrt(frequencyPerDay(habit)) / HALF_LIFE_DAYS)

    /** Score after each day from the habit's start to [today] (inclusive), 0f..1f. */
    fun series(habit: Habit, doneDates: Set<LocalDate>, today: LocalDate, shields: ShieldCalendar = ShieldCalendar.NONE): List<Point> {
        if (habit.startDate.isAfter(today)) return emptyList()
        val out = ArrayList<Point>((ChronoUnit.DAYS.between(habit.startDate, today) + 1).toInt())
        val mDay = dailyMultiplier(habit)
        var s = 0.0
        var d = habit.startDate
        if (habit.frequency is Frequency.TimesPerWeek) {
            val mWeek = mDay.pow(7)
            val thisWeek = Schedule.weekStart(today)
            while (!d.isAfter(today)) {
                if (d.dayOfWeek == DayOfWeek.SUNDAY || d == today) {
                    val ws = Schedule.weekStart(d)
                    val target = Schedule.weekSlots(habit, ws, shields)
                    if (target > 0) {
                        val hits = (0L..6L).map { ws.plusDays(it) }.count { it in doneDates && Schedule.isActiveOn(habit, it) && !it.isAfter(today) }
                        val v = minOf(1.0, hits.toDouble() / target)
                        val updated = s * mWeek + v * (1 - mWeek)
                        // The week in progress can only help.
                        s = if (ws == thisWeek) maxOf(s, updated) else updated
                    }
                }
                out += Point(d, s.toFloat())
                d = d.plusDays(1)
            }
        } else {
            // Once per due day: m per occurrence = m_day^(1/f).
            val m = mDay.pow(1.0 / frequencyPerDay(habit))
            while (!d.isAfter(today)) {
                if (Schedule.isDueOn(habit, d)) {
                    when {
                        d in doneDates -> s = s * m + (1 - m)
                        d == today || shields.covers(d) -> Unit
                        else -> s *= m
                    }
                }
                out += Point(d, s.toFloat())
                d = d.plusDays(1)
            }
        }
        return out
    }

    /** Current strength, 0f..1f. */
    fun score(habit: Habit, doneDates: Set<LocalDate>, today: LocalDate, shields: ShieldCalendar = ShieldCalendar.NONE): Float =
        series(habit, doneDates, today, shields).lastOrNull()?.score ?: 0f

    fun percent(score: Float): Int = (score.coerceIn(0f, 1f) * 100).roundToInt()

    /** The last [days] points (padded with zeros before the habit started) for a trend chart. */
    fun trend(series: List<Point>, days: Int): List<Float> {
        val tail = series.takeLast(days).map { it.score }
        return List((days - tail.size).coerceAtLeast(0)) { 0f } + tail
    }
}
