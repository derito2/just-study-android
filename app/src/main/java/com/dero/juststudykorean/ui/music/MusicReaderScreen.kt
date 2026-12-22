package com.dero.juststudykorean.ui.music

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dero.juststudykorean.data.db.SongLinesEntity
import com.dero.juststudykorean.korean.music.englishRanges
import com.dero.juststudykorean.korean.reader.tokens
import com.dero.juststudykorean.ui.components.ButtonLook
import com.dero.juststudykorean.ui.components.JsDialog
import com.dero.juststudykorean.ui.components.JsSheet
import com.dero.juststudykorean.ui.components.JsSnackbarHost
import com.dero.juststudykorean.ui.components.JsTextField
import androidx.compose.material3.SnackbarHostState
import com.dero.juststudykorean.ui.components.JsTopBarScreen
import com.dero.juststudykorean.ui.components.LoadingState
import com.dero.juststudykorean.ui.components.Lucide
import com.dero.juststudykorean.ui.components.LucideIcon
import com.dero.juststudykorean.ui.components.Pill
import com.dero.juststudykorean.ui.components.PillTone
import com.dero.juststudykorean.ui.reader.GlossSheet
import com.dero.juststudykorean.ui.reader.ReaderUi
import com.dero.juststudykorean.ui.reader.SheetActions
import com.dero.juststudykorean.ui.reader.word
import com.dero.juststudykorean.ui.components.StickerButton
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.Tokens

data class ReaderActions(
    val onBack: () -> Unit = {},
    val onFont: (Int) -> Unit = {},
    val onWord: (String, Int) -> Unit = { _, _ -> },
    val onLongPress: (Int) -> Unit = {},
    val onTapLine: (Int) -> Unit = {},
    val onClear: () -> Unit = {},
    /** The analysis sheet (design/music.md 5); null hides Analyze. */
    val onAnalyze: (() -> Unit)? = null,
)

@Composable
fun MusicReaderScreen(songId: Long, onBack: () -> Unit, onSettings: () -> Unit, vm: MusicReaderViewModel = hiltViewModel()) {
    LaunchedEffect(songId) { vm.open(songId) }
    val ui by vm.state.collectAsStateWithLifecycle()
    var wordLine by remember { mutableIntStateOf(0) }
    MusicReaderContent(ui, ReaderActions(onBack, { vm.font(it) }, { w, line -> wordLine = line; vm.tapWord(w) }, vm::longPress, vm::tapLine, vm::clearSelection, vm::analyze))
    val gloss = ui.gloss
    if (gloss != null) {
        val sheet = SheetActions(vm::closeSheet, { vm.speakWord() }, { vm.chooseDeck() }, { vm.addTo(it) }, {}, {}, {})
        JsSheet(vm::closeSheet) {
            GlossSheet(ReaderUi(loading = false, gloss = gloss, decks = ui.decks, added = ui.added), sheet)
            if (ui.decks == null) StickerButton(
                "Analyze this Word", { vm.analyzeWord(gloss.word(), wordLine) }, Modifier.padding(start = Tokens.Space6, top = Tokens.Space3), look = ButtonLook.JellyRound,
            )
        }
    }
    ui.analysis?.let { an ->
        JsSheet(vm::closeAnalysis, title = "Analyze", ko = "분석") {
            AnalysisSheet(an, AnalysisActions(vm::setTab, vm::setContext, vm::cancel, vm::retry, onSettings, vm::saveYours, { w, b, m -> vm.startSave(w, b, m) }))
        }
    }
    ui.saveWord?.let { SaveWordDialog(it, vm::setSaveKorean, vm::setSaveMeaning, vm::cancelSave) { vm.confirmSave() } }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(ui.saved) { ui.saved?.let { snackbar.showSnackbar(it); vm.savedShown() } }
    Box(Modifier.fillMaxSize().navigationBarsPadding(), Alignment.BottomCenter) { JsSnackbarHost(snackbar) }
}

/** design/music.md 6.1: Save to Your Cards. Korean in Hangul only; the meaning to check. Nothing is saved without Save. */
@Composable
internal fun SaveWordDialog(s: SaveWordUi, onKorean: (String) -> Unit, onMeaning: (String) -> Unit, onCancel: () -> Unit, onSave: () -> Unit) {
    JsDialog(
        "Save to Your Cards", null, null, onCancel,
        confirm = { m ->
            if (s.already) Text("Already in your cards.", m, style = MaterialTheme.typography.bodyMedium, color = JustStudyTheme.colors.muted)
            else StickerButton("Save", onSave, m, color = com.dero.juststudykorean.ui.components.StickerColor.Go, enabled = s.korean.isNotBlank() && s.meaning.isNotBlank(), ko = "저장", koreanOnly = true, look = ButtonLook.JellyRound)
        },
        dismiss = { m -> StickerButton("Cancel", onCancel, m, color = com.dero.juststudykorean.ui.components.StickerColor.Gray, ko = "취소", koreanOnly = true, look = ButtonLook.Soft) },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Tokens.Space2)) {
            JsTextField(s.korean, onKorean, Modifier.fillMaxWidth(), placeholder = "Korean", style = JustStudyTheme.korean.koBody)
            Text("Check it. Once saved, it's yours.", fontSize = 12.sp, color = JustStudyTheme.colors.muted)
            JsTextField(s.meaning, onMeaning, Modifier.fillMaxWidth(), placeholder = "Meaning")
        }
    }
}

