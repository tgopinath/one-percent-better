package com.onepercent.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users LIMIT 1") fun observe(): Flow<UserEntity?>
    @Query("SELECT * FROM users LIMIT 1") suspend fun get(): UserEntity?
    @Upsert suspend fun upsert(user: UserEntity)
    @Query("DELETE FROM users") suspend fun clear()
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE deleted = 0 ORDER BY sortOrder, createdAt") fun observeAll(): Flow<List<HabitEntity>>
    @Query("SELECT * FROM habits WHERE deleted = 0") suspend fun getAll(): List<HabitEntity>
    @Query("SELECT * FROM habits WHERE id = :id") fun observe(id: String): Flow<HabitEntity?>
    @Query("SELECT * FROM habits WHERE id = :id") suspend fun get(id: String): HabitEntity?
    @Upsert suspend fun upsert(habit: HabitEntity)
    @Query("SELECT * FROM habits WHERE dirty = 1") suspend fun dirty(): List<HabitEntity>
    @Query("UPDATE habits SET dirty = 0 WHERE id = :id AND updatedAt = :updatedAt") suspend fun markClean(id: String, updatedAt: Long)
    @Query("UPDATE habits SET userId = :uid, dirty = 1") suspend fun claim(uid: String)
    @Query("SELECT COALESCE(MAX(sortOrder), 0) FROM habits") suspend fun maxOrder(): Int
}

@Dao
interface CompletionDao {
    @Query("SELECT * FROM habit_completions WHERE deleted = 0") fun observeAll(): Flow<List<CompletionEntity>>
    @Query("SELECT * FROM habit_completions WHERE deleted = 0") suspend fun getAll(): List<CompletionEntity>
    @Query("SELECT * FROM habit_completions WHERE habitId = :habitId AND deleted = 0 ORDER BY date DESC") fun observeForHabit(habitId: String): Flow<List<CompletionEntity>>
    @Query("SELECT * FROM habit_completions WHERE id = :id") suspend fun get(id: String): CompletionEntity?

    /** Ignores a second insert for the same habit and day (idempotent completion). */
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertIgnore(c: CompletionEntity): Long
    @Upsert suspend fun upsert(c: CompletionEntity)
    @Query("SELECT * FROM habit_completions WHERE dirty = 1") suspend fun dirty(): List<CompletionEntity>
    @Query("UPDATE habit_completions SET dirty = 0 WHERE id = :id AND updatedAt = :updatedAt") suspend fun markClean(id: String, updatedAt: Long)
    @Query("UPDATE habit_completions SET userId = :uid, dirty = 1") suspend fun claim(uid: String)
}

@Dao
interface XpDao {
    @Query("SELECT * FROM xp_events WHERE deleted = 0") fun observeAll(): Flow<List<XpEventEntity>>
    @Query("SELECT * FROM xp_events WHERE deleted = 0") suspend fun getAll(): List<XpEventEntity>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertIgnore(e: XpEventEntity): Long
    @Upsert suspend fun upsert(e: XpEventEntity)
    @Query("UPDATE xp_events SET deleted = 1 WHERE `key` = :key") suspend fun remove(key: String)
    @Query("SELECT * FROM xp_events WHERE `key` = :key AND deleted = 0") suspend fun get(key: String): XpEventEntity?
    @Query("DELETE FROM xp_events WHERE type IN (:types)") suspend fun clearTypes(types: List<String>)
}

@Dao
interface ChallengeDao {
    @Query("SELECT * FROM user_challenges ORDER BY at DESC") fun observeAll(): Flow<List<UserChallengeEntity>>
    @Query("SELECT * FROM user_challenges") suspend fun getAll(): List<UserChallengeEntity>
    @Upsert suspend fun upsert(c: UserChallengeEntity)
    @Query("SELECT * FROM user_challenges WHERE dirty = 1") suspend fun dirty(): List<UserChallengeEntity>
    @Query("UPDATE user_challenges SET dirty = 0 WHERE id = :id AND updatedAt = :updatedAt") suspend fun markClean(id: String, updatedAt: Long)

    @Query("SELECT * FROM custom_challenges WHERE deleted = 0 ORDER BY createdAt DESC") fun observeCustom(): Flow<List<CustomChallengeEntity>>
    @Query("SELECT * FROM custom_challenges WHERE id = :id") suspend fun getCustom(id: String): CustomChallengeEntity?
    @Upsert suspend fun upsertCustom(c: CustomChallengeEntity)
}

