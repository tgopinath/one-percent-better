package com.onepercent.domain.content

enum class DiscoverSection(val label: String) {
    DAILY_HABITS("Daily habits"),
    PRODUCTIVITY("Productivity tips"),
    FITNESS("Fitness challenges"),
    WELLNESS("Mental wellness"),
    LEARNING("Learning techniques"),
    FINANCE("Personal finance habits"),
    DISCIPLINE("Discipline building"),
    STORIES("Inspirational stories"),
}

data class Article(
    val id: String,
    val title: String,
    val section: DiscoverSection,
    val minutes: Int,
    val summary: String,
    val body: List<String>,
    val tips: List<String>,
    /** Habit template the article suggests trying. */
    val templateId: String? = null,
    /** Premium articles are readable in full only with Premium. */
    val premium: Boolean = false,
)

/**
 * Original articles written for 1% Better. Remote Config can add more later without an update.
 */
object Articles {
    val all: List<Article> = listOf(
        Article(
            "two_minute_rule", "The two-minute start", DiscoverSection.DAILY_HABITS, 3,
            "Make a new habit so small you can't say no to it.",
            listOf(
                "Most habits fail at the starting line, not halfway through. When a habit feels big, your brain treats it like a chore and looks for a way out.",
                "The fix is to shrink the first step until it takes two minutes or less. Not \"run 5 km\" but \"put on running shoes\". Not \"read a chapter\" but \"read one page\".",
                "Once you've started, carrying on is easy. And on days when you don't, you've still kept the promise — which is what builds the identity of someone who shows up.",
            ),
            listOf("Write your habit as a two-minute version.", "Stop after two minutes for the first week if you like — the goal is showing up.", "Increase only when it feels too easy."),
            templateId = "read_10",
        ),
        Article(
            "habit_stacking", "Stack it on something you already do", DiscoverSection.DAILY_HABITS, 3,
            "Attach a new habit to an existing routine so you never have to remember it.",
            listOf(
                "You already have dozens of automatic routines: making tea, brushing your teeth, sitting down at your desk. Each one is a reliable cue.",
                "Habit stacking means linking a new habit to one of those cues: \"After I pour my morning coffee, I will write my top three tasks.\"",
                "The more specific the cue, the better it works. Pick a routine that happens at the same time and place every day.",
            ),
            listOf("Use the formula: After I ___, I will ___.", "Pick a cue that happens daily.", "Keep the new habit tiny at first."),
            templateId = "plan_day",
        ),
        Article(
            "single_task", "Single-tasking beats multitasking", DiscoverSection.PRODUCTIVITY, 4,
            "Switching between tasks costs more focus than it feels like.",
            listOf(
                "Every time you switch tasks, part of your attention stays stuck on the last one. Switching a few times an hour can quietly drain a big chunk of your best thinking.",
                "Single-tasking is simple to describe and hard to do: choose one task, close everything else, and give it a fixed block of time.",
                "Start with 25 minutes. When the timer ends, take a real break — stand up, look away from screens — then decide what's next.",
            ),
            listOf("Close every tab you don't need.", "Put your phone in another room.", "Write down distractions instead of acting on them."),
            templateId = "deep_work",
        ),
        Article(
            "top_three", "The top-three method", DiscoverSection.PRODUCTIVITY, 2,
            "A to-do list with three items is one you'll actually finish.",
            listOf(
                "Long to-do lists feel productive to write and discouraging to look at. Most of us overestimate what we can do in a day.",
                "Each evening, pick just three things that would make tomorrow a good day. Put the hardest one first.",
                "Anything else you get done is a bonus. Finishing your three builds momentum and trust in your own plans.",
            ),
            listOf("Choose your three the night before.", "Make at least one of them meaningful, not just urgent.", "Celebrate when all three are done."),
            templateId = "plan_day",
        ),
        Article(
            "movement_snacks", "Movement snacks", DiscoverSection.FITNESS, 3,
            "Short bursts of movement through the day add up.",
            listOf(
                "You don't need a gym session to benefit from moving. Short bursts — a minute of squats, a brisk walk to the shop, taking the stairs — all count.",
                "Movement snacks are especially helpful if you sit for long stretches. Aim to stand up and move at least once an hour.",
                "Pair them with cues you already have: ten squats while the kettle boils, a lap of the building after every meeting.",
            ),
            listOf("Set an hourly stand-up reminder.", "Keep a list of one-minute moves.", "Count snacks, not sets."),
            templateId = "walk_10",
        ),
        Article(
            "progressive_overload", "Get stronger, one rep at a time", DiscoverSection.FITNESS, 4,
            "Small, steady increases are how strength is built.",
            listOf(
                "Your body adapts to what you ask of it. To keep improving, you gradually ask a little more — one more rep, a few more seconds, a slightly heavier weight.",
                "The key word is gradually. Jumping too far too fast leads to soreness, injury and quitting.",
                "Log what you did each session. Next time, aim to beat it by just one rep. That's 1% better in its most literal form.",
            ),
            listOf("Track every workout.", "Add one rep or a few seconds each time.", "Take rest days seriously — that's when you adapt."),
            templateId = "pushups_20",
            premium = true,
        ),
        Article(
            "name_it", "Name it to tame it", DiscoverSection.WELLNESS, 3,
            "Putting a feeling into words can make it easier to handle.",
            listOf(
                "When emotions run high, it can feel like they're running you. A simple practice is to pause and name what you feel: \"I'm anxious\", \"I'm frustrated\", \"I'm tired\".",
                "Naming a feeling creates a little distance from it. You become the person noticing the emotion, not just the emotion itself.",
                "Your journal's mood tracker is a good place to practise. Over time, you'll spot patterns in what lifts you and what drains you.",
            ),
            listOf("Pause and name the feeling in one word.", "Notice where you feel it in your body.", "Write it down in your journal."),
            templateId = "journal_5",
        ),
        Article(
            "rest_is_productive", "Rest is part of the work", DiscoverSection.WELLNESS, 3,
            "Recovery isn't laziness — it's how you keep going.",
            listOf(
                "Athletes plan rest days because muscles grow during recovery, not during training. Minds work the same way.",
                "Good rest is active: a walk outside, time with people you like, a hobby with no goal attached, a proper night's sleep.",
                "If you miss a habit because you needed rest, that's not failure. It's maintenance. Pick it back up tomorrow.",
            ),
            listOf("Schedule rest the way you schedule work.", "Protect your sleep window.", "Do one thing purely for enjoyment each day."),
            templateId = "sleep_by_11",
        ),
        Article(
            "spaced_repetition", "Remember more with spaced repetition", DiscoverSection.LEARNING, 4,
            "Review just before you'd forget, and memories stick.",
            listOf(
                "We forget most new information within days unless we revisit it. But each review makes the memory last longer.",
                "Spaced repetition means reviewing at growing intervals: one day later, three days, a week, two weeks.",
                "Flashcards are the classic tool, but you can apply it to anything — notes, vocabulary, key ideas from books.",
            ),
            listOf("Turn key ideas into questions.", "Review after 1, 3, 7 and 14 days.", "Test yourself instead of re-reading."),
            templateId = "words_5",
        ),
        Article(
            "pay_yourself_first", "Pay yourself first", DiscoverSection.FINANCE, 3,
            "Save before you spend, not from what's left over.",
            listOf(
                "If you wait to save whatever is left at the end of the month, there's often nothing left. Spending expands to fill what's available.",
                "Paying yourself first means moving a fixed amount to savings as soon as money arrives — before bills, before shopping.",
                "Start with an amount so small it doesn't hurt. The habit matters more than the number; you can raise it later.",
            ),
            listOf("Automate a transfer on payday.", "Start small and increase every few months.", "Keep savings in a separate account."),
            templateId = "save_daily",
        ),
        Article(
            "never_miss_twice", "Never miss twice", DiscoverSection.DISCIPLINE, 3,
            "Missing once is human. The second miss is what to watch.",
            listOf(
                "Everyone misses days. Illness, travel, a bad night's sleep — life gets in the way, and that's fine.",
                "The real risk is the second miss, because two in a row starts a new pattern. So make one rule: never miss twice.",
                "On the day after a miss, do the smallest possible version of the habit. One push-up. One page. It keeps the thread unbroken.",
            ),
            listOf("Plan a minimum version of each habit.", "After a miss, do the minimum the next day.", "Don't try to make up for it — just continue."),
        ),
        Article(
            "the_marathon_teacher", "The teacher who ran a marathon at 60", DiscoverSection.STORIES, 4,
            "A fictional but familiar story about starting late and starting small.",
            listOf(
                "Meera had never run further than a bus stop. At 58, after a health scare, her doctor suggested walking. So she walked — ten minutes after dinner, every evening.",
                "After a month, she added one minute of slow jogging to each walk. Then two. She logged every session in a notebook and never skipped two days in a row.",
                "Two years later she crossed a marathon finish line, slowly and smiling. \"I didn't train for a marathon,\" she told her students. \"I just kept adding a minute.\"",
            ),
            listOf("Start with what you can do today.", "Add a little each week.", "Measure your progress against your past self."),
            templateId = "walk_10",
            premium = true,
        ),
    )

    fun byId(id: String) = all.firstOrNull { it.id == id }
}
