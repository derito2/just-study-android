package com.dero.juststudykorean.ui.components

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Where an icon is, in dp from the top left corner of the screen. */
internal class MoonPlace { var x = 0f; var y = 0f; var scale = 1f; var alpha = 1f }

private fun unit(v: Float) = v.coerceIn(0f, 1f)
private fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t
private fun smooth(v: Float): Float { val t = unit(v); return t * t * (3f - 2f * t) }
/** Comes in with a small bounce. */
private fun back(v: Float): Float { val t = unit(v) - 1f; return 1f + 2.9f * t * t * t + 1.9f * t * t }
private fun ease(rate: Float, dt: Float) = 1f - exp(-dt * rate)

/**
 * The half moon's motion (design/barra-media-luna.md 3 and 4), ported from the owner's prototype: [p] goes from 0 (the
 * closed bar) to 1 (open). All in dp and seconds. Nothing here is Compose state except what composition needs ([visible],
 * [open], [running]) and [tick], read only when drawing: a frame moves the picture without recomposing.
 */
@Stable
class MoonState(order: List<BarDestination> = BarDestination.entries, private val onOrder: (List<BarDestination>) -> Unit = {}) {
    /** The moon is on screen, in the closed bar's place. */
    var visible by mutableStateOf(false); private set
    /** It is open, or opening on its own: it takes the touches. */
    var open by mutableStateOf(false); private set
    internal var running by mutableStateOf(false); private set
    internal var tick by mutableIntStateOf(0); private set
    /** Goes up with each change of the edge: the outline is only made again then. */
    internal var shape = 0; private set
    private var shapeP = 0f
    private var shapeBubble = 0f
    private var shapeGrown = 0f
    private var waving = false

    /** The 14 in their places: the closed bar shows the first five. */
    internal var slots by mutableStateOf(order); private set
    internal var current: BarDestination? = null
    /** The current screen has no bar (Games): once closed, the moon's bar goes down out of the screen. */
    internal var leaving = false
    internal var reduce = false

    /** The bar's width, and the closed bar's top edge. */
    internal var width = 0f; private set
    internal var barTop = 0f; private set
    /** The closed bar's height in px, measured by the bar itself. */
    internal var barHeightPx by mutableIntStateOf(0)

    internal var p = 0f; private set
    private var vp = 0f
    private var pull: Float? = null
    private var fingerX = 0f
    private var arriving = false
    internal val wave = FloatArray(Points)
    private val waveSpeed = FloatArray(Points)
    /** Which icon of layer 3 is in the middle, counted in icons; it turns without end. */
    internal var wheel = 1f; private set
    private var wheelSpeed = 0f
    private var wheelTo = 1f
    private var wheelDrag: Float? = null
    /** Seconds since it clicked into place. */
    internal var clock = Still; private set
    internal var bubble = 0f; private set
    internal var bubbleGrown = 1f; private set
    internal var gone = 0f; private set
    private val lift = FloatArray(BarDestination.entries.size)
    private val pop = FloatArray(BarDestination.entries.size) { Float.NaN }

    /** The icon a finger holds, and where: [grabbed] is how much of its lift is done. */
    internal var lifted by mutableStateOf<BarDestination?>(null); private set
    internal var grabbed = 0f; private set
    private var heldX = 0f
    private var heldY = 0f
    private var fingerAtX = 0f
    private var fingerAtY = 0f
    private var pressedX = 0f
    private var pressedY = 0f
    private var moved = false
    private var edgeTime = 0f
    /** The place under the lifted icon, or -1. */
    internal var over = -1; private set
    /** How much the others tremble, and how far each makes room for the lifted one. */
    internal var tremble = 0f; private set
    private val aside = FloatArray(BarDestination.entries.size)
    /** Icons flying to their new place: what they lack, and their speed. */
    private val offX = FloatArray(BarDestination.entries.size)
    private val offY = FloatArray(BarDestination.entries.size)
    private val offSpeedX = FloatArray(BarDestination.entries.size)
    private val offSpeedY = FloatArray(BarDestination.entries.size)
    /** The rings of the last swap: its two places and the seconds since they opened. */
    internal val rings = IntArray(2) { -1 }
    internal var ringTime = Still; private set
    private var time = 0f

