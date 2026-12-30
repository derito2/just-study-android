package com.dero.juststudykorean.ui.teacher

import com.dero.juststudykorean.ui.theme.reduceMotion
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableIntStateOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.delay
import kotlinx.coroutines.cancelChildren
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Animatable
import com.dero.juststudykorean.ui.components.IconButton
import com.dero.juststudykorean.ui.components.IconAction
import com.dero.juststudykorean.ui.components.ButtonLook
import com.dero.juststudykorean.ui.components.PillTone
import com.dero.juststudykorean.ui.components.Pill
import com.dero.juststudykorean.ui.components.AiMark
import com.dero.juststudykorean.korean.ai.AI_MODEL
import com.dero.juststudykorean.data.teacher.DICTIONARY_MODEL
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dero.juststudykorean.korean.coach.CoachAnswer
import com.dero.juststudykorean.korean.coach.QuizProposal
import com.dero.juststudykorean.korean.coach.Step
import com.dero.juststudykorean.korean.teacher.Source
import com.dero.juststudykorean.korean.teacher.TeacherAnswer
import com.dero.juststudykorean.ui.components.ErrorState
import com.dero.juststudykorean.ui.components.JsTopBarScreen
import com.dero.juststudykorean.ui.components.Lucide
import com.dero.juststudykorean.ui.components.LucideIcon
import com.dero.juststudykorean.ui.components.StickerButton
import com.dero.juststudykorean.ui.components.StickerColor
import com.dero.juststudykorean.ui.components.StickerSize
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.Tokens

/** Under this height the list has no room for your question, Beom and some of the answer. */
private const val LOW_LIST_DP = 240

/** The three templates: label, Korean, and the text they put in the field with "___" selected (design/teacher.md, 4). */
internal val TEMPLATES = listOf(
    Triple("How do I say…?", "…을 어떻게 말해요?", "How do I say ___ in Korean?"),
    Triple("What does … mean?", "…은 무슨 뜻이에요?", "What does ___ mean?"),
    Triple("Example with…", "…로 예문", "Give me an example sentence with ___."),
)

/** The columns of the three (dp of the approved design, 379 in all). */
private val TEMPLATE_WIDTHS = floatArrayOf(127f, 144f, 108f)

/** With very large text "Example" needs some of what the first one has to spare, or it is split. */
private val TEMPLATE_WIDTHS_LARGE = floatArrayOf(113f, 144f, 122f)

/** A template's text with its gap selected, so typing fills it. */
internal fun template(text: String) = TextFieldValue(text, TextRange(text.indexOf("___"), text.indexOf("___") + 3))

