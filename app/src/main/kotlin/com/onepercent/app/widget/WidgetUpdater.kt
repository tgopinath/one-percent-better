package com.onepercent.app.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.local.AppDatabase
import com.onepercent.app.data.repo.GrowthRepository
import com.onepercent.app.data.repo.HabitRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import java.time.Duration
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** Lets Glance code (which Hilt can't construct) reach the app's singletons. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun growth(): GrowthRepository
    fun habits(): HabitRepository
    fun time(): TimeProvider
}

fun Context.widgetDeps(): WidgetEntryPoint = EntryPointAccessors.fromApplication(applicationContext, WidgetEntryPoint::class.java)

/**
 * Keeps widgets fresh:
 *  - whenever habits, completions, XP, challenges or shields change (in the app, from a widget
 *    tap, or from sync), debounced so a burst of writes causes one redraw;
 *  - just after local midnight, so "today" rolls over (rescheduled after every run and on
 *    time-zone or clock changes).
 */
@Singleton
class WidgetUpdater @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: AppDatabase,
    private val time: TimeProvider,
) {
    @OptIn(FlowPreview::class)
    fun start(scope: CoroutineScope) {
        scope.launch {
            db.invalidationTracker.createFlow(*WATCHED, emitInitialState = false)
                .debounce(300)
                .collect { refreshAll(context) }
        }
        scheduleMidnight()
    }

    fun scheduleMidnight() = scheduleMidnight(context, time)

    companion object {
        private val WATCHED = arrayOf("habits", "habit_completions", "xp_events", "user_challenges", "streak_shields", "users")
        private const val MIDNIGHT_WORK = "widget-midnight"

        suspend fun refreshAll(context: Context) {
            runCatching { TodayWidget().updateAll(context) }
            runCatching { HabitWidget().updateAll(context) }
        }

        /** Delay from now until one minute past the next local midnight. */
        fun delayToNextMidnight(time: TimeProvider): Duration {
            val now = time.now().atZone(time.zone())
            val next = now.toLocalDate().plusDays(1).atStartOfDay(time.zone()).plusMinutes(1)
            return Duration.between(now, next)
        }

        fun scheduleMidnight(context: Context, time: TimeProvider) {
            val request = OneTimeWorkRequestBuilder<WidgetMidnightWorker>()
                .setInitialDelay(delayToNextMidnight(time).toMillis(), TimeUnit.MILLISECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(MIDNIGHT_WORK, ExistingWorkPolicy.REPLACE, request)
        }
    }
}

/** Redraws the widgets for the new day, then books tomorrow's run. */
class WidgetMidnightWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        WidgetUpdater.refreshAll(applicationContext)
        WidgetUpdater.scheduleMidnight(applicationContext, applicationContext.widgetDeps().time())
        return Result.success()
    }
}
