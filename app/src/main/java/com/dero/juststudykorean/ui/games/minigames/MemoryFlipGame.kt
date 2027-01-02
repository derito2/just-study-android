package com.dero.juststudykorean.ui.games.minigames

import com.dero.juststudykorean.ui.games.pieces.hyphenated
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dero.juststudykorean.korean.games.Evaluators
import com.dero.juststudykorean.korean.games.beomQuestionCount
import com.dero.juststudykorean.korean.games.beomQuestions
import com.dero.juststudykorean.korean.games.beomResult
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.dero.juststudykorean.korean.games.RoundResult
import com.dero.juststudykorean.korean.games.RoundSpec
import com.dero.juststudykorean.ui.games.stage.StageScope
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import com.dero.juststudykorean.ui.theme.Motion
import com.dero.juststudykorean.ui.theme.reduceMotion
import kotlinx.coroutines.delay
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.dero.juststudykorean.ui.games.stage.scenePalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val FAILED_AFTER = 3 // a word with 3 or more failed attempts is noted as failed

/**
 * Memory Flip (games-minigames.md 4): cards face down; turn two, a pair stays, else they turn back after 1000 ms
 * (level 3: 700). A tap on any card closes them sooner (seen at least 300 ms). D0201-11: the last pair opens Beom's question
 * ([BeomQuestionCard]) over the dimmed board: 1 question (2 with a streak of 10 or more); all right wins, a wrong one loses.
 */
@Composable
fun MemoryFlipGame(spec: RoundSpec.MemoryFlip, paused: Boolean, onResult: (RoundResult) -> Unit, stage: StageScope) {
    LaunchedEffect(spec) { stage.clear() }
    // D0201-12: the round's state is saved (it outlives the activity).
    val open = com.dero.juststudykorean.ui.games.rememberSavedList<Int>() // cards turned and waiting
    val matched = com.dero.juststudykorean.ui.games.rememberSavedList<Int>() // card indexes
    val misses = com.dero.juststudykorean.ui.games.rememberSavedMap<Int, Int>() // item → failed attempts
    var attempts by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(0) }
    var shownAt by remember { mutableLongStateOf(0L) }
    var done by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    // D0201-11: how many questions Beom asks (0: not yet), from the streak before this round; the picks so far; the shown one.
    val streak = com.dero.juststudykorean.ui.games.LocalStreak.current
    var quizCount by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(0) }
    val picks = com.dero.juststudykorean.ui.games.rememberSavedList<Int>()
    var chosen by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<Int?>(null) }
    // The same questions after a recreation: seeded by the round's text (its hash is stable across processes, unlike the spec's).
    val questions = remember(spec, quizCount) { if (quizCount == 0) emptyList() else beomQuestions(spec, quizCount, kotlin.random.Random(spec.toString().hashCode())) }
    val big = LocalDensity.current.fontScale >= 1.3f
    val columns = if (big) 3 else spec.columns

    fun close() { open.clear() }

    fun tap(card: Int) {
        if (paused || done || card in matched || card in open) return
        if (open.size == 2) { if (System.nanoTime() - shownAt >= 300_000_000L) close() else return }
        open += card
        if (open.size == 2) {
            val (a, b) = open[0] to open[1]
            if (Evaluators.memoryPair(spec, a, b)) {
                matched += listOf(a, b); open.clear()
            } else {
                attempts++
                listOf(a, b).map { spec.cards[it].first }.distinct().forEach { misses[it] = (misses[it] ?: 0) + 1 }
                shownAt = System.nanoTime()
            }
        }
    }

    LaunchedEffect(shownAt) { if (shownAt != 0L && open.size == 2) { delay(spec.shownMs.toLong()); if (open.size == 2) close() } }
    LaunchedEffect(matched.size) {
        if (matched.size == spec.cards.size && quizCount == 0) { // also after a recreation inside the 400 ms
            done = true
            delay(400)
            quizCount = beomQuestionCount(streak)
        }
    }
    fun failed() = misses.filterValues { it >= FAILED_AFTER }.keys.map { spec.items[it].key }
    fun pick(option: Int) { if (!paused && chosen == null && questions.isNotEmpty()) chosen = option }
    // ~600 ms of the option's colours, then the next question or the result (a wrong answer ends the round there).
    LaunchedEffect(chosen) {
        val p = chosen ?: return@LaunchedEffect
        val q = questions.getOrNull(picks.size) ?: return@LaunchedEffect
        delay(600)
        // The last pick is not kept in [picks]: its question stays on screen, with its colours, until the round moves on (D0219-7).
        if (p != q.item || picks.size + 1 == questions.size) onResult(beomResult(spec, attempts, failed(), questions, picks + p))
        else { picks += p; chosen = null }
    }

    val (w, least) = if (columns == 3) 118.dp to 96.dp else 88.dp to 88.dp
    // D0241-2: every card as tall as the longest text needs (all alike: the size tells nothing).
    val measurer = rememberTextMeasurer()
    val (korean, english) = faceStyle(false) to faceStyle(true)
    val density = LocalDensity.current
    val h = with(density) {
        val texts = remember(spec, columns, density) {
            val inside = Constraints(maxWidth = (w - 12.dp).roundToPx())
            spec.cards.maxOf { (i, meaning) -> measurer.measure(spec.items[i].let { if (meaning) it.meaning else it.korean }, if (meaning) english else korean, constraints = inside).size.height }
        }
        maxOf(least, texts.toDp() + 12.dp)
    }
    val quiz = questions.getOrNull(picks.size)
    Box(Modifier.fillMaxWidth().heightIn(min = com.dero.juststudykorean.ui.games.LocalGameArea.current), contentAlignment = Alignment.Center) {
    Column(Modifier.fillMaxWidth().then(if (quiz != null) Modifier.clearAndSetSemantics { } else Modifier), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        spec.cards.indices.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { i ->
                    val (item, meaningSide) = spec.cards[i]
                    MemoryCard(
                        i, spec.items[item].let { if (meaningSide) it.meaning else it.korean }, meaningSide,
                        faceUp = i in open || i in matched || done, matched = i in matched,
                        modifier = Modifier.size(w, h), onClick = { tap(i) },
                    )
                }
            }
        }
    }
    if (quiz != null) {
        // The board dimmed under the card; a tap on it does nothing.
        Box(Modifier.matchParentSize().wider(14.dp).background(JustStudyTheme.colors.scrim).clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) { })
        BeomQuestionCard(spec.items, quiz, picks.size, chosen, ::pick, Modifier.wider(8.dp))
    }
    }
}

