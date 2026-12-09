package com.onepercent.domain

import com.onepercent.domain.content.ChallengeCatalog
import com.onepercent.domain.logic.AchievementStats
import com.onepercent.domain.logic.Achievements
import com.onepercent.domain.logic.ChallengeSelector
import com.onepercent.domain.logic.DayClock
import com.onepercent.domain.logic.ProgressCalculator
import com.onepercent.domain.logic.RuleBasedInsightEngine
import com.onepercent.domain.logic.RuleBasedRecommendationEngine
import com.onepercent.domain.logic.SyncMerge
import com.onepercent.domain.model.Entitlement
import com.onepercent.domain.model.Goal
import com.onepercent.domain.model.HabitCategory
import com.onepercent.domain.model.Plan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class RulesTest {

    private val stats = AchievementStats(0, 0, 0, 0, emptyMap(), 0, 0, 0)

    @Test fun `achievements unlock from real stats only once`() {
        assertTrue(Achievements.newlyUnlocked(stats, emptySet()).isEmpty())
        val s = stats.copy(totalCompletions = 1, longestStreak = 7)
        val ids = Achievements.newlyUnlocked(s, emptySet()).map { it.id }
        assertTrue("first_step" in ids && "streak_7" in ids && "streak_3" in ids)
        assertTrue(Achievements.newlyUnlocked(s, ids.toSet()).isEmpty())
    }

    @Test fun `category achievement needs that category`() {
        val s = stats.copy(completionsByCategory = mapOf(HabitCategory.FITNESS to 30))
        assertTrue(Achievements.newlyUnlocked(s, emptySet()).any { it.id == "fitness_hero" })
    }

    @Test fun `daily challenge is stable for a date and changes on skip`() {
        val a = ChallengeSelector.daily(ChallengeCatalog.all, MON, setOf(Goal.FITNESS), emptySet(), emptySet(), "u1")!!
        val b = ChallengeSelector.daily(ChallengeCatalog.all, MON, setOf(Goal.FITNESS), emptySet(), emptySet(), "u1")!!
        assertEquals(a.id, b.id)
        val c = ChallengeSelector.daily(ChallengeCatalog.all, MON, setOf(Goal.FITNESS), emptySet(), setOf(a.id), "u1")!!
        assertNotEquals(a.id, c.id)
    }

    @Test fun `recently completed challenges are not repeated`() {
        val first = ChallengeSelector.daily(ChallengeCatalog.all, MON, emptySet(), emptySet(), emptySet(), "u")!!
        val again = ChallengeSelector.daily(ChallengeCatalog.all, MON, emptySet(), setOf(first.id), emptySet(), "u")!!
        assertNotEquals(first.id, again.id)
    }

    @Test fun `same instant lands on the right local day in each time zone`() {
        val at = Instant.parse("2026-12-07T20:30:00Z")
        assertEquals(MON, DayClock.localDate(at, ZoneId.of("Europe/London")))
        assertEquals(MON.plusDays(1), DayClock.localDate(at, ZoneId.of("Asia/Kolkata")))
    }

    @Test fun `changing time zone never rewrites stored days`() {
        // Completions keep the LocalDate recorded at the time; progress reads that date.
        val calc = ProgressCalculator(listOf(habit()), done("h1", MON))
        assertEquals(100, calc.day(MON).percent)
    }

    @Test fun `entitlement expires`() {
        val now = Instant.parse("2026-12-08T00:00:00Z")
        assertTrue(Entitlement(Plan.MONTHLY, now.plusSeconds(60)).isPremium(now))
        assertFalse(Entitlement(Plan.MONTHLY, now.minusSeconds(60)).isPremium(now))
        assertFalse(Entitlement().isPremium(now))
    }

    @Test fun `sync merge is last write wins and keeps unsynced local edits`() {
        val l = SyncMerge.Versioned("local", 200)
        val r = SyncMerge.Versioned("remote", 100)
        assertEquals(SyncMerge.Action.PUSH_LOCAL, SyncMerge.decide(l, r, localDirty = true))
        assertEquals(SyncMerge.Action.TAKE_REMOTE, SyncMerge.decide(l, r.copy(updatedAt = 300), localDirty = true))
        assertEquals(SyncMerge.Action.TAKE_REMOTE, SyncMerge.decide(null, r, localDirty = false))
        assertEquals(SyncMerge.Action.KEEP_LOCAL, SyncMerge.decide(l, r, localDirty = false))
    }

    @Test fun `starter habits follow goals and time available`() {
        val picks = RuleBasedRecommendationEngine().starterHabits(setOf(Goal.FINANCE, Goal.FITNESS), minutesPerDay = 10)
        assertEquals(3, picks.size)
        assertTrue(picks.all { it.difficulty == com.onepercent.domain.model.Difficulty.EASY })
        assertTrue(picks.any { Goal.FINANCE in it.goals } && picks.any { Goal.FITNESS in it.goals })
        assertTrue(picks.none { it.premium })
    }

    @Test fun `insights encourage after a missed streak`() {
        val h = habit(start = MON.minusDays(20))
        val calc = ProgressCalculator(listOf(h), done("h1", MON.minusDays(10)))
        val insights = RuleBasedInsightEngine().weekly(listOf(h), calc, MON, currentStreak = 0)
        assertTrue(insights.any { it.title.startsWith("Restart") })
    }
}
