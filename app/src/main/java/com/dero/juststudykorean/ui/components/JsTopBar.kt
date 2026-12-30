package com.dero.juststudykorean.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurScope
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.blur.BlurRadiusSpec
import androidx.compose.ui.graphics.blur.BlurStop
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.Tokens
import kotlin.math.roundToInt

/** design/cabecera-borrosa.md 4: height inside the header's zone (0 = top) → blur and veil of the background colour. */
private class HeaderStop(val at: Float, val blur: Dp, val veil: Float)

private val HEADER_STOPS = listOf(
    HeaderStop(0f, 14.dp, 0.74f), HeaderStop(0.45f, 9.dp, 0.74f), HeaderStop(0.60f, 5.dp, 0.58f),
    HeaderStop(0.72f, 3.dp, 0.44f), HeaderStop(0.86f, 1.dp, 0.22f), HeaderStop(1f, 0.dp, 0f),
)

/** How far over its top the content of a [JsTopBarScreen] may draw: the laurel of the streak goes up 8 dp. */
private val STICKS_OUT = Tokens.Space4

/** The blur of the header's [zone] in a strip [height] tall that starts [skipped] below its top: place in the strip (0 to 1) and radius. */
internal fun headerBlur(zone: Dp, skipped: Dp, height: Dp): List<Pair<Float, Dp>> {
    val stops = HEADER_STOPS.map { zone * it.at - skipped to it.blur }
    val next = stops.indexOfFirst { it.first > 0.dp }.takeIf { it > 0 } ?: return listOf(0f to 0.dp)
    val (above, below) = stops[next - 1] to stops[next]
    val first = lerp(above.second, below.second, -above.first / (below.first - above.first))
    return listOf(0f to first) + stops.drop(next).map { (at, blur) -> (at / height).coerceAtMost(1f) to blur }
}

