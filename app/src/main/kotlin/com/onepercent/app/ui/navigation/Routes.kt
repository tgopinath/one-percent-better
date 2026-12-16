package com.onepercent.app.ui.navigation

import kotlinx.serialization.Serializable

@Serializable data object SplashRoute
@Serializable data object WelcomeRoute
@Serializable data object RegisterRoute
@Serializable data object LoginRoute
@Serializable data object ForgotPasswordRoute

@Serializable data object OnboardingGraph
@Serializable data object GoalsRoute
@Serializable data object LifestyleRoute
@Serializable data object CommitmentRoute
@Serializable data object FirstHabitsRoute

// Bottom tabs
@Serializable data object HomeRoute
@Serializable data object HabitsRoute
@Serializable data object DiscoverRoute
@Serializable data object ProgressRoute
@Serializable data object ProfileRoute

@Serializable data class HabitEditRoute(val habitId: String? = null, val templateId: String? = null)
@Serializable data class HabitDetailRoute(val habitId: String)
@Serializable data class HabitHistoryRoute(val habitId: String)
@Serializable data class HabitTimerRoute(val habitId: String)

@Serializable data object AvatarRoute
@Serializable data object CoachRoute
@Serializable data class LessonRoute(val courseId: String, val index: Int)

@Serializable data object ChallengeTodayRoute
@Serializable data class ChallengeDetailRoute(val challengeId: String)
@Serializable data object ChallengeHistoryRoute

@Serializable data object JournalListRoute
@Serializable data class JournalEditRoute(val date: String? = null)
@Serializable data class JournalDetailRoute(val entryId: String)
@Serializable data object MoodRoute

@Serializable data class ArticleRoute(val articleId: String)

@Serializable data object WeeklyRoute
@Serializable data object MonthlyRoute
@Serializable data object AchievementsRoute
@Serializable data object InsightsRoute

@Serializable data object LeaderboardRoute
@Serializable data object FriendsRoute
@Serializable data class FriendProfileRoute(val uid: String)
@Serializable data object GroupsRoute

@Serializable data object NotificationsRoute

@Serializable data object ShieldsRoute

@Serializable data object EditProfileRoute
@Serializable data object SettingsRoute
@Serializable data object NotificationSettingsRoute
@Serializable data object PrivacyRoute
@Serializable data object PlansRoute
@Serializable data class PaymentConfirmRoute(val plan: String)
@Serializable data object HelpRoute
