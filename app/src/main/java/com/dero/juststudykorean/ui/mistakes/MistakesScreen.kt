package com.dero.juststudykorean.ui.mistakes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dero.juststudykorean.ui.navigation.LocalPeeking
import com.dero.juststudykorean.korean.compareAnswer
import com.dero.juststudykorean.korean.mistakes.Mistake
import com.dero.juststudykorean.korean.mistakes.Pattern
import com.dero.juststudykorean.korean.mistakes.word
import com.dero.juststudykorean.ui.components.ButtonLook
import com.dero.juststudykorean.ui.components.EmptyState
import com.dero.juststudykorean.ui.components.JsTopBarScreen
import com.dero.juststudykorean.ui.components.LoadingState
import com.dero.juststudykorean.ui.components.Lucide
import com.dero.juststudykorean.ui.components.Pill
import com.dero.juststudykorean.ui.components.PillTone
import com.dero.juststudykorean.ui.components.SelectedGroup
import com.dero.juststudykorean.ui.components.StickerButton
import com.dero.juststudykorean.ui.components.TypedResult
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalKoreanTypography
import com.dero.juststudykorean.ui.theme.Tokens

private val HANGUL = Regex("[가-힣]")

@Composable
fun MistakesScreen(onGrammarLab: (String?) -> Unit, onDictation: (List<String>) -> Unit, onQuiz: (Long) -> Unit, vm: MistakesViewModel = hiltViewModel()) {
    val peeking = LocalPeeking.current
    LaunchedEffect(peeking) { if (!peeking || vm.state.value.loading) vm.setPeriod(vm.state.value.period) }
    val ui by vm.state.collectAsStateWithLifecycle()
    MistakesContent(
        ui, onPeriod = { vm.setPeriod(it) },
        onPractice = { p ->
            when (practiceOf(p.kind)) {
                Practice.GrammarLab -> onGrammarLab(vm.pointOf(p))
                Practice.Dictation -> onDictation(vm.dictationWords(p))
                Practice.Words -> vm.quizMe(p, onQuiz)
            }
        },
        onDeck = { vm.makeDeck(it) },
        onDictation = { onDictation(vm.dictationWords(it)) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MistakesContent(ui: MistakesUi, onPeriod: (Int) -> Unit, onPractice: (Pattern) -> Unit, onDeck: (Pattern) -> Unit, onDictation: (Pattern) -> Unit = {}) {
    val pad = Modifier.padding(horizontal = Tokens.Space4)
    JsTopBarScreen(
        "My Mistakes", "내 실수", onMore = null, onBack = null, subtitle = "Where you keep slipping, from every part of the app.", modifier = Modifier.navigationBarsPadding(),
        fixed = {
            SelectedGroup(listOf("7 days", "30 days", "All"), ui.period, onPeriod, pad.padding(bottom = Tokens.Space3))
            ui.message?.let { Pill(it, PillTone.Info, pad.padding(bottom = Tokens.Space3)) }
        },
    ) { top ->
        when {
            ui.loading -> LoadingState(modifier = pad.padding(top))
            ui.patterns.isEmpty() -> EmptyState(Lucide.NotebookPen, "No mistakes yet in this period.", null, "Do a quiz or a few games and come back.", pad.padding(top))
            else -> LazyColumn(Modifier.weight(1f), contentPadding = top + PaddingValues(start = Tokens.Space4, end = Tokens.Space4, bottom = Tokens.Space6), verticalArrangement = Arrangement.spacedBy(Tokens.Space3)) {
                items(ui.patterns, key = { it.kind }) { PatternCard(it, it.kind in ui.dictation, onPractice, onDictation, onDeck) }
            }
        }
    }
}

@Composable
private fun PatternCard(p: Pattern, dictation: Boolean, onPractice: (Pattern) -> Unit, onDictation: (Pattern) -> Unit, onDeck: (Pattern) -> Unit) {
    Column(
        Modifier.fillMaxWidth().border(Tokens.Border, JustStudyTheme.colors.line, MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.large).padding(Tokens.Space4),
        verticalArrangement = Arrangement.spacedBy(Tokens.Space3),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(p.label, Modifier.weight(1f), style = LocalKoreanTypography.current.bodyBold, color = MaterialTheme.colorScheme.onSurface)
            Pill("×${p.count}", PillTone.Wrong)
        }
        p.examples.forEach { Example(it) }
        if (practiceOf(p.kind) == Practice.Words) Row(horizontalArrangement = Arrangement.spacedBy(Tokens.Space3)) {
            StickerButton("Quiz me", { onPractice(p) }, ko = "퀴즈 하기", koreanOnly = true, look = ButtonLook.JellyRound)
            StickerButton("Make a deck", { onDeck(p) }, ko = "덱 만들기", koreanOnly = true, look = ButtonLook.JellyRound)
        }
        if (practiceOf(p.kind) == Practice.Words && dictation) StickerButton("Practice this", { onDictation(p) }, ko = "연습하기", koreanOnly = true, look = ButtonLook.Jelly)
        if (practiceOf(p.kind) != Practice.Words) StickerButton("Practice this", { onPractice(p) }, ko = "연습하기", koreanOnly = true, look = ButtonLook.Jelly)
    }
}

@Composable
private fun Example(m: Mistake) {
    val muted = JustStudyTheme.colors.muted
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        val korean = HANGUL.containsMatchIn(m.expected)
        m.word?.let { Text(it, Modifier.padding(bottom = Tokens.Space3), color = MaterialTheme.colorScheme.onSurface, fontSize = 24.sp, lineHeight = 28.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center) }
        m.given?.let { TypedResult(it, compareAnswer(it, m.expected, korean = korean), summary = korean) }
        Text("Expected: ${m.expected}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(m.source, style = MaterialTheme.typography.bodySmall, color = muted)
    }
}
