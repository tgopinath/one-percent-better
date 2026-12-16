package com.onepercent.app.ui.screens.journal

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.onepercent.designsystem.theme.OnePercentTheme
import com.onepercent.designsystem.theme.Spacing
import com.onepercent.domain.logic.JournalMediaRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Decodes a journal photo off the main thread, sampled down to about [maxEdge] px. */
@Composable
fun LocalPhoto(file: File, contentDescription: String?, modifier: Modifier = Modifier, maxEdge: Int = 480, contentScale: ContentScale = ContentScale.Crop) {
    val bmp by produceState<ImageBitmap?>(null, file, maxEdge) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, b)
                BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = JournalMediaRules.sampleSize(b.outWidth, b.outHeight, maxEdge) })?.asImageBitmap()
            }.getOrNull()
        }
    }
    Box(modifier.background(OnePercentTheme.colors.track), contentAlignment = Alignment.Center) {
        bmp?.let { Image(it, contentDescription, Modifier.fillMaxSize(), contentScale = contentScale) }
    }
}

/** A thumbnail with an optional remove button. */
@Composable
fun PhotoThumb(file: File, onOpen: () -> Unit, onRemove: (() -> Unit)?, size: Int = 96) {
    Box(Modifier.size(size.dp)) {
        LocalPhoto(file, "Journal photo", Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)).clickable(onClick = onOpen))
        if (onRemove != null) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(4.dp).size(28.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)).clickable(onClick = onRemove),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Close, "Remove photo", tint = Color.White, modifier = Modifier.size(16.dp)) }
        }
    }
}

/** Full-screen photo, tap anywhere to close. */
@Composable
fun PhotoViewer(file: File, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
            LocalPhoto(file, "Journal photo", Modifier.fillMaxSize(), maxEdge = 2048, contentScale = ContentScale.Fit)
            IconButton(onClick = onClose, modifier = Modifier.align(Alignment.TopEnd).padding(Spacing.md)) { Icon(Icons.Rounded.Close, "Close", tint = Color.White) }
        }
    }
}

/** One voice note: play/stop, length, optional remove. */
@Composable
fun VoiceNoteRow(label: String, durationMs: Long, playing: Boolean, onPlay: () -> Unit, onRemove: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primaryContainer).padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPlay) {
            Icon(if (playing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, if (playing) "Stop $label" else "Play $label", tint = MaterialTheme.colorScheme.primary)
        }
        Icon(Icons.Rounded.GraphicEq, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text("  $label", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(JournalMediaRules.duration(durationMs), style = MaterialTheme.typography.labelMedium, color = OnePercentTheme.colors.textSecondary)
        if (onRemove != null) IconButton(onClick = onRemove) { Icon(Icons.Rounded.Close, "Remove $label", tint = OnePercentTheme.colors.textSecondary) }
        else Box(Modifier.size(12.dp))
    }
}
