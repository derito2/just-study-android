package com.dero.juststudykorean.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitDragOrCancellation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.ScrollAxisRange
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.horizontalScrollAxisRange
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.scrollBy
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.Tokens
import com.dero.juststudykorean.ui.theme.reduceMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sign

/** A drag, not a tap, from here (dp). */
private const val DragSlop = 9f
private const val EdgePoints = 400
/** Held still this long, an icon is lifted. It never vibrates: that is why this isn't combinedClickable. */
private const val HoldMs = 330L

/**
 * The bar pulled up into a half moon with the 14 icons (design/barra-media-luna.md), full screen over the Scaffold. It is
 * there only while [state] is visible, and then JsBottomBar, whose place it takes, isn't drawn. [current]: the open
 * destination (null: none is marked). [leaving]: the screen under it has no bar. [onOpen]: an icon was tapped.
 */
@Composable
fun HalfMoon(state: MoonState, current: BarDestination?, leaving: Boolean, onOpen: (BarDestination) -> Unit, modifier: Modifier = Modifier) {
    val reduce = reduceMotion()
    SideEffect { state.current = current; state.leaving = leaving; state.reduce = reduce }
    if (!state.visible) return
    val density = LocalDensity.current
    val open by rememberUpdatedState(onOpen)
    val tap = { d: BarDestination -> state.tapped(d); open(d); state.close() }
    BackHandler(state.open) { state.close() }
    LaunchedEffect(state.running) {
        var last = 0L
        while (state.running) withFrameNanos { now -> if (last != 0L) state.advance((now - last) / 1e9f); last = now }
    }
    val edge = remember { MoonEdge() }
    Box(
        modifier.fillMaxSize()
            .onSizeChanged { with(density) { state.measure(it.width.toDp().value, it.height.toDp().value, state.barHeightPx.toDp().value) } }
            .then(if (state.open) Modifier.pointerInput(state) { moonGestures(state, tap) }.semantics { isTraversalGroup = true } else Modifier),
    ) {
        val scrim = MaterialTheme.colorScheme.scrim
        Box(Modifier.fillMaxSize().drawBehind { state.tick; drawRect(scrim, alpha = state.p.coerceIn(0f, 1f)) })
        val action = JustStudyTheme.colors.action
        val marked = JustStudyTheme.colors.navActive
        Box(
            Modifier.fillMaxSize()
                .graphicsLayer {
                    state.tick
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    if (state.clock < 0.6f) scaleY = 1f - exp(-state.clock * 11f) * cos(state.clock * 42f) * 0.028f
                    translationY = state.gone * 150.dp.toPx()
                }
                .drawBehind {
                    state.tick
                    val dp = density.density
                    val body = edge.of(state, dp, size.height)
                    drawPath(body, action)
                    if (state.p > 0.3f) clipPath(body) {
                        val cx = size.width / 2
                        val y0 = state.barTop
                        val middle = state.middleIn
                        drawCircle(Tokens.MoonMiddle, maxOf(0f, 126f * middle) * dp, Offset(cx, (y0 - 44f + (1f - middle) * 60f) * dp))
                        if (state.p > 0.42f) drawCircle(Tokens.MoonBottom, 452f * dp, Offset(cx, (y0 + 422f + (1f - state.bottomIn) * 130f) * dp))
                    }
                    if (state.lifted != null || state.ringTime < MoonState.RingSeconds) clipPath(body) { places(state, edge.scratch, dp) }
                    if (state.clock < 0.5f) clipPath(body) { drawPath(body, Tokens.MoonGlow, alpha = exp(-state.clock * 7f) * 0.9f, style = Stroke(7f * dp)) }
                    // The closed bar's bubble, on its way to the icon it marks.
                    val at = state.slots.indexOf(current)
                    if (state.p < 0.25f && at in 0 until BarDestination.InBar) {
                        val e = (state.p * 4f).coerceIn(0f, 1f)
                        state.place(at, edge.scratch)
                        val x = state.bubbleX + (edge.scratch.x - state.bubbleX) * e
                        val y0 = state.barTop + 2f + maxOf(0f, -state.p) * 70f
                        val y = y0 + (edge.scratch.y - 5f * state.p - y0) * e
                        drawCircle(marked, 22f * state.bubbleGrown * dp, Offset(x * dp, y * dp))
                    }
                },
        ) {
            // Layer 3 turns behind the bar's edge: never drawn out of it.
            Box(
                Modifier.fillMaxSize()
                    .drawWithContent {
                        state.tick
                        if (state.p <= 0.02f) return@drawWithContent
                        clipPath(edge.of(state, density.density, size.height)) { this@drawWithContent.drawContent() }
                    }
                    // TalkBack turns it as it reaches its last icon.
                    .semantics {
                        horizontalScrollAxisRange = ScrollAxisRange({ state.tick; TurnMiddle + state.wheel }, { 2 * TurnMiddle })
                        scrollBy { x, _ -> state.turnBy(sign(x).toInt()); x != 0f }
                    },
            ) {
                for (k in MoonState.LayerThree until state.slots.size) if (state.slots[k] != state.lifted) MoonIcon(state, k, current, tap)
            }
            for (k in 0 until MoonState.LayerThree) if (state.slots[k] != state.lifted) MoonIcon(state, k, current, tap)
            state.lifted?.let { MoonIcon(state, state.slots.indexOf(it), current, tap) } // over all the others
        }
        // For TalkBack, over the rest and only above the moon: under the layers it would count as covered, and be skipped.
        if (state.open) Box(
            Modifier.fillMaxWidth().height((state.barTop - 260f).coerceAtLeast(48f).dp).semantics {
                contentDescription = "Close"; role = Role.Button; traversalIndex = 1f
                onClick { state.close(); true }
            },
        )
    }
}

