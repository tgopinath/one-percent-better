package com.onepercent.domain.content

import java.time.LocalDate

/** Original motivational lines. One per day, rotating by date. */
object Motivation {
    val messages: List<String> = listOf(
        "You don't need to be perfect. You just need to be consistent.",
        "Small steps still move you forward.",
        "Today's tiny win is tomorrow's habit.",
        "Show up for two minutes. Momentum does the rest.",
        "Progress, not perfection.",
        "The best time to restart is right now.",
        "One good choice can change the shape of a day.",
        "Missed yesterday? Today still counts.",
        "Be a little kinder to yourself than you were yesterday.",
        "Little by little becomes a lot.",
        "Your future self is built from today's small decisions.",
        "Done is better than perfect.",
        "A habit is a promise you keep to yourself.",
        "You're not behind. You're on your own path.",
        "Make it easy, make it small, make it daily.",
        "Energy follows action. Start, then feel ready.",
        "Consistency turns ordinary days into extraordinary years.",
        "Every streak starts at one.",
        "Choose progress over pressure.",
        "Slow progress is still progress.",
        "Win the morning, and the day gets lighter.",
        "Rest is part of the plan, not a break from it.",
        "Focus on the next small step, not the whole staircase.",
        "Your effort today is a gift to tomorrow.",
        "You've done hard things before. You can do this one.",
        "Celebrate small wins; they add up quietly.",
        "Discipline is remembering what you want most.",
        "Keep the bar low enough to step over every day.",
        "It's not about having time. It's about making a little.",
        "Better than yesterday is the only comparison that matters.",
        "Habits are votes for the person you want to become.",
        "Start where you are. Use what you have.",
        "A one percent nudge, repeated, is a revolution.",
        "Breathe. Begin. Repeat.",
        "You don't have to feel motivated to take one small step.",
        "What you do every day matters more than what you do once in a while.",
        "Grow at your own pace. Just keep growing.",
        "Trust the process; it's quietly working.",
        "Be proud of how far you've come, and curious about how far you'll go.",
        "Make today count, even if only a little.",
    )

    fun forDate(date: LocalDate): String {
        val i = (date.toEpochDay() % messages.size).toInt()
        return messages[if (i < 0) i + messages.size else i]
    }

    /** Gentle copy used after missed days. Never guilt. */
    val restart: List<String> = listOf(
        "Welcome back. Your progress didn't disappear — let's add to it.",
        "Life happens. One small habit today restarts the climb.",
        "No catching up needed. Just begin again.",
    )
}
