package com.dero.juststudykorean.ui.games.minigames

import com.dero.juststudykorean.ui.games.pieces.hyphenated
import androidx.compose.ui.unit.TextUnit
import androidx.compose.material3.LocalTextStyle
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.border
import com.dero.juststudykorean.ui.games.pieces.DragBoard
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dero.juststudykorean.korean.games.Outcome
import com.dero.juststudykorean.korean.games.RoundResult
import com.dero.juststudykorean.korean.games.RoundSpec
import com.dero.juststudykorean.ui.games.pieces.Tile
import com.dero.juststudykorean.ui.games.pieces.draggablePiece
import com.dero.juststudykorean.ui.games.pieces.dropTarget
import androidx.compose.runtime.key
import com.dero.juststudykorean.ui.games.pieces.TileState
import com.dero.juststudykorean.ui.games.stage.StageScope
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import kotlinx.coroutines.delay

/** The bins' Korean names (games-minigames.md 8). */
private val BIN_KO = mapOf(
    "colors" to "색깔", "family" to "가족", "animals" to "동물", "body" to "몸", "food" to "음식", "drinks" to "음료", "weather" to "날씨",
    "clothes" to "옷", "numbers" to "숫자", "days" to "날", "emotions" to "감정", "transportation" to "교통", "jobs" to "직업", "house" to "집",
    "school" to "학교", "Verbs" to "동사", "Adjectives" to "형용사", "Nouns" to "명사",
)

/**
 * Word Sort (games-minigames.md 8, GA-17): drag each word to a bin, or tap the word and then the bin. Nothing is said on a
 * drop: the word stays where you put it and, until the last one is placed, can go to another bin or back to the tray.
 * The last one checks them all: right ones get correct-deco, wrong ones wrong-border with their right bin under them.
 * No mistake wins; one or more loses, and the ribbon lists them (GA-03).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordSortGame(spec: RoundSpec.WordSort, paused: Boolean, onResult: (RoundResult) -> Unit, stage: StageScope) {
    LaunchedEffect(spec) { stage.clear() }
    val c = JustStudyTheme.colors
    // D0201-12: the round's state is saved (it outlives the activity).
    val placed = com.dero.juststudykorean.ui.games.rememberSavedMap<Int, Int>() // tile → bin
    var selected by remember { mutableStateOf<Int?>(null) }
    val drag = com.dero.juststudykorean.ui.games.pieces.rememberDragBoard()
    val done = placed.size == spec.tiles.size
    val canMove = !paused && !done

    // A word onto a bin (from the tray or another bin), or back to the tray.
    fun put(tile: Int, target: Int) {
        if (!canMove) return
        selected = null
        if (target == DragBoard.TRAY) placed.remove(tile) else placed[tile] = target
    }
    LaunchedEffect(done) {
        if (!done) return@LaunchedEffect
        delay(700)
        val wrong = spec.tiles.indices.filter { placed[it] != spec.tiles[it].second }
        val errors = wrong.map { t -> spec.tiles[t].first.korean.let { k -> "$k · ${spec.bins[placed.getValue(t)]}" to "$k · ${spec.bins[spec.tiles[t].second]}" } }
        onResult(RoundResult(if (wrong.isEmpty()) Outcome.WON else Outcome.LOST, wrong.size, 0, spec.targets, wrong.map { spec.tiles[it].first.key }, errors = errors))
    }

    // G-2: the bins take the height that is free (at least 140 dp) and the tray of 56 dp tiles stays at the bottom.
    val area = com.dero.juststudykorean.ui.games.LocalGameArea.current
    val trayRows = (spec.tiles.size + 2) / 3
    val binsHeight = maxOf(140.dp, area - 20.dp - (56 * trayRows + 10 * (trayRows - 1)).dp)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            spec.bins.forEachIndexed { b, label ->
                val inside = placed.filterValues { it == b }.keys.sorted()
                val total = spec.tiles.count { it.second == b }
                val border = when { done -> c.line; selected != null || drag.over == b -> c.brand; else -> c.line }
                Column(
                    Modifier.weight(1f).heightIn(min = binsHeight).fillMaxHeight()
                        .background(c.canvas, RoundedCornerShape(16.dp))
                        .drawBehind {
                            val dash = if (done || selected != null || drag.over == b) null else PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
                            drawRoundRect(border, cornerRadius = CornerRadius(16.dp.toPx()), style = Stroke(2.dp.toPx(), pathEffect = dash))
                        }
                        .dropTarget(drag, b)
                        .selectable(false, enabled = selected != null && canMove, role = Role.Button) { selected?.let { put(it, b) } }
                        .semantics { contentDescription = "$label, ${inside.size} of $total" }
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // GA-18: the bin's name and its Korean, centred at the top (the Korean below, GA-02).
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        BasicText(label.uppercase(), style = MaterialTheme.typography.labelMedium.copy(color = c.muted), maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 7.sp, maxFontSize = MaterialTheme.typography.labelMedium.fontSize))
                        Text(BIN_KO[label] ?: "", fontSize = 11.sp, color = c.muted, maxLines = 1)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        inside.forEach { t ->
                            val item = spec.tiles[t].first
                            val right = spec.tiles[t].second == b
                            key(t) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        if (done) "${item.korean} · ${item.meaning}" else item.korean, fontSize = 12.sp, lineHeight = if (done) 16.sp else TextUnit.Unspecified, style = LocalTextStyle.current.hyphenated(),
                                        modifier = Modifier.draggablePiece(drag, canMove) { put(t, it) }
                                            .background(c.tint, RoundedCornerShape(8.dp))
                                            .then(if (done) Modifier.border(2.dp, if (right) c.correctDeco else c.wrongBorder, RoundedCornerShape(8.dp)) else if (selected == t) Modifier.border(2.dp, c.brand, RoundedCornerShape(8.dp)) else Modifier)
                                            .selectable(selected == t, enabled = canMove, role = Role.Button) { selected = if (selected == t) null else t }
                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    // Its right bin, under a wrong word.
                                    if (done && !right) Text(spec.bins[spec.tiles[t].second], fontSize = 11.sp, color = c.wrongInk)
                                }
                            }
                        }
                    }
                }
            }
        }
        FlowRow(Modifier.fillMaxWidth().dropTarget(drag, DragBoard.TRAY), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            spec.tiles.forEachIndexed { t, (item, _) ->
                if (t in placed) return@forEachIndexed
                // GA-04: dragged onto a bin it stays there; anywhere else it flies back.
                key(t) {
                    Column(Modifier.draggablePiece(drag, canMove) { target -> put(t, target) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Tile(item.korean, { if (!paused) selected = if (selected == t) null else t }, state = if (t == selected) TileState.Selected else TileState.Normal, textStyle = JustStudyTheme.korean.koTitle, maxLines = 1, description = item.korean)
                    }
                }
            }
        }
    }
}
