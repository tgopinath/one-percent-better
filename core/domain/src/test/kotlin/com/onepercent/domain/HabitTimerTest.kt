package com.onepercent.domain

import com.onepercent.domain.logic.HabitTimer
import com.onepercent.domain.logic.TimerSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HabitTimerTest {
    private val day = LocalDate.of(2026, 12, 15)
    private val t0 = 1_000_000L

    @Test fun `a countdown measures wall-clock time, so it keeps going in the background`() {
        val s = TimerSession.start("h1", day, 20, t0)
        assertTrue(s.isRunning); assertTrue(s.isCountdown)
        assertEquals(20 * 60_000L, s.remainingMs(t0))
        assertEquals(15 * 60_000L, s.remainingMs(t0 + 5 * 60_000))
        assertFalse(s.isFinished(t0 + 20 * 60_000 - 1))
        assertTrue(s.isFinished(t0 + 20 * 60_000))
        assertEquals(0L, s.remainingMs(t0 + 60 * 60_000)) // never negative
        assertEquals(1f, s.progress(t0 + 60 * 60_000), 0f)
        assertEquals(t0 + 20 * 60_000, s.finishesAtMs(t0))
    }

    @Test fun `pausing banks elapsed time and stops the clock`() {
        var s = TimerSession.start("h1", day, 10, t0)
        s = s.pause(t0 + 3 * 60_000)
        assertFalse(s.isRunning)
        assertEquals(3 * 60_000L, s.elapsedMs(t0 + 50 * 60_000))
        assertNull(s.finishesAtMs(t0 + 50 * 60_000))
        s = s.resume(t0 + 50 * 60_000)
        assertEquals(5 * 60_000L, s.elapsedMs(t0 + 52 * 60_000))
        assertEquals(t0 + 57 * 60_000, s.finishesAtMs(t0 + 52 * 60_000))
        // Pausing or resuming twice changes nothing.
        assertEquals(s, s.resume(t0 + 60 * 60_000))
        val p = s.pause(t0 + 53 * 60_000)
        assertEquals(p, p.pause(t0 + 99 * 60_000))
    }

    @Test fun `a stopwatch counts up and never finishes by itself`() {
        val s = TimerSession.start("h1", day, null, t0)
        assertFalse(s.isCountdown)
        assertNull(s.remainingMs(t0))
        assertFalse(s.isFinished(t0 + 10 * 3_600_000))
        assertEquals(90_000L, s.elapsedMs(t0 + 90_000))
        assertEquals(0f, s.progress(t0 + 90_000), 0f)
        assertNull(s.finishesAtMs(t0))
    }

    @Test fun `a clock set backwards never makes elapsed time negative`() {
        val s = TimerSession.start("h1", day, 5, t0)
        assertEquals(0L, s.elapsedMs(t0 - 10_000))
    }

    @Test fun `timer length is clamped`() {
        assertEquals(HabitTimer.MAX_MINUTES * 60, TimerSession.start("h", day, 10_000, t0).targetSeconds)
        assertEquals(60, TimerSession.start("h", day, 0, t0).targetSeconds)
    }

    @Test fun `sessions survive a round trip through storage`() {
        val running = TimerSession.start("habit-1", day, 25, t0)
        assertEquals(running, TimerSession.decode(running.encode()))
        val paused = TimerSession.start("habit-1", day, null, t0).pause(t0 + 1234)
        assertEquals(paused, TimerSession.decode(paused.encode()))
        assertNull(TimerSession.decode(null))
        assertNull(TimerSession.decode("garbage"))
        assertNull(TimerSession.decode("h|not-a-date|60||0"))
    }

    @Test fun `suggests a timer from the habit name`() {
        assertEquals(20, HabitTimer.minutesInTitle("Read 20 min"))
        assertEquals(10, HabitTimer.minutesInTitle("Meditate 10 minutes"))
        assertEquals(15, HabitTimer.minutesInTitle("15-min walk"))
        assertEquals(5, HabitTimer.minutesInTitle("Stretch 5m"))
        assertEquals(60, HabitTimer.minutesInTitle("Walk 1 hour"))
        assertEquals(90, HabitTimer.minutesInTitle("Study 1.5 hrs"))
        assertNull(HabitTimer.minutesInTitle("Drink 8 glasses of water"))
        assertNull(HabitTimer.minutesInTitle("Read"))
        assertNull(HabitTimer.minutesInTitle("Run 500 min"))
    }

    @Test fun `formats times and notes`() {
        assertEquals("20:00", HabitTimer.format(20 * 60_000L))
        assertEquals("00:01", HabitTimer.format(1, roundUp = true))
        assertEquals("00:00", HabitTimer.format(999))
        assertEquals("1:02:03", HabitTimer.format(3_723_000L))
        assertEquals("00:00", HabitTimer.format(-5))
        assertNull(HabitTimer.completionNote(29_000))
        assertEquals("Timed: 20 min", HabitTimer.completionNote(20 * 60_000L))
        assertEquals("Timed: 1 min", HabitTimer.completionNote(45_000))
        assertEquals("Timed: 1 h 5 min", HabitTimer.completionNote(65 * 60_000L))
    }
}
