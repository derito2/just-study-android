package com.dero.juststudykorean.ui.games.minigames

import com.dero.juststudykorean.ui.components.ButtonLook
import com.dero.juststudykorean.ui.components.StickerSize
import com.dero.juststudykorean.ui.components.StickerColor
import com.dero.juststudykorean.ui.components.StickerButton
import com.dero.juststudykorean.korean.games.exampleFor
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dero.juststudykorean.korean.games.Evaluators
import com.dero.juststudykorean.korean.games.Outcome
import com.dero.juststudykorean.korean.games.RoundResult
import com.dero.juststudykorean.korean.games.RoundSpec
import com.dero.juststudykorean.ui.games.pieces.HangulKeyboard
import com.dero.juststudykorean.ui.games.stage.StageScope
import com.dero.juststudykorean.ui.games.talkBackOn
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import kotlinx.coroutines.delay

/**
 * Hangul Typing (games-minigames.md 11, GA-13): the meaning in English, and you type the Korean with the games' own
 * keyboard and Check, at every level (3 also short sentences). The moon's clock (6 s + 3 s per block) on levels 2 and 3
 * when [timer] is on; when it runs out, what was typed is checked ("Time's up").
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HangulTypingGame(spec: RoundSpec.HangulTyping, paused: Boolean, timer: Boolean, onResult: (RoundResult) -> Unit, stage: StageScope) {
    val c = JustStudyTheme.colors
    // D0201-1: what was typed is saved state, so it outlives the activity; the IME is rebuilt from it.
    var text by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    val ime = remember { com.dero.juststudykorean.ui.games.imeWith(text) }
    var outcome by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<Outcome?>(null) }
    var timedOut by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val expected = spec.item.blocks.size
    val clocked = timer && spec.level >= 2 && !talkBackOn() // GA-13: no clock on level 1
    val left = remember { Animatable(1f) }

    fun check(byClock: Boolean = false) {
        if (outcome != null) return
        timedOut = byClock && !Evaluators.typing(spec, text)
        outcome = if (Evaluators.typing(spec, text)) Outcome.WON else Outcome.LOST
        stage.timer = null
    }

    LaunchedEffect(spec) { stage.clear() }
    LaunchedEffect(paused) {
        if (!clocked || paused || outcome != null) return@LaunchedEffect
        stage.timer = { left.value }
        val total = (6_000 + 3_000 * expected).toLong()
        left.animateTo(0f, tween(((left.value) * total).toInt(), easing = LinearEasing))
        check(byClock = true)
    }
    LaunchedEffect(outcome) {
        val o = outcome ?: return@LaunchedEffect
        delay(if (o == Outcome.WON) 400 else 900)
        // D0201-13: lost, what you typed goes with the answer (the ribbon shows it under the word, in red).
        val yours = text.trim().takeIf { o == Outcome.LOST && it.isNotEmpty() }
        onResult(RoundResult(o, if (o == Outcome.WON) 0 else 1, 0, spec.targets, if (o == Outcome.LOST) spec.targets else emptyList(), timedOut = timedOut, errors = listOfNotNull(yours?.let { it to spec.item.korean })))
    }

    fun key(action: () -> Unit) { if (paused || outcome != null) return; action(); text = ime.text }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        // GA-13: always the meaning (20 sp, 700); you type it in Korean.
        Text(spec.item.meaning, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
        // GA-16: Example in a phrase, from your notes or else a song (rules only); no example, no button. It never counts.
        val notes = com.dero.juststudykorean.ui.games.LocalGameBank.current.sentences
        val songs = com.dero.juststudykorean.ui.games.LocalSongLines.current
        val example = remember(spec, notes, songs) { exampleFor(spec.item, notes.map { it.korean }, songs, kotlin.random.Random.Default) }
        var showExample by remember { mutableStateOf(false) }
        if (example != null) {
            StickerButton("Example in a phrase", { showExample = !showExample }, Modifier.width(240.dp), color = StickerColor.Gray, size = StickerSize.Small, ko = "예문", koreanOnly = true, look = ButtonLook.Soft)
            if (showExample) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(example.masked, style = JustStudyTheme.korean.koBody, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
                Text(if (example.fromSong) "From a song" else "From your notes", fontSize = 11.sp, color = c.muted)
            }
        }
        // The writing line: a 44 dp gap per expected block, underlined; one block more than expected shows in wrong.
        val typed = text.filter { it != ' ' }
        FlowRow(
            Modifier.semantics { liveRegion = LiveRegionMode.Polite; contentDescription = "Typed: ${text.ifEmpty { "nothing" }}" },
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        ) {
            for (i in 0 until maxOf(expected, typed.length).coerceAtMost(expected + 1)) {
                val ch = typed.getOrNull(i)
                val line = when { outcome == Outcome.WON -> c.correctDeco; outcome == Outcome.LOST -> c.wrongBorder; i == typed.length -> c.brand; else -> c.field }
                Box(
                    Modifier.widthIn(min = 44.dp).height(48.dp).drawBehind { drawLine(line, Offset(0f, size.height - 1.5.dp.toPx()), Offset(size.width, size.height - 1.5.dp.toPx()), 3.dp.toPx()) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (ch != null) Text(ch.toString(), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = if (i >= expected) c.wrongInk else MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        if (outcome == Outcome.LOST) Text(spec.item.korean, style = JustStudyTheme.korean.koPrompt, color = c.correctInk)
        com.dero.juststudykorean.ui.games.DockedKeyboard { // GA-15
            HangulKeyboard(
                onJamo = { j -> key { ime.input(j) } }, onSpace = { key { ime.space() } }, onDelete = { key { ime.delete() } },
                onCheck = { if (!paused) check() }, checkEnabled = text.isNotBlank() && outcome == null, enabled = !paused && outcome == null,
                docked = true,
            )
        }
        Box(Modifier.width(1.dp))
    }
}
