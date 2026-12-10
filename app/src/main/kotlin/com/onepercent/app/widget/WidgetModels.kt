package com.onepercent.app.widget

import com.onepercent.app.data.repo.GrowthSnapshot
import com.onepercent.app.ui.screens.home.habitRowsFor
import com.onepercent.domain.logic.Schedule
import com.onepercent.domain.logic.Streak
import com.onepercent.domain.logic.StreakCalculator
import com.onepercent.domain.model.HabitStatus
import java.time.LocalDate

/*
 * What the widgets show, built from the same GrowthSnapshot the app's screens use, so the numbers
 * always match the app. Pure functions: unit-tested without a launcher.
 */

data class WidgetHabit(
    val id: String,
    val title: String,
    val color: Long,
    val done: Boolean,
    val streak: Int,
    val weekly: Boolean,
)

data class TodayWidgetModel(
    val today: LocalDate,
    val habits: List<WidgetHabit>,
    val completed: Int,
    val total: Int,
    val overallStreak: Int,
    val levelNumber: Int,
    val levelTitle: String,
    val totalXp: Int,
    /** XP needed for the next level, or null at the top level. */
    val nextLevelXp: Int?,
    val levelProgress: Float,
    val xpToday: Int,
    val shieldName: String?,
    val hasAnyHabits: Boolean,
) {
    val allDone: Boolean get() = habits.isNotEmpty() && habits.all { it.done }
}

enum class SingleHabitState { DUE, DONE, NOT_DUE, PAUSED, ARCHIVED }

data class SingleHabitModel(
    val id: String,
    val title: String,
    val color: Long,
    val state: SingleHabitState,
    val streak: Int,
    val weekly: Boolean,
    val strength: Int,
    val shielded: Boolean,
) {
    val canToggle: Boolean get() = state == SingleHabitState.DUE || state == SingleHabitState.DONE || state == SingleHabitState.NOT_DUE
}

object WidgetModels {
    fun today(s: GrowthSnapshot): TodayWidgetModel {
        val rows = habitRowsFor(s, s.today)
        return TodayWidgetModel(
            today = s.today,
            habits = rows.map { WidgetHabit(it.habit.id, it.habit.title, it.habit.color, it.done, it.streak.current, it.streak.unit == Streak.Unit.WEEKS) },
            completed = rows.count { it.done },
            total = rows.size,
            overallStreak = s.streak.current,
            levelNumber = s.level.ordinal + 1,
            levelTitle = s.level.title,
            totalXp = s.totalXp,
            nextLevelXp = s.level.next?.minXp,
            levelProgress = s.levelProgress,
            xpToday = s.xpToday,
            shieldName = s.shields.shieldOn(s.today)?.name,
            hasAnyHabits = s.habits.any { it.status == HabitStatus.ACTIVE },
        )
    }

    fun habit(s: GrowthSnapshot, habitId: String): SingleHabitModel? {
        val h = s.habits.firstOrNull { it.id == habitId } ?: return null
        val dates = s.calc.doneDates(h.id)
        val done = s.calc.isDone(h.id, s.today)
        val weekStart = Schedule.weekStart(s.today)
        val before = dates.count { !it.isBefore(weekStart) && it.isBefore(s.today) }
        val state = when {
            h.status == HabitStatus.ARCHIVED -> SingleHabitState.ARCHIVED
            h.status == HabitStatus.PAUSED -> SingleHabitState.PAUSED
            done -> SingleHabitState.DONE
            Schedule.showsOn(h, s.today, before, false) -> SingleHabitState.DUE
            else -> SingleHabitState.NOT_DUE
        }
        val streak = StreakCalculator.forHabit(h, dates, s.today, s.shields)
        return SingleHabitModel(
            id = h.id, title = h.title, color = h.color, state = state, streak = streak.current,
            weekly = streak.unit == Streak.Unit.WEEKS,
            strength = com.onepercent.domain.logic.HabitStrength.percent(com.onepercent.domain.logic.HabitStrength.score(h, dates, s.today, s.shields)),
            shielded = s.shields.covers(s.today),
        )
    }
}
