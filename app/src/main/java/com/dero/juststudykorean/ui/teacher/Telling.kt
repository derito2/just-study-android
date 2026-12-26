package com.dero.juststudykorean.ui.teacher

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import com.dero.juststudykorean.korean.teacher.TeacherAnswer
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.BreakIterator
import kotlin.math.roundToInt

/** What the last question shows: the three dots, its answer being written, or all of it. */
internal enum class Stage { Thinking, Writing, Done }

/** D0220-2: Beom needs this long to peek out and show his face; most answers from your notes are ready before. */
internal const val THINK_MIN_MS = 1_200L

/** The answer starts this long after its bubble starts to grow (beom-habla-v1). */
private const val WRITE_AFTER_MS = 180L

/** The bubble makes room for a line this long before its first letter (beom-habla-v1). */
private const val GROW_AHEAD_MS = 100L

/** 22 letters a second, never under 1.2 s; a long answer goes faster, to fit in 9 s. */
internal fun writingMs(letters: Int): Int = (letters / 22f * 1000).roundToInt().coerceIn(1_200, 9_000)

/** Where each whole letter ends: a Korean syllable or an emoji is never cut in two. */
internal fun letterEnds(text: String): IntArray {
    val letters = BreakIterator.getCharacterInstance().apply { setText(text) }
    return generateSequence { letters.next().takeIf { it != BreakIterator.DONE } }.toList().toIntArray()
}

internal val NOT_COVERED = "Your notes don't cover this" to "Your teacher read the closest passages and the answer isn't there. Add it to your notes."
internal val NOTHING_CLOSE = "Nothing close enough in your notes" to "Nothing in your documents is close enough. Try other words, or go write better notes."

/** The title and the line of an answer your notes don't have; null for a real one. */
internal fun refusal(answer: TeacherAnswer): Pair<String, String>? = when (answer.status) {
    "not_found" -> NOT_COVERED
    "no_context" -> NOTHING_CLOSE
    else -> null
}

/** All the text an answer writes. */
private fun Exchange.told(): String = coach?.text ?: notes?.let { n -> refusal(n)?.let { it.first + it.second } ?: n.answer }.orEmpty()

/**
 * How far the last question is on screen. It lives as long as the screen: back on it, or with the phone turned, the answer shows whole.
 * [fresh]: asked while this screen was open; the others are [Stage.Done] from the start.
 */
@Stable
internal class Telling(val id: Long?, val fresh: Boolean) {
    var stage by mutableStateOf(if (fresh) Stage.Thinking else Stage.Done)
    private val written = Animatable(0f)
    private var ends = IntArray(0)

    /** Characters on screen now, or in [ahead] ms, of all the answer's text. */
    fun shown(ahead: Long = 0): Int = when {
        stage == Stage.Done -> Int.MAX_VALUE
        ends.isEmpty() -> 0
        else -> (ends.size * (written.value + ahead / writingMs(ends.size).toFloat()).coerceAtMost(1f)).toInt().let { if (it == 0) 0 else ends[it - 1] }
    }

    fun finish() { stage = Stage.Done }

    suspend fun write(text: String) = coroutineScope {
        ends = letterEnds(text)
        stage = Stage.Writing
        val pen = launch { delay(WRITE_AFTER_MS); written.animateTo(1f, tween(writingMs(ends.size), easing = LinearEasing)); stage = Stage.Done }
        snapshotFlow { stage }.first { it == Stage.Done } // written, or finished by a tap
        pen.cancel()
    }
}

/** The [Telling] of the last question. [still] (Remove animations): the answer is whole as soon as it is there. */
@Composable
internal fun rememberTelling(last: Exchange?, still: Boolean): Telling {
    val seen = remember { longArrayOf(last?.let { if (it.pending) it.id - 1 else it.id } ?: -1L) } // the newest one that was already here
    val telling = remember(last?.id) {
        Telling(last?.id, fresh = last != null && last.id > seen[0]).also { if (last != null) seen[0] = maxOf(seen[0], last.id) }
    }
    val now by rememberUpdatedState(last)
    if (still && last?.pending == false) telling.stage = Stage.Done // before it is drawn: never a frame of an empty bubble
    LaunchedEffect(telling, still) {
        if (still || telling.stage == Stage.Done) return@LaunchedEffect
        val peek = launch { delay(THINK_MIN_MS) }
        val answered = snapshotFlow { now }.first { it?.pending != true } ?: return@LaunchedEffect
        peek.join()
        if (answered.failed) telling.stage = Stage.Done else telling.write(answered.told())
    }
    return telling
}

/**
 * [text] as far as [telling] has written it, [from] characters into the answer. It is always laid out whole, so no word jumps to another
 * line and TalkBack hears all of it; only the written part is drawn, and it is as tall as the lines written.
 */
@Composable
internal fun Written(text: String, style: TextStyle, color: Color, telling: Telling?, from: Int = 0) {
    if (telling == null || telling.stage == Stage.Done) return Text(text, style = style, color = color)
    val laid = remember { arrayOfNulls<TextLayoutResult>(1) }
    val end by remember(telling, text, from) { derivedStateOf { (telling.shown() - from).coerceIn(0, text.length) } }
    val soon by remember(telling, text, from) { derivedStateOf { (telling.shown(GROW_AHEAD_MS) - from).coerceIn(0, text.length) } }
    Text(
        text, style = style, color = color, onTextLayout = { laid[0] = it },
        modifier = Modifier
            .layout { measurable, constraints ->
                val whole = measurable.measure(constraints)
                val lines = laid[0]
                val height = if (lines == null || (soon == 0 && from > 0)) 0 else lines.getLineBottom(lines.getLineForOffset(maxOf(soon - 1, 0))).roundToInt()
                layout(whole.width, minOf(height, whole.height)) { whole.place(0, 0) }
            }
            .drawWithContent {
                val lines = laid[0]
                if (lines == null || end == 0) return@drawWithContent
                val line = lines.getLineForOffset(end - 1)
                val top = lines.getLineTop(line)
                clipRect(bottom = top) { this@drawWithContent.drawContent() }
                val right = if (end >= lines.getLineEnd(line)) size.width else lines.getHorizontalPosition(end, usePrimaryDirection = true)
                clipRect(top = top, right = right, bottom = lines.getLineBottom(line)) { this@drawWithContent.drawContent() }
            },
    )
}
