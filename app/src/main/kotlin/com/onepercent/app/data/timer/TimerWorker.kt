package com.onepercent.app.data.timer

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.onepercent.app.data.local.AppDatabase
import com.onepercent.app.data.notifications.NotificationHelper
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/** Completes a countdown that ended while its screen wasn't open, and says so. */
@HiltWorker
class TimerWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val timers: TimerRepository,
    private val db: AppDatabase,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val r = timers.finishIfDue() ?: return Result.success()
        if (r.completed) {
            val title = db.habits().get(r.habitId)?.title ?: "Your habit"
            NotificationHelper.show(
                applicationContext, ("timer" + r.habitId).hashCode(), NotificationHelper.CH_REMINDERS,
                "Timer done · $title", "Nice work. $title is checked off for today.", "habit:${r.habitId}",
            )
        }
        return Result.success()
    }
}
