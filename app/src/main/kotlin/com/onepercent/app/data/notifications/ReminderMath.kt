package com.onepercent.app.data.notifications

import com.onepercent.domain.logic.Schedule
import com.onepercent.domain.model.Habit
import com.onepercent.domain.model.HabitStatus
import java.time.LocalTime
import java.time.ZonedDateTime

/** Pure time maths for reminders (unit-tested). Everything is in the device's current zone. */
object ReminderMath {
    /** Next moment at [time] after [now], on a day the habit can be done. Null if never. */
    fun nextHabitTrigger(habit: Habit, now: ZonedDateTime): ZonedDateTime? {
        val time = habit.reminderTime ?: return null
        if (habit.status != HabitStatus.ACTIVE) return null
        for (i in 0L..400L) {
            val date = now.toLocalDate().plusDays(i)
            val canDo = if (habit.frequency.isFlexible) Schedule.isActiveOn(habit, date) else Schedule.isDueOn(habit, date)
            if (!canDo) continue
            val at = date.atTime(time).atZone(now.zone)
            if (at.isAfter(now)) return at
        }
        return null
    }

    /** Next daily occurrence of [time] strictly after [now]. */
    fun nextDaily(time: LocalTime, now: ZonedDateTime): ZonedDateTime {
        val today = now.toLocalDate().atTime(time).atZone(now.zone)
        return if (today.isAfter(now)) today else today.plusDays(1)
    }
}
