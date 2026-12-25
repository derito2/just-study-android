package com.dero.juststudykorean.ui.dashboard.streak

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import com.dero.juststudykorean.ui.theme.JustStudyColors
import com.dero.juststudykorean.ui.theme.Tokens
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/** The colors of a level: `C` and `RB` of racha.mjs, from the theme. */
internal class StreakInk(val base: Color, val ink: Color, val core: Color, val four: List<Color>?, val card: Color, val background: Color, val rest: Color, val dark: Boolean)

internal fun streakInk(level: Int, c: JustStudyColors, dark: Boolean): StreakInk {
    val (base, ink, core) = when (level) {
        0 -> Triple(c.kpiGray, c.kpiGrayInk, c.kpiGray) // no heart: only outlines
        1 -> Triple(c.streak7, c.streak7Title, Tokens.Streak7Core)
        2 -> Triple(c.streak15, c.streak15Title, Tokens.Streak15Core)
        3 -> Triple(c.streak30, c.streak30Title, Tokens.Streak30Core)
        4 -> Triple(c.streak50, c.streak50Title, Tokens.Streak50Core)
        5 -> Triple(c.streak70, c.streak70Title, Tokens.Streak70Core)
        6 -> Triple(c.streak100, c.streak100Title, Tokens.Streak100Core)
        7 -> Triple(c.streak150, c.streak150Title, Tokens.Streak150Core)
        else -> Triple(c.streak200, c.streak200Title, Tokens.Streak200Core)
    }
    val four = if (level == 8) listOf(Tokens.Streak200Red, Tokens.Streak200Amber, Tokens.Streak200Cyan, Tokens.Streak200Violet) else null
    return StreakInk(base, ink, core, four, c.kpiFace, c.background, mix(c.kpiFace, c.kpiGray, .4f), dark)
}

private val LEAVES = intArrayOf(2, 3, 4, 5, 6, 7, 11, 15, 20)
private val TAG_FLAME = floatArrayOf(15f, 15.5f, 16.5f, 18f, 19.5f, 21f, 0f, 0f, 0f) // `FH`
private val TAG_FIRE = floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 24f, 26f, 28f) // `FT`
private val CAP_FIRE = floatArrayOf(0f, 30f, 34f, 38f, 44f, 52f, 58f, 62f, 66f) // `FH2`
private val FACES = arrayOf(Face.Asleep, Face.Suspicious, Face.Annoyed, Face.FedUp, Face.Furious, Face.Shouting, Face.Laughing, Face.Laughing, Face.Laughing)
private const val GAP = .0215f // between two leaves, in parts of the reference's edge
private const val R = 17.5f // the edge's corners
private const val EDGE = 1.25f

private fun cl(v: Float, a: Float = 0f, b: Float = 1f) = max(a, min(b, v))
private fun mx(a: Float, b: Float, t: Float) = a + (b - a) * t
private fun ss(v: Float): Float { val t = cl(v); return t * t * (3 - 2 * t) }
private fun bk(v: Float, c: Float = 1.7f): Float { val t = cl(v) - 1; return 1 + (c + 1) * t * t * t + c * t * t }
private fun rnd(i: Int): Float { val x = sin(i * 127.1) * 43758.5; return (x - floor(x)).toFloat() }
private const val Pi = PI.toFloat()

/**
 * The drawing of design/racha-deung/racha.mjs for a card of [w] × [h] dp, function by function and with its same numbers (there the
 * card is 184 × 80). One unit is one dp. Each scene is a function of the time alone, from 0 to [STREAK_END]; [back] is what goes behind
 * the title and the figure, [front] what goes over them. What doesn't change with the time is made here, once.
 */
internal class StreakArt(val w: Float, val h: Float, private val level: Int, private val c: StreakInk) {
    private val cx = w / 2
    private val right = w - 21f // Deung, when he ends at the right
    private val low = h - 80f // from the reference's bottom to this one's
    private val straight = cx - EDGE - R
    private val arc = Pi / 2 * R
    private val side = h - 2 * EDGE - 2 * R
    private val length = 4 * straight + 4 * arc + 2 * side

    /** From parts of the reference's edge to parts of this one: the leaves are always as many dp apart. */
    private val part = 487.96f / length

    /** The edge, from the bottom center to the left and all around. */
    private val loop = Path().apply {
        moveTo(cx, h - EDGE); lineTo(EDGE + R, h - EDGE); corners(90f)
        lineTo(cx, h - EDGE)
    }

