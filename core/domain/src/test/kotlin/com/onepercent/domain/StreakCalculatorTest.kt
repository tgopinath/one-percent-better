package com.onepercent.domain

import com.onepercent.domain.logic.ProgressCalculator
import com.onepercent.domain.logic.StreakCalculator
import com.onepercent.domain.model.DateRange
import com.onepercent.domain.model.Frequency
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek

class StreakCalculatorTest {

    @Test fun `today not done yet does not break the streak`() {
        val h = habit()
        val dates = (1L..5L).map { MON.minusDays(it) }.toSet()
        val s = StreakCalculator.forHabit(h, dates, MON)
        assertEquals(5, s.current)
    }

    @Test fun `today done adds to the streak`() {
        val h = habit()
        val dates = (0L..5L).map { MON.minusDays(it) }.toSet()
        assertEquals(6, StreakCalculator.forHabit(h, dates, MON).current)
    }

    @Test fun `missing multiple days resets current but keeps longest`() {
        val h = habit()
        // 10-day run, then 3 missed days, then 2 days done.
        val run = (6L..15L).map { MON.minusDays(it) }
        val recent = listOf(MON.minusDays(1), MON)
        val s = StreakCalculator.forHabit(h, (run + recent).toSet(), MON)
        assertEquals(2, s.current)
        assertEquals(10, s.longest)
    }

    @Test fun `days a weekday habit is not due are skipped`() {
        val h = habit(frequency = Frequency.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)))
        // Fri, Wed, Mon of last week + today (Mon)
        val dates = setOf(MON, MON.minusDays(3), MON.minusDays(5), MON.minusDays(7))
        assertEquals(4, StreakCalculator.forHabit(h, dates, MON).current)
    }

    @Test fun `paused days never count as missed`() {
        val pausedFrom = MON.minusDays(5)
        val h = habit().copy(pausedRanges = listOf(DateRange(pausedFrom, MON.minusDays(2))))
        val dates = setOf(MON.minusDays(1), MON.minusDays(6), MON.minusDays(7))
        assertEquals(3, StreakCalculator.forHabit(h, dates, MON).current)
    }

    @Test fun `weekly habit streak counts weeks that met the target`() {
        val h = habit(frequency = Frequency.TimesPerWeek(2), start = MON.minusWeeks(4))
        val dates = setOf(
            MON.minusDays(7), MON.minusDays(5),   // last week: 2
            MON.minusDays(14), MON.minusDays(13), // two weeks ago: 2
        )
        val s = StreakCalculator.forHabit(h, dates, MON)
        assertEquals(2, s.current) // this week still in progress, not broken
        assertEquals(com.onepercent.domain.logic.Streak.Unit.WEEKS, s.unit)
    }

    @Test fun `overall streak skips rest days and respects commitment`() {
        val a = habit("a", start = MON.minusDays(10))
        val b = habit("b", start = MON.minusDays(10))
        val completions = done("a", MON.minusDays(1), MON.minusDays(2), MON.minusDays(3)) +
            done("b", MON.minusDays(1), MON.minusDays(2))
        val calc = ProgressCalculator(listOf(a, b), completions)
        // Commitment 2: day-3 had only 1 of 2 → missed. So streak = 2.
        val s = StreakCalculator.overall(listOf(a, b), calc, emptySet(), 2, MON.minusDays(10), MON)
        assertEquals(2, s.current)
        // A challenge on day-3 makes it 2 improvements → streak 3.
        val s2 = StreakCalculator.overall(listOf(a, b), calc, setOf(MON.minusDays(3)), 2, MON.minusDays(10), MON)
        assertEquals(3, s2.current)
    }

    @Test fun `day with nothing due is a rest day`() {
        val outcome = StreakCalculator.dayOutcome(com.onepercent.domain.logic.DayProgress(MON, 0, 0), false, 3)
        assertEquals(StreakCalculator.DayOutcome.REST, outcome)
    }
}