/** Teacher (design/teacher.md): [coachAsks] grows when the Dashboard's "Ask what to do" opens it; it asks the coach once, then [onCoachAsked] resets it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeacherScreen(coachAsks: Int, onCoachAsked: () -> Unit, onMore: () -> Unit, onOpenQuiz: (Long) -> Unit, onOpenFlashcards: () -> Unit, onWriteNote: () -> Unit, vm: TeacherViewModel = hiltViewModel()) {
    // D0202-6: the Dashboard's "Ask what to do" sends the coach's question by itself, once.
    LaunchedEffect(coachAsks) { if (coachAsks > 0) { vm.send("What should I study?", TeacherMode.Coach); onCoachAsked() } }
    val ui by vm.state.collectAsStateWithLifecycle()
    var input by remember { mutableStateOf(TextFieldValue()) }
    val mistakes by vm.mistakes.collectAsStateWithLifecycle()
    val beom = rememberTeacherRive()
    TeacherContent(
        ui, input, onInput = { input = it.copy(text = cut(it.text)) }, onSend = { vm.send(input.text); input = TextFieldValue() },
        onClear = vm::clear, onRetry = vm::retry, onMore = onMore,
        onStartQuiz = { id, p -> vm.startQuiz(id, p, onOpenQuiz) }, onCreateDeck = vm::createDeck, onOpenFlashcards = onOpenFlashcards,
        onWriteNote = onWriteNote, keyboard = WindowInsets.isImeVisible,
        beom = if (beom.failed) null else { e, mood, m -> TeacherBeom(beom.rive, e.face, mood, m) },
        mistakes = mistakes, onCoach = { vm.send("What should I study?", TeacherMode.Coach) }, onMistakes = { vm.quizOnMistakes(onOpenQuiz) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherContent(
    ui: TeacherUi,
    input: TextFieldValue,
    onInput: (TextFieldValue) -> Unit,
    onSend: () -> Unit,
    onClear: () -> Unit,
    onRetry: (Long) -> Unit,
    onMore: () -> Unit,
    onStartQuiz: (Long, QuizProposal) -> Unit,
    onCreateDeck: (Long) -> Unit,
    onOpenFlashcards: () -> Unit,
    openAll: Boolean = false, // screenshot tests: sources and "How I decided" already open
    keyboard: Boolean = false, // design/teacher.md 6: with the keyboard open, room for the conversation
    beom: (@Composable (Exchange, BeomMood, Modifier) -> Unit)? = null, // D0220: Beom behind the last question's bubble; null (Rive did not start): the bubble alone, without a tail
    onWriteNote: () -> Unit = {},
    mistakes: Boolean? = false, // D0232-1: there are some to fix; null: not known yet, so the card waits and its buttons never move
    onCoach: () -> Unit = {},
    onMistakes: () -> Unit = {},
) {
    val colors = JustStudyTheme.colors
    val last = ui.exchanges.lastOrNull()
    val telling = rememberTelling(last, still = LocalFrozenMotion.current || reduceMotion())
    val list = rememberLazyListState()
    // Where the last answer stops going up: the start of your question, or its bubble when there is no room for both (the phone turned).
    var toBubble by remember { mutableIntStateOf(0) }
    val low = with(LocalDensity.current) { LOW_LIST_DP.dp.roundToPx() }
    fun isLow() = list.layoutInfo.run { viewportEndOffset - afterContentPadding } < low
    fun stop() = if (isLow()) toBubble else 0
    LaunchedEffect(ui.exchanges.size, last?.id, keyboard) {
        if (ui.exchanges.isEmpty()) return@LaunchedEffect
        do { val at = stop(); list.animateScrollToItem(ui.exchanges.size, at) } while (at != stop()) // the question is measured once it is in sight
    }
    FollowAnswer(list, telling, ::isLow)
    JsTopBarScreen("Teacher", "선생님", onMore = onMore, onBack = null, forceFolded = keyboard, modifier = Modifier.imePadding()) { top ->
        if (ui.exchanges.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth()) { if (!keyboard && mistakes != null) EmptyTeacher(top, mistakes, onCoach, onMistakes) }
        } else LazyColumn(
            Modifier.weight(1f).fillMaxWidth().testTag("conversation"),
            state = list,
            contentPadding = top + androidx.compose.foundation.layout.PaddingValues(Tokens.Space4),
            verticalArrangement = Arrangement.spacedBy(Tokens.Space4),
        ) {
            if (ui.exchanges.isNotEmpty() && !keyboard) item(key = "clear") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    var swept by remember { mutableStateOf(0) }
                    IconButton(onClick = { swept++; onClear() }, Modifier.size(48.dp)) { // D0202-7: the broom, no dialog
                        LucideIcon(Lucide.BrushCleaning, contentDescription = "Clear answers", tint = colors.control, animateKey = swept)
                    }
                }
            }
            items(ui.exchanges, key = { it.id }) { e ->
                val isLast = e.id == last?.id
                val slot = beom?.takeIf { isLast }
                val rowPx = with(LocalDensity.current) { (if (slot != null) BEOM_ROW.dp else Tokens.Space4).roundToPx() }
                val gap by animateDpAsState(if (slot != null) BEOM_ROW.dp else Tokens.Space4, spring(stiffness = Spring.StiffnessMediumLow), label = "row")
                Column {
                    Box(if (isLast) Modifier.onSizeChanged { toBubble = it.height + rowPx } else Modifier) { Mine(e.question) }
                    Rising(e.id) {
                        Box(Modifier.padding(top = gap)) {
                            val thinking = if (isLast) telling.stage == Stage.Thinking else e.pending
                            if (e.failed && !thinking) ErrorState("Teacher couldn't answer that.", onRetry = { onRetry(e.id) })
                            else Bubble(
                                thinking, tail = slot != null, label = "Thinking… ${ui.thinkingSeconds} s",
                                onTap = telling::finish.takeIf { isLast && telling.stage == Stage.Writing },
                            ) {
                                val written = telling.takeIf { isLast }
                                if (e.notes != null) AnswerBody(e.question, e.notes, onWriteNote, openAll, written)
                                if (e.coach != null) CoachBody(e, e.coach, onStartQuiz, onCreateDeck, onOpenFlashcards, openAll, written)
                            }
                            // Over the bubble: his hands rest on its edge. He takes no room, so nothing moves when he loads.
                            if (slot != null) Box(Modifier.matchParentSize().wrapContentSize(Alignment.TopStart, unbounded = true)) {
                                slot(e, beomMood(telling.stage), Modifier.offset(x = -BEOM_X.dp, y = -BEOM_EDGE.dp).testTag("beom"))
                            }
                        }
                    }
                }
            }
        }
        Composer(input, onInput, onSend, ui.busy, keyboard)
    }
}

/** What the open keyboard hides: gone at once, back with a 150 ms fade (instant with animations off). */
@Composable
private fun Back(visible: Boolean, content: @Composable () -> Unit) =
    AnimatedVisibility(visible, enter = fadeIn(tween(150)), exit = ExitTransition.None) { content() }

