package com.onepercent.domain.logic

import com.onepercent.domain.model.StreakShield
import java.time.LocalDate
import java.time.YearMonth

/** Answers "is this date shielded?" quickly. Build it from [ShieldPolicy.accepted] shields only. */
class ShieldCalendar(shields: Collection<StreakShield>) {
    val shields: List<StreakShield> = shields.sortedBy { it.start }
    private val covered: Set<LocalDate> = this.shields.flatMapTo(HashSet()) { it.dates().asIterable() }

    fun covers(date: LocalDate): Boolean = date in covered

    fun shieldOn(date: LocalDate): StreakShield? = shields.firstOrNull { date in it }

    val isEmpty: Boolean get() = shields.isEmpty()

    companion object {
        val NONE = ShieldCalendar(emptyList())
    }
}

/**
 * The shield allowance. One simple, free rule that's easy to explain and hard to game:
 *
 *  - Every calendar month adds [MONTHLY_GRANT] shield-days to your bank.
 *  - Unused days roll over, but the bank never holds more than [BANK_CAP] days, so you can save
 *    up for a long festival or exam season but can't stockpile.
 *  - Each shielded day costs one shield-day, charged to the month the day falls in. Days in
 *    future months can use those months' grants, so you can plan ahead.
 *  - One shield lasts at most [MAX_DAYS] days and shields never overlap.
 *  - A shield may start at most [MAX_BACKDATE_DAYS] day before the day you create it (a one-day
 *    grace for "I was ill yesterday"), and at most [MAX_LEAD_DAYS] days ahead.
 *  - Shields that have started can be ended early but not deleted; only future shields can be
 *    deleted. Ending early refunds the unused days.
 *
 * Shields never award anything: completions are still needed for XP, perfect days and
 * milestones. They only stop missed days from breaking streaks and lowering percentages.
 * The same rule is re-checked by Cloud Functions (firebase/functions/src/rules.ts).
 */
object ShieldPolicy {
    const val MONTHLY_GRANT = 4
    const val BANK_CAP = 14
    const val MAX_DAYS = 14
    const val MAX_BACKDATE_DAYS = 1L
    const val MAX_LEAD_DAYS = 180L

    enum class Problem(val message: String) {
        END_BEFORE_START("The end date must be on or after the start date."),
        TOO_LONG("A shield can cover at most $MAX_DAYS days."),
        TOO_FAR_BACK("Shields can start today or yesterday at the earliest."),
        TOO_FAR_AHEAD("Shields can be planned up to six months ahead."),
        OVERLAPS("This overlaps a shield you already have."),
        NOT_ENOUGH_DAYS("Not enough shield-days left for these dates."),
        BLANK_NAME("Give the shield a name."),
    }

    /** Shield-days used per calendar month. */
    fun usage(shields: Collection<StreakShield>): Map<YearMonth, Int> {
        val out = HashMap<YearMonth, Int>()
        shields.forEach { s -> s.dates().forEach { d -> YearMonth.from(d).let { out[it] = (out[it] ?: 0) + 1 } } }
        return out
    }

    /**
     * Bank balance at the end of each month, from [since] until the last month with shields
     * (at least [through]). A negative value means the shields overspend.
     */
    fun balances(shields: Collection<StreakShield>, since: YearMonth, through: YearMonth): Map<YearMonth, Int> =
        balancesFromUsage(usage(shields), since, through)

    private fun affordable(shields: Collection<StreakShield>, since: YearMonth, through: YearMonth): Boolean =
        balances(shields, since, through).values.all { it >= 0 }

    /** Everything wrong with [candidate] given the already [existing] shields, or empty if it's fine. */
    fun check(candidate: StreakShield, existing: Collection<StreakShield>, since: YearMonth): List<Problem> {
        val problems = mutableListOf<Problem>()
        if (candidate.name.isBlank()) problems += Problem.BLANK_NAME
        if (candidate.end.isBefore(candidate.start)) return problems + Problem.END_BEFORE_START
        if (candidate.days > MAX_DAYS) problems += Problem.TOO_LONG
        if (candidate.start.isBefore(candidate.createdOn.minusDays(MAX_BACKDATE_DAYS))) problems += Problem.TOO_FAR_BACK
        if (candidate.start.isAfter(candidate.createdOn.plusDays(MAX_LEAD_DAYS))) problems += Problem.TOO_FAR_AHEAD
        val others = existing.filter { it.id != candidate.id }
        if (others.any { it.overlaps(candidate) }) problems += Problem.OVERLAPS
        if (problems.isEmpty() && !affordable(others + candidate, since, YearMonth.from(candidate.createdOn))) problems += Problem.NOT_ENOUGH_DAYS
        return problems
    }

    /**
     * The shields that count, replayed in creation order. A shield that breaks any rule given the
     * ones accepted before it is ignored, so hand-edited data can't stretch the allowance.
     */
    fun accepted(shields: Collection<StreakShield>, since: YearMonth): List<StreakShield> {
        val ok = mutableListOf<StreakShield>()
        shields.sortedWith(compareBy<StreakShield>({ it.createdOn }, { it.start }, { it.id })).forEach { s ->
            if (check(s, ok, since).isEmpty()) ok += s
        }
        return ok
    }

    /**
     * Shield-days you could still spend in [today]'s month without overspending any month.
     */
    fun availableNow(shields: Collection<StreakShield>, since: YearMonth, today: LocalDate): Int {
        val month = YearMonth.from(today)
        val used = usage(accepted(shields, since))
        var best = 0
        for (x in 1..BANK_CAP) {
            val probe = used.toMutableMap().apply { this[month] = (this[month] ?: 0) + x }
            if (balancesFromUsage(probe, since, month).values.any { it < 0 }) break
            best = x
        }
        return best
    }

    private fun balancesFromUsage(used: Map<YearMonth, Int>, since: YearMonth, through: YearMonth): Map<YearMonth, Int> {
        val first = (used.keys + since).min()
        val last = (used.keys + through).max()
        val out = LinkedHashMap<YearMonth, Int>()
        var bank = 0
        var m = first
        while (!m.isAfter(last)) {
            bank = minOf(BANK_CAP, bank + MONTHLY_GRANT) - (used[m] ?: 0)
            out[m] = bank
            m = m.plusMonths(1)
        }
        return out
    }

    /** Builds the calendar the streak, XP and analytics rules use. */
    fun calendar(shields: Collection<StreakShield>, since: YearMonth): ShieldCalendar = ShieldCalendar(accepted(shields, since))
}
