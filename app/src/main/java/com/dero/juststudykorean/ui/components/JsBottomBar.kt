package com.dero.juststudykorean.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dero.juststudykorean.ui.navigation.TopLevel
import com.dero.juststudykorean.ui.navigation.PageSlide
import androidx.compose.runtime.withFrameNanos
import kotlin.math.abs
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.Motion
import com.dero.juststudykorean.ui.theme.Tokens
import com.dero.juststudykorean.ui.theme.reduceMotion
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** What the bubble rises over the bar's edge: screens with a control fixed at the bottom (Teacher) leave this room. */
val BarBubbleRise = 20.dp

private val Bubble = 44.dp
private val Gap = 9.dp // air between the bubble and the notch (D0212-7)
private val Fillet = 8.dp // the rounded corners where the notch meets the edge
private val IconTop = 14.dp // D0212-9: the same air above the icon as under the label (icon 24 + 2 + label 14.6 ≈ 68 dp)
private val Icon = 24.dp // 26 dp in the bubble
private val LabelGap = 2.dp
private val BubbleCenterY = Bubble / 2 - BarBubbleRise // below the bar's edge
internal val BarIconLift = IconTop + Icon / 2 - BubbleCenterY // from its place in the bar to the bubble's centre
// Selected, the label sits 2 dp under the notch's edge: 2 dp under the bubble itself would put it inside the notch,
// white on the screen's background (unreadable in light mode). With these sizes it barely moves (+1 dp).
internal val BarLabelShift = (BubbleCenterY + Bubble / 2 + Gap + LabelGap) - (IconTop + Icon + LabelGap)
private const val MoveMs = 400
private const val PopMs = 460

/** Where the bubble's centre is, in px from the bar's left edge: item [position] (fractional while it slides) of [count] equal places. */
internal fun bubbleCenterX(position: Float, width: Float, count: Int): Float = (position + 0.5f) * width / count

/**
 * The bar's shape: a [w] × [h] rectangle with a semicircular notch of radius [r] centred at ([cx], [cy]) (cy below the top
 * edge), whose two corners with the edge are rounded with radius [f]. One Path, so nothing is drawn over the screen above.
 */
internal fun notchedBar(w: Float, h: Float, cx: Float, cy: Float, r: Float, f: Float): Path {
    val d = sqrt((r + f) * (r + f) - (f - cy) * (f - cy)) // horizontal distance from the notch's centre to each fillet's
    val a = Math.toDegrees(atan2((f - cy).toDouble(), d.toDouble())).toFloat()
    val left = min(0f, cx - d)
    val right = max(w, cx + d)
    return Path().apply {
        moveTo(left, 0f)
        lineTo(cx - d, 0f)
        arcTo(Rect(Offset(cx - d, f), f), -90f, 90f - a, false)
        arcTo(Rect(Offset(cx, cy), r), 180f - a, -(180f - 2 * a), false)
        arcTo(Rect(Offset(cx + d, f), f), 180f + a, 90f - a, false)
        lineTo(right, 0f)
        lineTo(right, h)
        lineTo(left, h)
        close()
    }
}

/** A pop of one icon: [n] counts them, [waitMs] lets the bubble arrive first. */
private data class Pop(val n: Int, val waitMs: Long)

/**
 * Bottom bar on `action` (design/ajustes.md AJ-01, D0212-3…5, D0212-7): five destinations sharing the width.
 * 56 dp plus the navigation inset; white 24 dp icons with their 11 sp label 2 dp below. The active one sits in a 44 dp
 * `nav-active` bubble (icon 26 dp) that rises 20 dp over the bar's edge, inside a notch of the bar's own shape, with its
 * label 2 dp under the bubble; the bubble slides between destinations (400 ms, EaseInOut) and the new icon pops when it
 * arrives. With reduce motion everything jumps to its place. [current] null or not one of the five: a plain bar, without
 * bubble or notch (D022-3); they shrink away and grow back in place. Pulled up it opens [moon], drawn by [HalfMoon] in
 * the bar's place; [slide], while a finger goes to the next screen, has the bubble; the five are the first of its order, and [onGames] opens the one that isn't a destination.
 */
