package com.onepercent.app.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/*
 * Room schema migrations. Every released schema lives in app/schemas/; MigrationTest checks each
 * step against those files. Never edit a migration that has shipped: add a new one.
 */

/** v1 -> v2: streak shields (festival, exam and custom date ranges that protect streaks). */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `streak_shields` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `reason` TEXT NOT NULL, " +
                "`festival` TEXT, `startDate` TEXT NOT NULL, `endDate` TEXT NOT NULL, `createdOn` TEXT NOT NULL, " +
                "`themedChallenges` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                "`deleted` INTEGER NOT NULL, `dirty` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_streak_shields_startDate` ON `streak_shields` (`startDate`)")
    }
}

/** v2 -> v3: per-habit timer length, and on-device journal photos / voice notes. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `habits` ADD COLUMN `timerMinutes` INTEGER")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `journal_media` (`id` TEXT NOT NULL, `date` TEXT NOT NULL, `kind` TEXT NOT NULL, " +
                "`fileName` TEXT NOT NULL, `durationMs` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_media_date` ON `journal_media` (`date`)")
    }
}

val ALL_MIGRATIONS = arrayOf(MIGRATION_1_2, MIGRATION_2_3)
