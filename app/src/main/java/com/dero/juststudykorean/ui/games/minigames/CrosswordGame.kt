package com.dero.juststudykorean.ui.games.minigames

import com.dero.juststudykorean.korean.hangul.jamoOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Row
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dero.juststudykorean.korean.games.CrossEntry
import com.dero.juststudykorean.korean.games.Evaluators
import com.dero.juststudykorean.korean.games.Outcome
import com.dero.juststudykorean.korean.games.RoundResult
import com.dero.juststudykorean.korean.games.RoundSpec
import com.dero.juststudykorean.ui.games.LocalSpeakWord
import com.dero.juststudykorean.ui.games.pieces.HangulKeyboard
import com.dero.juststudykorean.ui.games.pieces.LocalKoreanVoice
import com.dero.juststudykorean.ui.games.stage.StageScope
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val CELL = 44.dp * 1.15f // GA-32: the grid 15 % bigger
private const val QUIET_MS = 1_000L

/**
 * Crossword (design/beta.md 7, F7, GA-32): a grid of syllables drawn in ONE Canvas (never a Box per cell), up to 7 × 7;
 * D0201-10b: no clue list; one clue bar over the Hangul keys (number and direction, the clue, ‹ › for the other words). A syllable goes into the selected cell as
 * it is typed; starting the next one moves to the next cell of the word (⌫ on an empty cell goes back one). A right
 * full word turns green and sounds (D10-3). No Check or Done: when every cell has a letter and a second passes with
 * no key, the grid is checked: all right wins; one wrong word loses and the ribbon lists it with its answer.
 * [initial]: test state.
 */
