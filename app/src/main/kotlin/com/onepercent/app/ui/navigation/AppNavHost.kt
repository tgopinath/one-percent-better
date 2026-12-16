package com.onepercent.app.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.onepercent.app.ui.app.AppViewModel
import com.onepercent.app.ui.app.Session
import com.onepercent.app.ui.screens.challenges.ChallengeDetailScreen
import com.onepercent.app.ui.screens.challenges.ChallengeHistoryScreen
import com.onepercent.app.ui.screens.challenges.ChallengeTodayScreen
import com.onepercent.app.ui.screens.discover.ArticleScreen
import com.onepercent.app.ui.screens.discover.DiscoverScreen
import com.onepercent.app.ui.screens.entry.AuthResult
import com.onepercent.app.ui.screens.entry.ForgotPasswordScreen
import com.onepercent.app.ui.screens.entry.LoginScreen
import com.onepercent.app.ui.screens.entry.RegisterScreen
import com.onepercent.app.ui.screens.entry.SplashScreen
import com.onepercent.app.ui.screens.entry.WelcomeScreen
import com.onepercent.app.ui.screens.habits.HabitDetailScreen
import com.onepercent.app.ui.screens.habits.HabitEditScreen
import com.onepercent.app.ui.screens.habits.HabitHistoryScreen
import com.onepercent.app.ui.screens.habits.HabitListScreen
import com.onepercent.app.ui.screens.home.HomeScreen
import com.onepercent.app.ui.screens.journal.JournalDetailScreen
import com.onepercent.app.ui.screens.journal.JournalEditScreen
import com.onepercent.app.ui.screens.journal.JournalListScreen
import com.onepercent.app.ui.screens.journal.MoodTrackerScreen
import com.onepercent.app.ui.screens.onboarding.CommitmentScreen
import com.onepercent.app.ui.screens.onboarding.FirstHabitsScreen
import com.onepercent.app.ui.screens.onboarding.GoalsScreen
import com.onepercent.app.ui.screens.onboarding.LifestyleScreen
import com.onepercent.app.ui.screens.onboarding.OnboardingViewModel
import com.onepercent.app.ui.screens.profile.EditProfileScreen
import com.onepercent.app.ui.screens.profile.HelpScreen
import com.onepercent.app.ui.screens.profile.NotificationCenterScreen
import com.onepercent.app.ui.screens.profile.NotificationSettingsScreen
import com.onepercent.app.ui.screens.profile.PaymentConfirmScreen
import com.onepercent.app.ui.screens.profile.PlansScreen
import com.onepercent.app.ui.screens.profile.PrivacyScreen
import com.onepercent.app.ui.screens.profile.ProfileScreen
import com.onepercent.app.ui.screens.profile.SettingsScreen
import com.onepercent.app.ui.screens.progress.AchievementsScreen
import com.onepercent.app.ui.screens.progress.InsightsScreen
import com.onepercent.app.ui.screens.progress.MonthlyAnalyticsScreen
import com.onepercent.app.ui.screens.progress.ProgressScreen
import com.onepercent.app.ui.screens.progress.WeeklyAnalyticsScreen
import com.onepercent.app.ui.screens.shields.ShieldsScreen
import com.onepercent.app.ui.screens.avatar.AvatarScreen
import com.onepercent.app.ui.screens.coach.CoachScreen
import com.onepercent.app.ui.screens.coach.LessonScreen
import com.onepercent.app.ui.screens.timer.HabitTimerScreen
import com.onepercent.app.ui.screens.social.FriendProfileScreen
import com.onepercent.app.ui.screens.social.FriendsScreen
import com.onepercent.app.ui.screens.social.GroupsScreen
import com.onepercent.app.ui.screens.social.LeaderboardScreen

