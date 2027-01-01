package com.onepercent.app

import com.baniantree.lang.Lang
import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.onepercent.app.data.core.FirebaseStatus
import com.onepercent.app.data.notifications.NotificationHelper
import com.onepercent.app.data.notifications.ReminderScheduler
import com.onepercent.app.data.sync.SyncScheduler
import com.onepercent.app.widget.WidgetUpdater
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class OnePercentApp : Application(), Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var reminders: ReminderScheduler
    @Inject lateinit var sync: SyncScheduler
    @Inject lateinit var firebase: FirebaseStatus
    @Inject lateinit var widgets: WidgetUpdater

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        Lang.init(this)
        NotificationHelper.createChannels(this)
        if (firebase.isConfigured) {
            FirebaseCrashlytics.getInstance().isCrashlyticsCollectionEnabled = !BuildConfig.DEBUG
        }
        // Heavy work off the main thread for a fast start.
        // Widgets redraw on every data change and after midnight.
        widgets.start(scope)
        scope.launch {
            reminders.rescheduleAll()
            sync.schedulePeriodic()
            sync.requestSync()
        }
    }
}
