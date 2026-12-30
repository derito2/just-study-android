package com.dero.juststudykorean.ui.games.minigames

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.dero.juststudykorean.korean.games.Outcome
import com.dero.juststudykorean.korean.games.RoundResult
import com.dero.juststudykorean.korean.games.RoundSpec
import com.dero.juststudykorean.ui.games.pieces.BlockTile
import com.dero.juststudykorean.ui.games.pieces.Slot
import com.dero.juststudykorean.ui.games.pieces.TileState
import com.dero.juststudykorean.ui.games.stage.StageScope
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import kotlinx.coroutines.delay
import androidx.compose.runtime.key
import com.dero.juststudykorean.ui.games.pieces.DragBoard
import com.dero.juststudykorean.ui.games.pieces.draggablePiece
import com.dero.juststudykorean.ui.games.pieces.dropTarget
import com.dero.juststudykorean.ui.games.pieces.rememberDragBoard

private const val TRIES = 3

/**
 * Word Scramble (games-minigames.md 5): tap a block to send it to the first free slot, tap a placed one to take it
 * back. Checked when the last slot fills: right blocks stay (locked), wrong ones go back; the third wrong try loses.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordScrambleGame(spec: RoundSpec.WordScramble, paused: Boolean, onResult: (RoundResult) -> Unit, stage: StageScope) {
    LaunchedEffect(spec) { stage.clear() }
    val c = JustStudyTheme.colors
    val n = spec.item.blocks.size
    // D0201-12: the round's state is saved (it outlives the activity).
    val slots = com.dero.juststudykorean.ui.games.rememberSavedList<Int?> { List(n) { null } } // tile index in each slot
    val locked = com.dero.juststudykorean.ui.games.rememberSavedList<Int>() // slot indexes right after a check
    var wrongTries by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(0) }
    var shake by remember { mutableIntStateOf(0) }
    var outcome by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<Outcome?>(null) }
    var last by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(emptyList<String>()) } // the last try, as placed
    // D0201-6: the tries are the scene's buildings (no dots).
    LaunchedEffect(wrongTries) { stage.lanterns = TRIES to (TRIES - wrongTries) }

    fun check() {
        val placed = slots.map { spec.tiles[it!!] }
        if (placed == spec.item.blocks) { outcome = Outcome.WON; return }
        wrongTries++
        shake++
        if (wrongTries >= TRIES) { last = placed; outcome = Outcome.LOST; return }
        for (i in 0 until n) if (placed[i] == spec.item.blocks[i]) locked += i else slots[i] = null
    }

    // GA-04 (GA-08): onto a slot (the block there goes back), between slots (they swap), onto the tray (back); a slot
    // a try already got right stays as it is.
    fun put(tile: Int, target: Int) {
        if (paused || outcome != null || target in locked) return
        val from = slots.indexOf(tile)
        if (from in locked) return
        if (target == DragBoard.TRAY) { if (from >= 0) slots[from] = null; return }
        if (from >= 0) slots[from] = slots[target]
        slots[target] = tile
        if (slots.none { it == null }) check()
    }

    fun tapTray(tile: Int) {
        if (paused || outcome != null || tile in slots) return
        slots.indexOfFirst { it == null }.takeIf { it >= 0 }?.let { put(tile, it) }
    }

    fun tapSlot(slot: Int) {
        if (paused || outcome != null || slot in locked) return
        slots[slot] = null
    }

    LaunchedEffect(outcome) {
        val o = outcome ?: return@LaunchedEffect
        delay(if (o == Outcome.WON) 400 else 600)
        val errors = last.indices.map { last[it] to spec.item.blocks[it] }.filter { it.first != it.second }
        onResult(RoundResult(o, wrongTries, 0, spec.targets, if (o == Outcome.LOST) spec.targets else emptyList(), errors = errors))
    }

    val drag = rememberDragBoard()
    val canMove = !paused && outcome == null
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        // D0201-8: the English meaning above the slots the whole round (the word is built under it), not only when won.
        Text(spec.item.meaning, style = MaterialTheme.typography.bodyMedium, color = c.muted, textAlign = TextAlign.Center); Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (i in 0 until n) {
                val tile = slots[i]
                val shown = if (outcome == Outcome.LOST) spec.item.blocks[i] else tile?.let { spec.tiles[it] }
                val over = drag.over == i && i !in locked
                Box(Modifier.dropTarget(drag, i)) { if (shown == null) Slot(i, n, highlight = over) else key(tile) { BlockTile(
                    shown, { tapSlot(i) }, if (tile != null && i !in locked) Modifier.draggablePiece(drag, canMove) { put(tile, it) } else Modifier, shake = if (i !in locked) shake else 0, highlight = over,
                    // Lost: the answer shows; a block your last try put wrong keeps the wrong border (GA-03).
                    state = when { outcome == Outcome.WON || i in locked -> TileState.Correct; outcome == Outcome.LOST -> if (last.getOrNull(i) == spec.item.blocks[i]) TileState.Correct else TileState.Wrong; else -> TileState.Normal },
                ) } }
            }
        }
        // D0201-8: won, the word's first example of your notes under it (Korean only, ko-body, up to 2 lines); none, nothing.
        val example = spec.item.examples.firstOrNull()?.first
        if (outcome == Outcome.WON && example != null) {
            Spacer(Modifier.height(12.dp))
            Text(example, style = JustStudyTheme.korean.koBody, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(32.dp))
        FlowRow(Modifier.dropTarget(drag, DragBoard.TRAY), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            spec.tiles.forEachIndexed { t, block ->
                val used = t in slots || (outcome == Outcome.WON && block == spec.extra)
                key(t) { BlockTile(block, { tapTray(t) }, if (used) Modifier else Modifier.draggablePiece(drag, canMove) { put(t, it) }, state = if (used) TileState.Used else TileState.Normal) }
            }
        }
    }
}