    private val cx get() = width / 2f
    private val cy get() = barTop - 44f
    private val radius get() = width / 2f
    private val wheelTop get() = barTop + 2f
    private val turning get() = slots.size - LayerThree

    internal fun measure(widthDp: Float, heightDp: Float, barDp: Float) { width = widthDp; barTop = heightDp - barDp; shape++; tick++ }

    // --- Shape

    /** How far the edge at [x] has gone: the middle goes ahead of the sides, like a drop. */
    private fun ahead(x: Float): Float { val d = (x - cx) / radius; return smooth(p * 1.6f - 0.6f * (sqrt(d * d + 0.06f) - 0.245f) / 0.785f) }

    private fun notch(dx: Float): Float {
        val d = abs(dx)
        return when {
            d < 30.6f -> 2f + sqrt(31f * 31f - d * d)
            d < 38.5f -> 8f - sqrt(max(0f, 64f - (38.5f - d) * (38.5f - d)))
            else -> 0f
        }
    }

    private fun waveAt(x: Float): Float {
        val u = unit(x / width) * (Points - 1)
        val i = min(Points - 2, u.toInt())
        return mix(wave[i], wave[i + 1], smooth(u - i))
    }

    /** What the closed bar goes down when closing overshoots. */
    private val sunk get() = max(0f, -p) * 70f

    internal val bubbleX get() = (bubble + 0.5f) * width / BarDestination.InBar

    /** The edge's height at [x]. */
    internal fun edge(x: Float): Float {
        val n = bubbleGrown * unit(1f - p * 5f)
        val closed = barTop + sunk + if (n > 0.01f) notch(x - bubbleX) * n else 0f
        val over = 1f + max(0f, p - 1f) * 0.7f
        return mix(closed, cy - sqrt(max(0f, radius * radius - (x - cx) * (x - cx))) * over, ahead(x)) - waveAt(x)
    }

    /** The middle layer's disc, and the bottom one's: 0 hidden, 1 in place (it goes a little over it). */
    internal val middleIn get() = back((p - 0.3f) / 0.5f)
    internal val bottomIn get() = back((p - 0.42f) / 0.45f)

    // --- Icons

    private fun around(u: Float): Float { val n = turning.toFloat(); return ((u + n / 2f) % n + n) % n - n / 2f }

    /** Puts in [out] where the icon of place [k] is. */
    internal fun place(k: Int, out: MoonPlace) {
        if (k < BarDestination.InBar) {
            val x0 = (k + 0.5f) * width / BarDestination.InBar
            val e = ahead(x0)
            val r = radius - 40f + max(0f, p - 1f) * 90f
            val a = LayerOneAngles[k] * DegToRad
            out.x = mix(x0, cx + r * cos(a), e)
            out.y = mix(barTop + 26f + sunk, cy - r * sin(a), e) - waveAt(x0) * 0.8f
            out.scale = 1f; out.alpha = 1f
        } else if (k < LayerThree) {
            val j = k - BarDestination.InBar
            val t = (p - 0.38f - abs(j - 1) * 0.07f) / 0.5f
            val e = back(t)
            val a = LayerTwoAngles[j] * DegToRad
            out.x = cx + 86f * cos(a) * e
            out.y = mix(cy + 70f, cy - 86f * sin(a), e)
            out.scale = mix(0.3f, 1f, e); out.alpha = unit(t * 2.2f)
        } else {
            val u = around(k - LayerThree - wheel)
            val t = (p - 0.5f - min(2f, abs(u)) * 0.05f) / 0.42f
            val a = u * Step / WheelRadius
            out.x = cx + WheelRadius * sin(a)
            out.y = wheelTop + WheelRadius * (1f - cos(a)) + (1f - back(t)) * 90f
            out.scale = 1f - 0.03f * min(3f, abs(u)); out.alpha = unit(t * 2f) * unit(3f - abs(u))
        }
    }

