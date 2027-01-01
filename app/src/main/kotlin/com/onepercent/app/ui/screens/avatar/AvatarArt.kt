package com.onepercent.app.ui.screens.avatar

import com.baniantree.lang.tr
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.onepercent.domain.logic.AvatarLook
import com.onepercent.domain.logic.Gear
import com.onepercent.domain.logic.GearSlot
import com.onepercent.domain.logic.Level
import com.onepercent.domain.logic.PetColor
import com.onepercent.domain.logic.PetMood
import com.onepercent.domain.logic.PetStage
import kotlin.math.cos
import kotlin.math.sin

/*
 * Original avatar and companion art, drawn from simple shapes on a Canvas so it scales to any
 * size, works in light and dark themes and ships no image files. Coordinates are fractions of
 * the canvas size (0..1).
 */

private val Ink = Color(0xFF2B2340)
private val Blush = Color(0x55FF7A8A)
private val Gold = Color(0xFFF5B83D)
private val Beak = Color(0xFFFF9F43)

/** Outfit colour for each level: the avatar visibly "levels up". */
fun outfitColor(level: Level): Color = when (level) {
    Level.BEGINNER -> Color(0xFF8E9AAF)
    Level.EXPLORER -> Color(0xFF2EB5A5)
    Level.CONSISTENT -> Color(0xFF3FA34D)
    Level.DISCIPLINED -> Color(0xFF5B5FE0)
    Level.ACHIEVER -> Color(0xFFF08A24)
    Level.MASTER -> Color(0xFF8A4FE0)
}

@Composable
fun AvatarFigure(look: AvatarLook, modifier: Modifier = Modifier, size: Dp = 200.dp) {
    val desc = "Your avatar at ${look.level.title} level" + if (look.gear.isEmpty()) "" else ", wearing " + look.gear.values.joinToString { it.label.lowercase() }
    Canvas(modifier.size(size).semantics { contentDescription = tr(desc) }) { drawAvatar(look) }
}

@Composable
fun PetFigure(stage: PetStage, color: PetColor, mood: PetMood, modifier: Modifier = Modifier, size: Dp = 120.dp, name: String = "") {
    Canvas(modifier.size(size).semantics { contentDescription = tr("$name the ${stage.label.lowercase()}, feeling ${mood.name.lowercase()}") }) { drawPet(stage, Color(color.argb), mood) }
}

/** Avatar with the companion at its feet, for profile cards. */
@Composable
fun AvatarWithPet(look: AvatarLook, modifier: Modifier = Modifier, size: Dp = 200.dp) {
    Canvas(modifier.size(size).semantics { contentDescription = tr("Your avatar (${look.level.title}) with ${look.petName} the ${look.petStage.label.lowercase()}") }) {
        drawAvatar(look, scale = 0.86f, dx = -0.07f)
        val petBox = this.size.width * 0.42f
        translateTo(Offset(this.size.width * 0.58f, this.size.height - petBox)) {
            drawPet(look.petStage, Color(look.petColor.argb), look.petMood, Size(petBox, petBox))
        }
    }
}

private inline fun DrawScope.translateTo(o: Offset, block: DrawScope.() -> Unit) {
    drawContext.transform.translate(o.x, o.y); block(); drawContext.transform.translate(-o.x, -o.y)
}

// ---------------------------------------------------------------- Avatar

