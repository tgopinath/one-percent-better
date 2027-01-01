package com.onepercent.app.ui.common

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.onepercent.domain.content.DiscoverSection
import com.onepercent.domain.logic.Achievement
import com.onepercent.domain.model.ChallengeCategory
import com.onepercent.domain.model.HabitCategory
import com.onepercent.domain.model.Mood
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

fun habitIcon(key: String): ImageVector = when (key) {
    "water" -> Icons.Rounded.WaterDrop
    "book" -> Icons.Rounded.MenuBook
    "run" -> Icons.Rounded.DirectionsRun
    "dumbbell" -> Icons.Rounded.FitnessCenter
    "meditate" -> Icons.Rounded.SelfImprovement
    "sun" -> Icons.Rounded.WbSunny
    "bed" -> Icons.Rounded.Bedtime
    "apple" -> Icons.Rounded.Restaurant
    "no_phone" -> Icons.Rounded.PhonelinkOff
    "wallet" -> Icons.Rounded.AccountBalanceWallet
    "heart" -> Icons.Rounded.Favorite
    "pen" -> Icons.Rounded.EditNote
    "brain" -> Icons.Rounded.Psychology
    "walk" -> Icons.Rounded.DirectionsWalk
    "code" -> Icons.Rounded.Code
    "music" -> Icons.Rounded.MusicNote
    "plant" -> Icons.Rounded.Spa
    "clock" -> Icons.Rounded.Timer
    "target" -> Icons.Rounded.TrackChanges
    "call" -> Icons.Rounded.Call
    "smile" -> Icons.Rounded.SentimentSatisfied
    "language" -> Icons.Rounded.Translate
    "stretch" -> Icons.Rounded.AccessibilityNew
    "savings" -> Icons.Rounded.Savings
    "checklist" -> Icons.Rounded.Checklist
    else -> Icons.Rounded.AutoAwesome
}

fun achievementIcon(key: String): ImageVector = when (key) {
    "footprint" -> Icons.Rounded.DirectionsWalk
    "flame" -> Icons.Rounded.LocalFireDepartment
    "shield" -> Icons.Rounded.Shield
    "calendar" -> Icons.Rounded.CalendarMonth
    "crown" -> Icons.Rounded.WorkspacePremium
    "sunrise" -> Icons.Rounded.WbTwilight
    "book" -> Icons.Rounded.MenuBook
    "dumbbell" -> Icons.Rounded.FitnessCenter
    "lotus" -> Icons.Rounded.SelfImprovement
    "hundred" -> Icons.Rounded.Verified
    "feather" -> Icons.Rounded.HistoryEdu
    "target" -> Icons.Rounded.TrackChanges
    "star" -> Icons.Rounded.Star
    else -> Icons.Rounded.EmojiEvents
}

fun tierColor(t: Achievement.Tier): Color = when (t) {
    Achievement.Tier.BRONZE -> Color(0xFFE0915A)
    Achievement.Tier.SILVER -> Color(0xFF6C63FF)
    Achievement.Tier.GOLD -> Color(0xFFF5A623)
}

fun categoryEmoji(c: HabitCategory): String = when (c) {
    HabitCategory.HEALTH -> "💧"
    HabitCategory.FITNESS -> "💪"
    HabitCategory.LEARNING -> "📚"
    HabitCategory.PRODUCTIVITY -> "🎯"
    HabitCategory.MINDFULNESS -> "🧘"
    HabitCategory.FINANCE -> "💰"
    HabitCategory.RELATIONSHIPS -> "❤️"
    HabitCategory.LIFESTYLE -> "🌿"
    HabitCategory.PERSONAL_DEVELOPMENT -> "🌱"
}

fun challengeIcon(c: ChallengeCategory): ImageVector = when (c) {
    ChallengeCategory.PHYSICAL -> Icons.Rounded.FitnessCenter
    ChallengeCategory.MENTAL -> Icons.Rounded.SelfImprovement
    ChallengeCategory.LEARNING -> Icons.Rounded.School
    ChallengeCategory.PRODUCTIVITY -> Icons.Rounded.TrackChanges
    ChallengeCategory.LIFESTYLE -> Icons.Rounded.Spa
    ChallengeCategory.SOCIAL -> Icons.Rounded.Groups
}

fun sectionIcon(s: DiscoverSection): ImageVector = when (s) {
    DiscoverSection.DAILY_HABITS -> Icons.Rounded.Repeat
    DiscoverSection.PRODUCTIVITY -> Icons.Rounded.Bolt
    DiscoverSection.FITNESS -> Icons.Rounded.FitnessCenter
    DiscoverSection.WELLNESS -> Icons.Rounded.SelfImprovement
    DiscoverSection.LEARNING -> Icons.Rounded.School
    DiscoverSection.FINANCE -> Icons.Rounded.Savings
    DiscoverSection.DISCIPLINE -> Icons.Rounded.Shield
    DiscoverSection.STORIES -> Icons.Rounded.AutoStories
}

fun moodColor(m: Mood): Color = when (m) {
    Mood.EXCELLENT -> Color(0xFF20B486)
    Mood.GOOD -> Color(0xFF7BC67E)
    Mood.NORMAL -> Color(0xFFA78BFA)
    Mood.LOW -> Color(0xFFF5A623)
    Mood.DIFFICULT -> Color(0xFFEF5350)
}

private val timeFmt: DateTimeFormatter get() = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
private val dateFmt: DateTimeFormatter get() = DateTimeFormatter.ofPattern("EEEE, d MMMM")
private val shortDateFmt: DateTimeFormatter get() = DateTimeFormatter.ofPattern("d MMM yyyy")

fun LocalTime.pretty(): String = format(timeFmt)
fun LocalDate.pretty(): String = format(dateFmt)
fun LocalDate.short(): String = format(shortDateFmt)

fun greeting(t: LocalTime): String = when (t.hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    else -> "Good evening"
}