    /** The edge from the top left corner to the right, for the zip line. */
    private val fromTop = Path().apply {
        moveTo(EDGE + R, EDGE); corners(270f)
    }

    private fun Path.corners(from: Float) = repeat(4) { i ->
        val a = (from + 90 * i) % 360
        val left = if (a == 90f || a == 180f) EDGE else w - EDGE - 2 * R
        val top = if (a == 180f || a == 270f) EDGE else h - EDGE - 2 * R
        arcTo(Rect(left, top, left + 2 * R, top + 2 * R), a, 90f, false)
    }

    private val loopMeasure = PathMeasure().apply { setPath(loop, false) }
    private val topMeasure = PathMeasure().apply { setPath(fromTop, false) }

    /** `LP`: 401 points of [loop], as in the reference. */
    private val points = FloatArray(802).also { p -> for (i in 0..400) loopMeasure.getPosition(loopMeasure.length * i / 400f).let { p[2 * i] = it.x; p[2 * i + 1] = it.y } }

    private class Spot(val x: Float, val y: Float, val angle: Float)

    private fun at(s: Float): Spot {
        val i = (s * 400).roundToInt().coerceIn(0, 400)
        val a = max(0, i - 1)
        val b = min(400, i + 1)
        return Spot(points[2 * i], points[2 * i + 1], atan2(points[2 * b + 1] - points[2 * a + 1], points[2 * b] - points[2 * a]))
    }

    private val deung = Deung()
    private val scratch = Path()
    private val segment = Path()
    private fun leaf(from: Float, to: Float, wide: Float) = Path().apply { moveTo(from, 0f); quadraticTo(4.5f, -wide, to, 0f); quadraticTo(4.5f, wide, from, 0f); close() }
    private val leaf = leaf(0f, 9.5f, 3.6f)
    // The leaf with its .8 dp edge, and what the edge leaves inside: two fills cost the phone far less than a stroke for each leaf and frame (D0217-10).
    private val leafOut = leaf(-.64f, 10.18f, 4.4f)
    private val leafIn = leaf(.64f, 8.82f, 2.8f)
    private val stem = Stroke(2f, cap = StrokeCap.Round)
    private val thick = Stroke(2.5f, cap = StrokeCap.Round)
    private val leafEdge = Stroke(.8f)

    /** `stroke()`: from 200 days the edge goes through the four colors. */
    private val edgeBrush: Brush = c.four?.let { Brush.linearGradient(it, Offset(0f, h), Offset(w, 0f)) } ?: SolidColor(c.base)
    private val tint = mix(c.background, c.base, .26f)
    private val cordColor = if (c.dark) Color(0xFFBFD9FF) else Color(0xFF86A8E0)

    /** `fc`: the fire's outside, its edge, its middle and its core. */
    private val fireEdge = if (level == 0) Color(0xFF4A5167) else mix(c.base, if (c.dark) Color.Black else Color(0xFF200010), .3f)
    private val fireMiddle = mix(c.base, c.core, .5f)

    private fun leafColor(j: Int) = c.four?.get(j % 4) ?: c.base

    /** The four colors, from the bottom to the top of what is filled with them (`rf`). */
    private fun fill(path: Path): Brush = c.four?.let { four ->
        val b = path.getBounds()
        Brush.verticalGradient(0f to four[0], .45f to four[1], .75f to four[2], 1f to four[3], startY = b.bottom, endY = b.top)
    } ?: SolidColor(c.base)

    fun DrawScope.back(scene: StreakScene, seconds: Float) = layer(scene, seconds, front = false)

    /** The tag, if the scene has one, and all that goes over the text. */
    fun DrawScope.front(scene: StreakScene, seconds: Float) {
        val t = if (seconds >= STREAK_END) 9f else seconds
        if (level > 0 && scene.side) {
            val k = bk(t / .4f)
            val size = Size(36 * k, 26 * k)
            val at = Offset(cx - size.width / 2, h - size.height / 2)
            drawRoundRect(c.background, Offset(at.x - 4, at.y - 4), Size(size.width + 8, size.height + 8), CornerRadius(size.height / 2 + 4))
            drawRoundRect(tint, at, size, CornerRadius(size.height / 2))
        }
        layer(scene, seconds, front = true)
    }