private fun NavHostController.goTab(tab: Tab) = navigate(tab.route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

private fun NavHostController.resetTo(route: Any) = navigate(route) {
    popUpTo(0) { inclusive = true }
    launchSingleTop = true
}

/** Maps a notification / in-app target string to a destination. */
fun NavHostController.openTarget(target: String) {
    when {
        target == "home" -> goTab(Tab.HOME)
        target == "progress" -> goTab(Tab.PROGRESS)
        target == "journal" -> navigate(JournalEditRoute())
        target == "achievements" -> navigate(AchievementsRoute)
        target == "friends" -> navigate(FriendsRoute)
        target == "shields" -> navigate(ShieldsRoute)
        target == "avatar" -> navigate(AvatarRoute)
        target == "coach" -> navigate(CoachRoute)
        target.startsWith("timer:") -> navigate(HabitTimerRoute(target.removePrefix("timer:")))
        target.startsWith("habit:") -> navigate(HabitDetailRoute(target.removePrefix("habit:")))
    }
}

@Composable
fun AppNavHost(app: AppViewModel, pendingTarget: String?, onTargetHandled: () -> Unit) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val currentTab = Tab.entries.firstOrNull { t -> entry?.destination?.hasRoute(t.route::class) == true }
    val unread by app.unread.collectAsStateWithLifecycle()

    LaunchedEffect(pendingTarget, entry?.destination?.hasRoute(HomeRoute::class)) {
        if (pendingTarget != null && app.session.value == Session.READY && entry != null && entry?.destination?.hasRoute(SplashRoute::class) == false) {
            nav.openTarget(pendingTarget); onTargetHandled()
        }
    }

    Scaffold(
        bottomBar = { if (currentTab != null) OnePercentBottomBar(currentTab) { nav.goTab(it) } },
        contentWindowInsets = WindowInsets(0),
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        val tabPad = PaddingValues(bottom = pad.calculateBottomPadding())
        val back: () -> Unit = { nav.popBackStack() }
        val afterAuth: (AuthResult) -> Unit = { r -> nav.resetTo(if (r == AuthResult.RETURNING) HomeRoute else OnboardingGraph) }
        NavHost(
            nav, startDestination = SplashRoute, modifier = Modifier,
            enterTransition = { if (isTab(targetState)) fadeIn() else slideInHorizontally { it / 4 } + fadeIn() },
            exitTransition = { fadeOut() },
            popEnterTransition = { fadeIn() },
            popExitTransition = { if (isTab(initialState)) fadeOut() else slideOutHorizontally { it / 4 } + fadeOut() },
        ) {
            composable<SplashRoute> {
                SplashScreen(app.session) { s ->
                    nav.resetTo(when (s) { Session.READY -> HomeRoute; Session.ONBOARDING -> OnboardingGraph; else -> WelcomeRoute })
                }
            }
            composable<WelcomeRoute> { WelcomeScreen({ nav.navigate(RegisterRoute) }, { nav.navigate(LoginRoute) }) }
            composable<RegisterRoute> { RegisterScreen(back, { nav.navigate(LoginRoute) { popUpTo(WelcomeRoute) } }, afterAuth) }
            composable<LoginRoute> { LoginScreen(back, { nav.navigate(ForgotPasswordRoute) }, { nav.navigate(RegisterRoute) { popUpTo(WelcomeRoute) } }, afterAuth) }
            composable<ForgotPasswordRoute> { ForgotPasswordScreen(back) }

            navigation<OnboardingGraph>(startDestination = GoalsRoute) {
                composable<GoalsRoute> { e -> GoalsScreen(onboardingVm(nav, e)) { nav.navigate(LifestyleRoute) } }
                composable<LifestyleRoute> { e -> LifestyleScreen(onboardingVm(nav, e), back) { nav.navigate(CommitmentRoute) } }
                composable<CommitmentRoute> { e -> CommitmentScreen(onboardingVm(nav, e), back) { nav.navigate(FirstHabitsRoute) } }
                composable<FirstHabitsRoute> { e -> FirstHabitsScreen(onboardingVm(nav, e), back) { nav.resetTo(HomeRoute) } }
            }

            composable<HomeRoute> {
                HomeScreen(
                    unread = unread,
                    onAddHabit = { nav.navigate(HabitEditRoute()) },
                    onOpenHabit = { nav.navigate(HabitDetailRoute(it)) },
                    onJournal = { nav.navigate(JournalListRoute) },
                    onChallenge = { nav.navigate(ChallengeTodayRoute) },
                    onProgress = { nav.goTab(Tab.PROGRESS) },
                    onNotifications = { nav.navigate(NotificationsRoute) },
                    onProfile = { nav.goTab(Tab.PROFILE) },
                    contentPadding = tabPad,
                    onShields = { nav.navigate(ShieldsRoute) },
                    onTimer = { nav.navigate(HabitTimerRoute(it)) },
                )
            }
            composable<HabitsRoute> {
                HabitListScreen(
                    onAdd = { nav.navigate(HabitEditRoute()) },
                    onTemplate = { nav.navigate(HabitEditRoute(templateId = it)) },
                    onOpen = { nav.navigate(HabitDetailRoute(it)) },
                    onPremium = { nav.navigate(PlansRoute) },
                    contentPadding = tabPad,
                )
            }
            composable<DiscoverRoute> { DiscoverScreen({ nav.navigate(ArticleRoute(it)) }, tabPad, onCoaching = { nav.navigate(CoachRoute) }) }
            composable<ProgressRoute> {
                ProgressScreen(
                    onWeekly = { nav.navigate(WeeklyRoute) }, onMonthly = { nav.navigate(MonthlyRoute) },
                    onAchievements = { nav.navigate(AchievementsRoute) }, onInsights = { nav.navigate(InsightsRoute) },
                    onLeaderboard = { nav.navigate(LeaderboardRoute) }, onPremium = { nav.navigate(PlansRoute) }, contentPadding = tabPad,
                )
            }
            composable<ProfileRoute> {
                ProfileScreen(
                    onEdit = { nav.navigate(EditProfileRoute) }, onSettings = { nav.navigate(SettingsRoute) },
                    onAchievements = { nav.navigate(AchievementsRoute) }, onPlans = { nav.navigate(PlansRoute) },
                    onFriends = { nav.navigate(FriendsRoute) }, onHelp = { nav.navigate(HelpRoute) }, contentPadding = tabPad,
                    onShields = { nav.navigate(ShieldsRoute) },
                    onAvatar = { nav.navigate(AvatarRoute) },
                )
            }

            composable<HabitEditRoute> { HabitEditScreen(back) }
            composable<HabitDetailRoute> { e ->
                val id = e.toRoute<HabitDetailRoute>().habitId
                HabitDetailScreen(back, { nav.navigate(HabitEditRoute(habitId = id)) }, { nav.navigate(HabitHistoryRoute(id)) }, { nav.navigate(HabitTimerRoute(id)) })
            }
            composable<HabitHistoryRoute> { HabitHistoryScreen(back) }
            composable<HabitTimerRoute> { HabitTimerScreen(back) }
            composable<AvatarRoute> { AvatarScreen(back) }
            composable<CoachRoute> { CoachScreen(back, { c, i -> nav.navigate(LessonRoute(c, i)) }) }
            composable<LessonRoute> { LessonScreen(back) }

            composable<ChallengeTodayRoute> { ChallengeTodayScreen(back, { nav.navigate(ChallengeDetailRoute(it)) }, { nav.navigate(ChallengeHistoryRoute) }, { nav.navigate(PlansRoute) }) }
            composable<ChallengeDetailRoute> { ChallengeDetailScreen(back) }
            composable<ChallengeHistoryRoute> { ChallengeHistoryScreen(back) }

            composable<JournalListRoute> { JournalListScreen(back, { nav.navigate(JournalEditRoute(it)) }, { nav.navigate(JournalDetailRoute(it)) }, { nav.navigate(MoodRoute) }) }
            composable<JournalEditRoute> { JournalEditScreen(back) }
            composable<JournalDetailRoute> { JournalDetailScreen(back, { nav.navigate(JournalEditRoute(it)) }) }
            composable<MoodRoute> { MoodTrackerScreen(back, { nav.navigate(JournalEditRoute()) }, { nav.navigate(PlansRoute) }) }

            composable<ArticleRoute> { ArticleScreen(back, { nav.navigate(HabitEditRoute(templateId = it)) }, { nav.navigate(PlansRoute) }) }

            composable<WeeklyRoute> { WeeklyAnalyticsScreen(back) }
            composable<MonthlyRoute> { MonthlyAnalyticsScreen(back) }
            composable<AchievementsRoute> { AchievementsScreen(back) }
            composable<InsightsRoute> { InsightsScreen(back) }

            composable<FriendsRoute> { FriendsScreen(back, { nav.navigate(FriendProfileRoute(it)) }, { nav.navigate(GroupsRoute) }, { nav.navigate(LeaderboardRoute) }) }
            composable<FriendProfileRoute> { FriendProfileScreen(back) }
            composable<GroupsRoute> { GroupsScreen(back) }
            composable<LeaderboardRoute> { LeaderboardScreen(back) }

            composable<ShieldsRoute> { ShieldsScreen(back) }
            composable<NotificationsRoute> { NotificationCenterScreen(back, onTarget = { nav.openTarget(it) }) }

            composable<EditProfileRoute> { EditProfileScreen(back) }
            composable<SettingsRoute> {
                SettingsScreen(
                    back, { nav.navigate(NotificationSettingsRoute) }, { nav.navigate(PrivacyRoute) }, { nav.navigate(PlansRoute) },
                    { nav.navigate(HelpRoute) }, { nav.navigate(EditProfileRoute) }, { nav.resetTo(WelcomeRoute) },
                )
            }
            composable<NotificationSettingsRoute> { NotificationSettingsScreen(back) }
            composable<PrivacyRoute> { PrivacyScreen(back) }
            composable<PlansRoute> { PlansScreen(back, onPurchased = { plan -> nav.navigate(PaymentConfirmRoute(plan.name)) { popUpTo(PlansRoute) { inclusive = true } } }) }
            composable<PaymentConfirmRoute> { e -> PaymentConfirmScreen(e.toRoute<PaymentConfirmRoute>().plan) { nav.popBackStack() } }
            composable<HelpRoute> { HelpScreen(back) }
        }
    }
}

private fun isTab(e: NavBackStackEntry) = Tab.entries.any { e.destination.hasRoute(it.route::class) }

@Composable
private fun onboardingVm(nav: NavHostController, e: NavBackStackEntry): OnboardingViewModel {
    val parent = remember(e) { nav.getBackStackEntry(OnboardingGraph) }
    return hiltViewModel(parent)
}
