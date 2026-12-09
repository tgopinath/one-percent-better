package com.onepercent.domain

import com.onepercent.domain.model.Completion
import com.onepercent.domain.model.Difficulty
import com.onepercent.domain.model.Frequency
import com.onepercent.domain.model.Habit
import com.onepercent.domain.model.HabitCategory
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

val MON: LocalDate = LocalDate.of(2026, 12, 7) // a Monday

fun habit(
    id: String = "h1",
    frequency: Frequency = Frequency.Daily,
    start: LocalDate = MON.minusDays(30),
    category: HabitCategory = HabitCategory.HEALTH,
    difficulty: Difficulty = Difficulty.EASY,
) = Habit(id, "Habit $id", category = category, icon = "water", color = 0, frequency = frequency, startDate = start, difficulty = difficulty, createdAt = Instant.EPOCH)

fun done(id: String, vararg dates: LocalDate, time: LocalTime = LocalTime.NOON) =
    dates.map { Completion(id, it, Instant.EPOCH, time, 10) }