    /** Puts in [out] where [d] is seen: in its place, flying to it, making room or under the finger. */
    internal fun where(d: BarDestination, out: MoonPlace) {
        val i = d.ordinal
        if (d == lifted) { place(slots.indexOf(d), out); out.x = heldX; out.y = heldY - 30f * grabbed; out.scale *= 1f + 0.3f * grabbed; return }
        val toward = lifted
        if (aside[i] > 0f && toward != null) {
            place(slots.indexOf(toward), out)
            val gapX = out.x
            val gapY = out.y
            place(slots.indexOf(d), out)
            val far = max(1f, hypot(gapX - out.x, gapY - out.y))
            out.x += (gapX - out.x) / far * 9f * aside[i]
            out.y += (gapY - out.y) / far * 9f * aside[i]
            out.scale *= 1f - 0.16f * aside[i]
        } else place(slots.indexOf(d), out)
        out.x += offX[i]
        out.y += offY[i]
    }

    /** Degrees the drawing of [d] trembles while another is lifted; its title never does. */
    internal fun trembleOf(d: BarDestination): Float =
        if (d == lifted || d == BarDestination.Dashboard || tremble == 0f) 0f else sin(time * 17f + d.ordinal * 1.9f) * 5f * tremble * (1f - aside[d.ordinal])

    internal fun liftOf(d: BarDestination) = lift[d.ordinal]

    /** The icon's pop, 1 at rest. */
    internal fun popOf(d: BarDestination): Float {
        val t = pop[d.ordinal] / 0.46f
        return if (t.isNaN() || t <= 0f) 1f else if (t < 0.4f) mix(0.72f, 1.2f, smooth(t / 0.4f)) else mix(1.2f, 1f, smooth((t - 0.4f) / 0.6f))
    }

    private val scratch = MoonPlace()

    /** The place whose icon is at most [reach] from ([x], [y]), or -1. */
    private fun nearest(x: Float, y: Float, reach: Float, skip: Int = -1): Int {
        var best = -1
        var m = reach
        for (k in slots.indices) {
            if (k == skip) continue
            place(k, scratch)
            if (scratch.alpha < 0.5f) continue
            val d = hypot(scratch.x - x, scratch.y + 6f - y)
            if (d < m) { m = d; best = k }
        }
        return best
    }

    // --- What the finger does

    private fun show() {
        if (!visible) {
            // From the closed bar as it is: nothing jumps.
            val at = slots.indexOf(current)
            val marked = at in 0 until BarDestination.InBar
            if (marked) bubble = at.toFloat()
            bubbleGrown = if (marked) 1f else 0f
            BarDestination.entries.forEach { lift[it.ordinal] = if (marked && it == current) 1f else 0f; pop[it.ordinal] = Float.NaN }
            wave.fill(0f); waveSpeed.fill(0f)
            clock = Still; gone = 0f; p = 0f; vp = 0f
            visible = true
        }
        running = true
    }

    internal fun pullStart(x: Float) { show(); pull = p; fingerX = x }

    /** The finger has gone [up] dp from where the pull started, when the moon was at [from]. */
    internal fun pullTo(from: Float, up: Float, x: Float) {
        val to = from + up / Travel
        pull = if (to > 1f) 1f + (1f - exp(-(to - 1f) * 1.4f)) * 0.14f else max(0f, to)
        fingerX = x
        running = true
    }

    /** [speed]: dp per ms, down positive. It keeps the finger's speed. */
    internal fun pullEnd(from: Float, speed: Float) {
        val at = pull ?: return
        pull = null
        vp = (-speed * 1000f / Travel).coerceIn(-9f, 9f)
        go(opens(from, at, speed))
    }

    internal fun openAll() { show(); go(true) }
    fun close() { if (visible) go(false) }

    private fun go(toOpen: Boolean) {
        if (!toOpen) drop(cancel = true)
        open = toOpen
        arriving = true
        running = true
        if (reduce) { p = if (toOpen) 1f else 0f; vp = 0f; arriving = false; shape++; tick++ }
    }

    /** What is under a finger that goes down: the place of an icon, or -1. */
    internal fun press(x: Float, y: Float): Int {
        if (y > wheelTop - 30f) wheelTo = wheel // a finger on layer 3 stops it
        return if (p > 0.9f) nearest(x, y, 36f) else -1
    }

