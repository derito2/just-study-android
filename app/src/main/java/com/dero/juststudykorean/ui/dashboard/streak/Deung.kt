package com.dero.juststudykorean.ui.dashboard.streak

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import kotlin.math.PI
import kotlin.math.sqrt
import kotlin.math.tan

// Deung of the Study streak: design/racha-deung/racha.mjs, `ojo`, `ceja`, `BOCA`, `CARA` and `deung`, with its same numbers. His own
// colors stay here: they are his, not the theme's. He is not the Deung of Games.

private val Line = Color(0xFF06143C)
private val Dark = Color(0xFF450A17)
private val Teeth = Color(0xFFFFF8EA)

private fun svg(d: String): Path = PathParser().parsePathString(d).toPath()
private fun round(w: Float) = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)
private fun cap(w: Float) = Stroke(w, cap = StrokeCap.Round)

/** One stroke or fill of a mouth. */
private class Part(d: String, val color: Color = Line, val stroke: Stroke? = null) { val path = svg(d) }

private val GrowlLip = "M-15 30.5C-15 21 -8 17 2 16.5C11 17 15 20 15 27.5C8 26 -6 27 -15 30.5Z"
private val ShoutLip = "M-15 15Q0 11 14.5 16C14 27 13.5 33 10 37.5C3 41.5 -6 40.5 -11.5 35.5C-15 30 -15.5 24 -15 15Z"
private val LaughLip = "M-22 14.5Q0 20 22 14.5C19 28 10 34.5 0 34.5C-10 34.5 -19 28 -22 14.5Z"

private enum class Mouth(vararg val parts: Part) {
    Annoyed(Part("M-12 26.5Q0 17.5 12 26.5", stroke = round(3.8f))),
    Flat(Part("M-8 24H8", stroke = round(3.8f))),
    Crooked(Part("M-8 26.5Q3 26 10 21", stroke = round(3.8f))),
    Asleep(Part("M-5 24Q0 27.5 5 24", stroke = round(3.2f))),
    Wavy(Part("M-11 25Q-7 19.5 -3.5 23.5T4 23.5T11 22.5", stroke = round(3.6f))),
    Tight(Part("M-6 25Q-3 22.5 0 25T6 25", stroke = round(3.6f))),
    O(
        Part("M-5 25A5 6.5 0 0 1 5 25A5 6.5 0 0 1 -5 25Z", Dark),
        Part("M-5 25A5 6.5 0 0 1 5 25A5 6.5 0 0 1 -5 25Z", stroke = Stroke(3.4f)),
    ),
    Growl(
        Part(GrowlLip, Dark),
        Part("M-13 21.5C-8 17 9 15.5 14 21L14 22.8Q0 20 -13.5 25.5Z", Teeth),
        Part("M-6 18V23.5M1.5 17V21.8M8 17.5V22.3", Dark, Stroke(1f)),
        Part(GrowlLip, stroke = round(3.4f)),
    ),
    Shout(
        Part(ShoutLip, Dark),
        Part("M-9 36.5Q0 27.5 9.5 37.5Q0 42.5 -9 36.5Z", Color(0xFFE4596B)),
        Part("M-14 15.5Q0 11.5 13.8 16.5L13 21.5Q0 16.5 -14 20.5Z", Teeth),
        Part("M-7 14V19M1 13.5V18.3M8 14.5V19.5", Dark, Stroke(1f)),
        Part(ShoutLip, stroke = round(3.6f)),
    ),
    Laugh(
        Part(LaughLip, Teeth),
        Part("M-13 28.5Q0 32 13 28.5Q7 34.5 0 34.5Q-7 34.5 -13 28.5Z", Dark),
        Part(LaughLip, stroke = round(3.8f)),
    ),
}

private enum class Eyes { Open, Shut, Squeezed }

