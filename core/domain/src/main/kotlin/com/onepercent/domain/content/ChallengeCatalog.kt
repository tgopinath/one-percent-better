package com.onepercent.domain.content

import com.onepercent.domain.model.Challenge
import com.onepercent.domain.model.ChallengeCategory
import com.onepercent.domain.model.ChallengeCategory.*
import com.onepercent.domain.model.Difficulty
import com.onepercent.domain.model.Difficulty.*

/** Hand-written daily challenges. Rotated deterministically by [com.onepercent.domain.logic.ChallengeSelector]. */
object ChallengeCatalog {
    private fun c(id: String, title: String, desc: String, cat: ChallengeCategory, min: Int, diff: Difficulty, vararg steps: String) =
        Challenge(id, title, desc, cat, min, diff, steps.toList(), xpReward = when (diff) { EASY -> 20; MEDIUM -> 30; HARD -> 45 })

    val all: List<Challenge> = listOf(
        // Physical
        c("pushups_20", "Complete 20 push-ups", "Build upper-body strength in under five minutes.", PHYSICAL, 5, MEDIUM,
            "Warm up your wrists and shoulders for 30 seconds.", "Do as many push-ups as you can with good form.", "Rest, then continue until you reach 20. Knee push-ups count."),
        c("walk_10", "Walk for 10 minutes", "A short walk boosts mood and focus.", PHYSICAL, 10, EASY,
            "Step outside or walk around your home.", "Keep a comfortable, steady pace.", "Notice three things you hadn't seen before."),
        c("stairs", "Take the stairs all day", "Skip every lift and escalator today.", PHYSICAL, 10, EASY,
            "Whenever you see a lift, find the stairs.", "Go at your own pace; holding the rail is fine."),
        c("plank_60", "Hold a 60-second plank", "Strengthen your core.", PHYSICAL, 3, MEDIUM,
            "Forearms down, body in a straight line.", "Hold as long as you can; rest and repeat until you total 60 seconds."),
        c("stretch_10", "10-minute full-body stretch", "Undo a day of sitting.", PHYSICAL, 10, EASY,
            "Neck rolls, shoulder circles, 1 minute.", "Forward fold and hip openers, 5 minutes.", "Finish with slow breathing on your back."),
        c("squats_30", "30 bodyweight squats", "Wake up your legs.", PHYSICAL, 5, MEDIUM,
            "Feet shoulder-width apart, chest up.", "Lower until thighs are parallel, then stand.", "Split into sets of 10 if needed."),
        // Mental
        c("meditate_5", "Meditate for 5 minutes", "Give your mind a short reset.", MENTAL, 5, EASY,
            "Sit comfortably and set a 5-minute timer.", "Breathe naturally and count each exhale up to ten.", "When your mind wanders, gently start again at one."),
        c("worry_list", "Write down your worries", "Get them out of your head and onto paper.", MENTAL, 10, EASY,
            "List everything on your mind, big or small.", "Circle one thing you can act on this week.", "Let the rest stay on the paper for now."),
        c("box_breathing", "Box breathing, 4 rounds", "Calm your nervous system in two minutes.", MENTAL, 3, EASY,
            "Inhale for 4 counts.", "Hold for 4.", "Exhale for 4, hold for 4. Repeat four times."),
        c("no_complain", "A day without complaining", "Notice how often you complain — and reframe.", MENTAL, 0, HARD,
            "Each time you catch a complaint, pause.", "Rephrase it as something you can do or appreciate."),
        c("body_scan", "Do a body scan", "Release tension you didn't know you had.", MENTAL, 8, EASY,
            "Lie down and close your eyes.", "Move your attention slowly from toes to head.", "Relax each area as you notice it."),
        c("savor", "Savor one meal", "Eat one meal slowly, without screens.", MENTAL, 20, MEDIUM,
            "Put your phone in another room.", "Notice the taste, texture and smell of each bite.", "Put your fork down between bites."),
        // Learning
        c("words_5", "Learn 5 new words", "Grow your vocabulary.", LEARNING, 10, EASY,
            "Pick five unfamiliar words from a book, article or language app.", "Write each one with its meaning.", "Use one of them in a sentence today."),
        c("read_5_pages", "Read 5 pages", "A small dose of a good book.", LEARNING, 10, EASY,
            "Choose a non-fiction or fiction book.", "Read five pages without distractions.", "Write one sentence about what stood out."),
        c("teach_back", "Explain something you learned", "Teaching is the fastest way to understand.", LEARNING, 10, MEDIUM,
            "Pick one idea you learned recently.", "Explain it out loud or in writing as if to a 12-year-old.", "Note any gaps and look them up."),
        c("tutorial", "Watch one tutorial and try it", "Learn by doing.", LEARNING, 20, MEDIUM,
            "Find a short tutorial on a skill you want.", "Follow along and actually try it.", "Save what you made, however rough."),
        c("question_day", "Look up one question you've wondered about", "Feed your curiosity.", LEARNING, 10, EASY,
            "Think of something you've always wondered.", "Find a reliable answer.", "Share it with someone."),
        c("podcast_notes", "Listen and take notes", "Turn passive listening into learning.", LEARNING, 25, MEDIUM,
            "Pick an educational podcast episode.", "Write down three takeaways.", "Choose one to apply this week."),
        // Productivity
        c("mit", "Complete your most important task", "Do the one task that matters most — first.", PRODUCTIVITY, 45, HARD,
            "Choose the single task that would make today a success.", "Do it before checking messages.", "Mark it done here when it's finished."),
        c("inbox_zero", "Clear 20 emails or messages", "Lighten your mental load.", PRODUCTIVITY, 20, MEDIUM,
            "Open your inbox.", "Reply, archive or delete 20 items.", "Unsubscribe from one list you never read."),
        c("pomodoro_2", "Two focus sessions", "Two 25-minute sessions of single-tasking.", PRODUCTIVITY, 55, MEDIUM,
            "Set a 25-minute timer and work on one task.", "Take a 5-minute break.", "Repeat once more."),
        c("two_minute", "Do every 2-minute task now", "Clear the small stuff in one go.", PRODUCTIVITY, 15, EASY,
            "List small tasks you've been putting off.", "Do every one that takes under two minutes."),
        c("plan_tomorrow", "Plan tomorrow in 5 minutes", "Wake up with a clear head.", PRODUCTIVITY, 5, EASY,
            "Write tomorrow's top three tasks.", "Block time for the most important one."),
        c("desk_reset", "Reset your workspace", "A clear desk for a clear mind.", PRODUCTIVITY, 10, EASY,
            "Remove everything that doesn't belong.", "Wipe the surface.", "Leave out only what you need tomorrow."),
        // Lifestyle
        c("screen_30", "Avoid unnecessary screen time for 30 minutes", "Give your eyes and mind a break.", LIFESTYLE, 30, MEDIUM,
            "Put your phone on silent and out of sight.", "Do something offline: walk, read, cook or tidy.", "Check in here when the 30 minutes are up."),
        c("extra_water", "Drink an extra glass of water", "Hydration is the easiest win.", LIFESTYLE, 1, EASY,
            "Fill a glass now.", "Drink it before you do anything else."),
        c("early_bed", "Go to bed 30 minutes earlier", "Bank some extra rest.", LIFESTYLE, 30, MEDIUM,
            "Set a reminder 45 minutes before your new bedtime.", "Dim the lights and put screens away.", "Lights out 30 minutes earlier than usual."),
        c("cook_home", "Cook one meal at home", "Healthier and usually cheaper.", LIFESTYLE, 40, MEDIUM,
            "Pick a simple recipe.", "Cook it from scratch.", "Enjoy it without screens."),
        c("no_spend", "A no-spend day", "Buy nothing non-essential today.", LIFESTYLE, 0, HARD,
            "Before any purchase, ask: do I need this today?", "Write down what you didn't buy."),
        c("declutter_5", "Declutter 5 items", "Let go of things you don't use.", LIFESTYLE, 15, EASY,
            "Find five items you haven't used in a year.", "Donate, recycle or throw them away."),
        // Social
        c("compliment", "Give a genuine compliment", "Make someone's day a little brighter.", SOCIAL, 2, EASY,
            "Notice something you appreciate about someone.", "Tell them, specifically and sincerely."),
        c("reach_out", "Message an old friend", "Reconnect with someone you miss.", SOCIAL, 5, EASY,
            "Think of someone you haven't spoken to in a while.", "Send a short, warm message — no agenda."),
        c("thank_you", "Write a thank-you note", "Gratitude, shared.", SOCIAL, 10, EASY,
            "Pick someone who helped you recently.", "Write them a short note explaining what it meant."),
        c("listen_fully", "Have one fully present conversation", "Listen without planning your reply.", SOCIAL, 15, MEDIUM,
            "Put your phone away during a conversation.", "Ask one follow-up question.", "Reflect back what you heard."),
        c("help_someone", "Help someone without being asked", "Small kindness, big ripple.", SOCIAL, 10, EASY,
            "Look for a small way to help today.", "Do it without expecting anything back."),
        c("family_call", "Call a family member", "Hear a familiar voice.", SOCIAL, 10, EASY,
            "Call rather than text.", "Ask about their week and really listen."),
    )

    /** Looks in the everyday catalog first, then the festival and exam-week themed sets. */
    fun byId(id: String): Challenge? = all.firstOrNull { it.id == id } ?: ThemedChallenges.byId(id)
}
