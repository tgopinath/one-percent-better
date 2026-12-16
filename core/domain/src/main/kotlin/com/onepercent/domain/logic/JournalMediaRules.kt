package com.onepercent.domain.logic

import kotlin.math.max
import kotlin.math.roundToInt

/** Limits and image maths for journal photos and voice notes (pure, so it's unit-tested). */
object JournalMediaRules {
    /** Longest edge of a stored photo. Phone screens rarely need more; keeps each photo ~150–400 KB. */
    const val MAX_PHOTO_EDGE = 1600
    const val JPEG_QUALITY = 80
    const val MAX_PHOTOS = 6
    const val MAX_VOICE_NOTES = 5
    const val MAX_VOICE_SECONDS = 180
    const val VOICE_BITRATE = 64_000
    const val VOICE_SAMPLE_RATE = 44_100

    data class Size(val width: Int, val height: Int)

    /**
     * Largest power-of-two decoder sample size that still leaves the image at least
     * [maxEdge] on its long side, so decoding never loads a full 50 MP photo into memory.
     */
    fun sampleSize(width: Int, height: Int, maxEdge: Int = MAX_PHOTO_EDGE): Int {
        val longEdge = max(width, height)
        if (longEdge <= 0) return 1
        var s = 1
        while (longEdge / (s * 2) >= maxEdge) s *= 2
        return s
    }

    /** Final size that fits inside [maxEdge] keeping the aspect ratio. Never upscales. */
    fun fitWithin(width: Int, height: Int, maxEdge: Int = MAX_PHOTO_EDGE): Size {
        val longEdge = max(width, height)
        if (longEdge <= maxEdge || longEdge <= 0) return Size(width.coerceAtLeast(1), height.coerceAtLeast(1))
        val scale = maxEdge.toDouble() / longEdge
        return Size((width * scale).roundToInt().coerceAtLeast(1), (height * scale).roundToInt().coerceAtLeast(1))
    }

    /** Whether one more photo / voice note may be attached. */
    fun canAdd(photos: Int, voices: Int, addingVoice: Boolean): Boolean =
        if (addingVoice) voices < MAX_VOICE_NOTES else photos < MAX_PHOTOS

    /** "0:42", "2:05". */
    fun duration(ms: Long): String {
        val s = (ms.coerceAtLeast(0) + 500) / 1000
        return "%d:%02d".format(s / 60, s % 60)
    }
}
