package com.onepercent.domain

import com.onepercent.domain.logic.AvatarRules
import com.onepercent.domain.logic.Gear
import com.onepercent.domain.logic.GearSlot
import com.onepercent.domain.logic.Level
import com.onepercent.domain.logic.PetColor
import com.onepercent.domain.logic.PetMood
import com.onepercent.domain.logic.PetStage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AvatarRulesTest {
    @Test fun `gear unlocks with XP and every level brings something new`() {
        assertTrue(AvatarRules.unlocked(0).isEmpty())
        assertEquals(listOf(Gear.SWEATBAND), AvatarRules.unlocked(50))
        assertEquals(Gear.READING_GLASSES, AvatarRules.nextUnlock(50))
        assertEquals(Gear.entries.toList(), AvatarRules.unlocked(Level.MASTER.minXp))
        assertNull(AvatarRules.nextUnlock(Level.MASTER.minXp))
        // Each level above Beginner unlocks a piece of gear exactly at its threshold.
        Level.entries.drop(1).forEach { l -> assertTrue(l.name, Gear.entries.any { it.unlockXp == l.minXp }) }
        assertEquals(listOf(Gear.SCARF, Gear.WATER_BOTTLE), AvatarRules.newlyUnlocked(150, 350))
    }

    @Test fun `auto loadout wears the best unlocked item in each slot`() {
        val l = AvatarRules.autoLoadout(1000)
        assertEquals(Gear.BEANIE, l[GearSlot.HEAD])
        assertEquals(Gear.READING_GLASSES, l[GearSlot.FACE])
        assertEquals(Gear.BACKPACK, l[GearSlot.BACK])
        assertEquals(Gear.WATER_BOTTLE, l[GearSlot.HAND])
        assertEquals(Gear.SCARF, l[GearSlot.NECK])
    }

    @Test fun `you can only equip unlocked gear, one item per slot`() {
        var l = emptyMap<GearSlot, Gear>()
        l = AvatarRules.toggle(l, Gear.CROWN, xp = 100)
        assertTrue(l.isEmpty())
        l = AvatarRules.toggle(l, Gear.SWEATBAND, xp = 1000)
        l = AvatarRules.toggle(l, Gear.BEANIE, xp = 1000)
        assertEquals(mapOf(GearSlot.HEAD to Gear.BEANIE), l)
        l = AvatarRules.toggle(l, Gear.BEANIE, xp = 1000)
        assertTrue(l.isEmpty())
        // Stored choices are re-checked against XP (e.g. after an undo removed XP).
        assertEquals(mapOf(GearSlot.HEAD to Gear.SWEATBAND), AvatarRules.sanitize(listOf(Gear.SWEATBAND, Gear.CAPE), xp = 100))
    }

    @Test fun `the companion grows with the best streak and never shrinks`() {
        assertEquals(PetStage.EGG, AvatarRules.petStage(0))
        assertEquals(PetStage.EGG, AvatarRules.petStage(2))
        assertEquals(PetStage.CHICK, AvatarRules.petStage(3))
        assertEquals(PetStage.FLEDGLING, AvatarRules.petStage(7))
        assertEquals(PetStage.FLYER, AvatarRules.petStage(21))
        assertEquals(PetStage.ELDER, AvatarRules.petStage(365))
        assertEquals(4, AvatarRules.daysToNextStage(3))
        assertNull(AvatarRules.daysToNextStage(60))
        assertEquals(0.5f, AvatarRules.stageProgress(5), 0.001f)
        assertEquals(1f, AvatarRules.stageProgress(100), 0f)
        // A broken current streak only changes the mood; the stage comes from the best streak.
        val look = AvatarRules.look(xp = 700, bestStreak = 25, currentStreak = 0, doneToday = false)
        assertEquals(PetStage.FLYER, look.petStage)
        assertEquals(PetMood.SLEEPY, look.petMood)
        assertEquals(Level.CONSISTENT, look.level)
    }

    @Test fun `mood and name`() {
        assertEquals(PetMood.HAPPY, AvatarRules.petMood(0, doneToday = true))
        assertEquals(PetMood.CONTENT, AvatarRules.petMood(4, doneToday = false))
        assertEquals("Puff", AvatarRules.cleanPetName("   "))
        assertEquals("Sir Fluff", AvatarRules.cleanPetName("  Sir   Fluff "))
        assertEquals(AvatarRules.MAX_PET_NAME, AvatarRules.cleanPetName("x".repeat(40)).length)
        assertEquals(PetColor.SUNNY, AvatarRules.look(0, 0, 0, false).petColor)
    }
}
