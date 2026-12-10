package com.onepercent.app.data.repo

import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.local.AppDatabase
import com.onepercent.app.data.local.StreakShieldEntity
import com.onepercent.app.data.local.UserEntity
import com.onepercent.app.data.local.toDomain
import com.onepercent.app.data.local.toEntity
import com.onepercent.app.data.sync.SyncScheduler
import com.onepercent.domain.logic.ShieldCalendar
import com.onepercent.domain.logic.ShieldPolicy
import com.onepercent.domain.model.Festival
import com.onepercent.domain.model.ShieldReason
import com.onepercent.domain.model.StreakShield
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** Thrown when a shield breaks a [ShieldPolicy] rule; [problems] explain why. */
class ShieldRejected(val problems: List<ShieldPolicy.Problem>) : IllegalArgumentException(problems.joinToString(" ") { it.message })

data class ShieldState(
    val shields: List<StreakShield>,
    val calendar: ShieldCalendar,
    val availableNow: Int,
    val today: LocalDate,
    val since: YearMonth,
) {
    val active: StreakShield? get() = calendar.shieldOn(today)
    val upcoming: List<StreakShield> get() = calendar.shields.filter { it.start.isAfter(today) }
    val past: List<StreakShield> get() = calendar.shields.filter { it.end.isBefore(today) }.sortedByDescending { it.start }
}

/** Shared by the engine, the snapshot and the repository so all of them honour the same shields. */
object ShieldMath {
    /** The allowance starts in the month the account was created (or this month for a fresh install). */
    fun since(user: UserEntity?, zone: ZoneId, today: LocalDate): YearMonth {
        val created = user?.createdAt?.takeIf { it > 0 } ?: return YearMonth.from(today)
        return YearMonth.from(Instant.ofEpochMilli(created).atZone(zone).toLocalDate()).let { if (it.isAfter(YearMonth.from(today))) YearMonth.from(today) else it }
    }

    fun calendar(entities: List<StreakShieldEntity>, user: UserEntity?, zone: ZoneId, today: LocalDate): ShieldCalendar =
        ShieldPolicy.calendar(entities.filter { !it.deleted }.map { it.toDomain() }, since(user, zone, today))
}

@Singleton
class ShieldRepository @Inject constructor(
    private val db: AppDatabase,
    private val time: TimeProvider,
    private val growth: GrowthEngine,
    private val sync: SyncScheduler,
) {
    val state: Flow<ShieldState> = combine(db.shields().observeAll(), db.users().observe()) { list, user ->
        val today = time.today()
        val since = ShieldMath.since(user, time.zone(), today)
        val domain = list.map { it.toDomain() }
        ShieldState(domain, ShieldPolicy.calendar(domain, since), ShieldPolicy.availableNow(domain, since, today), today, since)
    }

    private suspend fun since(): YearMonth = ShieldMath.since(db.users().get(), time.zone(), time.today())

    /** Problems with a draft shield, for live form validation. Empty means it can be saved. */
    suspend fun check(draft: StreakShield): List<ShieldPolicy.Problem> {
        val existing = ShieldPolicy.accepted(db.shields().getAll().map { it.toDomain() }, since())
        return ShieldPolicy.check(draft.copy(createdOn = time.today()), existing, since())
    }

    suspend fun create(
        name: String,
        reason: ShieldReason,
        start: LocalDate,
        end: LocalDate,
        festival: Festival? = null,
        themedChallenges: Boolean = false,
    ): StreakShield {
        val shield = StreakShield(UUID.randomUUID().toString(), name.trim().take(40), reason, start, end, time.today(), festival, themedChallenges)
        val problems = check(shield)
        if (problems.isNotEmpty()) throw ShieldRejected(problems)
        val now = time.now().toEpochMilli()
        db.shields().upsert(shield.toEntity(createdAt = now, updatedAt = now))
        changed()
        return shield
    }

    /** Ends a running shield: today and later are no longer covered. A shield that started today is removed. */
    suspend fun endEarly(id: String) {
        val e = db.shields().get(id)?.takeIf { !it.deleted } ?: return
        val today = time.today()
        val s = e.toDomain()
        if (s.end.isBefore(today)) return
        val now = time.now().toEpochMilli()
        val newEnd = today.minusDays(1)
        db.shields().upsert(
            if (newEnd.isBefore(s.start)) e.copy(deleted = true, updatedAt = now, dirty = true)
            else e.copy(endDate = newEnd.toString(), updatedAt = now, dirty = true),
        )
        changed()
    }

    /** Deletes a shield that hasn't started yet. Started shields can only be ended early. */
    suspend fun delete(id: String): Boolean {
        val e = db.shields().get(id)?.takeIf { !it.deleted } ?: return false
        if (!LocalDate.parse(e.startDate).isAfter(time.today())) return false
        db.shields().upsert(e.copy(deleted = true, updatedAt = time.now().toEpochMilli(), dirty = true))
        changed()
        return true
    }

    suspend fun setThemedChallenges(id: String, on: Boolean) {
        val e = db.shields().get(id)?.takeIf { !it.deleted } ?: return
        db.shields().upsert(e.copy(themedChallenges = on, updatedAt = time.now().toEpochMilli(), dirty = true))
        changed()
    }

    private suspend fun changed() {
        // Shields travel inside the user document, so mark it for the next sync.
        db.users().get()?.let { db.users().upsert(it.copy(dirty = true, updatedAt = time.now().toEpochMilli())) }
        sync.requestSync()
        growth.evaluate(time.today())
    }
}
