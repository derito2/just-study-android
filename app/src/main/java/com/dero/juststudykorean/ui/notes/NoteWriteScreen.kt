package com.dero.juststudykorean.ui.notes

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
import com.dero.juststudykorean.ui.components.JsTextField
import com.dero.juststudykorean.ui.components.JsTopBar
import com.dero.juststudykorean.ui.components.StickerButton
import com.dero.juststudykorean.ui.components.StickerColor
import com.dero.juststudykorean.ui.components.StickerSize
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.Tokens

@Composable
fun NoteWriteScreen(onBack: () -> Unit, onChecked: () -> Unit, vm: NoteWriteViewModel = hiltViewModel()) {
    val ui by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(ui.checked) { if (ui.checked) { vm.consumed(); onChecked() } }
    NoteWriteContent(ui, onBack, vm::setText, vm::check)
}

/** design/notes.md 3: Write a Note. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteWriteContent(ui: WriteUi, onBack: () -> Unit, onText: (String) -> Unit, onCheck: () -> Unit) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val muted = JustStudyTheme.colors.muted
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).navigationBarsPadding().imePadding().nestedScroll(scroll.nestedScrollConnection)) {
        JsTopBar("Write a Note", "노트 쓰기", null, null, scroll, onMore = null, onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = Tokens.Space4, end = Tokens.Space4, bottom = Tokens.Space4),
            verticalArrangement = Arrangement.spacedBy(Tokens.Space3),
        ) {
            JsTextField(
                ui.text, onText, Modifier.fillMaxWidth().testTag("note-text"), placeholder = "A word, a sentence or a grammar rule",
                style = JustStudyTheme.korean.koBody, lines = 4,
            )
            Text("You can add the meaning: 사과 = apple. Leave a blank line between notes (up to 10).", style = MaterialTheme.typography.bodySmall, color = muted)
            when {
                ui.tooMany -> Text("Up to 10 notes at a time.", style = MaterialTheme.typography.bodyMedium, color = JustStudyTheme.colors.wrong)
                ui.noKorean -> Text("Write the Korean you found.", style = MaterialTheme.typography.bodyMedium, color = JustStudyTheme.colors.wrong)
            }
            StickerButton(
                if (ui.busy) "Checking…" else "Check", onCheck, Modifier.fillMaxWidth().testTag("note-check"), ko = "확인",
                color = StickerColor.Go, size = StickerSize.Large, enabled = ui.canCheck,
            )
        }
    }
}