/** `CARA`: the left eye's and the right one's lids (0..1), their tilt, the brows' height and angle, the mouth and the iris. */
internal enum class Face(
    private val eyes: Eyes, private val mouth: Mouth, private val browY: List<Float>, private val browTilt: List<Float>,
    private val lid: List<Float> = none, private val low: List<Float> = none, private val tilt: List<Float> = none, private val iris: Float = 7f,
    private val vein: Boolean = false, private val blush: Boolean = false, private val full: Boolean = false,
) {
    Annoyed(Eyes.Open, Mouth.Annoyed, listOf(-13.5f, -13.5f), listOf(-22f, -22f), lid = listOf(.2f, .2f), tilt = listOf(.32f, -.32f)),
    Suspicious(Eyes.Open, Mouth.Crooked, listOf(-12f, -22f), listOf(-12f, 10f), lid = listOf(.48f, .08f), low = listOf(.22f, 0f), tilt = listOf(.14f, 0f)),
    FedUp(Eyes.Open, Mouth.Flat, listOf(-14.5f, -14.5f), listOf(3f, 3f), lid = listOf(.42f, .42f)),
    Furious(Eyes.Open, Mouth.Growl, listOf(-12.5f, -12.5f), listOf(-30f, -30f), lid = listOf(.3f, .3f), low = listOf(.12f, .12f), tilt = listOf(.5f, -.5f), iris = 5.8f, vein = true),
    Shouting(Eyes.Open, Mouth.Shout, listOf(-16.5f, -16.5f), listOf(-34f, -34f), lid = listOf(.17f, .17f), tilt = listOf(.5f, -.5f), iris = 4.6f, vein = true),
    Laughing(Eyes.Open, Mouth.Laugh, listOf(-18f, -18f), listOf(-10f, -10f), lid = listOf(.36f, .36f), low = listOf(.2f, .2f), tilt = listOf(.13f, -.13f), blush = true),
    Scared(Eyes.Open, Mouth.O, listOf(-24f, -24f), listOf(12f, 12f), iris = 2.8f),
    Watching(Eyes.Open, Mouth.Flat, listOf(-21f, -21f), listOf(4f, 4f), lid = listOf(.1f, .1f)),
    Biting(Eyes.Open, Mouth.Shout, listOf(-25f, -25f), listOf(6f, 6f), iris = 6f),
    Full(Eyes.Open, Mouth.Tight, listOf(-21f, -21f), listOf(14f, 14f), lid = listOf(.12f, .12f), low = listOf(.12f, .12f), tilt = listOf(-.2f, .2f), iris = 4f, full = true),
    Sneezing(Eyes.Squeezed, Mouth.O, listOf(-13f, -13f), listOf(-16f, -16f)),
    Dizzy(Eyes.Open, Mouth.Wavy, listOf(-19f, -19f), listOf(10f, 10f), lid = listOf(.18f, .18f), iris = 5.5f),
    Asleep(Eyes.Shut, Mouth.Asleep, listOf(-15f, -15f), listOf(8f, 8f));

    fun DrawScope.draw(skin: Color, skinEdge: Color, look: Offset, look2: Offset, scratch: Path) {
        if (full) for (d in Sides) drawOval(Color(0xFFFF8F8A), Offset(d * 24f - 11f, 11f), Size(22f, 18f), alpha = .85f)
        when (eyes) {
            Eyes.Squeezed -> { drawPath(SqueezedL, Line, style = round(3.8f)); drawPath(SqueezedR, Line, style = round(3.8f)) }
            Eyes.Shut -> { drawPath(ShutL, Line, style = cap(3.6f)); drawPath(ShutR, Line, style = cap(3.6f)) }
            Eyes.Open -> for (i in 0..1) eye(if (i == 0) -15.4f else 15.4f, lid[i], low[i], tilt[i], if (i == 0) look else look2, iris, skin, skinEdge, scratch)
        }
        for (i in 0..1) withTransform({ translate((if (i == 0) -1 else 1) * 15.5f, browY[i]); scale(if (i == 0) -1f else 1f, 1f, Offset.Zero); rotate(browTilt[i], Offset.Zero) }) {
            drawPath(Brow, Line, style = round(7.2f))
            drawPath(BrowLight, Color(0xFF2A3568), style = cap(1.7f))
        }
        for (p in mouth.parts) if (p.stroke == null) drawPath(p.path, p.color) else drawPath(p.path, p.color, style = p.stroke)
    }

    /** What goes over the face, after the sweat. */
    fun DrawScope.extras() {
        if (blush) for (d in Sides) for (j in 0..2) { val x = d * 33f + (j - 1) * 4.5f - 1.5f; drawLine(Color(0xFF8C1A34), Offset(x, 16f), Offset(x + 3f, 10f), 1.7f, StrokeCap.Round) }
        if (vein) translate(27f, -31f) { drawPath(Vein, Color(0xFFFFDF9A), style = cap(2.6f)) }
    }
}

