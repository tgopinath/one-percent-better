package com.onepercent.app.data.notifications

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.local.AppDatabase
import com.onepercent.app.data.local.toDomain
import com.onepercent.app.data.prefs.NudgeFrequency
import com.onepercent.app.data.prefs.SettingsStore
import com.onepercent.domain.model.Habit
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

enum class Nudge { MORNING, AFTERNOON, EVENING }

/**
 * Schedules one WorkManager job per reminder, always for the next occurrence in the device's
 * current time zone. Each job reschedules the following one after it runs; a time-zone change
 * reschedules everything. WorkManager timing is approximate (Doze), which keeps battery use low.
 */
@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: AppDatabase,
    private val settings: SettingsStore,
    private val time: TimeProvider,
) {
    private val wm get() = WorkManager.getInstance(context)

    private fun now(): ZonedDateTime = time.now().atZone(time.zone())

    fun scheduleHabit(habit: Habit) {
        val next = ReminderMath.nextHabitTrigger(habit, now())
        if (next == null) { cancelHabit(habit.id); return }
        enqueue("habit-${habit.id}", next, workDataOf(ReminderWorker.KEY_TYPE to "habit", ReminderWorker.KEY_ID to habit.id))
    }

    fun cancelHabit(id: String) {
        wm.cancelUniqueWork("habit-$id")
    }

    suspend fun scheduleNudges() {
        val p = settings.current().notifications
        val wanted = buildSet {
            if (p.enabled && p.frequency != NudgeFrequency.MINIMAL) {
                if (p.morning) add(Nudge.MORNING)
                if (p.evening) add(Nudge.EVENING)
                if (p.afternoon && p.frequency == NudgeFrequency.MORE) add(Nudge.AFTERNOON)
            }
            // Streak alerts ride on the evening job even in Minimal mode.
            if (p.enabled && p.streaks) add(Nudge.EVENING)
        }
        for (n in Nudge.entries) {
            if (n !in wanted) { wm.cancelUniqueWork("nudge-${n.name}"); continue }
            val t = when (n) { Nudge.MORNING -> p.morningTime; Nudge.AFTERNOON -> p.afternoonTime; Nudge.EVENING -> p.eveningTime }
            enqueue("nudge-${n.name}", ReminderMath.nextDaily(t, now()), workDataOf(ReminderWorker.KEY_TYPE to "nudge", ReminderWorker.KEY_ID to n.name))
        }
    }

    suspend fun rescheduleAll() {
        val prefs = settings.current().notifications
        db.habits().getAll().map { it.toDomain() }.forEach { h ->
            if (prefs.enabled && prefs.habitReminders) scheduleHabit(h) else cancelHabit(h.id)
        }
        scheduleNudges()
    }

    private fun enqueue(name: String, at: ZonedDateTime, data: androidx.work.Data) {
        val delay = Duration.between(now(), at).toMillis().coerceAtLeast(0)
        val req = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(data)
            .addTag("reminder")
            .build()
        wm.enqueueUniqueWork(name, ExistingWorkPolicy.REPLACE, req)
    }
}