/** Each new answer comes in rising 8 dp (240 ms). */
@Composable
private fun Rising(key: Any, content: @Composable () -> Unit) {
    var shown by rememberSaveable(key) { mutableStateOf(false) }
    LaunchedEffect(key) { shown = true }
    val dy by animateDpAsState(if (shown) 0.dp else 8.dp, tween(240), label = "rise")
    Box(Modifier.offset(y = dy)) { content() }
}

/** Your question: a brand bubble on the right that hugs its text, up to 80 % of the width. */
@Composable
private fun Mine(text: String) = Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
    Spacer(Modifier.weight(0.2f))
    Text(
        text, Modifier.weight(0.8f, fill = false).background(JustStudyTheme.colors.brand, RoundedCornerShape(12.dp)).padding(horizontal = 16.dp, vertical = 8.dp),
        color = Color.White, style = MaterialTheme.typography.bodyMedium,
    )
}

/** While the last answer comes and is written, the list goes down with it: up to the start of your question, or to the end when it is [low]. A drag stops it. */
@Composable
private fun FollowAnswer(list: LazyListState, telling: Telling, low: () -> Boolean) = LaunchedEffect(telling) {
    if (!telling.fresh) return@LaunchedEffect
    val follow = launch {
        snapshotFlow {
            val info = list.layoutInfo
            val item = info.visibleItemsInfo.lastOrNull()?.takeIf { it.key == telling.id && !list.isScrollInProgress }
            if (item == null) 0 else minOf(item.offset + item.size - (info.viewportEndOffset - info.afterContentPadding), if (low()) Int.MAX_VALUE else item.offset)
        }.collect { if (it > 0) list.scrollBy(it.toFloat()) }
    }
    launch { list.interactionSource.interactions.first { it is DragInteraction.Start }; follow.cancel() }
    snapshotFlow { telling.stage }.first { it == Stage.Done }
    delay(1_000) // the sources and the buttons that come out at the end
    coroutineContext.cancelChildren()
}

