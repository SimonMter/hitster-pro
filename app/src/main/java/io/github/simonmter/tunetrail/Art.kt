package io.github.simonmter.tunetrail

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Dark or light lettering, whichever reads better on [colour]. */
fun readableOn(colour: Color): Color = if (colour.luminance() > 0.35f) Color(0xFF14181C) else Color(0xFFF4F1E8)

fun Look.cardShape(): androidx.compose.ui.graphics.Shape = when (card) {
    CardShape.ROUND -> RoundedCornerShape(24.dp)
    CardShape.SHARP -> RoundedCornerShape(2.dp)
    CardShape.PILL -> RoundedCornerShape(50)
    CardShape.CUT -> CutCornerShape(28.dp)
    CardShape.LEAF -> RoundedCornerShape(topStart = 56.dp, bottomEnd = 56.dp, topEnd = 6.dp, bottomStart = 6.dp)
}

private fun polar(centre: Offset, radius: Float, degrees: Float): Offset {
    val a = degrees * PI.toFloat() / 180f
    return Offset(centre.x + radius * cos(a), centre.y + radius * sin(a))
}

private fun polygon(centre: Offset, points: Int, outer: Float, inner: Float = outer): Path = Path().apply {
    val count = if (inner == outer) points else points * 2
    for (i in 0 until count) {
        val p = polar(centre, if (i % 2 == 0) outer else inner, -90f + i * 360f / count)
        if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
    }
    close()
}

private fun heart(c: Offset, r: Float) = Path().apply {
    moveTo(c.x, c.y + r * 0.9f)
    cubicTo(c.x - r * 1.5f, c.y - r * 0.05f, c.x - r * 0.75f, c.y - r * 1.15f, c.x, c.y - r * 0.4f)
    cubicTo(c.x + r * 0.75f, c.y - r * 1.15f, c.x + r * 1.5f, c.y - r * 0.05f, c.x, c.y + r * 0.9f)
    close()
}

fun DrawScope.drawShape(shape: Shape, centre: Offset, r: Float, colour: Color) {
    when (shape) {
        Shape.CIRCLE -> drawCircle(colour, r, centre)
        Shape.RING -> drawCircle(colour, r * 0.88f, centre, style = Stroke(r * 0.24f))
        Shape.SQUARE -> drawPath(polygon(centre, 4, r * 1.1f).also { }, colour)
        Shape.TRIANGLE -> drawPath(polygon(centre, 3, r * 1.25f), colour)
        Shape.HEXAGON -> drawPath(polygon(centre, 6, r * 1.05f), colour)
        Shape.STAR -> drawPath(polygon(centre, 5, r * 1.35f, r * 0.75f), colour)
        Shape.BURST -> drawPath(polygon(centre, 16, r * 1.12f, r * 0.88f), colour)
        Shape.HEART -> drawPath(heart(centre, r), colour)
    }
}

