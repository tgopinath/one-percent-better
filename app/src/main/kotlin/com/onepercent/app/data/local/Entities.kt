package com.onepercent.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * Every syncable row carries updatedAt (epoch ms), deleted (soft delete) and dirty (needs push).
 * Dates are ISO yyyy-MM-dd strings in the user's local calendar.
 */

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val uid: String,
    val name: String,
    val email: String,
    val photoPath: String?,
    val createdAt: Long,
    val timezone: String,
    val isLocalOnly: Boolean,
    val updatedAt: Long,
    val dirty: Boolean = true,
)

@Entity(tableName = "habits", indices = [Index("userId"), Index("status")])
data class HabitEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val description: String,
    val category: String,
    val icon: String,
    val color: Long,
    val frequencyType: String,
    val frequencyValue: String,
    val startDate: String,
    val reminderTime: String?,
    val weeklyTarget: Int?,
    val difficulty: String,
    val status: String,
    val notes: String,
    val pausedRanges: String,
    val archivedOn: String?,
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val deleted: Boolean = false,
    val dirty: Boolean = true,
    /** Default countdown length in minutes (schema v3); null = no timer set. */
    val timerMinutes: Int? = null,
)

/** One row per habit per day. The primary key makes duplicate completions impossible. */
@Entity(tableName = "habit_completions", indices = [Index(value = ["habitId", "date"], unique = true), Index("date")])
data class CompletionEntity(
    @PrimaryKey val id: String,
    val habitId: String,
    val userId: String,
    val date: String,
    val completedAt: Long,
    val localTime: String,
    val zoneId: String,
    val xpEarned: Int,
    val notes: String,
    val updatedAt: Long,
    val deleted: Boolean = false,
    val dirty: Boolean = true,
) {
    companion object {
        fun idFor(habitId: String, date: String) = "${habitId}_$date"
    }
}

/** XP ledger. Key is unique per award (e.g. habit:{id}:{date}). */
@Entity(tableName = "xp_events", indices = [Index("date")])
data class XpEventEntity(
    @PrimaryKey val key: String,
    val type: String,
    val amount: Int,
    val date: String,
    val createdAt: Long,
    val deleted: Boolean = false,
)

@Entity(tableName = "user_challenges", indices = [Index("date")])
data class UserChallengeEntity(
    @PrimaryKey val id: String,
    val challengeId: String,
    val date: String,
    val status: String,
    val at: Long,
    val updatedAt: Long,
    val dirty: Boolean = true,
) {
    companion object {
        fun idFor(date: String, challengeId: String) = "${date}_$challengeId"
    }
}

@Entity(tableName = "custom_challenges")
data class CustomChallengeEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val category: String,
    val minutes: Int,
    val difficulty: String,
    val instructions: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deleted: Boolean = false,
    val dirty: Boolean = true,
)

@Entity(tableName = "journal_entries", indices = [Index(value = ["date"], unique = true)])
data class JournalEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val date: String,
    val mood: String?,
    val accomplished: String,
    val learned: String,
    val improve: String,
    val gratitude: String,
    val notes: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deleted: Boolean = false,
    val dirty: Boolean = true,
)

@Entity(tableName = "user_achievements")
data class AchievementUnlockEntity(
    @PrimaryKey val achievementId: String,
    val unlockedAt: Long,
    val seen: Boolean = false,
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val articleId: String,
    val createdAt: Long,
)

@Entity(tableName = "notifications", indices = [Index("createdAt")])
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val message: String,
    val type: String,
    val createdAt: Long,
    val read: Boolean = false,
    /** Optional in-app destination, e.g. "achievements", "journal", "habit:{id}". */
    val target: String? = null,
)

/**
 * A streak shield (added in schema v2). Dates are local yyyy-MM-dd. Shields aren't deleted once
 * they've started (only ended early), so `deleted` is only ever set on future shields.
 */
@Entity(tableName = "streak_shields", indices = [Index("startDate")])
data class StreakShieldEntity(
    @PrimaryKey val id: String,
    val name: String,
    val reason: String,
    val festival: String?,
    val startDate: String,
    val endDate: String,
    val createdOn: String,
    val themedChallenges: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val deleted: Boolean = false,
    val dirty: Boolean = true,
)

/**
 * A photo or voice note on the journal entry for [date] (schema v3). Local only: the file sits in
 * app-private storage (filesDir/journal_media), the row is never synced, and the folder isn't in
 * the backup rules, so journal media never leaves the device.
 */
@Entity(tableName = "journal_media", indices = [Index("date")])
data class JournalMediaEntity(
    @PrimaryKey val id: String,
    val date: String,
    /** PHOTO or VOICE. */
    val kind: String,
    /** File name inside filesDir/journal_media. */
    val fileName: String,
    val durationMs: Long,
    val createdAt: Long,
)
