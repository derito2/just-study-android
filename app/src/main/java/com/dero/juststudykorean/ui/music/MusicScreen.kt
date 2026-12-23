package com.dero.juststudykorean.ui.music

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dero.juststudykorean.ui.navigation.LocalPeeking
import com.dero.juststudykorean.ui.navigation.ownSwipe
import com.dero.juststudykorean.data.db.SongSummary
import com.dero.juststudykorean.ui.components.ButtonLook
import com.dero.juststudykorean.ui.components.BannerTone
import com.dero.juststudykorean.ui.components.DeckName
import com.dero.juststudykorean.ui.components.EmptyState
import com.dero.juststudykorean.ui.components.FilterPill
import com.dero.juststudykorean.ui.components.JsDialog
import com.dero.juststudykorean.ui.components.JsSheet
import com.dero.juststudykorean.ui.components.JsTextField
import com.dero.juststudykorean.ui.components.JsTopBarScreen
import com.dero.juststudykorean.ui.components.LoadingState
import com.dero.juststudykorean.ui.components.Lucide
import com.dero.juststudykorean.ui.components.LucideIcon
import com.dero.juststudykorean.ui.components.ProgressBar
import com.dero.juststudykorean.ui.components.ResultBanner
import com.dero.juststudykorean.ui.components.StickerButton
import com.dero.juststudykorean.ui.components.StickerColor
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.Tokens

/** What My Songs can do; empty by default for the screenshots. */
data class MusicActions(
    val onAdd: () -> Unit = {},
    val onOpen: (Long) -> Unit = {},
    val onEdit: (Long) -> Unit = {},
    val onFilter: (SongFilter) -> Unit = {},
    val onFavorite: (Long) -> Unit = {},
    val onRename: (Long, String, String, String) -> Unit = { _, _, _, _ -> },
    val onDelete: (Long) -> Unit = {},
    val onWords: () -> Unit = {},
)

@Composable
fun MusicScreen(onAdd: () -> Unit, onOpen: (Long) -> Unit, onEdit: (Long) -> Unit, onWords: () -> Unit, vm: MusicViewModel = hiltViewModel()) {
    val peeking = LocalPeeking.current
    LaunchedEffect(peeking) { if (!peeking || vm.state.value.loading) vm.load() }
    val ui by vm.state.collectAsStateWithLifecycle()
    MusicContent(ui, MusicActions(onAdd, onOpen, onEdit, { vm.setFilter(it) }, { vm.toggleFavorite(it) }, { id, t, a, al -> vm.rename(id, t, a, al) }, { vm.delete(it) }, onWords))
}

