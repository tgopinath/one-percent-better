package com.onepercent.domain

import com.onepercent.domain.logic.ProgressCalculator
import com.onepercent.domain.logic.Schedule
import com.onepercent.domain.model.Frequency
import com.onepercent.domain.model.HabitStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek

class ProgressCalculatorTest {

    @Test fun `daily percentage uses real completions`() {
        val habits = listOf(habit("a"), habit("b"), habit("c"))
        val calc = ProgressCalculator(habits, done("a", MON) + done("b", MON))
        val day = calc.day(MON)
        assertEquals(3, day.total)
        assertEquals(2, day.completed)
        assertEquals(66, day.percent)
        assertEquals(1, day.remaining)
    }

    @Test fun `no habits means zero percent, not fake progress`() {
        assertEquals(0, ProgressCalculator(emptyList(), emptyList()).day(MON).percent)
    }

    @Test fun `flexible habit only counts on days it was done`() {
        val flex = habit("f", Frequency.TimesPerWeek(3))
        val daily = habit("d")
        val calc = ProgressCalculator(listOf(flex, daily), done("d", MON))
        assertEquals(1, calc.day(MON).total)
        val calc2 = ProgressCalculator(listOf(flex, daily), done("d", MON) + done("f", MON))
        assertEquals(2, calc2.day(MON).total)
        assertEquals(100, calc2.day(MON).percent)
    }

    @Test fun `weekly percentage ignores future days`() {
        val h = habit()
        val wed = MON.plusDays(2)
        val calc = ProgressCalculator(listOf(h), done("h1", MON, MON.plusDays(1)))
        val week = calc.period(MON, MON.plusDays(6), wed)
        assertEquals(3, week.slots) // Mon, Tue, Wed
        assertEquals(2, week.done)
        assertEquals(66, week.percent)
    }

    @Test fun `weekday habit is due only on chosen days`() {
        val h = habit(frequency = Frequency.Weekdays(setOf(DayOfWeek.MONDAY)))
        assertTrue(Schedule.isDueOn(h, MON))
        assertFalse(Schedule.isDueOn(h, MON.plusDays(1)))
    }

    @Test fun `habit before its start date is not due`() {
        val h = habit(start = MON)
        assertFalse(Schedule.isDueOn(h, MON.minusDays(1)))
    }

    @Test fun `archived habit stops counting from archive date but keeps history`() {
        val h = habit().copy(status = HabitStatus.ARCHIVED, archivedOn = MON)
        val calc = ProgressCalculator(listOf(h), done("h1", MON.minusDays(1)))
        assertEquals(1, calc.day(MON.minusDays(1)).total)
        assertEquals(0, calc.day(MON).total)
    }

    @Test fun `monthly flexible habit target is prorated`() {
        val flex = habit("f", Frequency.TimesPerWeek(7), start = MON)
        val calc = ProgressCalculator(listOf(flex), done("f", MON, MON.plusDays(1)))
        val p = calc.period(MON, MON.plusDays(30), MON.plusDays(1))
        assertEquals(2, p.slots)
        assertEquals(100, p.percent)
    }
}
