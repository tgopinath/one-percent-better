package com.onepercent.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class, HabitEntity::class, CompletionEntity::class, XpEventEntity::class,
        UserChallengeEntity::class, CustomChallengeEntity::class, JournalEntity::class,
        AchievementUnlockEntity::class, BookmarkEntity::class, NotificationEntity::class,
        StreakShieldEntity::class, JournalMediaEntity::class,
    ],
    // Bump the version with every schema change and add a Migration in Migrations.kt.
    version = 3,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun users(): UserDao
    abstract fun habits(): HabitDao
    abstract fun completions(): CompletionDao
    abstract fun xp(): XpDao
    abstract fun challenges(): ChallengeDao
    abstract fun journal(): JournalDao
    abstract fun achievements(): AchievementDao
    abstract fun bookmarks(): BookmarkDao
    abstract fun notifications(): NotificationDao
    abstract fun shields(): ShieldDao
    abstract fun journalMedia(): JournalMediaDao
}
