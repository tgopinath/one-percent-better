package com.onepercent.app

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.onepercent.app.data.local.AppDatabase
import com.onepercent.app.data.local.CompletionEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, sdk = [35])
class CompletionDaoTest {
    private val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java).allowMainThreadQueries().build()

    private fun c(id: String, habit: String = "h", date: String = "2026-12-08") =
        CompletionEntity(id, habit, "u", date, 0, "08:00", "UTC", 10, "", 0)

    @Test fun `insert ignore drops a duplicate`() = runBlocking {
        db.completions().insertIgnore(c(CompletionEntity.idFor("h", "2026-12-08")))
        val second = db.completions().insertIgnore(c(CompletionEntity.idFor("h", "2026-12-08")))
        assertEquals(-1L, second)
        assertEquals(1, db.completions().getAll().size)
    }

    @Test(expected = SQLiteConstraintException::class)
    fun `unique habit-date index rejects a second row even with another id`() = runBlocking<Unit> {
        db.completions().upsert(c("a"))
        db.completions().insertIgnore(c("b")).let { if (it == -1L) throw SQLiteConstraintException("ignored duplicate") }
    }
}
