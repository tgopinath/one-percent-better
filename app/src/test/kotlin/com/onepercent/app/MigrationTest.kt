package com.onepercent.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.onepercent.app.data.local.ALL_MIGRATIONS
import com.onepercent.app.data.local.AppDatabase
import com.onepercent.app.data.local.JournalMediaEntity
import com.onepercent.app.data.local.StreakShieldEntity
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Upgrades a real v1 database, built from the exported schema in app/schemas/.../1.json exactly as
 * shipped, to the current version. Room validates every table, column and index against the
 * entities when it opens the migrated file (and fails on any mismatch), and the data must survive.
 *
 * (Robolectric can't read test-only assets, so this replaces MigrationTestHelper, which needs the
 * schema JSON as an Android asset.)
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, sdk = [35])
class MigrationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val schemaDir = File("schemas/com.onepercent.app.data.local.AppDatabase").let { if (it.exists()) it else File("app/${it.path}") }

    private fun schema(version: Int): JsonObject = Json.parseToJsonElement(File(schemaDir, "$version.json").readText()).jsonObject["database"]!!.jsonObject

    /** Creates the database a v[version] user has on their phone, from the exported schema. */
    private fun createFromSchema(name: String, version: Int): SQLiteDatabase {
        val file = context.getDatabasePath(name).apply { parentFile?.mkdirs(); delete() }
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        val s = schema(version)
        for (e in s["entities"]!!.jsonArray) {
            val table = e.jsonObject["tableName"]!!.jsonPrimitive.content
            db.execSQL(e.jsonObject["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table))
            e.jsonObject["indices"]?.jsonArray?.forEach { i -> db.execSQL(i.jsonObject["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table)) }
        }
        s["setupQueries"]!!.jsonArray.forEach { db.execSQL(it.jsonPrimitive.content) }
        db.version = version
        return db
    }

    @Test fun `exported schemas exist for every version up to the current one`() {
        val current = schema(3)["version"]!!.jsonPrimitive.content.toInt()
        assertEquals(3, current)
        assertTrue(File(schemaDir, "2.json").exists())
        assertTrue(File(schemaDir, "1.json").exists())
        assertEquals(current, ALL_MIGRATIONS.maxOf { it.endVersion })
        // Migrations form an unbroken chain from 1.
        ALL_MIGRATIONS.sortedBy { it.startVersion }.forEachIndexed { i, m -> assertEquals(i + 1, m.startVersion); assertEquals(i + 2, m.endVersion) }
    }

    @Test fun `v1 to v2 adds streak shields and keeps habits, completions, XP and journal`() = runBlocking {
        val name = "migration-1-2.db"
        createFromSchema(name, 1).use { db ->
            db.execSQL(
                "INSERT INTO habits (id, userId, title, description, category, icon, color, frequencyType, frequencyValue, startDate, reminderTime, " +
                    "weeklyTarget, difficulty, status, notes, pausedRanges, archivedOn, sortOrder, createdAt, updatedAt, deleted, dirty) VALUES " +
                    "('h1', 'u1', 'Read', '', 'LEARNING', 'book', 4285295615, 'DAILY', '', '2026-11-01', NULL, NULL, 'EASY', 'ACTIVE', '', " +
                    "'2026-11-10..2026-11-12', NULL, 1, 0, 0, 0, 0)",
            )
            db.execSQL(
                "INSERT INTO habit_completions (id, habitId, userId, date, completedAt, localTime, zoneId, xpEarned, notes, updatedAt, deleted, dirty) VALUES " +
                    "('h1_2026-12-01', 'h1', 'u1', '2026-12-01', 0, '08:00', 'Asia/Kolkata', 10, 'good', 0, 0, 0)",
            )
            db.execSQL("INSERT INTO xp_events (`key`, type, amount, date, createdAt, deleted) VALUES ('habit:h1:2026-12-01', 'HABIT', 10, '2026-12-01', 0, 0)")
            db.execSQL(
                "INSERT INTO journal_entries (id, userId, date, mood, accomplished, learned, improve, gratitude, notes, createdAt, updatedAt, deleted, dirty) " +
                    "VALUES ('j1', 'u1', '2026-12-01', 'GOOD', 'a', 'b', 'c', 'd', 'private', 0, 0, 0, 0)",
            )
        }

        val room = Room.databaseBuilder(context, AppDatabase::class.java, name).addMigrations(*ALL_MIGRATIONS).allowMainThreadQueries().build()
        try {
            val h = room.habits().getAll().single()
            assertEquals("Read", h.title)
            assertEquals("2026-11-10..2026-11-12", h.pausedRanges)
            assertEquals("good", room.completions().getAll().single().notes)
            assertEquals(10, room.xp().getAll().single().amount)
            assertEquals("private", room.journal().getAll().single().notes)
            assertEquals(0, room.shields().getAll().size)
            room.shields().upsert(StreakShieldEntity("s1", "Pongal", "FESTIVAL", "PONGAL", "2027-01-14", "2027-01-17", "2027-01-10", true, 1, 1))
            val s = room.shields().getAll().single()
            assertEquals("PONGAL", s.festival)
            assertFalse(s.deleted)
            assertEquals(3, room.openHelper.readableDatabase.version)
        } finally {
            room.close()
        }
    }

    @Test fun `the migration creates exactly the table and index in the exported v2 schema`() {
        val name = "migration-shape.db"
        createFromSchema(name, 1).close()
        // Open the v1 file at v2 with a bare helper that only runs our migrations.
        val helper = androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory().create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context).name(name).callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(2) {
                override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) = Unit
                override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                    ALL_MIGRATIONS.filter { m -> m.startVersion >= oldVersion && m.endVersion <= newVersion }.forEach { m -> m.migrate(db) }
                }
            }).build(),
        )
        val sdb = helper.writableDatabase
        val expected = schema(2)["entities"]!!.jsonArray.first { e -> e.jsonObject["tableName"]!!.jsonPrimitive.content == "streak_shields" }.jsonObject
        val actualSql = sdb.query("SELECT sql FROM sqlite_master WHERE type = 'table' AND name = 'streak_shields'").use { c -> c.moveToFirst(); c.getString(0) }
        assertEquals(expected["createSql"]!!.jsonPrimitive.content.replace("CREATE TABLE IF NOT EXISTS `\${TABLE_NAME}`", "CREATE TABLE `streak_shields`"), actualSql)
        val index = sdb.query("SELECT name FROM sqlite_master WHERE type = 'index' AND tbl_name = 'streak_shields'").use { c -> generateSequence { if (c.moveToNext()) c.getString(0) else null }.toList() }
        assertEquals(listOf("index_streak_shields_startDate"), index.filter { !it.startsWith("sqlite_autoindex") })
        helper.close()
    }

    @Test fun `v2 to v3 adds the habit timer column and the journal media table, keeping data`() = runBlocking {
        val name = "migration-2-3.db"
        createFromSchema(name, 2).use { db ->
            db.execSQL(
                "INSERT INTO habits (id, userId, title, description, category, icon, color, frequencyType, frequencyValue, startDate, reminderTime, " +
                    "weeklyTarget, difficulty, status, notes, pausedRanges, archivedOn, sortOrder, createdAt, updatedAt, deleted, dirty) VALUES " +
                    "('h1', 'u1', 'Read 20 min', '', 'LEARNING', 'book', 4285295615, 'DAILY', '', '2026-11-01', NULL, NULL, 'EASY', 'ACTIVE', '', '', NULL, 1, 0, 0, 0, 0)",
            )
            db.execSQL("INSERT INTO streak_shields (id, name, reason, festival, startDate, endDate, createdOn, themedChallenges, createdAt, updatedAt, deleted, dirty) " +
                "VALUES ('s1', 'Pongal', 'FESTIVAL', 'PONGAL', '2027-01-14', '2027-01-17', '2027-01-10', 1, 1, 1, 0, 0)")
            db.execSQL(
                "INSERT INTO journal_entries (id, userId, date, mood, accomplished, learned, improve, gratitude, notes, createdAt, updatedAt, deleted, dirty) " +
                    "VALUES ('j1', 'u1', '2026-12-01', 'GOOD', 'a', 'b', 'c', 'd', 'private', 0, 0, 0, 0)",
            )
        }
        val room = Room.databaseBuilder(context, AppDatabase::class.java, name).addMigrations(*ALL_MIGRATIONS).allowMainThreadQueries().build()
        try {
            val h = room.habits().getAll().single()
            assertEquals("Read 20 min", h.title)
            assertEquals(null, h.timerMinutes)
            room.habits().upsert(h.copy(timerMinutes = 20))
            assertEquals(20, room.habits().getAll().single().timerMinutes)
            assertEquals("PONGAL", room.shields().getAll().single().festival)
            assertEquals("private", room.journal().getAll().single().notes)
            assertTrue(room.journalMedia().getAll().isEmpty())
            room.journalMedia().upsert(JournalMediaEntity("m1", "2026-12-01", "PHOTO", "photo-1.jpg", 0, 5))
            assertEquals("photo-1.jpg", room.journalMedia().forDate("2026-12-01").single().fileName)
            assertEquals(3, room.openHelper.readableDatabase.version)
        } finally {
            room.close()
        }
    }

    @Test fun `v2 to v3 creates exactly the journal_media table and index from the exported v3 schema`() {
        val name = "migration-shape-3.db"
        createFromSchema(name, 2).close()
        val helper = androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory().create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context).name(name).callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(3) {
                override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) = Unit
                override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                    ALL_MIGRATIONS.filter { m -> m.startVersion >= oldVersion && m.endVersion <= newVersion }.forEach { m -> m.migrate(db) }
                }
            }).build(),
        )
        val sdb = helper.writableDatabase
        val expected = schema(3)["entities"]!!.jsonArray.first { e -> e.jsonObject["tableName"]!!.jsonPrimitive.content == "journal_media" }.jsonObject
        val actualSql = sdb.query("SELECT sql FROM sqlite_master WHERE type = 'table' AND name = 'journal_media'").use { c -> c.moveToFirst(); c.getString(0) }
        assertEquals(expected["createSql"]!!.jsonPrimitive.content.replace("CREATE TABLE IF NOT EXISTS `\${TABLE_NAME}`", "CREATE TABLE `journal_media`"), actualSql)
        val cols = sdb.query("PRAGMA table_info(habits)").use { c -> generateSequence { if (c.moveToNext()) c.getString(1) else null }.toList() }
        assertEquals("timerMinutes", cols.last())
        val index = sdb.query("SELECT name FROM sqlite_master WHERE type = 'index' AND tbl_name = 'journal_media'").use { c -> generateSequence { if (c.moveToNext()) c.getString(0) else null }.toList() }
        assertEquals(listOf("index_journal_media_date"), index.filter { !it.startsWith("sqlite_autoindex") })
        helper.close()
    }
}
