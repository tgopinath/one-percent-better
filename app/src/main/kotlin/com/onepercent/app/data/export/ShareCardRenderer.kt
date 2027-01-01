package com.onepercent.app.data.export

import com.baniantree.lang.tr
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class ShareCard(val headline: String, val big: String, val caption: String)

/**
 * Draws branded 1080×1350 achievement cards (Instagram portrait size) and opens the Android
 * share sheet, which covers WhatsApp, Instagram, Telegram and every other app.
 */
@Singleton
class ShareCardRenderer @Inject constructor(@ApplicationContext private val context: Context) {

    suspend fun share(card: ShareCard): Intent = withContext(Dispatchers.Default) {
        val w = 1080; val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bold = runCatching { ResourcesCompat.getFont(context, com.onepercent.designsystem.R.font.inter_bold) }.getOrNull() ?: Typeface.DEFAULT_BOLD
        val regular = runCatching { ResourcesCompat.getFont(context, com.onepercent.designsystem.R.font.inter_medium) }.getOrNull() ?: Typeface.DEFAULT

        val bg = Paint().apply { shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), 0xFF6C63FF.toInt(), 0xFFA78BFA.toInt(), Shader.TileMode.CLAMP) }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)
        // Soft decorative circles
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x1FFFFFFF }
        c.drawCircle(w * 0.9f, h * 0.12f, 260f, glow)
        c.drawCircle(w * 0.05f, h * 0.85f, 320f, glow)

        // Logo tile + wordmark
        val tile = RectF(90f, 100f, 210f, 220f)
        c.drawRoundRect(tile, 34f, 34f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33FFFFFF })
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); style = Paint.Style.STROKE; strokeWidth = 11f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        val p = Path().apply {
            moveTo(118f, 196f); lineTo(140f, 196f); lineTo(140f, 174f); lineTo(162f, 174f); lineTo(162f, 152f); lineTo(186f, 126f)
            moveTo(166f, 126f); lineTo(186f, 126f); lineTo(186f, 146f)
        }
        c.drawPath(p, stroke)
        val word = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); textSize = 54f; typeface = bold }
        c.drawText("1% Better", 240f, 180f, word)

        val head = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xDDFFFFFF.toInt(); textSize = 52f; typeface = regular }
        drawWrapped(c, tr(card.headline), 90f, 470f, w - 180f, head, 64f)
        val big = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); textSize = 230f; typeface = bold }
        c.drawText(tr(card.big), 80f, 780f, big)
        val cap = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); textSize = 64f; typeface = bold }
        drawWrapped(c, tr(card.caption), 90f, 900f, w - 180f, cap, 80f)

        val foot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCCFFFFFF.toInt(); textSize = 40f; typeface = regular }
        c.drawText(tr("Becoming 1% better every day."), 90f, h - 110f, foot)

        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "1percent-card.png")
        file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "${tr(card.caption)} #1PercentBetter")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            },
            tr("Share your progress"),
        )
    }

    private fun drawWrapped(c: Canvas, text: String, x: Float, y: Float, maxW: Float, paint: Paint, lineH: Float) {
        var line = ""
        var yy = y
        // Chinese and Japanese have no spaces, so they wrap between any two characters.
        val cjk = text.any { it in '\u3040'..'\u9fff' }
        for (word in if (cjk) text.map { it.toString() } else text.split(" ")) {
            val test = if (line.isEmpty()) word else if (cjk) line + word else "$line $word"
            if (paint.measureText(test) > maxW && line.isNotEmpty()) { c.drawText(line, x, yy, paint); yy += lineH; line = word } else line = test
        }
        if (line.isNotEmpty()) c.drawText(line, x, yy, paint)
    }
}