private val none = listOf(0f, 0f)
private val Sides = intArrayOf(-1, 1)
private val SqueezedL = svg("M-23 -12L-9 -5.5L-23 1")
private val SqueezedR = svg("M23 -12L9 -5.5L23 1")
private val ShutL = svg("M-25.4 -5Q-15.4 4 -5.4 -5")
private val ShutR = svg("M5.4 -5Q15.4 4 25.4 -5")
private val Brow = svg("M11 -.8Q0 -3.6 -9.5 1.6")
private val BrowLight = svg("M9 -1.8Q0 -4.2 -7 .8")
private val Vein = svg("M-6.5 -2Q-2 -1.5 -2 -6.5M6.5 -2Q2 -1.5 2 -6.5M-6.5 2.5Q-2 2 -2 6.5M6.5 2.5Q2 2 2 6.5")
private val Ribs = svg("M-15 -45.5C-22 -18 -22 18 -15 45.5M15 -45.5C22 -18 22 18 15 45.5M-32 -39C-41 -16 -41 18 -31 39M32 -39C41 -16 41 18 31 39")
private val Shine = svg("M-32.5 -27.5Q-37.5 -14 -37 5")
private val Sweat = svg("M0 -9C5 -2 6 2 6 4A6 6 0 0 1 -6 4C-6 2 -5 -2 0 -9Z")

/** `ojo`: [lid] and [low] close it from above and below (0..1), [tilt] in radians. */
private fun DrawScope.eye(cx: Float, lid: Float, low: Float, tilt: Float, look: Offset, iris: Float, skin: Color, skinEdge: Color, scratch: Path) = translate(cx, -5.7f) {
    val r = 13.3f
    val up = -r + 2 * r * lid
    val down = r - 2 * r * low
    val t = tan(tilt)
    drawCircle(skin, r + .8f, Offset.Zero)
    drawCircle(skinEdge, r + .8f, Offset.Zero, style = Stroke(1f))
    val gap = if (low != 0f) 0f else 3f
    scratch.rewind()
    scratch.moveTo(-r - 2, up + t * (-r - 2)); scratch.lineTo(r + 2, up + t * (r + 2))
    scratch.lineTo(r + 2, down + gap + t * (r + 2)); scratch.lineTo(-r - 2, down + gap + t * (-r - 2)); scratch.close()
    clipPath(scratch) {
        drawCircle(Color(0xFFFFFDF6), r, Offset.Zero)
        drawCircle(Line, r, Offset.Zero, style = Stroke(1.8f))
        val ring = r - .9f
        val from = (r * 3.2f / ring * 180 / PI).toFloat()
        drawArc(Color(0xFFE6CDB9), from, 360f - from, false, Offset(-ring, -ring), Size(2 * ring, 2 * ring), .75f, Stroke(2.4f))
        translate(look.x, look.y) {
            drawCircle(Color(0xFFC87A1C), iris, Offset.Zero)
            drawCircle(Color(0xFF4A1D12), iris, Offset.Zero, style = Stroke(1.3f))
            drawCircle(Line, iris * .6f, Offset.Zero)
            drawCircle(Color.White, iris * .3f, Offset(-iris * .32f, -iris * .32f))
        }
    }
    if (lid != 0f) chord(up, t, r)
    if (low != 0f) chord(down, t, r)
}

/** The edge of a lid: the chord of y = [h] + [t]·x in the circle. */
private fun DrawScope.chord(h: Float, t: Float, r: Float) {
    val a = 1 + t * t
    val b = 2 * t * h
    val d = b * b - 4 * a * (h * h - r * r)
    if (d <= 0f) return
    val q = sqrt(d)
    val x1 = (-b - q) / 2 / a
    val x2 = (-b + q) / 2 / a
    drawLine(Line, Offset(x1, h + t * x1), Offset(x2, h + t * x2), 1.9f, StrokeCap.Round)
}