/** design/music.md 4: the control bar (or the selection bar) over the lines. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicReaderContent(ui: MusicReaderUi, a: ReaderActions) {
    val c = JustStudyTheme.colors
    val sel = ui.selection
    JsTopBarScreen(
        ui.title, "", onMore = null, onBack = a.onBack, subtitle = ui.artist, modifier = Modifier.navigationBarsPadding(),
        fixed = {
            if (!ui.loading) {
                Row(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = Tokens.Space2), verticalAlignment = Alignment.CenterVertically) {
                    if (sel == null) {
                        IconBox(Lucide.AArrowDown, "Smaller text") { a.onFont(-1) }
                        IconBox(Lucide.AArrowUp, "Larger text") { a.onFont(+1) }
                        Spacer(Modifier.weight(1f))
                        Text("${ui.progress.reviewed} of ${ui.progress.total} reviewed", Modifier.padding(end = Tokens.Space2), fontSize = 12.sp, color = c.muted)
                    } else {
                        val n = sel.last - sel.first + 1
                        Text("$n ${if (n == 1) "line" else "lines"} selected", Modifier.weight(1f).padding(start = Tokens.Space2), style = JustStudyTheme.korean.bodyBold, color = MaterialTheme.colorScheme.onSurface)
                        a.onAnalyze?.let { StickerButton("Analyze", it, color = com.dero.juststudykorean.ui.components.StickerColor.Go, ko = "분석", koreanOnly = true, look = ButtonLook.JellyRound) }
                        IconBox(Lucide.X, "Clear selection", a.onClear)
                    }
                }
                if (ui.tooMany) Pill("Up to 4 lines at a time.", PillTone.Warn, Modifier.padding(horizontal = Tokens.Space4))
            }
        },
    ) { top ->
        if (ui.loading) { LoadingState(modifier = Modifier.padding(top).padding(horizontal = Tokens.Space4)); return@JsTopBarScreen }
        LazyColumn(Modifier.weight(1f), contentPadding = top + PaddingValues(start = Tokens.Space2, end = Tokens.Space4, bottom = Tokens.Space6)) {
            itemsIndexed(ui.lines, key = { _, l -> l.id }) { i, line ->
                if (line.stanzaBreak) Spacer(Modifier.height(16.dp))
                LyricRow(line, ui.fontSize, selected = sel != null && i in sel, selecting = sel != null, a, i)
            }
        }
    }
}

@Composable
private fun IconBox(icon: Lucide, label: String, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).clickable(onClickLabel = label, onClick = onClick), Alignment.Center) { LucideIcon(icon, label, tint = JustStudyTheme.colors.control) }
}

/**
 * One line: the 24 dp check slot, the line (one Text, each Korean word a link as in the Reader, English in italics) and
 * your translation under it. While lines are selected a tap changes the selection instead of opening a word.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LyricRow(line: SongLinesEntity, fontSize: Int, selected: Boolean, selecting: Boolean, a: ReaderActions, i: Int) {
    val c = JustStudyTheme.colors
    val text = remember(line.text, selecting, c.tint) {
        buildAnnotatedString {
            append(line.text)
            englishRanges(line.text).forEach { addStyle(SpanStyle(fontStyle = FontStyle.Italic), it.first, it.last + 1) }
            if (!selecting) {
                val styles = TextLinkStyles(pressedStyle = SpanStyle(background = c.tint))
                for (t in tokens(line.text)) addLink(LinkAnnotation.Clickable(t.text, styles) { a.onWord(t.text, i) }, t.start, t.end)
            }
        }
    }
    Row(
        Modifier.fillMaxWidth()
            .then(if (selected) Modifier.background(c.tint, MaterialTheme.shapes.medium).border(2.dp, c.tintBorder, MaterialTheme.shapes.medium) else Modifier)
            .combinedClickable(onClick = { a.onTapLine(i) }, onLongClick = { a.onLongPress(i) })
            .semantics { onLongClick("Select line") { a.onLongPress(i); true } }
            .padding(vertical = Tokens.Space1),
        verticalAlignment = Alignment.Top,
    ) {
        Box(Modifier.width(24.dp).height((fontSize * 1.5f).dp), Alignment.Center) {
            if (line.reviewedAt != null) LucideIcon(Lucide.Check, "Reviewed", size = 16.dp, tint = c.correctInk)
        }
        Spacer(Modifier.width(Tokens.Space2))
        Column(Modifier.weight(1f)) {
            Text(text, style = JustStudyTheme.korean.koBody.copy(fontSize = fontSize.sp, lineHeight = (fontSize * 1.5f).sp, color = MaterialTheme.colorScheme.onSurface))
            line.userTranslation?.let { Text(it, fontSize = 14.sp, color = c.muted) }
        }
    }
}
