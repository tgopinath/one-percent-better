package com.onepercent.domain.logic

import com.onepercent.domain.content.Course
import java.time.LocalDate

enum class LessonState { DONE, AVAILABLE, TOMORROW, LOCKED }

/**
 * One lesson a day: lesson 1 is always open, and each later lesson opens the day after the one
 * before it was finished. Finished lessons can be replayed any time.
 */
object CoachingProgress {
    /** Stored as `courseId|lessonIndex|yyyy-MM-dd`. */
    fun encode(courseId: String, index: Int, date: LocalDate) = "$courseId|$index|$date"

    /** Lesson index -> day it was finished, for [courseId]. Malformed rows are ignored. */
    fun decode(rows: Collection<String>, courseId: String): Map<Int, LocalDate> = rows.mapNotNull { r ->
        val p = r.split("|")
        if (p.size != 3 || p[0] != courseId) null
        else runCatching { p[1].toInt() to LocalDate.parse(p[2]) }.getOrNull()
    }.groupBy({ it.first }, { it.second }).mapValues { (_, d) -> d.min() }

    fun state(course: Course, index: Int, done: Map<Int, LocalDate>, today: LocalDate): LessonState {
        if (index !in course.lessons.indices) return LessonState.LOCKED
        if (index in done) return LessonState.DONE
        if (index == 0) return LessonState.AVAILABLE
        val prev = done[index - 1] ?: return LessonState.LOCKED
        return if (prev.isBefore(today)) LessonState.AVAILABLE else LessonState.TOMORROW
    }

    /** The lesson to show next: the first one not done (null once the course is complete). */
    fun current(course: Course, done: Map<Int, LocalDate>): Int? = course.lessons.indices.firstOrNull { it !in done }

    fun completed(course: Course, done: Map<Int, LocalDate>): Int = course.lessons.indices.count { it in done }

    fun isComplete(course: Course, done: Map<Int, LocalDate>): Boolean = completed(course, done) == course.days
}
