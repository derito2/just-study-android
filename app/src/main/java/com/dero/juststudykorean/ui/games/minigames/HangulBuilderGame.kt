package com.dero.juststudykorean.ui.games.minigames

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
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
import com.dero.juststudykorean.korean.games.Evaluators
import com.dero.juststudykorean.korean.games.Outcome
import com.dero.juststudykorean.korean.games.RoundResult
import com.dero.juststudykorean.korean.games.RoundSpec
import com.dero.juststudykorean.korean.hangul.VOWELS
import com.dero.juststudykorean.korean.hangul.decompose
import com.dero.juststudykorean.ui.games.pieces.BlockTile
import com.dero.juststudykorean.ui.games.pieces.Slot
import com.dero.juststudykorean.ui.games.pieces.SyllableFrame
import com.dero.juststudykorean.ui.games.pieces.TileState
import com.dero.juststudykorean.ui.games.stage.StageScope
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import kotlinx.coroutines.delay
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import com.dero.juststudykorean.ui.theme.Motion
import com.dero.juststudykorean.ui.theme.reduceMotion

private const val TRIES = 3

/**
 * Hangul Builder (games-minigames.md 7): build the missing block of a word in its SyllableFrame. A jamo goes to the
 * first free cell of its kind (consonant: initial, then final; vowel: vowel); a full cell gives it back. Checked when
 * every cell is full: wrong pieces go back; the third wrong try loses and the block builds itself.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HangulBuilderGame(spec: RoundSpec.HangulBuilder, paused: Boolean, onResult: (RoundResult) -> Unit, stage: StageScope) {
    LaunchedEffect(spec) { stage.clear() }
    val still = LocalFrozenMotion.current || reduceMotion()
    val block = decompose(spec.item.blocks[spec.missing].single())!!
    val vowelCells = spec.pieces.size - 1 - block.tail.length // 2 when a compound vowel is two pieces (level 3)
    // D0201-12: the round's state is saved (it outlives the activity).
    val cells = com.dero.juststudykorean.ui.games.rememberSavedList<Int?> { List(spec.pieces.size) { null } } // tray index per cell
    var wrongTries by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(0) }
    var shake by remember { mutableIntStateOf(0) }
    var outcome by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<Outcome?>(null) }
    var errors by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(emptyList<Pair<String, String>>()) } // GA-03: the last try's wrong pieces
    // D0201-6: the tries are the scene's lanterns (they go out on a wrong try; the last one trembles).
    LaunchedEffect(wrongTries) { stage.lanterns = TRIES to (TRIES - wrongTries) }

    fun isVowelCell(i: Int) = i in 1..vowelCells

    fun check() {
        val placed = cells.map { spec.tray[it!!] }
        if (Evaluators.builder(spec, placed)) { outcome = Outcome.WON; return }
        wrongTries++; shake++
        if (wrongTries >= TRIES) { errors = placed.indices.filter { placed[it] != spec.pieces[it] }.map { placed[it].toString() to spec.pieces[it].toString() }; outcome = Outcome.LOST; return }
        for (i in cells.indices) if (placed[i] != spec.pieces[i]) cells[i] = null
    }

    fun tapTray(t: Int) {
        if (paused || outcome != null || t in cells) return
        val vowel = spec.tray[t] in VOWELS
        val free = cells.indices.firstOrNull { cells[it] == null && isVowelCell(it) == vowel } ?: return
        cells[free] = t
        if (cells.none { it == null }) check()
    }

    LaunchedEffect(outcome) {
        val o = outcome ?: return@LaunchedEffect
        delay(600)
        onResult(RoundResult(o, wrongTries, 0, spec.targets, if (o == Outcome.LOST) spec.targets else emptyList(), errors = errors))
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            spec.item.blocks.forEachIndexed { i, b ->
                when {
                    i != spec.missing -> BlockTile(b, null, state = if (outcome == Outcome.WON) TileState.Correct else TileState.Normal)
                    outcome != null -> BlockTile(b, null, state = if (outcome == Outcome.WON) TileState.Correct else TileState.Wrong)
                    else -> Box(contentAlignment = Alignment.Center) { Slot(i, spec.item.blocks.size, highlight = true); Text("?", style = JustStudyTheme.korean.koPrompt) }
                }
            }
        }
        val shown = if (outcome == Outcome.LOST) spec.pieces else cells.map { it?.let(spec.tray::get) }
        // Phase 19C-2 (D19-12): the block is composed: a stroke of ink is drawn under the syllable, left to right (motion off: drawn).
        val ink = remember { Animatable(0f) }
        LaunchedEffect(outcome) { if (outcome == Outcome.WON) { if (still) ink.snapTo(1f) else ink.animateTo(1f, tween(420, easing = Motion.EaseInOut)) } }
        val inkColor = JustStudyTheme.colors.correctDeco
        Box(Modifier.drawWithContent {
            drawContent()
            if (ink.value > 0f) {
                val y = size.height + 8.dp.toPx()
                val x0 = size.width * 0.18f
                drawLine(inkColor, Offset(x0, y), Offset(x0 + size.width * 0.64f * ink.value, y), 3.dp.toPx(), StrokeCap.Round)
            }
        }) {
            SyllableFrame(block.vowel, vowelCells, block.tail.length, shown, 96.dp, onCell = { i -> if (!paused && outcome == null) cells[i] = null }, cell = 40.dp)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            spec.tray.forEachIndexed { t, jamo ->
                BlockTile(jamo.toString(), { tapTray(t) }, state = if (t in cells) TileState.Used else TileState.Normal, shake = if (t !in cells) 0 else shake)
            }
        }
    }
}
