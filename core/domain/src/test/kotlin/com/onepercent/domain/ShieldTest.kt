package com.onepercent.domain

import com.onepercent.domain.content.ChallengeCatalog
import com.onepercent.domain.content.ThemedChallenges
import com.onepercent.domain.logic.ChallengeSelector
import com.onepercent.domain.logic.DayProgress
import com.onepercent.domain.logic.ProgressCalculator
import com.onepercent.domain.logic.ShieldCalendar
import com.onepercent.domain.logic.ShieldPolicy
import com.onepercent.domain.logic.ShieldPolicy.Problem
import com.onepercent.domain.logic.StreakCalculator
import com.onepercent.domain.model.DateRange
import com.onepercent.domain.model.Festival
import com.onepercent.domain.model.Frequency
import com.onepercent.domain.model.ShieldReason
import com.onepercent.domain.model.StreakShield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class ShieldTest {
    private val since = YearMonth.of(2026, 1)

    private fun shield(start: LocalDate, end: LocalDate, created: LocalDate = start, id: String = "s$start", festival: Festival? = null) =
        StreakShield(id, "Shield", if (festival != null) ShieldReason.FESTIVAL else ShieldReason.OTHER, start, end, created, festival)

    private fun cal(vararg s: StreakShield) = ShieldCalendar(s.toList())

    // ---------- Streaks ----------

    @Test fun `missed days inside a shield don't break a daily streak`() {
        val h = habit()
        // Done 10 days, then 4 shielded misses, then done 2 days (yesterday and today).
        val dates = (6L..15L).map { MON.minusDays(it) } + listOf(MON.minusDays(1), MON)
        val shields = cal(shield(MON.minusDays(5), MON.minusDays(2)))
        val with = StreakCalculator.forHabit(h, dates.toSet(), MON, shields)
        assertEquals(12, with.current)
        assertEquals(12, with.longest)
        // Without the shield the same record has a 2-day streak.
        assertEquals(2, StreakCalculator.forHabit(h, dates.toSet(), MON).current)
    }

    @Test fun `a miss outside the shield still breaks the streak`() {
        val h = habit()
        val dates = (2L..10L).map { MON.minusDays(it) }.toSet() // yesterday missed
        val shields = cal(shield(MON.minusDays(6), MON.minusDays(4)))
        assertEquals(0, StreakCalculator.forHabit(h, dates, MON.plusDays(1), shields).current)
    }

    @Test fun `done days inside a shield still count`() {
        val h = habit()
        val dates = (0L..4L).map { MON.minusDays(it) }.toSet()
        val shields = cal(shield(MON.minusDays(4), MON))
        assertEquals(5, StreakCalculator.forHabit(h, dates, MON, shields).current)
    }

    @Test fun `weekly habit target shrinks with shielded days`() {
        val h = habit(frequency = Frequency.TimesPerWeek(3), start = MON.minusWeeks(3))
        val lastWeek = MON.minusWeeks(1)
        // Last week only Mon was done, but Tue–Sun were shielded, so the target was 1 (one free day).
        val dates = setOf(MON.minusWeeks(3), MON.minusWeeks(3).plusDays(1), MON.minusWeeks(3).plusDays(2),
            MON.minusWeeks(2), MON.minusWeeks(2).plusDays(1), MON.minusWeeks(2).plusDays(2), lastWeek)
        val shields = cal(shield(lastWeek.plusDays(1), lastWeek.plusDays(6)))
        assertEquals(3, StreakCalculator.forHabit(h, dates, MON, shields).current)
        assertEquals(2, StreakCalculator.forHabit(h, dates, MON).longest)
    }

    @Test fun `overall streak skips shielded days that fall short`() {
        val a = habit("a", start = MON.minusDays(10))
        val completions = (5L..9L).flatMap { done("a", MON.minusDays(it)) } + done("a", MON.minusDays(1))
        val shields = cal(shield(MON.minusDays(4), MON.minusDays(2)))
        val calc = ProgressCalculator(listOf(a), completions, shields)
        val s = StreakCalculator.overall(listOf(a), calc, emptySet(), 1, MON.minusDays(10), MON)
        assertEquals(6, s.current)
        val plain = StreakCalculator.overall(listOf(a), ProgressCalculator(listOf(a), completions), emptySet(), 1, MON.minusDays(10), MON)
        assertEquals(1, plain.current)
    }

    @Test fun `day outcome is SHIELDED only when the day falls short`() {
        assertEquals(StreakCalculator.DayOutcome.SHIELDED, StreakCalculator.dayOutcome(DayProgress(MON, 2, 0, shielded = true), false, 1))
        assertEquals(StreakCalculator.DayOutcome.SUCCESS, StreakCalculator.dayOutcome(DayProgress(MON, 2, 1, shielded = true), false, 1))
        assertEquals(StreakCalculator.DayOutcome.REST, StreakCalculator.dayOutcome(DayProgress(MON, 0, 0, shielded = true), false, 1))
        assertEquals(StreakCalculator.DayOutcome.MISSED, StreakCalculator.dayOutcome(DayProgress(MON, 2, 0), false, 1))
    }

    // ---------- Analytics and XP ----------

    @Test fun `shielded misses don't lower completion percentages but shielded completions count`() {
        val h = habit(start = MON.minusDays(13))
        val completions = done("h1", *(7L..13L).map { MON.minusDays(it) }.toTypedArray()) + done("h1", MON.minusDays(2))
        val shields = cal(shield(MON.minusDays(6), MON.minusDays(1)))
        val calc = ProgressCalculator(listOf(h), completions, shields)
        val p = calc.period(MON.minusDays(13), MON.minusDays(1), MON)
        assertEquals(8, p.slots) // 7 unshielded days + 1 shielded done day
        assertEquals(8, p.done)
        assertEquals(100, p.percent)
        assertEquals(13, ProgressCalculator(listOf(h), completions).period(MON.minusDays(13), MON.minusDays(1), MON).slots)
    }

    @Test fun `flexible habit percentages are prorated over unshielded days`() {
        val h = habit(frequency = Frequency.TimesPerWeek(7), start = MON.minusWeeks(2))
        val week = MON.minusWeeks(1)
        val completions = done("h1", week, week.plusDays(1), week.plusDays(2))
        val shields = cal(shield(week.plusDays(3), week.plusDays(6)))
        val p = ProgressCalculator(listOf(h), completions, shields).period(week, week.plusDays(6), MON)
        assertEquals(3, p.slots)
        assertEquals(100, p.percent)
    }

    @Test fun `a shield never makes a perfect day - the day still needs every due habit`() {
        val h = habit("a")
        val b = habit("b")
        val calc = ProgressCalculator(listOf(h, b), done("a", MON), cal(shield(MON, MON)))
        val day = calc.day(MON)
        assertEquals(2, day.total)
        assertEquals(1, day.completed)
        assertTrue(day.shielded)
    }

    // ---------- Allowance ----------

    @Test fun `four days a month, unused days roll over up to fourteen`() {
        val jan = LocalDate.of(2026, 1, 1)
        val b = ShieldPolicy.balances(emptyList(), YearMonth.of(2026, 1), YearMonth.of(2026, 6))
        assertEquals(listOf(4, 8, 12, 14, 14, 14), b.values.toList())
        // Four months in, a 14-day Navaratri shield fits.
        val nav = shield(jan.plusMonths(4), jan.plusMonths(4).plusDays(13), created = jan.plusMonths(3))
        assertTrue(ShieldPolicy.check(nav, emptyList(), YearMonth.of(2026, 1)).isEmpty())
    }

    @Test fun `a new user can't shield more than the month's grant`() {
        val today = LocalDate.of(2026, 12, 10)
        val s = shield(today, today.plusDays(4), created = today)
        assertEquals(listOf(Problem.NOT_ENOUGH_DAYS), ShieldPolicy.check(s, emptyList(), YearMonth.of(2026, 12)))
        assertTrue(ShieldPolicy.check(s.copy(end = today.plusDays(3)), emptyList(), YearMonth.of(2026, 12)).isEmpty())
    }

    @Test fun `days in a future month use that month's grant`() {
        val today = LocalDate.of(2026, 12, 28)
        // Dec 28–31 (4 days) from December, Jan 1–4 (4 days) from January.
        val s = shield(today, today.plusDays(7), created = today)
        assertTrue(ShieldPolicy.check(s, emptyList(), YearMonth.of(2026, 12)).isEmpty())
    }

    @Test fun `length, backdating, lead time and overlap are limited`() {
        val today = LocalDate.of(2026, 12, 10)
        val longSince = YearMonth.of(2025, 1)
        assertTrue(Problem.TOO_LONG in ShieldPolicy.check(shield(today, today.plusDays(14), today), emptyList(), longSince))
        assertTrue(ShieldPolicy.check(shield(today.minusDays(1), today, today), emptyList(), longSince).isEmpty())
        assertTrue(Problem.TOO_FAR_BACK in ShieldPolicy.check(shield(today.minusDays(2), today, today), emptyList(), longSince))
        assertTrue(Problem.TOO_FAR_AHEAD in ShieldPolicy.check(shield(today.plusDays(181), today.plusDays(182), today), emptyList(), longSince))
        assertTrue(Problem.END_BEFORE_START in ShieldPolicy.check(shield(today, today.minusDays(1), today), emptyList(), longSince))
        val a = shield(today, today.plusDays(2), today, id = "a")
        assertTrue(Problem.OVERLAPS in ShieldPolicy.check(shield(today.plusDays(2), today.plusDays(3), today, id = "b"), listOf(a), longSince))
        assertTrue(Problem.BLANK_NAME in ShieldPolicy.check(a.copy(name = " "), emptyList(), longSince))
    }

    @Test fun `accepted replays shields in creation order and drops the ones that overspend`() {
        val since = YearMonth.of(2026, 12)
        val d = LocalDate.of(2026, 12, 1)
        val first = shield(d, d.plusDays(2), d, id = "first")              // 3 days
        val second = shield(d.plusDays(5), d.plusDays(6), d, id = "second") // 2 more = 5 > 4
        val third = shield(d.plusDays(10), d.plusDays(10), d.plusDays(1), id = "third") // 1 more = 4, fits
        val accepted = ShieldPolicy.accepted(listOf(third, second, first), since).map { it.id }
        assertEquals(listOf("first", "third"), accepted)
        assertEquals(0, ShieldPolicy.availableNow(listOf(first, second, third), since, d))
        assertEquals(1, ShieldPolicy.availableNow(listOf(first), since, d))
    }

    @Test fun `ending a shield early refunds the unused days`() {
        val since = YearMonth.of(2026, 12)
        val d = LocalDate.of(2026, 12, 1)
        val s = shield(d, d.plusDays(3), d)
        assertEquals(0, ShieldPolicy.availableNow(listOf(s), since, d))
        assertEquals(2, ShieldPolicy.availableNow(listOf(s.copy(end = d.plusDays(1))), since, d))
    }

    @Test fun `calendar covers inclusive ranges and finds the shield for a day`() {
        val s = shield(MON, MON.plusDays(2), festival = Festival.PONGAL)
        val c = cal(s)
        assertTrue(c.covers(MON) && c.covers(MON.plusDays(2)))
        assertFalse(c.covers(MON.minusDays(1)) || c.covers(MON.plusDays(3)))
        assertEquals(s, c.shieldOn(MON.plusDays(1)))
        assertNull(c.shieldOn(MON.plusDays(5)))
        assertEquals(3, s.days)
    }

    @Test fun `paused days and shields combine without double counting`() {
        val h = habit(start = MON.minusDays(10)).copy(pausedRanges = listOf(DateRange(MON.minusDays(6), MON.minusDays(5))))
        val dates = (7L..10L).map { MON.minusDays(it) } + (0L..2L).map { MON.minusDays(it) }
        val shields = cal(shield(MON.minusDays(4), MON.minusDays(3)))
        assertEquals(7, StreakCalculator.forHabit(h, dates.toSet(), MON, shields).current)
    }

    // ---------- Themed challenges ----------

    @Test fun `festival challenges resolve through the catalog but stay out of the everyday rotation`() {
        val kolam = ChallengeCatalog.byId("fest_pongal_kolam")
        assertNotNull(kolam)
        assertTrue(ChallengeCatalog.all.none { it.id.startsWith("fest_") || it.id.startsWith("exam_") })
        assertTrue(ThemedChallenges.all.all { it.xpReward == 20 })
        assertEquals(ThemedChallenges.all.size, ThemedChallenges.all.map { it.id }.toSet().size)
        Festival.entries.forEach { assertTrue(ThemedChallenges.forFestival(it).size >= 4) }
        assertTrue(ThemedChallenges.forShield(ShieldReason.TRAVEL, null).isEmpty())
        val pick = ChallengeSelector.daily(ThemedChallenges.forFestival(Festival.DIWALI), MON, emptySet(), emptySet(), emptySet(), "u1")
        assertTrue(pick!!.id.startsWith("fest_diwali"))
    }
}
