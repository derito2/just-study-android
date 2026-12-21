package com.dero.juststudykorean.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dero.juststudykorean.ui.navigation.TopLevel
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

/** One place in the bar: [target] null is Games, which opens on top and is never active. [name]: what TalkBack says. */
private data class BarItem(val label: String, val icon: Lucide, val target: TopLevel?, val name: String = label)

private val items = listOf(
    BarItem("Dash", Lucide.LayoutGrid, TopLevel.Dashboard, "Dashboard"),
    BarItem("Library", Lucide.BookText, TopLevel.Library),
    BarItem("Flash", Lucide.Layers, TopLevel.Flashcards, "Flashcards"),
    BarItem("Quiz", Lucide.Rocket, TopLevel.Quiz),
    BarItem("Teacher", Lucide.GraduationCap, TopLevel.Teacher),
    BarItem("Games", Lucide.Gamepad2, null),
    BarItem("Grammar", Lucide.Languages, TopLevel.Grammar),
)

private val ItemW = 76.dp
private val Bubble = 44.dp
private val Rise = 20.dp // the bubble's top above the bar's edge
private val Gap = 6.dp // air between the bubble and the notch
private val Fillet = 8.dp // the rounded corners where the notch meets the edge
private val IconTop = 8.dp
private val IconSlot = 30.dp
private val IconLift = 21.dp // from its place in the bar to the bubble's centre
private val LabelDrop = 3.dp
private const val MoveMs = 400
private const val PopMs = 460

/** Where the bubble's centre is, in px from the bar's left edge: item [position] (fractional while it slides), minus the scroll. */
internal fun bubbleCenterX(position: Float, itemPx: Int, scrollPx: Int): Float = (position + 0.5f) * itemPx - scrollPx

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
 * Bottom bar on `action` (design/ajustes.md AJ-01, D0212-3…5): seven 76 dp destinations in a row that scrolls sideways.
 * 64 dp plus the navigation inset; white 20 dp icons and 11 sp labels. The active one sits in a 44 dp `nav-active` bubble
 * that rises 20 dp over the bar's edge, inside a notch of the bar's own shape; the bubble slides between destinations
 * (400 ms, EaseInOut) and the new icon pops when it arrives. Choosing one that is not whole on screen scrolls it into view
 * (240 ms). With reduce motion everything jumps to its place.
 */
@Composable
fun JsBottomBar(current: TopLevel, onSelect: (TopLevel) -> Unit, modifier: Modifier = Modifier, onGames: () -> Unit = {}) {
    val colors = JustStudyTheme.colors
    val pops = remember { mutableStateMapOf<Int, Pop>() }
    val scroll = rememberScrollState()
    val reduce = reduceMotion()
    val density = LocalDensity.current
    val itemPx = with(density) { ItemW.roundToPx() } // each item is laid out at whole pixels
    val index = items.indexOfFirst { it.target == current }
    val move = if (reduce) snap() else tween<Float>(MoveMs, easing = Motion.EaseInOut)
    val position by animateFloatAsState(index.toFloat(), move, label = "bubble")
    var shown by remember { mutableStateOf(current) }
    LaunchedEffect(current) {
        if (current == shown) return@LaunchedEffect // opening the app: already in place, no pop
        shown = current
        pops[index] = Pop((pops[index]?.n ?: 0) + 1, if (reduce) 0L else MoveMs.toLong())
    }
    LaunchedEffect(current, scroll.viewportSize) {
        if (index < 0 || scroll.viewportSize == 0) return@LaunchedEffect
        val left = index * itemPx
        val right = (index + 1) * itemPx
        val to = when {
            left < scroll.value -> left
            right > scroll.value + scroll.viewportSize -> right - scroll.viewportSize
            else -> return@LaunchedEffect
        }
        if (reduce) scroll.scrollTo(to) else scroll.animateScrollTo(to, tween(240))
    }
    Box(
        modifier
            .fillMaxWidth()
            .drawBehind {
                val cx = bubbleCenterX(position, itemPx, scroll.value)
                val cy = (Bubble / 2 - Rise).toPx()
                drawPath(notchedBar(size.width, size.height, cx, cy, (Bubble / 2 + Gap).toPx(), Fillet.toPx()), colors.action)
                drawCircle(colors.navActive, (Bubble / 2).toPx(), Offset(cx, cy))
            }
            .navigationBarsPadding(),
    ) {
        Row(Modifier.horizontalScroll(scroll).selectableGroup()) {
            items.forEachIndexed { i, item ->
                val selected = item.target != null && item.target == current
                BarPlace(item, selected, pops[i], reduce, move) {
                    if (item.target == null || selected) pops[i] = Pop((pops[i]?.n ?: 0) + 1, 0L) // Games: only its pop
                    if (item.target == null) onGames() else onSelect(item.target)
                }
            }
        }
    }
}

@Composable
private fun BarPlace(
    item: BarItem,
    selected: Boolean,
    pop: Pop?,
    reduce: Boolean,
    move: androidx.compose.animation.core.AnimationSpec<Float>,
    onClick: () -> Unit,
) {
    val lift by animateFloatAsState(if (selected) 1f else 0f, move, label = "lift")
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
        Modifier
            .width(ItemW)
            .heightIn(min = Tokens.BottomBarH)
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .clearAndSetSemantics { contentDescription = item.name; this.selected = selected; role = Role.Tab }
            .padding(top = IconTop, bottom = Tokens.Space2),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Tokens.Space1),
    ) {
        Box(Modifier.fillMaxWidth().height(IconSlot), contentAlignment = Alignment.Center) {
            LucideIcon(
                item.icon, contentDescription = null, size = 20.dp, tint = Color.White, strokeWidth = if (selected) 2.5f else 2f, animateKey = iconKey,
                modifier = Modifier.graphicsLayer {
                    translationY = -IconLift.toPx() * lift
                    val s = (1f + 0.1f * lift) * popScale.value // 20 dp in the bar, 22 dp in the bubble
                    scaleX = s
                    scaleY = s
                    rotationZ = popTurn.value
                },
            )
        }
        Text(
            item.label, Modifier.graphicsLayer { translationY = LabelDrop.toPx() * lift },
            style = JustStudyTheme.korean.navLabel, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
        )
    }
}
