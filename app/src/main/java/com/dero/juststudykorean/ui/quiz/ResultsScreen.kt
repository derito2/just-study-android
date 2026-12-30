package com.dero.juststudykorean.ui.quiz

import com.dero.juststudykorean.data.quiz.SpokenItem
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dero.juststudykorean.R
import com.dero.juststudykorean.data.db.QuestionsEntity
import com.dero.juststudykorean.data.quiz.ResultRow
import com.dero.juststudykorean.ui.components.ButtonLook
import com.dero.juststudykorean.ui.components.AiMark
import com.dero.juststudykorean.ui.components.LoadingState
import com.dero.juststudykorean.ui.components.Lucide
import com.dero.juststudykorean.ui.components.LucideIcon
import com.dero.juststudykorean.ui.components.StickerButton
import com.dero.juststudykorean.ui.components.StickerColor
import com.dero.juststudykorean.ui.components.StickerSize
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.Tokens

@Composable
fun ResultsScreen(key: String, onClose: () -> Unit, onNewQuiz: () -> Unit, vm: ResultsViewModel = hiltViewModel(), again: QuestionViewModel = hiltViewModel()) {
    LaunchedEffect(key) { vm.open(key) }
    val rows by vm.rows.collectAsStateWithLifecycle()
    val aiFailed by vm.aiFailed.collectAsStateWithLifecycle()
    val spoken by vm.spoken.collectAsStateWithLifecycle()
    val mark by vm.mark.collectAsStateWithLifecycle()
    val missed by vm.missed.collectAsStateWithLifecycle()
    // D0231-1: the practice lives here, over its results: there is no run to open and nothing to come back to.
    val round by again.state.collectAsStateWithLifecycle()
    if (round.practice && !round.finished) {
        QuestionContent(round, onLeave = again::leavePractice, onType = again::type, onAnswer = again::answer, onNext = again::next)
        return
    }
    BackHandler(onBack = onClose)
    val practiced = if (!round.practice) null else round.run?.questions.orEmpty().mapNotNull { q -> round.answers[q.id]?.let { ResultRow(q, it.given, it.grade.correct) } }
    ResultsContent(rows, onClose, onNewQuiz, aiFailed, spoken, practiced, mark, missed, again::practice)
}

/** D0231-1: what the practice left as it was: the real mark in Quiz history ([mark]) and, if they do, that they still count as missed. */
private fun practiceNote(practiced: List<ResultRow>, mark: Pair<Int, Int>?, missed: Set<Long>): String {
    val still = practiced.all { it.question.id in missed }
    return when {
        mark == null -> "Practice only: nothing was scored or saved."
        still -> "Practice only. Your quiz history still says ${mark.first} / ${mark.second}, and these questions still count as missed."
        else -> "Practice only. Your quiz history still says ${mark.first} / ${mark.second}."
    }
}

/** Where a character of the results is, from the box's top right corner; [foot]: down to where it is painted. */
private enum class Guest(val image: Int, val width: Dp, val height: Dp, val right: Dp, val top: Dp, val foot: Dp) {
    Deung(R.drawable.deung_desconfia, 64.dp, 64.dp, 39.dp, (-1).dp, 59.dp),
    Beom(R.drawable.beom_celebra, 41.5.dp, 56.dp, 43.dp, 3.dp, 58.dp),
}

/**
 * D0231-2: [guest] in the gap at the right of the title. Painted over the box, so it has no size, no touches and no
 * words for TalkBack; if the title ([titleEnd], [titleBottom], from the text's own layout) gets to it, it isn't painted.
 */
@Composable
private fun Modifier.guest(guest: Guest, titleEnd: () -> Float, titleBottom: () -> Float): Modifier {
    val image = painterResource(guest.image)
    return drawWithContent {
        drawContent()
        val x = size.width - (guest.right + guest.width).toPx()
        val text = Tokens.Space5.toPx()
        if (titleEnd() > 0f && text + titleEnd() <= x && text + titleBottom() + Tokens.Space3.toPx() >= guest.foot.toPx()) {
            translate(x, guest.top.toPx()) { with(image) { draw(Size(guest.width.toPx(), guest.height.toPx())) } }
        }
    }
}