private fun DrawScope.drawAvatar(look: AvatarLook, scale: Float = 1f, dx: Float = 0f) {
    val w = size.minDimension * scale
    val ox = (size.width - w) / 2 + dx * size.width
    val oy = size.height - w
    fun p(x: Float, y: Float) = Offset(ox + x * w, oy + y * w)
    fun s(v: Float) = v * w
    val skin = Color(look.skin.argb)
    val outfit = outfitColor(look.level)
    val gear = look.gear

    // Master aura.
    if (look.level == Level.MASTER) drawCircle(Brush.radialGradient(listOf(Gold.copy(alpha = 0.35f), Color.Transparent), p(0.5f, 0.55f), s(0.5f)), s(0.5f), p(0.5f, 0.55f))
    // Ground shadow.
    drawOval(Ink.copy(alpha = 0.12f), p(0.28f, 0.93f), Size(s(0.44f), s(0.05f)))

    // Back slot (behind the body).
    when (gear[GearSlot.BACK]) {
        Gear.CAPE -> drawPath(Path().apply {
            moveTo(p(0.36f, 0.55f).x, p(0.36f, 0.55f).y); lineTo(p(0.64f, 0.55f).x, p(0.64f, 0.55f).y)
            lineTo(p(0.76f, 0.92f).x, p(0.76f, 0.92f).y); quadraticTo(p(0.5f, 0.97f).x, p(0.5f, 0.97f).y, p(0.24f, 0.92f).x, p(0.24f, 0.92f).y); close()
        }, Color(0xFFD64550))
        Gear.BACKPACK -> drawRoundRect(Color(0xFF8B5E3C), p(0.62f, 0.58f), Size(s(0.16f), s(0.26f)), CornerRadius(s(0.05f)))
        else -> Unit
    }

    // Legs.
    drawRoundRect(Ink.copy(alpha = 0.85f), p(0.38f, 0.82f), Size(s(0.09f), s(0.12f)), CornerRadius(s(0.04f)))
    drawRoundRect(Ink.copy(alpha = 0.85f), p(0.53f, 0.82f), Size(s(0.09f), s(0.12f)), CornerRadius(s(0.04f)))
    // Body (outfit).
    drawRoundRect(outfit, p(0.32f, 0.54f), Size(s(0.36f), s(0.32f)), CornerRadius(s(0.12f)))
    if (look.level >= Level.CONSISTENT) drawRect(Color.White.copy(alpha = 0.35f), p(0.32f, 0.72f), Size(s(0.36f), s(0.035f)))
    if (look.level >= Level.ACHIEVER) drawStar(p(0.5f, 0.64f), s(0.045f), if (look.level == Level.MASTER) Gold else Color.White)
    if (look.level == Level.MASTER) drawRoundRect(Gold, p(0.32f, 0.54f), Size(s(0.36f), s(0.32f)), CornerRadius(s(0.12f)), style = Stroke(s(0.012f)))
    // Arms and hands.
    drawRoundRect(outfit, p(0.24f, 0.58f), Size(s(0.1f), s(0.2f)), CornerRadius(s(0.05f)))
    drawRoundRect(outfit, p(0.66f, 0.58f), Size(s(0.1f), s(0.2f)), CornerRadius(s(0.05f)))
    drawCircle(skin, s(0.045f), p(0.29f, 0.79f))
    drawCircle(skin, s(0.045f), p(0.71f, 0.79f))
    if (gear[GearSlot.BACK] == Gear.BACKPACK) drawLine(Color(0xFF6B4329), p(0.62f, 0.56f), p(0.6f, 0.8f), s(0.02f), StrokeCap.Round)

    // Neck slot.
    if (gear[GearSlot.NECK] == Gear.SCARF) {
        drawRoundRect(Color(0xFFE5484D), p(0.35f, 0.52f), Size(s(0.3f), s(0.07f)), CornerRadius(s(0.035f)))
        drawRoundRect(Color(0xFFC8373C), p(0.55f, 0.56f), Size(s(0.07f), s(0.14f)), CornerRadius(s(0.03f)))
    }

    // Head.
    val head = p(0.5f, 0.36f)
    val r = s(0.19f)
    drawCircle(skin, r, head)
    // Hair: a soft cap with a little swoop.
    drawArc(Ink, 180f, 180f, true, Offset(head.x - r, head.y - r), Size(r * 2, r * 1.5f))
    drawCircle(skin, r * 0.55f, Offset(head.x + r * 0.35f, head.y - r * 0.05f))
    // Face.
    drawCircle(Blush, s(0.03f), p(0.39f, 0.42f)); drawCircle(Blush, s(0.03f), p(0.61f, 0.42f))
    drawCircle(Ink, s(0.018f), p(0.43f, 0.37f)); drawCircle(Ink, s(0.018f), p(0.57f, 0.37f))
    drawArc(Ink, 20f, 140f, false, Offset(head.x - s(0.05f), head.y + s(0.02f)), Size(s(0.1f), s(0.07f)), style = Stroke(s(0.014f), cap = StrokeCap.Round))

    // Face slot.
    when (gear[GearSlot.FACE]) {
        Gear.READING_GLASSES -> {
            val st = Stroke(s(0.012f))
            drawCircle(Ink, s(0.045f), p(0.43f, 0.37f), style = st); drawCircle(Ink, s(0.045f), p(0.57f, 0.37f), style = st)
            drawLine(Ink, p(0.475f, 0.37f), p(0.525f, 0.37f), s(0.012f))
        }
        Gear.STAR_SHADES -> { drawStar(p(0.43f, 0.37f), s(0.055f), Ink); drawStar(p(0.57f, 0.37f), s(0.055f), Ink); drawLine(Ink, p(0.46f, 0.36f), p(0.54f, 0.36f), s(0.012f)) }
        else -> Unit
    }

    // Head slot.
    when (gear[GearSlot.HEAD]) {
        Gear.SWEATBAND -> drawRoundRect(Color(0xFF3D8BFD), Offset(head.x - r * 0.98f, head.y - r * 0.62f), Size(r * 1.96f, s(0.045f)), CornerRadius(s(0.02f)))
        Gear.BEANIE -> {
            drawArc(Color(0xFF2EB5A5), 180f, 180f, true, Offset(head.x - r * 1.05f, head.y - r * 1.15f), Size(r * 2.1f, r * 1.9f))
            drawRoundRect(Color(0xFF23907F), Offset(head.x - r * 1.08f, head.y - r * 0.4f), Size(r * 2.16f, s(0.05f)), CornerRadius(s(0.025f)))
            drawCircle(Color.White, s(0.035f), Offset(head.x, head.y - r * 1.15f))
        }
        Gear.LAUREL -> for (i in 0 until 7) {
            val a = Math.toRadians((200 + i * 23).toDouble())
            val c = Offset(head.x + (r * 1.02f * cos(a)).toFloat(), head.y + (r * 1.02f * sin(a)).toFloat())
            rotate((200 + i * 23 + 90).toFloat(), c) { drawOval(Color(0xFF3FA34D), Offset(c.x - s(0.025f), c.y - s(0.045f)), Size(s(0.05f), s(0.09f))) }
        }
        Gear.CROWN -> {
            val top = head.y - r * 1.35f
            val base = head.y - r * 0.7f
            val path = Path().apply {
                moveTo(head.x - r * 0.75f, base)
                lineTo(head.x - r * 0.85f, top); lineTo(head.x - r * 0.4f, top + r * 0.3f); lineTo(head.x, top - r * 0.1f)
                lineTo(head.x + r * 0.4f, top + r * 0.3f); lineTo(head.x + r * 0.85f, top); lineTo(head.x + r * 0.75f, base); close()
            }
            drawPath(path, Gold)
            drawCircle(Color(0xFFE5484D), s(0.018f), Offset(head.x, base - r * 0.2f))
        }
        else -> Unit
    }

    // Hand slot (right hand).
    val hand = p(0.71f, 0.79f)
    when (gear[GearSlot.HAND]) {
        Gear.WATER_BOTTLE -> {
            drawRoundRect(Color(0xFF5BB8F5), Offset(hand.x - s(0.03f), hand.y - s(0.13f)), Size(s(0.06f), s(0.15f)), CornerRadius(s(0.02f)))
            drawRoundRect(Ink, Offset(hand.x - s(0.02f), hand.y - s(0.16f)), Size(s(0.04f), s(0.035f)), CornerRadius(s(0.01f)))
        }
        Gear.LANTERN -> {
            val c = Offset(hand.x + s(0.03f), hand.y + s(0.06f))
            drawCircle(Brush.radialGradient(listOf(Gold.copy(alpha = 0.6f), Color.Transparent), c, s(0.12f)), s(0.12f), c)
            drawRoundRect(Ink, Offset(c.x - s(0.035f), c.y - s(0.045f)), Size(s(0.07f), s(0.09f)), CornerRadius(s(0.015f)), style = Stroke(s(0.01f)))
            drawCircle(Gold, s(0.022f), c)
            drawLine(Ink, Offset(c.x, c.y - s(0.045f)), Offset(c.x, hand.y), s(0.008f))
        }
        else -> Unit
    }
}

