package com.dero.juststudykorean.ui.grammarlab

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dero.juststudykorean.data.grammar.LabPoint
import com.dero.juststudykorean.korean.compareAnswer
import com.dero.juststudykorean.korean.grammar.Drill
import com.dero.juststudykorean.korean.hangul.HangulIme
import com.dero.juststudykorean.ui.components.AiMark
import com.dero.juststudykorean.ui.components.BannerTone
import com.dero.juststudykorean.ui.components.BarBubbleRise
import com.dero.juststudykorean.ui.components.EmptyState
import com.dero.juststudykorean.ui.components.JsSheet
import com.dero.juststudykorean.ui.components.JsTextField
import com.dero.juststudykorean.ui.components.JsTopBar
import com.dero.juststudykorean.ui.components.LoadingState
import com.dero.juststudykorean.ui.components.Lucide
import com.dero.juststudykorean.ui.components.LucideIcon
import com.dero.juststudykorean.ui.components.OptionState
import com.dero.juststudykorean.ui.components.Pill
import com.dero.juststudykorean.ui.components.PillTone
import com.dero.juststudykorean.ui.components.QuizOption
import com.dero.juststudykorean.ui.components.ResultBanner
import com.dero.juststudykorean.ui.components.SelectedGroup
import com.dero.juststudykorean.ui.components.Stat
import com.dero.juststudykorean.ui.components.StatStrip
import com.dero.juststudykorean.ui.components.StickerButton
import com.dero.juststudykorean.ui.components.StickerColor
import com.dero.juststudykorean.ui.components.StickerSize
import com.dero.juststudykorean.ui.components.TypedResult
import com.dero.juststudykorean.ui.components.softBox
import com.dero.juststudykorean.ui.games.pieces.HangulKeyboard
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.Tokens

/** [onBack] null: opened from its icon, with the bar and without an arrow; Done starts it again. */
@Composable
fun GrammarLabScreen(pointKey: String?, onBack: (() -> Unit)?, onLibrary: () -> Unit, vm: GrammarLabViewModel = hiltViewModel()) {
    LaunchedEffect(pointKey) { if (vm.state.value.drills.isEmpty()) vm.open(vm.state.value.pointKey ?: pointKey) }
    val ui by vm.state.collectAsStateWithLifecycle()
    val system by vm.systemKeyboard.collectAsStateWithLifecycle()
    GrammarLabContent(
        ui, system, vm.aiReady(), onBack, onLibrary, vm::setPoint, vm::setLevel, vm::setSystemKeyboard, vm::type, { vm.check(it) },
        vm::next, vm::explainMore, vm::practiceMissed, onDone = onBack ?: vm::restart,
    )
}

private fun Drill.right() = when (this) { is Drill.Choose -> answer; is Drill.Produce -> answers.first(); is Drill.FillExample -> answers.first() }

@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().border(Tokens.Border, JustStudyTheme.colors.line, MaterialTheme.shapes.large)
        .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.large).padding(Tokens.Space4),
    verticalArrangement = Arrangement.spacedBy(Tokens.Space3),
) { content() }