    /** What a drag from ([x], [y]) does: turn layer 3, close, or nothing. */
    internal fun dragKind(x: Float, y: Float, dx: Float, dy: Float): MoonDrag = when {
        abs(dx) >= abs(dy) -> if (y > wheelTop - 34f) MoonDrag.Turn else MoonDrag.None
        dy > 0f && y > edge(x) - 6f -> MoonDrag.Pull
        else -> MoonDrag.None
    }

    internal fun turnTo(from: Float, dx: Float) { wheelDrag = from - dx / Step; running = true }
    internal fun turnEnd(speed: Float) {
        wheelDrag = null
        wheelTo = (wheel - speed * 260f / Step).roundToInt().toFloat()
        running = true
    }

    /** A finger held still on the icon of place [k] lifts it; false if the moon isn't in place yet. */
    internal fun lift(k: Int, x: Float, y: Float): Boolean {
        if (!open || p <= 0.97f || k !in slots.indices || fixed(k)) return false
        where(slots[k], scratch)
        heldX = scratch.x; heldY = scratch.y
        offX[slots[k].ordinal] = 0f; offY[slots[k].ordinal] = 0f
        fingerAtX = x; fingerAtY = y; pressedX = x; pressedY = y
        moved = false; grabbed = if (reduce) 1f else 0f; over = -1; edgeTime = 0f
        lifted = slots[k]
        settleWheel()
        return true
    }

    internal fun carry(x: Float, y: Float) {
        fingerAtX = x; fingerAtY = y
        if (hypot(x - pressedX, y - pressedY) > 9f) moved = true
        running = true
    }

    /** Lets the lifted icon go: over another they swap places; anywhere else, or on [cancel], it goes back to its own. */
    internal fun drop(cancel: Boolean = false) {
        val d = lifted ?: return
        val from = slots.indexOf(d)
        val to = if (cancel) -1 else target()
        val other = if (to >= 0) slots[to] else null
        where(d, scratch)
        val x = scratch.x
        val y = scratch.y
        var otherX = 0f
        var otherY = 0f
        if (other != null) { where(other, scratch); otherX = scratch.x; otherY = scratch.y }
        lifted = null; over = -1
        aside.fill(0f)
        if (other != null) slots = slots.toMutableList().also { it[from] = other; it[to] = d }
        fly(d, x, y, 0f)
        if (other != null) {
            fly(other, otherX, otherY, -260f)
            if (!reduce) { pop[d.ordinal] = -0.16f; pop[other.ordinal] = -0.16f; rings[0] = from; rings[1] = to; ringTime = -0.16f }
            onOrder(slots)
        }
        settleWheel()
    }

    private fun fly(d: BarDestination, fromX: Float, fromY: Float, speedY: Float) {
        if (reduce) return
        val i = d.ordinal
        place(slots.indexOf(d), scratch)
        offX[i] = fromX - scratch.x; offY[i] = fromY - scratch.y
        offSpeedX[i] = 0f; offSpeedY[i] = speedY
    }

    private fun target(): Int = lifted?.let { if (moved) nearest(fingerAtX, fingerAtY, 38f, skip = slots.indexOf(it)) else -1 }?.takeIf { it >= 0 && !fixed(it) } ?: -1

    /** Dashboard stays in the first place: it isn't lifted and nothing takes its place (D0214-10). */
    private fun fixed(k: Int) = slots[k] == BarDestination.Dashboard

    /** Layer 3 turns [icons] places (TalkBack). */
    internal fun turnBy(icons: Int) { wheelTo = (wheelTo.roundToInt() + icons).toFloat(); running = true }
    internal fun settleWheel() { wheelTo = wheelTo.roundToInt().toFloat(); running = true }
    internal fun isOutside(x: Float, y: Float) = y < edge(x)
    internal fun tapped(d: BarDestination) { if (!reduce) pop[d.ordinal] = 0f }

    // --- Motion

    internal fun advance(seconds: Float) {
        if (width == 0f) return // not measured yet
        val dt = min(0.04f, seconds)
        val n = max(1, ceil(dt * 240f).toInt())
        repeat(n) { step(dt / n) }
        if (atRest()) {
            running = false
            if (!open) { visible = false; p = 0f }
        }
        val waved = waving
        waving = wave.any { it != 0f }
        if (waved || waving || p != shapeP || bubble != shapeBubble || bubbleGrown != shapeGrown) { shape++; shapeP = p; shapeBubble = bubble; shapeGrown = bubbleGrown }
        tick++
    }

