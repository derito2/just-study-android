package com.dero.juststudykorean.ui.games.minigames

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dero.juststudykorean.korean.games.Evaluators
import com.dero.juststudykorean.korean.games.Outcome
import com.dero.juststudykorean.korean.games.RoundResult
import com.dero.juststudykorean.korean.games.RoundSpec.SoundDetective
import com.dero.juststudykorean.ui.games.pieces.ReplayButton
import com.dero.juststudykorean.ui.games.pieces.Restartable
import com.dero.juststudykorean.ui.games.pieces.Slot
import com.dero.juststudykorean.ui.games.pieces.Speaker
import com.dero.juststudykorean.ui.games.pieces.Tile
import com.dero.juststudykorean.ui.games.pieces.TileState
import com.dero.juststudykorean.ui.games.pieces.VoiceBars
import com.dero.juststudykorean.ui.games.pieces.VolumeUpPill
import com.dero.juststudykorean.ui.games.stage.StageScope
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import kotlinx.coroutines.delay
import androidx.compose.runtime.key
import com.dero.juststudykorean.ui.games.pieces.DragBoard
import com.dero.juststudykorean.ui.games.pieces.draggablePiece
import com.dero.juststudykorean.ui.games.pieces.dropTarget
import com.dero.juststudykorean.ui.games.pieces.rememberDragBoard
import kotlinx.coroutines.launch

/**
 * Sound Detective (games-minigames.md 13): trains the ear, never grades speech. A: same word or different; B: which
 * came twice; C: the order heard. One replay of the whole sequence; it sounds by itself 400 ms after the pieces come.
 */
@Composable
fun SoundDetectiveGame(spec: SoundDetective, paused: Boolean, onResult: (RoundResult) -> Unit, stage: StageScope) {
    LaunchedEffect(spec) { stage.clear() }
    Restartable(paused) { speaker ->
        val texts = when (spec) {
            is SoundDetective.SameOrDifferent -> listOf(spec.first.korean, spec.second.korean)
            is SoundDetective.CameTwice -> spec.played.map { spec.words[it].korean }
            is SoundDetective.WhatOrder -> spec.order.map { it.korean }
        }
        val scope = rememberCoroutineScope()
        // D0201-12: the round's state is saved (it outlives the activity).
        var sounded by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
        var replays by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(1) }
        var outcome by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<Outcome?>(null) }
        var errors by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(emptyList<Pair<String, String>>()) } // GA-03
        LaunchedEffect(paused) {
            if (paused || sounded) return@LaunchedEffect
            delay(400); sounded = true
            speaker.play(texts, spec.rate, spec.pauseMs)
        }
        LaunchedEffect(outcome) {
            val o = outcome ?: return@LaunchedEffect
            delay(1600)
            onResult(RoundResult(o, if (o == Outcome.WON) 0 else 1, 0, spec.targets, if (o == Outcome.LOST) spec.targets else emptyList(), errors = if (o == Outcome.LOST) errors else emptyList()))
        }
        val canAnswer = !paused && outcome == null && sounded && !speaker.speaking
        fun answer(won: Boolean, wrong: List<Pair<String, String>>) { if (canAnswer) { errors = wrong; outcome = if (won) Outcome.WON else Outcome.LOST } }

        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("This trains your ear. It doesn't grade how you speak.", fontSize = 12.sp, color = JustStudyTheme.colors.muted, textAlign = TextAlign.Center)
            VolumeUpPill(speaker)
            when (spec) {
                is SoundDetective.SameOrDifferent -> SameOrDifferent(spec, speaker, outcome != null, canAnswer, ::answer)
                is SoundDetective.CameTwice -> CameTwice(spec, speaker, outcome, canAnswer, ::answer)
                is SoundDetective.WhatOrder -> WhatOrder(spec, speaker, outcome, canAnswer, ::answer)
            }
            ReplayButton(speaker.speaking, replays, 1, onClick = {
                if (replays > 0) { replays--; scope.launch { speaker.play(texts, spec.rate, spec.pauseMs) } }
            }, enabled = !paused && outcome == null && sounded, bigDots = true)
        }
    }
}

@Composable
internal fun SameOrDifferent(spec: SoundDetective.SameOrDifferent, speaker: Speaker, answered: Boolean, canAnswer: Boolean, answer: (Boolean, List<Pair<String, String>>) -> Unit) {
    val c = JustStudyTheme.colors
    // D0201-9: rounded cards (not circles) that grow with the text: up to 3 lines, the type down to 12 sp, never cut; both
    // as tall as the taller one.
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        listOf(spec.first, spec.second).forEachIndexed { i, w ->
            val on = speaker.current == i
            Box(
                Modifier.weight(1f).fillMaxHeight().heightIn(min = 96.dp).graphicsLayer { if (on) { scaleX = 1.06f; scaleY = 1.06f } }
                    .background(c.tint, RoundedCornerShape(16.dp)).border(2.dp, c.tintBorder, RoundedCornerShape(16.dp))
                    .semantics { contentDescription = if (answered) "${w.korean}, ${w.meaning}" else "Sound ${i + 1}" }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (answered) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val ko = JustStudyTheme.korean.koPrompt
                    BasicText(w.korean, style = ko.copy(color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center), maxLines = 2,
                        autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = ko.fontSize))
                    BasicText(w.meaning, style = TextStyle(fontSize = 13.sp, color = c.muted, textAlign = TextAlign.Center), maxLines = 3,
                        autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 13.sp))
                } else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${i + 1}", fontWeight = FontWeight.Bold, color = c.brandText)
                    VoiceBars(on)
                }
            }
        }
    }
    if (answered) Text(if (spec.same) "Same word." else "Different: only ${spec.explanation ?: "one sound"} changes.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    else Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Tile("Same\n같아요", { answer(Evaluators.sameOrDifferent(spec, true), emptyList()) }, Modifier.width(160.dp), minHeight = 64.dp, maxLines = 2, description = "Same")
        Tile("Different\n달라요", { answer(Evaluators.sameOrDifferent(spec, false), emptyList()) }, Modifier.width(160.dp), minHeight = 64.dp, maxLines = 2, description = "Different")
    }
}

