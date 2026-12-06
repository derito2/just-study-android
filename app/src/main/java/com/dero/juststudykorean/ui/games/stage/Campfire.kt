package com.dero.juststudykorean.ui.games.stage

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.dero.juststudykorean.ui.theme.Motion
import com.dero.juststudykorean.ui.theme.Tokens
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// design/games-ajustes-2.md GA-34: the streak is a campfire on the plateau, left of Beom. Base centred on (104, 166) of
// the 411 × 196 dp scene; it grows up to y = 92 at a streak of 15. Colours: the games' tokens, white and action only.

/** The campfire's state: none under a streak of 2, then 2…15 (15 and more look the same). */
internal fun fireLevel(streak: Int): Int = if (streak < 2) 0 else minOf(streak, 15)

/** The flame's width × height in dp for a state (no flame at 2 and 3). */
internal fun flameSize(level: Int): Pair<Float, Float> = when (level) {
    4 -> 8f to 12f; 5 -> 12f to 18f; 6 -> 14f to 22f; 7 -> 16f to 26f; 8 -> 18f to 30f; 9 -> 20f to 34f; 10 -> 22f to 38f
    11 -> 26f to 44f; 12 -> 30f to 50f; 13 -> 34f to 56f; 14 -> 38f to 62f
    in 15..Int.MAX_VALUE -> 46f to 74f
    else -> 0f to 0f
}

/** The halo's diameter in dp (none under 8). */
private fun haloSize(level: Int): Float = when { level >= 15 -> 90f; level >= 12 -> 64f; level >= 10 -> 52f; level >= 8 -> 40f; else -> 0f }

private const val FX = 104f
private const val FY = 166f
private const val GROW_MS = 300f
private const val OUT_MS = 300f

/** The campfire's moves between states, read in the draw phase: growing to a new size (300 ms, Spring) or going out. */
class CampfireMotion {
    var level = 0; private set
    private var from = 0
    private var at = -1f
    var outAt = -1f; private set
    var lastLit = 0; private set
    private var started = false

    /** Called every frame with the streak's state; a change starts the growth, or the fire going out. The first state
     *  (entering Games with a streak already) is just there. */
    fun update(next: Int, nowMs: Float) {
        if (!started) { started = true; level = next; from = next; return }
        if (next == level) return
        if (next == 0 && level >= 2) { outAt = nowMs; lastLit = level } else outAt = -1f
        from = level; at = nowMs; level = next
    }

    /** 0…1 (Spring overshoot) from the old size to the new; 1 when settled. */
    fun grow(nowMs: Float): Float = if (at < 0f) 1f else Motion.Spring.transform(((nowMs - at) / GROW_MS).coerceIn(0f, 1f))
    fun fromLevel() = from
    /** The new gesture comes in over 150 ms. */
    fun gesture(nowMs: Float): Float = if (at < 0f) 1f else ((nowMs - at) / 150f).coerceIn(0f, 1f)
}

/**
 * Draws the campfire (≤ 24 draw operations; its sparks, smoke puffs and drops are the scene's particles, 32 at most).
 * [t]: the scene's clock in s; [still]: one fixed frame per state, no loops.
 */