/** [telling]: the last answer, which may still be being written; null, all of it. */
@Composable
private fun AnswerBody(question: String, answer: TeacherAnswer, onWriteNote: () -> Unit, openAll: Boolean, telling: Telling?) {
    val colors = JustStudyTheme.colors
    if (answer.model == AI_MODEL) AiMark(fromNotes = answer.sources.isNotEmpty()) // use 4; R1-11: with sources it cites your notes
    if (answer.model == DICTIONARY_MODEL) AiMark(dictionary = true) // D021-16
    Text(question, style = JustStudyTheme.korean.bodyBold, color = colors.muted)
    val refusal = refusal(answer)
    if (refusal != null) {
        Written(refusal.first, JustStudyTheme.korean.bodyBold, MaterialTheme.colorScheme.onSurface, telling)
        Written(refusal.second, MaterialTheme.typography.bodyMedium, colors.muted, telling, from = refusal.first.length)
        if (telling?.stage != Stage.Writing) StickerButton("Write a Note", onWriteNote, Modifier.padding(bottom = 6.dp).widthIn(min = 128.dp), color = StickerColor.Action, ko = "노트 쓰기", koreanOnly = true, look = ButtonLook.JellyRound)
    } else Written(answer.answer, MaterialTheme.typography.bodyMedium, MaterialTheme.colorScheme.onSurface, telling)
    if (answer.sources.isNotEmpty() && telling?.stage != Stage.Writing) SourceList(answer.sources, openAll)
}

/** Sources from your notes: one line per source, its whole passage on demand; the ones read but not used, folded. */
@Composable
internal fun SourceList(sources: List<Source>, openAll: Boolean = false) {
    val colors = JustStudyTheme.colors
    Box(Modifier.fillMaxWidth().height(Tokens.Border).background(colors.line))
    val (used, read) = sources.partition { it.cited }
    if (used.isNotEmpty()) {
        Text("Sources from your notes", style = MaterialTheme.typography.labelMedium, color = colors.muted, modifier = Modifier.semantics { heading() })
        used.forEach { SourceRow(it, openAll) }
    }
    if (read.isNotEmpty()) {
        var open by rememberSaveable { mutableStateOf(openAll) }
        Text(
            (if (open) "▾ " else "▸ ") + "Also read, not used in the answer", style = MaterialTheme.typography.labelMedium, color = colors.muted,
            modifier = Modifier.heightIn(min = 48.dp).clickable { open = !open }.padding(vertical = 12.dp),
        )
        if (open) read.forEach { SourceRow(it, openAll) }
    }
}

@Composable
private fun SourceRow(source: Source, openAll: Boolean) {
    val colors = JustStudyTheme.colors
    var open by rememberSaveable(source.hit.id) { mutableStateOf(openAll) }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tokens.Space2)) {
            LucideIcon(Lucide.FileText, contentDescription = null, size = 16.dp, tint = colors.muted)
            val c = source.hit.chunk
            Text("[${source.n}] ${c.filename.substringBeforeLast('.')} · page ${c.pageNumber}", fontSize = 12.sp, color = colors.muted)
        }
        Text(
            if (open) "Hide the passage" else "Show the whole passage", style = MaterialTheme.typography.bodySmall, color = colors.brandText,
            modifier = Modifier.heightIn(min = 48.dp).clickable { open = !open }.padding(vertical = 12.dp),
        )
        if (open) Text(source.hit.chunk.text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun CoachBody(
    e: Exchange,
    answer: CoachAnswer,
    onStartQuiz: (Long, QuizProposal) -> Unit,
    onCreateDeck: (Long) -> Unit,
    onOpenFlashcards: () -> Unit,
    openAll: Boolean,
    telling: Telling?,
) {
    val colors = JustStudyTheme.colors
    Pill("COACH", PillTone.Warn)
    Text(e.question, style = JustStudyTheme.korean.bodyBold, color = colors.muted)
    answer.quiz?.let { quiz ->
        Proposal("QUIZ", quiz.words) {
            StickerButton("Start quiz", { onStartQuiz(e.id, quiz) }, color = StickerColor.Go, ko = "퀴즈 시작", koreanOnly = true, look = ButtonLook.Jelly)
            e.quizError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.danger) }
        }
    }
    answer.deck?.let { deck ->
        Proposal("NEW DECK", deck.words) {
            when (val state = e.deck) {
                is DeckState.Created -> StickerButton("Open flashcards", onOpenFlashcards, color = StickerColor.Go, look = ButtonLook.JellyRound)
                else -> StickerButton("Create deck", { onCreateDeck(e.id) }, color = StickerColor.Action, enabled = state !is DeckState.Creating, ko = "덱 만들기", koreanOnly = true, look = ButtonLook.JellyRound)
            }
            (e.deck as? DeckState.Failed)?.let { Text(it.message, style = MaterialTheme.typography.bodySmall, color = colors.danger) }
        }
    }
    // P-37: the data first (what to fix, what is due, the quiz), then the model's sentence: the generic text no longer pushes them off screen.
    if (answer.ai) AiMark(fromNotes = true) // use 5: the model wrote the text from the rules' facts (R1-11)
    Written(answer.text, MaterialTheme.typography.bodyMedium, MaterialTheme.colorScheme.onSurface, telling)
    if (answer.steps.isNotEmpty() && telling?.stage != Stage.Writing) HowIDecided(answer.steps, openAll)
}

