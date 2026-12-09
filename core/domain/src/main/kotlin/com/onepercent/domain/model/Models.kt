package com.onepercent.domain.model

import java.time.Instant
import java.time.LocalDate

enum class Mood(val label: String, val emoji: String, val score: Int) {
    EXCELLENT("Excellent", "😄", 5),
    GOOD("Good", "🙂", 4),
    NORMAL("Normal", "😐", 3),
    LOW("Low", "😔", 2),
    DIFFICULT("Difficult", "😣", 1),
}

data class JournalEntry(
    val id: String,
    val date: LocalDate,
    val mood: Mood?,
    val accomplished: String = "",
    val learned: String = "",
    val improve: String = "",
    val gratitude: String = "",
    val notes: String = "",
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    val isEmpty: Boolean
        get() = mood == null && listOf(accomplished, learned, improve, gratitude, notes).all { it.isBlank() }
}

enum class ChallengeCategory(val label: String) {
    PHYSICAL("Physical"),
    MENTAL("Mental"),
    LEARNING("Learning"),
    PRODUCTIVITY("Productivity"),
    LIFESTYLE("Lifestyle"),
    SOCIAL("Social"),
}

data class Challenge(
    val id: String,
    val title: String,
    val description: String,
    val category: ChallengeCategory,
    val minutes: Int,
    val difficulty: Difficulty,
    val instructions: List<String>,
    val xpReward: Int,
    val isCustom: Boolean = false,
)

enum class ChallengeStatus { COMPLETED, SKIPPED }

data class UserChallenge(
    val challengeId: String,
    val date: LocalDate,
    val status: ChallengeStatus,
    val at: Instant,
)

enum class Goal(val label: String) {
    FITNESS("Improve fitness"),
    MENTAL_HEALTH("Improve mental health"),
    DISCIPLINE("Build discipline"),
    SKILLS("Learn new skills"),
    PRODUCTIVITY("Improve productivity"),
    FINANCE("Build financial discipline"),
    RELATIONSHIPS("Improve relationships"),
    LIFESTYLE("Develop a better lifestyle"),
}

enum class XpType { HABIT, PERFECT_DAY, CHALLENGE, JOURNAL, STREAK_MILESTONE, ACHIEVEMENT }

/** One row in the XP ledger. [key] is unique so the same award can never be counted twice. */
data class XpEvent(
    val key: String,
    val type: XpType,
    val amount: Int,
    val date: LocalDate,
)

enum class Plan { FREE, MONTHLY, ANNUAL }

data class Entitlement(
    val plan: Plan = Plan.FREE,
    val expiresAt: Instant? = null,
    /** True when a Cloud Function has checked the purchase with Google Play. */
    val serverVerified: Boolean = false,
) {
    fun isPremium(now: Instant): Boolean =
        plan != Plan.FREE && (expiresAt == null || expiresAt.isAfter(now))
}