/**
 * Results (design/quiz.md D): the score, the sentence for it and each answer. [practiced]: the ones you missed, again
 * (D0231-1), in place of the quiz's own; each keeps its number in the quiz.
 */
@Composable
fun ResultsContent(
    rows: List<ResultRow>?, onClose: () -> Unit, onNewQuiz: () -> Unit, aiFailed: Int = 0, spoken: List<SpokenItem> = emptyList(),
    practiced: List<ResultRow>? = null, mark: Pair<Int, Int>? = null, stillMissed: Set<Long> = emptySet(), onPractice: (List<QuestionsEntity>) -> Unit = {},
) {
    val c = JustStudyTheme.colors
    val numbers = rows.orEmpty().withIndex().associate { (i, r) -> r.question.id to i + 1 }
    @Suppress("NAME_SHADOWING") val rows = practiced ?: rows
    @Suppress("NAME_SHADOWING") val spoken = if (practiced == null) spoken else emptyList()
    val missed = rows.orEmpty().filter { !it.correct }.map { it.question }
    var titleEnd by remember { mutableFloatStateOf(0f) }
    var titleBottom by remember { mutableFloatStateOf(0f) }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding()) {
        SmallBar(Lucide.X, "Close results", "Results", null, onClose)
        Box(Modifier.weight(1f).padding(horizontal = Tokens.Space4)) {
            if (rows == null) LoadingState("Loading…") else if (rows.isEmpty() && spoken.isNotEmpty()) PracticeOnly(spoken) else Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                    .guest(if (practiced == null) Guest.Deung else Guest.Beom, { titleEnd }, { titleBottom })
                    .border(Tokens.Border, c.line, MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.large).padding(Tokens.Space5),
                verticalArrangement = Arrangement.spacedBy(Tokens.Space3),
            ) {
                val right = rows.count { it.correct }
                // M-3: the score is "earned": one step per right answer, at least 60 ms each, 600 ms at most (ease-out); at once with reduced motion.
                val still = com.dero.juststudykorean.ui.theme.reduceMotion() || com.dero.juststudykorean.ui.theme.LocalFrozenMotion.current
                val shown = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(if (still) right.toFloat() else 0f) }
                androidx.compose.runtime.LaunchedEffect(right) {
                    if (!still) shown.animateTo(right.toFloat(), androidx.compose.animation.core.tween((right * 60).coerceIn(1, 600), easing = com.dero.juststudykorean.ui.theme.Motion.EaseOut))
                }
                Text(
                    "${Math.round(shown.value)} / ${rows.size}".let { if (practiced == null) "$it correct" else "Practice · $it" }, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface,
                    onTextLayout = { t -> titleEnd = (0 until t.lineCount).maxOf(t::getLineRight); titleBottom = t.size.height.toFloat() },
                )
                val line = when {
                    right == rows.size -> "Perfect. Now do it again tomorrow."
                    right * 2 >= rows.size -> "Not bad, but not enough. Go again."
                    else -> "That was weak. Go again."
                }
                Text(if (practiced != null) practiceNote(practiced, mark, stillMissed) else "$line Your answers were saved and count towards your progress.", style = MaterialTheme.typography.bodyMedium, color = c.muted)
                if (spoken.isNotEmpty()) SpokenLine(spoken.size) // design F: the score counts the normal ones only
                val byAi = rows.count { it.question.id < 0 } // R1-07 (design/quiz.md A.4): the model's questions live in memory only
                if (byAi > 0 && practiced == null) Row(horizontalArrangement = Arrangement.spacedBy(Tokens.Space2), verticalAlignment = Alignment.CenterVertically) {
                    AiMark(short = true)
                    Text("$byAi of these ${if (byAi == 1) "was" else "were"} written by GNano and ${if (byAi == 1) "isn't" else "aren't"} saved in your history.", fontSize = 12.sp, color = c.muted)
                }
                if (aiFailed > 0 && practiced == null) Text("$aiFailed GNano ${if (aiFailed == 1) "question" else "questions"} couldn't be written this time.", fontSize = 12.sp, color = c.muted) // A.3
                Column(Modifier.fillMaxWidth().border(Tokens.Border, c.line, MaterialTheme.shapes.medium)) {
                    rows.forEachIndexed { i, r ->
                        if (i > 0) HorizontalDivider(thickness = Tokens.Border, color = c.line)
                        Row(Modifier.fillMaxWidth().padding(Tokens.Space4), horizontalArrangement = Arrangement.spacedBy(Tokens.Space3)) {
                            LucideIcon(if (r.correct) Lucide.Check else Lucide.X, contentDescription = if (r.correct) "Right" else "Wrong", size = 20.dp, tint = if (r.correct) c.correctInk else c.wrongInk, modifier = Modifier.padding(top = 2.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(Tokens.Space1)) {
                                Text("${numbers[r.question.id] ?: (i + 1)}. ${r.question.prompt}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.onSurface)
                                Text(buildAnnotatedString {
                                    withStyle(SpanStyle(color = c.muted)) { append("Your answer: ") }
                                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = if (r.correct) c.correctInk else c.wrongInk)) { append(r.given) }
                                }, style = MaterialTheme.typography.bodyMedium)
                                if (!r.correct) Text(buildAnnotatedString {
                                    withStyle(SpanStyle(color = c.muted)) { append("Correct answer: ") }
                                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)) { append(r.question.correctAnswer) }
                                }, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    spoken.forEach { item -> // F: PRACTICE, no check nor x
                        HorizontalDivider(thickness = Tokens.Border, color = c.line)
                        SpokenRow(item, Modifier.padding(Tokens.Space4))
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(Tokens.Space4), verticalArrangement = Arrangement.spacedBy(Tokens.Space3)) {
            if (missed.isNotEmpty()) StickerButton(
                "Practice the ${missed.size} you missed", { onPractice(missed) }, Modifier.fillMaxWidth(), color = StickerColor.Go, size = StickerSize.Large,
                ko = "틀린 문제 ${missed.size}개 다시 풀기", koreanOnly = true, look = ButtonLook.JellyRound,
            )
            StickerButton("New quiz", onNewQuiz, Modifier.fillMaxWidth(), size = StickerSize.Large, ko = "새 퀴즈", koreanOnly = true, look = ButtonLook.JellyRound)
        }
    }
}

@Composable
private fun SpokenLine(k: Int) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tokens.Space1)) {
    LucideIcon(Lucide.Mic, contentDescription = null, size = 14.dp, tint = JustStudyTheme.colors.muted)
    Text("$k spoken practice, not scored.", fontSize = 12.sp, color = JustStudyTheme.colors.muted)
}