/** Four (or more) dots of 56 dp, one per audio: the one sounding lights up, everything that moves inside its circle (GA-05); after answering, each shows its word. */
@Composable
private fun SoundDots(count: Int, speaker: Speaker, words: List<String>?) {
    val c = JustStudyTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        repeat(count) { i ->
            val on = speaker.current == i
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(56.dp).graphicsLayer { if (on) { scaleX = 1.06f; scaleY = 1.06f } }
                        .background(if (on) c.brand else c.canvas, CircleShape).border(2.dp, c.line, CircleShape)
                        .semantics { contentDescription = "Sound ${i + 1}" },
                    contentAlignment = Alignment.Center,
                ) { if (on) VoiceBars(true, Color.White, Modifier.size(56.dp * 0.6f)) else Text("${i + 1}", fontSize = 12.sp, color = c.muted) }
                words?.getOrNull(i)?.let { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CameTwice(spec: SoundDetective.CameTwice, speaker: Speaker, outcome: Outcome?, canAnswer: Boolean, answer: (Boolean, List<Pair<String, String>>) -> Unit) {
    var picked by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<Int?>(null) }
    SoundDots(spec.played.size, speaker, if (outcome != null) spec.played.map { spec.words[it].korean } else null)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        spec.words.forEachIndexed { i, w ->
            val state = when { outcome == null -> TileState.Normal; i == spec.twice -> TileState.Correct; i == picked -> TileState.Wrong; else -> TileState.Normal }
            Tile("${w.korean}\n${w.meaning}", { if (canAnswer) { picked = i; val won = Evaluators.cameTwice(spec, i); answer(won, if (won) emptyList() else listOf(w.korean to spec.words[spec.twice].korean)) } }, korean = true, state = state, minHeight = 64.dp, maxLines = 2, description = w.korean)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WhatOrder(spec: SoundDetective.WhatOrder, speaker: Speaker, outcome: Outcome?, canAnswer: Boolean, answer: (Boolean, List<Pair<String, String>>) -> Unit) {
    val n = spec.order.size
    val slots = com.dero.juststudykorean.ui.games.rememberSavedList<Int?> { List(n) { null } } // the tile in each numbered slot
    val drag = rememberDragBoard()
    // GA-04: onto a slot (the word there goes back to the tray), from slot to slot (they swap), onto the tray (back).
    fun put(tile: Int, target: Int) {
        if (!canAnswer) return
        val from = slots.indexOf(tile)
        if (target == DragBoard.TRAY) { if (from >= 0) slots[from] = null; return }
        if (from >= 0) slots[from] = slots[target]
        slots[target] = tile
        if (slots.none { it == null }) {
            val placed = slots.map { spec.tiles[it!!] }
            answer(Evaluators.order(spec, placed), placed.indices.filter { placed[it].key != spec.order[it].key }.map { placed[it].korean to spec.order[it].korean })
        }
    }
    SoundDots(n, speaker, if (outcome != null) spec.order.map { it.korean } else null)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(n) { s ->
            val t = slots[s]
            Box(Modifier.dropTarget(drag, s)) {
                if (t == null) Slot(s, n, width = 76.dp, highlight = drag.over == s)
                else key(t) {
                    val right = spec.tiles[t].key == spec.order[s].key
                    Tile(
                        spec.tiles[t].korean, { if (outcome == null) slots[s] = null }, Modifier.draggablePiece(drag, canAnswer) { put(t, it) }, korean = true, minWidth = 76.dp,
                        state = if (outcome == null) TileState.Normal else if (right) TileState.Correct else TileState.Wrong, maxLines = 1, highlight = drag.over == s,
                    )
                }
            }
        }
    }
    FlowRow(Modifier.dropTarget(drag, DragBoard.TRAY), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        spec.tiles.forEachIndexed { i, w ->
            val used = i in slots
            key(i) {
                Tile(
                    w.korean, { if (!used) slots.indexOfFirst { it == null }.takeIf { it >= 0 }?.let { put(i, it) } },
                    if (used) Modifier else Modifier.draggablePiece(drag, canAnswer) { put(i, it) }, korean = true, state = if (used) TileState.Used else TileState.Normal, maxLines = 1,
                )
            }
        }
    }
}