/** D0232-3: [each] side more than its place: the board has 16 dp of margin and a 2 dp line. */
private fun Modifier.wider(each: Dp) = layout { m, c ->
    val more = each.roundToPx()
    val p = m.measure(c.copy(minWidth = c.maxWidth + 2 * more, maxWidth = c.maxWidth + 2 * more))
    layout(c.maxWidth, p.height) { p.place(-more, 0) }
}

@Composable
private fun faceStyle(meaning: Boolean) = if (meaning) JustStudyTheme.korean.bodyBold.copy(fontSize = 13.sp).hyphenated() else JustStudyTheme.korean.koTitle

/**
 * A card: the back (action, the taegeuk: GA-42) or a face (Korean: tint; meaning: canvas; no language label: GA-11); the turn is a rotation in Y.
 * Phase 19C-2 (D19-12, 19A-3 §8.6): the cards land in a wave ([index] × 60 ms); a lifted card (landing, or halfway through a turn) rises
 * and casts a real shadow: a sharp contact one that fades as it lifts, and a soft one that grows and moves away from the light (top
 * left), then shrinks just before it touches the table; warm at dusk, cold at night. A new pair lets out 12 sparkles (6 a card).
 * Motion off: on the table, contact shadow only, no sparkles.
 */
@Composable
private fun MemoryCard(index: Int, text: String, meaning: Boolean, faceUp: Boolean, matched: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = JustStudyTheme.colors
    val still = LocalFrozenMotion.current || reduceMotion()
    val turn = remember { Animatable(if (faceUp) 180f else 0f) }
    LaunchedEffect(faceUp) { val target = if (faceUp) 180f else 0f; if (still) turn.snapTo(target) else turn.animateTo(target, tween(Motion.Slow, easing = Motion.EaseInOut)) }
    val land = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) { if (!still) { delay(index * 60L); land.animateTo(1f, tween(320, easing = Motion.EaseInOut)) } }
    val sparkle = remember { Animatable(1f) }
    LaunchedEffect(matched) { if (matched && !still) { sparkle.snapTo(0f); sparkle.animateTo(1f, tween(700)) } }
    val shadow = if (scenePalette().dusk) Color(0xFF6B4226) else Color(0xFF000510) // warm at dusk, cold at night
    val spark = c.correctDeco
    val shape = RoundedCornerShape(12.dp)
    val density = LocalDensity.current.density
    val label = when { matched -> "$text, matched"; faceUp -> if (meaning) "$text, English" else "$text, Korean"; else -> "Card ${index + 1}, face down" }
    // How high the card is (0 on the table): halfway through a turn, or still falling into its place.
    fun lift() = maxOf(sin(PI * turn.value / 180.0).toFloat(), 1f - land.value)
    Box(
        modifier
            .drawWithCache { val paint = android.graphics.Paint().apply { isAntiAlias = true }; onDrawBehind { drawCardShadow(lift(), shadow, 12.dp.toPx(), paint) } }
            .drawWithContent { drawContent(); if (sparkle.value < 1f) drawPairSparkles(sparkle.value, spark) }
            .graphicsLayer {
                val l = lift()
                rotationY = turn.value; cameraDistance = 12f * density
                translationY = -l * 8.dp.toPx() - (1f - land.value) * 16.dp.toPx(); scaleX = 1f + 0.04f * l; scaleY = scaleX
                alpha = land.value.coerceAtMost(0.25f) * 4f
            }
            .alpha(if (matched) 0.55f else 1f)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = label; role = Role.Button },
    ) {
        // Both sides exist; the draw phase shows the back before 90° and the face after (nothing recomposes per frame).
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (turn.value <= 90f) 1f else 0f }.background(c.action, shape), contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxSize().padding(6.dp).border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(8.dp)))
            Taegeuk(Modifier.fillMaxWidth(0.45f).aspectRatio(1f))
        }
        Box(
            Modifier.fillMaxSize().graphicsLayer { rotationY = 180f; alpha = if (turn.value > 90f) 1f else 0f }
                .background(if (meaning) c.canvas else c.tint, shape)
                .border(2.dp, if (matched) c.correctDeco else if (meaning) c.line else c.tintBorder, shape)
                .padding(6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text, style = faceStyle(meaning), color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * GA-42: the taegeuk of the flag, tone on tone like 0.15.0's 한: the top half white at 25 %, the bottom at 12 %, split by the
 * S of two half circles (each half's round "head" bulging into the other). No red, no blue, no trigrams.
 */
@Composable
private fun Taegeuk(modifier: Modifier) = Canvas(modifier) {
    val r = size.minDimension / 2
    val c = Offset(size.width / 2, size.height / 2)
    val whole = Rect(c, r)
    val right = Rect(Offset(c.x + r / 2, c.y), r / 2)
    val left = Rect(Offset(c.x - r / 2, c.y), r / 2)
    // A half: the big arc over the top (sweep 180) or under the bottom (-180), then the same S back to the left point.
    fun half(sweep: Float) = Path().apply {
        moveTo(c.x - r, c.y)
        arcTo(whole, 180f, sweep, false)
        arcTo(right, 0f, 180f, false) // the right head bulges down
        arcTo(left, 0f, -180f, false) // the left one up
        close()
    }
    drawPath(half(180f), Color.White.copy(alpha = 0.25f))
    drawPath(half(-180f), Color.White.copy(alpha = 0.12f))
}

/** The card's two shadows under it (light from the top left): contact, sharp, fading as it lifts; soft, growing and moving away. */
private fun DrawScope.drawCardShadow(lift: Float, color: Color, corner: Float, paint: android.graphics.Paint) {
    val l = lift.coerceIn(0f, 1f)
    val d = density
    if (l < 1f) drawRoundRect(color.copy(alpha = 0.45f * (1f - l)), Offset(1f * d, 2f * d), size, CornerRadius(corner))
    if (l <= 0.01f) return
    drawIntoCanvas { canvas ->
        paint.color = color.copy(alpha = 0.35f * l).toArgb()
        paint.maskFilter = android.graphics.BlurMaskFilter((3f + 12f * l) * d, android.graphics.BlurMaskFilter.Blur.NORMAL)
        val dx = (2f + 8f * l) * d
        val dy = (4f + 14f * l) * d
        val inset = 4f * d * (1f - l)
        canvas.nativeCanvas.drawRoundRect(inset + dx, inset + dy, size.width - inset + dx, size.height - inset + dy, corner, corner, paint)
    }
}

/** 12 sparkles for a new pair, 6 from each card: four-point stars flying out from the edges and fading (under the cap of 32). */
private fun DrawScope.drawPairSparkles(t: Float, color: Color) {
    val d = density
    val c = center
    for (k in 0 until 6) {
        val angle = (k * 60.0 + 30.0) * PI / 180.0
        val reach = (size.minDimension / 2f) * (0.7f + 0.6f * t)
        val p = Offset(c.x + reach * cos(angle).toFloat(), c.y + reach * sin(angle).toFloat())
        val r = (3f + 2f * sin(PI * t).toFloat()) * d
        val star = Path().apply {
            moveTo(p.x, p.y - r); lineTo(p.x + r * 0.28f, p.y - r * 0.28f); lineTo(p.x + r, p.y); lineTo(p.x + r * 0.28f, p.y + r * 0.28f)
            lineTo(p.x, p.y + r); lineTo(p.x - r * 0.28f, p.y + r * 0.28f); lineTo(p.x - r, p.y); lineTo(p.x - r * 0.28f, p.y - r * 0.28f); close()
        }
        drawPath(star, color.copy(alpha = 1f - t))
    }
}