/** `deung`: from the center of his body, 88 wide. [on] 0..1: asleep and out, or lit. */
internal class Deung {
    private val scratch = Path()
    private val fringe = Path()
    private var litFor = Float.NaN
    private lateinit var body: Brush
    private lateinit var glow: Brush
    private val foot = navy(45f, 58f)
    private val top = navy(-59.5f, -45f)

    private fun navy(from: Float, to: Float) = Brush.verticalGradient(listOf(Color(0xFF2A3870), Color(0xFF101A40)), from, to)

    fun DrawScope.draw(
        x: Float, y: Float, s: Float, face: Face, on: Float = 1f, r: Float = 0f, sx: Float = 1f, sy: Float = 1f, look: Offset = Offset.Zero, look2: Offset = look,
        cord: Float = 0f, wag: Float = 0f, sweat: Float = 0f, back: Boolean = false, fire: DrawScope.() -> Unit = {},
    ) = withTransform({ translate(x, y); rotate(r, Offset.Zero); scale(s * sx, s * sy, Offset.Zero) }) {
        val edge = mix(Color(0xFF4A3A50), Color(0xFF6E1526), on)
        val gold = mix(Color(0xFFA3966F), Color(0xFFF3BE63), on)
        if (litFor != on) {
            litFor = on
            body = Brush.linearGradient(
                0f to mix(Color(0xFF7D6A80), Color(0xFFF2616B), on), .48f to mix(Color(0xFF66536B), Color(0xFFE5484D), on), 1f to mix(Color(0xFF3F3350), Color(0xFF98283A), on),
                start = Offset(-44f, -44f), end = Offset(44f, 48f),
            )
            glow = Brush.radialGradient(listOf(Color(0xFFFF9D4D).copy(alpha = .85f * on), Color(0x00FF9D4D)), Offset(0f, 8f), 34f)
        }
        if (cord != 0f) drawLine(Color(0xFFBFD9FF), Offset(0f, -58f), Offset(0f, -58f - cord), 5f, StrokeCap.Round)
        fringe.rewind()
        fringe.moveTo(-9f, 60f); fringe.quadraticTo(-9.5f + wag * .4f, 72f, -14 + wag, 83f)
        fringe.moveTo(0f, 60f); fringe.quadraticTo(wag * .4f, 74f, wag, 87f)
        fringe.moveTo(9f, 60f); fringe.quadraticTo(9.5f + wag * .4f, 72f, 14 + wag, 83f)
        drawPath(fringe, gold, style = cap(5f))
        fire()
        drawRoundRect(body, Offset(-44f, -46.5f), Size(88f, 93f), CornerRadius(34f))
        drawRoundRect(edge, Offset(-44f, -46.5f), Size(88f, 93f), CornerRadius(34f), style = Stroke(1.8f))
        drawPath(Ribs, edge, alpha = .42f, style = Stroke(2.2f))
        drawCircle(glow, 34f, Offset(0f, 8f))
        drawPath(Shine, Color(0xFFFFD3D6), alpha = .35f + .4f * on, style = cap(5.4f))
        drawRoundRect(foot, Offset(-20.5f, 45f), Size(41f, 13f), CornerRadius(5f))
        drawLine(gold, Offset(-14.5f, 52.8f), Offset(14.5f, 52.8f), 2.6f, StrokeCap.Round)
        drawRoundRect(top, Offset(-24.6f, -59.5f), Size(49.2f, 14.5f), CornerRadius(5f))
        drawLine(gold, Offset(-18.5f, -50.5f), Offset(18.5f, -50.5f), 2.6f, StrokeCap.Round)
        if (back) return@withTransform
        with(face) { draw(mix(Color(0xFF5A4660), Color(0xFFD9444D), on), mix(Color(0xFF3C2F48), Color(0xFF9E2433), on), look, look2, scratch) }
        if (sweat != 0f) translate(35f, -34 + sweat * 14) { drawPath(Sweat, Color(0xFFA9D8FF)); drawPath(Sweat, Color(0xFF3F7FD0), style = Stroke(1.3f)) }
        with(face) { extras() }
    }
}

/** `mc`: [a] to [b] in plain sRGB, as in the reference (Compose's `lerp` goes through Oklab). */
internal fun mix(a: Color, b: Color, t: Float) = Color(a.red + (b.red - a.red) * t, a.green + (b.green - a.green) * t, a.blue + (b.blue - a.blue) * t)
