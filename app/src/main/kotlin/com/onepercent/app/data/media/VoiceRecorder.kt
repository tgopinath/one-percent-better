package com.onepercent.app.data.media

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import com.onepercent.domain.logic.JournalMediaRules
import java.io.File

/** Records one voice note (AAC in .m4a, mono, 64 kbps, max 3 minutes). Needs RECORD_AUDIO. */
class VoiceRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var file: File? = null
    private var startedAt = 0L

    val isRecording: Boolean get() = recorder != null

    fun elapsedMs(): Long = if (recorder == null) 0 else SystemClock.elapsedRealtime() - startedAt

    /** [onLimit] runs when the 3-minute cap is reached (call [stop] from it). */
    fun start(target: File, onLimit: () -> Unit) {
        stopQuietly()
        @Suppress("DEPRECATION")
        val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else MediaRecorder()
        r.setAudioSource(MediaRecorder.AudioSource.MIC)
        r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        r.setAudioChannels(1)
        r.setAudioEncodingBitRate(JournalMediaRules.VOICE_BITRATE)
        r.setAudioSamplingRate(JournalMediaRules.VOICE_SAMPLE_RATE)
        r.setMaxDuration(JournalMediaRules.MAX_VOICE_SECONDS * 1000)
        r.setOnInfoListener { _, what, _ -> if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) onLimit() }
        r.setOutputFile(target.absolutePath)
        try {
            r.prepare()
            r.start()
        } catch (e: Exception) {
            r.release(); target.delete(); throw e
        }
        recorder = r; file = target; startedAt = SystemClock.elapsedRealtime()
    }

    /** Returns the saved file and its length, or null if the clip was too short to keep. */
    fun stop(): Pair<File, Long>? {
        val r = recorder ?: return null
        val f = file
        val ms = elapsedMs()
        recorder = null; file = null
        val ok = runCatching { r.stop() }.isSuccess // stop() throws if nothing was captured
        r.release()
        if (!ok || f == null || ms < 700) { f?.delete(); return null }
        return f to ms
    }

    /** Cancels a recording (e.g. the screen closed) and deletes the partial file. */
    fun stopQuietly() {
        val r = recorder ?: return
        runCatching { r.stop() }
        r.release()
        file?.delete()
        recorder = null; file = null
    }
}

/** Plays one voice note at a time. */
class VoicePlayer {
    private var player: MediaPlayer? = null
    var playingId: String? = null
        private set

    fun play(id: String, file: File, onDone: () -> Unit) {
        stop()
        val p = MediaPlayer()
        try {
            p.setDataSource(file.absolutePath)
            p.setOnCompletionListener { stop(); onDone() }
            p.prepare()
            p.start()
        } catch (e: Exception) {
            p.release(); onDone(); return
        }
        player = p; playingId = id
    }

    fun stop() {
        player?.let { runCatching { it.stop() }; it.release() }
        player = null; playingId = null
    }
}