@Composable
fun CrosswordGame(spec: RoundSpec.Crossword, paused: Boolean, onResult: (RoundResult) -> Unit, stage: StageScope, initial: Map<Int, String> = emptyMap()) {
    val c = JustStudyTheme.colors
    val solution = remember(spec) { spec.solution() }
    // D0201-1: the letters are saved state (cell, letter, cell, letter…), so they outlive the activity; `done` is rebuilt from them.
    val filled = androidx.compose.runtime.saveable.rememberSaveable(
        saver = androidx.compose.runtime.saveable.listSaver<androidx.compose.runtime.snapshots.SnapshotStateMap<Int, String>, Any>(
            { m -> m.flatMap { listOf(it.key, it.value) } },
            { l -> mutableStateMapOf<Int, String>().apply { l.chunked(2).forEach { (k, v) -> put(k as Int, v as String) } } },
        ),
    ) { mutableStateMapOf<Int, String>().apply { spec.givens.forEach { put(it, solution.getValue(it)) }; putAll(initial) } }
    // Level 1 shows a syllable of each word: a short word may have all its cells shown; it counts as solved from the start.
    val done = remember { mutableStateMapOf<CrossEntry, Boolean>().apply { spec.entries.filter { e -> Evaluators.crossWord(e, spec, filled) }.forEach { put(it, true) } } }
    var entryAt by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(spec.entries.indexOfFirst { it !in done }.coerceAtLeast(0)) }
    var entry by remember { mutableStateOf(spec.entries[entryAt]) }
    fun locked(i: Int) = i in spec.givens || done.keys.any { i in it.cells(spec.cols) }
    var cell by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(entry.cells(spec.cols).let { all -> all.firstOrNull { it !in filled && !locked(it) } ?: all.first() }) }
    var text by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    val ime = remember { com.dero.juststudykorean.ui.games.imeWith(text) }
    var outcome by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<Outcome?>(null) }
    var errors by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(emptyList<Pair<String, String>>()) }
    var said by remember { mutableStateOf("") }
    var typedAt by remember { mutableIntStateOf(0) }
    val voice = LocalKoreanVoice.current
    val speak = LocalSpeakWord.current.on
    val scope = rememberCoroutineScope()
    LaunchedEffect(spec) { stage.clear() }

    fun clearIme() { while (ime.text.isNotEmpty()) ime.delete(); text = "" }
    fun nextCell(from: Int): Int? = entry.cells(spec.cols).dropWhile { it != from }.drop(1).firstOrNull { !locked(it) }
    fun previousCell(from: Int): Int? = entry.cells(spec.cols).takeWhile { it != from }.lastOrNull { !locked(it) }
    /** A full word that is right turns green (and sounds); a wrong one says nothing until the grid is checked. */
    fun markDone() {
        for (e in spec.entries) if (e !in done && Evaluators.crossWord(e, spec, filled)) {
            done[e] = true
            said = "${e.number}: right"
            if (speak) voice?.let { v -> scope.launch { runCatching { v.speak(e.item.korean) } } }
        }
    }
    /** The syllable being written goes into its cell. */
    fun commit() {
        val syllable = text.lastOrNull { it in '가'..'힣' }?.toString()
        if (syllable != null && !locked(cell)) filled[cell] = syllable
        clearIme()
        markDone()
    }
    // D0201-10b: which way the clue bar's text slides when the word changes (‹ -1, › +1, a tap 0).
    var slide by remember { mutableIntStateOf(0) }
    val ordered = remember(spec) { spec.entries.sortedWith(compareBy({ it.number }, { !it.across })) }
    fun select(e: CrossEntry, at: Int? = null) {
        if (paused || outcome != null) return
        commit()
        entry = e
        entryAt = spec.entries.indexOf(e)
        cell = at?.takeIf { !locked(it) } ?: e.cells(spec.cols).firstOrNull { it !in filled && !locked(it) } ?: e.cells(spec.cols).firstOrNull { !locked(it) } ?: cell
    }
    /** The next word (by number) with an empty cell becomes the chosen one; returns its first empty cell, or null. */
    fun advance(): Int? {
        val from = ordered.indexOf(entry)
        val e = (1..ordered.size).map { ordered[(from + it) % ordered.size] }.firstOrNull { o -> o !in done && o.cells(spec.cols).any { it !in filled && !locked(it) } } ?: return null
        slide = 1; entry = e; entryAt = spec.entries.indexOf(e)
        return e.cells(spec.cols).first { it !in filled && !locked(it) }
    }
    /** ‹ › on the clue bar: the previous or next word by number (words already right are skipped). */
    fun step(by: Int) {
        if (paused || outcome != null) return
        val from = ordered.indexOf(entry)
        (1 until ordered.size).map { ordered[Math.floorMod(from + by * it, ordered.size)] }.firstOrNull { it !in done }?.let { slide = by; select(it) }
    }
    fun key(action: () -> Unit) {
        if (paused || outcome != null || locked(cell)) return
        action()
        val t = ime.text
        // A new syllable began: the finished one stays in this cell and the cursor moves on with the rest.
        if (t.length >= 2 && t[0] in '가'..'힣') {
            filled[cell] = t[0].toString()
            clearIme()
            val rest = t.substring(1)
            markDone()
            // D0201-10b: the word's last cell is full: the bar moves on by itself to the next word with an empty cell.
            val next = nextCell(cell) ?: if (entry.cells(spec.cols).all { it in filled }) advance() else null
            if (next != null) {
                cell = next
                for (ch in rest) if (ch in '가'..'힣') jamoOf(ch).forEach(ime::input) else ime.input(ch)
            }
        }
        text = ime.text
        typedAt++
    }
    fun delete() {
        if (paused || outcome != null) return
        if (ime.text.isEmpty()) {
            // An empty cell: back one, and its letter goes.
            if (cell in filled && !locked(cell)) filled.remove(cell)
            else previousCell(cell)?.let { cell = it; filled.remove(it) }
        } else ime.delete()
        text = ime.text
        typedAt++
    }
    // Every cell has a letter and a second passes with no key: the grid is checked.
    LaunchedEffect(typedAt) {
        if (outcome != null) return@LaunchedEffect
        delay(QUIET_MS)
        val writing = text.lastOrNull { it in '가'..'힣' } != null
        if (solution.keys.all { it in filled || (it == cell && writing) }) {
            commit()
            val wrong = spec.entries.filter { !Evaluators.crossWord(it, spec, filled) }
            errors = wrong.map { e -> e.cells(spec.cols).joinToString("") { filled[it] ?: "" } to e.item.korean }
            outcome = if (wrong.isEmpty()) Outcome.WON else Outcome.LOST
        }
    }
    LaunchedEffect(outcome) {
        val o = outcome ?: return@LaunchedEffect
        delay(if (o == Outcome.WON) 700 else 900)
        val failed = spec.entries.filter { !Evaluators.crossWord(it, spec, filled) }.map { it.item.key }
        onResult(RoundResult(o, failed.size, 0, spec.targets, failed, errors = errors))
    }

    val measurer = rememberTextMeasurer()
    val ink = MaterialTheme.colorScheme.onSurface
    val shown = if (outcome == Outcome.LOST) solution else filled
    val editing = outcome == null && !paused
    val area = com.dero.juststudykorean.ui.games.LocalGameArea.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(
            Modifier.size(CELL * spec.cols, CELL * spec.rows)
                .semantics { liveRegion = LiveRegionMode.Polite; contentDescription = "Crossword, ${com.dero.juststudykorean.ui.components.plural(spec.entries.size, "word")}. $said" }
                .pointerInput(spec) {
                    detectTapGestures { p ->
                        val i = (p.y / CELL.toPx()).toInt() * spec.cols + (p.x / CELL.toPx()).toInt()
                        if (i !in solution || paused || outcome != null) return@detectTapGestures
                        // D0201-10b: a crossing cell gives the across word first and, tapped again, the down one; a word's
                        // first cell jumps to that word.
                        val mine = spec.entries.filter { i in it.cells(spec.cols) && it !in done }.sortedBy { !it.across }.ifEmpty { return@detectTapGestures }
                        val starting = mine.filter { it.cells(spec.cols).first() == i }
                        slide = 0
                        select(when { i == cell && mine.size > 1 -> mine.first { it != entry }; starting.isNotEmpty() -> starting.firstOrNull { it == entry } ?: starting.first(); else -> mine.firstOrNull { it == entry } ?: mine.first() }, i)
                    }
                },
        ) {
            val s = CELL.toPx()
            val gap = 2.dp.toPx()
            for ((i, _) in solution) {
                val at = Offset((i % spec.cols) * s + gap, (i / spec.cols) * s + gap)
                val size = Size(s - 2 * gap, s - 2 * gap)
                val right = done.keys.any { i in it.cells(spec.cols) }
                val fill = when { right -> c.correctFill; editing && i == cell -> c.tint; editing && i in entry.cells(spec.cols) -> c.canvas; else -> c.surface }
                drawRoundRect(fill, at, size, CornerRadius(6.dp.toPx()))
                drawRoundRect(if (editing && i == cell) c.brand else if (right) c.correctDeco else c.line, at, size, CornerRadius(6.dp.toPx()), style = Stroke(2.dp.toPx()))
                spec.entries.firstOrNull { it.cells(spec.cols).first() == i }?.let { e ->
                    drawText(measurer, "${e.number}", at + Offset(3.dp.toPx(), 1.dp.toPx()), TextStyle(fontSize = 9.sp, color = c.muted, fontWeight = FontWeight.Bold))
                }
                val syllable = if (editing && i == cell && text.isNotEmpty()) text.last().toString() else shown[i]
                if (syllable != null) {
                    val t = measurer.measure(syllable, TextStyle(fontSize = 23.sp, fontWeight = FontWeight.Bold, color = if (right) c.fillInk else if (outcome == Outcome.LOST && filled[i] != solution[i]) c.wrongInk else ink))
                    drawText(t, topLeft = at + Offset((size.width - t.size.width) / 2, (size.height - t.size.height) / 2))
                }
            }
        }
        com.dero.juststudykorean.ui.games.DockedKeyboard { // GA-15
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ClueBar(entry, slide, enabled = outcome == null && !paused, onPrevious = { step(-1) }, onNext = { step(1) })
            HangulKeyboard(
                onJamo = { j -> key { ime.input(j) } }, onSpace = {}, onDelete = { delete() },
                onCheck = {}, checkEnabled = false, enabled = !paused && outcome == null, bottomRow = false,
                docked = true,
            )
          }
        }
    }
}