/** The record in its resting position; the caller rotates it. */
/** [levels] from 0 to 1 drive the equaliser design; without them it rests. */
fun DrawScope.drawRecord(look: Look, levels: FloatArray? = null) {
    val accent = Color(look.accent)
    val second = Color(look.second)
    val back = Color(look.background)
    val r = size.minDimension / 2
    val face = r * 0.985f
    val base = when (look.material) {
        Material.DARK -> lerp(back, Color.Black, 0.5f)
        Material.TINTED -> lerp(accent, Color.Black, 0.72f)
        Material.LIGHT -> lerp(back, Color.White, 0.75f)
        Material.GRADIENT, Material.SWEEP, Material.RAINBOW -> Color.Black
    }
    when (look.material) {
        Material.GRADIENT -> drawCircle(Brush.radialGradient(listOf(lerp(accent, Color.Black, 0.45f), lerp(second, Color.Black, 0.6f)), center, r), face)
        Material.SWEEP -> drawCircle(Brush.sweepGradient(listOf(lerp(accent, Color.Black, 0.5f), lerp(second, Color.Black, 0.5f), lerp(accent, Color.Black, 0.5f)), center), face)
        Material.RAINBOW -> drawCircle(Brush.sweepGradient((0..6).map { lerp(Color.hsv(it * 60f % 360f, 0.8f, 1f), Color.Black, 0.45f) }, center), face)
        else -> drawCircle(base, face)
    }
    val line = if (look.material == Material.LIGHT) Color.Black.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.13f)
    val mark = if (look.material == Material.LIGHT) lerp(accent, Color.Black, 0.25f) else accent
    val d = look.detail
    fun count(n: Int) = maxOf(2, (n * d).toInt())

    when (look.disc) {
        DiscStyle.PLAIN -> Unit
        DiscStyle.GROOVES -> {
            val n = look.grooves
            // Thinner lines when there are many, so that they stay apart.
            for (i in 0 until n) drawCircle(line, r * (0.48f + 0.46f * i / n), style = Stroke(r * minOf(0.012f, 0.18f / n)))
        }
        DiscStyle.RAYS -> {
            val n = count(24)
            for (i in 0 until n) rotate(i * 360f / n) { drawLine(line, center + Offset(0f, -r * 0.45f), center + Offset(0f, -r * 0.93f), r * 0.03f) }
        }
        DiscStyle.SPIRAL -> {
            val turns = count(6)
            val path = Path()
            for (i in 0..turns * 72) {
                val p = polar(center, r * (0.42f + 0.52f * i / (turns * 72f)), i * 5f)
                if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            drawPath(path, line, style = Stroke(r * 0.018f))
        }
        DiscStyle.CHECKER -> {
            val n = count(16) / 2 * 2
            for (ring in 0 until 4) for (i in 0 until n) if ((i + ring) % 2 == 0) {
                val rr = r * (0.48f + ring * 0.13f)
                drawArc(line, i * 360f / n, 360f / n, false, center - Offset(rr, rr), Size(rr * 2, rr * 2), style = Stroke(r * 0.12f))
            }
        }
        DiscStyle.TARGET -> {
            val n = count(4)
            for (i in 0 until n) drawCircle(if (i % 2 == 0) accent.copy(alpha = 0.3f) else second.copy(alpha = 0.3f), r * (0.46f + 0.47f * i / n), style = Stroke(r * 0.47f / n * 0.55f))
        }
        DiscStyle.PETALS -> {
            val n = count(10)
            for (i in 0 until n) rotate(i * 360f / n) {
                drawOval((if (i % 2 == 0) accent else second).copy(alpha = 0.28f), Offset(center.x - r * 0.11f, center.y - r * 0.93f), Size(r * 0.22f, r * 0.6f))
            }
        }
        DiscStyle.BARS -> {
            val n = count(36)
            val inner = maxOf(0.46f, look.centreSize + 0.07f)
            for (i in 0 until n) rotate(i * 360f / n) {
                // Bass to treble and back again, so that there is no seam in the circle.
                val at = i * 2 * BANDS / n
                val band = if (at < BANDS) at else 2 * BANDS - 1 - at
                val level = levels?.get(band.coerceIn(0, BANDS - 1))?.coerceIn(0f, 1f) ?: 0f
                drawLine(mark.copy(alpha = 0.45f + 0.5f * level), center + Offset(0f, -r * inner), center + Offset(0f, -r * (inner + 0.03f + (0.93f - inner) * level)), r * 0.04f, StrokeCap.Round)
            }
        }
        DiscStyle.GALAXY -> {
            val random = Random(3)
            repeat(count(140)) { i ->
                val arm = i % 3
                val t = random.nextFloat()
                val p = polar(center, r * (0.42f + 0.52f * t), arm * 120f + t * 220f + random.nextFloat() * 30f)
                drawCircle((if (arm == 0) accent else if (arm == 1) second else Color.White).copy(alpha = 0.75f), r * (0.006f + random.nextFloat() * 0.012f), p)
            }
        }
        DiscStyle.PINWHEEL -> {
            val n = count(12) / 2 * 2
            for (i in 0 until n step 2) drawArc((if (i % 4 == 0) accent else second).copy(alpha = 0.35f), i * 360f / n, 360f / n, true, center - Offset(face, face) * 0.95f, Size(face, face) * 1.9f)
        }
        DiscStyle.HONEY -> {
            val cell = r * 0.11f / maxOf(0.6f, d)
            var row = 0
            var y = center.y - r
            while (y < center.y + r) {
                var x = center.x - r + if (row % 2 == 0) 0f else cell * 0.87f
                while (x < center.x + r) {
                    val p = Offset(x, y)
                    val from = (p - center).getDistance()
                    if (from < r * 0.93f - cell && from > r * 0.42f) drawPath(polygon(p, 6, cell * 0.85f), line, style = Stroke(r * 0.008f))
                    x += cell * 1.74f
                }
                y += cell * 1.5f
                row++
            }
        }
    }

    val w = r * 0.022f * look.rimWidth
    val edge = r - w / 2
    when (look.rim) {
        Rim.NONE -> Unit
        Rim.SOLID -> drawCircle(accent, edge, style = Stroke(w))
        Rim.DOUBLE -> { drawCircle(accent, edge, style = Stroke(w)); drawCircle(second, edge - w * 2, style = Stroke(w * 0.7f)) }
        Rim.DASHED -> {
            val dash = (2 * PI.toFloat() * edge) / 60f
            drawCircle(accent, edge, style = Stroke(w * 1.4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash * 0.6f, dash * 0.4f))))
        }
        Rim.BEADS -> for (i in 0 until 48) drawCircle(if (i % 2 == 0) accent else second, w, polar(center, r - w, i * 7.5f))
        Rim.TEETH -> drawPath(polygon(center, 40, r, r - w * 2), accent, style = Stroke(w * 0.6f))
    }

    drawShape(look.centre, center, r * look.centreSize, accent)

    // The markers make the turning visible.
    for (i in 0 until look.markers) {
        val step = if (look.markers > 1) i / (look.markers - 1f) else 1f
        val size = r * (0.03f + 0.03f * step) * look.markerSize
        val distance = 0.57f + 0.27f * step
        rotate(i * if (look.markers > 4) 360f / look.markers else 24f) {
            val p = center + Offset(0f, -r * distance)
            when (look.marker) {
                Marker.DOTS -> drawCircle(mark, size, p)
                Marker.STARS -> drawPath(polygon(p, 5, size * 1.6f, size * 0.7f), mark)
                Marker.TRIANGLES -> drawPath(polygon(p, 3, size * 1.5f), mark)
                Marker.SQUARES -> drawRect(mark, p - Offset(size, size), Size(size * 2, size * 2))
                Marker.HEARTS -> drawPath(heart(p, size * 1.3f), mark)
                Marker.LINES -> drawLine(mark, p - Offset(0f, size * 2), p + Offset(0f, size * 2), size, StrokeCap.Round)
                Marker.NOTES -> {
                    drawCircle(mark, size, p + Offset(-size * 0.5f, size))
                    drawLine(mark, p + Offset(size * 0.4f, size), p + Offset(size * 0.4f, -size * 1.8f), size * 0.45f)
                    drawLine(mark, p + Offset(size * 0.4f, -size * 1.8f), p + Offset(size * 1.6f, -size), size * 0.45f, StrokeCap.Round)
                }
            }
        }
    }
}

