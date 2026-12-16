package com.onepercent.domain.model

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

enum class HabitCategory(val label: String) {
    HEALTH("Health"),
    FITNESS("Fitness"),
    LEARNING("Learning"),
    PRODUCTIVITY("Productivity"),
    MINDFULNESS("Mindfulness"),
    FINANCE("Finance"),
    RELATIONSHIPS("Relationships"),
    LIFESTYLE("Lifestyle"),
    PERSONAL_DEVELOPMENT("Personal development"),
}

enum class Difficulty(val label: String, val xp: Int) {
    EASY("Easy", 10),
    MEDIUM("Medium", 15),
    HARD("Hard", 20),
}

enum class HabitStatus { ACTIVE, PAUSED, ARCHIVED }

/** How often a habit is due. */
sealed interface Frequency {
    /** Every day. */
    data object Daily : Frequency

    /** Only on the given weekdays. */
    data class Weekdays(val days: Set<DayOfWeek>) : Frequency

    /** A custom weekly schedule: any [times] days of each Monday–Sunday week. */
    data class TimesPerWeek(val times: Int) : Frequency

    /** Only on hand-picked dates. */
    data class SelectedDates(val dates: Set<LocalDate>) : Frequency

    val isFlexible: Boolean get() = this is TimesPerWeek
}

/** An inclusive date range; [end] null means "still ongoing". */
data class DateRange(val start: LocalDate, val end: LocalDate?) {
    operator fun contains(date: LocalDate): Boolean =
        !date.isBefore(start) && (end == null || !date.isAfter(end))
}

data class Habit(
    val id: String,
    val title: String,
    val description: String = "",
    val category: HabitCategory,
    val icon: String,
    val color: Long,
    val frequency: Frequency,
    val startDate: LocalDate,
    val reminderTime: LocalTime? = null,
    /** Completions wanted per week; null means "every scheduled day". */
    val weeklyTarget: Int? = null,
    val difficulty: Difficulty = Difficulty.EASY,
    val status: HabitStatus = HabitStatus.ACTIVE,
    val notes: String = "",
    /** Days the habit was paused, so paused days never count as missed. */
    val pausedRanges: List<DateRange> = emptyList(),
    /** First day the habit no longer counts (archive date). */
    val archivedOn: LocalDate? = null,
    val createdAt: Instant,
    /** Minutes for the built-in countdown timer ("Read 20 min"); null means no default (stopwatch). */
    val timerMinutes: Int? = null,
)

data class Completion(
    val habitId: String,
    val date: LocalDate,
    val completedAt: Instant,
    /** Local time of day the habit was completed (for Early Bird and time insights). */
    val localTime: LocalTime,
    val xpEarned: Int,
    val notes: String = "",
)
