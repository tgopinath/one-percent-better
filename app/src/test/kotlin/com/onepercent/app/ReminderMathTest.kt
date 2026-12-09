package com.onepercent.app

import com.onepercent.app.data.notifications.ReminderMath
import com.onepercent.app.data.prefs.NotificationPrefs
import com.onepercent.domain.model.Frequency
import com.onepercent.domain.model.Habit
import com.onepercent.domain.model.HabitCategory
import com.onepercent.domain.model.HabitStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderMathTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private fun habit(f: Frequency = Frequency.Daily, time: LocalTime? = LocalTime.of(8, 0), status: HabitStatus = HabitStatus.ACTIVE) =
        Habit("h", "x", category = HabitCategory.HEALTH, icon = "water", color = 0, frequency = f, startDate = LocalDate.of(2026, 1, 1), reminderTime = time, status = status, createdAt = Instant.EPOCH)

    @Test fun `later today if the time has not passed`() {
        val now = ZonedDateTime.of(2026, 12, 8, 7, 0, 0, 0, zone)
        assertEquals(now.withHour(8), ReminderMath.nextHabitTrigger(habit(), now))
    }

    @Test fun `tomorrow if the time has passed`() {
        val now = ZonedDateTime.of(2026, 12, 8, 9, 0, 0, 0, zone)
        assertEquals(now.plusDays(1).withHour(8), ReminderMath.nextHabitTrigger(habit(), now))
    }

    @Test fun `skips days the habit is not due`() {
        val now = ZonedDateTime.of(2026, 12, 8, 9, 0, 0, 0, zone) // Tuesday
        val next = ReminderMath.nextHabitTrigger(habit(Frequency.Weekdays(setOf(DayOfWeek.FRIDAY))), now)!!
        assertEquals(DayOfWeek.FRIDAY, next.dayOfWeek)
    }

    @Test fun `no reminder when paused or unset`() {
        val now = ZonedDateTime.of(2026, 12, 8, 7, 0, 0, 0, zone)
        assertNull(ReminderMath.nextHabitTrigger(habit(status = HabitStatus.PAUSED), now))
        assertNull(ReminderMath.nextHabitTrigger(habit(time = null), now))
    }

    @Test fun `reminder follows local time after a zone change`() {
        val london = ZoneId.of("Europe/London")
        val now = ZonedDateTime.of(2026, 12, 8, 7, 0, 0, 0, london)
        val next = ReminderMath.nextHabitTrigger(habit(), now)!!
        assertEquals(LocalTime.of(8, 0), next.toLocalTime())
        assertEquals(london, next.zone)
    }

    @Test fun `quiet hours wrap past midnight`() {
        val p = NotificationPrefs(quietStart = LocalTime.of(22, 30), quietEnd = LocalTime.of(7, 0))
        assertTrue(p.isQuiet(LocalTime.of(23, 0)))
        assertTrue(p.isQuiet(LocalTime.of(6, 59)))
        assertFalse(p.isQuiet(LocalTime.of(12, 0)))
    }
}
