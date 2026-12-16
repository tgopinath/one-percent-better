package com.onepercent.app.data.repo

import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.local.AppDatabase
import com.onepercent.app.data.local.JournalEntity
import com.onepercent.app.data.local.XpEventEntity
import com.onepercent.app.data.local.toDomain
import com.onepercent.app.data.media.JournalMediaRepository
import com.onepercent.app.data.sync.SyncScheduler
import com.onepercent.domain.logic.XpRules
import com.onepercent.domain.model.JournalEntry
import com.onepercent.domain.model.Mood
import com.onepercent.domain.model.XpType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class JournalDraft(
    val mood: Mood?,
    val accomplished: String,
    val learned: String,
    val improve: String,
    val gratitude: String,
    val notes: String,
) {
    val isEmpty get() = mood == null && listOf(accomplished, learned, improve, gratitude, notes).all { it.isBlank() }
}

/** Private journal. One entry per day; entries never leave the device except to the owner's cloud. */
@Singleton
class JournalRepository @Inject constructor(
    private val db: AppDatabase,
    private val time: TimeProvider,
    private val growth: GrowthEngine,
    private val sync: SyncScheduler,
    private val media: JournalMediaRepository,
) {
    val entries: Flow<List<JournalEntry>> = db.journal().observeAll().map { l -> l.map { it.toDomain() } }

    fun search(q: String): Flow<List<JournalEntry>> = db.journal().search(q.trim()).map { l -> l.map { it.toDomain() } }

    fun entry(id: String): Flow<JournalEntry?> = db.journal().observe(id).map { it?.toDomain() }

    suspend fun forDate(date: LocalDate): JournalEntry? = db.journal().forDate(date.toString())?.toDomain()

    suspend fun save(date: LocalDate, draft: JournalDraft): String {
        require(!date.isAfter(time.today())) { "Can't write a journal entry for the future." }
        val now = time.now().toEpochMilli()
        val existing = db.journal().anyForDate(date.toString())
        val id = existing?.id ?: UUID.randomUUID().toString()
        db.journal().upsert(
            JournalEntity(
                id = id, userId = db.users().get()?.uid ?: "anonymous", date = date.toString(), mood = draft.mood?.name,
                accomplished = draft.accomplished.trim(), learned = draft.learned.trim(), improve = draft.improve.trim(),
                gratitude = draft.gratitude.trim(), notes = draft.notes.trim(),
                createdAt = existing?.takeIf { !it.deleted }?.createdAt ?: now, updatedAt = now, deleted = false,
            ),
        )
        if (!draft.isEmpty) db.xp().upsert(XpEventEntity(XpRules.journalKey(date), XpType.JOURNAL.name, XpRules.JOURNAL, date.toString(), now))
        sync.requestSync()
        growth.evaluate(date)
        return id
    }

    suspend fun delete(id: String) {
        val e = db.journal().getAll().firstOrNull { it.id == id } ?: return
        db.journal().upsert(e.copy(deleted = true, updatedAt = time.now().toEpochMilli(), dirty = true))
        db.xp().remove(XpRules.journalKey(LocalDate.parse(e.date)))
        media.deleteForDate(LocalDate.parse(e.date))
        sync.requestSync()
    }
}