/** design/music.md 2: My Songs. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicContent(ui: MusicUi, a: MusicActions) {
    val pad = Modifier.padding(horizontal = Tokens.Space4)
    var menu by remember { mutableStateOf<SongSummary?>(null) }
    var renaming by remember { mutableStateOf<SongSummary?>(null) }
    var deleting by remember { mutableStateOf<SongSummary?>(null) }
    JsTopBarScreen(
        "Music Study", "음악 공부", onMore = null, onBack = null, subtitle = "Your songs, only on this phone.", modifier = Modifier.navigationBarsPadding(),
        fixed = {
            if (!ui.loading && ui.total > 0) {
                ui.banner?.let { b ->
                    val tone = if ("couldn't be read" in b) BannerTone.Warn else BannerTone.Correct
                    ResultBanner(tone, b, pad.fillMaxWidth().padding(bottom = Tokens.Space3).testTag("music-import-banner"))
                }
                Row(pad, verticalAlignment = Alignment.CenterVertically) {
                    StickerButton("Add a Song", a.onAdd, Modifier.testTag("music-add"), ko = "노래 추가", koreanOnly = true, look = ButtonLook.JellyRound) // no `plus`: with an icon, StickerButton shows only the icon
                    Spacer(Modifier.weight(1f))
                    SongWordsLink(ui.words, a.onWords)
                }
                Row(
                    Modifier.fillMaxWidth().ownSwipe().horizontalScroll(rememberScrollState()).padding(Tokens.Space4),
                    horizontalArrangement = Arrangement.spacedBy(Tokens.Space2),
                ) { SongFilter.entries.forEach { f -> FilterPill(f.label, f == ui.filter, { a.onFilter(f) }) } }
            }
        },
    ) { top ->
        when {
            ui.loading -> LoadingState(modifier = pad.padding(top))
            ui.total == 0 -> EmptyState(
                Lucide.Music, "No songs yet", "아직 노래가 없어요", "Add the lyrics of a song you like: paste them, or pick a .txt or PDF.", pad.padding(top),
                action = { StickerButton("Add a Song", a.onAdd, color = StickerColor.Go, ko = "노래 추가", koreanOnly = true, look = ButtonLook.JellyRound) },
            )
            else -> {
                if (ui.songs.isEmpty()) {
                    Text("No songs here.", pad.padding(top), style = MaterialTheme.typography.bodyMedium, color = JustStudyTheme.colors.muted)
                } else {
                    LazyColumn(
                        Modifier.weight(1f), contentPadding = top + PaddingValues(start = Tokens.Space4, end = Tokens.Space4, bottom = Tokens.Space6),
                        verticalArrangement = Arrangement.spacedBy(Tokens.Space3),
                    ) { items(ui.songs, key = { it.id }) { s -> SongCard(s, { a.onOpen(s.id) }, { a.onFavorite(s.id) }, { menu = s }) } }
                }
            }
        }
    }
    menu?.let { s ->
        JsSheet({ menu = null }, title = s.title) {
            SheetRow(Lucide.SquarePen, "Edit lyrics") { menu = null; a.onEdit(s.id) }
            SheetRow(Lucide.FileText, "Rename") { menu = null; renaming = s }
            SheetRow(Lucide.Trash2, "Delete") { menu = null; deleting = s }
        }
    }
    renaming?.let { s -> RenameDialog(s, { renaming = null }) { t, ar, al -> renaming = null; a.onRename(s.id, t, ar, al) } }
    deleting?.let { s ->
        JsDialog(
            "Delete \"${s.title}\"?", null, "Its lines, your translations and the saved analyses are deleted.", { deleting = null },
            confirm = { m -> StickerButton("Delete", { deleting = null; a.onDelete(s.id) }, m, color = StickerColor.Danger, ko = "삭제", koreanOnly = true, look = ButtonLook.Soft) },
            dismiss = { m -> StickerButton("Cancel", { deleting = null }, m, color = StickerColor.Gray, ko = "취소", koreanOnly = true, look = ButtonLook.Soft) },
        )
    }
}

/** One song: 88 dp, the title scrolls if long (AJ-29), progress, the star and the menu. */
@Composable
private fun SongCard(s: SongSummary, onOpen: () -> Unit, onFavorite: () -> Unit, onMenu: () -> Unit) {
    val c = JustStudyTheme.colors
    val muted = MaterialTheme.typography.bodySmall
    Row(
        Modifier.fillMaxWidth().height(88.dp).border(Tokens.Border, c.line, MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.large).clickable(onClick = onOpen)
            .padding(start = Tokens.Space4, end = Tokens.Space1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            DeckName(s.title, JustStudyTheme.korean.bodyBold, TextAlign.Start, maxChars = 28)
            Text(listOfNotNull(s.artist, "${s.lines} lines").joinToString(" · "), style = muted, color = c.muted, maxLines = 1)
            ProgressBar(if (s.lines == 0) 0f else s.reviewed.toFloat() / s.lines, Modifier.fillMaxWidth().height(4.dp), track = c.tint)
            Text("${s.reviewed} of ${s.lines} reviewed", style = muted, color = c.muted)
        }
        Box(Modifier.size(48.dp).clickable(role = Role.Button, onClickLabel = if (s.favorite) "Unfavorite" else "Favorite", onClick = onFavorite), Alignment.Center) {
            LucideIcon(Lucide.Star, if (s.favorite) "Unfavorite" else "Favorite", tint = if (s.favorite) c.fix else c.control, filled = s.favorite)
        }
        Box(Modifier.size(48.dp).clickable(role = Role.Button, onClick = onMenu), Alignment.Center) {
            LucideIcon(Lucide.EllipsisVertical, "More for ${s.title}", tint = c.control)
        }
    }
}

/** design/music.md 2: `bookmark` + Song Words, with how many in `muted` (48 dp row). */
@Composable
private fun SongWordsLink(count: Int, onClick: () -> Unit) {
    Row(
        Modifier.height(48.dp).clickable(role = Role.Button, onClick = onClick).padding(horizontal = Tokens.Space2),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tokens.Space2),
    ) {
        LucideIcon(Lucide.Bookmark, null, tint = JustStudyTheme.colors.control)
        Text("Song Words", style = JustStudyTheme.korean.bodyBold, color = MaterialTheme.colorScheme.onSurface)
        Text("$count", style = MaterialTheme.typography.bodyMedium, color = JustStudyTheme.colors.muted)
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

@Composable
private fun RenameDialog(s: SongSummary, onDismiss: () -> Unit, onSave: (String, String, String) -> Unit) {
    var title by rememberSaveable { mutableStateOf(s.title) }
    var artist by rememberSaveable { mutableStateOf(s.artist.orEmpty()) }
    var album by rememberSaveable { mutableStateOf(s.album.orEmpty()) }
    JsDialog(
        "Rename", null, null, onDismiss,
        confirm = { m -> StickerButton("Save", { onSave(title, artist, album) }, m, color = StickerColor.Go, enabled = title.isNotBlank(), ko = "저장", koreanOnly = true, look = ButtonLook.JellyRound) },
        dismiss = { m -> StickerButton("Cancel", onDismiss, m, color = StickerColor.Gray, ko = "취소", koreanOnly = true, look = ButtonLook.Soft) },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Tokens.Space3)) {
            JsTextField(title, { title = it }, Modifier.fillMaxWidth(), placeholder = "Title")
            JsTextField(artist, { artist = it }, Modifier.fillMaxWidth(), placeholder = "Artist")
            JsTextField(album, { album = it }, Modifier.fillMaxWidth(), placeholder = "Album")
        }
    }
}
