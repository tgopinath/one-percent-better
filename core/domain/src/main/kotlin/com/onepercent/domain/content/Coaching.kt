package com.onepercent.domain.content

/*
 * Guided coaching: short daily lessons, one a day, each ending with one small step to try.
 * All text is original to 1% Better. The app reads lessons aloud with the phone's own
 * text-to-speech voice, so no audio files are bundled.
 */

data class Lesson(
    val title: String,
    val minutes: Int,
    val paragraphs: List<String>,
    /** The one action to try today. */
    val step: String,
)

data class Course(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: String,
    val lessons: List<Lesson>,
) {
    val days: Int get() = lessons.size
}

object Coaching {
    val startSmall = Course(
        id = "start-small",
        title = "Start small",
        subtitle = "7 days to a habit that actually sticks",
        icon = "sprout",
        lessons = listOf(
            Lesson(
                "Day 1 · Shrink it", 2,
                listOf(
                    "Most habits fail on day one, not day thirty. We pick something big, feel great about it, and then real life arrives.",
                    "So today we go the other way. Take the habit you want and shrink it until it feels almost silly. Not \"run 5 kilometres\" but \"put on running shoes\". Not \"read a chapter\" but \"read one page\".",
                    "A tiny habit has one job: to happen. Once it happens every day, making it bigger is easy. Making a big habit happen every day is not.",
                ),
                "Pick one habit and write its two-minute version. Do that version today, even if you feel like doing more.",
            ),
            Lesson(
                "Day 2 · Anchor it", 2,
                listOf(
                    "Willpower is unreliable. Routines are not. The easiest way to remember a new habit is to tie it to something you already do every day.",
                    "Use a simple sentence: \"After I ___, I will ___.\" After I pour my morning tea, I will write one line in my journal. After I brush my teeth at night, I will do five slow breaths.",
                    "The first blank should be something that happens without fail. The second blank is your tiny habit from yesterday.",
                ),
                "Write your anchor sentence and set the habit's reminder close to that moment.",
            ),
            Lesson(
                "Day 3 · Make it obvious", 2,
                listOf(
                    "Your surroundings vote on your habits all day long. A book on your pillow gets read. A phone on your pillow gets scrolled.",
                    "Put the cue for your habit where you can't miss it. Lay out the yoga mat. Leave the water bottle on your desk. Keep the guitar out of its case.",
                    "And move the cues for habits you want less of out of sight. Small changes in a room beat big promises in your head.",
                ),
                "Place one visible cue for your habit where you will see it tomorrow morning.",
            ),
            Lesson(
                "Day 4 · Celebrate it", 2,
                listOf(
                    "The brain repeats what feels good. Long-term rewards, like better health, are too far away to feel in the moment.",
                    "So add a small good feeling right after the habit. A fist pump, a smile, saying \"nice\" out loud, ticking the check in this app and watching your streak grow.",
                    "It may feel silly. Do it anyway. A two-second celebration tells your brain: this is worth doing again.",
                ),
                "Right after today's habit, celebrate for two seconds. Notice how it feels.",
            ),
            Lesson(
                "Day 5 · Never miss twice", 2,
                listOf(
                    "You will miss a day. Everyone does. Travel, illness, a long day at work. Missing once is normal and changes almost nothing.",
                    "What matters is the next day. One miss is an accident. Two in a row is the start of a new pattern.",
                    "So make a quiet rule for yourself: never miss twice. On a hard day, do the smallest possible version. That still counts.",
                ),
                "Decide now what your \"bad day\" version of the habit is, so tomorrow-you doesn't have to.",
            ),
            Lesson(
                "Day 6 · Track it gently", 2,
                listOf(
                    "Tracking makes progress visible, and visible progress is motivating. A row of check marks is hard to break.",
                    "But tracking should feel like a mirror, not a judge. If a number makes you feel bad, look at the trend instead. Habit strength rises slowly and falls slowly, which is how real habits behave.",
                    "Rest days, paused days and shields exist so the record stays honest without punishing you for living your life.",
                ),
                "Open your habit's page and look at its strength trend. Notice where it is heading, not where it is.",
            ),
            Lesson(
                "Day 7 · Grow it by one percent", 2,
                listOf(
                    "A week in, your tiny habit probably feels easy. That is the point. Easy is what makes it automatic.",
                    "Now you can grow it, slowly. Add one more page, one more minute, one more push-up. Small enough that it still feels easy tomorrow.",
                    "One percent better each day doesn't look like much on any single day. Over a year it changes everything.",
                ),
                "Make your habit a little bigger this week, or add a second tiny habit anchored to the first.",
            ),
        ),
    )

    val bounceBack = Course(
        id = "bounce-back",
        title = "Bounce back",
        subtitle = "5 days to restart after a slip",
        icon = "refresh",
        lessons = listOf(
            Lesson(
                "Day 1 · It's not a reset", 2,
                listOf(
                    "When a streak breaks, it feels like starting from zero. It isn't. Every day you showed up is still in your history and still in your habit strength.",
                    "What you lost is a number. What you kept is the practice, the skill and the proof that you can do it.",
                ),
                "Do the smallest version of one habit today. Just one.",
            ),
            Lesson(
                "Day 2 · Find the friction", 2,
                listOf(
                    "Slips usually have a reason. The habit was too big, the time was wrong, or the cue disappeared when your routine changed.",
                    "Be curious instead of critical. Ask: what made it hard? Then change that one thing.",
                ),
                "Write one sentence about what got in the way, and one change you'll make.",
            ),
            Lesson(
                "Day 3 · Lower the bar", 2,
                listOf(
                    "Coming back is harder than keeping going, so make coming back easy. Cut the habit in half, or in half again.",
                    "You can raise the bar later. Right now the only goal is to rebuild the rhythm.",
                ),
                "Edit one habit to a smaller version for this week.",
            ),
            Lesson(
                "Day 4 · Plan for the next storm", 2,
                listOf(
                    "Some busy weeks you can see coming: festivals, exams, travel. Plan for them before they arrive.",
                    "Decide a lighter version for those days, or set a streak shield so rest is part of the plan instead of a failure.",
                ),
                "Look at the next month. If a busy stretch is coming, add a shield or note your lighter plan.",
            ),
            Lesson(
                "Day 5 · Tell someone", 2,
                listOf(
                    "Habits are easier with company. Telling one person what you're working on makes it more real.",
                    "It doesn't need to be a big announcement. A message to a friend is enough. If you like, invite them as a friend in the app.",
                ),
                "Share one habit you're rebuilding with someone you trust.",
            ),
        ),
    )

    val courses: List<Course> = listOf(startSmall, bounceBack)

    fun byId(id: String): Course? = courses.firstOrNull { it.id == id }

    /** Text read aloud for a lesson. */
    fun script(lesson: Lesson): List<String> = listOf(lesson.title.substringAfter("· ")) + lesson.paragraphs + ("Today's step. " + lesson.step)
}