/** A spoken question in the results: PRACTICE, Your notes and We heard (the last time). */
@Composable
private fun SpokenRow(item: SpokenItem, modifier: Modifier = Modifier) {
    val c = JustStudyTheme.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Tokens.Space1)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tokens.Space2)) {
            Text("PRACTICE", style = MaterialTheme.typography.labelMedium, color = c.brandText, modifier = Modifier.background(c.tint, CircleShape).padding(horizontal = Tokens.Space2, vertical = 2.dp))
            Text(meaningOf(item.question), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.onSurface)
        }
        Text(buildAnnotatedString {
            withStyle(SpanStyle(color = c.muted)) { append("Your notes: ") }
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)) { append(item.question.correctAnswer) }
        }, style = MaterialTheme.typography.bodyMedium)
        item.heard?.let { heard ->
            Text(buildAnnotatedString {
                withStyle(SpanStyle(color = c.muted)) { append("We heard: ") }
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)) { append(heard) }
            }, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** design F: a quiz of spoken practice only has no score and doesn't go to Quiz history. */
@Composable
private fun PracticeOnly(spoken: List<SpokenItem>) {
    val c = JustStudyTheme.colors
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .border(Tokens.Border, c.line, MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.large).padding(Tokens.Space5),
        verticalArrangement = Arrangement.spacedBy(Tokens.Space3),
    ) {
        Text("Spoken practice · ${spoken.size} questions", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
        Text("Practice only: nothing was scored or saved.", style = MaterialTheme.typography.bodyMedium, color = c.muted)
        Column(Modifier.fillMaxWidth().border(Tokens.Border, c.line, MaterialTheme.shapes.medium)) {
            spoken.forEachIndexed { i, item ->
                if (i > 0) HorizontalDivider(thickness = Tokens.Border, color = c.line)
                SpokenRow(item, Modifier.padding(Tokens.Space4))
            }
        }
    }
}

