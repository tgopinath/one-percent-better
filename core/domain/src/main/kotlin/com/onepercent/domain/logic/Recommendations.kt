package com.onepercent.domain.logic

import com.onepercent.domain.content.HabitTemplate
import com.onepercent.domain.content.HabitTemplates
import com.onepercent.domain.model.Difficulty
import com.onepercent.domain.model.Goal

/** Suggests habits. Rule-based today; an AI engine can implement this later. */
interface RecommendationEngine {
    fun starterHabits(goals: Set<Goal>, minutesPerDay: Int, existingTitles: Set<String> = emptySet(), count: Int = 3): List<HabitTemplate>
}

class RuleBasedRecommendationEngine : RecommendationEngine {
    override fun starterHabits(goals: Set<Goal>, minutesPerDay: Int, existingTitles: Set<String>, count: Int): List<HabitTemplate> {
        val free = HabitTemplates.all.filter { !it.premium && it.title !in existingTitles }
        val easyOnly = minutesPerDay <= 15
        val pool = if (easyOnly) free.filter { it.difficulty == Difficulty.EASY } else free
        val ordered = goals.ifEmpty { setOf(Goal.LIFESTYLE, Goal.MENTAL_HEALTH, Goal.SKILLS) }.toList()
        val picked = LinkedHashSet<HabitTemplate>()
        // Round-robin through goals so each chosen goal gets a habit before any gets two.
        var round = 0
        while (picked.size < count && round < 5) {
            for (g in ordered) {
                if (picked.size >= count) break
                pool.filter { g in it.goals && it !in picked }.getOrNull(0)?.let { picked += it }
            }
            round++
        }
        if (picked.size < count) picked += pool.filter { it !in picked }.take(count - picked.size)
        return picked.toList()
    }
}
