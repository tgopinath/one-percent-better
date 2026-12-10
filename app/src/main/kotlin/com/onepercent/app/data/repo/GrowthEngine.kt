package com.onepercent.app.data.repo

import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.local.AchievementUnlockEntity
import com.onepercent.app.data.local.AppDatabase
import com.onepercent.app.data.local.NotificationEntity
import com.onepercent.app.data.local.XpEventEntity
import com.onepercent.app.data.local.toDomain
import com.onepercent.app.data.prefs.SettingsStore
import com.onepercent.domain.logic.Achievement
import com.onepercent.domain.logic.AchievementStats
import com.onepercent.domain.logic.Achievements
import com.onepercent.domain.logic.ProgressCalculator
import com.onepercent.domain.logic.Streak
import com.onepercent.domain.logic.StreakCalculator
import com.onepercent.domain.logic.XpRules
import com.onepercent.domain.model.ChallengeStatus
import com.onepercent.domain.model.Completion
import com.onepercent.domain.model.Habit
import com.onepercent.domain.model.HabitCategory
import com.onepercent.domain.model.XpType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

sealed interface Celebration {
    data class Unlocked(val achievement: Achievement) : Celebration
    data class Milestone(val days: Int) : Celebration
}

/** Pure helper shared by the engine and the snapshot so both compute stats the same way. */
object StatsMath {
    fun firstDay(habits: List<Habit>, today: LocalDate): LocalDate = habits.minOfOrNull { it.startDate }?.coerceAtMost(today) ?: today

    fun perfectDays(calc: ProgressCalculator, from: LocalDate, to: LocalDate): Int {
        var n = 0
        var d = from
        while (!d.isAfter(to)) {
            val p = calc.day(d)
            if (p.total > 0 && p.completed == p.total) n++
            d = d.plusDays(1)
        }
        return n
    }

    fun stats(
        habits: List<Habit>,
        completions: List<Completion>,
        streak: Streak,
        calc: ProgressCalculator,
        journalEntries: Int,
        challengesCompleted: Int,
        today: LocalDate,
    ): AchievementStats {
        val categoryOf = habits.associate { it.id to it.category }
        val byCategory = HashMap<HabitCategory, Int>()
        completions.forEach { c -> categoryOf[c.habitId]?.let { byCategory[it] = (byCategory[it] ?: 0) + 1 } }
        return AchievementStats(
            totalCompletions = completions.size,
            currentStreak = streak.current,
            longestStreak = streak.longest,
            earlyCompletions = completions.count { it.localTime.isBefore(LocalTime.of(7, 0)) },
            completionsByCategory = byCategory,
            journalEntries = journalEntries,
            challengesCompleted = challengesCompleted,
            perfectDays = perfectDays(calc, firstDay(habits, today), today),
        )
    }
}

/**
 * Re-checks rewards after anything changes: perfect-day bonus, streak milestones and
 * achievements. Everything is derived from stored records; awards are idempotent ledger rows.
 */