/** A soft halo around the record; drawn beneath it and not rotated. */
fun DrawScope.drawGlow(look: Look, strength: Float) {
    if (strength <= 0f) return
    val r = size.minDimension / 2
    val colour = Color(look.accent)
    drawCircle(
        Brush.radialGradient(0.78f to colour.copy(alpha = 0.55f * strength), 1f to Color.Transparent, center = center, radius = r * 1.2f),
        r * 1.2f,
    )
}

/** [time] in seconds moves the pattern; 0 is its resting state. */
fun DrawScope.drawBackdrop(look: Look, time: Float = 0f) {
    val back = Color(look.background)
    drawRect(back)
    val s = look.patternStrength
    val a = Color(look.accent).copy(alpha = 0.25f * s)
    val b = Color(look.second).copy(alpha = 0.25f * s)
    val unit = 40.dp.toPx()
    val random = Random(11)
    fun anywhere() = Offset(random.nextFloat() * size.width, random.nextFloat() * size.height)
    /** Moves a height by [shift], wrapping around so that nothing runs out. */
    fun wrap(y: Float, shift: Float) = ((y + shift) % (size.height + unit * 2) + size.height + unit * 2) % (size.height + unit * 2) - unit
    when (look.pattern) {
        Pattern.NONE -> Unit
        Pattern.FADE -> {
            val sway = 0.25f * sin(time * 0.7f)
            drawRect(Brush.verticalGradient(0f to Color(look.second).copy(alpha = 0.55f * s), 0.5f + sway to Color.Transparent, 1f to Color(look.accent).copy(alpha = 0.35f * s)))
        }
        Pattern.DOTS -> {
            val drift = (time * unit * 0.3f) % unit
            var y = unit / 2 - unit + drift
            while (y < size.height) { var x = unit / 2 - unit + drift; while (x < size.width) { drawCircle(a, unit * 0.08f, Offset(x, y)); x += unit }; y += unit }
        }
        Pattern.STRIPES -> {
            var x = -size.height - unit * 1.2f + (time * unit * 0.5f) % (unit * 1.2f)
            while (x < size.width) { drawLine(a, Offset(x, size.height), Offset(x + size.height, 0f), unit * 0.3f); x += unit * 1.2f }
        }
        Pattern.GRID -> {
            val drift = (time * unit * 0.4f) % unit
            var x = drift
            while (x < size.width) { drawLine(a, Offset(x, 0f), Offset(x, size.height), 2f); x += unit }
            var y = drift
            while (y < size.height) { drawLine(b, Offset(0f, y), Offset(size.width, y), 2f); y += unit }
        }
        Pattern.WAVES -> {
            var y = unit
            var i = 0
            while (y < size.height) {
                val path = Path().apply {
                    var x = -unit * 2 + (time * unit * (if (i % 2 == 0) 0.8f else 0.5f)) % (unit * 2)
                    moveTo(x, y)
                    while (x < size.width) { quadraticTo(x + unit / 2, y - unit / 2, x + unit, y); quadraticTo(x + unit * 1.5f, y + unit / 2, x + unit * 2, y); x += unit * 2 }
                }
                drawPath(path, if (i++ % 2 == 0) a else b, style = Stroke(unit * 0.07f))
                y += unit * 1.4f
            }
        }
        Pattern.STARS -> repeat(70) {
            val p = anywhere()
            val radius = unit * (0.06f + random.nextFloat() * 0.18f)
            val twinkle = if (time == 0f) 1f else 0.65f + 0.35f * sin(time * 3f + it * 1.7f)
            drawPath(polygon(p, 4, radius * twinkle, unit * 0.03f), if (it % 2 == 0) a else b)
        }
        Pattern.CONFETTI -> repeat(90) { i ->
            val start = anywhere()
            val turn = random.nextFloat() * 360f
            val fall = unit * (0.8f + random.nextFloat() * 1.4f)
            val p = Offset(start.x + unit * 0.3f * sin(time * 2f + i), wrap(start.y, time * fall))
            rotate(turn + time * 120f, p) { drawRect((if (i % 2 == 0) Color(look.accent) else Color(look.second)).copy(alpha = 0.6f * s), p, Size(unit * 0.25f, unit * 0.1f)) }
        }
        Pattern.BUBBLES -> repeat(28) {
            val radius = unit * (0.2f + random.nextFloat())
            val start = anywhere()
            val p = Offset(start.x + unit * 0.2f * sin(time + it), wrap(start.y, -time * unit * (0.3f + radius / unit * 0.4f)))
            drawCircle(if (it % 2 == 0) a else b, radius, p, style = Stroke(unit * 0.06f))
        }
    }
}