@Composable
fun JsBottomBar(current: TopLevel?, onSelect: (TopLevel) -> Unit, modifier: Modifier = Modifier, moon: MoonState? = null, onGames: () -> Unit = {}, slide: PageSlide? = null) {
    val items = (moon?.slots ?: BarDestination.entries).take(BarDestination.InBar)
    val ime = WindowInsets.ime
    val nav = WindowInsets.navigationBars
    val density = LocalDensity.current
    val blocked = { ime.getBottom(density) > 0 || slide?.moving == true }
    val colors = JustStudyTheme.colors
    val pops = remember { mutableStateMapOf<Int, Pop>() }
    val reduce = reduceMotion()
    val index = if (current == null) -1 else items.indexOfFirst { it.target == current }
    val move = if (reduce) snap() else tween<Float>(MoveMs, easing = Motion.EaseInOut)
    val grown by animateFloatAsState(if (index >= 0) 1f else 0f, move, label = "grown")
    val position = remember { Animatable(max(index, 0).toFloat()) }
    val arrived = index >= 0 && slide?.landed == index
    LaunchedEffect(index) {
        if (index < 0) return@LaunchedEffect
        if (arrived) { // the finger has already taken the bubble there: the slide lets go of it once everything is in place
            position.snapTo(index.toFloat())
            repeat(2) { withFrameNanos {} }
            slide?.landed = null
        } else if (grown < 0.05f) position.snapTo(index.toFloat()) else position.animateTo(index.toFloat(), move)
    }
    var shown by remember { mutableStateOf(current) }
    LaunchedEffect(current) {
        if (current == shown) return@LaunchedEffect // opening the app: already in place, no pop
        shown = current
        if (index < 0) return@LaunchedEffect
        pops[index] = Pop((pops[index]?.n ?: 0) + 1, if (reduce || arrived) 0L else MoveMs.toLong())
    }
    Box(
        modifier
            .fillMaxWidth()
            .then(
                if (moon == null) Modifier
                else Modifier.onSizeChanged { moon.barHeightPx = it.height }.pointerInput(moon) { pullUp(moon, blocked) }
                    .drawWithContent { if (!moon.visible) drawContent() },
            )
            .drawBehind {
                val g = grown
                if (g <= 0f) { drawRect(colors.action); return@drawBehind }
                // Turned on its side, the system's buttons take one end of the bar: the five share what is left.
                val left = nav.getLeft(this, layoutDirection).toFloat()
                val cx = left + bubbleCenterX(slide?.bubble(index) ?: position.value, size.width - left - nav.getRight(this, layoutDirection), items.size)
                val cy = BubbleCenterY.toPx() * g
                drawPath(notchedBar(size.width, size.height, cx, cy, (Bubble / 2 + Gap).toPx() * g, Fillet.toPx() * g), colors.action)
                drawCircle(colors.navActive, (Bubble / 2).toPx() * g, Offset(cx, cy))
            }
            .navigationBarsPadding(),
    ) {
        Row(Modifier.fillMaxWidth().selectableGroup()) {
            items.forEachIndexed { i, item ->
                val selected = i == index
                androidx.compose.runtime.key(item) { BarPlace(item, selected, pops[i], reduce, if (arrived) snap() else move, { slide?.bubble(index)?.let { (1f - abs(i - it)).coerceAtLeast(0f) } }, moon?.let { { if (!blocked()) it.openAll() } }, Modifier.weight(1f)) {
                    if (selected) pops[i] = Pop((pops[i]?.n ?: 0) + 1, 0L)
                    item.target?.let(onSelect) ?: onGames()
                } }
            }
        }
    }
}

@Composable
private fun BarPlace(
    item: BarDestination,
    selected: Boolean,
    pop: Pop?,
    reduce: Boolean,
    move: androidx.compose.animation.core.AnimationSpec<Float>,
    slid: () -> Float?, // how far up a slide has the icon; null: its own lift
    onShowAll: (() -> Unit)?,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val own by animateFloatAsState(if (selected) 1f else 0f, move, label = "lift")
    val lift = { slid() ?: own }
    val popScale = remember { Animatable(1f) }
    val popTurn = remember { Animatable(0f) }
    var iconKey by remember { mutableStateOf(0) }
    LaunchedEffect(pop) {
        if (pop == null) return@LaunchedEffect
        delay(pop.waitMs)
        iconKey++ // its own Lucide animation, as before
        if (reduce) return@LaunchedEffect
        coroutineScope {
            launch {
                popScale.snapTo(0.5f)
                popScale.animateTo(1.15f, tween(PopMs / 2, easing = Motion.EaseOut))
                popScale.animateTo(1f, tween(PopMs / 2, easing = Motion.EaseInOut))
            }
            launch {
                popTurn.snapTo(-20f)
                popTurn.animateTo(6f, tween(PopMs / 2, easing = Motion.EaseOut))
                popTurn.animateTo(0f, tween(PopMs / 2, easing = Motion.EaseInOut))
            }
        }
    }
    Column(
        modifier
            .heightIn(min = Tokens.BottomBarH)
            .selectable(selected, interactionSource = null, indication = null, role = Role.Tab, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = item.spoken; this.selected = selected; role = Role.Tab
                if (onShowAll != null) customActions = listOf(CustomAccessibilityAction("Show all screens") { onShowAll(); true })
            }
            .padding(vertical = IconTop),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(LabelGap),
    ) {
        Box(Modifier.fillMaxWidth().height(Icon), contentAlignment = Alignment.Center) {
            LucideIcon(
                item.icon, contentDescription = null, size = Icon, tint = Color.White, strokeWidth = if (selected) 2.5f else 2f, animateKey = iconKey,
                modifier = Modifier.graphicsLayer {
                    translationY = -BarIconLift.toPx() * lift()
                    val s = (1f + (26f / 24f - 1f) * lift()) * popScale.value // 24 dp in the bar, 26 dp in the bubble
                    scaleX = s
                    scaleY = s
                    rotationZ = popTurn.value
                },
            )
        }
        Text(
            item.label, Modifier.padding(horizontal = 2.dp).graphicsLayer { translationY = BarLabelShift.toPx() * lift() },
            style = JustStudyTheme.korean.navLabel, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
        )
    }
}