@Singleton
class GrowthEngine @Inject constructor(
    private val db: AppDatabase,
    private val settings: SettingsStore,
    private val time: TimeProvider,
) {
    private val mutex = Mutex()
    private val _celebrations = MutableSharedFlow<Celebration>(extraBufferCapacity = 8)
    val celebrations: SharedFlow<Celebration> = _celebrations

    suspend fun evaluate(changedDate: LocalDate, celebrate: Boolean = true) = withContext(Dispatchers.Default) {
        mutex.withLock {
            val today = time.today()
            val now = time.now().toEpochMilli()
            val habits = db.habits().getAll().map { it.toDomain() }
            val completions = db.completions().getAll().map { it.toDomain() }
            val challenges = db.challenges().getAll().filter { it.status == ChallengeStatus.COMPLETED.name }
            val challengeDays = challenges.map { LocalDate.parse(it.date) }.toSet()
            val journalCount = db.journal().getAll().count()
            // Shields only skip missed days; they never add completions, so XP still needs real check-ins.
            val shields = ShieldMath.calendar(db.shields().getAll(), db.users().get(), time.zone(), today)
            val calc = ProgressCalculator(habits, completions, shields)

            // Perfect day bonus for the day that changed (removed again if a habit is unchecked).
            val day = calc.day(changedDate)
            val perfectKey = XpRules.perfectDayKey(changedDate)
            if (day.total > 0 && day.completed == day.total) {
                db.xp().upsert(XpEventEntity(perfectKey, XpType.PERFECT_DAY.name, XpRules.PERFECT_DAY, changedDate.toString(), now))
            } else {
                db.xp().remove(perfectKey)
            }

            val commitment = settings.current().commitment
            val streak = StreakCalculator.overall(habits, calc, challengeDays, commitment, StatsMath.firstDay(habits, today), today)

            for (m in StreakCalculator.MILESTONES) {
                if (streak.longest >= m && db.xp().get(XpRules.milestoneKey(m)) == null) {
                    db.xp().upsert(XpEventEntity(XpRules.milestoneKey(m), XpType.STREAK_MILESTONE.name, XpRules.milestone(m), today.toString(), now))
                    db.notifications().insert(NotificationEntity(title = "$m-day streak!", message = "You're on a $m-day streak. Keep going!", type = "streak", createdAt = now, target = "progress"))
                    if (celebrate) _celebrations.tryEmit(Celebration.Milestone(m))
                }
            }

            val stats = StatsMath.stats(habits, completions, streak, calc, journalCount, challenges.size, today)
            val unlocked = db.achievements().getAll().map { it.achievementId }.toSet()
            for (a in Achievements.newlyUnlocked(stats, unlocked)) {
                if (db.achievements().insertIgnore(AchievementUnlockEntity(a.id, now)) != -1L) {
                    db.xp().upsert(XpEventEntity(XpRules.achievementKey(a.id), XpType.ACHIEVEMENT.name, a.xpReward, today.toString(), now))
                    db.notifications().insert(NotificationEntity(title = "Achievement unlocked: ${a.title}", message = a.description, type = "achievement", createdAt = now, target = "achievements"))
                    if (celebrate) _celebrations.tryEmit(Celebration.Unlocked(a))
                }
            }
        }
    }

    /**
     * After records arrive from another device, re-derive the XP ledger from them
     * (same deterministic rules), then re-check milestones and achievements without fanfare.
     */
    suspend fun rebuildFromRecords() = withContext(Dispatchers.Default) {
        val now = time.now().toEpochMilli()
        val habits = db.habits().getAll().associateBy { it.id }
        mutex.withLock {
            db.xp().clearTypes(listOf(XpType.HABIT.name, XpType.JOURNAL.name, XpType.CHALLENGE.name))
            for (c in db.completions().getAll()) {
                val difficulty = habits[c.habitId]?.toDomain()?.difficulty ?: continue
                db.xp().upsert(XpEventEntity(XpRules.habitKey(c.habitId, LocalDate.parse(c.date)), XpType.HABIT.name, XpRules.habit(difficulty), c.date, now))
            }
            for (j in db.journal().getAll()) {
                db.xp().upsert(XpEventEntity(XpRules.journalKey(LocalDate.parse(j.date)), XpType.JOURNAL.name, XpRules.JOURNAL, j.date, now))
            }
            for (ch in db.challenges().getAll().filter { it.status == ChallengeStatus.COMPLETED.name }) {
                val reward = com.onepercent.domain.content.ChallengeCatalog.byId(ch.challengeId)?.xpReward ?: 20
                db.xp().upsert(XpEventEntity(XpRules.challengeKey(ch.challengeId, LocalDate.parse(ch.date)), XpType.CHALLENGE.name, reward, ch.date, now))
            }
        }
        evaluate(time.today(), celebrate = false)
    }
}
