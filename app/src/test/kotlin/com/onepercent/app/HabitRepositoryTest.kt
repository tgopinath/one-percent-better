package com.onepercent.app

import com.onepercent.app.data.local.CompletionEntity
import com.onepercent.domain.logic.XpRules
import com.onepercent.domain.model.Difficulty
import com.onepercent.domain.model.Frequency
import com.onepercent.domain.model.Habit
import com.onepercent.domain.model.HabitCategory
import com.onepercent.domain.model.HabitStatus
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
import java.time.Instant
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, sdk = [35])
class HabitRepositoryTest {
    private lateinit var g: TestGraph

    private fun habit(id: String = "h1", difficulty: Difficulty = Difficulty.MEDIUM) = Habit(
        id = id, title = "Read", category = HabitCategory.LEARNING, icon = "book", color = 0xFF6C63FF,
        frequency = Frequency.Daily, startDate = g.time.today().minusDays(10), difficulty = difficulty, createdAt = Instant.EPOCH,
    )

    @Before fun setUp() { g = TestGraph(); runBlocking { g.habits.save(habit()) } }
    @After fun tearDown() { g.db.close() }

    @Test fun `duplicate completion requests create one record and one XP award`() = runBlocking {
        val today = g.time.today()
        g.habits.setDone("h1", today, true)
        g.habits.setDone("h1", today, true)
        g.habits.setDone("h1", today, true)
        assertEquals(1, g.db.completions().getAll().size)
        val habitXp = g.db.xp().getAll().filter { it.key == XpRules.habitKey("h1", today) }
        assertEquals(1, habitXp.size)
        assertEquals(15, habitXp.single().amount)
    }

    @Test fun `unchecking removes the completion and its XP but keeps history rows soft-deleted for sync`() = runBlocking {
        val today = g.time.today()
        g.habits.setDone("h1", today, true)
        g.habits.setDone("h1", today, false)
        assertTrue(g.db.completions().getAll().isEmpty())
        val row = g.db.completions().get(CompletionEntity.idFor("h1", today.toString()))
        assertNotNull(row); assertTrue(row!!.deleted); assertTrue(row.dirty)
        assertNull(g.db.xp().get(XpRules.habitKey("h1", today)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `future completions are rejected`() = runBlocking<Unit> {
        g.habits.setDone("h1", g.time.today().plusDays(1), true)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `edits older than 7 days are rejected`() = runBlocking<Unit> {
        g.habits.setDone("h1", g.time.today().minusDays(8), true)
    }

    @Test fun `perfect day bonus is awarded and withdrawn`() = runBlocking {
        val today = g.time.today()
        g.habits.setDone("h1", today, true)
        assertNotNull(g.db.xp().get(XpRules.perfectDayKey(today)))
        g.habits.setDone("h1", today, false)
        assertNull(g.db.xp().get(XpRules.perfectDayKey(today)))
    }

    @Test fun `first completion unlocks First Step exactly once`() = runBlocking {
        g.habits.setDone("h1", g.time.today(), true)
        g.habits.setDone("h1", g.time.today().minusDays(1), true)
        val unlocked = g.db.achievements().getAll().map { it.achievementId }
        assertEquals(1, unlocked.count { it == "first_step" })
        assertNotNull(g.db.xp().get(XpRules.achievementKey("first_step")))
    }

    @Test fun `completion uses the local day and survives a time zone change`() = runBlocking {
        // 20:30 UTC on 7 Dec is already 8 Dec in India.
        g.time.instant = Instant.parse("2026-12-07T20:30:00Z")
        g.time.zoneId = ZoneId.of("Asia/Kolkata")
        g.habits.toggle("h1")
        assertEquals("2026-12-08", g.db.completions().getAll().single().date)
        // User flies to London: same instant is 7 Dec there. The stored record does not move.
        g.time.zoneId = ZoneId.of("Europe/London")
        assertEquals("2026-12-08", g.db.completions().getAll().single().date)
        // Today in London (7 Dec) is still open.
        assertFalse(g.db.completions().getAll().any { it.date == "2026-12-07" })
    }

    @Test fun `offline completion is queued for sync and an interrupted sync never loses a newer edit`() = runBlocking {
        val today = g.time.today()
        g.habits.setDone("h1", today, true)
        val first = g.db.completions().dirty().single()
        // A newer edit lands while the first push is in flight...
        g.time.instant = g.time.instant.plusSeconds(60)
        g.habits.saveNote("h1", today, "felt great")
        // ...then the old push finishes and tries to mark clean with its stale timestamp.
        g.db.completions().markClean(first.id, first.updatedAt)
        assertEquals(1, g.db.completions().dirty().size)
        val latest = g.db.completions().dirty().single()
        g.db.completions().markClean(latest.id, latest.updatedAt)
        assertTrue(g.db.completions().dirty().isEmpty())
    }

    @Test fun `pausing keeps history and paused days are not missed`() = runBlocking {
        g.habits.pause("h1")
        val h = g.db.habits().get("h1")!!
        assertEquals(HabitStatus.PAUSED.name, h.status)
        assertTrue(h.pausedRanges.startsWith(g.time.today().toString()))
        g.habits.resume("h1")
        assertEquals(HabitStatus.ACTIVE.name, g.db.habits().get("h1")!!.status)
    }

    @Test fun `missing multiple days never deletes historical data`() = runBlocking {
        val today = g.time.today()
        g.habits.setDone("h1", today.minusDays(6), true)
        g.time.instant = g.time.instant.plusSeconds(5 * 86400L)
        g.growth.evaluate(g.time.today())
        assertEquals(1, g.db.completions().getAll().size)
        assertTrue(g.db.xp().getAll().isNotEmpty())
    }
}
