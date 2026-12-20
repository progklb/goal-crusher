package app.myjournal2.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.random.Random


/** A four-point sparkle centred on [c] with arm length [r]. */
fun DrawScope.sparkle(c: Offset, r: Float, color: Color, halo: Color? = null) {
    if (halo != null) drawCircle(halo, r * 0.75f, c)
    val k = r * 0.18f // how pinched the waist is
    val p = Path().apply {
        moveTo(c.x, c.y - r)
        quadraticTo(c.x + k, c.y - k, c.x + r, c.y)
        quadraticTo(c.x + k, c.y + k, c.x, c.y + r)
        quadraticTo(c.x - k, c.y + k, c.x - r, c.y)
        quadraticTo(c.x - k, c.y - k, c.x, c.y - r)
        close()
    }
    drawPath(p, color)
}

/** A crescent moon: a disc with a bite taken out in [sky] colour. */
fun DrawScope.crescent(c: Offset, r: Float, color: Color, sky: Color) {
    drawCircle(color, r, c)
    drawCircle(sky, r * 0.86f, Offset(c.x + r * 0.42f, c.y - r * 0.28f))
}

@Composable
fun Moon(sky: Color, star: Color, modifier: Modifier = Modifier, size: Dp = 26.dp) {
    Canvas(modifier.size(size)) {
        crescent(center, this.size.minDimension * 0.42f, star, sky)
        sparkle(Offset(this.size.width * 0.86f, this.size.height * 0.18f), this.size.minDimension * 0.14f, Color.White)
    }
}

/**
 * A night sky behind the plum bars: pinprick stars, the odd sparkle and a faint constellation or two,
 * scattered the same way every time for a given [seed]. Between [clearTop] and [clearBottom] only the
 * outer [edge] strips get stars, so labels in that band stay easy to read. [quiet] keeps to faint
 * pinpricks only, for busy bars.
 */
fun Modifier.starField(
    sky: Color,
    star: Color,
    seed: Int = 7,
    clearTop: Dp = 0.dp,
    clearBottom: Dp = 0.dp,
    edge: Dp = 14.dp,
    quiet: Boolean = false,
    /** Where constellations may start, as a fraction of the width (keeps them off a title on the left). */
    figuresFrom: Float = 0f,
    figureSpan: Dp = 70.dp,
    /** Keep this much of the bottom free of stars (e.g. under a row of tabs). */
    clearFromBottom: Dp = 0.dp,
): Modifier = drawWithCache {
    val rnd = Random(seed)
    val unit = 26.dp.toPx()
    val fromBottom = clearFromBottom.toPx()
    val top = if (fromBottom > 0f) size.height - fromBottom else clearTop.toPx()
    val bottom = if (fromBottom > 0f) size.height else clearBottom.toPx()
    val strip = if (fromBottom > 0f) -1f else edge.toPx()
    fun clear(o: Offset, pad: Float = 0f) =
        o.y + pad > top && o.y - pad < bottom && o.x - pad > strip && o.x + pad < size.width - strip
    val n = ((size.width * size.height) / (unit * unit) * (if (quiet) 0.25f else 0.45f)).toInt().coerceAtLeast(12)
    data class Star(val at: Offset, val r: Float, val color: Color, val spark: Boolean)
    val stars = List(n) {
        val spark = !quiet && rnd.nextInt(14) == 0
        Star(
            Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height),
            if (spark) (3 + rnd.nextFloat() * 3).dp.toPx() else (0.5f + rnd.nextFloat() * 1.1f).dp.toPx(),
            (if (rnd.nextInt(3) == 0) star else Color.White).copy(alpha = (if (quiet) 0.15f else 0.25f) + rnd.nextFloat() * 0.5f),
            spark,
        )
    }.filterNot { clear(it.at, it.r) }
    // Faint constellations: a short chain of stars joined by hairlines, kept out of the clear band.
    val span = figureSpan.toPx()
    val room = when {
        fromBottom > 0f -> 0f..(top - 4f).coerceAtLeast(1f)
        bottom > 0f && size.height - bottom > span * 1.2f -> bottom..size.height - span * 0.2f
        else -> 0f..size.height
    }
    val figures = if (quiet) emptyList() else List(if (bottom > 0f && fromBottom == 0f) 1 else 2) {
        var at = Offset(
            maxOf(strip, size.width * figuresFrom) + rnd.nextFloat() * (size.width - span - maxOf(strip, size.width * figuresFrom)).coerceAtLeast(1f),
            room.start + span * 0.3f + rnd.nextFloat() * (room.endInclusive - room.start - span).coerceAtLeast(1f),
        )
        List(5) { i ->
            if (i > 0) at = Offset(
                (at.x + span * (0.12f + rnd.nextFloat() * 0.25f)).coerceAtMost(size.width - 4f),
                (at.y + span * (if (size.width > size.height) rnd.nextFloat() - 0.5f else 0.1f + rnd.nextFloat() * 0.35f)).coerceIn(4f, maxOf(4f, room.endInclusive)),
            )
            at
        }
    }
    val hair = 0.8.dp.toPx()
    val node = 1.6.dp.toPx()
    onDrawBehind {
        drawRect(sky)
        stars.forEach { s -> if (s.spark) sparkle(s.at, s.r, s.color) else drawCircle(s.color, s.r, s.at) }
        figures.forEach { pts ->
            pts.zipWithNext { a, b -> drawLine(star.copy(alpha = 0.3f), a, b, hair) }
            pts.forEachIndexed { i, pt -> drawCircle(star.copy(alpha = if (i == 2) 0.95f else 0.7f), if (i == 2) node * 1.4f else node, pt) }
        }
    }
}