    private fun step(dt: Float) {
        clock += dt
        val held = pull
        if (held != null) {
            val old = p
            p = if (reduce) held else p + (held - p) * ease(38f, dt)
            vp = (p - old) / dt
        } else if (!reduce) {
            val to = if (open) 1f else 0f
            val w = if (open) 17f else 18f
            val z = if (open) 0.62f else 0.66f
            vp += (w * w * (to - p) - 2f * z * w * vp) * dt
            p += vp * dt
            if (arriving && if (open) p >= 1f else p <= 0f) { arriving = false; click() }
            if (!arriving && abs(p - to) < 4e-4f && abs(vp) < 0.004f) { p = to; vp = 0f }
        }
        if (!reduce) stepWave(dt)
        stepSwap(dt)
        val dragged = wheelDrag
        if (dragged != null) {
            val old = wheel
            wheel = if (reduce) dragged else mix(wheel, dragged, ease(45f, dt))
            wheelSpeed = (wheel - old) / dt
        } else if (reduce) {
            wheel = wheelTo; wheelSpeed = 0f
        } else {
            wheelSpeed += (190f * (wheelTo - wheel) - 21f * wheelSpeed) * dt
            wheel += wheelSpeed * dt
            if (abs(wheelTo - wheel) < 0.001f && abs(wheelSpeed) < 0.01f) { wheel = wheelTo; wheelSpeed = 0f }
        }
        val at = slots.indexOf(current)
        val marked = at in 0 until BarDestination.InBar
        for (i in lift.indices) {
            lift[i] = follow(lift[i], if (marked && BarDestination.entries[i] == current) 1f else 0f, 11f, dt)
            if (!pop[i].isNaN()) { pop[i] += dt; if (pop[i] > 0.6f) pop[i] = Float.NaN }
        }
        if (marked) bubble = if (bubbleGrown < 0.05f || p > 0.5f) at.toFloat() else follow(bubble, at.toFloat(), 11f, dt)
        bubbleGrown = follow(bubbleGrown, if (marked) 1f else 0f, 12f, dt)
        gone = follow(gone, if (leaving && !open && p < 0.02f) 1f else 0f, 13f, dt)
    }

    private fun stepSwap(dt: Float) {
        time += dt
        ringTime += dt
        val held = lifted
        if (held != null) {
            grabbed = follow(grabbed, 1f, 16f, dt)
            heldX = follow(heldX, fingerAtX, 30f, dt)
            heldY = follow(heldY, fingerAtY, 30f, dt)
            // Near a side of layer 3, it turns by itself; without animations, an icon at a time.
            val side = if (!moved || fingerAtY <= wheelTop - 34f) 0f else if (fingerAtX < 46f) -1f else if (fingerAtX > width - 46f) 1f else 0f
            if (side == 0f) { edgeTime = 0f; wheelTo = wheelTo.roundToInt().toFloat() }
            else if (!reduce) wheelTo = wheel + side * 0.55f
            else { edgeTime += dt; if (edgeTime > 0.4f) { edgeTime = 0f; wheelTo += side } }
            over = target()
        }
        tremble = if (reduce) 0f else follow(tremble, if (held != null) 1f else 0f, 10f, dt)
        for (i in aside.indices) {
            aside[i] = follow(aside[i], if (over >= 0 && slots[over].ordinal == i) 1f else 0f, 16f, dt)
            if (offX[i] == 0f && offY[i] == 0f) continue
            offSpeedX[i] += (-250f * offX[i] - 19f * offSpeedX[i]) * dt
            offSpeedY[i] += (-170f * offY[i] - 17f * offSpeedY[i]) * dt
            offX[i] += offSpeedX[i] * dt
            offY[i] += offSpeedY[i] * dt
            if (abs(offX[i]) + abs(offY[i]) < 0.2f && abs(offSpeedX[i]) + abs(offSpeedY[i]) < 3f) { offX[i] = 0f; offY[i] = 0f }
        }
    }

