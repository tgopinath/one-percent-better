package com.onepercent.app.data.timer

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.local.AppDatabase
import com.onepercent.app.data.local.CompletionEntity
import com.onepercent.app.data.prefs.SettingsStore
import com.onepercent.app.data.repo.HabitRepository
import com.onepercent.domain.logic.HabitTimer
import com.onepercent.domain.logic.TimerSession
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** What happened when a timer finished. */
data class TimerResult(val habitId: String, val completed: Boolean, val note: String?)

/**
 * Per-habit timer / stopwatch. One session at a time, stored in DataStore so it survives the
 * app being closed. A countdown completes its habit when it reaches zero: on screen if the timer
 * is open, otherwise from [TimerWorker], which WorkManager runs at (about) the finish time.
 * Completion goes through [HabitRepository.setDone], so it's idempotent and earns XP exactly
 * like the check button.
 */
@Singleton
class TimerRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: AppDatabase,
    private val settings: SettingsStore,
    private val habits: HabitRepository,
    private val time: TimeProvider,
) {
    private val lock = Mutex()
    val session: Flow<TimerSession?> = settings.timerSession

    fun nowMs(): Long = time.now().toEpochMilli()

    suspend fun current(): TimerSession? = session.first()

    /** Starts a timer for [habitId] (replacing any other); [minutes] null = stopwatch. */
    suspend fun start(habitId: String, minutes: Int?) = lock.withLock {
        val s = TimerSession.start(habitId, time.today(), minutes, nowMs())
        settings.setTimerSession(s)
        schedule(s)
    }

    suspend fun pause() = lock.withLock {
        val s = current() ?: return@withLock
        settings.setTimerSession(s.pause(nowMs()))
        cancelWork()
    }

    suspend fun resume() = lock.withLock {
        val s = current()?.resume(nowMs()) ?: return@withLock
        settings.setTimerSession(s)
        schedule(s)
    }

    /** Stops without checking in. */
    suspend fun cancel() = lock.withLock {
        settings.setTimerSession(null)
        cancelWork()
    }

    /** Ends the session and checks the habit in for the day the timer started. */
    suspend fun finish(): TimerResult? = lock.withLock { finishLocked() }

    /** Finishes only if a countdown has actually reached zero (used by the worker and on resume). */
    suspend fun finishIfDue(): TimerResult? = lock.withLock {
        val s = current() ?: return@withLock null
        if (s.isFinished(nowMs())) finishLocked() else null
    }

    private suspend fun finishLocked(): TimerResult? {
        val s = current() ?: return null
        val elapsed = s.elapsedMs(nowMs())
        val counted = s.targetSeconds?.let { minOf(elapsed, it * 1000L) } ?: elapsed
        val note = HabitTimer.completionNote(counted)
        settings.setTimerSession(null)
        cancelWork()
        val existing = db.completions().get(CompletionEntity.idFor(s.habitId, s.date.toString()))?.takeIf { !it.deleted }
        // Keep a note the user wrote themselves.
        val notes = if (existing?.notes.isNullOrBlank()) note else null
        val ok = runCatching { habits.setDone(s.habitId, s.date, true, notes) }.getOrDefault(false)
        return TimerResult(s.habitId, ok, note)
    }

    private fun schedule(s: TimerSession) {
        val at = s.finishesAtMs(nowMs())
        if (at == null) { cancelWork(); return }
        val req = OneTimeWorkRequestBuilder<TimerWorker>().setInitialDelay((at - nowMs()).coerceAtLeast(0), TimeUnit.MILLISECONDS).build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, req)
    }

    private fun cancelWork() {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    companion object {
        const val WORK_NAME = "habit-timer"
    }
}
