package com.onepercent.domain.content

import com.onepercent.domain.model.Challenge
import com.onepercent.domain.model.ChallengeCategory
import com.onepercent.domain.model.ChallengeCategory.LEARNING
import com.onepercent.domain.model.ChallengeCategory.LIFESTYLE
import com.onepercent.domain.model.ChallengeCategory.MENTAL
import com.onepercent.domain.model.ChallengeCategory.PHYSICAL
import com.onepercent.domain.model.ChallengeCategory.SOCIAL
import com.onepercent.domain.model.Difficulty
import com.onepercent.domain.model.Difficulty.EASY
import com.onepercent.domain.model.Festival
import com.onepercent.domain.model.ShieldReason

/**
 * Optional themed daily challenges for festival and exam-week shields. They plug into the normal
 * challenge system (same ledger keys, same XP), but are never part of the everyday rotation.
 * All are Easy (20 XP), matching the server's default for ids it doesn't list.
 */
object ThemedChallenges {
    private fun c(id: String, title: String, desc: String, cat: ChallengeCategory, min: Int, diff: Difficulty, vararg steps: String) =
        Challenge(id, title, desc, cat, min, diff, steps.toList(), xpReward = 20)

    val pongal = listOf(
        c("fest_pongal_kolam", "Draw a kolam at your doorstep", "Start the morning with a small act of care and patience.", LIFESTYLE, 15, EASY,
            "Sweep and sprinkle the spot by your door.", "Draw a simple kolam, dots and lines are enough.", "Take a moment to enjoy it before the day begins."),
        c("fest_pongal_bhogi", "Let go of one old thing", "In the spirit of Bhogi, clear something you no longer need.", LIFESTYLE, 15, EASY,
            "Pick one drawer, shelf or bag.", "Give away, recycle or throw out what you don't use."),
        c("fest_pongal_share", "Share pongal with a neighbour", "A festival is better shared.", SOCIAL, 10, EASY,
            "Set aside a small portion of sweet pongal or a snack.", "Take it to a neighbour and wish them a happy Pongal."),
        c("fest_pongal_thanks", "Thank the people who grow your food", "Pongal is a harvest festival of thanks.", SOCIAL, 10, EASY,
            "Buy something from a local farmer or vendor today.", "Thank them by name, or write down three foods you're grateful for."),
        c("fest_pongal_walk", "Morning walk in the sun", "Greet the sun the way the festival does.", PHYSICAL, 15, EASY,
            "Step out within an hour of sunrise.", "Walk for 15 minutes at an easy pace."),
    )

    val diwali = listOf(
        c("fest_diwali_elder", "Call an elder", "Ask for their blessing and a story from their Diwali as a child.", SOCIAL, 15, EASY,
            "Call a grandparent, aunt, uncle or older friend.", "Ask what Diwali was like when they were young.", "Listen more than you talk."),
        c("fest_diwali_diya", "Light a diya and sit quietly", "Five calm minutes amid the celebrations.", MENTAL, 5, EASY,
            "Light a diya or candle somewhere safe.", "Sit with it for five minutes and breathe slowly.", "Think of one thing you want more light in this year."),
        c("fest_diwali_handmade", "Give something handmade", "A small gift that carries your time.", SOCIAL, 20, EASY,
            "Make a card, a rangoli photo or a small sweet.", "Give it to someone with a note."),
        c("fest_diwali_clean", "Clean and declutter one shelf", "Make space for the new year.", LIFESTYLE, 15, EASY,
            "Choose one shelf or cupboard.", "Wipe it down and remove what you don't need."),
        c("fest_diwali_quiet", "A quieter celebration", "Be kind to pets, elders and the air: skip loud crackers for one evening.", LIFESTYLE, 0, EASY,
            "Celebrate with lights, food and company instead.", "Check in on a neighbour with a pet or a baby."),
    )

    val christmas = listOf(
        c("fest_xmas_card", "Write a thank-you card", "Tell someone what they meant to you this year.", SOCIAL, 10, EASY,
            "Pick someone who made your year better.", "Write three honest sentences and send or give it."),
        c("fest_xmas_give", "Give to someone in need", "Share a little of your season.", SOCIAL, 15, EASY,
            "Donate food, clothes or time to a local cause.", "Or buy a meal for someone who could use one."),
        c("fest_xmas_bake", "Bake or cook something to share", "Treats taste better shared.", LIFESTYLE, 40, EASY,
            "Make a simple cake, cookies or a family recipe.", "Share it with friends, neighbours or colleagues."),
        c("fest_xmas_friend", "Call an old friend", "Reconnect before the year ends.", SOCIAL, 15, EASY,
            "Think of a friend you haven't spoken to this year.", "Call them and catch up."),
        c("fest_xmas_walk", "A winter walk", "Fresh air between the feasts.", PHYSICAL, 20, EASY,
            "Walk for 20 minutes with family or on your own."),
    )

