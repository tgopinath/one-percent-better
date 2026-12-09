package com.onepercent.app.data.repo

import androidx.room.withTransaction
import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.local.AppDatabase
import com.onepercent.app.data.local.CompletionEntity
import com.onepercent.app.data.local.XpEventEntity
import com.onepercent.app.data.local.toDomain
import com.onepercent.app.data.local.toEntity
import com.onepercent.app.data.notifications.ReminderScheduler
import com.onepercent.app.data.sync.SyncScheduler
import com.onepercent.domain.logic.XpRules
import com.onepercent.domain.model.Completion
import com.onepercent.domain.model.DateRange
import com.onepercent.domain.model.Habit
import com.onepercent.domain.model.HabitStatus
import com.onepercent.domain.model.XpType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HabitRepository @Inject constructor(
    private val db: AppDatabase,
    private val time: TimeProvider,
    private val growth: GrowthEngine,
    private val reminders: ReminderScheduler,
    private val sync: SyncScheduler,
) {
    /** All habits that aren't deleted, including paused and archived ones (history still counts). */
    val habits: Flow<List<Habit>> = db.habits().observeAll().map { list -> list.map { it.toDomain() } }
    val completions: Flow<List<Completion>> = db.completions().observeAll().map { list -> list.map { it.toDomain() } }

    fun habit(id: String): Flow<Habit?> = db.habits().observe(id).map { it?.toDomain() }
    fun completionsFor(habitId: String): Flow<List<Completion>> = db.completions().observeForHabit(habitId).map { l -> l.map { it.toDomain() } }

    private suspend fun uid(): String = db.users().get()?.uid ?: "anonymous"

    suspend fun save(habit: Habit) {
        val existing = db.habits().get(habit.id)
        val order = existing?.sortOrder ?: (db.habits().maxOrder() + 1)
        db.habits().upsert(habit.toEntity(uid(), order, time.now().toEpochMilli()))
        reminders.scheduleHabit(habit)
        sync.requestSync()
    }

    suspend fun delete(id: String) {
        val e = db.habits().get(id) ?: return
        db.habits().upsert(e.copy(deleted = true, updatedAt = time.now().toEpochMilli(), dirty = true))
        reminders.cancelHabit(id)
        sync.requestSync()
        growth.evaluate(time.today())
    }

    suspend fun pause(id: String) = update(id) { h ->
        if (h.status != HabitStatus.ACTIVE) h else h.copy(status = HabitStatus.PAUSED, pausedRanges = h.pausedRanges + DateRange(time.today(), null))
    }

    suspend fun resume(id: String) = update(id) { h ->
        val yesterday = time.today().minusDays(1)
        // Close the open pause at yesterday. A pause started and ended today is dropped.
        val closed = h.pausedRanges.mapNotNull { r ->
            when {
                r.end != null -> r
                r.start.isAfter(yesterday) -> null
                else -> r.copy(end = yesterday)
            }
        }
        h.copy(status = HabitStatus.ACTIVE, pausedRanges = closed)
    }

    suspend fun archive(id: String) = update(id) { h -> h.copy(status = HabitStatus.ARCHIVED, archivedOn = time.today()) }

    suspend fun unarchive(id: String) = update(id) { h -> h.copy(status = HabitStatus.ACTIVE, archivedOn = null) }

    private suspend fun update(id: String, transform: (Habit) -> Habit) {
        val e = db.habits().get(id) ?: return
        val updated = transform(e.toDomain())
        db.habits().upsert(updated.toEntity(e.userId, e.sortOrder, time.now().toEpochMilli()))
        if (updated.status == HabitStatus.ACTIVE) reminders.scheduleHabit(updated) else reminders.cancelHabit(id)
        sync.requestSync()
        growth.evaluate(time.today())
    }

    /**
     * Marks a habit done (or undone) for [date]. Safe to call twice: the completion id is
     * habitId_date, so repeated taps or retries never create a second record or double XP.
     * Up to 7 days back can be edited, so a forgotten check-in can be fixed.
     */
    suspend fun setDone(habitId: String, date: LocalDate, done: Boolean, notes: String? = null): Boolean {
        val today = time.today()
        require(!date.isAfter(today)) { "Can't complete a habit in the future." }
        require(!date.isBefore(today.minusDays(7))) { "Only the last 7 days can be edited." }
        val habit = db.habits().get(habitId)?.toDomain() ?: return false
        val id = CompletionEntity.idFor(habitId, date.toString())
        val now = time.now().toEpochMilli()
        val xpKey = XpRules.habitKey(habitId, date)
        db.withTransaction {
            val existing = db.completions().get(id)
            if (done) {
                val xp = XpRules.habit(habit.difficulty)
                val entity = CompletionEntity(
                    id = id, habitId = habitId, userId = uid(), date = date.toString(),
                    completedAt = existing?.takeIf { !it.deleted }?.completedAt ?: now,
                    localTime = existing?.takeIf { !it.deleted }?.localTime ?: time.localTime().withNano(0).toString(),
                    zoneId = time.zone().id, xpEarned = xp, notes = notes ?: existing?.notes.orEmpty(),
                    updatedAt = now, deleted = false, dirty = true,
                )
                db.completions().upsert(entity)
                db.xp().upsert(XpEventEntity(xpKey, XpType.HABIT.name, xp, date.toString(), now))
            } else if (existing != null && !existing.deleted) {
                db.completions().upsert(existing.copy(deleted = true, updatedAt = now, dirty = true))
                db.xp().remove(xpKey)
            }
        }
        sync.requestSync()
        growth.evaluate(date)
        return true
    }

    suspend fun toggle(habitId: String, date: LocalDate = time.today()): Boolean {
        val existing = db.completions().get(CompletionEntity.idFor(habitId, date.toString()))
        val nowDone = existing == null || existing.deleted
        setDone(habitId, date, nowDone)
        return nowDone
    }

    suspend fun saveNote(habitId: String, date: LocalDate, notes: String) {
        val e = db.completions().get(CompletionEntity.idFor(habitId, date.toString())) ?: return
        db.completions().upsert(e.copy(notes = notes, updatedAt = time.now().toEpochMilli(), dirty = true))
        sync.requestSync()
    }
}
