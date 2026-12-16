package com.onepercent.app

import com.onepercent.app.data.local.CompletionEntity
import com.onepercent.domain.logic.XpRules
import com.onepercent.domain.model.Difficulty
import com.onepercent.domain.model.Frequency
import com.onepercent.domain.model.Habit
import com.onepercent.domain.model.HabitCategory
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Duration
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, sdk = [35])
class TimerRepositoryTest {
    private lateinit var g: TestGraph

    @Before fun setUp() {
        g = TestGraph()
        runBlocking {
            g.habits.save(
                Habit(
                    id = "h1", title = "Read 20 min", category = HabitCategory.LEARNING, icon = "book", color = 0xFF6C63FF,
                    frequency = Frequency.Daily, startDate = g.time.today().minusDays(3), difficulty = Difficulty.MEDIUM,
                    createdAt = Instant.EPOCH, timerMinutes = 20,
                ),
            )
        }
    }

    @After fun tearDown() { g.db.close() }

    private fun advance(minutes: Long) { g.time.instant = g.time.instant.plus(Duration.ofMinutes(minutes)) }
    private suspend fun completion() = g.db.completions().get(CompletionEntity.idFor("h1", g.time.today().toString()))?.takeIf { !it.deleted }

    @Test fun `timer minutes are stored on the habit`() = runBlocking {
        assertEquals(20, g.db.habits().get("h1")!!.timerMinutes)
    }

    @Test fun `a finished countdown checks the habit in once, with XP and a note`() = runBlocking {
        g.timers.start("h1", 20)
        advance(10)
        assertNull("not due yet", g.timers.finishIfDue())
        assertNull(completion())
        advance(10)
        val r = g.timers.finishIfDue()
        assertNotNull(r); assertTrue(r!!.completed)
        assertEquals("Timed: 20 min", completion()!!.notes)
        assertEquals(15, g.db.xp().get(XpRules.habitKey("h1", g.time.today()))!!.amount)
        assertNull("session cleared", g.timers.current())
        // The background worker running afterwards finds nothing to do.
        assertNull(g.timers.finishIfDue())
        assertEquals(1, g.db.completions().getAll().size)
    }

    @Test fun `paused time doesn't count`() = runBlocking {
        g.timers.start("h1", 20)
        advance(5)
        g.timers.pause()
        advance(60)
        assertNull(g.timers.finishIfDue())
        assertEquals(5 * 60_000L, g.timers.current()!!.elapsedMs(g.timers.nowMs()))
        g.timers.resume()
        advance(15)
        assertTrue(g.timers.finishIfDue()!!.completed)
    }

    @Test fun `a stopwatch checks in when you finish it and notes the time`() = runBlocking {
        g.timers.start("h1", null)
        advance(7)
        assertNull(g.timers.finishIfDue())
        val r = g.timers.finish()!!
        assertTrue(r.completed)
        assertEquals("Timed: 7 min", completion()!!.notes)
    }

    @Test fun `stopping doesn't check in`() = runBlocking {
        g.timers.start("h1", 20)
        advance(25)
        g.timers.cancel()
        assertNull(g.timers.finishIfDue())
        assertNull(completion())
    }

    @Test fun `a note you already wrote is kept`() = runBlocking {
        g.habits.setDone("h1", g.time.today(), true, "Great chapter")
        g.timers.start("h1", 20)
        advance(21)
        g.timers.finishIfDue()
        assertEquals("Great chapter", completion()!!.notes)
        assertEquals(1, g.db.completions().getAll().size)
    }

    @Test fun `a timer that runs past midnight checks in the day it started`() = runBlocking {
        g.time.instant = Instant.parse("2026-12-08T18:20:00Z") // 23:50 in Kolkata
        val startDay = g.time.today()
        g.timers.start("h1", 20)
        advance(20)
        assertFalse(startDay == g.time.today())
        g.timers.finishIfDue()
        assertNotNull(g.db.completions().get(CompletionEntity.idFor("h1", startDay.toString())))
    }
}
