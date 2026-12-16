package com.onepercent.app.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.local.AppDatabase
import com.onepercent.app.data.local.JournalMediaEntity
import com.onepercent.app.data.local.toDomain
import com.onepercent.domain.logic.JournalMediaRules
import com.onepercent.domain.model.JournalAttachment
import com.onepercent.domain.model.MediaKind
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** A photo or voice note added in the editor but not saved yet. */
data class PendingMedia(val fileName: String, val kind: MediaKind, val durationMs: Long = 0)

/**
 * Journal photos and voice notes. **Stored on this device only.** Journal text syncs to the
 * owner's Firestore documents, which can't hold binary files safely (1 MB per document) and
 * Firebase Storage rules only allow profile photos, so media files stay in app-private
 * storage (filesDir/journal_media), are never uploaded, and are excluded from Android backup.
 * Uninstalling the app or signing out removes them.
 */
@Singleton
class JournalMediaRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: AppDatabase,
    private val time: TimeProvider,
) {
    val dir: File get() = File(context.filesDir, DIR).apply { mkdirs() }

    fun file(name: String): File = File(dir, File(name).name) // never escape the folder

    /** Attachments for one day whose file still exists (a restored backup has rows but no files). */
    fun forDate(date: LocalDate): Flow<List<JournalAttachment>> =
        db.journalMedia().observeForDate(date.toString()).map { l -> l.filter { file(it.fileName).exists() }.map { it.toDomain() } }

    /** date -> (photos, voice notes), for list badges. */
    val counts: Flow<Map<LocalDate, Pair<Int, Int>>> = db.journalMedia().observeAll().map { l ->
        l.groupBy { LocalDate.parse(it.date) }.mapValues { (_, m) -> m.count { it.kind == MediaKind.PHOTO.name } to m.count { it.kind == MediaKind.VOICE.name } }
    }

    /** Copies a picked or captured photo into the journal folder, downscaled to 1600 px JPEG. */
    suspend fun importPhoto(uri: Uri): PendingMedia = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        compressPhoto({ resolver.openInputStream(uri) ?: error("Couldn't open that photo.") })
    }

    /** Same as [importPhoto] for a file (camera capture). The source file is left alone. */
    suspend fun importPhoto(source: File): PendingMedia = withContext(Dispatchers.IO) { compressPhoto({ source.inputStream() }) }

    private fun compressPhoto(open: () -> InputStream): PendingMedia {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open().use { BitmapFactory.decodeStream(it, null, bounds) }
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "That file isn't a photo we can read." }
        val opts = BitmapFactory.Options().apply { inSampleSize = JournalMediaRules.sampleSize(bounds.outWidth, bounds.outHeight) }
        var bmp = open().use { BitmapFactory.decodeStream(it, null, opts) } ?: error("That file isn't a photo we can read.")
        val target = JournalMediaRules.fitWithin(bmp.width, bmp.height)
        if (target.width != bmp.width || target.height != bmp.height) bmp = Bitmap.createScaledBitmap(bmp, target.width, target.height, true)
        val degrees = runCatching {
            when (open().use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) }) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        }.getOrDefault(0)
        if (degrees != 0) bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(degrees.toFloat()) }, true)
        val name = "photo-${UUID.randomUUID()}.jpg"
        file(name).outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, JournalMediaRules.JPEG_QUALITY, it) }
        return PendingMedia(name, MediaKind.PHOTO)
    }

    /** A fresh file for the voice recorder to write into. */
    fun newVoiceFile(): File = file("voice-${UUID.randomUUID()}.m4a")

    /** Saves the editor's changes for [date]: adds [added] and removes the attachments in [removedIds]. */
    suspend fun commit(date: LocalDate, added: List<PendingMedia>, removedIds: Collection<String>) = withContext(Dispatchers.IO) {
        val now = time.now().toEpochMilli()
        val existing = db.journalMedia().forDate(date.toString())
        existing.filter { it.id in removedIds }.forEach { e -> db.journalMedia().delete(e.id); file(e.fileName).delete() }
        added.filter { file(it.fileName).exists() }.forEachIndexed { i, m ->
            db.journalMedia().upsert(JournalMediaEntity(UUID.randomUUID().toString(), date.toString(), m.kind.name, m.fileName, m.durationMs, now + i))
        }
    }

    /** Throws away files added in an editor that was closed without saving. */
    suspend fun discard(pending: List<PendingMedia>) = withContext(Dispatchers.IO) { pending.forEach { file(it.fileName).delete() } }

    /** Removes everything attached to [date] (the entry was deleted). */
    suspend fun deleteForDate(date: LocalDate) = withContext(Dispatchers.IO) {
        db.journalMedia().forDate(date.toString()).forEach { file(it.fileName).delete() }
        db.journalMedia().deleteForDate(date.toString())
    }

    /** Deletes files that no saved attachment points to (e.g. the app was killed mid-edit). */
    suspend fun sweepOrphans(olderThanMs: Long = 24 * 3_600_000L) = withContext(Dispatchers.IO) {
        val known = db.journalMedia().getAll().map { it.fileName }.toSet()
        val cutoff = System.currentTimeMillis() - olderThanMs
        dir.listFiles().orEmpty().filter { it.name !in known && it.lastModified() < cutoff }.forEach { it.delete() }
    }

    /** Sign-out / account deletion: the database is cleared separately. */
    fun wipeFiles() {
        File(context.filesDir, DIR).deleteRecursively()
    }

    companion object {
        const val DIR = "journal_media"
    }
}
