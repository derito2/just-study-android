package com.dero.juststudykorean.ui.music

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dero.juststudykorean.korean.music.LyricLine
import com.dero.juststudykorean.korean.music.englishRanges
import com.dero.juststudykorean.ui.components.JsDialog
import com.dero.juststudykorean.ui.components.JsSheet
import com.dero.juststudykorean.ui.components.JsTextField
import com.dero.juststudykorean.ui.components.JsTopBar
import com.dero.juststudykorean.ui.components.LoadingState
import com.dero.juststudykorean.ui.components.StickerButton
import com.dero.juststudykorean.ui.components.StickerColor
import com.dero.juststudykorean.ui.components.StickerSize
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.Tokens

data class EditActions(
    val onBack: () -> Unit = {},
    val onTitle: (String) -> Unit = {},
    val onArtist: (String) -> Unit = {},
    val onAlbum: (String) -> Unit = {},
    val onLine: (Int, String) -> Unit = { _, _ -> },
    val onMerge: (Int) -> Unit = {},
    val onSplit: (Int) -> Unit = {},
    val onDelete: (Int) -> Unit = {},
    val onSave: () -> Unit = {},
)

@Composable
fun MusicEditScreen(songId: Long?, onBack: () -> Unit, onSaved: (Long) -> Unit, vm: MusicEditViewModel = hiltViewModel()) {
    LaunchedEffect(songId) { vm.load(songId) }
    val ui by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(ui.savedId) { ui.savedId?.let(onSaved) }
    var discard by remember { mutableStateOf(false) }
    val leave = { if (ui.dirty) discard = true else onBack() }
    BackHandler(onBack = leave)
    MusicEditContent(ui, EditActions(leave, vm::setTitle, vm::setArtist, vm::setAlbum, vm::setLine, vm::merge, vm::splitHere, vm::delete, vm::save))
    if (discard) {
        JsDialog(
            "Discard this song?", null, null, { discard = false },
            confirm = { m -> StickerButton("Discard", { discard = false; onBack() }, m, color = StickerColor.Danger) },
            dismiss = { m -> StickerButton("Keep Editing", { discard = false }, m, color = StickerColor.Gray) },
        )
    }
}

/** design/music.md 3.2: title, artist and album; the lines (tap to edit, Enter splits, hold for the sheet); Save. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MusicEditContent(ui: EditUi, a: EditActions) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var editing by rememberSaveable { mutableStateOf<Int?>(null) }
    var sheet by remember { mutableStateOf<Int?>(null) }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).navigationBarsPadding().imePadding().nestedScroll(scroll.nestedScrollConnection)) {
        JsTopBar("Check the Lyrics", "가사 확인", null, null, scroll, onMore = null, onBack = a.onBack)
        if (ui.loading) { LoadingState(modifier = Modifier.padding(horizontal = Tokens.Space4)); return@Column }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = Tokens.Space4, end = Tokens.Space4, bottom = Tokens.Space4)) {
            item(key = "fields") {
                Column(Modifier.padding(bottom = Tokens.Space4), verticalArrangement = Arrangement.spacedBy(Tokens.Space3)) {
                    JsTextField(ui.title, a.onTitle, Modifier.fillMaxWidth(), placeholder = "Title")
                    JsTextField(ui.artist, a.onArtist, Modifier.fillMaxWidth(), placeholder = "Artist (optional)")
                    JsTextField(ui.album, a.onAlbum, Modifier.fillMaxWidth(), placeholder = "Album (optional)")
                }
            }
            itemsIndexed(ui.lines) { i, line ->
                if (line.stanzaBreak) Spacer(Modifier.height(16.dp))
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).combinedClickable(onClick = { editing = i }, onLongClick = { sheet = i }),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${i + 1}", Modifier.width(32.dp), fontSize = 12.sp, color = JustStudyTheme.colors.muted)
                    if (editing == i) LineField(line.text) { a.onLine(i, it) } else LyricText(line)
                }
            }
        }
        StickerButton(
            "Save", a.onSave, Modifier.fillMaxWidth().padding(Tokens.Space4), ko = "저장",
            color = StickerColor.Go, size = StickerSize.Large, enabled = ui.canSave,
        )
    }
    sheet?.let { i ->
        JsSheet({ sheet = null }) {
            if (i + 1 < ui.lines.size) SheetAction("Merge with Next") { sheet = null; editing = null; a.onMerge(i) }
            SheetAction("Split Here") { sheet = null; editing = null; a.onSplit(i) }
            SheetAction("Delete Line") { sheet = null; editing = null; a.onDelete(i) }
        }
    }
}

/** The line in `font-hangul` 16 sp, its English parts in italics. */
@Composable
private fun LyricText(line: LyricLine) {
    val text = buildAnnotatedString {
        append(line.text)
        englishRanges(line.text).forEach { addStyle(SpanStyle(fontStyle = FontStyle.Italic), it.first, it.last + 1) }
    }
    Text(text, style = JustStudyTheme.korean.koBody.copy(fontSize = 16.sp), color = MaterialTheme.colorScheme.onSurface)
}

@Composable
private fun LineField(value: String, onChange: (String) -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    BasicTextField(
        value, onChange, Modifier.fillMaxWidth().focusRequester(focus),
        textStyle = JustStudyTheme.korean.koBody.copy(fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(JustStudyTheme.colors.brand),
    )
}

@Composable
private fun SheetAction(text: String, onClick: () -> Unit) {
    Text(
        text,
        Modifier.fillMaxWidth().heightIn(min = 56.dp).combinedClickable(onClick = onClick).padding(horizontal = Tokens.Space6, vertical = Tokens.Space4),
        style = JustStudyTheme.korean.bodyBold, color = MaterialTheme.colorScheme.onSurface,
    )
}
