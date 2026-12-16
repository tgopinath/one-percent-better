package com.onepercent.domain

import com.onepercent.domain.logic.JournalMediaRules
import com.onepercent.domain.logic.JournalMediaRules.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JournalMediaRulesTest {
    @Test fun `big photos are decoded at a power-of-two sample size that still covers the target`() {
        assertEquals(1, JournalMediaRules.sampleSize(1600, 1200))
        assertEquals(1, JournalMediaRules.sampleSize(3000, 2000)) // 1500 < 1600 at /2
        assertEquals(2, JournalMediaRules.sampleSize(4000, 3000))
        assertEquals(4, JournalMediaRules.sampleSize(8160, 6120)) // 50 MP
        assertEquals(1, JournalMediaRules.sampleSize(0, 0))
        // Never sampled below the max edge.
        listOf(1601 to 1, 3200 to 2, 6400 to 4, 12_800 to 8).forEach { (w, s) ->
            assertEquals(s, JournalMediaRules.sampleSize(w, 100))
            assertTrue(w / JournalMediaRules.sampleSize(w, 100) >= JournalMediaRules.MAX_PHOTO_EDGE)
        }
    }

    @Test fun `photos are scaled to fit 1600 px keeping the aspect ratio, never upscaled`() {
        assertEquals(Size(1600, 1200), JournalMediaRules.fitWithin(4000, 3000))
        assertEquals(Size(900, 1600), JournalMediaRules.fitWithin(2250, 4000))
        assertEquals(Size(800, 600), JournalMediaRules.fitWithin(800, 600))
        assertEquals(Size(1600, 1), JournalMediaRules.fitWithin(10_000, 2))
    }

    @Test fun `attachment limits`() {
        assertTrue(JournalMediaRules.canAdd(photos = 5, voices = 0, addingVoice = false))
        assertFalse(JournalMediaRules.canAdd(photos = 6, voices = 0, addingVoice = false))
        assertTrue(JournalMediaRules.canAdd(photos = 6, voices = 4, addingVoice = true))
        assertFalse(JournalMediaRules.canAdd(photos = 0, voices = 5, addingVoice = true))
    }

    @Test fun `voice durations`() {
        assertEquals("0:00", JournalMediaRules.duration(0))
        assertEquals("0:42", JournalMediaRules.duration(42_200))
        assertEquals("3:00", JournalMediaRules.duration(179_600))
    }
}
