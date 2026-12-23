package com.dero.juststudykorean.ui.navigation

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.unit.dp
import com.dero.juststudykorean.ui.components.BarDestination
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sign

private const val PASS = 0.35f // of the width
private val PassSpeed = 500.dp // per second
private const val Stiffness = 1500f // about 0.2 s; the 400 of the design felt slow on the phone
private val Give = 48.dp // what the first and the last screen give way

/**
 * Going from one of the bar's five to its neighbour with a finger (design/deslizar-pantallas.md). [offset] is the only
 * position there is: the two screens and the bar's bubble are drawn from it, without recomposing. Nothing changes in
 * [nav] until the slide lands, so one that goes back leaves everything as it was.
 */
@Stable
class PageSlide(private val nav: AppNavState, private val order: () -> List<BarDestination>, private val onGames: () -> Unit) {
    /** The keyboard, the half moon: no slide starts. Dialogs and sheets are windows of their own. */
    var blocked: () -> Boolean = { false }

    /** How far the current screen is from its place, in px: negative with the finger going left. */
    var offset by mutableFloatStateOf(0f); private set
    var width by mutableIntStateOf(0); internal set
    private var from by mutableStateOf<TopLevel?>(null)
    private var pulled = 0f
    private var settling: Job? = null
    private var target = 0f

    /** The place where a slide has just landed, until the bar has put its bubble there. */
    var landed by mutableStateOf<Int?>(null); internal set

    /** The finger went down on something that moves sideways itself ([ownSwipe]). */
    internal var taken = false

    // NavDisplay animates between scenes with different keys. A slide has already moved the screens, so the one it lands
    // on keeps the key of the one it leaves; a tap goes to another key and fades, as always.
    private val keys = mutableStateMapOf<TopLevel, String>()
    private var swaps = 0
    internal fun keyOf(tab: TopLevel) = keys[tab] ?: tab.name
    internal fun tabOf(key: Any) = TopLevel.entries.firstOrNull { keyOf(it) == key }

    private val five get() = order().take(BarDestination.InBar)
    private val at get() = nav.marked?.let { m -> five.indexOfFirst { it.target == m } } ?: -1

    val moving get() = from != null
    fun ready() = at >= 0 && !nav.fullScreen && !blocked()

    /** The neighbour in sight; null also when there is none on that side. */
    val peek: BarDestination? by derivedStateOf {
        when {
            from == null || from != nav.current || offset == 0f -> null
            offset < 0f -> neighbour(1)
            else -> neighbour(-1)
        }
    }

    /**
     * The neighbours already composed, waiting out of sight at the sides of [readyFor]: composing one takes several frames,
     * so doing it under the finger was a jolt at the start of every slide. The current screen's and its two neighbours', no more.
     */
    private var ready by mutableStateOf(emptySet<TopLevel>())
    private var readyFor by mutableStateOf<TopLevel?>(null)

    /** [tab]'s neighbours to compose, with their side: those ready and the one in sight. */
    internal fun beside(tab: TopLevel): List<Pair<TopLevel, Int>> = if (tab != nav.current) emptyList() else
        listOf(-1, 1).mapNotNull { side -> neighbour(side)?.target?.takeIf { it == peek?.target || holds(it) }?.let { it to side } }

    /** The current screen has [tab] beside it: no other scene may draw it. */
    internal fun holds(tab: TopLevel) = readyFor == nav.current && tab in ready || peek?.target == tab

    /** The next neighbour to get ready, or null. */
    internal fun missing(): TopLevel? = if (nav.fullScreen) null else
        listOf(1, -1).firstNotNullOfOrNull { side -> neighbour(side)?.target?.takeIf { !holds(it) } }

    internal fun prepare(tab: TopLevel) { ready = (if (readyFor == nav.current) ready else emptySet()) + tab; readyFor = nav.current }

    /** Another scene needs [tab] (Back's preview). */
    internal fun give(tab: TopLevel) { ready -= tab }

    private fun neighbour(side: Int) = at.takeIf { it >= 0 }?.let { five.getOrNull(it + side) }

    /** Where [tab]'s screen is, and where its neighbour is. */
    internal fun x(tab: TopLevel) = if (tab == from) offset else 0f
    internal fun besideX(side: Int) = offset + side * width

    /** The bubble's place, in icons, while the slide moves it; null: the bar's own. The ends give way without it. */
    fun bubble(index: Int): Float? = landed?.toFloat() ?: if (peek == null || width == 0) null else index - offset / width

    /** Games was opened by a slide that has landed: its background is already in place. */
    internal val intoGames get() = from != null && nav.fullScreen

