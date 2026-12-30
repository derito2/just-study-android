package com.dero.juststudykorean.ui.notes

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dero.juststudykorean.ui.navigation.LocalPeeking
import com.dero.juststudykorean.korean.notes.NoteEntry
import com.dero.juststudykorean.ui.components.ButtonLook
import com.dero.juststudykorean.ui.components.BarBubbleRise
import com.dero.juststudykorean.ui.components.EmptyState
import com.dero.juststudykorean.ui.components.JsCheckbox
import com.dero.juststudykorean.ui.components.JsDialog
import com.dero.juststudykorean.ui.components.JsSheet
import com.dero.juststudykorean.ui.components.JsSnackbarHost
import com.dero.juststudykorean.ui.components.JsTopBarScreen
import com.dero.juststudykorean.ui.components.LoadingState
import com.dero.juststudykorean.ui.components.Lucide
import com.dero.juststudykorean.ui.components.LucideIcon
import com.dero.juststudykorean.ui.components.Pill
import com.dero.juststudykorean.ui.components.PillTone
import com.dero.juststudykorean.ui.components.StickerButton
import com.dero.juststudykorean.ui.components.StickerColor
import com.dero.juststudykorean.ui.components.StickerSize
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.Tokens
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class NotesActions(
    val onWrite: () -> Unit = {},
    val onEdit: (Int) -> Unit = {},
    val onDelete: (Int, Boolean) -> Unit = { _, _ -> },
)

@Composable
fun NotesScreen(onWrite: () -> Unit, onEdit: () -> Unit, vm: NotesViewModel = hiltViewModel()) {
    val ui by vm.state.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val peeking = LocalPeeking.current
    LaunchedEffect(peeking) { if (!peeking || vm.state.value.loading) vm.load() } // the notes may have changed while another destination was open
    LaunchedEffect(vm, peeking) {
        if (peeking) return@LaunchedEffect // its messages wait until you are here
        vm.takeSnackbar()?.let { launch { snackbar.showSnackbar(it) } }
        vm.messages.collect { m ->
            launch {
                val r = snackbar.showSnackbar(m.text, actionLabel = m.undo?.let { "Undo" }, duration = if (m.undo != null) SnackbarDuration.Long else SnackbarDuration.Short)
                if (r == SnackbarResult.ActionPerformed) m.undo?.let(vm::undo)
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        NotesContent(ui, busy, NotesActions(onWrite, { vm.edit(it); onEdit() }, { i, card -> vm.delete(i, card) }))
        JsSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = BarBubbleRise))
    }
}

private val DATE = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)

/** design/notes.md 2: My Notes, newest first; a row opens the note, a long press offers Edit and Delete. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesContent(ui: NotesUi, busy: Boolean, a: NotesActions, zone: ZoneId = ZoneId.systemDefault()) {
    val pad = Modifier.padding(horizontal = Tokens.Space4)
    var menu by remember { mutableStateOf<Int?>(null) }
    var deleting by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(ui.entries) { menu = null; deleting = null } // they go by place, and the places have just changed (A3)
    JsTopBarScreen(
        "Notes", "노트", onMore = null, onBack = null, modifier = Modifier.navigationBarsPadding(),
        fixed = {
            if (busy) Text("Updating your notes…", pad.padding(bottom = Tokens.Space2), style = MaterialTheme.typography.bodySmall, color = JustStudyTheme.colors.muted)
            StickerButton(
                "Write a Note", a.onWrite, pad.fillMaxWidth().testTag("notes-write"), color = StickerColor.Go, size = StickerSize.Large, ko = "노트 쓰기", koreanOnly = true, look = ButtonLook.JellyRound,
            )
            Spacer(Modifier.padding(top = Tokens.Space3))
        },
    ) { top ->
        when {
            ui.loading -> LoadingState(modifier = pad.padding(top))
            ui.error -> Text("Couldn't read your notes.", pad.padding(top), style = MaterialTheme.typography.bodyMedium, color = JustStudyTheme.colors.muted)
            ui.entries.isEmpty() -> EmptyState(Lucide.StickyNote, "Nothing here yet", null, "Write a word, a sentence or a grammar rule you found.", pad.padding(top))
            else -> LazyColumn(
                Modifier.weight(1f), contentPadding = top + PaddingValues(start = Tokens.Space4, end = Tokens.Space4, bottom = Tokens.Space6),
                verticalArrangement = Arrangement.spacedBy(Tokens.Space2),
            ) {
                val newestFirst = ui.entries.indices.reversed().toList()
                items(newestFirst, key = { it }) { i -> NoteRow(ui.entries[i], DATE.format(Instant.ofEpochMilli(ui.entries[i].created).atZone(zone)), { a.onEdit(i) }, { menu = i }) }
            }
        }
    }
    menu?.let { i ->
        JsSheet({ menu = null }, title = ui.entries.getOrNull(i)?.korean) {
            SheetRow(Lucide.SquarePen, "Edit") { menu = null; a.onEdit(i) }
            SheetRow(Lucide.Trash2, "Delete") { menu = null; deleting = i }
        }
    }
    deleting?.let { i -> DeleteDialog({ deleting = null }) { card -> deleting = null; a.onDelete(i, card) } }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NoteRow(e: NoteEntry, date: String, onOpen: () -> Unit, onMenu: () -> Unit) {
    val c = JustStudyTheme.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).border(Tokens.Border, c.line, MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.large)
            .combinedClickable(onClickLabel = "Open", onLongClickLabel = "Edit or delete", onLongClick = onMenu, onClick = onOpen)
            .padding(horizontal = Tokens.Space4, vertical = Tokens.Space3),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tokens.Space3),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tokens.Space2)) {
                Text(e.korean, Modifier.weight(1f, fill = false), style = JustStudyTheme.korean.koBody, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Pill(e.kind.name, PillTone.Info)
            }
            Text(e.meaning, style = MaterialTheme.typography.bodyMedium, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(date, style = MaterialTheme.typography.bodySmall, color = c.muted)
    }
}

@Composable
private fun SheetRow(icon: Lucide, text: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(onClick = onClick).padding(horizontal = Tokens.Space6),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tokens.Space4),
    ) {
        LucideIcon(icon, null, tint = JustStudyTheme.colors.control)
        Text(text, style = JustStudyTheme.korean.bodyBold, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** design/notes.md 2: Delete this note?, with Also delete its card (ticked). */
@Composable
private fun DeleteDialog(onDismiss: () -> Unit, onDelete: (Boolean) -> Unit) {
    var withCard by rememberSaveable { mutableStateOf(true) }
    JsDialog(
        "Delete this note?", null, null, onDismiss,
        confirm = { m -> StickerButton("Delete", { onDelete(withCard) }, m, color = StickerColor.Danger, ko = "삭제", koreanOnly = true, look = ButtonLook.Soft) },
        dismiss = { m -> StickerButton("Cancel", onDismiss, m, color = StickerColor.Gray, ko = "취소", koreanOnly = true, look = ButtonLook.Soft) },
    ) {
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Checkbox) { withCard = !withCard }.padding(vertical = Tokens.Space3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            JsCheckbox(withCard)
            Spacer(Modifier.width(Tokens.Space3))
            Text("Also delete its card", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
