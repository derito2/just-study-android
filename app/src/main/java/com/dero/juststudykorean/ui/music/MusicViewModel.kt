package com.dero.juststudykorean.ui.music

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dero.juststudykorean.data.db.SongSummary
import com.dero.juststudykorean.data.music.SongRepository
import com.dero.juststudykorean.data.music.SongWordsRepository
import com.dero.juststudykorean.data.prefs.UserPrefs
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/** design/music.md 2: All · Favorites · In Progress · Done. */
enum class SongFilter(val label: String) {
    All("All"), Favorites("Favorites"), InProgress("In Progress"), Done("Done");

    fun matches(s: SongSummary): Boolean = when (this) {
        All -> true
        Favorites -> s.favorite
        InProgress -> s.reviewed in 1 until s.lines
        Done -> s.lines > 0 && s.reviewed == s.lines
    }
}

data class MusicUi(val loading: Boolean = true, val filter: SongFilter = SongFilter.All, val songs: List<SongSummary> = emptyList(), val total: Int = 0, val words: Int = 0, val banner: String? = null)

/** My Songs (design/music.md 2). Not study time (D11-2). */
@HiltViewModel
class MusicViewModel @Inject constructor(
    private val repo: SongRepository,
    private val prefs: UserPrefs,
    private val songWords: SongWordsRepository? = null,
    private val draft: MusicDraft? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(MusicUi())
    val state = _state.asStateFlow()

    /** Each time the screen shows; an import's banner doesn't come back with it. */
    fun load() = viewModelScope.launch {
        _state.value = _state.value.copy(banner = null)
        val filter = SongFilter.entries.firstOrNull { it.name == prefs.musicFilter.first() } ?: SongFilter.All
        show(filter)
    }

    private suspend fun show(filter: SongFilter) {
        val all = repo.summaries()
        val banner = draft?.banner?.also { draft.banner = null } ?: _state.value.banner
        _state.value = MusicUi(loading = false, filter = filter, songs = all.filter(filter::matches), total = all.size, words = songWords?.count() ?: 0, banner = banner)
    }

    fun setFilter(f: SongFilter) = viewModelScope.launch { prefs.setMusicFilter(f.name); show(f) }

    fun toggleFavorite(id: Long) = viewModelScope.launch {
        repo.setFavorite(id, _state.value.songs.firstOrNull { it.id == id }?.favorite != true)
        show(_state.value.filter)
    }

    fun rename(id: Long, title: String, artist: String, album: String) = viewModelScope.launch {
        if (title.isBlank()) return@launch
        repo.rename(id, title.trim(), artist.trim().ifEmpty { null }, album.trim().ifEmpty { null })
        show(_state.value.filter)
    }

    fun delete(id: Long) = viewModelScope.launch { repo.delete(id); show(_state.value.filter) }
}