/**
 * D0201-10b: the clue bar over the keys, one row high (two when the clue is long, its type down to 12 sp, never cut):
 * tint with a tint-border, radius 12. ‹ and › (48 dp) go to the previous or next word; the number and direction (3 ↓)
 * on the left of the clue. A new word cross-fades in 150 ms, sliding 8 dp from the arrow's side (motion off: at once).
 */
@Composable
private fun ClueBar(entry: CrossEntry, slide: Int, enabled: Boolean, onPrevious: () -> Unit, onNext: () -> Unit) {
    val c = JustStudyTheme.colors
    val still = com.dero.juststudykorean.ui.theme.LocalFrozenMotion.current || com.dero.juststudykorean.ui.theme.reduceMotion()
    val shape = RoundedCornerShape(12.dp)
    val dir = if (entry.across) "across" else "down"
    val shift = with(androidx.compose.ui.platform.LocalDensity.current) { 8.dp.roundToPx() }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).background(c.tint, shape).border(1.dp, c.tintBorder, shape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Arrow(false, "Previous clue", enabled, onPrevious)
        androidx.compose.animation.AnimatedContent(
            entry, Modifier.weight(1f).semantics(mergeDescendants = true) { contentDescription = "Clue ${entry.number} $dir: ${entry.item.meaning}"; liveRegion = LiveRegionMode.Polite },
            transitionSpec = {
                if (still) androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                else (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(150)) +
                    androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(150)) { shift * slide }) togetherWith
                    androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(150))
            },
            label = "clue",
        ) { e ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${e.number} ${if (e.across) "→" else "↓"}", style = JustStudyTheme.korean.bodyBold, color = c.brandText)
                androidx.compose.foundation.layout.Spacer(Modifier.size(10.dp))
                androidx.compose.foundation.text.BasicText(
                    e.item.meaning, Modifier.padding(vertical = 6.dp), style = TextStyle(fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface), maxLines = 2,
                    autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 14.sp),
                )
            }
        }
        Arrow(true, "Next clue", enabled, onNext)
    }
}

@Composable
private fun Arrow(next: Boolean, label: String, enabled: Boolean, onClick: () -> Unit) {
    androidx.compose.foundation.layout.Box(
        Modifier.size(48.dp).clickable(enabled = enabled, role = Role.Button, onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { // › is ‹ mirrored (the icon set has no right chevron)
        com.dero.juststudykorean.ui.components.LucideIcon(com.dero.juststudykorean.ui.components.Lucide.ChevronLeft, contentDescription = null, size = 20.dp, tint = JustStudyTheme.colors.brandText,
            modifier = Modifier.graphicsLayer { if (next) scaleX = -1f })
    }
}
