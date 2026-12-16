package com.onepercent.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.onepercent.designsystem.theme.Accent
import com.onepercent.designsystem.theme.ThemeMode
import com.onepercent.domain.logic.AvatarRules
import com.onepercent.domain.logic.Gear
import com.onepercent.domain.logic.PetColor
import com.onepercent.domain.logic.SkinTone
import com.onepercent.domain.logic.TimerSession
import com.onepercent.domain.model.Entitlement
import com.onepercent.domain.model.Goal
import com.onepercent.domain.model.Plan
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore("settings")

enum class NudgeFrequency(val label: String, val description: String) {
    MINIMAL("Minimal", "Habit reminders only"),
    BALANCED("Balanced", "Reminders + a morning and evening nudge"),
    MORE("More support", "Reminders + morning, afternoon and evening nudges"),
}

data class NotificationPrefs(
    val enabled: Boolean = true,
    val habitReminders: Boolean = true,
    val morning: Boolean = true,
    val afternoon: Boolean = true,
    val evening: Boolean = true,
    val streaks: Boolean = true,
    val social: Boolean = true,
    val frequency: NudgeFrequency = NudgeFrequency.BALANCED,
    val morningTime: LocalTime = LocalTime.of(8, 0),
    val afternoonTime: LocalTime = LocalTime.of(14, 0),
    val eveningTime: LocalTime = LocalTime.of(20, 30),
    val quietStart: LocalTime = LocalTime.of(22, 30),
    val quietEnd: LocalTime = LocalTime.of(7, 0),
) {
    fun isQuiet(t: LocalTime): Boolean =
        if (quietStart <= quietEnd) t >= quietStart && t < quietEnd else t >= quietStart || t < quietEnd
}

data class PrivacyPrefs(
    val profileVisible: Boolean = false,
    val shareStreak: Boolean = false,
    val shareXp: Boolean = false,
    val shareAchievements: Boolean = false,
)

data class Settings(
    val onboardingDone: Boolean = false,
    val goals: Set<Goal> = emptySet(),
    val currentHabits: String = "",
    val minutesPerDay: Int = 15,
    val biggestChallenge: String = "",
    val commitment: Int = 3,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accent: Accent = Accent.VIOLET,
    val notifications: NotificationPrefs = NotificationPrefs(),
    val privacy: PrivacyPrefs = PrivacyPrefs(),
    val entitlement: Entitlement = Entitlement(),
    val debugPremium: Boolean = false,
    val pendingInvite: String? = null,
    val askedNotificationPermission: Boolean = false,
) {
    fun isPremium(now: Instant): Boolean = debugPremium || entitlement.isPremium(now)
}

/** Avatar choices (on this device). [gear] null means "auto": wear the best unlocked item per slot. */
data class AvatarPrefs(
    val skin: SkinTone = SkinTone.WARM,
    val gear: Set<Gear>? = null,
    val petColor: PetColor = PetColor.SUNNY,
    val petName: String = AvatarRules.DEFAULT_PET_NAME,
)

@Singleton
class SettingsStore @Inject constructor(@ApplicationContext private val context: Context) {
    private object K {
        val onboarding = booleanPreferencesKey("onboarding_done")
        val goals = stringSetPreferencesKey("goals")
        val currentHabits = stringPreferencesKey("current_habits")
        val minutes = intPreferencesKey("minutes_per_day")
        val challenge = stringPreferencesKey("biggest_challenge")
        val commitment = intPreferencesKey("commitment")
        val theme = stringPreferencesKey("theme")
        val accent = stringPreferencesKey("accent")
        val nEnabled = booleanPreferencesKey("n_enabled")
        val nHabit = booleanPreferencesKey("n_habit")
        val nMorning = booleanPreferencesKey("n_morning")
        val nAfternoon = booleanPreferencesKey("n_afternoon")
        val nEvening = booleanPreferencesKey("n_evening")
        val nStreak = booleanPreferencesKey("n_streak")
        val nSocial = booleanPreferencesKey("n_social")
        val nFreq = stringPreferencesKey("n_freq")
        val nMorningT = stringPreferencesKey("n_morning_t")
        val nAfternoonT = stringPreferencesKey("n_afternoon_t")
        val nEveningT = stringPreferencesKey("n_evening_t")
        val nQuietS = stringPreferencesKey("n_quiet_s")
        val nQuietE = stringPreferencesKey("n_quiet_e")
        val pVisible = booleanPreferencesKey("p_visible")
        val pStreak = booleanPreferencesKey("p_streak")
        val pXp = booleanPreferencesKey("p_xp")
        val pAch = booleanPreferencesKey("p_ach")
        val plan = stringPreferencesKey("plan")
        val planExpires = longPreferencesKey("plan_expires")
        val planVerified = booleanPreferencesKey("plan_verified")
        val debugPremium = booleanPreferencesKey("debug_premium")
        val invite = stringPreferencesKey("pending_invite")
        val askedPerm = booleanPreferencesKey("asked_perm")
        fun lastPull(collection: String) = longPreferencesKey("last_pull_$collection")
        val timer = stringPreferencesKey("timer_session")
        val avSkin = stringPreferencesKey("avatar_skin")
        val avGear = stringSetPreferencesKey("avatar_gear")
        val avCustom = booleanPreferencesKey("avatar_gear_custom")
        val petColor = stringPreferencesKey("pet_color")
        val petName = stringPreferencesKey("pet_name")
        val coachDone = stringSetPreferencesKey("coach_done")
        val ttsRate = stringPreferencesKey("tts_rate")
    }

