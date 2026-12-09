package com.onepercent.domain.logic

import com.onepercent.domain.model.Habit
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

data class Insight(val kind: Kind, val title: String, val body: String) {
    enum class Kind { CELEBRATE, PATTERN, SUGGESTION, ENCOURAGE }
}

/** Produces insights from the user's records. A future AI engine can implement the same interface. */
interface InsightEngine {
    fun weekly(habits: List<Habit>, calc: ProgressCalculator, today: LocalDate, currentStreak: Int): List<Insight>
}

/** Deterministic, rule-based insights. No network, no AI. */
class RuleBasedInsightEngine : InsightEngine {

    override fun weekly(habits: List<Habit>, calc: ProgressCalculator, today: LocalDate, currentStreak: Int): List<Insight> {
        val active = habits.filter { Schedule.isActiveOn(it, today) }
        if (active.isEmpty()) return listOf(
            Insight(Insight.Kind.SUGGESTION, "Start with one tiny habit", "Pick something you can do in two minutes. Small and steady beats big and rare."),
        )
        val from = today.minusDays(6)
        val out = mutableListOf<Insight>()
        val week = calc.period(from, today, today)
        val prev = calc.period(from.minusDays(7), from.minusDays(1), today)

        if (week.slots > 0) {
            val diff = week.percent - prev.percent
            out += when {
                prev.slots == 0 -> Insight(Insight.Kind.CELEBRATE, "Your first full week", "You completed ${week.percent}% of your planned habits in the last 7 days.")
                diff > 0 -> Insight(Insight.Kind.CELEBRATE, "Up $diff points this week", "You went from ${prev.percent}% to ${week.percent}% completion. That's what 1% better looks like.")
                diff < 0 -> Insight(Insight.Kind.ENCOURAGE, "A softer week", "Completion moved from ${prev.percent}% to ${week.percent}%. Every week is a fresh start; pick one habit to protect tomorrow.")
                else -> Insight(Insight.Kind.PATTERN, "Steady at ${week.percent}%", "Consistency is a skill. You held the same level as last week.")
            }
        }

        val rates = active.map { it to calc.habitRate(it, from, today, today) }.filter { it.second.slots > 0 }
        rates.maxByOrNull { it.second.percent }?.takeIf { it.second.percent >= 60 }?.let { (h, r) ->
            out += Insight(Insight.Kind.CELEBRATE, "Best habit: ${h.title}", "Done ${r.done.coerceAtMost(r.slots)} of ${r.slots} times this week.")
        }
        rates.minByOrNull { it.second.percent }?.takeIf { it.second.percent < 40 }?.let { (h, _) ->
            out += Insight(
                Insight.Kind.SUGGESTION,
                "Make \"${h.title}\" smaller",
                "This one is slipping. Try a two-minute version for a week, or move its reminder to a time you're usually free.",
            )
        }

        val byWeekday = DayOfWeek.entries.associateWith { dow ->
            (0L..27L).map { today.minusDays(it) }.filter { it.dayOfWeek == dow }.map { calc.day(it) }.filter { it.total > 0 }
        }.mapValues { (_, days) -> if (days.isEmpty()) -1 else days.sumOf { it.percent } / days.size }
        byWeekday.filterValues { it >= 0 }.maxByOrNull { it.value }?.let { (dow, pct) ->
            if (pct > 0) out += Insight(Insight.Kind.PATTERN, "${dow.getDisplayName(TextStyle.FULL, Locale.getDefault())}s are your strongest", "Over the last four weeks you average $pct% on ${dow.getDisplayName(TextStyle.FULL, Locale.getDefault())}s.")
        }

        if (currentStreak == 0 && week.slots > 0) {
            out += Insight(Insight.Kind.ENCOURAGE, "Restart, don't restart over", "Your history is still here. One habit today starts a new streak.")
        } else if (currentStreak >= 3) {
            out += Insight(Insight.Kind.CELEBRATE, "$currentStreak-day streak", "Momentum is on your side. Keep the next step small.")
        }
        return out
    }
}
