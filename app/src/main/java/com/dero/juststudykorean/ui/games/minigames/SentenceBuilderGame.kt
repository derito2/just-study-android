package com.dero.juststudykorean.ui.games.minigames

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dero.juststudykorean.korean.games.Evaluators
import com.dero.juststudykorean.korean.games.Outcome
import com.dero.juststudykorean.korean.games.RoundResult
import com.dero.juststudykorean.korean.games.RoundSpec
import com.dero.juststudykorean.ui.games.pieces.Slot
import com.dero.juststudykorean.ui.games.pieces.Tile
import com.dero.juststudykorean.ui.games.pieces.TileState
import com.dero.juststudykorean.ui.games.stage.StageScope
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import kotlinx.coroutines.delay
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.geometry.Rect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import com.dero.juststudykorean.ui.theme.reduceMotion
import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.key
import com.dero.juststudykorean.ui.games.pieces.DragBoard
import com.dero.juststudykorean.ui.games.pieces.draggablePiece
import com.dero.juststudykorean.ui.games.pieces.dropTarget
import com.dero.juststudykorean.ui.games.pieces.rememberDragBoard

/**
 * Sentence Builder (games-minigames.md 3): the translation, a line of slots, the shuffled tiles. Tap a tile to place
 * it in the first free slot, tap a placed one to take it back, or drag (GA-04). GA-22: checked as soon as every slot is
 * full, in whatever order they were filled; no Check and no final sign. The same last word in another order is neutral
 * (Korean allows several orders the app can't check).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SentenceBuilderGame(spec: RoundSpec.SentenceBuilder, paused: Boolean, onResult: (RoundResult) -> Unit, stage: StageScope) {
    LaunchedEffect(spec) { stage.clear() }
    val c = JustStudyTheme.colors
    val n = spec.answer.size
    val line = remember { mutableStateListOf<Int?>().apply { repeat(n) { add(null) } } }
    var outcome by remember { mutableStateOf<Outcome?>(null) }
    var shake by remember { mutableIntStateOf(0) }

    fun check() {
        val order = line.map { spec.tiles[it!!] }
        val o = Evaluators.sentence(spec, order)
        if (o == Outcome.LOST) shake++
        outcome = o
    }

    // GA-04: onto a slot (the word there goes back), between slots (they swap), onto the tray (back).
    fun put(tile: Int, target: Int) {
        if (paused || outcome != null) return
        val from = line.indexOf(tile)
        if (target == DragBoard.TRAY) { if (from >= 0) line[from] = null; return }
        if (from >= 0) line[from] = line[target]
        line[target] = tile
        if (line.none { it == null }) check()
    }

    fun place(tile: Int) {
        if (paused || outcome != null || tile in line) return
        line.indexOfFirst { it == null }.takeIf { it >= 0 }?.let { put(tile, it) }
    }

    fun back(slot: Int) { if (!paused && outcome == null) line[slot] = null }

    LaunchedEffect(outcome) {
        val o = outcome ?: return@LaunchedEffect
        delay(600)
        val errors = if (o == Outcome.LOST) line.indices.map { spec.tiles[line[it]!!] to spec.answer[it] }.filter { it.first != it.second } else emptyList()
        onResult(RoundResult(o, if (o == Outcome.LOST) 1 else 0, 0, spec.targets, if (o == Outcome.LOST) spec.targets else emptyList(), errors = errors))
    }

    // Phase 19C-2 (D19-12): a win sends a soft wave across the tiles (70 ms apart) and draws a line under the sentence.
    val still = LocalFrozenMotion.current || reduceMotion()
    val waveMs = n * 70f + 300f
    val wave = remember { Animatable(0f) }
    LaunchedEffect(outcome) { if (outcome == Outcome.WON) { if (still) wave.snapTo(1f) else wave.animateTo(1f, tween(waveMs.toInt(), easing = LinearEasing)) } }
    val underline = c.correctDeco
    val spans = remember { mutableStateMapOf<Int, Rect>() } // each tile's box in the row, for a line only under the sentence

    val drag = rememberDragBoard()
    val canMove = !paused && outcome == null
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            spec.item.meaning, Modifier.fillMaxWidth().background(c.canvas, RoundedCornerShape(12.dp)).padding(12.dp),
            fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface,
        )
        FlowRow(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).border(2.dp, c.line, RoundedCornerShape(12.dp))
                .drawWithContent {
                    drawContent()
                    val f = ((wave.value * waveMs - 150f) / (waveMs - 150f)).coerceIn(0f, 1f)
                    if (f > 0f && spans.isNotEmpty()) {
                        val pad = 8.dp.toPx() // the row's padding: the tiles' boxes are measured inside it
                        val x0 = spans.values.minOf { it.left } + pad; val x1 = spans.values.maxOf { it.right } + pad
                        val y = minOf(spans.values.maxOf { it.bottom } + pad + 3.dp.toPx(), size.height - 3.dp.toPx())
                        drawLine(underline, Offset(x0, y), Offset(x0 + (x1 - x0) * f, y), 2.dp.toPx(), StrokeCap.Round)
                    }
                }
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            line.forEachIndexed { i, tile ->
                Box(Modifier.dropTarget(drag, i).onPlaced { spans[i] = it.boundsInParent() }.graphicsLayer {
                    val local = ((wave.value * waveMs - i * 70f) / 300f).coerceIn(0f, 1f)
                    translationY = -6.dp.toPx() * sin(PI * local).toFloat()
                }) {
                    if (tile == null) Slot(i, n, width = 64.dp, height = 48.dp, highlight = drag.over == i) else key(tile) {
                        val word = spec.tiles[tile]
                        val state = when (outcome) {
                            Outcome.WON -> TileState.Correct
                            Outcome.LOST -> if (word == spec.answer[i]) TileState.Correct else TileState.Wrong
                            else -> TileState.Normal
                        }
                        Tile(word, { back(i) }, Modifier.draggablePiece(drag, canMove) { put(tile, it) }, state = state, shake = if (state == TileState.Wrong) shake else 0, highlight = drag.over == i)
                    }
                }
            }
        }
        FlowRow(Modifier.fillMaxWidth().dropTarget(drag, DragBoard.TRAY), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            spec.tiles.forEachIndexed { t, word ->
                val used = t in line
                key(t) { Tile(word, { place(t) }, if (used) Modifier else Modifier.draggablePiece(drag, canMove) { put(t, it) }, state = if (used) TileState.Used else TileState.Normal) }
            }
        }
    }
}
