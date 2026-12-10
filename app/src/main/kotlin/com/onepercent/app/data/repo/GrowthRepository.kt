package com.onepercent.app.data.repo

import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.local.AppDatabase
import com.onepercent.app.data.local.toDomain
import com.onepercent.app.data.prefs.SettingsStore
import com.onepercent.domain.logic.AchievementStats
import com.onepercent.domain.logic.DayProgress
import com.onepercent.domain.logic.Level
import com.onepercent.domain.logic.ProgressCalculator
import com.onepercent.domain.logic.ShieldCalendar
import com.onepercent.domain.logic.Streak
import com.onepercent.domain.logic.StreakCalculator
import com.onepercent.domain.logic.XpRules
import com.onepercent.domain.model.ChallengeStatus
import com.onepercent.domain.model.Completion
import com.onepercent.domain.model.Habit
import com.onepercent.domain.model.JournalEntry
import com.onepercent.domain.model.XpEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** Everything the dashboards need, computed from real records in one pass. */
data class GrowthSnapshot(
    val today: LocalDate,
    val habits: List<Habit>,
    val completions: List<Completion>,
    val calc: ProgressCalculator,
    val todayProgress: DayProgress,
    val streak: Streak,
    val xpEvents: List<XpEvent>,
    val totalXp: Int,
    val xpToday: Int,
    val level: Level,
    val levelProgress: Float,
    val unlocked: Map<String, Long>,
    val stats: AchievementStats,
    val challengeDays: Set<LocalDate>,
    val challengeDoneToday: Boolean,
    val journal: List<JournalEntry>,
    val commitment: Int,
    val firstDay: LocalDate,
    /** Accepted streak shields; streaks, strength and percentages all skip missed days inside them. */
    val shields: ShieldCalendar = ShieldCalendar.NONE,
) {
    val improvementsToday: Int get() = todayProgress.completed + if (challengeDoneToday) 1 else 0
    val dayTarget: Int get() = minOf(commitment, todayProgress.total.coerceAtLeast(1))
    val isEmpty: Boolean get() = habits.isEmpty()
}

@Singleton
class GrowthRepository @Inject constructor(
    private val db: AppDatabase,
    private val settings: SettingsStore,
    private val time: TimeProvider,
) {
    private data class Core(val habits: List<Habit>, val completions: List<Completion>, val xp: List<XpEvent>, val shields: ShieldCalendar)
    private data class Extra(val unlocked: Map<String, Long>, val challengeDays: Set<LocalDate>, val challengeCount: Int, val journal: List<JournalEntry>, val commitment: Int)

    val snapshot: Flow<GrowthSnapshot> = combine(
        combine(db.habits().observeAll(), db.completions().observeAll(), db.xp().observeAll(), db.shields().observeAll(), db.users().observe()) { h, c, x, sh, u ->
            Core(h.map { it.toDomain() }, c.map { it.toDomain() }, x.map { it.toDomain() }, ShieldMath.calendar(sh, u, time.zone(), time.today()))
        },
        combine(db.achievements().observeAll(), db.challenges().observeAll(), db.journal().observeAll(), settings.settings) { a, ch, j, s ->
            val done = ch.filter { it.status == ChallengeStatus.COMPLETED.name }
            Extra(a.associate { it.achievementId to it.unlockedAt }, done.map { LocalDate.parse(it.date) }.toSet(), done.size, j.map { it.toDomain() }, s.commitment)
        },
    ) { core, extra -> build(core, extra) }.flowOn(Dispatchers.Default)

    private fun build(core: Core, extra: Extra): GrowthSnapshot {
        val today = time.today()
        val calc = ProgressCalculator(core.habits, core.completions, core.shields)
        val firstDay = StatsMath.firstDay(core.habits, today)
        val streak = StreakCalculator.overall(core.habits, calc, extra.challengeDays, extra.commitment, firstDay, today)
        val total = XpRules.total(core.xp)
        return GrowthSnapshot(
            today = today,
            habits = core.habits,
            completions = core.completions,
            calc = calc,
            todayProgress = calc.day(today),
            streak = streak,
            xpEvents = core.xp,
            totalXp = total,
            xpToday = XpRules.earnedOn(core.xp, today),
            level = Level.forXp(total),
            levelProgress = Level.progress(total),
            unlocked = extra.unlocked,
            stats = StatsMath.stats(core.habits, core.completions, streak, calc, extra.journal.size, extra.challengeCount, today),
            challengeDays = extra.challengeDays,
            challengeDoneToday = today in extra.challengeDays,
            journal = extra.journal,
            commitment = extra.commitment,
            firstDay = firstDay,
            shields = core.shields,
        )
    }
}
