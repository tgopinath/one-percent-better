package com.onepercent.domain.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Why a streak shield was raised. Only used for labels, icons and themed challenges. */
enum class ShieldReason(val label: String) {
    FESTIVAL("Festival"),
    EXAMS("Exams"),
    TRAVEL("Travel"),
    ILLNESS("Illness"),
    OTHER("Something else"),
}

/**
 * Suggested festival names. Festival dates move every year (most follow lunar or solar
 * calendars), so the app never hard-codes them: the user picks the range. [suggestedDays] is only
 * a starting length for the date picker. [fixedStart] is set only where the date never changes.
 */
enum class Festival(
    val label: String,
    val suggestedDays: Int,
    val hint: String,
    /** Month and day the festival always starts on, for fixed-date festivals only. */
    val fixedStart: Pair<Int, Int>? = null,
) {
    PONGAL("Pongal", 4, "Bhogi to Kaanum Pongal is usually four days in mid-January."),
    DIWALI("Diwali", 5, "Many families celebrate across five days, from Dhanteras to Bhai Dooj."),
    CHRISTMAS("Christmas", 3, "Christmas Eve to Boxing Day.", fixedStart = 12 to 24),
    RAMZAN("Ramzan", 7, "Ramzan lasts about a month, longer than one shield. Cover the days you need most, like the last week and Eid, and pause single habits if you need more."),
    NAVARATRI("Navaratri", 10, "Nine nights plus Vijayadashami."),
    ;

    companion object {
        fun parse(name: String?): Festival? = name?.let { n -> entries.firstOrNull { it.name == n } }
    }
}

/**
 * A streak shield: a date range in which missed days don't break any streak and don't count
 * against completion percentages. Completions inside the range still count as usual, so a
 * shield can only ever protect; it never earns XP or completions by itself.
 */
data class StreakShield(
    val id: String,
    val name: String,
    val reason: ShieldReason,
    val start: LocalDate,
    val end: LocalDate,
    /** Local date the shield was created; limits how far back a shield may start. */
    val createdOn: LocalDate,
    val festival: Festival? = null,
    /** Swap the daily 1% challenge for a themed one while the shield is on. */
    val themedChallenges: Boolean = false,
) {
    val days: Int get() = (ChronoUnit.DAYS.between(start, end) + 1).toInt().coerceAtLeast(0)

    operator fun contains(date: LocalDate): Boolean = !date.isBefore(start) && !date.isAfter(end)

    fun overlaps(other: StreakShield): Boolean = !start.isAfter(other.end) && !other.start.isAfter(end)

    fun dates(): Sequence<LocalDate> = generateSequence(start) { it.plusDays(1) }.takeWhile { !it.isAfter(end) }
}