/** Grammar Lab (design/beta.md 3): header (point, level), the drill, its result, the summary; the empty state. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GrammarLabContent(
    ui: GrammarLabUi,
    systemKeyboard: Boolean,
    aiReady: Boolean,
    onBack: (() -> Unit)?,
    onLibrary: () -> Unit,
    onPoint: (String?) -> Unit,
    onLevel: (Int) -> Unit,
    onSystemKeyboard: (Boolean) -> Unit,
    onType: (String) -> Unit,
    onCheck: (String) -> Unit,
    onNext: () -> Unit,
    onExplainMore: () -> Unit,
    onPracticeMissed: () -> Unit,
    onDone: () -> Unit = {},
) {
    val colors = JustStudyTheme.colors
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var picking by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).navigationBarsPadding().imePadding().nestedScroll(scroll.nestedScrollConnection)) {
        JsTopBar("Grammar Lab", "문법 연습", scroll, onMore = null, onBack = onBack, subtitle = "Make the forms yourself with your own verbs.")
        val pad = Modifier.padding(horizontal = Tokens.Space4)
        when {
            ui.loading -> LoadingState(modifier = pad)
            ui.points.isEmpty() || ui.empty && ui.pointKey == null -> EmptyState(
                Lucide.Dumbbell, "Nothing to practice yet", null,
                "Add grammar points with a Structure line (e.g. \"- A/V + 아서\") and some verbs to your notes.", pad,
                action = "Open Library", onAction = onLibrary, actionColor = StickerColor.Action,
            )
            else -> {
                val drill = ui.drill
                val typing = drill != null && drill !is Drill.Choose && ui.result == null
                // Produce and FillExample type with HangulKeys by default: one IME per drill.
                val ime = remember(ui.index, ui.drills) { HangulIme() }
                val scroll = rememberScrollState()
                // The result (and the AI's text when it comes) is at the end: bring it above Next.
                LaunchedEffect(ui.result) { if (ui.result != null) scroll.animateScrollTo(scroll.maxValue) }
                Column(Modifier.weight(1f).verticalScroll(scroll).then(pad), verticalArrangement = Arrangement.spacedBy(Tokens.Space3)) {
                    Card {
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp).border(Tokens.Border, colors.line, MaterialTheme.shapes.medium)
                                .clickable(role = Role.Button, onClickLabel = "Choose a grammar point") { picking = true }.padding(horizontal = Tokens.Space4, vertical = Tokens.Space3),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(ui.points.firstOrNull { it.key == ui.pointKey }?.pattern ?: "All grammar", Modifier.weight(1f), style = JustStudyTheme.korean.bodyBold, color = MaterialTheme.colorScheme.onSurface)
                            LucideIcon(Lucide.ChevronLeft, contentDescription = null, size = 20.dp, tint = colors.muted, modifier = Modifier.rotate(-90f))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Level", Modifier.width(56.dp), style = JustStudyTheme.korean.bodyBold, color = MaterialTheme.colorScheme.onSurface)
                            SelectedGroup(listOf("1", "2", "3"), ui.level - 1, { onLevel(it + 1) }, Modifier.weight(1f))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${ui.points.size} of your grammar points can be practiced here.", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = colors.muted)
                            Box(
                                Modifier.size(48.dp).clickable(role = Role.Switch) { onSystemKeyboard(!systemKeyboard) }
                                    .semantics { contentDescription = if (systemKeyboard) "Use the Hangul keys" else "Use the phone's keyboard" },
                                contentAlignment = Alignment.Center,
                            ) { LucideIcon(Lucide.Keyboard, contentDescription = null, tint = if (systemKeyboard) colors.brand else colors.control) }
                        }
                    }
                    when {
                        ui.done -> Summary(ui, onPracticeMissed, onDone)
                        drill != null -> Exercise(ui, drill, systemKeyboard, aiReady, onType, onCheck, onExplainMore)
                    }
                }
                if (drill != null && !ui.done) {
                    if (typing && !systemKeyboard) {
                        HangulKeyboard(
                            onJamo = { ime.input(it); onType(ime.text) }, onSpace = { ime.space(); onType(ime.text) }, onDelete = { ime.delete(); onType(ime.text) },
                            onCheck = { onCheck(ui.typed) }, checkEnabled = ui.typed.isNotBlank(), enabled = true,
                        )
                    }
                    if (ui.result != null || (typing && systemKeyboard)) Box(Modifier.fillMaxWidth().padding(Tokens.Space3)) {
                        when {
                            ui.result != null -> StickerButton("Next", onNext, Modifier.fillMaxWidth(), ko = "다음", color = StickerColor.Go, size = StickerSize.Large)
                            // With HangulKeys, their own Check key is the Check (no second button under them).
                            typing && systemKeyboard -> StickerButton("Check", { onCheck(ui.typed) }, Modifier.fillMaxWidth(), ko = "확인", color = StickerColor.Go, size = StickerSize.Large, enabled = ui.typed.isNotBlank())
                        }
                    }
                }
            }
        }
        // design/barra-media-luna.md 2: the bar's bubble rises over the controls; with the keyboard open the bar is behind it.
        if (onBack == null && !WindowInsets.isImeVisible) Spacer(Modifier.height(BarBubbleRise))
    }
    if (picking) {
        JsSheet(onDismiss = { picking = false }, title = "Grammar point", ko = "문법") {
            (listOf(null to "All grammar") + ui.points.map { it.key to pickerLabel(it) }).forEach { (key, label) ->
                Text(
                    label,
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { picking = false; onPoint(key) }.padding(horizontal = Tokens.Space6, vertical = Tokens.Space3),
                    style = if (key == ui.pointKey) JustStudyTheme.korean.bodyBold else MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun Exercise(ui: GrammarLabUi, drill: Drill, systemKeyboard: Boolean, aiReady: Boolean, onType: (String) -> Unit, onCheck: (String) -> Unit, onExplainMore: () -> Unit) {
    val colors = JustStudyTheme.colors
    val result = ui.result
    Card {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tokens.Space2)) {
            val meaning = ui.verbs[drill.verb]?.meaning?.lowercase()
            Text(drill.verb + (meaning?.let { " · $it" } ?: ""), Modifier.weight(1f, fill = false), style = JustStudyTheme.korean.bodyBold, color = MaterialTheme.colorScheme.onSurface)
            Pill(ui.patternOf(drill.pointKey, drill.ending), PillTone.Info)
        }
        if (drill is Drill.FillExample) {
            Text(drill.before + "____" + drill.after, style = JustStudyTheme.korean.koTitle.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
            drill.translation?.let { Text(it, fontSize = 14.sp, color = colors.muted) }
        }
        when (drill) {
            is Drill.Choose -> drill.options.forEachIndexed { i, option ->
                val state = when {
                    result == null -> OptionState.Open
                    option == drill.answer -> OptionState.Correct
                    option == result.given -> OptionState.Chosen
                    else -> OptionState.Other
                }
                QuizOption(i + 1, option, state, { if (result == null) onCheck(option) })
            }
            else -> if (result == null) {
                if (systemKeyboard) JsTextField(ui.typed, onType, placeholder = "Type the form", center = true, onDone = { onCheck(ui.typed) })
                else Text(ui.typed.ifEmpty { " " }, Modifier.fillMaxWidth().softBox().padding(Tokens.Space3), style = JustStudyTheme.korean.koPrompt, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
    if (result != null) {
        ResultBanner(if (result.correct) BannerTone.Correct else BannerTone.Wrong, if (result.correct) "Correct!" else "Not quite", ko = if (result.correct) "정답" else "오답")
        if (drill !is Drill.Choose) TypedResult(result.given, compareAnswer(result.given, drill.right(), korean = true), verdict = false)
        result.explanation?.let { Text(it, Modifier.fillMaxWidth().softBox().padding(Tokens.Space3), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface) }
        if (result.ai != null) {
            Column(Modifier.fillMaxWidth().softBox().padding(Tokens.Space3), verticalArrangement = Arrangement.spacedBy(Tokens.Space1)) {
                AiMark()
                Text(result.ai, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            }
        } else if (!result.correct && aiReady) {
            StickerButton("Explain more", onExplainMore, color = StickerColor.Gray, size = StickerSize.Small, enabled = !result.explaining)
        }
    }
}

@Composable
private fun Summary(ui: GrammarLabUi, onPracticeMissed: () -> Unit, onDone: () -> Unit) {
    val right = ui.answers.count { it.second }
    Card {
        StatStrip(listOf(Stat("Done", "${ui.answers.size}"), Stat("Correct", "$right"), Stat("Missed", "${ui.answers.size - right}")))
        ui.answers.groupBy { ui.patternOf(it.first.pointKey, it.first.ending) }.forEach { (pattern, list) ->
            Row {
                Text(pattern, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                Text("${list.count { it.second }}/${list.size}", style = JustStudyTheme.korean.bodyBold, color = MaterialTheme.colorScheme.onSurface)
            }
        }
        Spacer(Modifier.size(Tokens.Space1))
        if (right < ui.answers.size) StickerButton("Practice the ones I missed", onPracticeMissed, Modifier.fillMaxWidth(), color = StickerColor.Action)
        StickerButton("Done", onDone, Modifier.fillMaxWidth(), ko = "완료", color = StickerColor.Gray)
    }
}

private val QUESTION_START = Regex("^(what|which|how|when|why|who|where|is|are|does|do)\\b", RegexOption.IGNORE_CASE)

/**
 * "-어서/아서 · so, because"; a meaning that is a question is left out (beta round B-12): it ends in "?" or, as most
 * of the notes write them, starts like one ("What is the ending to…").
 */
internal fun pickerLabel(p: LabPoint): String {
    val m = p.meaning.trim()
    return if (m.endsWith("?") || QUESTION_START.containsMatchIn(m)) p.pattern else "${p.pattern} · ${p.meaning}"
}
