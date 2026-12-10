package com.onepercent.app

import com.onepercent.app.widget.SingleHabitState
import com.onepercent.app.widget.WidgetModels
import com.onepercent.app.widget.WidgetUpdater
import com.onepercent.domain.logic.XpRules
import com.onepercent.domain.model.Difficulty
import com.onepercent.domain.model.Frequency
import com.onepercent.domain.model.Habit
import com.onepercent.domain.model.HabitCategory
import com.onepercent.domain.model.ShieldReason
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/**
 * The widgets render WidgetModels built from the app's GrowthSnapshot and complete habits through
 * HabitRepository.toggle (what ToggleHabitAction calls), so this checks both halves of that path.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, sdk = [35])
class WidgetModelTest {
    private lateinit var g: TestGraph

    private fun habit(id: String, frequency: Frequency = Frequency.Daily) = Habit(
        id = id, title = "Habit $id", category = HabitCategory.HEALTH, icon = "water", color = 0xFF20B486,
        frequency = frequency, startDate = g.time.today().minusDays(5), difficulty = Difficulty.MEDIUM, createdAt = Instant.EPOCH,
    )

    @Before fun setUp() { g = TestGraph() }
    @After fun tearDown() { g.db.close() }

    @Test fun `today widget lists today's habits and level, and a widget toggle goes through the XP ledger`() = runBlocking {
        g.habits.save(habit("a"))
        g.habits.save(habit("b"))
        val other = g.time.today().dayOfWeek.plus(1)
        g.habits.save(habit("c", Frequency.Weekdays(setOf(other)))) // not due today

        var m = WidgetModels.today(g.snapshots.snapshot.first())
        assertEquals(listOf("a", "b"), m.habits.map { it.id }.sorted())
        assertEquals(0, m.completed)
        assertEquals(2, m.total)
        assertEquals(1, m.levelNumber)
        assertEquals("Beginner", m.levelTitle)
        assertEquals(200, m.nextLevelXp)
        assertFalse(m.allDone)

        // What ToggleHabitAction does.
        g.habits.toggle("a", g.time.today())
        g.habits.toggle("a", g.time.today()) // undo
        g.habits.toggle("a", g.time.today())
        g.habits.toggle("b", g.time.today())
        assertEquals(1, g.db.xp().getAll().count { it.key == XpRules.habitKey("a", g.time.today()) })

        m = WidgetModels.today(g.snapshots.snapshot.first())
        assertTrue(m.allDone)
        assertEquals(2, m.completed)
        assertTrue(m.totalXp >= 15 + 15 + XpRules.PERFECT_DAY)
        assertEquals(m.totalXp, XpRules.total(g.snapshots.snapshot.first().xpEvents))
        assertEquals(1, m.overallStreak)
    }

    @Test fun `single-habit widget reflects done, not-due, paused and deleted habits`() = runBlocking {
        g.habits.save(habit("a"))
        g.habits.save(habit("w", Frequency.Weekdays(setOf(g.time.today().dayOfWeek.plus(2)))))
        val snap = { runBlocking { g.snapshots.snapshot.first() } }

        assertEquals(SingleHabitState.DUE, WidgetModels.habit(snap(), "a")!!.state)
        g.habits.toggle("a", g.time.today())
        val done = WidgetModels.habit(snap(), "a")!!
        assertEquals(SingleHabitState.DONE, done.state)
        assertEquals(1, done.streak)
        assertTrue(done.strength > 0)

        assertEquals(SingleHabitState.NOT_DUE, WidgetModels.habit(snap(), "w")!!.state)
        g.habits.pause("w")
        val paused = WidgetModels.habit(snap(), "w")!!
        assertEquals(SingleHabitState.PAUSED, paused.state)
        assertFalse(paused.canToggle)

        g.habits.delete("a")
        assertNull(WidgetModels.habit(snap(), "a"))
    }

    @Test fun `the today widget shows an active shield`() = runBlocking {
        g.db.users().upsert(g.db.users().get()!!.copy(createdAt = g.time.now().toEpochMilli()))
        g.habits.save(habit("a"))
        g.shields.create("Exam week", ShieldReason.EXAMS, g.time.today(), g.time.today().plusDays(1))
        assertEquals("Exam week", WidgetModels.today(g.snapshots.snapshot.first()).shieldName)
        assertTrue(WidgetModels.habit(g.snapshots.snapshot.first(), "a")!!.shielded)
    }

    @Test fun `midnight refresh is booked for one minute past the next local midnight`() {
        g.time.instant = Instant.parse("2026-12-08T18:00:00Z") // 23:30 in Kolkata
        assertEquals(Duration.ofMinutes(31), WidgetUpdater.delayToNextMidnight(g.time))
        g.time.zoneId = ZoneId.of("Europe/London") // 18:00 in London
        assertEquals(Duration.ofHours(6).plusMinutes(1), WidgetUpdater.delayToNextMidnight(g.time))
        assertEquals(DayOfWeek.TUESDAY, g.time.today().dayOfWeek)
    }
}