    internal fun begin() { from = nav.current; pulled = 0f; offset = 0f }

    /** A finger takes it half way; false if it was still. */
    internal fun take(): Boolean {
        if (from == null || nav.fullScreen) return false
        settling?.cancel(); settling = null
        pulled = offset
        return true
    }

    internal fun drag(dx: Float, give: Float) {
        pulled = (pulled + dx).coerceIn(-width.toFloat(), width.toFloat())
        offset = if (neighbour(if (pulled < 0f) 1 else -1) != null) pulled else sign(pulled) * give * (1f - exp(-abs(pulled) / (2 * give)))
    }

    /** The finger is up at [speed] px/s: on to the neighbour, or back. */
    internal fun release(speed: Float, pass: Float, scope: CoroutineScope, reduce: Boolean) {
        val side = sign(offset)
        val go = peek != null && (abs(offset) > PASS * width || speed * side > pass)
        target = if (go) side * width else 0f
        if (reduce || offset == target) return finish()
        settling = scope.launch {
            AnimationState(offset, speed).animateTo(target, spring(Spring.DampingRatioNoBouncy, Stiffness, 1f)) {
                // never past its end: no bounce, and never the neighbour of the other side
                offset = if (side < 0) value.coerceIn(-width.toFloat(), 0f) else value.coerceIn(0f, width.toFloat())
                if (offset == target) cancelAnimation()
            }
            settling = null
            finish()
        }
    }

    /** It is where it was going: only now the screen changes. */
    private fun finish() {
        val to = peek
        when {
            target == 0f || to == null -> rest()
            to.target == null -> { offset = target; onGames() } // its background stays until Games is drawn ([left])
            else -> {
                val leaving = nav.current
                val key = keyOf(leaving)
                keys[leaving] = "${leaving.name}#${++swaps}"
                keys[to.target] = key
                landed = five.indexOf(to)
                rest()
                nav.select(to.target)
                ready = setOf(leaving) // it stays beside the new one
                readyFor = to.target
            }
        }
    }

    /** An icon is tapped while it moves: it ends at once, where it was going. */
    fun hurry() {
        if (from == null) return
        val going = settling != null
        settling?.cancel(); settling = null
        if (going && peek?.target != null) finish() else rest()
    }

    /** The scene of [tab] is no longer on screen. */
    internal fun left(tab: TopLevel?) { if (tab != null && tab == from) rest() }

    private fun rest() { from = null; offset = 0f; pulled = 0f; target = 0f }

    internal suspend fun gestures(scope: PointerInputScope, coroutines: CoroutineScope, reduce: Boolean) = with(scope) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            taken = false
            val caught = take()
            var last = down.position.x
            val speed = VelocityTracker().apply { addPointerInputChange(down) } // from the start: a flick has very few points
            if (caught) down.consume()
            else {
                if (!ready()) return@awaitEachGesture
                val slop = viewConfiguration.touchSlop
                var first = last
                while (true) { // after the screen itself: what a list or a held card has taken is theirs
                    val c = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                    if (taken || !c.pressed || c.isConsumed && !c.changedToDownIgnoreConsumed()) return@awaitEachGesture
                    speed.addPointerInputChange(c)
                    val d = c.position - down.position
                    if (abs(d.x) > slop && abs(d.x) > abs(d.y)) { c.consume(); last += sign(d.x) * slop; first = c.position.x; break }
                    if (abs(d.y) > slop) return@awaitEachGesture
                }
                if (!ready()) return@awaitEachGesture
                begin()
                drag(first - last, Give.toPx())
                last = first
            }
            var ended = false
            try {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    event.changes.forEach { it.consume() } // no other finger reaches the two screens
                    val c = event.changes.firstOrNull { it.id == down.id } ?: break
                    speed.addPointerInputChange(c)
                    if (!c.pressed) { ended = true; break }
                    drag(c.position.x - last, Give.toPx())
                    last = c.position.x
                }
            } finally {
                release(if (ended) speed.calculateVelocity().x else 0f, PassSpeed.toPx(), coroutines, reduce)
            }
        }
    }
}

internal val LocalPageSlide = staticCompositionLocalOf<PageSlide?> { null }

/** The screen is only the neighbour of a slide: it is seen, but nobody has come to it yet. */
val LocalPeeking = compositionLocalOf { false }

/** For what moves sideways itself (a row of filters): a gesture that starts here never changes the screen, not even at its end. */
@Composable
fun Modifier.ownSwipe(): Modifier {
    val slide = LocalPageSlide.current ?: return this
    return pointerInput(slide) {
        awaitEachGesture { awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial); slide.taken = true }
    }
}
