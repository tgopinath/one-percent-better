package com.onepercent.domain.logic

import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * One running (or paused) habit timer. Time is measured from wall-clock milliseconds, so the
 * timer stays correct while the app is in the background or the screen is off: elapsed time is
 * always `accumulated + (now − startedAt)`, never a ticking counter.
 *
 * [targetSeconds] null is a stopwatch (counts up; you finish it yourself). With a target it's a
 * countdown that completes the habit when it reaches zero. [date] is the day the session
 * started; the check-in goes to that day even if the timer runs past midnight.
 */
data class TimerSession(
    val habitId: String,
    val date: LocalDate,
    val targetSeconds: Int?,
    /** Wall-clock ms when the current run started; null while paused. */
    val startedAtMs: Long?,
    /** Time banked from earlier runs before a pause. */
    val accumulatedMs: Long = 0,
) {
    val isRunning: Boolean get() = startedAtMs != null
    val isCountdown: Boolean get() = targetSeconds != null

    fun elapsedMs(nowMs: Long): Long = accumulatedMs + (startedAtMs?.let { (nowMs - it).coerceAtLeast(0) } ?: 0)

    /** Milliseconds left on a countdown (never negative); null for a stopwatch. */
    fun remainingMs(nowMs: Long): Long? = targetSeconds?.let { (it * 1000L - elapsedMs(nowMs)).coerceAtLeast(0) }

    fun isFinished(nowMs: Long): Boolean = targetSeconds != null && elapsedMs(nowMs) >= targetSeconds * 1000L

    /** 0f..1f progress of a countdown; 0f for a stopwatch. */
    fun progress(nowMs: Long): Float = targetSeconds?.let { (elapsedMs(nowMs).toFloat() / (it * 1000f)).coerceIn(0f, 1f) } ?: 0f

    /** Wall-clock ms at which a running countdown reaches zero; null when paused or a stopwatch. */
    fun finishesAtMs(nowMs: Long): Long? = if (startedAtMs == null) null else remainingMs(nowMs)?.let { nowMs + it }

    fun pause(nowMs: Long): TimerSession = if (startedAtMs == null) this else copy(startedAtMs = null, accumulatedMs = elapsedMs(nowMs))

    fun resume(nowMs: Long): TimerSession = if (startedAtMs != null) this else copy(startedAtMs = nowMs)

    /** Serialised for local storage: `habitId|date|target|startedAt|accumulated`. */
    fun encode(): String = listOf(habitId, date.toString(), targetSeconds?.toString().orEmpty(), startedAtMs?.toString().orEmpty(), accumulatedMs.toString()).joinToString("|")

    companion object {
        fun start(habitId: String, date: LocalDate, minutes: Int?, nowMs: Long): TimerSession =
            TimerSession(habitId, date, minutes?.coerceIn(1, HabitTimer.MAX_MINUTES)?.times(60), nowMs)

        fun decode(s: String?): TimerSession? {
            val p = s?.split("|") ?: return null
            if (p.size != 5 || p[0].isBlank()) return null
            return runCatching {
                TimerSession(p[0], LocalDate.parse(p[1]), p[2].toIntOrNull(), p[3].toLongOrNull(), p[4].toLong())
            }.getOrNull()
        }
    }
}

object HabitTimer {
    const val MAX_MINUTES = 240
    val PRESETS = listOf(2, 5, 10, 15, 20, 30, 45, 60)

    private val minutesPattern = Regex("""(\d{1,3})\s*(?:-\s*)?(min|mins|minute|minutes|m)\b""", RegexOption.IGNORE_CASE)
    private val hoursPattern = Regex("""(\d{1,2}(?:[.,]5)?)\s*(?:-\s*)?(h|hr|hrs|hour|hours)\b""", RegexOption.IGNORE_CASE)

    /** Suggests a timer length from a habit name such as "Read 20 min" or "Walk 1 hour". */
    fun minutesInTitle(title: String): Int? {
        minutesPattern.find(title)?.let { m -> return m.groupValues[1].toInt().takeIf { it in 1..MAX_MINUTES } }
        hoursPattern.find(title)?.let { m ->
            val h = m.groupValues[1].replace(',', '.').toDouble()
            return (h * 60).roundToInt().takeIf { it in 1..MAX_MINUTES }
        }
        return null
    }

    /** "05:00", "1:02:03". Countdowns round up so they show 00:01 until they really end. */
    fun format(ms: Long, roundUp: Boolean = false): String {
        val total = (ms.coerceAtLeast(0) + if (roundUp) 999 else 0) / 1000
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
    }

    /** Short note saved on the check-in, e.g. "Timed: 20 min". Under 30 seconds isn't noted. */
    fun completionNote(elapsedMs: Long): String? {
        val sec = elapsedMs / 1000
        if (sec < 30) return null
        val min = ((sec + 30) / 60).toInt()
        return if (min >= 60) "Timed: ${min / 60} h ${min % 60} min" else "Timed: $min min"
    }
}