/**
 * A row of moon phases, new → full → new, as a quiet divider under a page title.
 * [lit] is the moon colour, [page] the colour behind (used for the shadowed part).
 */
@Composable
fun MoonPhases(page: Color, lit: Color, modifier: Modifier = Modifier, count: Int = 9) {
    Canvas(modifier.size(width = (count * 24).dp, height = 16.dp)) {
        val step = size.width / count
        val r = size.height * 0.36f
        for (i in 0 until count) {
            val c = Offset(step * (i + 0.5f), size.height / 2)
            val phase = i / (count - 1f)               // 0 new … 0.5 full … 1 new
            val light = 1f - kotlin.math.abs(1f - 2f * phase) // 0 … 1 … 0
            val circle = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r)) }
            clipPath(circle) {
                drawCircle(lit, r, c)
                // The shadow slides off one side as the moon waxes, and back over the other as it wanes.
                val dir = if (phase <= 0.5f) -1f else 1f
                drawCircle(page, r * 1.02f, Offset(c.x + dir * 2f * r * light, c.y))
            }
            drawCircle(lit, r, c, style = Stroke(0.9.dp.toPx()))
            if (i < count - 1) drawCircle(lit.copy(alpha = 0.5f), 0.9.dp.toPx(), Offset(c.x + step / 2, c.y))
        }
    }
}

/**
 * The card edge: a rounded line with sparkles sitting on the top-right and bottom-left corners,
 * and a little trail of star dots running off them like a constellation.
 */
fun Modifier.celestialBorder(line: Color, page: Color, accent: Color, star: Color = line, radius: Dp = 16.dp, width: Dp = 1.5.dp): Modifier =
    drawWithCache {
        val rad = radius.toPx()
        val w = width.toPx()
        val big = 9.dp.toPx()
        val mid = 6.dp.toPx()
        val small = 3.5.dp.toPx()
        val dot = 1.6.dp.toPx()
        val tr = Offset(size.width - rad * 0.55f, rad * 0.55f - big * 0.2f)
        val bl = Offset(rad * 0.55f, size.height - rad * 0.55f + mid * 0.2f)
        onDrawWithContent {
            drawContent()
            drawRoundRect(line, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), CornerRadius(rad), style = Stroke(w))
            // top right: a bright sparkle, a smaller gold one and a trail of dots along the top edge
            sparkle(tr, big, accent, halo = page)
            sparkle(Offset(tr.x - big * 2.1f, tr.y - big * 0.55f), small, star, halo = page)
            listOf(3.4f, 4.4f, 5.1f).forEachIndexed { i, f ->
                drawCircle(page, dot * 1.9f, Offset(tr.x - big * f, 0f + w / 2))
                drawCircle(if (i == 1) star else line, dot, Offset(tr.x - big * f, 0f + w / 2))
            }
            // bottom left: a gold sparkle and two dots up the side
            sparkle(bl, mid, star, halo = page)
            listOf(2.4f, 3.3f).forEach { f ->
                drawCircle(page, dot * 1.9f, Offset(w / 2, bl.y - mid * f))
                drawCircle(line, dot, Offset(w / 2, bl.y - mid * f))
            }
        }
    }
