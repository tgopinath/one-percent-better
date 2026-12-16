package com.onepercent.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import com.onepercent.app.data.media.PendingMedia
import com.onepercent.app.data.repo.JournalDraft
import com.onepercent.domain.logic.JournalMediaRules
import com.onepercent.domain.model.MediaKind
import com.onepercent.domain.model.Mood
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [35])
class JournalMediaTest {
    private lateinit var g: TestGraph

    @Before fun setUp() { g = TestGraph(); g.media.wipeFiles() }
    @After fun tearDown() { g.media.wipeFiles(); g.db.close() }

    private fun bigPhoto(w: Int = 4000, h: Int = 3000): File {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(120, 80, 200)) }
        val f = File(g.context.cacheDir, "src-${System.nanoTime()}.png")
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return f
    }

    private fun fakeVoice(): PendingMedia {
        val f = g.media.newVoiceFile().apply { writeBytes(ByteArray(2048) { 1 }) }
        return PendingMedia(f.name, MediaKind.VOICE, 4200)
    }

    @Test fun `photos are downscaled to 1600 px JPEGs inside app-private storage`() = runBlocking {
        val p = g.media.importPhoto(bigPhoto())
        val f = g.media.file(p.fileName)
        assertTrue(f.exists())
        assertTrue(f.absolutePath.startsWith(g.context.filesDir.absolutePath))
        assertTrue(f.name.endsWith(".jpg"))
        val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.absolutePath, b)
        assertEquals(JournalMediaRules.MAX_PHOTO_EDGE, maxOf(b.outWidth, b.outHeight))
        assertEquals(1200, minOf(b.outWidth, b.outHeight))
        assertEquals("image/jpeg", b.outMimeType)
    }

    @Test fun `small photos are not upscaled`() = runBlocking {
        val p = g.media.importPhoto(bigPhoto(800, 600))
        val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(g.media.file(p.fileName).absolutePath, b)
        assertEquals(800, b.outWidth); assertEquals(600, b.outHeight)
    }

    @Test fun `saving attaches media to the day, removing deletes the file`() = runBlocking {
        val day = g.time.today()
        g.journal.save(day, JournalDraft(Mood.GOOD, "", "", "", "", ""))
        val photo = g.media.importPhoto(bigPhoto())
        val voice = fakeVoice()
        g.media.commit(day, listOf(photo, voice), emptyList())
        val saved = g.media.forDate(day).first()
        assertEquals(listOf(MediaKind.PHOTO, MediaKind.VOICE), saved.map { it.kind })
        assertEquals(4200L, saved[1].durationMs)
        assertEquals(1 to 1, g.media.counts.first()[day])

        g.media.commit(day, emptyList(), listOf(saved[0].id))
        assertFalse(g.media.file(photo.fileName).exists())
        assertEquals(listOf(MediaKind.VOICE), g.media.forDate(day).first().map { it.kind })
    }

    @Test fun `deleting the journal entry deletes its photos and voice notes`() = runBlocking {
        val day = g.time.today()
        val id = g.journal.save(day, JournalDraft(Mood.LOW, "tough day", "", "", "", ""))
        val photo = g.media.importPhoto(bigPhoto())
        val voice = fakeVoice()
        g.media.commit(day, listOf(photo, voice), emptyList())
        g.journal.delete(id)
        assertTrue(g.db.journalMedia().getAll().isEmpty())
        assertFalse(g.media.file(photo.fileName).exists())
        assertFalse(g.media.file(voice.fileName).exists())
    }

    @Test fun `media never enters the sync payload or other days`() = runBlocking {
        val day = g.time.today()
        g.journal.save(day, JournalDraft(Mood.GOOD, "a", "", "", "", ""))
        g.media.commit(day, listOf(fakeVoice()), emptyList())
        val doc = com.onepercent.app.data.sync.RemoteMapping.journal(g.db.journal().getAll().single())
        assertFalse(doc.keys.any { it.contains("media", true) || it.contains("photo", true) || it.contains("voice", true) })
        assertTrue(g.media.forDate(day.minusDays(1)).first().isEmpty())
    }

    @Test fun `rows whose file is gone (restored backup) are hidden, discarded and orphan files are cleaned`() = runBlocking {
        val day = g.time.today()
        val voice = fakeVoice()
        g.media.commit(day, listOf(voice), emptyList())
        g.media.file(voice.fileName).delete()
        assertTrue(g.media.forDate(day).first().isEmpty())

        val pending = fakeVoice()
        g.media.discard(listOf(pending))
        assertFalse(g.media.file(pending.fileName).exists())

        val orphan = fakeVoice()
        g.media.sweepOrphans(olderThanMs = -1)
        assertFalse(g.media.file(orphan.fileName).exists())
    }

    @Test fun `file names can't escape the media folder`() {
        assertEquals(g.media.dir, g.media.file("../../databases/onepercent.db").parentFile)
    }
}
