package com.onepercent.domain.content

import com.onepercent.domain.model.Difficulty
import com.onepercent.domain.model.Frequency
import com.onepercent.domain.model.Goal
import com.onepercent.domain.model.HabitCategory
import com.onepercent.domain.model.HabitCategory.*
import java.time.DayOfWeek
import java.time.LocalTime

data class HabitTemplate(
    val id: String,
    val title: String,
    val description: String,
    val category: HabitCategory,
    val icon: String,
    val difficulty: Difficulty,
    val goals: Set<Goal>,
    val frequency: Frequency = Frequency.Daily,
    val suggestedTime: LocalTime? = null,
    val premium: Boolean = false,
)

/** Colors offered in the habit editor (ARGB). */
object HabitColors {
    val all: List<Long> = listOf(
        0xFF6C63FF, 0xFFA78BFA, 0xFF20B486, 0xFF3BA7F5,
        0xFFF5A623, 0xFFEF5350, 0xFFEC6FAE, 0xFF14B8A6,
    )
}

/** Icon keys the app maps to vector icons. */
object HabitIcons {
    val all: List<String> = listOf(
        "water", "book", "run", "dumbbell", "meditate", "sun", "bed", "apple",
        "no_phone", "wallet", "heart", "pen", "brain", "walk", "code", "music",
        "plant", "clock", "target", "call", "smile", "language", "stretch", "savings", "checklist",
    )
}