internal fun DrawScope.drawCampfire(u: Float, y: (Float) -> Float, motion: CampfireMotion, t: Float, nowMs: Float, still: Boolean, pal: ScenePalette = NIGHT) {
    val outX = if (motion.outAt >= 0f && !still) (nowMs - motion.outAt) else -1f
    val going = outX in 0f..600f
    val level = if (going) motion.lastLit else motion.level
    if (level < 2) return
    val bx = FX * u
    val by = y(FY)
    // Size: grows to the new state's, or shrinks to nothing when it goes out.
    val (w1, h1) = flameSize(level)
    val (w0, h0) = flameSize(motion.fromLevel())
    val k = if (still) 1f else motion.grow(nowMs)
    val out = if (going) (1f - outX / OUT_MS).coerceIn(0f, 1f) else 1f
    val fw = (w0 + (w1 - w0) * k) * out
    val fh = (h0 + (h1 - h0) * k) * out
    val sticksAlpha = if (going) (1f - outX / 600f).coerceIn(0f, 1f) else 1f
    // Halo (1).
    val halo = haloSize(level) * out
    if (halo > 0f) drawCircle(Brush.radialGradient(listOf(pal.fireHalo.copy(alpha = pal.fireHaloAlpha), Color.Transparent), Offset(bx, by - fh * 0.4f * u), halo / 2 * u), halo / 2 * u, Offset(bx, by - fh * 0.4f * u))
    // A ring of 5 stones from 10 (5).
    if (level >= 10) for (i in 0 until 5) {
        val a = PI * (0.1 + 0.2 * i)
        drawOval(pal.stones.copy(alpha = sticksAlpha), Offset(bx + (cos(a) * 16f - 4f).toFloat() * u, by - 2f * u + (sin(a) * 2f).toFloat() * u), Size(8f * u, 4f * u))
    }
    // Embers under the sticks from 6 (1).
    if (level >= 6) drawOval(pal.ember.copy(alpha = 0.7f * out), Offset(bx - 8f * u, by - 3f * u), Size(16f * u, 4f * u))
    // Sticks in a tipi, 18 dp; a fourth from 8 (3–4); their tips in night-deep.
    val sticks = if (level >= 8) listOf(-9f to 7f, 9f to -7f, -2f to 2f, 6f to -3f) else listOf(-9f to 7f, 9f to -7f, 0f to 0f)
    for ((x0, x1) in sticks) {
        val start = Offset(bx + x0 * u, by)
        val end = Offset(bx + x1 * u * 0.4f, by - 16f * u)
        drawLine(pal.sticks.copy(alpha = sticksAlpha), start, end, 3f * u, StrokeCap.Round)
    }
    drawCircle(pal.tips.copy(alpha = sticksAlpha), 2f * u, Offset(bx, by - 16f * u)) // the tipi's tied tips (1)
    // The flame: lantern-red outside, lantern in the middle, a white core (3), flickering 0.9…1.1 in 300 ms.
    if (fw > 0f && fh > 0f) {
        val flicker = if (still) 1f else 1f + pal.flicker * sin(2 * PI * t / 0.3f).toFloat()
        val tongues = when { level >= 7 -> 3; level >= 5 -> 2; else -> 1 }
        drawPath(flamePath(bx, by - 2f * u, fw * u, fh * u * flicker, tongues, if (still) 0f else t), pal.fireOut.copy(alpha = out))
        drawPath(flamePath(bx, by - 2f * u, fw * 0.62f * u, fh * 0.68f * u * flicker, 1, if (still) 0f else t + 0.13f), pal.fireMid.copy(alpha = out))
        drawPath(flamePath(bx, by - 2f * u, fw * 0.28f * u, fh * 0.34f * u * flicker, 1, 0f), pal.fireCore.copy(alpha = out))
        // 14: flashes around it (1).
        if (level == 14 && !still && (t % 1.4f) < 0.12f) drawCircle(Color.White.copy(alpha = 0.5f), fw * 0.7f * u, Offset(bx, by - fh * 0.5f * u))
    }
    if (still) return // one fixed frame: no smoke, sparks or steam
    // Smoke: one thread (2, 3…), two from 7, a column from 13 (1–2): sky-light 30–50 %, rising and fading, 1.6 s.
    val smokeTop = by - (fh + 6f) * u
    val threads = when { level >= 13 -> 1; level >= 7 -> 2; level <= 3 -> 1; else -> 0 }
    for (i in 0 until threads) {
        val p = ((t / 1.6f + i * 0.5f) % 1f)
        val wide = if (level >= 13) 6f else 1.5f
        val x = bx + (i * 6f - (threads - 1) * 3f + 3f * sin(2 * PI * (t / 1.6f + i)).toFloat()) * u
        drawLine(pal.smoke.copy(alpha = (0.5f - 0.2f * p) * (1f - p) * out * pal.smokeAlpha), Offset(x, smokeTop - p * 10f * u), Offset(x + 2f * u, smokeTop - (10f + 20f * p) * u), wide * u, StrokeCap.Round)
    }
    // Sparks (particles): 1–2 every 600 ms at 3; 3 a second from 6; a spiral at 9; big ones from 13.
    val sparks = when { level >= 13 -> 6; level >= 9 -> 5; level >= 6 -> 3; level >= 3 -> 2; else -> 0 }
    for (i in 0 until sparks) {
        val period = if (level >= 6) 1f else 1.2f
        val p = ((t / period + i / sparks.toFloat()) % 1f)
        val jump = 8f + (6f * ((i * 37) % 5) / 4f)
        val spin = if (level >= 9) 6f * sin(2 * PI * (p * 2 + i * 0.3)).toFloat() else (i - sparks / 2f) * 3f
        val r = if (level >= 13) 2f else 1.2f
        drawCircle(pal.ember.copy(alpha = (1f - p) * out), r * u, Offset(bx + spin * u, by - (fh * 0.7f + jump * p) * u))
    }
    // 11: two little flames come off and rise (particles).
    if (level == 11) for (i in 0 until 2) {
        val p = ((t / 1.8f + i * 0.5f) % 1f)
        drawCircle(pal.ember.copy(alpha = 1f - p), 2.5f * u, Offset(bx + (i * 10f - 5f) * u, by - (fh + 20f * p) * u))
    }
    // 15: the water sizzles on it: white steam at 40 % (1), never putting it out.
    if (level >= 15) {
        val p = ((t - 0.6f) / 2.4f % 1f).let { if (it < 0f) it + 1f else it }
        if (p < 0.5f) drawOval(Color.White.copy(alpha = 0.4f * (1f - 2 * p)), Offset(bx - (10f + 10f * p) * u, by - (fh + 4f + 12f * p) * u), Size((20f + 20f * p) * u, 8f * u))
    }
}

