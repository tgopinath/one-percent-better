package com.onepercent.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.onepercent.app.data.core.FirebaseStatus
import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.local.AppDatabase
import com.onepercent.app.data.local.UserEntity
import com.onepercent.app.data.notifications.ReminderScheduler
import com.onepercent.app.data.prefs.SettingsStore
import com.onepercent.app.data.repo.GrowthEngine
import com.onepercent.app.data.repo.GrowthRepository
import com.onepercent.app.data.repo.HabitRepository
import com.onepercent.app.data.repo.JournalRepository
import com.onepercent.app.data.media.JournalMediaRepository
import com.onepercent.app.data.timer.TimerRepository
import com.onepercent.app.data.repo.ShieldRepository
import com.onepercent.app.data.sync.SyncScheduler
import kotlinx.coroutines.runBlocking
import java.time.Instant
import java.time.ZoneId

/** A clock the tests can move and re-zone. */
class FakeTime(var instant: Instant = Instant.parse("2026-12-08T09:00:00Z"), var zoneId: ZoneId = ZoneId.of("Asia/Kolkata")) : TimeProvider {
    override fun now(): Instant = instant
    override fun zone(): ZoneId = zoneId
}

/** Real Room (in memory), real DataStore, test WorkManager; Firebase off. */
class TestGraph {
    val context: Context = ApplicationProvider.getApplicationContext()
    val time = FakeTime()
    val db: AppDatabase = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    val settings = SettingsStore(context)
    val firebase = FirebaseStatus(context)

    init {
        WorkManagerTestInitHelper.initializeTestWorkManager(context, Configuration.Builder().setExecutor(SynchronousExecutor()).build())
        runBlocking {
            settings.clearAll()
            db.users().upsert(UserEntity("u1", "Test", "t@example.com", null, 0, "Asia/Kolkata", isLocalOnly = true, updatedAt = 0))
        }
    }

    val sync = SyncScheduler(context, firebase)
    val growth = GrowthEngine(db, settings, time)
    val reminders = ReminderScheduler(context, db, settings, time)
    val habits = HabitRepository(db, time, growth, reminders, sync)
    val shields = ShieldRepository(db, time, growth, sync)
    val snapshots = GrowthRepository(db, settings, time)
    val media = JournalMediaRepository(context, db, time)
    val journal = JournalRepository(db, time, growth, sync, media)
    val timers = TimerRepository(context, db, settings, habits, time)
}