object HabitTemplates {
    private val weekdays = Frequency.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY))

    val all: List<HabitTemplate> = listOf(
        HabitTemplate("wake_6", "Wake up at 6 AM", "Start the day before it starts you.", LIFESTYLE, "sun", Difficulty.HARD, setOf(Goal.DISCIPLINE, Goal.LIFESTYLE), suggestedTime = LocalTime.of(6, 0)),
        HabitTemplate("read_10", "Read 10 pages", "Ten pages a day is about a book a month.", LEARNING, "book", Difficulty.EASY, setOf(Goal.SKILLS, Goal.MENTAL_HEALTH), suggestedTime = LocalTime.of(21, 0)),
        HabitTemplate("exercise_30", "Exercise 30 minutes", "Any movement that raises your heart rate counts.", FITNESS, "dumbbell", Difficulty.HARD, setOf(Goal.FITNESS), Frequency.TimesPerWeek(4), LocalTime.of(7, 0)),
        HabitTemplate("water_2l", "Drink 2 litres of water", "Keep a bottle in sight and refill it twice.", HEALTH, "water", Difficulty.EASY, setOf(Goal.FITNESS, Goal.LIFESTYLE), suggestedTime = LocalTime.of(10, 0)),
        HabitTemplate("meditate_10", "Meditate 10 minutes", "Sit, breathe, notice. That's the whole practice.", MINDFULNESS, "meditate", Difficulty.MEDIUM, setOf(Goal.MENTAL_HEALTH, Goal.DISCIPLINE), suggestedTime = LocalTime.of(7, 30)),
        HabitTemplate("learn_new", "Learn something new", "One article, lesson or video that teaches you something.", LEARNING, "brain", Difficulty.EASY, setOf(Goal.SKILLS)),
        HabitTemplate("no_junk", "Avoid junk food", "Choose a whole-food option at every meal.", HEALTH, "apple", Difficulty.MEDIUM, setOf(Goal.FITNESS, Goal.LIFESTYLE)),
        HabitTemplate("walk_10", "Walk for 10 minutes", "A short walk after a meal does wonders.", FITNESS, "walk", Difficulty.EASY, setOf(Goal.FITNESS, Goal.MENTAL_HEALTH), suggestedTime = LocalTime.of(13, 30)),
        HabitTemplate("stretch_5", "Stretch for 5 minutes", "Loosen your neck, back and hips.", FITNESS, "stretch", Difficulty.EASY, setOf(Goal.FITNESS, Goal.LIFESTYLE), suggestedTime = LocalTime.of(7, 0)),
        HabitTemplate("plan_day", "Plan tomorrow tonight", "Write your top three tasks before bed.", PRODUCTIVITY, "target", Difficulty.EASY, setOf(Goal.PRODUCTIVITY, Goal.DISCIPLINE), suggestedTime = LocalTime.of(21, 30)),
        HabitTemplate("deep_work", "One hour of deep work", "Phone away, one task, one hour.", PRODUCTIVITY, "clock", Difficulty.HARD, setOf(Goal.PRODUCTIVITY), weekdays, LocalTime.of(9, 30)),
        HabitTemplate("no_phone_am", "No phone for the first 30 minutes", "Own your morning before the feed does.", MINDFULNESS, "no_phone", Difficulty.MEDIUM, setOf(Goal.DISCIPLINE, Goal.MENTAL_HEALTH)),
        HabitTemplate("track_spend", "Track today's spending", "Log every purchase, however small.", FINANCE, "wallet", Difficulty.EASY, setOf(Goal.FINANCE), suggestedTime = LocalTime.of(20, 30)),
        HabitTemplate("save_daily", "Save a small amount", "Move a fixed small sum to savings.", FINANCE, "savings", Difficulty.EASY, setOf(Goal.FINANCE), weekdays),
        HabitTemplate("no_impulse", "No impulse purchases", "Wait 24 hours before buying anything non-essential.", FINANCE, "wallet", Difficulty.MEDIUM, setOf(Goal.FINANCE, Goal.DISCIPLINE)),
        HabitTemplate("call_loved", "Call someone you care about", "A five-minute call keeps people close.", RELATIONSHIPS, "call", Difficulty.EASY, setOf(Goal.RELATIONSHIPS), Frequency.TimesPerWeek(3)),
        HabitTemplate("gratitude_3", "Write 3 things you're grateful for", "Short and specific works best.", MINDFULNESS, "pen", Difficulty.EASY, setOf(Goal.MENTAL_HEALTH, Goal.RELATIONSHIPS), suggestedTime = LocalTime.of(22, 0)),
        HabitTemplate("kind_act", "Do one kind thing", "Hold a door, send a thank-you, help without being asked.", RELATIONSHIPS, "heart", Difficulty.EASY, setOf(Goal.RELATIONSHIPS)),
        HabitTemplate("sleep_by_11", "In bed by 11 PM", "Protect your sleep; tomorrow depends on it.", HEALTH, "bed", Difficulty.MEDIUM, setOf(Goal.LIFESTYLE, Goal.MENTAL_HEALTH), suggestedTime = LocalTime.of(22, 30)),
        HabitTemplate("journal_5", "Journal for 5 minutes", "Write whatever is on your mind.", PERSONAL_DEVELOPMENT, "pen", Difficulty.EASY, setOf(Goal.MENTAL_HEALTH, Goal.DISCIPLINE), suggestedTime = LocalTime.of(21, 45)),
        HabitTemplate("words_5", "Learn 5 new words", "In any language you're learning, or your own.", LEARNING, "language", Difficulty.EASY, setOf(Goal.SKILLS)),
        HabitTemplate("practice_skill", "Practice a skill for 20 minutes", "Music, code, drawing — deliberate practice.", PERSONAL_DEVELOPMENT, "code", Difficulty.MEDIUM, setOf(Goal.SKILLS, Goal.DISCIPLINE), weekdays),
        HabitTemplate("tidy_10", "Tidy up for 10 minutes", "A calm space makes a calm mind.", LIFESTYLE, "plant", Difficulty.EASY, setOf(Goal.LIFESTYLE, Goal.PRODUCTIVITY)),
        HabitTemplate("pushups_20", "20 push-ups", "Split them into sets if you need to.", FITNESS, "dumbbell", Difficulty.MEDIUM, setOf(Goal.FITNESS, Goal.DISCIPLINE)),
        // Premium (exclusive) templates
        HabitTemplate("cold_shower", "Finish with a cold shower", "30 seconds of cold to build resilience.", HEALTH, "water", Difficulty.HARD, setOf(Goal.DISCIPLINE), premium = true),
        HabitTemplate("weekly_review", "Weekly review", "Review wins, misses and next week's plan.", PRODUCTIVITY, "checklist", Difficulty.MEDIUM, setOf(Goal.PRODUCTIVITY), Frequency.Weekdays(setOf(DayOfWeek.SUNDAY)), LocalTime.of(18, 0), premium = true),
        HabitTemplate("budget_check", "Weekly budget check-in", "Compare spending to plan and adjust.", FINANCE, "savings", Difficulty.MEDIUM, setOf(Goal.FINANCE), Frequency.Weekdays(setOf(DayOfWeek.SATURDAY)), premium = true),
        HabitTemplate("digital_sunset", "Digital sunset at 9 PM", "Screens off an hour before bed.", MINDFULNESS, "no_phone", Difficulty.HARD, setOf(Goal.MENTAL_HEALTH, Goal.LIFESTYLE), suggestedTime = LocalTime.of(21, 0), premium = true),
        HabitTemplate("breathwork", "Box breathing, 4 rounds", "In 4, hold 4, out 4, hold 4.", MINDFULNESS, "meditate", Difficulty.EASY, setOf(Goal.MENTAL_HEALTH), premium = true),
        HabitTemplate("date_night", "Quality time, no phones", "One evening a week, fully present.", RELATIONSHIPS, "heart", Difficulty.EASY, setOf(Goal.RELATIONSHIPS), Frequency.TimesPerWeek(1), premium = true),
    )

    fun byId(id: String) = all.firstOrNull { it.id == id }
}
