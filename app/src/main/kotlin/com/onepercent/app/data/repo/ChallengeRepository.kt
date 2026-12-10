package com.onepercent.app.data.repo

import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.local.AppDatabase
import com.onepercent.app.data.local.CustomChallengeEntity
import com.onepercent.app.data.local.UserChallengeEntity
import com.onepercent.app.data.local.XpEventEntity
import com.onepercent.app.data.prefs.SettingsStore
import com.onepercent.app.data.sync.SyncScheduler
import com.onepercent.domain.content.ChallengeCatalog
import com.onepercent.domain.content.ThemedChallenges
import com.onepercent.domain.logic.ChallengeSelector
import com.onepercent.domain.logic.XpRules
import com.onepercent.domain.model.Challenge
import com.onepercent.domain.model.ChallengeCategory
import com.onepercent.domain.model.ChallengeStatus
import com.onepercent.domain.model.Difficulty
import com.onepercent.domain.model.UserChallenge
import com.onepercent.domain.model.XpType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** [themedBy] names the festival or exam shield whose themed set today's pick came from, if any. */
data class TodayChallenge(val challenge: Challenge?, val status: ChallengeStatus?, val skipsToday: Int, val themedBy: String? = null)

@Singleton
class ChallengeRepository @Inject constructor(
    private val db: AppDatabase,
    private val settings: SettingsStore,
    private val time: TimeProvider,
    private val growth: GrowthEngine,
    private val sync: SyncScheduler,
) {
    val custom: Flow<List<Challenge>> = db.challenges().observeCustom().map { l -> l.map { it.toDomain() } }

    /** Curated catalog plus the user's own challenges. */
    val catalog: Flow<List<Challenge>> = custom.map { ChallengeCatalog.all + it }

    val history: Flow<List<UserChallenge>> = db.challenges().observeAll().map { l ->
        l.map { UserChallenge(it.challengeId, LocalDate.parse(it.date), ChallengeStatus.valueOf(it.status), Instant.ofEpochMilli(it.at)) }
    }

    val today: Flow<TodayChallenge> = combine(history, settings.settings, db.users().observe(), db.shields().observeAll()) { hist, s, user, shields ->
        val today = time.today()
        // During a festival or exam-week shield with themed challenges on, pick from the themed set instead.
        val shield = ShieldMath.calendar(shields, user, time.zone(), today).shieldOn(today)?.takeIf { it.themedChallenges }
        val themed = shield?.let { ThemedChallenges.forShield(it.reason, it.festival) }.orEmpty()
        val todays = hist.filter { it.date == today }
        val completed = todays.firstOrNull { it.status == ChallengeStatus.COMPLETED }
        val skipped = todays.filter { it.status == ChallengeStatus.SKIPPED }.map { it.challengeId }.toSet()
        val recent = hist.filter { it.status == ChallengeStatus.COMPLETED && it.date.isAfter(today.minusDays(14)) && it.date != today }.map { it.challengeId }.toSet()
        val challenge = completed?.let { find(it.challengeId) }
            ?: themed.takeIf { it.isNotEmpty() }?.let { ChallengeSelector.daily(it, today, emptySet(), recent, skipped, user?.uid ?: "guest") }
            ?: ChallengeSelector.daily(ChallengeCatalog.all, today, s.goals, recent, skipped, user?.uid ?: "guest")
        TodayChallenge(challenge, completed?.status, skipped.size, themedBy = shield?.name?.takeIf { challenge?.id?.let { id -> themed.any { it.id == id } } == true })
    }

    suspend fun find(id: String): Challenge? = ChallengeCatalog.byId(id) ?: db.challenges().getCustom(id)?.toDomain()

    fun status(id: String): Flow<ChallengeStatus?> = history.map { h -> h.firstOrNull { it.challengeId == id && it.date == time.today() }?.status }

    suspend fun complete(id: String) {
        val c = find(id) ?: return
        val today = time.today()
        val now = time.now().toEpochMilli()
        db.challenges().upsert(UserChallengeEntity(UserChallengeEntity.idFor(today.toString(), id), id, today.toString(), ChallengeStatus.COMPLETED.name, now, now))
        db.xp().upsert(XpEventEntity(XpRules.challengeKey(id, today), XpType.CHALLENGE.name, c.xpReward, today.toString(), now))
        sync.requestSync()
        growth.evaluate(today)
    }

    suspend fun skip(id: String) {
        val today = time.today()
        val now = time.now().toEpochMilli()
        db.challenges().upsert(UserChallengeEntity(UserChallengeEntity.idFor(today.toString(), id), id, today.toString(), ChallengeStatus.SKIPPED.name, now, now))
        sync.requestSync()
    }

    suspend fun createCustom(title: String, description: String, category: ChallengeCategory, minutes: Int, difficulty: Difficulty, steps: List<String>): String {
        val now = time.now().toEpochMilli()
        val id = "custom-${UUID.randomUUID()}"
        db.challenges().upsertCustom(CustomChallengeEntity(id, title.trim(), description.trim(), category.name, minutes, difficulty.name, steps.filter { it.isNotBlank() }.joinToString("\n"), now, now))
        sync.requestSync()
        return id
    }

    private fun CustomChallengeEntity.toDomain() = Challenge(
        id, title, description, runCatching { ChallengeCategory.valueOf(category) }.getOrDefault(ChallengeCategory.LIFESTYLE),
        minutes, runCatching { Difficulty.valueOf(difficulty) }.getOrDefault(Difficulty.EASY),
        instructions.split("\n").filter { it.isNotBlank() },
        xpReward = when (runCatching { Difficulty.valueOf(difficulty) }.getOrDefault(Difficulty.EASY)) { Difficulty.EASY -> 20; Difficulty.MEDIUM -> 30; Difficulty.HARD -> 45 },
        isCustom = true,
    )
}
