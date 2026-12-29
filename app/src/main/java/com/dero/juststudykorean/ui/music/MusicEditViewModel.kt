package com.dero.juststudykorean.ui.music

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dero.juststudykorean.data.music.SongRepository
import com.dero.juststudykorean.korean.music.LyricLine
import com.dero.juststudykorean.korean.music.deleteLine
import com.dero.juststudykorean.korean.music.mergeWithNext
import com.dero.juststudykorean.korean.music.splitLine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.abs

data class EditUi(
    val loading: Boolean = true,
    val songId: Long? = null,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val lines: List<LyricLine> = emptyList(),
    val dirty: Boolean = false,
    val savedId: Long? = null,
) {
    val canSave get() = title.isNotBlank() && lines.any { it.text.isNotBlank() }
}

/** design/music.md 3.2: Check the Lyrics. Edits by hand only, no romanization detection (D12-9). */
@HiltViewModel
class MusicEditViewModel @Inject constructor(private val repo: SongRepository, private val draft: MusicDraft) : ViewModel() {
    private val _state = MutableStateFlow(EditUi())
    val state = _state.asStateFlow()

    /** [songId] null: the lyrics just imported (the draft). */
    fun load(songId: Long?) = viewModelScope.launch {
        if (!_state.value.loading) return@launch // back from the process' saved state or a recomposition: keep the edits
        _state.value = if (songId == null) {
            val d = draft.lyrics
            EditUi(loading = false, title = d?.title.orEmpty(), artist = d?.artist.orEmpty(), lines = d?.lines.orEmpty())
        } else {
            val s = repo.song(songId)
            EditUi(false, songId, s?.title.orEmpty(), s?.artist.orEmpty(), s?.album.orEmpty(), repo.lines(songId).map { LyricLine(it.text, it.stanzaBreak) })
        }
    }

    private fun change(f: (EditUi) -> EditUi) { _state.value = f(_state.value).copy(dirty = true) }

    fun setTitle(t: String) = change { it.copy(title = t) }
    fun setArtist(t: String) = change { it.copy(artist = t) }
    fun setAlbum(t: String) = change { it.copy(album = t) }

    /** A newline typed in a line (Enter) splits it there. */
    fun setLine(i: Int, text: String) = change { ui ->
        val at = text.indexOf('\n')
        val lines = ui.lines.toMutableList().apply { this[i] = this[i].copy(text = text.replace("\n", "")) }
        ui.copy(lines = if (at < 0) lines else splitLine(lines, i, at))
    }

    fun merge(i: Int) = change { it.copy(lines = mergeWithNext(it.lines, i)) }
    fun delete(i: Int) = change { it.copy(lines = deleteLine(it.lines, i)) }

    /** Split Here from the line's sheet: at the space nearest the middle. */
    fun splitHere(i: Int) = change { ui ->
        val t = ui.lines[i].text
        val at = t.indices.filter { t[it] == ' ' }.minByOrNull { abs(it - t.length / 2.0) }
        if (at == null) ui else ui.copy(lines = splitLine(ui.lines, i, at))
    }

    /** Once: a second tap while it saves, or before the reader opens, would make the song again (A14). */
    fun save() {
        if (saving?.isActive == true || _state.value.savedId != null) return
        saving = viewModelScope.launch { write() }
    }

    private var saving: Job? = null

    private suspend fun write() {
        val ui = _state.value
        if (!ui.canSave) return
        var lines = ui.lines
        while (true) lines = deleteLine(lines, lines.indexOfFirst { it.text.isBlank() }.takeIf { it >= 0 } ?: break)
        val artist = ui.artist.trim().ifEmpty { null }
        val album = ui.album.trim().ifEmpty { null }
        val id = if (ui.songId == null) {
            repo.create(ui.title.trim(), artist, album, draft.source, lines.map { it.copy(text = it.text.trim()) }).also { draft.lyrics = null }
        } else {
            repo.rename(ui.songId, ui.title.trim(), artist, album)
            repo.replaceLines(ui.songId, lines.map { it.copy(text = it.text.trim()) })
            ui.songId
        }
        _state.value = ui.copy(dirty = false, savedId = id)
    }
}
