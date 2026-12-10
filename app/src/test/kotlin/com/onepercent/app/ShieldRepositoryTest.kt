package com.onepercent.app

import com.onepercent.app.data.repo.ChallengeRepository
import com.onepercent.app.data.repo.ShieldRejected
import com.onepercent.domain.logic.ShieldPolicy
import com.onepercent.domain.logic.XpRules
import com.onepercent.domain.model.Festival
import com.onepercent.domain.model.Frequency
import com.onepercent.domain.model.Habit
import com.onepercent.domain.model.HabitCategory
import com.onepercent.domain.model.ShieldReason
import kotlinx.coroutines.flow.first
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

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, sdk = [35])
class ShieldRepositoryTest {
    private lateinit var g: TestGraph

    @Before fun setUp() {
        g = TestGraph()
        runBlocking {
            // A brand-new account this month: the allowance starts at 4 days.
            val u = g.db.users().get()!!
            g.db.users().upsert(u.copy(createdAt = g.time.now().toEpochMilli()))
            g.habits.save(
                Habit(
                    id = "h1", title = "Read", category = HabitCategory.LEARNING, icon = "book", color = 0xFF6C63FF,
                    frequency = Frequency.Daily, startDate = g.time.today().minusDays(20), createdAt = Instant.EPOCH,
                ),
            )
        }
    }

    @After fun tearDown() { g.db.close() }

    @Test fun `a shield keeps the overall and habit streak alive through missed days`() = runBlocking {
        val today = g.time.today()
        for (d in 3L..7L) g.db.completions().upsert(completion("h1", today.minusDays(d)))
        g.habits.setDone("h1", today, true)
        assertEquals(1, g.snapshots.snapshot.first().streak.current)

        // Yesterday's miss can still be shielded (one-day grace), the day before too since it's one range.
        val e = runCatching { g.shields.create("Fever", ShieldReason.ILLNESS, today.minusDays(2), today.minusDays(1)) }
        // Starting two days back breaks the backdating rule.
        assertTrue(e.exceptionOrNull() is ShieldRejected)
        g.shields.create("Fever", ShieldReason.ILLNESS, today.minusDays(1), today.minusDays(1))
        g.habits.setDone("h1", today.minusDays(2), true)
        val s = g.snapshots.snapshot.first()
        assertEquals(7, s.streak.current) // days 7..2 done, yesterday shielded, today done
        assertTrue(s.calc.day(today.minusDays(1)).shielded)
    }

    @Test fun `shields never award XP on their own`() = runBlocking {
        val today = g.time.today()
        val before = g.db.xp().getAll().sumOf { it.amount }
        g.shields.create("Diwali", ShieldReason.FESTIVAL, today, today.plusDays(2), Festival.DIWALI, themedChallenges = true)
        assertEquals(before, g.db.xp().getAll().sumOf { it.amount })
        assertNull(g.db.xp().get(XpRules.perfectDayKey(today)))
    }

    @Test fun `the allowance is enforced and refunded when a shield ends early`() = runBlocking {
        val today = g.time.today()
        val tooLong = runCatching { g.shields.create("Exams", ShieldReason.EXAMS, today, today.plusDays(4)) }.exceptionOrNull()
        assertTrue(tooLong is ShieldRejected && ShieldPolicy.Problem.NOT_ENOUGH_DAYS in tooLong.problems)

        val s = g.shields.create("Exams", ShieldReason.EXAMS, today, today.plusDays(3))
        assertEquals(0, g.shields.state.first().availableNow)

        g.shields.endEarly(s.id) // started today -> removed entirely, all days refunded
        assertEquals(4, g.shields.state.first().availableNow)
        assertTrue(g.shields.state.first().shields.isEmpty())
    }

    @Test fun `only future shields can be deleted, running ones are ended`() = runBlocking {
        val today = g.time.today()
        val running = g.shields.create("Trip", ShieldReason.TRAVEL, today.minusDays(1), today.plusDays(1))
        assertFalse(g.shields.delete(running.id))
        g.shields.endEarly(running.id)
        val ended = g.shields.state.first().shields.single()
        assertEquals(today.minusDays(1), ended.end)

        val future = g.shields.create("Later", ShieldReason.OTHER, today.plusDays(10), today.plusDays(10))
        assertTrue(g.shields.delete(future.id))
        assertEquals(1, g.shields.state.first().shields.size)
        assertTrue(g.db.shields().get(future.id)!!.deleted)
    }

    @Test fun `creating a shield marks the profile for sync`() = runBlocking {
        g.db.users().upsert(g.db.users().get()!!.copy(dirty = false))
        g.shields.create("Pongal", ShieldReason.FESTIVAL, g.time.today(), g.time.today(), Festival.PONGAL)
        assertTrue(g.db.users().get()!!.dirty)
        assertTrue(g.db.shields().getAll().single().dirty)
    }

    @Test fun `themed festival challenges replace the daily pick while the shield is on`() = runBlocking {
        val challenges = ChallengeRepository(g.db, g.settings, g.time, g.growth, g.sync)
        val today = g.time.today()
        g.shields.create("Pongal", ShieldReason.FESTIVAL, today, today.plusDays(2), Festival.PONGAL, themedChallenges = true)
        val pick = challenges.today.first()
        assertNotNull(pick.challenge)
        assertTrue(pick.challenge!!.id.startsWith("fest_pongal_"))
        assertEquals("Pongal", pick.themedBy)

        // Completing it goes through the normal ledger with the normal key and reward.
        challenges.complete(pick.challenge!!.id)
        assertEquals(20, g.db.xp().get(XpRules.challengeKey(pick.challenge!!.id, today))!!.amount)

        g.shields.setThemedChallenges(g.db.shields().getAll().single().id, false)
        g.db.challenges().getAll().forEach { g.db.challenges().upsert(it.copy(status = "SKIPPED")) }
        assertFalse(challenges.today.first().challenge!!.id.startsWith("fest_"))
    }

    private fun completion(habitId: String, date: java.time.LocalDate) = com.onepercent.app.data.local.CompletionEntity(
        com.onepercent.app.data.local.CompletionEntity.idFor(habitId, date.toString()), habitId, "u1", date.toString(), 0, "08:00", "Asia/Kolkata", 10, "", 0,
    )
}
