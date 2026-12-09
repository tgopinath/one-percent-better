package com.onepercent.domain.logic

import com.onepercent.domain.model.HabitCategory

data class AchievementStats(
    val totalCompletions: Int,
    val currentStreak: Int,
    val longestStreak: Int,
    /** Completions logged before 07:00 local time. */
    val earlyCompletions: Int,
    val completionsByCategory: Map<HabitCategory, Int>,
    val journalEntries: Int,
    val challengesCompleted: Int,
    val perfectDays: Int,
)

data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val icon: String,
    val xpReward: Int,
    val tier: Tier,
    /** Progress toward the goal as (current, target). */
    val progress: (AchievementStats) -> Pair<Int, Int>,
) {
    enum class Tier { BRONZE, SILVER, GOLD }

    fun isUnlocked(stats: AchievementStats): Boolean = progress(stats).let { (c, t) -> c >= t }
}

object Achievements {
    private fun cat(s: AchievementStats, c: HabitCategory) = s.completionsByCategory[c] ?: 0

    val all: List<Achievement> = listOf(
        Achievement("first_step", "First Step", "Complete your very first habit.", "footprint", 20, Achievement.Tier.BRONZE) { it.totalCompletions to 1 },
        Achievement("streak_3", "Warming Up", "Reach a 3-day streak.", "flame", 30, Achievement.Tier.BRONZE) { it.longestStreak to 3 },
        Achievement("streak_7", "7-Day Warrior", "Keep a 7-day streak.", "shield", 70, Achievement.Tier.SILVER) { it.longestStreak to 7 },
        Achievement("streak_30", "Month Strong", "Keep a 30-day streak.", "calendar", 250, Achievement.Tier.GOLD) { it.longestStreak to 30 },
        Achievement("streak_100", "100-Day Legend", "Keep a 100-day streak.", "crown", 600, Achievement.Tier.GOLD) { it.longestStreak to 100 },
        Achievement("early_bird", "Early Bird", "Complete 5 habits before 7 AM.", "sunrise", 50, Achievement.Tier.SILVER) { it.earlyCompletions to 5 },
        Achievement("reading_champion", "Reading Champion", "Complete 30 learning habits.", "book", 120, Achievement.Tier.SILVER) { cat(it, HabitCategory.LEARNING) to 30 },
        Achievement("fitness_hero", "Fitness Hero", "Complete 30 fitness habits.", "dumbbell", 120, Achievement.Tier.SILVER) { cat(it, HabitCategory.FITNESS) to 30 },
        Achievement("calm_mind", "Calm Mind", "Complete 30 mindfulness habits.", "lotus", 120, Achievement.Tier.SILVER) { cat(it, HabitCategory.MINDFULNESS) to 30 },
        Achievement("centurion", "Centurion", "Complete 100 habits in total.", "hundred", 200, Achievement.Tier.GOLD) { it.totalCompletions to 100 },
        Achievement("reflective", "Reflective", "Write 7 journal entries.", "feather", 60, Achievement.Tier.BRONZE) { it.journalEntries to 7 },
        Achievement("challenger", "Challenger", "Finish 10 daily challenges.", "target", 100, Achievement.Tier.SILVER) { it.challengesCompleted to 10 },
        Achievement("perfect_week", "Perfect Seven", "Have 7 days where every due habit was done.", "star", 100, Achievement.Tier.SILVER) { it.perfectDays to 7 },
    )

    fun byId(id: String): Achievement? = all.firstOrNull { it.id == id }

    /** Achievements that are unlocked by [stats] but not yet in [alreadyUnlocked]. */
    fun newlyUnlocked(stats: AchievementStats, alreadyUnlocked: Set<String>): List<Achievement> =
        all.filter { it.id !in alreadyUnlocked && it.isUnlocked(stats) }
}
