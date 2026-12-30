package com.dero.juststudykorean.ui.notes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dero.juststudykorean.korean.notes.NoteKind
import com.dero.juststudykorean.korean.notes.NoteTemplate
import com.dero.juststudykorean.korean.notes.hasHangul
import com.dero.juststudykorean.ui.components.ButtonLook
import com.dero.juststudykorean.ui.components.AiMark
import com.dero.juststudykorean.ui.components.BannerTone
import com.dero.juststudykorean.ui.components.JsCheckbox
import com.dero.juststudykorean.ui.components.JsDialog
import com.dero.juststudykorean.ui.components.JsTextField
import com.dero.juststudykorean.ui.components.JsTopBarScreen
import com.dero.juststudykorean.ui.components.LoadingState
import com.dero.juststudykorean.ui.components.Lucide
import com.dero.juststudykorean.ui.components.LucideIcon
import com.dero.juststudykorean.ui.components.Pill
import com.dero.juststudykorean.ui.components.PillTone
import com.dero.juststudykorean.ui.components.ResultBanner
import com.dero.juststudykorean.ui.components.SelectedGroup
import com.dero.juststudykorean.ui.components.StickerButton
import com.dero.juststudykorean.ui.components.StickerColor
import com.dero.juststudykorean.ui.components.StickerSize
import com.dero.juststudykorean.ui.components.displayName
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.Tokens

data class SuggestActions(
    val onBack: () -> Unit = {},
    /** Back to Write a Note, with the text. */
    val onWrite: () -> Unit = {},
    val onKind: (Int, NoteKind) -> Unit = { _, _ -> },
    val onChange: (Int, (NoteItem) -> NoteItem) -> Unit = { _, _ -> },
    val onRemove: (Int) -> Unit = {},
    /** Keep or Edit (clear = false) and ✕ (clear = true) on one of Nano's fields. */
    val onDecide: (Int, AiField, Boolean) -> Unit = { _, _, _ -> },
    val onOpen: (Long) -> Unit = {},
    val onAdd: () -> Unit = {},
    val onDiscard: () -> Unit = {},
)

@Composable
fun NoteSuggestScreen(onBack: () -> Unit, onWrite: () -> Unit, onOpen: (Long) -> Unit, vm: NoteSuggestViewModel = hiltViewModel()) {
    val ui by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(ui.done) { if (ui.done) onBack() }
    NoteSuggestContent(ui, SuggestActions(onBack, { vm.toWrite(); onWrite() }, { i, k -> vm.setKind(i, k) }, vm::update, vm::remove, vm::decide, onOpen, vm::add, vm::discard))
}

/** design/notes.md 4.1: where each kind shows up. */
private fun destinations(kind: NoteKind) = when (kind) {
    NoteKind.Word -> listOf("Flashcards · Notes", "Games", "Quiz")
    NoteKind.Sentence -> listOf("Flashcards · Notes", "Games", "Listening Lab")
    NoteKind.Grammar -> listOf("Grammar", "Grammar Lab", "Quiz")
}