@Dao
interface JournalDao {
    @Query("SELECT * FROM journal_entries WHERE deleted = 0 ORDER BY date DESC") fun observeAll(): Flow<List<JournalEntity>>
    @Query("SELECT * FROM journal_entries WHERE deleted = 0") suspend fun getAll(): List<JournalEntity>
    @Query("SELECT * FROM journal_entries WHERE id = :id") fun observe(id: String): Flow<JournalEntity?>
    @Query("SELECT * FROM journal_entries WHERE date = :date AND deleted = 0") suspend fun forDate(date: String): JournalEntity?
    @Query("SELECT * FROM journal_entries WHERE date = :date") suspend fun anyForDate(date: String): JournalEntity?
    @Query(
        "SELECT * FROM journal_entries WHERE deleted = 0 AND (accomplished LIKE '%' || :q || '%' OR learned LIKE '%' || :q || '%' " +
            "OR improve LIKE '%' || :q || '%' OR gratitude LIKE '%' || :q || '%' OR notes LIKE '%' || :q || '%') ORDER BY date DESC",
    )
    fun search(q: String): Flow<List<JournalEntity>>
    @Upsert suspend fun upsert(e: JournalEntity)
    @Query("SELECT * FROM journal_entries WHERE dirty = 1") suspend fun dirty(): List<JournalEntity>
    @Query("UPDATE journal_entries SET dirty = 0 WHERE id = :id AND updatedAt = :updatedAt") suspend fun markClean(id: String, updatedAt: Long)
    @Query("UPDATE journal_entries SET userId = :uid, dirty = 1") suspend fun claim(uid: String)
}

@Dao
interface AchievementDao {
    @Query("SELECT * FROM user_achievements") fun observeAll(): Flow<List<AchievementUnlockEntity>>
    @Query("SELECT * FROM user_achievements") suspend fun getAll(): List<AchievementUnlockEntity>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertIgnore(a: AchievementUnlockEntity): Long
    @Query("UPDATE user_achievements SET seen = 1") suspend fun markAllSeen()
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC") fun observeAll(): Flow<List<BookmarkEntity>>
    @Upsert suspend fun add(b: BookmarkEntity)
    @Query("DELETE FROM bookmarks WHERE articleId = :id") suspend fun remove(id: String)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications ORDER BY createdAt DESC LIMIT :limit OFFSET :offset") fun observePage(limit: Int, offset: Int): Flow<List<NotificationEntity>>
    @Query("SELECT COUNT(*) FROM notifications WHERE read = 0") fun observeUnread(): Flow<Int>
    @Insert suspend fun insert(n: NotificationEntity): Long
    @Query("UPDATE notifications SET read = 1") suspend fun markAllRead()
    @Query("UPDATE notifications SET read = 1 WHERE id = :id") suspend fun markRead(id: Long)
    @Query("DELETE FROM notifications") suspend fun clear()
    @Query("SELECT COUNT(*) FROM notifications WHERE createdAt >= :since AND type != 'achievement'") suspend fun countSince(since: Long): Int
}

@Dao
interface ShieldDao {
    @Query("SELECT * FROM streak_shields WHERE deleted = 0 ORDER BY startDate") fun observeAll(): Flow<List<StreakShieldEntity>>
    @Query("SELECT * FROM streak_shields WHERE deleted = 0 ORDER BY startDate") suspend fun getAll(): List<StreakShieldEntity>
    /** Including deleted ones, for sync. */
    @Query("SELECT * FROM streak_shields") suspend fun getAllWithDeleted(): List<StreakShieldEntity>
    @Query("SELECT * FROM streak_shields WHERE id = :id") suspend fun get(id: String): StreakShieldEntity?
    @Upsert suspend fun upsert(s: StreakShieldEntity)
    @Query("UPDATE streak_shields SET dirty = 0 WHERE dirty = 1") suspend fun markAllClean()
}

@Dao
interface JournalMediaDao {
    @Query("SELECT * FROM journal_media WHERE date = :date ORDER BY createdAt") fun observeForDate(date: String): Flow<List<JournalMediaEntity>>
    @Query("SELECT * FROM journal_media WHERE date = :date ORDER BY createdAt") suspend fun forDate(date: String): List<JournalMediaEntity>
    @Query("SELECT * FROM journal_media ORDER BY date DESC, createdAt") fun observeAll(): Flow<List<JournalMediaEntity>>
    @Query("SELECT * FROM journal_media") suspend fun getAll(): List<JournalMediaEntity>
    @Upsert suspend fun upsert(e: JournalMediaEntity)
    @Query("DELETE FROM journal_media WHERE id = :id") suspend fun delete(id: String)
    @Query("DELETE FROM journal_media WHERE date = :date") suspend fun deleteForDate(date: String)
}
