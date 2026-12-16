package com.onepercent.domain.model

import java.time.Instant
import java.time.LocalDate

enum class MediaKind { PHOTO, VOICE }

/**
 * A photo or voice note attached to the journal entry for [date]. The file lives only on this
 * device (app-private storage); it is never synced or backed up, so journal media stays private
 * even when the text of the entry syncs to the owner's cloud account.
 */
data class JournalAttachment(
    val id: String,
    val date: LocalDate,
    val kind: MediaKind,
    val fileName: String,
    /** Voice note length; 0 for photos. */
    val durationMs: Long,
    val createdAt: Instant,
)