/**
 * A screen with [JsTopBar] (design/cabecera-borrosa.md): the content takes the whole height and passes behind the title
 * and whatever is [fixed] under it, more blurred and fainter the higher it is. The content scrolls with [content]'s
 * padding on top, so at rest it starts right below the header. Android 12 has no progressive blur: only the veil shows.
 * [bare]: true while the content stays below the header, bar what sticks out up to [STICKS_OUT] over its top. Then only that much
 * is blurred: the rest of the header has nothing behind (D0228).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JsTopBarScreen(
    title: String,
    ko: String,
    onMore: (() -> Unit)?,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    forceFolded: Boolean = false,
    subtitle: String? = null,
    subtitleKo: String? = null,
    bare: () -> Boolean = { false },
    fixed: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.(top: PaddingValues) -> Unit,
) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val background = MaterialTheme.colorScheme.background
    Scaffold(
        Modifier.fillMaxSize().background(background).then(modifier).nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            // TalkBack reads it first, and it takes the touches: nothing behind it can be pressed.
            Column(Modifier.semantics { isTraversalGroup = true; traversalIndex = -1f }.pointerInput(Unit) {}) {
                JsTopBar(title, ko, scroll, onMore, onBack, forceFolded = forceFolded, subtitle = subtitle, subtitleKo = subtitleKo)
                fixed()
            }
        },
        containerColor = Color.Transparent,
        contentColor = LocalContentColor.current,
        contentWindowInsets = WindowInsets(0),
    ) { top ->
        // The zone ends 16 dp below the header, and reaches there with the finger: at rest it covers nothing of the content.
        // Derived: past those 16 dp nothing changes, so the blur and the veil are not made again on every frame.
        val density = LocalDensity.current
        val zone by remember(top, scroll.state, density) {
            derivedStateOf { top.calculateTopPadding() + with(density) { (-scroll.state.contentOffset).toDp() }.coerceIn(0.dp, Tokens.Space4) }
        }
        val isBare by rememberUpdatedState(bare)
        val skipped by remember(top, density) { // px
            derivedStateOf { if (isBare()) with(density) { (top.calculateTopPadding() - STICKS_OUT).roundToPx() }.coerceAtLeast(0) else 0 }
        }
        val blur = remember(top, scroll.state, density) {
            val block: BlurScope.() -> Unit = {
                if (size.height > 0.dp && zone > 0.dp) {
                    blurRadiusSpec = BlurRadiusSpec.verticalGradient(headerBlur(zone, with(density) { skipped.toDp() }, size.height).map { (at, blur) -> BlurStop(at, blur) })
                }
            }
            block
        }
        // Only the strip behind the header goes through the blur: over the whole screen it cost the GPU 4 ms a frame.
        val drawn = rememberGraphicsLayer()
        val strip: Density.() -> Int = { top.calculateTopPadding().roundToPx() + Tokens.Space4.roundToPx() }
        Box {
            Column(
                Modifier.fillMaxSize().semantics { isTraversalGroup = true }.drawWithContent {
                    drawn.record { this@drawWithContent.drawContent() }
                    clipRect(top = strip().toFloat()) { drawLayer(drawn) }
                },
            ) { content(top) }
            Spacer(
                Modifier.fillMaxWidth()
                    .layout { measurable, constraints ->
                        val height = strip().coerceAtMost(constraints.maxHeight)
                        val placeable = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
                        layout(placeable.width, height) { placeable.place(0, 0) }
                    }
                    .drawWithCache {
                        val height = zone.toPx()
                        val veil = Brush.verticalGradient(*HEADER_STOPS.map { it.at to background.copy(alpha = it.veil) }.toTypedArray(), endY = height)
                        onDrawWithContent {
                            drawContent()
                            if (height > 0f) drawRect(veil, size = Size(size.width, height))
                        }
                    }
                    .layout { measurable, constraints ->
                        val height = (constraints.maxHeight - skipped).coerceAtLeast(0)
                        val placeable = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
                        layout(placeable.width, constraints.maxHeight) { placeable.place(0, skipped) }
                    }
                    .blur(blur)
                    .drawBehind { translate(top = -skipped.toFloat()) { drawLayer(drawn) } },
            )
        }
    }
}

/**
 * Top bar of every destination (design/shell.md, `shell-topbar-*`): a 64 dp row with `page-title` and its Korean
 * (55 %, 60 % opacity) and More (`menu`, 48 dp); below, only on the BETA screens (D0212-1), the `muted` subtitle and its Korean. Scrolling folds the
 * subtitle away and the title keeps its size; only [forceFolded] makes it `section-title`. Second-level screens get `chevron-left`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JsTopBar(
    title: String,
    ko: String,
    scrollBehavior: TopAppBarScrollBehavior,
    onMore: (() -> Unit)?,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    forceFolded: Boolean = false,
    subtitle: String? = null,
    subtitleKo: String? = null,
) {
    val ink = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val state = scrollBehavior.state
    // Without the subtitle nothing folds: the default limit (-infinity) made exitUntilCollapsed swallow every upward scroll.
    if (subtitle == null && subtitleKo == null) SideEffect { state.heightOffsetLimit = 0f }
    var moreTaps by remember { mutableIntStateOf(0) }
    var backTaps by remember { mutableIntStateOf(0) }
    Column(
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(TopAppBarDefaults.windowInsets),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = if (onBack != null) Tokens.Space1 else Tokens.Space4, end = Tokens.Space1),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(onClick = { backTaps++; onBack() }) {
                    LucideIcon(Lucide.ChevronLeft, contentDescription = "Back", tint = ink, animateKey = backTaps)
                }
            }
            Box(Modifier.weight(1f)) {
                if (forceFolded) {
                    Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                } else {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(title, Modifier.alignByBaseline().weight(1f, fill = false).semantics { heading() }, style = MaterialTheme.typography.headlineLarge, color = ink)
                        KoSide(ko, MaterialTheme.typography.headlineLarge.fontSize, Modifier.alignByBaseline(), ratio = 0.55f, color = ink.copy(alpha = 0.6f))
                    }
                }
            }
            if (onMore != null) {
                IconButton(onClick = { moreTaps++; onMore() }) {
                    LucideIcon(Lucide.Menu, contentDescription = "More", tint = ink, animateKey = moreTaps)
                }
            } else {
                Spacer(Modifier.width(Tokens.Space3))
            }
        }
        if (subtitle != null || subtitleKo != null) {
            // The subtitle block folds with the scroll: its height is the scroll behaviour's limit.
            Layout(
                content = {
                    Column(Modifier.padding(start = Tokens.Space4, end = Tokens.Space4, bottom = Tokens.Space4)) {
                        if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = muted)
                        if (subtitleKo != null) Text(subtitleKo, style = JustStudyTheme.korean.koBelow, color = muted)
                    }
                },
                modifier = Modifier.clipToBounds(),
            ) { measurables, constraints ->
                val block = measurables.first().measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
                state.heightOffsetLimit = -block.height.toFloat()
                val height = (block.height + state.heightOffset).roundToInt().coerceIn(0, block.height)
                layout(constraints.maxWidth, height) { block.place(0, height - block.height) }
            }
        }
    }
}
