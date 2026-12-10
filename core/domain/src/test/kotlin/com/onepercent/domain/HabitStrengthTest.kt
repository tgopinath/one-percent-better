package com.onepercent.domain

import com.onepercent.domain.logic.HabitStrength
import com.onepercent.domain.logic.ShieldCalendar
import com.onepercent.domain.model.DateRange
import com.onepercent.domain.model.Frequency
import com.onepercent.domain.model.ShieldReason
import com.onepercent.domain.model.StreakShield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.pow

class HabitStrengthTest {
    private val m = 0.5.pow(1 / 13.0)

    private fun days(from: LocalDate, to: LocalDate) = generateSequence(from) { it.plusDays(1) }.takeWhile { !it.isAfter(to) }.toSet()

    private fun score(h: com.onepercent.domain.model.Habit, done: Set<LocalDate>, today: LocalDate = MON, shields: ShieldCalendar = ShieldCalendar.NONE) =
        HabitStrength.score(h, done, today, shields)

    @Test fun `a brand-new habit starts at zero`() {
        assertEquals(0f, score(habit(start = MON), emptySet()), 0f)
        assertEquals(0f, score(habit(start = MON.plusDays(1)), emptySet()), 0f)
        assertTrue(HabitStrength.series(habit(start = MON.plusDays(1)), emptySet(), MON).isEmpty())
    }

    @Test fun `thirteen perfect days make a daily habit half strong`() {
        val h = habit(start = MON.minusDays(12))
        val s = score(h, days(MON.minusDays(12), MON))
        assertEquals(0.5f, s, 0.001f)
        assertEquals(50, HabitStrength.percent(s))
    }

    @Test fun `consistency climbs towards 100 and never passes it`() {
        val h = habit(start = MON.minusDays(199))
        val series = HabitStrength.series(h, days(MON.minusDays(199), MON), MON)
        assertEquals(200, series.size)
        series.zipWithNext().forEach { (a, b) -> assertTrue(b.score >= a.score) }
        assertTrue(series.last().score > 0.99f && series.last().score <= 1f)
        assertEquals(1f - m.pow(200).toFloat(), series.last().score, 0.0001f)
    }

    @Test fun `one miss decays gently, about five points from the top`() {
        val h = habit(start = MON.minusDays(300))
        val all = days(MON.minusDays(300), MON.minusDays(1))
        val before = score(h, all, MON.minusDays(1))
        // Yesterday missed and today not done yet: exactly one decay step.
        val withMiss = score(h, all - MON.minusDays(1), MON)
        assertEquals(before * m.toFloat(), withMiss, 0.002f)
        assertTrue(before - withMiss in 0.04f..0.06f)
    }

    @Test fun `today not done never lowers the score`() {
        val h = habit(start = MON.minusDays(20))
        val done = days(MON.minusDays(20), MON.minusDays(1))
        assertEquals(score(h, done, MON.minusDays(1)), score(h, done, MON), 0f)
        assertTrue(score(h, done + MON, MON) > score(h, done, MON))
    }

    @Test fun `rest days of a weekday habit leave the score unchanged`() {
        val weekdays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
        val h = habit(frequency = Frequency.Weekdays(weekdays), start = MON.minusWeeks(4))
        val done = days(MON.minusWeeks(4), MON).filter { it.dayOfWeek in weekdays }.toSet()
        val series = HabitStrength.series(h, done, MON).associate { it.date to it.score }
        val sat = MON.minusDays(2)
        val fri = MON.minusDays(3)
        assertEquals(series.getValue(fri), series.getValue(sat), 0f)
        assertEquals(series.getValue(fri), series.getValue(MON.minusDays(1)), 0f)
    }

    @Test fun `a once-a-week habit has a half-life of about five weeks of check-ins`() {
        val h = habit(frequency = Frequency.Weekdays(setOf(DayOfWeek.MONDAY)), start = MON.minusWeeks(4))
        val done = (0L..4L).map { MON.minusWeeks(it) }.toSet()
        // 5 occurrences with m_occ = 0.5^(sqrt(7)/13) -> 1 - 0.5^(5*0.2035) ≈ 0.506
        assertEquals(0.506f, score(h, done), 0.01f)
    }

