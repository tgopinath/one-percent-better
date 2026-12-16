package com.onepercent.domain.logic

/*
 * Your avatar and companion. All art is drawn in code from simple shapes (see the app's
 * AvatarArt.kt); the designs, names and unlock ladder are original to 1% Better.
 *
 *  - The avatar levels up with XP: each Level changes its outfit, and gear unlocks at set XP.
 *  - The companion ("Puff", a round little bird) grows with your best streak, so it never
 *    shrinks when you miss a day; its mood follows your current streak (sleepy at 0).
 */

enum class GearSlot(val label: String) { HEAD("Head"), FACE("Face"), NECK("Neck"), BACK("Back"), HAND("Hand") }

enum class Gear(val label: String, val slot: GearSlot, val unlockXp: Int, val blurb: String) {
    SWEATBAND("Sweatband", GearSlot.HEAD, 50, "For your first few check-ins."),
    READING_GLASSES("Reading glasses", GearSlot.FACE, 150, "Ten pages a day adds up."),
    SCARF("Cosy scarf", GearSlot.NECK, 200, "Explorer level: stay warm out there."),
    WATER_BOTTLE("Water bottle", GearSlot.HAND, 350, "Hydration is a habit too."),
    BACKPACK("Trail backpack", GearSlot.BACK, 600, "Consistent level: packed for the long road."),
    BEANIE("Knit beanie", GearSlot.HEAD, 900, "Knitted one stitch at a time."),
    CAPE("Focus cape", GearSlot.BACK, 1500, "Disciplined level: you earned this one."),
    LANTERN("Night lantern", GearSlot.HAND, 2500, "Lights the way on hard days."),
    LAUREL("Laurel wreath", GearSlot.HEAD, 3500, "Achiever level: a small crown of leaves."),
    STAR_SHADES("Star shades", GearSlot.FACE, 5000, "Cool, calm, consistent."),
    CROWN("Crown of small steps", GearSlot.HEAD, 7500, "Master level: built from thousands of 1% days."),
}

enum class SkinTone(val argb: Long) { LIGHT(0xFFF6D7C3), WARM(0xFFE8B996), TAN(0xFFC98E63), BROWN(0xFF9A6240), DEEP(0xFF6B4129) }

enum class PetColor(val label: String, val argb: Long) {
    SUNNY("Sunny", 0xFFFFC94D),
    OCEAN("Ocean", 0xFF5BB8F5),
    BERRY("Berry", 0xFFEF6F9C),
    MINT("Mint", 0xFF5FD3A6),
}

enum class PetStage(val label: String, val minStreak: Int, val blurb: String) {
    EGG("Egg", 0, "Keep any streak going for 3 days to hatch it."),
    CHICK("Chick", 3, "Hatched! It loves a steady routine."),
    FLEDGLING("Fledgling", 7, "A full week. Its first feathers are in."),
    FLYER("Flyer", 21, "Three weeks strong. It can fly now."),
    ELDER("Elder", 60, "Two months. Wise, bright and very proud of you."),
    ;

    val next: PetStage? get() = entries.getOrNull(ordinal + 1)
}

enum class PetMood { HAPPY, CONTENT, SLEEPY }

/** What to draw: outfit tier, equipped gear and the companion. */
data class AvatarLook(
    val level: Level,
    val skin: SkinTone,
    val gear: Map<GearSlot, Gear>,
    val petStage: PetStage,
    val petColor: PetColor,
    val petMood: PetMood,
    val petName: String,
)

object AvatarRules {
    const val DEFAULT_PET_NAME = "Puff"
    const val MAX_PET_NAME = 16

    fun unlocked(xp: Int): List<Gear> = Gear.entries.filter { xp >= it.unlockXp }

    fun isUnlocked(gear: Gear, xp: Int): Boolean = xp >= gear.unlockXp

    fun nextUnlock(xp: Int): Gear? = Gear.entries.filter { it.unlockXp > xp }.minByOrNull { it.unlockXp }

    /** Gear unlocked by moving from [beforeXp] to [afterXp] (for a "new gear" toast). */
    fun newlyUnlocked(beforeXp: Int, afterXp: Int): List<Gear> = Gear.entries.filter { it.unlockXp in (beforeXp + 1)..afterXp }

    /** Until you choose, each slot wears its best unlocked item. */
    fun autoLoadout(xp: Int): Map<GearSlot, Gear> =
        unlocked(xp).groupBy { it.slot }.mapValues { (_, items) -> items.maxBy { it.unlockXp } }

    /** Drops anything not (or no longer) unlocked and keeps one item per slot. */
    fun sanitize(chosen: Collection<Gear>, xp: Int): Map<GearSlot, Gear> =
        chosen.filter { isUnlocked(it, xp) }.groupBy { it.slot }.mapValues { (_, items) -> items.maxBy { it.unlockXp } }

    /** Toggles [gear]: equips it (replacing the slot) or takes it off. Locked gear is ignored. */
    fun toggle(loadout: Map<GearSlot, Gear>, gear: Gear, xp: Int): Map<GearSlot, Gear> = when {
        !isUnlocked(gear, xp) -> loadout
        loadout[gear.slot] == gear -> loadout - gear.slot
        else -> loadout + (gear.slot to gear)
    }

    fun petStage(bestStreak: Int): PetStage = PetStage.entries.last { bestStreak >= it.minStreak }

    /** Streak days still needed for the next stage, or null at the last stage. */
    fun daysToNextStage(bestStreak: Int): Int? = petStage(bestStreak).next?.let { it.minStreak - bestStreak }

    /** 0f..1f progress through the current stage. */
    fun stageProgress(bestStreak: Int): Float {
        val stage = petStage(bestStreak)
        val next = stage.next ?: return 1f
        return ((bestStreak - stage.minStreak).toFloat() / (next.minStreak - stage.minStreak)).coerceIn(0f, 1f)
    }

    fun petMood(currentStreak: Int, doneToday: Boolean): PetMood = when {
        doneToday -> PetMood.HAPPY
        currentStreak > 0 -> PetMood.CONTENT
        else -> PetMood.SLEEPY
    }

    fun cleanPetName(name: String): String = name.trim().replace(Regex("\\s+"), " ").take(MAX_PET_NAME).ifBlank { DEFAULT_PET_NAME }

    fun look(
        xp: Int,
        bestStreak: Int,
        currentStreak: Int,
        doneToday: Boolean,
        skin: SkinTone = SkinTone.WARM,
        chosenGear: Collection<Gear>? = null,
        petColor: PetColor = PetColor.SUNNY,
        petName: String = DEFAULT_PET_NAME,
    ) = AvatarLook(
        level = Level.forXp(xp),
        skin = skin,
        gear = if (chosenGear == null) autoLoadout(xp) else sanitize(chosenGear, xp),
        petStage = petStage(bestStreak),
        petColor = petColor,
        petMood = petMood(currentStreak, doneToday),
        petName = cleanPetName(petName),
    )
}
