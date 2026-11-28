package com.dero.juststudykorean.ui.music

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dero.juststudykorean.data.audio.KoreanVoice
import com.dero.juststudykorean.data.audio.KoreanVoices
import com.dero.juststudykorean.data.db.SongLinesEntity
import com.dero.juststudykorean.data.flashcards.Deck
import com.dero.juststudykorean.data.music.SongProgress
import com.dero.juststudykorean.data.music.SongRepository
import com.dero.juststudykorean.data.prefs.UserPrefs
import com.dero.juststudykorean.data.reader.ReaderRepository
import com.dero.juststudykorean.korean.music.fontStep
import com.dero.juststudykorean.korean.music.longPress as selectOne
import com.dero.juststudykorean.korean.music.tapLine as tapSelection
import com.dero.juststudykorean.korean.reader.Gloss
import com.dero.juststudykorean.korean.reader.ReaderNotes
import com.dero.juststudykorean.korean.reader.lookup
import com.dero.juststudykorean.ui.components.runCatchingCancellable
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class MusicReaderUi(
    val loading: Boolean = true,
    val title: String = "",
    val artist: String? = null,
    val lines: List<SongLinesEntity> = emptyList(),
    val progress: SongProgress = SongProgress(0, 0),
    val fontSize: Int = 16,
    val selection: IntRange? = null,
    /** "Up to 4 lines at a time." */
    val tooMany: Boolean = false,
    /** The tapped word's sheet: the Reader's (F8), as it is. */
    val gloss: Gloss? = null,
    val decks: List<Deck>? = null,
    val added: String? = null,
)

/** design/music.md 4: a song line by line. Not study time (D11-2); the lyrics are never logged (D12-8). */
@HiltViewModel
class MusicReaderViewModel @Inject constructor(
    private val songs: SongRepository,
    private val reader: ReaderRepository,
    private val prefs: UserPrefs,
    voices: KoreanVoices,
) : ViewModel() {
    private val _state = MutableStateFlow(MusicReaderUi())
    val state = _state.asStateFlow()
    private val voice: KoreanVoice = voices.create()
    private lateinit var notes: Deferred<ReaderNotes>
    private var songId = 0L
    private var tapped = ""

    fun open(id: Long) {
        if (songId == id) return
        songId = id
        notes = viewModelScope.async { reader.notes() }
        viewModelScope.launch {
            songs.open(id)
            val song = songs.song(id)
            _state.value = _state.value.copy(
                loading = false, title = song?.title.orEmpty(), artist = song?.artist, fontSize = prefs.musicFontSize.first(),
                lines = songs.lines(id), progress = songs.progress(id),
            )
        }
    }

    private suspend fun reload() {
        _state.value = _state.value.copy(lines = songs.lines(songId), progress = songs.progress(songId))
    }

    fun font(step: Int) {
        val size = fontStep(_state.value.fontSize, step)
        _state.value = _state.value.copy(fontSize = size)
        viewModelScope.launch { prefs.setMusicFontSize(size) }
    }

    fun longPress(line: Int) { _state.value = _state.value.copy(selection = selectOne(line).lines, tooMany = false) }

    fun tapLine(line: Int) {
        val s = tapSelection(_state.value.selection, line)
        _state.value = _state.value.copy(selection = s.lines, tooMany = s.tooMany)
    }

    fun clearSelection() { _state.value = _state.value.copy(selection = null, tooMany = false) }

    /** Your translation of one line: yours, without AiMark; saving it reviews the line (design/music.md 4 and 5). */
    fun saveTranslation(position: Int, text: String) = viewModelScope.launch {
        songs.setTranslation(songId, position, text)
        if (text.isNotBlank()) songs.markReviewed(songId, position, position)
        reload()
    }

    fun tapWord(word: String) = viewModelScope.launch {
        tapped = word
        val gloss = withContext(Dispatchers.Default) { lookup(word, notes.await()) }
        _state.value = _state.value.copy(gloss = gloss, decks = null, added = null)
    }

    fun closeSheet() { _state.value = _state.value.copy(gloss = null, decks = null, added = null) }

    fun speakWord() = viewModelScope.launch { if (tapped.isNotEmpty()) { voice.stop(); runCatchingCancellable { voice.speak(tapped, 1f) } } }

    fun chooseDeck() = viewModelScope.launch { _state.value = _state.value.copy(decks = reader.decks()) }

    /** Add to deck, only for a word of your notes (the Reader's rule: its entry's Korean). */
    fun addTo(deckId: Long?) = viewModelScope.launch {
        val word = when (val g = _state.value.gloss) { is Gloss.Entry -> g.korean; is Gloss.Inflected -> g.entry?.korean; else -> null } ?: return@launch
        val text = runCatchingCancellable {
            val id = reader.addTo(deckId, word)
            "Added to ${reader.decks().firstOrNull { it.id == id }?.name ?: "your deck"}."
        }.getOrElse { it.message ?: "Couldn't add it." }
        _state.value = _state.value.copy(decks = null, added = text)
    }

    override fun onCleared() = voice.release()
}
