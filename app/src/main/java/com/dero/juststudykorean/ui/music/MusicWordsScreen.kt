package com.dero.juststudykorean.ui.music

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dero.juststudykorean.data.db.SongWord
import com.dero.juststudykorean.ui.components.EmptyState
import com.dero.juststudykorean.ui.components.JsDialog
import com.dero.juststudykorean.ui.components.JsSnackbarHost
import com.dero.juststudykorean.ui.components.JsTopBar
import com.dero.juststudykorean.ui.components.LoadingState
import com.dero.juststudykorean.ui.components.Lucide
import com.dero.juststudykorean.ui.components.StickerButton
import com.dero.juststudykorean.ui.components.StickerColor
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.Tokens

@Composable
fun MusicWordsScreen(onBack: () -> Unit, onStudy: (Long) -> Unit, vm: MusicWordsViewModel = hiltViewModel()) {
    LaunchedEffect(Unit) { vm.load() }
    val ui by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(ui.undo) {
        if (ui.undo != null) {
            val r = snackbar.showSnackbar("Removed from Song Words.", "Undo", duration = SnackbarDuration.Short)
            if (r == SnackbarResult.ActionPerformed) vm.undo() else vm.undoShown()
        }
    }
    Box {
        MusicWordsContent(ui, onBack, onStudy, vm::remove)
        JsSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
}

/** design/music.md 6.2: Study Song Words, then one 56 dp row per word; hold one to remove it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicWordsContent(ui: MusicWordsUi, onBack: () -> Unit, onStudy: (Long) -> Unit, onRemove: (Long) -> Unit) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val pad = Modifier.padding(horizontal = Tokens.Space4)
    var removing by remember { mutableStateOf<SongWord?>(null) }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).navigationBarsPadding().nestedScroll(scroll.nestedScrollConnection)) {
        JsTopBar("Song Words", "노래 단어", scroll, onMore = null, onBack = onBack, subtitle = "Words you saved from your songs.")
        when {
            ui.loading -> LoadingState(modifier = pad)
            ui.words.isEmpty() -> EmptyState(Lucide.Bookmark, "No song words yet", null, "Analyze a line and save the words you want to keep.", pad)
            else -> {
                StickerButton("Study Song Words", { ui.deckId?.let(onStudy) }, pad, color = StickerColor.Go, enabled = ui.deckId != null)
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(Tokens.Space4)) {
                    items(ui.words, key = { it.cardId }) { w -> WordRow(w) { removing = w } }
                }
            }
        }
    }
    removing?.let { w ->
        JsDialog(
            "Remove from Song Words?", null, "Its card leaves your deck Songs.", { removing = null },
            confirm = { m -> StickerButton("Remove", { removing = null; onRemove(w.cardId) }, m, color = StickerColor.Danger) },
            dismiss = { m -> StickerButton("Cancel", { removing = null }, m, color = StickerColor.Gray) },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WordRow(w: SongWord, onLongPress: () -> Unit) {
    val muted = JustStudyTheme.colors.muted
    Column(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).combinedClickable(onClick = {}, onLongClick = onLongPress)
            .semantics { onLongClick("Remove from Song Words") { onLongPress(); true } }.padding(vertical = Tokens.Space2),
    ) {
        Text(w.korean, style = JustStudyTheme.korean.bodyBold, color = MaterialTheme.colorScheme.onSurface)
        Text(w.meaning, style = MaterialTheme.typography.bodyMedium, color = muted)
        Text("from ${w.songTitle ?: "(deleted song)"}", fontSize = 12.sp, color = muted)
    }
}
