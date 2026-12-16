package com.onepercent.app.data.local

import com.onepercent.domain.model.Completion
import com.onepercent.domain.model.DateRange
import com.onepercent.domain.model.Difficulty
import com.onepercent.domain.model.Festival
import com.onepercent.domain.model.ShieldReason
import com.onepercent.domain.model.StreakShield
import com.onepercent.domain.model.Frequency
import com.onepercent.domain.model.Habit
import com.onepercent.domain.model.HabitCategory
import com.onepercent.domain.model.HabitStatus
import com.onepercent.domain.model.JournalAttachment
import com.onepercent.domain.model.JournalEntry
import com.onepercent.domain.model.MediaKind
import com.onepercent.domain.model.Mood
import com.onepercent.domain.model.XpEvent
import com.onepercent.domain.model.XpType
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

fun Frequency.encode(): Pair<String, String> = when (this) {
    Frequency.Daily -> "DAILY" to ""
    is Frequency.Weekdays -> "WEEKDAYS" to days.sorted().joinToString(",") { it.value.toString() }
    is Frequency.TimesPerWeek -> "TIMES_PER_WEEK" to times.toString()
    is Frequency.SelectedDates -> "DATES" to dates.sorted().joinToString(",")
}

fun decodeFrequency(type: String, value: String): Frequency = when (type) {
    "WEEKDAYS" -> Frequency.Weekdays(value.split(",").filter { it.isNotBlank() }.map { DayOfWeek.of(it.toInt()) }.toSet())
    "TIMES_PER_WEEK" -> Frequency.TimesPerWeek(value.toIntOrNull()?.coerceIn(1, 7) ?: 3)
    "DATES" -> Frequency.SelectedDates(value.split(",").filter { it.isNotBlank() }.map(LocalDate::parse).toSet())
    else -> Frequency.Daily
}

fun encodeRanges(ranges: List<DateRange>): String = ranges.joinToString(";") { "${it.start}..${it.end ?: ""}" }

fun decodeRanges(s: String): List<DateRange> = s.split(";").filter { it.contains("..") }.map {
    val (a, b) = it.split("..")
    DateRange(LocalDate.parse(a), b.takeIf { x -> x.isNotBlank() }?.let(LocalDate::parse))
}

fun HabitEntity.toDomain() = Habit(
    id = id,
    title = title,
    description = description,
    category = runCatching { HabitCategory.valueOf(category) }.getOrDefault(HabitCategory.LIFESTYLE),
    icon = icon,
    color = color,
    frequency = decodeFrequency(frequencyType, frequencyValue),
    startDate = LocalDate.parse(startDate),
    reminderTime = reminderTime?.let(LocalTime::parse),
    weeklyTarget = weeklyTarget,
    difficulty = runCatching { Difficulty.valueOf(difficulty) }.getOrDefault(Difficulty.EASY),
    status = runCatching { HabitStatus.valueOf(status) }.getOrDefault(HabitStatus.ACTIVE),
    notes = notes,
    pausedRanges = decodeRanges(pausedRanges),
    archivedOn = archivedOn?.let(LocalDate::parse),
    createdAt = Instant.ofEpochMilli(createdAt),
    timerMinutes = timerMinutes?.takeIf { it > 0 },
)

fun Habit.toEntity(userId: String, sortOrder: Int, updatedAt: Long, dirty: Boolean = true): HabitEntity {
    val (t, v) = frequency.encode()
    return HabitEntity(
        id = id, userId = userId, title = title, description = description, category = category.name, icon = icon,
        color = color, frequencyType = t, frequencyValue = v, startDate = startDate.toString(),
        reminderTime = reminderTime?.toString(), weeklyTarget = weeklyTarget, difficulty = difficulty.name,
        status = status.name, notes = notes, pausedRanges = encodeRanges(pausedRanges), archivedOn = archivedOn?.toString(),
        sortOrder = sortOrder, createdAt = createdAt.toEpochMilli(), updatedAt = updatedAt, dirty = dirty,
        timerMinutes = timerMinutes,
    )
}

fun CompletionEntity.toDomain() = Completion(
    habitId = habitId,
    date = LocalDate.parse(date),
    completedAt = Instant.ofEpochMilli(completedAt),
    localTime = runCatching { LocalTime.parse(localTime) }.getOrDefault(LocalTime.NOON),
    xpEarned = xpEarned,
    notes = notes,
)

fun XpEventEntity.toDomain() = XpEvent(key, runCatching { XpType.valueOf(type) }.getOrDefault(XpType.HABIT), amount, LocalDate.parse(date))

fun JournalEntity.toDomain() = JournalEntry(
    id = id,
    date = LocalDate.parse(date),
    mood = mood?.let { runCatching { Mood.valueOf(it) }.getOrNull() },
    accomplished = accomplished, learned = learned, improve = improve, gratitude = gratitude, notes = notes,
    createdAt = Instant.ofEpochMilli(createdAt), updatedAt = Instant.ofEpochMilli(updatedAt),
)

fun StreakShieldEntity.toDomain() = StreakShield(
    id = id,
    name = name,
    reason = runCatching { ShieldReason.valueOf(reason) }.getOrDefault(ShieldReason.OTHER),
    start = LocalDate.parse(startDate),
    end = LocalDate.parse(endDate),
    createdOn = LocalDate.parse(createdOn),
    festival = Festival.parse(festival),
    themedChallenges = themedChallenges,
)

fun StreakShield.toEntity(createdAt: Long, updatedAt: Long, deleted: Boolean = false, dirty: Boolean = true) = StreakShieldEntity(
    id = id, name = name, reason = reason.name, festival = festival?.name, startDate = start.toString(), endDate = end.toString(),
    createdOn = createdOn.toString(), themedChallenges = themedChallenges, createdAt = createdAt, updatedAt = updatedAt,
    deleted = deleted, dirty = dirty,
)

fun JournalMediaEntity.toDomain() = JournalAttachment(
    id = id,
    date = LocalDate.parse(date),
    kind = runCatching { MediaKind.valueOf(kind) }.getOrDefault(MediaKind.PHOTO),
    fileName = fileName,
    durationMs = durationMs,
    createdAt = Instant.ofEpochMilli(createdAt),
)
