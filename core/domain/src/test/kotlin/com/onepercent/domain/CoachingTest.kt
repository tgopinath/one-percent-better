package com.onepercent.domain

import com.onepercent.domain.content.Coaching
import com.onepercent.domain.logic.CoachingProgress
import com.onepercent.domain.logic.LessonState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CoachingTest {
    private val c = Coaching.startSmall
    private val d1 = LocalDate.of(2026, 12, 1)

    @Test fun `start small is a 7-day course and every lesson has a step`() {
        assertEquals(7, c.days)
        Coaching.courses.forEach { course ->
            assertEquals(course, Coaching.byId(course.id))
            course.lessons.forEach { l -> assertTrue(l.paragraphs.isNotEmpty()); assertTrue(l.step.isNotBlank()) }
        }
        assertEquals(Coaching.courses.size, Coaching.courses.map { it.id }.toSet().size)
        val script = Coaching.script(c.lessons[0])
        assertEquals("Shrink it", script.first())
        assertTrue(script.last().startsWith("Today's step."))
    }

    @Test fun `one lesson a day`() {
        val none = emptyMap<Int, LocalDate>()
        assertEquals(LessonState.AVAILABLE, CoachingProgress.state(c, 0, none, d1))
        assertEquals(LessonState.LOCKED, CoachingProgress.state(c, 1, none, d1))
        val one = mapOf(0 to d1)
        assertEquals(LessonState.DONE, CoachingProgress.state(c, 0, one, d1))
        assertEquals(LessonState.TOMORROW, CoachingProgress.state(c, 1, one, d1))
        assertEquals(LessonState.AVAILABLE, CoachingProgress.state(c, 1, one, d1.plusDays(1)))
        assertEquals(LessonState.LOCKED, CoachingProgress.state(c, 2, one, d1.plusDays(5)))
        assertEquals(LessonState.LOCKED, CoachingProgress.state(c, 99, one, d1))
        assertEquals(1, CoachingProgress.current(c, one))
    }

    @Test fun `progress round-trips through storage and keeps the first finish date`() {
        val rows = setOf(
            CoachingProgress.encode(c.id, 0, d1),
            CoachingProgress.encode(c.id, 0, d1.plusDays(3)),
            CoachingProgress.encode(c.id, 1, d1.plusDays(1)),
            CoachingProgress.encode("other", 2, d1),
            "broken|row", "start-small|x|2026-12-01",
        )
        val done = CoachingProgress.decode(rows, c.id)
        assertEquals(mapOf(0 to d1, 1 to d1.plusDays(1)), done)
        assertEquals(2, CoachingProgress.completed(c, done))
        assertFalse(CoachingProgress.isComplete(c, done))
        val all = c.lessons.indices.associateWith { d1.plusDays(it.toLong()) }
        assertTrue(CoachingProgress.isComplete(c, all))
        assertNull(CoachingProgress.current(c, all))
    }
}
