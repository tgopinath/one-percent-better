package com.onepercent.domain.logic

import com.onepercent.domain.model.Challenge
import com.onepercent.domain.model.ChallengeCategory
import com.onepercent.domain.model.Goal
import java.time.LocalDate

/**
 * Picks the daily 1% challenge from the curated catalog. Deterministic: the same user, date and
 * history always get the same challenge, so it doesn't change when the app restarts.
 */
object ChallengeSelector {

    fun categoriesFor(goals: Set<Goal>): Set<ChallengeCategory> = goals.flatMapTo(HashSet()) {
        when (it) {
            Goal.FITNESS -> listOf(ChallengeCategory.PHYSICAL)
            Goal.MENTAL_HEALTH -> listOf(ChallengeCategory.MENTAL, ChallengeCategory.LIFESTYLE)
            Goal.DISCIPLINE -> listOf(ChallengeCategory.PRODUCTIVITY, ChallengeCategory.LIFESTYLE)
            Goal.SKILLS -> listOf(ChallengeCategory.LEARNING)
            Goal.PRODUCTIVITY -> listOf(ChallengeCategory.PRODUCTIVITY)
            Goal.FINANCE -> listOf(ChallengeCategory.LIFESTYLE)
            Goal.RELATIONSHIPS -> listOf(ChallengeCategory.SOCIAL)
            Goal.LIFESTYLE -> listOf(ChallengeCategory.LIFESTYLE, ChallengeCategory.PHYSICAL)
        }
    }

    /**
     * @param recentlyDone challenge ids completed in the last two weeks (not repeated)
     * @param skippedToday challenge ids the user skipped today (each skip moves to the next one)
     */
    fun daily(
        catalog: List<Challenge>,
        date: LocalDate,
        goals: Set<Goal>,
        recentlyDone: Set<String>,
        skippedToday: Set<String>,
        seed: String,
    ): Challenge? {
        if (catalog.isEmpty()) return null
        val preferred = categoriesFor(goals)
        // Mostly match the user's goals, but every third day mix in another category for variety.
        val useAll = preferred.isEmpty() || date.toEpochDay() % 3 == 0L
        val pool = catalog.filter { useAll || it.category in preferred }.ifEmpty { catalog }
        val fresh = pool.filter { it.id !in recentlyDone && it.id !in skippedToday }
        val candidates = fresh.ifEmpty { pool.filter { it.id !in skippedToday } }.ifEmpty { return null }
        val hash = (date.toEpochDay() * 31 + seed.hashCode()).let { if (it < 0) -it else it }
        return candidates[(hash % candidates.size).toInt()]
    }

    /** A short rotating set for the challenge screen ("today's picks"). */
    fun picks(catalog: List<Challenge>, date: LocalDate, count: Int = 4): List<Challenge> {
        if (catalog.isEmpty()) return emptyList()
        val start = (date.toEpochDay() % catalog.size).toInt().let { if (it < 0) it + catalog.size else it }
        return ChallengeCategory.entries.mapNotNull { c ->
            catalog.filter { it.category == c }.let { list -> list.getOrNull(start % list.size.coerceAtLeast(1)) }
        }.take(count)
    }
}
