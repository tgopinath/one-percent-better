package com.onepercent.domain

import com.onepercent.domain.logic.Level
import com.onepercent.domain.logic.XpRules
import com.onepercent.domain.model.Difficulty
import com.onepercent.domain.model.XpType
import org.junit.Assert.assertEquals
import org.junit.Test

class XpAndLevelTest {

    @Test fun `duplicate awards are counted once`() {
        val key = XpRules.habitKey("h1", MON)
        val events = listOf(
            XpRules.event(key, XpType.HABIT, XpRules.habit(Difficulty.MEDIUM), MON),
            XpRules.event(key, XpType.HABIT, XpRules.habit(Difficulty.MEDIUM), MON),
        )
        assertEquals(15, XpRules.total(events))
    }

    @Test fun `xp earned on a day sums only that day`() {
        val events = listOf(
            XpRules.event("a", XpType.HABIT, 10, MON),
            XpRules.event("b", XpType.PERFECT_DAY, XpRules.PERFECT_DAY, MON),
            XpRules.event("c", XpType.HABIT, 10, MON.minusDays(1)),
        )
        assertEquals(35, XpRules.earnedOn(events, MON))
    }

    @Test fun `levels follow thresholds`() {
        assertEquals(Level.BEGINNER, Level.forXp(0))
        assertEquals(Level.EXPLORER, Level.forXp(200))
        assertEquals(Level.CONSISTENT, Level.forXp(1499))
        assertEquals(Level.MASTER, Level.forXp(100_000))
        assertEquals(0.5f, Level.progress(100), 0.001f)
        assertEquals(1f, Level.progress(10_000), 0.001f)
    }

    @Test fun `milestones award bonus xp`() {
        assertEquals(70, XpRules.milestone(7))
        assertEquals(0, XpRules.milestone(8))
    }
}