    @Test fun `paused days leave the score unchanged`() {
        val h = habit(start = MON.minusDays(20)).copy(pausedRanges = listOf(DateRange(MON.minusDays(10), MON.minusDays(1))))
        val done = days(MON.minusDays(20), MON.minusDays(11))
        assertEquals(score(h, done, MON.minusDays(11)), score(h, done, MON), 0f)
    }

    @Test fun `archived habits stop changing`() {
        val h = habit(start = MON.minusDays(20)).copy(archivedOn = MON.minusDays(5))
        val done = days(MON.minusDays(20), MON.minusDays(6))
        assertEquals(score(h, done, MON.minusDays(6)), score(h, done, MON), 0f)
    }

    @Test fun `shielded misses leave the score unchanged and shielded check-ins still count`() {
        val h = habit(start = MON.minusDays(20))
        val shield = StreakShield("s", "Pongal", ShieldReason.FESTIVAL, MON.minusDays(5), MON.minusDays(1), MON.minusDays(5))
        val cal = ShieldCalendar(listOf(shield))
        val done = days(MON.minusDays(20), MON.minusDays(6))
        assertEquals(score(h, done, MON.minusDays(6)), score(h, done, MON, cal), 0f)
        assertTrue(score(h, done, MON) < score(h, done, MON, cal))
        assertTrue(score(h, done + MON.minusDays(3), MON, cal) > score(h, done, MON, cal))
    }

    @Test fun `times-per-week habits update once per week, partial weeks count partly`() {
        val h = habit(frequency = Frequency.TimesPerWeek(3), start = MON.minusWeeks(2))
        val w2 = MON.minusWeeks(2)
        val w1 = MON.minusWeeks(1)
        val full = setOf(w2, w2.plusDays(1), w2.plusDays(2), w1, w1.plusDays(1), w1.plusDays(2))
        val partial = setOf(w2, w2.plusDays(1), w2.plusDays(2), w1)
        val series = HabitStrength.series(h, full, MON.minusDays(1)).associate { it.date to it.score }
        // Score only moves on Sundays.
        assertEquals(series.getValue(w2), series.getValue(w2.plusDays(5)), 0f)
        assertTrue(series.getValue(w2.plusDays(6)) > 0f)
        assertTrue(score(h, partial, MON.minusDays(1)) < score(h, full, MON.minusDays(1)))
        assertTrue(score(h, partial, MON.minusDays(1)) > 0f)
    }

    @Test fun `the week in progress can only raise a times-per-week score`() {
        val h = habit(frequency = Frequency.TimesPerWeek(3), start = MON.minusWeeks(3))
        val done = (1L..3L).flatMap { w -> MON.minusWeeks(w).let { listOf(it, it.plusDays(1), it.plusDays(2)) } }.toSet()
        val endOfLastWeek = score(h, done, MON.minusDays(1))
        assertEquals(endOfLastWeek, score(h, done, MON), 0f)
        // One of three so far would pull the weekly average down, so it's held until the week ends.
        assertEquals(endOfLastWeek, score(h, done + MON, MON.plusDays(2)), 0f)
        assertTrue(score(h, done + setOf(MON, MON.plusDays(1), MON.plusDays(2)), MON.plusDays(2)) > endOfLastWeek)
    }

    @Test fun `trend pads short histories and keeps the latest points`() {
        val h = habit(start = MON.minusDays(4))
        val series = HabitStrength.series(h, days(MON.minusDays(4), MON), MON)
        val t = HabitStrength.trend(series, 10)
        assertEquals(10, t.size)
        assertEquals(0f, t.first(), 0f)
        assertEquals(series.last().score, t.last(), 0f)
        assertEquals(3, HabitStrength.trend(series, 3).size)
    }

    @Test fun `frequency per day follows the schedule`() {
        assertEquals(1.0, HabitStrength.frequencyPerDay(habit()), 0.0)
        assertEquals(3 / 7.0, HabitStrength.frequencyPerDay(habit(frequency = Frequency.TimesPerWeek(3))), 1e-9)
        assertEquals(2 / 7.0, HabitStrength.frequencyPerDay(habit(frequency = Frequency.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY)))), 1e-9)
        val dates = Frequency.SelectedDates(setOf(MON, MON.plusDays(9)))
        assertEquals(0.2, HabitStrength.frequencyPerDay(habit(frequency = dates)), 1e-9)
        assertEquals(1 / 7.0, HabitStrength.frequencyPerDay(habit(frequency = Frequency.SelectedDates(setOf(MON)))), 1e-9)
    }
}