@Composable
private fun Proposal(label: String, words: List<String>?, actions: @Composable () -> Unit) {
    val colors = JustStudyTheme.colors
    Column(
        Modifier.fillMaxWidth().background(colors.tint, MaterialTheme.shapes.medium).border(Tokens.Border, colors.tintBorder, MaterialTheme.shapes.medium).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(Tokens.Space2),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = colors.brandText)
        if (!words.isNullOrEmpty()) {
            Text("Your words", style = JustStudyTheme.korean.bodyBold, color = MaterialTheme.colorScheme.onSurface)
            Text(words.joinToString(", "), style = JustStudyTheme.korean.koBody, color = MaterialTheme.colorScheme.onSurface)
        }
        actions()
    }
}

private val TOOL_NAMES = mapOf(
    "get_weak_topics" to "Weak topics", "get_recent_progress" to "Recent progress", "search_knowledge_base" to "Your notes",
    "get_due_flashcards" to "Due flashcards", "propose_quiz" to "Quiz", "make_practice" to "Your words",
)

/** How I decided: the steps the rules took, folded. */
@Composable
private fun HowIDecided(steps: List<Step>, openAll: Boolean) {
    val colors = JustStudyTheme.colors
    var open by rememberSaveable { mutableStateOf(openAll) }
    Text(
        (if (open) "▾ " else "▸ ") + "How I decided", style = MaterialTheme.typography.labelMedium, color = colors.muted,
        modifier = Modifier.heightIn(min = 48.dp).clickable { open = !open }.padding(vertical = 12.dp),
    )
    if (open) steps.forEach { s ->
        Text("${if (s.ok) "✓" else "✕"} ${TOOL_NAMES[s.tool] ?: s.tool}: ${s.summary}", style = MaterialTheme.typography.bodySmall, color = colors.muted)
    }
}

/**
 * design/botones.md 3: just the icon. When it sends, it steps back 5 dp, leaves to the right with a wake of 5 dots and
 * comes in again from the left (760 ms).
 */
@Composable
internal fun SendAction(onSend: () -> Unit, enabled: Boolean, frozenAt: Float? = null) {
    val scope = rememberCoroutineScope()
    val flight = remember { Animatable(frozenAt ?: 1f) } // 1: at rest
    val still = reduceMotion()
    val dot = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color(0xFFA5C8FF) else JustStudyTheme.colors.navActive
    Box(
        Modifier.drawBehind {
            val t = flight.value
            if (t >= 1f) return@drawBehind
            repeat(5) { i ->
                // Each dot comes out 40 ms after the one before, goes back and fades.
                val p = ((t * 760f - 150f - i * 40f) / 420f).coerceIn(0f, 1f)
                val alpha = 0.8f * if (p < 0.3f) p / 0.3f else (1f - p) / 0.7f
                drawCircle(dot, (if (i % 2 == 0) 2f else 1.5f).dp.toPx(), center + Offset((-2f - (14f + i * 5f) * p).dp.toPx(), (-6f + i * 3f).dp.toPx()), alpha = alpha.coerceIn(0f, 1f))
            }
        },
    ) {
        IconAction(
            Lucide.SendHorizontal, "Send",
            { onSend(); if (!still) scope.launch { flight.snapTo(0f); flight.animateTo(1f, tween(760, easing = LinearEasing)) } },
            Modifier.graphicsLayer { val (x, a) = sendFlight(flight.value); translationX = x.dp.toPx(); alpha = a },
            color = StickerColor.Action, enabled = enabled,
        )
    }
}