/** While an icon is lifted: its empty place, the one it would go to, and the rings of a swap. */
private fun DrawScope.places(state: MoonState, at: MoonPlace, dp: Float) {
    fun middle(k: Int): Offset { state.place(k, at); return Offset(at.x * dp, (at.y + 4f) * dp) }
    state.lifted?.let {
        val dashes = Stroke(1.6f * dp, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f * dp, 5f * dp)))
        drawCircle(Color.White, 24f * dp, middle(state.slots.indexOf(it)), alpha = 0.75f * state.tremble.coerceAtLeast(if (state.reduce) 1f else 0f), style = dashes)
    }
    if (state.over >= 0) {
        val center = middle(state.over)
        drawCircle(Color.White, 33f * dp, center, alpha = 0.3f)
        drawCircle(Color.White, 33f * dp, center, style = Stroke(2f * dp))
    }
    val t = state.ringTime / MoonState.RingSeconds
    if (t > 0f && t < 1f) for (k in state.rings) {
        val center = middle(k)
        drawCircle(Color.White, (20f + 26f * t * t * (3f - 2f * t)) * dp, center, alpha = (1f - t) * at.alpha, style = Stroke((3f * (1f - t) + 0.5f) * dp))
    }
}

private const val TurnMiddle = 1000f

/** One of the 14: its drawing, its title and, open, the circle of the current screen. The touches are the moon's. */
@Composable
private fun MoonIcon(state: MoonState, k: Int, current: BarDestination?, onTap: (BarDestination) -> Unit) = key(state.slots[k]) {
    val d = state.slots[k]
    val held = d == state.lifted
    val here = d == current
    val at = remember { MoonPlace() }
    val circle = JustStudyTheme.colors.navActive
    // 1 closed, 0 from p 0.25: how much of the closed bar's look is left.
    val closed = { (1f - state.p * 4f).coerceIn(0f, 1f) }
    val raised = { -BarIconLift.value * state.liftOf(d) * closed() - if (here && !held) 5f * (1f - closed()) * state.p.coerceIn(0f, 1f) else 0f }
    Box(
        Modifier.size(84.dp, 68.dp)
            .graphicsLayer {
                state.tick
                state.where(d, at)
                translationX = (at.x - 42f).dp.toPx()
                translationY = (at.y - 34f).dp.toPx()
                val s = at.scale * state.popOf(d)
                scaleX = s; scaleY = s
                alpha = at.alpha
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
            .drawBehind {
                if (!here || held) return@drawBehind // before reading the tick: only the marked one is drawn again each frame
                state.tick
                if (closed() > 0f && k < BarDestination.InBar) return@drawBehind
                drawCircle(circle, (22f - 3f * state.p.coerceIn(0f, 1f)).dp.toPx(), center + Offset(0f, raised().dp.toPx()))
            }
            .clearAndSetSemantics {
                contentDescription = d.spoken; role = Role.Button; selected = here
                traversalIndex = -1f + k / 100f
                onClick { onTap(d); true }
                customActions = listOf(CustomAccessibilityAction("Close") { state.close(); true })
            },
        contentAlignment = Alignment.Center,
    ) {
        if (held) Box(Modifier.size(50.dp).shadow(10.dp, CircleShape).background(circle, CircleShape))
        LucideIcon(
            d.icon, contentDescription = null, tint = Color.White, strokeWidth = if (here) 2.5f else 2f,
            modifier = Modifier.graphicsLayer {
                state.tick
                translationY = raised().dp.toPx()
                rotationZ = state.trembleOf(d)
                // Trembling, its picture is turned: its strokes are not drawn again each frame.
                compositingStrategy = if (state.tremble > 0f && !held) CompositingStrategy.Offscreen else CompositingStrategy.Auto
                val s = 1f + (26f / 24f - 1f) * state.liftOf(d) * closed()
                scaleX = s; scaleY = s
            },
        )
        Text(
            d.label,
            Modifier.align(Alignment.TopCenter).offset(y = 48.dp).widthIn(max = 84.dp).graphicsLayer {
                state.tick
                // Lifted, the title goes over the circle.
                translationY = if (held) -58.dp.toPx() else BarLabelShift.toPx() * state.liftOf(d) * closed() + if (here) 4.dp.toPx() * (1f - closed()) * state.p.coerceIn(0f, 1f) else 0f
            },
            style = JustStudyTheme.korean.navLabel, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The moon's outline, in the same Path, made again only when it changes. */
private class MoonEdge {
    private val path = Path()
    private var made = -1
    private var width = 0f
    private val across = FloatArray(EdgePoints + 1)
    val scratch = MoonPlace()

    fun of(state: MoonState, density: Float, heightPx: Float): Path {
        if (made == state.shape) return path
        made = state.shape
        if (width != state.width) {
            width = state.width
            for (i in across.indices) across[i] = width / 2f * (1f - cos(PI.toFloat() * i / EdgePoints)) // closer together at the steep sides
        }
        val bottom = heightPx + 40f * density
        path.rewind()
        path.moveTo(-2f * density, bottom)
        path.lineTo(-2f * density, state.edge(0f) * density)
        for (x in across) path.lineTo(x * density, state.edge(x) * density)
        path.lineTo((width + 2f) * density, state.edge(width) * density)
        path.lineTo((width + 2f) * density, bottom)
        path.close()
        return path
    }
}

/** What is under the half moon: while it is open, the moon is all there is for TalkBack. */
fun Modifier.behind(state: MoonState): Modifier = if (state.open) clearAndSetSemantics {} else this

/**
 * The closed bar follows a finger that goes up from it, unless [blocked] (the keyboard is over it). A finger that slides,
 * to any side, no longer taps the icon under it (D0213-3).
 */
internal suspend fun PointerInputScope.pullUp(state: MoonState, blocked: () -> Boolean) = awaitEachGesture {
    val down = awaitFirstDown(requireUnconsumed = false)
    val slop = viewConfiguration.touchSlop
    var y = down.position.y // where going up counts from: a finger may go down first
    var slid = false
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
        if (!change.pressed || change.isConsumed) return@awaitEachGesture
        slid = slid || (change.position - down.position).getDistance() > slop
        if (slid) change.consume()
        if (change.position.y - y < -slop && !blocked()) return@awaitEachGesture followPull(state, change.id, change.position, state.p)
        if (abs(change.position.y - y) > slop) y = change.position.y
    }
}

private suspend fun AwaitPointerEventScope.followPull(state: MoonState, id: PointerId, start: Offset, from: Float) {
    val speed = VelocityTracker().apply { addPosition(currentEvent.changes.first().uptimeMillis, start) }
    var ended = false
    state.pullStart(start.x.toDp().value)
    try {
        while (true) {
            val change = awaitDragOrCancellation(id) ?: break
            speed.addPosition(change.uptimeMillis, change.position)
            if (!change.pressed) { ended = true; break }
            state.pullTo(from, (start.y - change.position.y).toDp().value, change.position.x.toDp().value)
            change.consume()
        }
    } finally {
        // Taken away half way (the bar left the screen): back to where it was.
        state.pullEnd(from, if (ended) speed.calculateVelocity().y.toDp().value / 1000f else if (from > 0.5f) -1f else 1f)
    }
}

/** Open: a tap on an icon opens it, outside closes; down closes with the finger; sideways, layer 3 turns; held still, an icon is
 * lifted and goes with the finger. Nothing goes through. */
private suspend fun PointerInputScope.moonGestures(state: MoonState, onTap: (BarDestination) -> Unit) = awaitEachGesture {
    val down = awaitFirstDown()
    down.consume()
    val x0 = down.position.x.toDp().value
    val y0 = down.position.y.toDp().value
    val icon = state.press(x0, y0)
    val from = state.p
    val turned = state.wheel
    val speed = VelocityTracker().apply { addPosition(down.uptimeMillis, down.position) }
    var kind: MoonDrag? = null
    var held = false
    var last = down
    try {
        while (true) {
            val waiting = kind == null && !held && icon >= 0
            val left = HoldMs - (last.uptimeMillis - down.uptimeMillis)
            val event = if (!waiting) awaitPointerEvent() else withTimeoutOrNull(left.coerceAtLeast(1)) { awaitPointerEvent() }
            if (event == null) {
                held = state.lift(icon, last.position.x.toDp().value, last.position.y.toDp().value)
                if (!held) kind = MoonDrag.None // still opening: neither a tap nor a drag
                continue
            }
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            last = change
            speed.addPosition(change.uptimeMillis, change.position)
            val x = change.position.x.toDp().value
            val y = change.position.y.toDp().value
            if (!change.pressed) {
                change.consume()
                when {
                    held -> { state.carry(x, y); state.drop() }
                    kind == MoonDrag.Turn -> Unit // below
                    kind == null && icon >= 0 -> onTap(state.slots[icon])
                    kind == null && state.isOutside(x, y) -> state.close()
                }
                break
            }
            if (held) { state.carry(x, y); change.consume(); continue }
            if (kind == null && hypot(x - x0, y - y0) > DragSlop) {
                kind = state.dragKind(x0, y0, x - x0, y - y0)
                if (kind == MoonDrag.Pull) { change.consume(); followPull(state, change.id, change.position, from); return@awaitEachGesture }
            }
            if (kind == MoonDrag.Turn) state.turnTo(turned, x - x0)
            if (change.positionChange() != Offset.Zero) change.consume()
        }
    } finally {
        if (held) state.drop(cancel = true) // taken away half way; already dropped, it does nothing
        if (kind == MoonDrag.Turn) state.turnEnd(speed.calculateVelocity().x.toDp().value / 1000f)
        else if (kind != MoonDrag.Pull) state.settleWheel()
    }
}