private fun DrawScope.drawStar(c: Offset, r: Float, color: Color) {
    val path = Path()
    for (i in 0 until 10) {
        val rad = if (i % 2 == 0) r else r * 0.45f
        val a = Math.toRadians((-90 + i * 36).toDouble())
        val x = c.x + (rad * cos(a)).toFloat()
        val y = c.y + (rad * sin(a)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}

// ---------------------------------------------------------------- Companion

private fun DrawScope.drawPet(stage: PetStage, color: Color, mood: PetMood, box: Size = size) {
    val w = box.minDimension
    fun p(x: Float, y: Float) = Offset(x * w, y * w)
    fun s(v: Float) = v * w
    val dark = Color(red = color.red * 0.75f, green = color.green * 0.75f, blue = color.blue * 0.75f, alpha = 1f)
    drawOval(Ink.copy(alpha = 0.12f), p(0.22f, 0.9f), Size(s(0.56f), s(0.06f)))

    if (stage == PetStage.EGG) {
        drawOval(Color(0xFFFFF6E5), p(0.28f, 0.28f), Size(s(0.44f), s(0.62f)))
        drawCircle(color, s(0.05f), p(0.42f, 0.5f)); drawCircle(color, s(0.035f), p(0.58f, 0.66f)); drawCircle(color, s(0.03f), p(0.45f, 0.75f))
        drawOval(Ink.copy(alpha = 0.25f), p(0.28f, 0.28f), Size(s(0.44f), s(0.62f)), style = Stroke(s(0.012f)))
        if (mood != PetMood.SLEEPY) drawPath(Path().apply {
            moveTo(p(0.36f, 0.45f).x, p(0.36f, 0.45f).y); lineTo(p(0.42f, 0.41f).x, p(0.42f, 0.41f).y); lineTo(p(0.47f, 0.46f).x, p(0.47f, 0.46f).y); lineTo(p(0.52f, 0.41f).x, p(0.52f, 0.41f).y)
        }, Ink.copy(alpha = 0.5f), style = Stroke(s(0.012f), cap = StrokeCap.Round))
        return
    }

    val bodyR = when (stage) { PetStage.CHICK -> 0.24f; PetStage.FLEDGLING -> 0.28f; else -> 0.31f }
    val c = p(0.5f, 0.9f - bodyR - 0.02f)
    val r = s(bodyR)

    if (stage == PetStage.ELDER) drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.35f), Color.Transparent), c, r * 1.7f), r * 1.7f, c)
    // Tail.
    if (stage >= PetStage.FLYER) for (i in -1..1) rotate(200f + i * 18f, c) { drawOval(dark, Offset(c.x + r * 0.7f, c.y - r * 0.12f), Size(r * 0.7f, r * 0.24f)) }
    // Wings.
    if (stage >= PetStage.FLEDGLING) {
        val raised = stage >= PetStage.FLYER
        rotate(if (raised) -35f else 15f, Offset(c.x - r * 0.8f, c.y)) { drawOval(dark, Offset(c.x - r * 1.25f, c.y - r * 0.2f), Size(r * 0.75f, r * 0.45f)) }
        rotate(if (raised) 35f else -15f, Offset(c.x + r * 0.8f, c.y)) { drawOval(dark, Offset(c.x + r * 0.5f, c.y - r * 0.2f), Size(r * 0.75f, r * 0.45f)) }
    }
    // Body and belly.
    drawCircle(color, r, c)
    drawOval(Color.White.copy(alpha = 0.45f), Offset(c.x - r * 0.5f, c.y + r * 0.05f), Size(r, r * 0.8f))
    // Crest / tuft.
    when {
        stage == PetStage.ELDER -> for (i in -1..1) rotate(i * 22f, Offset(c.x, c.y - r)) { drawOval(Gold, Offset(c.x - r * 0.08f, c.y - r * 1.45f), Size(r * 0.16f, r * 0.5f)) }
        stage >= PetStage.FLEDGLING -> rotate(12f, Offset(c.x, c.y - r)) { drawOval(dark, Offset(c.x - r * 0.07f, c.y - r * 1.3f), Size(r * 0.14f, r * 0.38f)) }
        else -> drawCircle(dark, r * 0.1f, Offset(c.x + r * 0.1f, c.y - r * 1.02f))
    }
    // Feet.
    drawLine(Beak, Offset(c.x - r * 0.3f, c.y + r * 0.95f), Offset(c.x - r * 0.3f, c.y + r * 1.12f), s(0.02f), StrokeCap.Round)
    drawLine(Beak, Offset(c.x + r * 0.3f, c.y + r * 0.95f), Offset(c.x + r * 0.3f, c.y + r * 1.12f), s(0.02f), StrokeCap.Round)
    // Eyes.
    val eyeL = Offset(c.x - r * 0.33f, c.y - r * 0.25f)
    val eyeR = Offset(c.x + r * 0.33f, c.y - r * 0.25f)
    val e = r * 0.12f
    when (mood) {
        PetMood.HAPPY -> listOf(eyeL, eyeR).forEach { drawArc(Ink, 200f, 140f, false, Offset(it.x - e, it.y - e * 0.4f), Size(e * 2, e * 1.6f), style = Stroke(s(0.018f), cap = StrokeCap.Round)) }
        PetMood.CONTENT -> listOf(eyeL, eyeR).forEach { drawCircle(Ink, e * 0.8f, it); drawCircle(Color.White, e * 0.28f, Offset(it.x + e * 0.25f, it.y - e * 0.25f)) }
        PetMood.SLEEPY -> {
            listOf(eyeL, eyeR).forEach { drawLine(Ink, Offset(it.x - e, it.y), Offset(it.x + e, it.y), s(0.016f), StrokeCap.Round) }
            drawZ(Offset(c.x + r * 0.9f, c.y - r * 1.1f), r * 0.22f)
            drawZ(Offset(c.x + r * 1.2f, c.y - r * 1.45f), r * 0.15f)
        }
    }
    // Cheeks and beak.
    drawCircle(Blush, r * 0.1f, Offset(c.x - r * 0.55f, c.y + r * 0.02f)); drawCircle(Blush, r * 0.1f, Offset(c.x + r * 0.55f, c.y + r * 0.02f))
    drawPath(Path().apply { moveTo(c.x - r * 0.12f, c.y - r * 0.05f); lineTo(c.x + r * 0.12f, c.y - r * 0.05f); lineTo(c.x, c.y + r * 0.13f); close() }, Beak)
}

private fun DrawScope.drawZ(o: Offset, h: Float) {
    drawPath(Path().apply { moveTo(o.x, o.y); lineTo(o.x + h, o.y); lineTo(o.x, o.y + h); lineTo(o.x + h, o.y + h) }, Ink.copy(alpha = 0.55f), style = Stroke(h * 0.18f, cap = StrokeCap.Round))
}