private val SendEase = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

/** Where the Send icon is (dp from its place) and how much it is seen, at [t] (0–1) of its flight. */
internal fun sendFlight(t: Float): Pair<Float, Float> {
    val e = SendEase.transform(t.coerceIn(0f, 1f))
    return when {
        e < 0.25f -> -5f * e / 0.25f to 1f
        e < 0.6f -> ((e - 0.25f) / 0.35f).let { -5f + 31f * it to 1f - it }
        else -> ((e - 0.6f) / 0.4f).let { -14f * (1f - it) to it }
    }
}

/** The templates, the field (1 to 4 lines, 500 characters) and Send, above the keyboard. */
@Composable
private fun Composer(input: TextFieldValue, onInput: (TextFieldValue) -> Unit, onSend: () -> Unit, busy: Boolean, keyboard: Boolean) {
    val colors = JustStudyTheme.colors
    val field = remember { FocusRequester() }
    val ime = LocalSoftwareKeyboardController.current
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) {
        Back(!keyboard) { // D021-13: the templates stay, with or without a conversation
        Row(Modifier.fillMaxWidth().padding(horizontal = Tokens.Space4, vertical = Tokens.Space2)) { // D0232-2: words alone, three columns that don't move
            val widths = if (LocalDensity.current.fontScale > 1.3f) TEMPLATE_WIDTHS_LARGE else TEMPLATE_WIDTHS
            TEMPLATES.forEachIndexed { i, (label, ko, text) ->
                Column(
                    Modifier.weight(widths[i]).heightIn(min = 48.dp).clickable { onInput(template(text)); field.requestFocus(); ime?.show() },
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(label, Modifier.padding(end = Tokens.Space1), style = JustStudyTheme.korean.chip.copy(fontSize = 12.5.sp), color = MaterialTheme.colorScheme.onSurface)
                    Text(ko, Modifier.padding(end = Tokens.Space1), fontSize = 11.sp, color = colors.muted)
                }
            }
        }
        }
        Box(Modifier.fillMaxWidth().height(Tokens.Border).background(colors.line))
        Row(Modifier.fillMaxWidth().padding(Tokens.Space4), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Tokens.Space2)) {
            BasicTextField(
                input, onInput, Modifier.weight(1f).heightIn(min = 52.dp).focusRequester(field).semantics { contentDescription = "Ask a question" }.background(colors.surface, MaterialTheme.shapes.medium).border(Tokens.Border, colors.line, MaterialTheme.shapes.medium)
                    .padding(12.dp), // P-36: one line is as tall as Send (52 dp); it grows to 4
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface), minLines = 1, maxLines = 4,
                cursorBrush = SolidColor(colors.brand),
                decorationBox = { inner ->
                    if (input.text.isEmpty()) Text("질문해 보세요", Modifier.clearAndSetSemantics { testTag = "teacherHint" }, style = JustStudyTheme.korean.koBody, color = colors.faint) // D021-13
                    inner()
                },
            )
            SendAction(onSend, enabled = canSend(input.text) && !busy)
        }
        // D0212-7: the bar's bubble rises over the composer; with the keyboard open the bar is hidden behind it.
        if (!keyboard) Spacer(Modifier.height(com.dero.juststudykorean.ui.components.BarBubbleRise))
    }
}
