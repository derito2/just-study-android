package com.dero.juststudykorean.ui.music

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dero.juststudykorean.data.db.SongWord
import com.dero.juststudykorean.data.music.RemovedSongWord
import com.dero.juststudykorean.data.music.SongWordsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** [deckId]: the Songs deck (Study Song Words); [undo]: the word just removed. */
data class MusicWordsUi(val loading: Boolean = true, val words: List<SongWord> = emptyList(), val deckId: Long? = null, val undo: RemovedSongWord? = null)

/** design/music.md 6.2: Song Words. */
@HiltViewModel
class MusicWordsViewModel @Inject constructor(private val repo: SongWordsRepository) : ViewModel() {
    private val _state = MutableStateFlow(MusicWordsUi())
    val state = _state.asStateFlow()

    fun load() = viewModelScope.launch { _state.value = _state.value.copy(loading = false, words = repo.all(), deckId = repo.songsDeck()) }

    fun remove(cardId: Long) = viewModelScope.launch {
        val removed = repo.remove(cardId)
        _state.value = _state.value.copy(words = repo.all(), undo = removed)
    }

    fun undo() = viewModelScope.launch {
        val r = _state.value.undo ?: return@launch
        repo.undo(r)
        _state.value = _state.value.copy(words = repo.all(), undo = null)
    }

    fun undoShown() { _state.value = _state.value.copy(undo = null) }
}
