package com.onepercent.app.data.notifications

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.local.AppDatabase
import com.onepercent.app.data.local.CompletionEntity
import com.onepercent.app.data.local.NotificationEntity
import com.onepercent.app.data.local.toDomain
import com.onepercent.app.data.prefs.SettingsStore
import com.onepercent.app.data.repo.GrowthRepository
import com.onepercent.domain.logic.Schedule
import com.onepercent.domain.logic.StreakCalculator
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

/**
 * Posts one reminder if it's still useful, then schedules the next one.
 * Rules that keep notifications respectful:
 *  - nothing during quiet hours
 *  - at most [DAILY_CAP] app notifications per day
 *  - no reminder for a habit that's already done, and no nudge once the day is complete
 */
@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val db: AppDatabase,
    private val settings: SettingsStore,
    private val scheduler: ReminderScheduler,
    private val growth: GrowthRepository,
    private val time: TimeProvider,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val type = inputData.getString(KEY_TYPE) ?: return Result.success()
        val id = inputData.getString(KEY_ID) ?: return Result.success()
        val prefs = settings.current().notifications
        val user = db.users().get()
        try {
            if (user != null && prefs.enabled && !prefs.isQuiet(time.localTime()) && underCap()) {
                when (type) {
                    "habit" -> if (prefs.habitReminders) habitReminder(id)
                    "nudge" -> nudge(Nudge.valueOf(id), prefs)
                }
            }
        } finally {
            // Always line up the next occurrence.
            when (type) {
                "habit" -> db.habits().get(id)?.takeIf { !it.deleted }?.let { scheduler.scheduleHabit(it.toDomain()) }
                "nudge" -> scheduler.scheduleNudges()
            }
        }
        return Result.success()
    }

    private suspend fun underCap(): Boolean {
        val startOfDay = time.today().atStartOfDay(time.zone()).toInstant().toEpochMilli()
        return db.notifications().countSince(startOfDay) < DAILY_CAP
    }

    private suspend fun habitReminder(habitId: String) {
        val h = db.habits().get(habitId)?.takeIf { !it.deleted }?.toDomain() ?: return
        val today = time.today()
        val done = db.completions().get(CompletionEntity.idFor(h.id, today.toString()))?.deleted == false
        val weekCount = db.completions().getAll().count { it.habitId == h.id && !java.time.LocalDate.parse(it.date).isBefore(Schedule.weekStart(today)) && it.date != today.toString() }
        if (done || !Schedule.showsOn(h, today, weekCount, false)) return
        post("Time for ${h.title}", h.description.ifBlank { "A small step now keeps your streak growing." }, NotificationHelper.CH_REMINDERS, "reminder", "habit:${h.id}", h.id.hashCode())
    }

    private suspend fun nudge(n: Nudge, prefs: com.onepercent.app.data.prefs.NotificationPrefs) {
        val s = growth.snapshot.first()
        if (s.habits.isEmpty()) return
        val day = s.todayProgress
        when (n) {
            Nudge.MORNING -> if (prefs.morning && day.completed == 0)
                post("Good morning!", "Make today count. Complete your first habit.", NotificationHelper.CH_NUDGES, "nudge", "home", 1001)
            Nudge.AFTERNOON -> if (prefs.afternoon && day.total > 0 && day.completed < day.total)
                post("Your 1% improvement is waiting", "${day.remaining} habit${if (day.remaining == 1) "" else "s"} left today.", NotificationHelper.CH_NUDGES, "nudge", "home", 1002)
            Nudge.EVENING -> {
                val outcome = StreakCalculator.dayOutcome(day, s.challengeDoneToday, s.commitment)
                // No "streak at risk" alert on a shielded day: the shield already protects it.
                val streakAtRisk = prefs.streaks && s.streak.current >= 3 && outcome == StreakCalculator.DayOutcome.MISSED
                val wroteToday = s.journal.any { it.date == s.today }
                when {
                    streakAtRisk -> post("You're on a ${s.streak.current}-day streak", "Keep going! One habit tonight keeps it alive.", NotificationHelper.CH_STREAKS, "streak", "home", 1003)
                    prefs.evening && !wroteToday -> post("Evening reflection", "Take two minutes to complete today's reflection.", NotificationHelper.CH_NUDGES, "nudge", "journal", 1004)
                }
            }
        }
    }

    private suspend fun post(title: String, text: String, channel: String, type: String, target: String, notifId: Int) {
        NotificationHelper.show(applicationContext, notifId, channel, title, text, target)
        db.notifications().insert(NotificationEntity(title = title, message = text, type = type, createdAt = time.now().toEpochMilli(), target = target))
    }

    companion object {
        const val KEY_TYPE = "type"
        const val KEY_ID = "id"
        const val DAILY_CAP = 6
    }
}
