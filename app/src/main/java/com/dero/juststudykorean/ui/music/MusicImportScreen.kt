package com.dero.juststudykorean.ui.music

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dero.juststudykorean.ui.components.BannerTone
import com.dero.juststudykorean.ui.components.JsTextField
import com.dero.juststudykorean.ui.components.JsTopBar
import com.dero.juststudykorean.ui.components.LoadingState
import com.dero.juststudykorean.ui.components.ResultBanner
import com.dero.juststudykorean.ui.components.StickerButton
import com.dero.juststudykorean.ui.components.StickerColor
import com.dero.juststudykorean.ui.components.StickerSize
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.Tokens

data class ImportActions(
    val onBack: () -> Unit = {},
    val onPaste: () -> Unit = {},
    val onTxt: () -> Unit = {},
    val onPdf: () -> Unit = {},
    val onText: (String) -> Unit = {},
    val onContinue: () -> Unit = {},
    val onTryAgain: () -> Unit = {},
)

@Composable
fun MusicImportScreen(onBack: () -> Unit, onReady: () -> Unit, vm: MusicImportViewModel = hiltViewModel()) {
    val ui by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(ui.ready) { if (ui.ready) { vm.consumed(); onReady() } }
    LaunchedEffect(ui.done) { if (ui.done) { vm.consumed(); onBack() } } // several files: back to My Songs and its banner
    val txt = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> -> vm.txt(uris) }
    val pdf = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> -> vm.pdf(uris) }
    MusicImportContent(
        ui,
        ImportActions(onBack, vm::startPaste, { txt.launch(arrayOf("text/plain")) }, { pdf.launch(arrayOf("application/pdf")) }, vm::setText, { vm.paste(ui.text) }, vm::tryAgain),
    )
}

/** design/music.md 3.1: Paste Lyrics, Pick a .txt File and Pick a PDF; Paste opens its field; errors in a `wrong` banner. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicImportContent(ui: ImportUi, a: ImportActions) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).navigationBarsPadding().imePadding().nestedScroll(scroll.nestedScrollConnection)) {
        JsTopBar("Add a Song", "노래 추가", null, null, scroll, onMore = null, onBack = a.onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = Tokens.Space4, end = Tokens.Space4, bottom = Tokens.Space4),
            verticalArrangement = Arrangement.spacedBy(Tokens.Space3),
        ) {
            val error = if (ui.tooMany) "Pick up to $MAX_PICK files." else ui.error?.message()
            when {
                ui.busy -> ui.progress?.let { (i, n) -> LoadingState("Reading $i of $n…", Modifier, delayMs = 0, progress = (i - 1f) / n) } ?: LoadingState("Reading…")
                error != null -> ResultBanner(
                    BannerTone.Wrong, error, Modifier.fillMaxWidth(),
                    action = { StickerButton("Try again", a.onTryAgain, size = StickerSize.Small, color = StickerColor.Gray) },
                )
                ui.pasting -> {
                    JsTextField(ui.text, a.onText, Modifier.fillMaxWidth().testTag("music-paste"), placeholder = "Paste the lyrics here", style = JustStudyTheme.korean.koBody, lines = 8)
                    StickerButton("Continue", a.onContinue, Modifier.fillMaxWidth(), ko = "계속", color = StickerColor.Go, size = StickerSize.Large, enabled = ui.text.isNotBlank())
                }
                else -> {
                    // No icons on these buttons: with one, StickerButton shows only the icon.
                    StickerButton("Paste Lyrics", a.onPaste, Modifier.fillMaxWidth().testTag("music-import-paste"), ko = "가사 붙여넣기")
                    StickerButton("Pick a .txt File", a.onTxt, Modifier.fillMaxWidth().testTag("music-import-txt"), color = StickerColor.Gray)
                    StickerButton("Pick a PDF", a.onPdf, Modifier.fillMaxWidth().testTag("music-import-pdf"), color = StickerColor.Gray)
                    Text("Only text PDFs (no scans). Nothing is searched online.", style = MaterialTheme.typography.bodySmall, color = JustStudyTheme.colors.muted)
                }
            }
        }
    }
}