/** design/notes.md 4: Where It Goes. One Card per note; Add takes the Ready ones (Add 3 of 4). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteSuggestContent(ui: SuggestUi, a: SuggestActions) {
    var discarding by remember { mutableStateOf(false) }
    var template by remember { mutableStateOf<NoteItem?>(null) }
    val discard = { if (ui.asks) discarding = true else a.onDiscard() }
    val back = when { ui.saving -> a.onBack; ui.editing -> discard; else -> a.onWrite }
    BackHandler(onBack = back)
    val ready = ui.items.count { it.status == ItemStatus.Ready }
    val several = ui.items.size > 1
    JsTopBarScreen("Where It Goes", "어디에 넣을까요", onMore = null, onBack = back, modifier = Modifier.navigationBarsPadding().imePadding()) { top ->
        LazyColumn(
            Modifier.weight(1f), contentPadding = top + PaddingValues(start = Tokens.Space4, end = Tokens.Space4, bottom = Tokens.Space4),
            verticalArrangement = Arrangement.spacedBy(Tokens.Space3),
        ) {
            itemsIndexed(ui.items) { i, item ->
                NoteCard(item, if (several) "Note ${i + 1} of ${ui.items.size}" else null, i, a) { template = item }
            }
        }
        Column(Modifier.padding(Tokens.Space4), verticalArrangement = Arrangement.spacedBy(Tokens.Space2)) {
            val anyway = !several && ui.items.singleOrNull()?.let { it.existing != null && it.kind != NoteKind.Grammar } == true
            val label = when {
                ui.editing -> "Save"
                several -> "Add $ready of ${ui.items.size}"
                anyway -> "Add Anyway"
                else -> "Add"
            }
            if (ui.saving) LoadingState("Updating your notes…")
            ui.error?.let { Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodyMedium, color = JustStudyTheme.colors.wrong) }
            StickerButton(label, a.onAdd, Modifier.fillMaxWidth().testTag("note-add"), color = StickerColor.Go, size = StickerSize.Large, enabled = ready > 0 && !ui.saving, ko = when { ui.editing -> "저장"; several -> "추가 $ready/${ui.items.size}"; anyway -> "그래도 추가"; else -> "추가" }, koreanOnly = true, look = ButtonLook.JellyRound)
            StickerButton("Discard", discard, Modifier.fillMaxWidth(), enabled = !ui.saving, color = StickerColor.Gray, look = ButtonLook.Soft)
        }
    }
    if (discarding) {
        JsDialog(
            "Discard this note?", null, null, { discarding = false },
            confirm = { m -> StickerButton("Discard", { discarding = false; a.onDiscard() }, m, color = StickerColor.Danger, look = ButtonLook.Soft) },
            dismiss = { m -> StickerButton("Keep Editing", { discarding = false }, m, color = StickerColor.Gray, look = ButtonLook.Soft) },
        )
    }
    template?.let { item ->
        JsDialog("See as notes", null, null, { template = null }, confirm = { m -> StickerButton("Close", { template = null }, m, color = StickerColor.Gray, look = ButtonLook.Soft) }, dismiss = {}) {
            Text(NoteTemplate.render(item.entry()).joinToString("\n"), style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun NoteCard(item: NoteItem, heading: String?, i: Int, a: SuggestActions, onTemplate: () -> Unit) {
    val c = JustStudyTheme.colors
    fun set(f: (NoteItem) -> NoteItem) = a.onChange(i, f)
    Column(
        Modifier.fillMaxWidth().border(Tokens.Border, c.line, MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.large).padding(Tokens.Space4),
        verticalArrangement = Arrangement.spacedBy(Tokens.Space3),
    ) {
        if (heading != null) Row(verticalAlignment = Alignment.CenterVertically) {
            Text(heading, Modifier.weight(1f), style = JustStudyTheme.korean.bodyBold, color = MaterialTheme.colorScheme.onSurface)
            val s = item.status
            Pill(s.label, when (s) { ItemStatus.Ready -> PillTone.Correct; ItemStatus.NeedsYou -> PillTone.Neutral; ItemStatus.InGrammar -> PillTone.Wrong })
            Box(Modifier.size(48.dp).clickable(role = Role.Button, onClickLabel = "Remove from this batch") { a.onRemove(i) }, Alignment.Center) {
                LucideIcon(Lucide.X, "Remove", tint = c.control)
            }
        }
        SelectedGroup(NoteKind.entries.map { it.name }, item.kind.ordinal, { a.onKind(i, NoteKind.entries[it]) }, Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(Tokens.Space2)) { destinations(item.kind).forEach { Pill(it, PillTone.Neutral) } }
        item.existing?.let { e ->
            val inGrammar = item.kind == NoteKind.Grammar
            ResultBanner(
                BannerTone.Neutral, "Already in ${if (inGrammar) "Grammar" else "your notes"}: ${displayName(e.filename, 28)} · p. ${e.page}", Modifier.fillMaxWidth(),
                action = { StickerButton("Open", { a.onOpen(e.documentId) }, size = StickerSize.Small, color = StickerColor.Gray, look = ButtonLook.Soft) },
            )
        }
        val g = item.kind == NoteKind.Grammar
        Field(if (g) "Pattern" else "Korean", item.korean, korean = true) { v -> set { it.copy(korean = v) } }
        if (!hasHangul(item.korean)) Text("Write the Korean you found.", style = MaterialTheme.typography.bodyMedium, color = c.wrong)
        if (item.thinking) LoadingState("Thinking…")
        if (item.aiOff) Text("GNano isn't available right now. Fill in the meaning yourself.", style = MaterialTheme.typography.bodyMedium, color = c.muted)
        val meaning = if (item.kind == NoteKind.Sentence) "Translation" else "Meaning"
        if (AiField.Meaning in item.ai) Proposed(meaning, item.meaning, { a.onDecide(i, AiField.Meaning, false) }, { a.onDecide(i, AiField.Meaning, true) })
        else Field(meaning, item.meaning) { v -> set { it.copy(meaning = v) } }
        if (!g && AiField.Context in item.ai) Proposed("Context (optional)", item.context, { a.onDecide(i, AiField.Context, false) }, { a.onDecide(i, AiField.Context, true) })
        else if (!g) Field("Context (optional)", item.context) { v -> set { it.copy(context = v) } }
        if (g) Field("Structure (optional)", item.structure, lines = 3, placeholder = "- A/V + 아서") { v -> set { it.copy(structure = v) } }
        if (g && AiField.Explanation in item.ai) Proposed("Explanation", item.explanation, { a.onDecide(i, AiField.Explanation, false) }, { a.onDecide(i, AiField.Explanation, true) })
        else if (g) Field("Explanation", item.explanation, lines = 3) { v -> set { it.copy(explanation = v) } }
        if (item.kind != NoteKind.Sentence) Examples(item) { f -> set(f) }
        if (!g) Field("Note (optional)", item.note) { v -> set { it.copy(note = v) } }
        item.needs?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = c.wrong) }
        Text(
            "See as notes", Modifier.clickable(role = Role.Button, onClick = onTemplate).padding(vertical = Tokens.Space2),
            style = JustStudyTheme.korean.bodyBold, color = c.go,
        )
    }
}

/**
 * design/notes.md 4.2: Nano's proposal, with AiMark, Keep (✓), Edit (pencil) and ✕. Keep and Edit make it yours: the
 * field then shows as a normal one (Edit leaves it there to change).
 */