    private fun time(s: String?, d: LocalTime) = s?.let { runCatching { LocalTime.parse(it) }.getOrNull() } ?: d

    val settings: Flow<Settings> = context.dataStore.data.map { p ->
        val defaults = NotificationPrefs()
        Settings(
            onboardingDone = p[K.onboarding] ?: false,
            goals = p[K.goals].orEmpty().mapNotNull { runCatching { Goal.valueOf(it) }.getOrNull() }.toSet(),
            currentHabits = p[K.currentHabits].orEmpty(),
            minutesPerDay = p[K.minutes] ?: 15,
            biggestChallenge = p[K.challenge].orEmpty(),
            commitment = p[K.commitment] ?: 3,
            themeMode = p[K.theme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
            accent = p[K.accent]?.let { runCatching { Accent.valueOf(it) }.getOrNull() } ?: Accent.VIOLET,
            notifications = NotificationPrefs(
                enabled = p[K.nEnabled] ?: true,
                habitReminders = p[K.nHabit] ?: true,
                morning = p[K.nMorning] ?: true,
                afternoon = p[K.nAfternoon] ?: true,
                evening = p[K.nEvening] ?: true,
                streaks = p[K.nStreak] ?: true,
                social = p[K.nSocial] ?: true,
                frequency = p[K.nFreq]?.let { runCatching { NudgeFrequency.valueOf(it) }.getOrNull() } ?: NudgeFrequency.BALANCED,
                morningTime = time(p[K.nMorningT], defaults.morningTime),
                afternoonTime = time(p[K.nAfternoonT], defaults.afternoonTime),
                eveningTime = time(p[K.nEveningT], defaults.eveningTime),
                quietStart = time(p[K.nQuietS], defaults.quietStart),
                quietEnd = time(p[K.nQuietE], defaults.quietEnd),
            ),
            privacy = PrivacyPrefs(p[K.pVisible] ?: false, p[K.pStreak] ?: false, p[K.pXp] ?: false, p[K.pAch] ?: false),
            entitlement = Entitlement(
                plan = p[K.plan]?.let { runCatching { Plan.valueOf(it) }.getOrNull() } ?: Plan.FREE,
                expiresAt = p[K.planExpires]?.takeIf { it > 0 }?.let(Instant::ofEpochMilli),
                serverVerified = p[K.planVerified] ?: false,
            ),
            debugPremium = p[K.debugPremium] ?: false,
            pendingInvite = p[K.invite],
            askedNotificationPermission = p[K.askedPerm] ?: false,
        )
    }

    suspend fun current(): Settings = settings.first()

    suspend fun saveOnboarding(goals: Set<Goal>, currentHabits: String, minutes: Int, challenge: String, morning: LocalTime) = context.dataStore.edit {
        it[K.goals] = goals.map { g -> g.name }.toSet()
        it[K.currentHabits] = currentHabits
        it[K.minutes] = minutes
        it[K.challenge] = challenge
        it[K.nMorningT] = morning.toString()
    }

    suspend fun setGoals(goals: Set<Goal>) = context.dataStore.edit { it[K.goals] = goals.map { g -> g.name }.toSet() }
    suspend fun setCommitment(n: Int) = context.dataStore.edit { it[K.commitment] = n.coerceIn(1, 10) }
    suspend fun setOnboardingDone(done: Boolean) = context.dataStore.edit { it[K.onboarding] = done }
    suspend fun setTheme(mode: ThemeMode) = context.dataStore.edit { it[K.theme] = mode.name }
    suspend fun setAccent(accent: Accent) = context.dataStore.edit { it[K.accent] = accent.name }
    suspend fun setDebugPremium(on: Boolean) = context.dataStore.edit { it[K.debugPremium] = on }
    suspend fun setAskedNotificationPermission() = context.dataStore.edit { it[K.askedPerm] = true }
    suspend fun setPendingInvite(code: String?) = context.dataStore.edit { if (code == null) it.remove(K.invite) else it[K.invite] = code }

    suspend fun updateNotifications(transform: (NotificationPrefs) -> NotificationPrefs) {
        val n = transform(current().notifications)
        context.dataStore.edit {
            it[K.nEnabled] = n.enabled; it[K.nHabit] = n.habitReminders; it[K.nMorning] = n.morning
            it[K.nAfternoon] = n.afternoon; it[K.nEvening] = n.evening; it[K.nStreak] = n.streaks; it[K.nSocial] = n.social
            it[K.nFreq] = n.frequency.name; it[K.nMorningT] = n.morningTime.toString(); it[K.nAfternoonT] = n.afternoonTime.toString()
            it[K.nEveningT] = n.eveningTime.toString(); it[K.nQuietS] = n.quietStart.toString(); it[K.nQuietE] = n.quietEnd.toString()
        }
    }

    suspend fun updatePrivacy(transform: (PrivacyPrefs) -> PrivacyPrefs) {
        val p = transform(current().privacy)
        context.dataStore.edit { it[K.pVisible] = p.profileVisible; it[K.pStreak] = p.shareStreak; it[K.pXp] = p.shareXp; it[K.pAch] = p.shareAchievements }
    }

    suspend fun setEntitlement(e: Entitlement) = context.dataStore.edit {
        it[K.plan] = e.plan.name
        it[K.planExpires] = e.expiresAt?.toEpochMilli() ?: 0L
        it[K.planVerified] = e.serverVerified
    }

    suspend fun lastPull(collection: String): Long = context.dataStore.data.first()[K.lastPull(collection)] ?: 0L
    suspend fun setLastPull(collection: String, at: Long) = context.dataStore.edit { it[K.lastPull(collection)] = at }

    // ---------- Habit timer (one at a time) ----------

    val timerSession: Flow<TimerSession?> = context.dataStore.data.map { TimerSession.decode(it[K.timer]) }

    suspend fun setTimerSession(s: TimerSession?) = context.dataStore.edit { if (s == null) it.remove(K.timer) else it[K.timer] = s.encode() }

    // ---------- Avatar & companion ----------

    val avatar: Flow<AvatarPrefs> = context.dataStore.data.map { p ->
        AvatarPrefs(
            skin = p[K.avSkin]?.let { runCatching { SkinTone.valueOf(it) }.getOrNull() } ?: SkinTone.WARM,
            gear = if (p[K.avCustom] == true) p[K.avGear].orEmpty().mapNotNull { runCatching { Gear.valueOf(it) }.getOrNull() }.toSet() else null,
            petColor = p[K.petColor]?.let { runCatching { PetColor.valueOf(it) }.getOrNull() } ?: PetColor.SUNNY,
            petName = p[K.petName] ?: AvatarRules.DEFAULT_PET_NAME,
        )
    }

    suspend fun setSkin(skin: SkinTone) = context.dataStore.edit { it[K.avSkin] = skin.name }
    suspend fun setGear(gear: Set<Gear>?) = context.dataStore.edit {
        if (gear == null) { it.remove(K.avGear); it[K.avCustom] = false } else { it[K.avGear] = gear.map { g -> g.name }.toSet(); it[K.avCustom] = true }
    }
    suspend fun setPetColor(c: PetColor) = context.dataStore.edit { it[K.petColor] = c.name }
    suspend fun setPetName(name: String) = context.dataStore.edit { it[K.petName] = AvatarRules.cleanPetName(name) }

    // ---------- Guided coaching ----------

    /** Finished lessons as `courseId|index|date` rows (see CoachingProgress). */
    val coachDone: Flow<Set<String>> = context.dataStore.data.map { it[K.coachDone].orEmpty() }
    suspend fun addCoachDone(row: String) = context.dataStore.edit { it[K.coachDone] = it[K.coachDone].orEmpty() + row }
    suspend fun resetCoach(courseId: String) = context.dataStore.edit { p -> p[K.coachDone] = p[K.coachDone].orEmpty().filterNot { it.startsWith("$courseId|") }.toSet() }

    val ttsRate: Flow<Float> = context.dataStore.data.map { it[K.ttsRate]?.toFloatOrNull() ?: 1f }
    suspend fun setTtsRate(rate: Float) = context.dataStore.edit { it[K.ttsRate] = rate.coerceIn(0.5f, 2f).toString() }

    suspend fun clearAll() = context.dataStore.edit { it.clear() }
}