    private fun follow(from: Float, to: Float, rate: Float, dt: Float): Float =
        if (reduce || abs(to - from) < 0.002f) to else mix(from, to, ease(rate, dt))

    private fun calm() = wave.all { abs(it) < 0.05f } && waveSpeed.all { abs(it) < 1f }

    /** The edge's wave: 42 points joined by springs, pushed by [p]'s speed, and a soft bump under the finger. */
    private fun stepWave(dt: Float) {
        val push = vp.coerceIn(-9f, 9f)
        for (i in 0 until Points) {
            val x = i / (Points - 1f) * width
            val l = wave[max(0, i - 1)]
            val r = wave[min(Points - 1, i + 1)]
            var a = 2600f * (l + r - 2f * wave[i]) - 330f * wave[i] - 15f * waveSpeed[i] + push * 430f * cos((x - cx) / radius * PI.toFloat() * 1.25f)
            if (pull != null) a += 9000f * exp(-((x - fingerX) / 46f).pow(2)) * unit(p * 4f) * unit(1.15f - p)
            waveSpeed[i] += a * dt
        }
        for (i in 0 until Points) wave[i] = (wave[i] + waveSpeed[i] * dt).coerceIn(-MaxWave, MaxWave)
        if (vp == 0f && pull == null && calm()) { wave.fill(0f); waveSpeed.fill(0f) }
    }

    /** It reaches its place: the edge shakes and lights up, and the icons pop one after another (closed, only the bubble's). */
    private fun click() {
        clock = 0f
        if (open) slots.forEachIndexed { k, d -> pop[d.ordinal] = -0.02f * (if (k < BarDestination.InBar) k else if (k < LayerThree) k - 1 else k - 4) }
        else current?.takeIf { slots.indexOf(it) < BarDestination.InBar }?.let { pop[it.ordinal] = 0f }
        for (i in 0 until Points) waveSpeed[i] -= 90f * cos((i / (Points - 1f) - 0.5f) * PI.toFloat())
    }

    private fun atRest(): Boolean {
        if (lifted != null || tremble != 0f || offX.any { it != 0f } || offY.any { it != 0f }) return false
        if (pull != null || wheelDrag != null || p != (if (open) 1f else 0f) || vp != 0f || wheel != wheelTo) return false
        if (reduce) return !leaving || open || gone == 1f
        val marked = slots.indexOf(current) in 0 until BarDestination.InBar
        return clock > 0.6f && ringTime > RingSeconds && calm() && pop.all { it.isNaN() } &&
            bubbleGrown == (if (marked) 1f else 0f) && lift.all { it == 0f || it == 1f } && (open || gone == (if (leaving) 1f else 0f))
    }

    /** For the screenshot tests: the moon still at [at], with a [bulge] in the middle of its edge and [clock] since it clicked. */
    internal fun freeze(at: Float, bulge: Float = 0f, clock: Float = Still) {
        show()
        open = at >= 1f
        running = false
        p = at
        this.clock = clock
        for (i in 0 until Points) wave[i] = bulge * exp(-(((i / (Points - 1f) - 0.5f) * 412f) / 95f).pow(2)) - bulge * 0.25f
        shape++; tick++
    }

    /** For the screenshot tests: nothing moves any more. */
    internal fun hold() { running = false }

    companion object {
        private const val Points = 42
        internal const val RingSeconds = 0.55f
        private const val MaxWave = 34f
        /** Finger travel from closed to open. */
        private const val Travel = 225f
        internal const val LayerThree = 8
        private const val WheelRadius = 420f
        private const val Step = 87f
        private const val DegToRad = (PI / 180.0).toFloat()
        /** [clock] long after the last click. */
        private const val Still = 9f
        private val LayerOneAngles = floatArrayOf(170f, 130f, 90f, 50f, 10f)
        private val LayerTwoAngles = floatArrayOf(150f, 90f, 30f)

        /** Letting go at [at] opens it (or leaves it open): by speed, or by where it is if the finger was slow. */
        internal fun opens(from: Float, at: Float, speed: Float): Boolean =
            if (speed < -0.35f) true else if (speed > 0.35f) false else at > (if (from > 0.5f) 0.72f else 0.32f)
    }
}

internal enum class MoonDrag { Pull, Turn, None }