    private fun DrawScope.layer(scene: StreakScene, seconds: Float, front: Boolean) {
        val t = if (seconds >= STREAK_END) 9f else seconds
        if (level == 0) return asleep(t, front)
        when (scene) {
            StreakScene.Frame -> frame(t, front)
            StreakScene.ZipLine -> zipLine(t, front)
            StreakScene.Pendulum -> pendulum(t, front)
            StreakScene.Eats -> eats(t, front)
            StreakScene.Tantrum -> tantrum(t, front)
            StreakScene.Sneeze -> sneeze(t, front)
            StreakScene.Top -> top(t, front)
        }
    }

    // ---------- the pieces ----------

    /** `dim`: the edge at rest. */
    fun DrawScope.rest(color: Color = c.rest, width: Float = 2f) = drawRoundRect(color, Offset(1f, 1f), Size(w - 2, h - 2), CornerRadius(R), style = Stroke(width))

    /** `ln`: the piece of a line from [from] to [to], in parts of its length. */
    private fun DrawScope.piece(m: PathMeasure, from: Float, to: Float, stroke: Stroke) {
        segment.rewind()
        val a = cl(from) * m.length
        val b = cl(to) * m.length
        if (b - a < .01f) drawCircle(edgeBrush, stroke.width / 2, m.getPosition(a)) // a round cap alone
        else { m.getSegment(a, b, segment, true); drawPath(segment, edgeBrush, style = stroke) }
    }

    /** `half`: the edge from the bottom center to both sides; [p] 1: all of it. */
    private fun DrawScope.half(p: Float) {
        if (p <= 0) return
        piece(loopMeasure, 0f, p / 2, stem)
        scale(-1f, 1f, Offset(cx, 0f)) { piece(loopMeasure, 0f, p / 2, stem) }
    }