@Composable
private fun Proposed(label: String, value: String, onKeep: () -> Unit, onClear: () -> Unit) {
    val c = JustStudyTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(Tokens.Space1)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tokens.Space2)) {
            Text(label, style = JustStudyTheme.korean.bodyBold, color = MaterialTheme.colorScheme.onSurface)
            AiMark()
        }
        Text(
            value, Modifier.fillMaxWidth().border(Tokens.Border, c.line, MaterialTheme.shapes.medium).padding(Tokens.Space3),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Tokens.Space2)) {
            StickerButton("Keep", onKeep, size = StickerSize.Small, color = StickerColor.Go, icon = Lucide.Check, look = ButtonLook.Soft)
            StickerButton("Edit", onKeep, size = StickerSize.Small, color = StickerColor.Gray, icon = Lucide.SquarePen, look = ButtonLook.Soft)
            StickerButton("Clear", onClear, size = StickerSize.Small, color = StickerColor.Gray, icon = Lucide.X, look = ButtonLook.Soft)
        }
    }
}

@Composable
private fun Field(label: String, value: String, korean: Boolean = false, lines: Int = 1, placeholder: String? = null, onChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Tokens.Space1)) {
        Text(label, style = JustStudyTheme.korean.bodyBold, color = MaterialTheme.colorScheme.onSurface)
        JsTextField(
            value, onChange, Modifier.fillMaxWidth(), placeholder = placeholder,
            style = if (korean) JustStudyTheme.korean.koBody else MaterialTheme.typography.bodyMedium, lines = lines,
        )
    }
}

/** design/notes.md 4.2: From your notes (each with its origin, unticked) and your own; Nano never writes Korean. */
@Composable
private fun Examples(item: NoteItem, set: ((NoteItem) -> NoteItem) -> Unit) {
    val c = JustStudyTheme.colors
    Text("Examples", style = JustStudyTheme.korean.bodyBold, color = MaterialTheme.colorScheme.onSurface)
    if (item.fromNotes.isNotEmpty()) Text("From your notes", style = MaterialTheme.typography.bodySmall, color = c.muted)
    item.fromNotes.forEachIndexed { j, ex ->
        val on = j in item.picked
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Checkbox) { set { it.copy(picked = if (on) it.picked - j else it.picked + j) } }.padding(vertical = Tokens.Space1),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            JsCheckbox(on)
            Spacer(Modifier.width(Tokens.Space3))
            Column {
                Text(ex.sentence, style = JustStudyTheme.korean.koBody, color = MaterialTheme.colorScheme.onSurface)
                Text("${displayName(ex.filename, 28)} · p. ${ex.page}", style = MaterialTheme.typography.bodySmall, color = c.muted)
            }
        }
    }
    Field("+ Write an example", item.own, korean = true, lines = 2, placeholder = "한국어 = English") { v -> set { it.copy(own = v) } }
}