    val ramzan = listOf(
        c("fest_ramzan_iftar", "Share iftar with someone", "Open the fast together.", SOCIAL, 30, EASY,
            "Invite a friend or neighbour, or take a plate to someone.", "Spend the meal without screens."),
        c("fest_ramzan_charity", "Give a little in charity", "Sadaqah, however small, counts.", SOCIAL, 10, EASY,
            "Set aside an amount you're comfortable with.", "Give it to someone in need or a cause you trust."),
        c("fest_ramzan_read", "Read something meaningful", "A few quiet pages after iftar or before suhoor.", LEARNING, 10, EASY,
            "Pick a book, verse or reflection you value.", "Read slowly and note one line to carry with you."),
        c("fest_ramzan_rest", "Protect your sleep", "Fasting days go better with rest.", LIFESTYLE, 0, EASY,
            "Plan an earlier night around suhoor.", "Put screens away 30 minutes before sleeping."),
        c("fest_ramzan_kindness", "One quiet kindness", "Help someone without being asked.", SOCIAL, 10, EASY,
            "Look for a small way to help today.", "Don't mention it to anyone."),
    )

    val navaratri = listOf(
        c("fest_navaratri_golu", "Visit a friend's golu", "Or invite someone to see yours.", SOCIAL, 30, EASY,
            "Call ahead and visit a friend's golu, or invite someone over.", "Share sundal and a song."),
        c("fest_navaratri_dance", "Learn one garba or dandiya step", "Move and celebrate.", PHYSICAL, 15, EASY,
            "Find a short tutorial or ask someone to teach you.", "Practise until you can do it to music."),
        c("fest_navaratri_sundal", "Make sundal for a neighbour", "A Navaratri favourite, shared.", LIFESTYLE, 30, EASY,
            "Cook a small batch of sundal.", "Share it with a neighbour or friend."),
        c("fest_navaratri_music", "Ten minutes of music practice", "Sing or play something you love.", LEARNING, 10, EASY,
            "Pick a song or a short piece.", "Practise for ten focused minutes."),
        c("fest_navaratri_learn", "Begin something new", "Vijayadashami is a traditional day to start learning.", LEARNING, 15, EASY,
            "Pick a skill you've wanted to learn.", "Spend 15 minutes on the very first step."),
    )

    val exams = listOf(
        c("exam_focus", "One 25-minute focus block", "Short, deep revision beats long, distracted hours.", LEARNING, 25, EASY,
            "Put your phone in another room.", "Revise one topic for 25 minutes.", "Take a 5-minute break away from screens."),
        c("exam_recall", "Test yourself on one topic", "Recall is stronger than rereading.", LEARNING, 15, EASY,
            "Close your notes.", "Write down everything you remember about one topic.", "Check and fill the gaps."),
        c("exam_sleep", "Sleep before midnight", "Memory is built while you sleep.", LIFESTYLE, 0, EASY,
            "Stop studying 30 minutes before bed.", "Lights out before midnight."),
        c("exam_teach", "Explain one concept to a friend", "If you can teach it, you know it.", SOCIAL, 10, EASY,
            "Pick a concept you find tricky.", "Explain it out loud to a friend or to yourself."),
        c("exam_move", "Move for ten minutes", "A short walk or stretch clears a tired head.", PHYSICAL, 10, EASY,
            "Stand up between study blocks.", "Walk, stretch or dance for ten minutes."),
        c("exam_breathe", "Box breathing before you study", "Calm nerves in two minutes.", MENTAL, 3, EASY,
            "Inhale 4, hold 4, exhale 4, hold 4.", "Repeat four times."),
    )

    fun forFestival(f: Festival): List<Challenge> = when (f) {
        Festival.PONGAL -> pongal
        Festival.DIWALI -> diwali
        Festival.CHRISTMAS -> christmas
        Festival.RAMZAN -> ramzan
        Festival.NAVARATRI -> navaratri
    }

    /** The themed set for a shield, or empty when the shield has no theme. */
    fun forShield(reason: ShieldReason, festival: Festival?): List<Challenge> = when {
        festival != null -> forFestival(festival)
        reason == ShieldReason.EXAMS -> exams
        else -> emptyList()
    }

    val all: List<Challenge> = pongal + diwali + christmas + ramzan + navaratri + exams

    fun byId(id: String): Challenge? = all.firstOrNull { it.id == id }
}