    /** `bend`: the points of a fire swaying, more the higher they are. */
    private fun sway(points: FloatArray, h: Float, w: Float, am: Float, ph: Float, sy: Float): Path = scratch.apply {
        rewind()
        for (i in points.indices step 2) {
            val u = max(0f, -points[i + 1])
            val x = points[i] * w + am * sin(ph - u * 2.8f) * u.pow(1.4f)
            val y = points[i + 1] * h * sy
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    /** `lum` and `fuego`: the fire of three tongues; it lights at [t0], flickers and stays still. */
    private fun DrawScope.fire(t: Float, t0: Float, x: Float, y: Float, h: Float, end: Float = 1.05f) {
        val e = t - t0
        if (e <= 0) return
        val q = ss((end - e) / .35f)
        val am = .075f * h * exp(-max(0f, e - .2f) * 2.2f) * q
        val sy = 1 + .16f * exp(-max(0f, e - .25f) * 2.6f) * sin((e - .25f) * 15) * q * (if (e > .25f) 1 else 0)
        val ph = e * 13 + x
        val sc = bk(e / .5f, 2f)
        if (sc <= .01f) return
        withTransform({ translate(x, y); scale(sc, sc, Offset.Zero) }) {
            sway(FireOuter, h, h, am, ph, sy).let { drawPath(it, fill(it)); drawPath(it, fireEdge, style = Stroke(h * .035f, join = StrokeJoin.Round)) }
            drawPath(sway(FireMiddle, h * 1.1f, h * .98f, am * .7f, ph + .6f, sy), fireMiddle)
            drawPath(sway(FireCore, h * .95f, h * .85f, am * .4f, ph + 1, sy), c.core)
        }
    }

    /** `gorro`: Deung's fire, over his cap. */
    private fun cap(t: Float, t0: Float, k: Float = 1f, end: Float = 1.1f): DrawScope.() -> Unit = { translate(0f, -57f) { fire(t, t0, 0f, 0f, CAP_FIRE[level] * k, end) } }

    /** `fp`: the flame of the tag. */
    private fun flame(h: Float, sy: Float, bend: Float, ph: Float, s: Float = 1f): Path = scratch.apply {
        rewind()
        for (i in Flame.indices step 2) {
            val u = max(0f, -Flame[i + 1] / .8f)
            val x = Flame[i] * s * h * (1 - .12f * (sy - 1)) + bend * sin(ph - u * 2.6f) * u.pow(1.5f)
            val y = Flame[i + 1] * s * h * sy
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    /** `fTag`: the tag's own fire; from 100 days, with three tongues. */
    private fun DrawScope.tagFire(t: Float, t0: Float) {
        if (level >= 6) { fire(t, t0, cx, h + 10, TAG_FIRE[level]); sparks(t, t0 + .15f, cx, h - 2, 10); return }
        val size = TAG_FLAME[level]
        val e = t - t0
        if (e > 0) {
            val q = ss((1.05f - e) / .35f)
            val am = (size / 15) * 1.3f * exp(-max(0f, e - .2f) * 2.6f) * q
            val sy = 1 + .2f * exp(-max(0f, e - .25f) * 3) * sin((e - .25f) * 15) * q * (if (e > .25f) 1 else 0)
            val ph = e * 13 + 92
            val sc = max(.01f, bk(e / .5f, 2.2f))
            withTransform({ translate(cx, h + size * .4f); scale(sc, sc, Offset.Zero) }) {
                flame(size, sy, am, ph).let { drawPath(it, c.base); drawPath(it, c.ink, style = Stroke(size / 15 * 1.2f, join = StrokeJoin.Round)) }
                translate(0f, -size * .05f) { drawPath(flame(size, sy, am * .6f, ph + 1, .5f), c.core) }
            }
        }
        sparks(t, t0 + .15f, cx, h - 2, 6)
    }

    /** `sp`: loose sparks going up. */
    private fun DrawScope.sparks(t: Float, t0: Float, x: Float, y: Float, n: Int, wide: Float = 26f, high: Float = 24f) {
        if (t >= 2.45f) return
        for (j in 0 until n) {
            val a = (t - t0 - rnd(j) * .25f) / (.5f + rnd(j + 9) * .35f)
            if (a <= 0 || a >= 1) continue
            drawCircle(
                leafColor(j), 1.4f * (1 - a) + .25f, Offset(x + (rnd(j + 3) - .5f) * wide * (.3f + a * .8f), y - a * high * (.6f + rnd(j + 5) * .5f)),
                alpha = (1 - a * a) * ss((2.45f - t) / .3f),
            )
        }
    }

    /** `chispa`: the spark that runs along the edge or the cord. */
    private fun DrawScope.spark(x: Float, y: Float, t: Float) {
        drawCircle(c.base, 6f, Offset(x, y), alpha = .3f)
        drawCircle(Color(0xFFFFFBE6), 3f, Offset(x, y))
        drawCircle(c.ink, 3f, Offset(x, y), style = Stroke(1.2f))
        val g = floor(t * 30).toInt()
        for (i in 0 until 6) {
            val a = rnd(i + g) * 6.28f
            val r = 4 + rnd(i * 3 + g) * 6
            drawCircle(leafColor(i), 1f, Offset(x + cos(a) * r, y + sin(a) * r))
        }
    }

    /** `hojas`: the laurel; [since] is how long ago the pair of leaves j opened, on the left branch (`d` = true) or the right one. */
    private inline fun DrawScope.leaves(t: Float, from: Float = .075f, since: (j: Int, d: Boolean) -> Float) {
        val calm = ss((2.45f - t) / .3f)
        for (d in 1 downTo 0) for (j in 0 until LEAVES[level]) {
            val e = since(j, d == 1)
            if (e <= 0) continue
            val v = (from + j * GAP) * part
            val q = at(if (d == 1) v else 1 - v)
            val a = (q.angle + (if (d == 1) 0f else Pi)) * 57.3f
            val k = max(.01f, bk(e / .35f, 2f))
            val tremble = if (e < .9f) sin(e * 14) * 7 * exp(-e * 4) * calm else 0f
            for (z in 1 downTo -1 step 2) withTransform({ translate(q.x, q.y); rotate(a + z * (38 + tremble), Offset.Zero); scale(k, k, Offset.Zero) }) {
                if (level > 0) { drawPath(leafOut, c.ink); drawPath(leafIn, leafColor(j)) } else drawPath(leaf, c.ink, style = leafEdge)
            }
        }
    }

    /** `abre`: two sparks leave the center and open the laurel. */
    private inner class Opening(private val t: Float, private val t0: Float, speed: Float) {
        private val v = LEAVES[level] * GAP + .075f
        private val lasts = (.42f + LEAVES[level] * .028f) / speed
        private val p = cl((t - t0) / lasts)

        fun DrawScope.laurel() {
            if (p > 0) half(p * v * part * 2)
            leaves(t) { j, _ -> t - t0 - lasts * (.075f + j * GAP) / v }
        }

        fun DrawScope.sparks() {
            if (v * p <= .034f || p >= 1) return
            for (d in 1 downTo 0) at(if (d == 1) v * part * p else 1 - v * part * p).let { spark(it.x, it.y, t) }
        }
    }

    /** `mir`: where he looks to follow ([x], [y]) from ([fromX], [fromY]). */
    private fun towards(x: Float, y: Float, fromX: Float, fromY: Float, k: Float = 6f): Offset {
        val m = hypot(x - fromX, y - fromY).let { if (it == 0f) 1f else it }
        return Offset((x - fromX) / m * k, (y - fromY) / m * k)
    }

    /** `polvo`: the dust of a landing. */
    private fun DrawScope.dust(t: Float, t0: Float) {
        val e = (t - t0) / .4f
        if (e <= 0 || e >= 1) return
        for (d in -1..1 step 2) for (j in 0..1)
            drawCircle(if (c.dark) Color(0xFFAEB8D6) else Color(0xFF9FB0CF), (3 - j) * (1 - e * .6f), Offset(cx + d * (13 + e * (12 + j * 8)), h + 12 - e * (3 + j * 5)), alpha = .8f * (1 - e))
    }

    /** `centro`: Deung in the center, over the bottom edge; [dy] < 0: in the air. */
    private fun DrawScope.center(
        face: Face, on: Float, r: Float = 0f, dx: Float = 0f, dy: Float = 0f, sx: Float = 1f, sy: Float = 1f, look: Offset = Offset.Zero, look2: Offset = look,
        wag: Float = 0f, back: Boolean = false, fire: DrawScope.() -> Unit = {},
    ) {
        drawRect(c.card, Offset(cx - 14, h - 3.2f), Size(28f, 3.2f))
        drawRoundRect(c.background, Offset(cx - 13.5f, h - 15.5f), Size(27f, 30.5f), CornerRadius(11f), alpha = 1 - cl(abs(dy) / 3))
        with(deung) { draw(cx + dx, h - .5f + dy, .241f, face, on, r, sx, sy, look, look2, wag = wag, back = back, fire = fire) }
    }

    /** `dormC`: under 7 days there is no scene. */
    private fun DrawScope.asleep(t: Float, front: Boolean) {
        if (front) center(Face.Asleep, on = 0f, r = 6f)
        else { rest(); leaves(t) { j, _ -> t - .3f - j * .1f } }
    }

    // ---------- the scenes, `D` ----------

    private fun DrawScope.frame(t: Float, front: Boolean) {
        // Where his cord hangs, in parts of the edge (.6445 in the reference).
        val s = (straight + 2 * arc + side + right - EDGE - R - .5f) / length
        val p = cl((t - .3f) / .95f)
        val burnt = cl((t - 1.25f) / .18f)
        val q = at(s * p)
        val y = 28 + 13 * bk((t - 1.44f) / .5f, 2f)
        if (front) {
            tagFire(t, .05f)
            if (p > 0 && p < 1) spark(q.x, q.y, t)
            if (t >= 1.25f && t < 1.43f) spark(right, mx(1f, y - 16, burnt), t)
            return sparks(t, 1.46f, right, 22f, 9, 24f, 20f)
        }
        val on = ss((t - 1.43f) / .15f)
        val swing = if (t < 1.43f) 2.5f * p * sin(t * 26) else 7 * sin(t * 7) * ss((2.35f - t) / .7f)
        val face = if (p < .3f) Face.Annoyed else if (p < .6f) Face.Suspicious else if (t < 1.75f) Face.Scared else FACES[level]
        if (t < 1.43f) rest(cordColor, 2.2f) else rest()
        piece(loopMeasure, 0f, s * p, thick)
        if (t > 1.43f) piece(loopMeasure, s, s + (1 - s) * ss((t - 1.43f) / .4f), thick)
        leaves(t, .062f) { j, d -> if (d) t - .3f - .95f * (.062f + j * GAP) * part / s else t - 1.45f - j * .035f }
        rotate(if (burnt < 1) swing * .5f else 0f, Offset(right, 1f)) {
            with(deung) {
                draw(
                    right, y, .25f, face, on = .55f + .45f * on, r = if (burnt >= 1) swing else 0f, cord = if (burnt < 1) max(0f, (y - 1) / .25f - 58 - burnt * 48) else 0f, wag = swing * .7f,
                    sweat = if (p > .55f && t < 1.43f) cl((p - .55f) * 3) else 0f, look = if (t < 1.43f) towards(q.x, q.y, right, 28f) else if (t < 1.75f) Offset(0f, -6f) else Offset.Zero,
                    sy = 1 + .12f * sin(Pi * cl((t - 1.43f) / .25f)), fire = cap(t, 1.43f),
                )
            }
        }
    }

    private fun DrawScope.zipLine(t: Float, front: Boolean) {
        val x = mx(24f, right, ss((t - .1f) / .9f))
        val v = sin(Pi * cl((t - .1f) / .9f))
        val chaser = min(x - 6 * (1 - cl((t - .95f) / .1f)), mx(14f, right, cl((t - .2f) / .85f)))
        val burnt = cl((t - 1.05f) / .18f)
        val y = 28 + 13 * bk((t - 1.24f) / .5f, 2f)
        if (front) {
            tagFire(t, 1.35f)
            if (t > .2f && t < 1.05f) spark(chaser, if (chaser < 19) 6f else EDGE, t)
            if (t >= 1.05f && t < 1.23f) spark(right, mx(1f, y - 16, burnt), t)
            return sparks(t, 1.26f, right, 22f, 9, 24f, 20f)
        }
        val reached = (right - EDGE - R) / length
        val p = if (t < 1.05f) max(0f, (chaser - EDGE - R) / length) else reached + (1 - reached) * ss((t - 1.25f) / .75f)
        val on = ss((t - 1.23f) / .15f)
        val lean = if (t < 1.05f) -15 * v + 10 * sin((t - .95f) * 14) * ss((t - .9f) / .1f) else 0f
        val swing = 7 * sin(t * 7) * ss((2.2f - t) / .7f)
        rest()
        piece(topMeasure, 0f, p, thick)
        leaves(t, .062f) { j, _ -> t - 1.3f - j * .04f }
        rotate(if (burnt < 1) -lean else 0f, Offset(x, 1f)) {
            if (burnt < 1) drawCircle(cordColor, 2.6f, Offset(x, 1.5f))
            with(deung) {
                draw(
                    x, y, .25f, if (t < 1.55f) Face.Scared else FACES[level], on = .6f + .4f * on, r = if (burnt >= 1) swing else 0f, cord = if (burnt < 1) max(0f, (y - 1) / .25f - 58 - burnt * 48) else 0f,
                    wag = if (t < 1.05f) -10 * v else swing * .7f, sweat = if (t > .3f && t < 1.23f) .4f + .6f * abs(sin(t * 9)) else 0f,
                    look = if (t < 1.05f) Offset(-6f, -2f) else if (t < 1.55f) Offset(0f, -6f) else Offset.Zero, fire = cap(t, 1.23f),
                )
            }
        }
    }

    private fun DrawScope.pendulum(t: Float, front: Boolean) {
        val long = 63.5f
        val falls = 1.18f
        val r = if (t < .05f) -66f else -66 * cos((t - .05f) * 6.1f) * exp(-max(0f, t - .45f) * 2.1f) * (1 - ss((t - .95f) / .22f))
        val x = cx + long * sin(r * Pi / 180)
        val y = 1 + long * cos(r * Pi / 180)
        val burnt = cl((t - .78f) / .34f)
        val down = t >= falls
        val face = if (t < .35f) Face.Annoyed else if (t < 1.55f) Face.Scared else FACES[level]
        val opening = Opening(t, falls + .14f, 1.25f)
        if (!front) {
            rest()
            with(opening) { laurel() }
            if (!down) {
                drawLine(cordColor, Offset(mx(cx, x, burnt * .78f), mx(1f, y, burnt * .78f)), Offset(mx(cx, x, .79f), mx(1f, y, .79f)), 1.5f, StrokeCap.Round)
                with(deung) { draw(x, y, .241f, face, on = .6f, r = -r, wag = -r * .12f, look = if (t < .78f) Offset(if (r < 0) 5f else -5f, 3f) else Offset(0f, -6f)) }
            }
            return
        }
        if (down) {
            val k = cl((t - falls) / .12f)
            val squash = sin(Pi * cl((t - falls - .1f) / .22f))
            val calm = ss((2.3f - t) / .7f)
            center(
                face, on = .6f + .4f * ss((t - falls - .1f) / .15f), dy = mx(1 + long, h - .5f, k * k) - (h - .5f), sx = 1 + .2f * squash, sy = 1 - .2f * squash,
                look = if (t < 1.55f) Offset(0f, -6f) else Offset.Zero, r = 5 * sin(t * 8) * calm, wag = 6 * sin(t * 8) * calm, fire = cap(t, falls + .12f, .76f),
            )
            dust(t, falls + .1f)
            with(opening) { sparks() }
        } else if (t > .78f) spark(mx(cx, x, burnt * .78f), mx(1f, y, burnt * .78f), t)
        else if (t > .6f) spark(cx, EDGE, t)
        sparks(t, falls + .16f, cx, h - 18, 8, 26f, 18f)
    }

    private fun DrawScope.eats(t: Float, front: Boolean) {
        val p = cl((t - .12f) / .98f)
        val eaten = 1.1f
        val burp = 1.62f
        if (!front) {
            rest()
            if (p > 0) piece(loopMeasure, 0f, p, thick)
            return leaves(t) { j, d -> val v = (.075f + j * GAP) * part; t - .12f - .98f * (if (d) v else 1 - v) - .04f }
        }
        val q = at(p)
        val full = ss((t - eaten - .08f) / .2f) * (1 - ss((t - burp) / .12f))
        val open = t > .92f && t < eaten + .05f
        val face = if (t < .1f) Face.FedUp else if (t < .92f) Face.Watching else if (open) Face.Biting else if (t < burp) Face.Full else if (t < burp + .22f) Face.Shouting else FACES[level]
        val chew = if (t > eaten + .05f && t < burp) sin(t * 34) * 1.5f else 0f
        center(
            face, on = .6f + .4f * ss((t - eaten) / .3f), r = if (open) 10 * ss((t - .92f) / .1f) else chew, dx = if (open) 2 * ss((t - .92f) / .1f) else 0f, sx = 1 + .2f * full,
            sy = 1 + .05f * full + .16f * sin(Pi * cl((t - burp) / .25f)), look = if (t < eaten) towards(q.x, q.y, cx, h - 1, 6.5f) else if (t < burp) Offset(0f, -5f) else Offset.Zero, wag = chew * 2,
            fire = cap(t, burp, .76f * (if (t < burp + .3f) 1.25f - .25f * ss((t - burp - .1f) / .2f) else 1f), .65f),
        )
        if (p > 0 && p < .985f) spark(q.x, q.y, t)
        sparks(t, burp + .02f, cx, h - 18, 10, 28f, 24f)
    }

    private fun DrawScope.tantrum(t: Float, front: Boolean) {
        val first = .54f
        val second = 1.12f
        if (front) { dust(t, first); dust(t, second); return sparks(t, second + .03f, cx, h - 18, 10, 32f, 22f) }
        val j1 = cl((t - .2f) / .34f)
        val j2 = cl((t - .72f) / .4f)
        val up = (if (j1 < 1) 11 * sin(Pi * j1) else 0f) + (if (j2 < 1) 15 * sin(Pi * j2) else 0f)
        val squash = sin(Pi * cl((t - .06f) / .14f)) * .6f + sin(Pi * cl((t - first) / .17f)) + sin(Pi * cl((t - second) / .24f)) * 1.2f
        fun shake(e: Float, a: Float) = if (e > 0) a * sin(e * 48) * exp(-e * 9) else 0f
        val vy = shake(t - first, 1.8f) + shake(t - second, 2.8f)
        val n = LEAVES[level]
        val half = ceil(n / 2f).toInt()
        val face = if (t < .2f) Face.FedUp else if (t < .54f) Face.Annoyed else if (t < 1.5f) Face.Furious else FACES[level]
        val grown = if (t < first) 0f else if (t < second) .5f * ss((t - first) / .25f) else .5f + .5f * ss((t - second) / .4f)
        translate(0f, vy) {
            rest()
            if (grown > 0) half(grown * (n * GAP + .075f) * part * 2)
            leaves(t) { j, _ -> if (j < half) t - first - .02f - j * .022f else t - second - .02f - (j - half) * .03f }
        }
        // Behind the figure: he jumps over it.
        center(
            face, on = .6f + .4f * ss((t - second) / .12f), dy = -up + vy * .5f, sx = 1 + .17f * squash, sy = 1 - .17f * squash + (if (up > 2) .08f else 0f), wag = up * .4f * sin(t * 20),
            look = if (t < second) Offset(0f, 2f) else Offset.Zero, fire = cap(t, second, .76f),
        )
    }

    private fun DrawScope.sneeze(t: Float, front: Boolean) {
        val s = 1.02f
        val opening = Opening(t, s, 1.7f)
        if (!front) { rest(); return with(opening) { laurel() } }
        val u = cl((t - .08f) / .5f)
        val x = cx + sin(u * 9) * 17 * (1 - u)
        val y = mx(h - 28, h, ss(u))
        val holds = if (t < s) ss((t - .6f) / .36f) else 0f
        val burst = if (t >= s) exp(-(t - s) * 7) else 0f
        val face = if (t < .1f) Face.FedUp else if (t < .62f) Face.Watching else if (t < s) Face.Sneezing else if (t < s + .22f) Face.Shouting else if (t < 1.5f) Face.Dizzy else FACES[level]
        val crossed = t >= .55f && t < .62f
        val dizzy = t < 1.5f && t > s + .2f
        val look = if (t < .55f) towards(x, y, cx, h - 3) else if (crossed) Offset(5.5f, 4f) else if (dizzy) Offset(4f, 2f) else Offset.Zero
        center(
            face, on = .6f + .4f * ss((t - s) / .1f), r = if (t < s) -9 * holds + sin(t * 50) * holds * 1.6f else 7 * burst * cos((t - s) * 20), dy = -3 * holds,
            sx = 1 - .06f * holds + .26f * burst, sy = 1 + .12f * holds - .22f * burst, look = look, look2 = if (crossed) Offset(-5.5f, 4f) else if (dizzy) Offset(-4f, -2f) else look,
            wag = 10 * burst + (if (t > s) 4 * sin(t * 8) * ss((2.3f - t) / .7f) else 0f), fire = cap(t, s, .76f),
        )
        if (t < .66f && t > .08f) spark(x, y + 2, t)
        if (burst > .15f) for (d in -1..1 step 2) for (j in 0..2) {
            val from = Offset(cx + d * (15 + (1 - burst) * 14), h + (j - 1) * 5)
            drawLine(if (c.dark) Color(0xFFFFF3D0) else Color(0xFFB98A2A), from, Offset(from.x + d * (5 + 4 * burst), from.y), 1.7f, StrokeCap.Round, alpha = burst)
        }
        with(opening) { sparks() }
        sparks(t, s + .03f, cx, h - 18, 9, 30f, 20f)
    }

    private fun DrawScope.top(t: Float, front: Boolean) {
        val t0 = .15f
        val t1 = 1.3f
        val opening = Opening(t, t0 + .25f, .8f)
        if (!front) { rest(); return with(opening) { laurel() } }
        val u = cl((t - t0) / (t1 - t0))
        val turn = 4 * 2 * Pi * (1 - (1 - u).pow(2.2f))
        val spins = u > 0 && u < 1
        val v = 1 - u
        val cos = cos(turn)
        val dizzy = !spins && t > t1 && t < 1.75f
        center(
            if (t < t0) Face.FedUp else if (spins) Face.Scared else if (t < 1.75f) Face.Dizzy else FACES[level], on = .6f + .4f * ss((t - t0) / .2f), back = spins && cos < 0,
            sx = if (spins) max(.16f, abs(cos)) else 1f, dy = if (spins) -3 * sin(Pi * u) else 0f,
            r = if (spins) 4 * sin(t * 22) * v else 9 * sin((t - t1) * 9) * exp(-max(0f, t - t1) * 2.6f) * ss((2.4f - t) / .5f), wag = if (spins) 9 * sin(turn) * v else 0f,
            look = if (dizzy) Offset(5 * cos(t * 14), 5 * sin(t * 14)) else Offset.Zero, look2 = if (dizzy) Offset(5 * cos(t * 14 + 2), 5 * sin(t * 14 + 2)) else Offset.Zero,
            fire = cap(t, t0 + .15f, .76f),
        )
        if (spins) for (s in 0..2) whirl(16f + s * 2, h - 8 + s * 7, turn * 16 - s * 20, .9f * v)
        with(opening) { sparks() }
        sparks(t, .35f, cx, h - 4, 8, 50f, 20f)
        sparks(t, .75f, cx, h - 4, 8, 50f, 20f)
    }

    /** A line around the spinning top: dashes of 14 every 74, [ahead] along its ellipse. */
    private fun DrawScope.whirl(rx: Float, y: Float, ahead: Float, alpha: Float) {
        val m = PathMeasure()
        segment.rewind()
        segment.arcTo(Rect(cx - rx, y - 3, cx + rx, y + 3), 0f, 180f, true)
        segment.arcTo(Rect(cx - rx, y - 3, cx + rx, y + 3), 180f, 180f, false)
        m.setPath(segment, false)
        val dash = scratch
        dash.rewind()
        var from = ((ahead % 74) + 74) % 74 - 74
        while (from < m.length) { m.getSegment(max(0f, from), min(m.length, from + 14), dash, true); from += 74 }
        drawPath(dash, c.base, alpha = alpha, style = Stroke(1.2f))
    }
}