/** A flame of [w] × [h] px standing on ([cx], [base]): a rounded base and [tongues] tips (the middle one the tallest), swaying with [t]. */
private fun flamePath(cx: Float, base: Float, w: Float, h: Float, tongues: Int, t: Float): Path = Path().apply {
    val sway = w * 0.08f * sin(2 * PI * t / 0.9f).toFloat()
    val side = base - h * 0.32f
    moveTo(cx, base)
    quadraticTo(cx - w * 0.55f, base, cx - w / 2, side)
    for (i in 0 until tongues) {
        val tipX = cx - w / 2 + w * (i + 0.5f) / tongues + sway * (if (i == tongues / 2) 1f else 0.6f)
        val tipH = if (i == tongues / 2) h else h * 0.74f
        val left = cx - w / 2 + w * i / tongues
        val right = cx - w / 2 + w * (i + 1) / tongues
        quadraticTo(left + (tipX - left) * 0.3f, base - tipH * 0.8f, tipX, base - tipH)
        val endY = if (i == tongues - 1) side else base - h * 0.5f
        quadraticTo(right - (right - tipX) * 0.3f, base - tipH * 0.8f, right, endY)
    }
    quadraticTo(cx + w * 0.55f, base, cx, base)
    close()
}

/** Beom's gesture for a campfire state, over his rest movement (A0) [base]; [still]: the state's main pose. */
internal fun campfireBeom(level: Int, t: Float, base: BeomPose, still: Boolean): BeomPose {
    fun every(period: Float, len: Float) = if (still) 0f else ((t % period) / len).takeIf { it < 1f } ?: -1f
    return when (level) {
        2 -> { val s = every(3f, 0.6f); base.copy(lookX = -3f, noseY = if (s >= 0f) -abs(sin(2 * PI * s * 2).toFloat()) else 0f) }
        3 -> { val s = every(2.4f, 0.6f); base.copy(sx = 1.06f, sy = 0.94f, mouth = if (still || s >= 0f) BeomMouth.O else base.mouth) }
        4 -> base.copy(armL = 60f, armR = 60f, lookX = -2f)
        5 -> base.copy(eyes = BeomEyes.Happy, tail = if (still) 0f else sin(2 * PI * t / 0.6f).toFloat())
        6 -> { val s = every(3f, 0.5f); base.copy(armL = if (s in 0f..0.25f || s in 0.5f..0.75f) 70f else 90f, armR = if (s in 0f..0.25f || s in 0.5f..0.75f) 70f else 90f, eyes = BeomEyes.Happy) }
        7 -> base.copy(tilt = if (still) 0f else 6f * sin(2 * PI * t / 0.8f).toFloat(), eyes = BeomEyes.Happy)
        8 -> { val s = every(1.6f, 0.4f); base.copy(y = if (s >= 0f) 6f * sin(PI * s).toFloat() else 0f, eyes = BeomEyes.Happy) }
        9 -> base.copy(armL = 150f, armR = 150f, rot = if (still) 0f else 4f * sin(2 * PI * t / 1.2f).toFloat(), mouth = BeomMouth.Open)
        10 -> { val s = every(4f, 0.8f); base.copy(y = if (s >= 0f) 10f * abs(sin(2 * PI * s)).toFloat() else 0f, armL = 120f, armR = 120f) }
        11 -> { val s = every(3f, 0.8f); base.copy(armR = if (s >= 0f) 150f else 15f, eyes = BeomEyes.Sleepy) }
        12 -> base.copy(x = -6f, earL = -20f, earR = -20f, eyes = BeomEyes.Wide) // a step back (−6 dp, as the sheet says), ears back
        13 -> { val peek = !still && (t % 2f) > 1.6f; base.copy(armL = 165f, eyes = if (peek) BeomEyes.Wide else BeomEyes.Shut) }
        14 -> base.copy(stepL = if (still) 0f else if ((t % 0.4f) < 0.2f) 1f else 0f, stepR = if (still) 0f else if ((t % 0.4f) < 0.2f) 0f else 1f, eyes = BeomEyes.Wide, mouth = BeomMouth.Wobble)
        in 15..Int.MAX_VALUE -> {
            val a = if (still) 0f else (2 * PI * t / 1.6f).toFloat()
            base.copy(x = (FX - 150f) + 36f / 2 * cos(a), y = 4f * sin(a), eyes = BeomEyes.Wide, mouth = BeomMouth.Open, armL = 120f, armR = 120f)
        }
        else -> base
    }
}

