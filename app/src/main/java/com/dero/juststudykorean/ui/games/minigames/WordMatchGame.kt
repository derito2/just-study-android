package com.dero.juststudykorean.ui.games.minigames

import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.positionInRoot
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

private const val WAVE_MS = 90L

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
    val pairs = remember { mutableStateMapOf<Int, Int>() } // Korean row → meaning row
    val shown = remember { mutableStateListOf<Int>() } // Korean rows the check's wave has reached
    val bounds = remember { mutableStateMapOf<Pair<Boolean, Int>, Rect>() } // (meaning side, row) → bounds in the board
    var drag by remember { mutableStateOf<Pair<Offset, Offset>?>(null) }
    var origin by remember { mutableStateOf(Offset.Zero) } // the box in the root: tiles' bounds are kept relative to it
    var done by remember { mutableStateOf(false) }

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
        for (row in spec.koreanOrder.indices) { shown += row; delay(WAVE_MS) }
        delay(300)
        val wrongRows = pairs.keys.filter { !right(it) }
        val failed = wrongRows.flatMap { l -> listOf(items[item(false, l)].key, items[item(true, pairs.getValue(l))].key) }.distinct()
        onResult(RoundResult(if (wrongRows.isEmpty()) Outcome.WON else Outcome.LOST, wrongRows.size, 0, spec.targets, failed))
    }

    // A joined tile: brand until the check's wave reaches its row, then right or wrong.
    fun outlineOf(l: Int): Color? = if (l !in pairs) null else if (l !in shown) c.brand else if (right(l)) c.correctDeco else c.wrongBorder

    fun anchor(meaningSide: Boolean, row: Int): Offset? = bounds[meaningSide to row]?.let { if (meaningSide) Offset(it.left, it.center.y) else Offset(it.right, it.center.y) }

    fun hit(at: Offset): Pair<Boolean, Int>? = bounds.entries.firstOrNull { it.value.contains(at) }?.key

    Box(
        Modifier
            .fillMaxWidth()
            .onGloballyPositioned { origin = it.positionInRoot() }
            .pointerInput(spec, paused) {
                if (paused) return@pointerInput
                var from: Pair<Boolean, Int>? = null
                detectDragGestures(
                    onDragStart = { at -> from = hit(at)?.takeIf { (side, row) -> !done && !joined(side, row) }; from?.let { (s, r) -> anchor(s, r)?.let { a -> drag = a to at } } },
                    onDrag = { change, _ -> drag = drag?.let { it.first to change.position } },
                    onDragEnd = {
                        val start = from
                        val end = drag?.second?.let(::hit)
                        drag = null
                        if (start != null && end != null && start.first != end.first && !joined(end.first, end.second)) {
                            if (start.first) attempt(end.second, start.second) else attempt(start.second, end.second)
                        }
                    },
                    onDragCancel = { drag = null },
                )
            }
            .drawBehind {
                fun curve(a: Offset, b: Offset, color: Color, alpha: Float) {
                    val dx = (b.x - a.x) * 0.4f
                    val path = Path().apply { moveTo(a.x, a.y); cubicTo(a.x + dx, a.y, b.x - dx, b.y, b.x, b.y) }
                    drawPath(path, color.copy(alpha = alpha), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                }
                for ((l, r) in pairs) {
                    val a = anchor(false, l) ?: continue
                    val b = anchor(true, r) ?: continue
                    curve(a, b, if (l !in shown) c.brand else if (right(l)) c.correctDeco else c.wrongBorder, 1f)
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
                        Modifier.fillMaxWidth().onGloballyPositioned { bounds[false to row] = it.boundsInRoot().translate(-origin) },
                        state = if (left == row) TileState.Selected else TileState.Normal, outline = outlineOf(row), minHeight = 56.dp, maxLines = 2, description = description,
                    )
                }
            }
            Spacer(Modifier.width(35.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(ROW_GAP)) {
                spec.meaningOrder.forEachIndexed { row, i ->
                    val l = pairs.entries.firstOrNull { it.value == row }?.key
                    Tile(
                        items[i].meaning, { tap(true, row) },
                        Modifier.fillMaxWidth().onGloballyPositioned { bounds[true to row] = it.boundsInRoot().translate(-origin) },
                        korean = false, state = if (right == row) TileState.Selected else TileState.Normal, outline = l?.let(::outlineOf), minHeight = 56.dp, maxLines = 2,
                        description = if (l != null) "${items[i].meaning}, joined" else "${items[i].meaning}, not joined",
                    )
                }
            }
        }
    }
}

private val ROW_GAP = 20.dp
