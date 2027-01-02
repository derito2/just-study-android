package com.dero.juststudykorean.ui.games.minigames

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import com.dero.juststudykorean.korean.games.Outcome
import com.dero.juststudykorean.korean.games.RoundResult
import com.dero.juststudykorean.korean.games.RoundSpec
import com.dero.juststudykorean.ui.games.pieces.Tile
import com.dero.juststudykorean.ui.games.pieces.TileState
import com.dero.juststudykorean.ui.games.stage.StageScope
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.PathMeasure
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import com.dero.juststudykorean.ui.theme.Motion
import com.dero.juststudykorean.ui.theme.reduceMotion
import kotlin.math.PI
import kotlin.math.sin

private const val WAVE_MS = 90L
private const val GLINT_MS = 450

/**
 * Word Match (games-minigames.md 2, GA-30): two columns shuffled apart; tap one tile then one of the other side, or drag a
 * line from one to the other. Every pair looks the same (a brand line, both tiles with a brand border), right or not;
 * tapping a joined tile undoes its pair. The last pair checks them all in a wave from the top: right pairs in
 * correct-deco, wrong ones in wrong-border. All right wins; one or more wrong loses (a wrong pair counts against both
 * words).
 */
@Composable
fun WordMatchGame(spec: RoundSpec.WordMatch, paused: Boolean, onResult: (RoundResult) -> Unit, stage: StageScope) {
    LaunchedEffect(spec) { stage.clear() }
    val c = JustStudyTheme.colors
    val items = spec.items
    var left by remember { mutableStateOf<Int?>(null) } // a row of the Korean column
    var right by remember { mutableStateOf<Int?>(null) } // a row of the meaning column
    // D0201-12: the round's state is saved (it outlives the activity).
    val pairs = com.dero.juststudykorean.ui.games.rememberSavedMap<Int, Int>() // Korean row → meaning row
    val shown = com.dero.juststudykorean.ui.games.rememberSavedList<Int>() // Korean rows the check's wave has reached
    val bounds = remember { mutableStateMapOf<Pair<Boolean, Int>, Rect>() } // (meaning side, row) → bounds in the board
    var drag by remember { mutableStateOf<Pair<Offset, Offset>?>(null) }
    // The board: the tiles' bounds are kept relative to it and never clipped, so a line goes with its tiles when it scrolls.
    var board by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val area = com.dero.juststudykorean.ui.games.LocalGameArea.current
    fun place(meaningSide: Boolean, row: Int, tile: LayoutCoordinates) { board?.takeIf { it.isAttached }?.let { bounds[meaningSide to row] = it.localBoundingBoxOf(tile, clipBounds = false) } }
    var done by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    // Phase 19C-2 (D19-12): when the check reaches a right pair, a glint runs along its line and both ends ring (motion off: none).
    val still = LocalFrozenMotion.current || reduceMotion()
    val glints = remember { mutableStateMapOf<Int, Float>() } // Korean row → the glint's way along its line (0…1)

    fun item(meaningSide: Boolean, row: Int) = if (meaningSide) spec.meaningOrder[row] else spec.koreanOrder[row]
    fun joined(meaningSide: Boolean, row: Int) = if (meaningSide) row in pairs.values else row in pairs.keys
    fun right(l: Int) = pairs[l]?.let { item(false, l) == item(true, it) } == true

    fun attempt(l: Int, r: Int) {
        left = null; right = null
        if (joined(false, l) || joined(true, r)) return
        pairs[l] = r
        if (pairs.size == items.size) done = true
    }

    fun tap(meaningSide: Boolean, row: Int) {
        if (paused || done) return
        if (joined(meaningSide, row)) { // undo its pair
            if (meaningSide) pairs.entries.firstOrNull { it.value == row }?.let { pairs.remove(it.key) } else pairs.remove(row)
            return
        }
        if (meaningSide) right = if (right == row) null else row else left = if (left == row) null else row
        val l = left
        val r = right
        if (l != null && r != null) attempt(l, r)
    }

    LaunchedEffect(done) {
        if (!done) return@LaunchedEffect
        for (row in spec.koreanOrder.indices) {
            shown += row
            // It ends before the result (and its ribbon): late rows get a shorter glint rather than a late one.
            val glintMs = minOf(GLINT_MS, ((spec.koreanOrder.size - row) * WAVE_MS + 300).toInt())
            if (!still && row in pairs && right(row)) launch { animate(0f, 1f, animationSpec = tween(glintMs, easing = Motion.EaseInOut)) { v, _ -> glints[row] = v } }
            delay(WAVE_MS)
        }
        delay(300)
        val wrongRows = pairs.keys.filter { !right(it) }
        val failed = wrongRows.flatMap { l -> listOf(items[item(false, l)].key, items[item(true, pairs.getValue(l))].key) }.distinct()
        onResult(RoundResult(if (wrongRows.isEmpty()) Outcome.WON else Outcome.LOST, wrongRows.size, 0, spec.targets, failed))
    }

    // A joined tile: a brand border until the check's wave reaches its row; then (D0201-4) right or wrong fill, border and shadow.
    fun outlineOf(l: Int): Color? = if (l in pairs && l !in shown) c.brand else null
    fun checked(l: Int?): TileState? = if (l == null || l !in pairs || l !in shown) null else if (right(l)) TileState.Correct else TileState.Wrong
    fun shadowOf(l: Int?): Color? = when (checked(l)) { TileState.Correct -> c.correctDeco; TileState.Wrong -> c.wrongBorder; else -> null }

    fun anchor(meaningSide: Boolean, row: Int): Offset? = bounds[meaningSide to row]?.let { if (meaningSide) Offset(it.left, it.center.y) else Offset(it.right, it.center.y) }

    fun hit(at: Offset): Pair<Boolean, Int>? = bounds.entries.firstOrNull { it.value.contains(at) }?.key

    Box(
        Modifier
            .fillMaxWidth()
            .onGloballyPositioned { board = it }
            .pointerInput(spec, paused, area) {
                if (paused) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    // D0241-6: a board that does not fit leaves up and down to its scroll; only a finger that goes to the
                    // other side draws a line. One that fits takes a drag in any direction, as always.
                    val scrolls = area > 0.dp && size.height > area.roundToPx()
                    val moved = (if (scrolls) awaitHorizontalTouchSlopOrCancellation(down.id) { c, _ -> c.consume() }
                        else awaitTouchSlopOrCancellation(down.id) { c, _ -> c.consume() }) ?: return@awaitEachGesture
                    val from = hit(down.position)?.takeIf { (side, row) -> !done && !joined(side, row) }
                    val start = from?.let { (side, row) -> anchor(side, row) }
                    fun move(to: Offset) { if (start != null) drag = start to to }
                    move(moved.position)
                    val lifted = drag(moved.id) { move(it.position); it.consume() }
                    val end = drag?.second?.let(::hit)
                    drag = null
                    if (lifted && from != null && end != null && from.first != end.first && !joined(end.first, end.second)) {
                        if (from.first) attempt(end.second, from.second) else attempt(from.second, end.second)
                    }
                }
            }
            .drawBehind {
                fun path(a: Offset, b: Offset): Path {
                    val dx = (b.x - a.x) * 0.4f
                    return Path().apply { moveTo(a.x, a.y); cubicTo(a.x + dx, a.y, b.x - dx, b.y, b.x, b.y) }
                }
                fun curve(a: Offset, b: Offset, color: Color, alpha: Float) =
                    drawPath(path(a, b), color.copy(alpha = alpha), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                for ((l, r) in pairs) {
                    val a = anchor(false, l) ?: continue
                    val b = anchor(true, r) ?: continue
                    curve(a, b, if (l !in shown) c.brand else if (right(l)) c.correctDeco else c.wrongBorder, 1f)
                    val g = glints[l] ?: continue
                    if (g >= 1f) continue
                    val measure = PathMeasure().apply { setPath(path(a, b), false) }
                    val at = measure.getPosition(measure.length * g)
                    drawCircle(Color.White.copy(alpha = 0.9f * sin(PI * g).toFloat()), 4.dp.toPx(), at)
                    for (end in listOf(a, b)) drawCircle(c.correctDeco.copy(alpha = 1f - g), (3f + 7f * g) * density, end, style = Stroke(2.dp.toPx()))
                }
                drag?.let { (a, b) -> curve(a, b, c.brand, 1f) }
            },
    ) {
        // GA-21: 20 dp between the tiles of a column (6 rows still fit the OPPO's board without scrolling).
        Row(Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(ROW_GAP)) {
                spec.koreanOrder.forEachIndexed { row, i ->
                    val r = pairs[row]
                    val description = if (r != null) "${items[i].korean}, joined with ${items[item(true, r)].meaning}" else "${items[i].korean}, not joined"
                    Tile(
                        items[i].korean, { tap(false, row) },
                        Modifier.fillMaxWidth().onGloballyPositioned { place(false, row, it) },
                        state = if (left == row) TileState.Selected else checked(row) ?: TileState.Normal, outline = outlineOf(row), shadow = shadowOf(row), minHeight = 56.dp, maxLines = 2, description = description,
                    )
                }
            }
            Spacer(Modifier.width(35.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(ROW_GAP)) {
                spec.meaningOrder.forEachIndexed { row, i ->
                    val l = pairs.entries.firstOrNull { it.value == row }?.key
                    Tile(
                        items[i].meaning, { tap(true, row) },
                        Modifier.fillMaxWidth().onGloballyPositioned { place(true, row, it) },
                        korean = false, state = if (right == row) TileState.Selected else checked(l) ?: TileState.Normal, outline = l?.let(::outlineOf), shadow = shadowOf(l), minHeight = 56.dp, maxLines = Int.MAX_VALUE,
                        description = if (l != null) "${items[i].meaning}, joined" else "${items[i].meaning}, not joined",
                    )
                }
            }
        }
    }
}

private val ROW_GAP = 20.dp