/** Deung's place and look for a campfire state: offset from its spot (dp), tilt, glow and eyes; [still]: the main pose. */
internal data class DeungFire(val dx: Float = 0f, val dy: Float = 0f, val tilt: Float = 0f, val glow: Float? = null, val eyes: DeungEyes? = null)

internal fun campfireDeung(level: Int, t: Float, still: Boolean): DeungFire {
    val s = if (still) 0f else t
    val home = 206f
    return when (level) {
        2 -> DeungFire(dx = -6f)
        3 -> DeungFire(dx = -6f, glow = 1.2f)
        4 -> DeungFire(dx = 180f - home)
        5 -> DeungFire(dx = 180f - home, dy = -4f * sin(2 * PI * s / 0.3f).toFloat())
        6 -> DeungFire(dx = 180f - home, glow = if (!still && (t % 3f) < 0.15f) 1.6f else 1.25f)
        7 -> { val a = (2 * PI * s / 3f).toFloat(); DeungFire(dx = FX + 24f * cos(a) - home, dy = (FY - 40f) + 8f * sin(a) - 112f) }
        8 -> DeungFire(dx = 180f - home, glow = 1.3f)
        9 -> { val a = (2 * PI * s / 2.4f).toFloat(); DeungFire(dx = FX + 18f * cos(a) - home, dy = (FY - 70f) + 6f * sin(a) - 112f) }
        10 -> DeungFire(dx = 180f - home)
        11 -> DeungFire(dx = 180f - home, tilt = if (still) 10f else 10f * sin(2 * PI * t / 0.25f).toFloat(), eyes = DeungEyes.Wide)
        12 -> DeungFire(dx = 188f - home, eyes = DeungEyes.Wide)
        13 -> DeungFire(dx = 180f - home, tilt = if (still) 4f else 4f * sin(2 * PI * t / 0.12f).toFloat(), eyes = DeungEyes.Wide)
        14 -> DeungFire(dx = 180f - home + if (still) 0f else 16f * sin(2 * PI * t / 1.2f).toFloat())
        in 15..Int.MAX_VALUE -> DeungFire(dx = FX + 14f - home, dy = (FY - 92f - 26f) - 112f, tilt = 100f, eyes = DeungEyes.Wide)
        else -> DeungFire()
    }
}

/** Extras of the gestures (particles): 10 a small lantern rising from Deung; 11 Beom's drop; 15 the water's 6 drops and Beom's dust. */
internal fun DrawScope.drawCampfireExtras(u: Float, y: (Float) -> Float, level: Int, t: Float, deung: Offset, beomX: Float, still: Boolean) {
    if (still) return
    when {
        level == 10 -> { // a small lantern every 4 s
            val p = (t % 4f) / 4f
            drawRoundRect(Tokens.LanternRed.copy(alpha = 1f - p), Offset(deung.x - 3f * u, deung.y - (14f + 50f * p) * u), Size(6f * u, 8f * u), CornerRadius(2f * u))
        }
        level == 11 -> { // a drop of sweat every 3 s
            val p = (t % 3f) / 0.8f
            if (p < 1f) drawCircle(Tokens.SkyMid.copy(alpha = 1f - p), 1.6f * u, Offset((beomX + 16f) * u, y(166f - 60f + 14f * p)))
        }
        level >= 15 -> {
            val p = (t % 2.4f) / 1.2f // 6 drops in an arc onto the fire
            if (p < 1f) for (i in 0 until 6) {
                val q = (p - i * 0.08f).coerceIn(0f, 1f)
                val x = deung.x + (FX * u - deung.x) * q
                val yy = deung.y + (y(FY - 60f) - deung.y) * q - 10f * u * sin(PI * q).toFloat()
                drawCircle(Tokens.SkyMid, 1.6f * u, Offset(x, yy))
            }
            for (i in 0 until 2) { // dust behind Beom as he runs round the fire
                val d = ((t / 0.8f + i * 0.5f) % 1f)
                drawOval(Tokens.SkyLight.copy(alpha = 0.35f * (1f - d)), Offset((beomX - 8f - 10f * d) * u, y(166f - 3f)), Size((8f + 8f * d) * u, 4f * u))
            }
        }
    }
}

/** The fire went out: a ring of smoke rising (sky-light 30 %, 6 → 20 dp, 400 ms). */
internal fun DrawScope.drawCampfireSmokeRing(u: Float, y: (Float) -> Float, motion: CampfireMotion, nowMs: Float, pal: ScenePalette = NIGHT) {
    if (motion.outAt < 0f) return
    val x = (nowMs - motion.outAt) / 400f
    if (x !in 0f..1f) return
    drawCircle(pal.smoke.copy(alpha = 0.3f * (1f - x)), (6f + 14f * x) / 2 * u, Offset(FX * u, y(FY - 20f - 16f * x)), style = Stroke(1.5f * u))
}
