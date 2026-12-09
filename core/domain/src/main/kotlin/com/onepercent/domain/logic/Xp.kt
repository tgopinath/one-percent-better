package com.onepercent.domain.logic

import com.onepercent.domain.model.Difficulty
import com.onepercent.domain.model.XpEvent
import com.onepercent.domain.model.XpType
import java.time.LocalDate

/** XP rules. Awards are ledger rows with unique keys, so repeating an action never double-counts. */
object XpRules {
    const val PERFECT_DAY = 25
    const val JOURNAL = 15

    fun habit(difficulty: Difficulty): Int = difficulty.xp

    fun milestone(days: Int): Int = when (days) {
        3 -> 30
        7 -> 70
        14 -> 120
        30 -> 250
        60 -> 400
        100 -> 600
        365 -> 1500
        else -> 0
    }

    fun habitKey(habitId: String, date: LocalDate) = "habit:$habitId:$date"
    fun perfectDayKey(date: LocalDate) = "perfect:$date"
    fun journalKey(date: LocalDate) = "journal:$date"
    fun challengeKey(challengeId: String, date: LocalDate) = "challenge:$challengeId:$date"
    fun milestoneKey(days: Int) = "streak:$days"
    fun achievementKey(id: String) = "achievement:$id"

    fun total(events: Collection<XpEvent>): Int = events.distinctBy { it.key }.sumOf { it.amount }

    fun earnedOn(events: Collection<XpEvent>, date: LocalDate): Int =
        events.filter { it.date == date }.distinctBy { it.key }.sumOf { it.amount }

    fun event(key: String, type: XpType, amount: Int, date: LocalDate) = XpEvent(key, type, amount, date)
}

enum class Level(val title: String, val minXp: Int) {
    BEGINNER("Beginner", 0),
    EXPLORER("Explorer", 200),
    CONSISTENT("Consistent", 600),
    DISCIPLINED("Disciplined", 1500),
    ACHIEVER("Achiever", 3500),
    MASTER("Master", 7500);

    val next: Level? get() = entries.getOrNull(ordinal + 1)

    companion object {
        fun forXp(xp: Int): Level = entries.last { xp >= it.minXp }

        /** 0f..1f progress from the current level to the next one (1f at Master). */
        fun progress(xp: Int): Float {
            val level = forXp(xp)
            val next = level.next ?: return 1f
            return (xp - level.minXp).toFloat() / (next.minXp - level.minXp)
        }
    }
}
